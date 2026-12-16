package com.saymon.smftavoice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.ZipInputStream

sealed interface WakeModelDownloadState {
    data object NotDownloaded : WakeModelDownloadState
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : WakeModelDownloadState
    data object Extracting : WakeModelDownloadState
    data class Ready(val sizeMb: Float) : WakeModelDownloadState
    data class Error(val messageBn: String) : WakeModelDownloadState
}

data class WakeWordStats(
    val isRunning: Boolean = false,
    val isPausedForStt: Boolean = false,
    val sessionStartMs: Long = 0L,
    val triggerCount: Int = 0,
    val falseTriggerCount: Int = 0,
    val lastTriggerMs: Long = 0L,
    val batteryStartPct: Int = -1,
    val batteryCurrentPct: Int = -1,
    val statusMessageBn: String = "বন্ধ আছে"
) {
    fun falseTriggerRatePercent(): Int =
        if (triggerCount <= 0) 0 else ((falseTriggerCount * 100f) / triggerCount).toInt().coerceIn(0, 100)
}

/**
 * Manages on-demand download, Zip-Slip safe extraction, verification, and deletion of the
 * Vosk small acoustic model (pure data files only — zero executable code/DCL) in internal filesDir.
 */
object VoskModelManager {
    const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    private const val ALLOWED_HOST = "alphacephei.com"
    private const val MODEL_ROOT_DIR = "vosk-model-smfta"
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000
    private val FORBIDDEN_EXEC_EXTENSIONS = setOf(".dex", ".jar", ".so", ".apk", ".oat", ".odex")

    private val _downloadState = MutableStateFlow<WakeModelDownloadState>(WakeModelDownloadState.NotDownloaded)
    val downloadState: StateFlow<WakeModelDownloadState> = _downloadState.asStateFlow()

    fun modelDir(context: Context): File = File(context.applicationContext.filesDir, MODEL_ROOT_DIR)

    fun refreshState(context: Context): WakeModelDownloadState {
        val current = _downloadState.value
        if (current is WakeModelDownloadState.Downloading || current is WakeModelDownloadState.Extracting) {
            return current
        }
        val state = if (isModelReady(context)) {
            WakeModelDownloadState.Ready(getModelSizeMb(context))
        } else {
            WakeModelDownloadState.NotDownloaded
        }
        _downloadState.value = state
        return state
    }

    fun isModelReady(context: Context): Boolean {
        val dir = modelDir(context)
        if (!dir.exists() || !dir.isDirectory) return false
        val hasConf = File(dir, "conf/mfcc.conf").exists() || File(dir, "conf/model.conf").exists()
        val hasAm = File(dir, "am/final.mdl").exists()
        return hasConf && hasAm
    }

    fun getModelSizeMb(context: Context): Float {
        val dir = modelDir(context)
        if (!dir.exists()) return 0f
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return bytes / (1024f * 1024f)
    }

    fun deleteModel(context: Context): Boolean {
        val deleted = runCatching {
            val dir = modelDir(context)
            if (dir.exists()) dir.deleteRecursively() else true
        }.getOrDefault(false)
        _downloadState.value = WakeModelDownloadState.NotDownloaded
        return deleted
    }

    fun isAllowedModelUrl(urlString: String): Boolean {
        return runCatching {
            val url = URL(urlString)
            url.protocol.equals("https", ignoreCase = true) &&
                (url.host.equals(ALLOWED_HOST, ignoreCase = true) ||
                    url.host.endsWith(".$ALLOWED_HOST", ignoreCase = true))
        }.getOrDefault(false)
    }

