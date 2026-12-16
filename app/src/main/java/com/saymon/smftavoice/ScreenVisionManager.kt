package com.saymon.smftavoice

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

/**
 * Phase 3: Foreground Service hosting single-session MediaProjection capture.
 * - Strictly requires foregroundServiceType="mediaProjection" before obtaining MediaProjection.
 * - Stops itself immediately after capturing one frame so every session requires fresh consent.
 */
class ScreenVisionService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val projectionData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || projectionData == null) {
            ScreenVisionManager.deliverCaptureFailure("Screen capture অনুমতি পাওয়া যায়নি।")
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()
        captureSingleFrame(resultCode, projectionData)
        return START_NOT_STICKY
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.vision_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.vision_notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.vision_notification_title))
            .setContentText(getString(R.string.vision_notification_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun captureSingleFrame(resultCode: Int, projectionData: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            ScreenVisionManager.deliverCaptureFailure("MediaProjection service পাওয়া যায়নি।")
            teardownAndStop()
            return
        }

        val projection = runCatching { mpm.getMediaProjection(resultCode, projectionData) }.getOrNull()
        if (projection == null) {
            ScreenVisionManager.deliverCaptureFailure("Screen capture সেশন শুরু করা যায়নি।")
            teardownAndStop()
            return
        }
        mediaProjection = projection

        // Mandatory on Android 14+ (API 34+): register callback BEFORE createVirtualDisplay
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                teardownAndStop()
            }
        }, mainHandler)

        val (width, height, densityDpi) = resolveCaptureMetrics()
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        val captured = AtomicBoolean(false)

        reader.setOnImageAvailableListener({ r ->
            if (!captured.compareAndSet(false, true)) return@setOnImageAvailableListener
            val image = runCatching { r.acquireLatestImage() }.getOrNull()
            if (image == null) {
                ScreenVisionManager.deliverCaptureFailure("স্ক্রিনের ছবি সংগ্রহ করা যায়নি।")
                teardownAndStop()
                return@setOnImageAvailableListener
            }

            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val rawBitmap = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                rawBitmap.copyPixelsFromBuffer(buffer)
                val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, width, height)
                rawBitmap.recycle()

                val base64 = encodeScaledJpegBase64(cropped)
                cropped.recycle()
                ScreenVisionManager.deliverCaptureSuccess(base64)
            } catch (e: Exception) {
                ScreenVisionManager.deliverCaptureFailure("স্ক্রিনের ছবি প্রক্রিয়া করা যায়নি।")
            } finally {
                image.close()
                teardownAndStop()
            }
        }, mainHandler)

        // Allow system MediaProjection consent dialog fade-out animation to complete before capturing frame
        mainHandler.postDelayed({
            if (mediaProjection == null || captured.get()) return@postDelayed
            runCatching {
                virtualDisplay = projection.createVirtualDisplay(
                    "SMFTA_ScreenVision",
                    width,
                    height,
                    densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.surface,
                    null,
                    mainHandler
                )
            }.onFailure {
                ScreenVisionManager.deliverCaptureFailure("VirtualDisplay তৈরি করা যায়নি।")
                teardownAndStop()
            }
        }, 280L)

        // Safety timeout so foreground service never lingers
        mainHandler.postDelayed({
            if (captured.compareAndSet(false, true)) {
                ScreenVisionManager.deliverCaptureFailure("স্ক্রিন ক্যাপচার সময়মতো সম্পন্ন হয়নি। আবার চেষ্টা করুন।")
                teardownAndStop()
            }
        }, 4_500L)
    }

    private fun resolveCaptureMetrics(): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            Triple(bounds.width().coerceAtLeast(360), bounds.height().coerceAtLeast(640), density)
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            Triple(metrics.widthPixels.coerceAtLeast(360), metrics.heightPixels.coerceAtLeast(640), metrics.densityDpi)
        }
    }

    private fun encodeScaledJpegBase64(bitmap: Bitmap): String {
        val maxSide = 1080f
        val scale = min(1f, maxSide / maxOf(bitmap.width, bitmap.height).toFloat())
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
        if (finalBitmap !== bitmap) finalBitmap.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun teardownAndStop() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching { mediaProjection?.stop() }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "smfta_screen_vision_channel"
        private const val NOTIFICATION_ID = 4301
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
    }
}

