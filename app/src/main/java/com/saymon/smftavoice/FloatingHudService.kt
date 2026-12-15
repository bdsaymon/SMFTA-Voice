package com.saymon.smftavoice

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.app.NotificationCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Floating HUD Overlay Service (Phase 1 — Section 3.1, 7.4, 8):
 * - Runs as foregroundServiceType="specialUse" with persistent Stop notification.
 * - Renders an original draggable terracotta orb over other apps (SYSTEM_ALERT_WINDOW).
 * - Tap -> launches MainActivity with EXTRA_AUTO_LISTEN = true (does NOT open mic inside service).
 * - Long-press -> closes HUD cleanly and updates Prefs.
 */
class FloatingHudService : Service() {

    private var windowManager: WindowManager? = null
    private var hudView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_HUD) {
            stopHudAndSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            Prefs(this).setFloatingHudEnabled(false)
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()
        if (hudView == null) {
            attachFloatingOrb()
        }
        Prefs(this).setFloatingHudEnabled(true)
        _isRunning.value = true
        return START_STICKY
    }

    override fun onDestroy() {
        detachFloatingOrb()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.hud_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.hud_notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingHudService::class.java).apply {
            action = ACTION_STOP_HUD
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.hud_notification_title))
            .setContentText(getString(R.string.hud_notification_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.hud_action_stop), stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachFloatingOrb() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val orbSizePx = dpToPx(58)
        val container = FrameLayout(this).apply {
            contentDescription = getString(R.string.hud_orb_cd)
            isClickable = true
            isFocusable = true
            elevation = dpToPx(8).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF262421"))
                setStroke(dpToPx(3), Color.parseColor("#FFD97757"))
            }
        }

        val iconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
            scaleType = ImageView.ScaleType.CENTER_CROP
            val pad = dpToPx(4)
            setPadding(pad, pad, pad, pad)
        }
        container.addView(
            iconView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val params = WindowManager.LayoutParams(
            orbSizePx,
            orbSizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dpToPx(16)
            y = dpToPx(240)
        }
        layoutParams = params

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        var longPressFired = false

        val longPressRunnable = Runnable {
            longPressFired = true
            stopHudAndSelf()
        }

        container.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    longPressFired = false
                    view.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start()
                    mainHandler.postDelayed(longPressRunnable, longPressTimeout)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                        mainHandler.removeCallbacks(longPressRunnable)
                    }
                    if (isDragging) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        runCatching { wm.updateViewLayout(view, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                    if (!isDragging && !longPressFired) {
                        launchMainActivityAndListen()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                    true
                }

                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            hudView = container
        }.onFailure {
            stopHudAndSelf()
        }
    }

    private fun detachFloatingOrb() {
        mainHandler.removeCallbacksAndMessages(null)
        hudView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        hudView = null
        layoutParams = null
    }

    private fun launchMainActivityAndListen() {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_HUD_TRIGGER_LISTEN
            putExtra(EXTRA_AUTO_LISTEN, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun stopHudAndSelf() {
        Prefs(this).setFloatingHudEnabled(false)
        _isRunning.value = false
        detachFloatingOrb()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun dpToPx(dp: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()

    companion object {
        private const val CHANNEL_ID = "smfta_floating_hud_channel"
        private const val NOTIFICATION_ID = 4101

        const val ACTION_STOP_HUD = "com.saymon.smftavoice.ACTION_STOP_HUD"
        const val ACTION_HUD_TRIGGER_LISTEN = "com.saymon.smftavoice.ACTION_HUD_TRIGGER_LISTEN"
        const val EXTRA_AUTO_LISTEN = "extra_auto_listen"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, FloatingHudService::class.java)
            context.startForegroundService(intent)
            return true
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingHudService::class.java).apply {
                action = ACTION_STOP_HUD
            }
            if (_isRunning.value) {
                context.startService(intent)
            } else {
                context.stopService(Intent(context, FloatingHudService::class.java))
                Prefs(context).setFloatingHudEnabled(false)
            }
        }
    }
}