    suspend fun downloadAndInstallModel(context: Context): Result<File> = withContext(Dispatchers.IO) {
        if (isModelReady(context)) {
            val dir = modelDir(context)
            _downloadState.value = WakeModelDownloadState.Ready(getModelSizeMb(context))
            return@withContext Result.success(dir)
        }

        if (!isAllowedModelUrl(MODEL_URL)) {
            val msg = "Model ডাউনলোড URL নিরাপদ নয়।"
            _downloadState.value = WakeModelDownloadState.Error(msg)
            return@withContext Result.failure(SecurityException(msg))
        }

        val tempZip = File(context.applicationContext.cacheDir, "vosk_small_model.zip")
        val targetDir = modelDir(context)
        var conn: HttpURLConnection? = null

        try {
            _downloadState.value = WakeModelDownloadState.Downloading(0, 0f, 40f)
            conn = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }

            val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
            val totalMb = totalBytes / (1024f * 1024f)
            var downloaded = 0L

            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(tempZip).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastEmit = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 200L) {
                            lastEmit = now
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            _downloadState.value = WakeModelDownloadState.Downloading(
                                percent = pct,
                                downloadedMb = downloaded / (1024f * 1024f),
                                totalMb = totalMb
                            )
                        }
                    }
                }
            }

            _downloadState.value = WakeModelDownloadState.Extracting
            if (targetDir.exists()) targetDir.deleteRecursively()
            targetDir.mkdirs()

            extractZipSafely(tempZip, targetDir)

            if (!isModelReady(context)) {
                targetDir.deleteRecursively()
                throw IllegalStateException("Model ফাইল অসম্পূর্ণ")
            }

            val sizeMb = getModelSizeMb(context)
            _downloadState.value = WakeModelDownloadState.Ready(sizeMb)
            Result.success(targetDir)
        } catch (e: kotlinx.coroutines.CancellationException) {
            _downloadState.value = WakeModelDownloadState.NotDownloaded
            throw e
        } catch (e: Exception) {
            val msg = "Vosk মডেল ডাউনলোড ব্যর্থ হয়েছে (${e.localizedMessage ?: "নেটওয়ার্ক সমস্যা"})। Internet যাচাই করে আবার চেষ্টা করুন।"
            _downloadState.value = WakeModelDownloadState.Error(msg)
            Result.failure(e)
        } finally {
            conn?.disconnect()
            if (tempZip.exists()) tempZip.delete()
        }
    }

    /**
     * Extracts Vosk zip archive stripping the top-level archive folder while enforcing:
     * 1. Strict Zip-Slip canonical path boundary check.
     * 2. Rejection of any executable binary extensions (.dex, .jar, .so, .apk).
     */
    internal fun extractZipSafely(zipFile: File, destRoot: File) {
        val canonicalDest = destRoot.canonicalPath + File.separator
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val rawName = entry.name.replace('\\', '/')
                val stripped = rawName.substringAfter('/', "")
                if (stripped.isNotEmpty()) {
                    val lower = stripped.lowercase(Locale.ROOT)
                    if (FORBIDDEN_EXEC_EXTENSIONS.any { lower.endsWith(it) }) {
                        throw SecurityException("Executable entry blocked: $stripped")
                    }
                    val outFile = File(destRoot, stripped)
                    val canonicalOut = outFile.canonicalPath
                    if (!canonicalOut.startsWith(canonicalDest)) {
                        throw SecurityException("Zip-Slip path traversal blocked: $rawName")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            val buf = ByteArray(8192)
                            var len: Int
                            while (zis.read(buf).also { len = it } > 0) {
                                fos.write(buf, 0, len)
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}

/**
 * Phase 2: Offline Wake Word Foreground Service ("Hey SMFTA") using Vosk.
 * - Custom phonetic grammar: ["hey smfta", "hey simfta", "hey smifta", "[unk]"]
 * - Zero audio leaves the device before wake word detection.
 * - Uses foregroundServiceType="microphone" with persistent Stop notification.
 * - Never auto-starts on reboot (Android 14+ compliant).
 */
class WakeWordService : Service(), RecognitionListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var voskModel: Model? = null
    private var speechService: SpeechService? = null
    private var lastTriggerTimeMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WAKE_WORD -> {
                stopWakeServiceCleanly()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_FOR_STT -> {
                pauseAudioCaptureKeepingModel()
                _stats.update { it.copy(isPausedForStt = true, statusMessageBn = "Voice command-এর জন্য সাময়িক বিরতি") }
                return START_STICKY
            }
            ACTION_RESUME_AFTER_STT -> {
                resumeAudioCaptureWithLoadedModel()
                updateBatteryStat()
                return START_STICKY
            }
        }

        if (!hasMicPermission(this)) {
            Prefs(this).setWakeWordEnabled(false)
            _stats.update {
                it.copy(isRunning = false, statusMessageBn = "Microphone permission ছাড়া Wake Word চালু হবে না।")
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (!VoskModelManager.isModelReady(this)) {
            Prefs(this).setWakeWordEnabled(false)
            _stats.update {
                it.copy(isRunning = false, statusMessageBn = "আগে Settings থেকে Vosk মডেল ডাউনলোড করুন।")
            }
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()
        Prefs(this).setWakeWordEnabled(true)

        if (speechService == null) {
            val batteryPct = readBatteryPercent(this)
            _stats.value = WakeWordStats(
                isRunning = true,
                isPausedForStt = false,
                sessionStartMs = System.currentTimeMillis(),
                triggerCount = 0,
                lastTriggerMs = 0L,
                batteryStartPct = batteryPct,
                batteryCurrentPct = batteryPct,
                statusMessageBn = "Vosk অফলাইন মডেল লোড হচ্ছে…"
            )
            startVoskRecognizerAsync()
        }

        return START_STICKY
    }

    private fun pauseAudioCaptureKeepingModel() {
        runCatching { speechService?.stop() }
        runCatching { speechService?.shutdown() }
        speechService = null
    }

    private fun resumeAudioCaptureWithLoadedModel() {
        if (speechService != null) {
            _stats.update { it.copy(isPausedForStt = false, statusMessageBn = "অফলাইনে “Hey SMFTA” শুনছে") }
            return
        }
        val loadedModel = voskModel
        if (loadedModel == null) {
            startVoskRecognizerAsync()
            return
        }
        serviceScope.launch {
            runCatching {
                val recognizer = Recognizer(loadedModel, SAMPLE_RATE_HZ, buildGrammarJson())
                val service = SpeechService(recognizer, SAMPLE_RATE_HZ)
                speechService = service
                service.startListening(this@WakeWordService)
                _stats.update {
                    it.copy(
                        isRunning = true,
                        isPausedForStt = false,
                        statusMessageBn = "অফলাইনে “Hey SMFTA” শুনছে"
                    )
                }
            }.onFailure { err ->
                _stats.update {
                    it.copy(
                        isPausedForStt = false,
                        statusMessageBn = "Wake Word পুনরায় চালু হয়নি: ${err.localizedMessage ?: "Mic ব্যস্ত"}"
                    )
                }
            }
        }
    }

    private fun startVoskRecognizerAsync() {
        serviceScope.launch {
            runCatching {
                val modelPath = VoskModelManager.modelDir(this@WakeWordService).absolutePath
                val model = voskModel ?: Model(modelPath).also { voskModel = it }
                val recognizer = Recognizer(model, SAMPLE_RATE_HZ, buildGrammarJson())
                val service = SpeechService(recognizer, SAMPLE_RATE_HZ)
                speechService = service
                service.startListening(this@WakeWordService)
                _stats.update {
                    it.copy(
                        isRunning = true,
                        isPausedForStt = false,
                        statusMessageBn = "অফলাইনে “Hey SMFTA” শুনছে"
                    )
                }
            }.onFailure { err ->
                _stats.update {
                    it.copy(
                        isRunning = false,
                        statusMessageBn = "Vosk চালু করা যায়নি: ${err.localizedMessage ?: "অজানা ত্রুটি"}"
                    )
                }
                stopWakeServiceCleanly()
            }
        }
    }

    override fun onPartialResult(hypothesis: String?) {
        handleHypothesisJson(hypothesis, key = "partial")
    }

    override fun onResult(hypothesis: String?) {
        handleHypothesisJson(hypothesis, key = "text")
    }

    override fun onFinalResult(hypothesis: String?) {
        handleHypothesisJson(hypothesis, key = "text")
    }

    override fun onError(exception: Exception?) {
        _stats.update {
            it.copy(statusMessageBn = "Wake Word ত্রুটি: ${exception?.localizedMessage ?: "Mic ব্যস্ত"}")
        }
    }

    override fun onTimeout() = Unit

    private fun handleHypothesisJson(jsonStr: String?, key: String) {
        if (jsonStr.isNullOrBlank()) return
        val matched = detectWakePhraseInHypothesis(jsonStr, key)
        if (matched) {
            val now = System.currentTimeMillis()
            if (now - lastTriggerTimeMs < TRIGGER_COOLDOWN_MS) return
            lastTriggerTimeMs = now

            // Release Vosk AudioRecord immediately so MainActivity SpeechRecognizer gets exclusive mic access
            pauseAudioCaptureKeepingModel()
            updateBatteryStat()
            _stats.update {
                it.copy(
                    isPausedForStt = true,
                    triggerCount = it.triggerCount + 1,
                    lastTriggerMs = now,
                    statusMessageBn = "“Hey SMFTA” শনাক্ত হয়েছে — শুনছে…"
                )
            }
            Prefs(this).appendActionLog("WAKE_WORD_TRIGGER", true, "Hey SMFTA offline detected")

            val launchIntent = Intent(this, MainActivity::class.java).apply {
                action = FloatingHudService.ACTION_HUD_TRIGGER_LISTEN
                putExtra(FloatingHudService.EXTRA_AUTO_LISTEN, true)
                putExtra(EXTRA_TRIGGERED_BY_WAKE_WORD, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(launchIntent)
        }
    }

    private fun updateBatteryStat() {
        val pct = readBatteryPercent(this)
        if (pct >= 0) {
            _stats.update { it.copy(batteryCurrentPct = pct) }
        }
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.wake_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.wake_notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, WakeWordService::class.java).apply {
            action = ACTION_STOP_WAKE_WORD
        }
        val stopPending = PendingIntent.getService(
            this,
            202,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.wake_notification_title))
            .setContentText(getString(R.string.wake_notification_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.hud_action_stop), stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopWakeServiceCleanly() {
        releaseVosk()
        Prefs(this).setWakeWordEnabled(false)
        updateBatteryStat()
        _stats.update { it.copy(isRunning = false, isPausedForStt = false, statusMessageBn = "বন্ধ আছে") }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseVosk() {
        runCatching { speechService?.stop() }
        runCatching { speechService?.shutdown() }
        speechService = null
        runCatching { voskModel?.close() }
        voskModel = null
    }

    override fun onDestroy() {
        releaseVosk()
        serviceScope.cancel()
        _stats.update { it.copy(isRunning = false, isPausedForStt = false) }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "smfta_wake_word_channel"
        private const val NOTIFICATION_ID = 4201
        private const val SAMPLE_RATE_HZ = 16_000.0f
        private const val TRIGGER_COOLDOWN_MS = 3_500L

        const val ACTION_STOP_WAKE_WORD = "com.saymon.smftavoice.ACTION_STOP_WAKE_WORD"
        const val ACTION_PAUSE_FOR_STT = "com.saymon.smftavoice.ACTION_PAUSE_FOR_STT"
        const val ACTION_RESUME_AFTER_STT = "com.saymon.smftavoice.ACTION_RESUME_AFTER_STT"
        const val EXTRA_TRIGGERED_BY_WAKE_WORD = "extra_triggered_by_wake_word"

        // Custom phonetic grammar list per Section 3.2
        val WAKE_PHRASES: List<String> = listOf("hey smfta", "hey simfta", "hey smifta")
        val GRAMMAR_TERMS: List<String> = WAKE_PHRASES + "[unk]"

        private val _stats = MutableStateFlow(WakeWordStats())
        val stats: StateFlow<WakeWordStats> = _stats.asStateFlow()

        fun buildGrammarJson(): String {
            val array = JSONArray()
            GRAMMAR_TERMS.forEach { array.put(it) }
            return array.toString()
        }

        fun detectWakePhraseInHypothesis(hypothesisJson: String, key: String = "text"): Boolean {
            val extracted = runCatching {
                val obj = JSONObject(hypothesisJson)
                obj.optString(key, "").ifBlank {
                    obj.optString("partial", "").ifBlank { obj.optString("text", "") }
                }
            }.getOrDefault("")
            val lower = extracted.lowercase(Locale.ROOT).trim()
            if (lower.isEmpty()) return false
            return WAKE_PHRASES.any { lower.contains(it) }
        }

        fun hasMicPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

        fun readBatteryPercent(context: Context): Int {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
            return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }

        fun start(context: Context): Boolean {
            if (!hasMicPermission(context) || !VoskModelManager.isModelReady(context)) return false
            context.startForegroundService(Intent(context, WakeWordService::class.java))
            return true
        }

        fun stop(context: Context) {
            if (_stats.value.isRunning) {
                context.startService(
                    Intent(context, WakeWordService::class.java).apply {
                        action = ACTION_STOP_WAKE_WORD
                    }
                )
            } else {
                context.stopService(Intent(context, WakeWordService::class.java))
                Prefs(context).setWakeWordEnabled(false)
            }
        }

        fun pauseForStt(context: Context) {
            if (_stats.value.isRunning) {
                context.startService(
                    Intent(context, WakeWordService::class.java).apply {
                        action = ACTION_PAUSE_FOR_STT
                    }
                )
            }
        }

        fun resumeAfterStt(context: Context) {
            if (_stats.value.isRunning && _stats.value.isPausedForStt) {
                context.startService(
                    Intent(context, WakeWordService::class.java).apply {
                        action = ACTION_RESUME_AFTER_STT
                    }
                )
            }
        }

        fun markFalseTrigger(context: Context? = null) {
            _stats.update { current ->
                val nextFalse = (current.falseTriggerCount + 1).coerceAtMost(maxOf(current.triggerCount, current.falseTriggerCount + 1))
                current.copy(falseTriggerCount = nextFalse)
            }
            context?.let {
                Prefs(it).appendActionLog(
                    "WAKE_FALSE_TRIGGER",
                    false,
                    "User marked false trigger (false=${_stats.value.falseTriggerCount}/${_stats.value.triggerCount})"
                )
            }
        }
    }
}