/**
 * Coordinates single-shot Screen Vision sessions and enforces vision-capable model checks.
 */
object ScreenVisionManager {

    private val KNOWN_TEXT_ONLY_MODELS = listOf(
        "openai/gpt-oss-20b",
        "gpt-oss-20b",
        "llama-3.1-8b-instant",
        "llama-3.3-70b-versatile",
        "llama3-8b-8192",
        "llama3-70b-8192",
        "mixtral-8x7b-32768",
        "gemma2-9b-it",
        "deepseek-r1"
    )

    @Volatile
    private var pendingCapture: CompletableDeferred<Result<String>>? = null

    fun createConsentIntent(context: Context): Intent {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return mpm.createScreenCaptureIntent()
    }

    /**
     * Returns null if visionModel is acceptable, or an honest Bangla error message if blank/text-only.
     */
    fun validateVisionModel(visionModel: String): String? {
        val trimmed = visionModel.trim()
        if (trimmed.isEmpty()) {
            return "Screen Vision-এর জন্য Settings-এ একটি vision-capable model (যেমন gemini-2.5-flash) সেট করুন।"
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        val isTextOnly = KNOWN_TEXT_ONLY_MODELS.any { lower == it || lower.startsWith("$it-") }
        if (isTextOnly) {
            return "\"$trimmed\" মডেলটি শুধু text পড়ে, ছবি পড়তে পারে না। Screen Vision-এর জন্য Settings-এ vision-capable model (যেমন gemini-2.5-flash বা llama-4-scout) এবং উপযুক্ত baseUrl সেট করুন।"
        }
        return null
    }

    /**
     * Validates both visionModel capability AND provider Base URL compatibility before MediaProjection consent.
     */
    fun validateVisionConfig(baseUrl: String, visionModel: String): String? {
        validateVisionModel(visionModel)?.let { return it }
        val lowerUrl = baseUrl.trim().lowercase(Locale.ROOT)
        val lowerModel = visionModel.trim().lowercase(Locale.ROOT)
        if (lowerUrl.contains("api.groq.com") && lowerModel.contains("gemini")) {
            return "এখন Groq Base URL সেট আছে, কিন্তু Vision Model-এ \"$visionModel\" লেখা আছে। Screen Vision-এর জন্য Settings-এ Gemini preset বেছে নিন অথবা Groq-এর vision model (meta-llama/llama-4-scout-17b-16e-instruct) বসান।"
        }
        return null
    }

    suspend fun captureSingleFrameBase64(
        context: Context,
        resultCode: Int,
        resultData: Intent
    ): Result<String> {
        // Hard-stop if Accessibility sees a password/OTP/payment screen right now
        val sensitiveReason = VoiceAccessibilityService.instance?.detectSensitiveScreenReason()
        if (sensitiveReason != null) {
            return Result.failure(SecurityException(sensitiveReason))
        }

        val deferred = CompletableDeferred<Result<String>>()
        pendingCapture = deferred

        val serviceIntent = Intent(context, ScreenVisionService::class.java).apply {
            putExtra(ScreenVisionService.EXTRA_RESULT_CODE, resultCode)
            putExtra(ScreenVisionService.EXTRA_RESULT_DATA, resultData)
        }
        context.startForegroundService(serviceIntent)

        val result = withTimeoutOrNull(6_000L) { deferred.await() }
            ?: Result.failure(IllegalStateException("Screen capture timeout হয়েছে। আবার চেষ্টা করুন।"))
        pendingCapture = null
        return result
    }

    internal fun deliverCaptureSuccess(base64Jpeg: String) {
        pendingCapture?.complete(Result.success(base64Jpeg))
    }

    internal fun deliverCaptureFailure(messageBn: String) {
        pendingCapture?.complete(Result.failure(IllegalStateException(messageBn)))
    }
}
