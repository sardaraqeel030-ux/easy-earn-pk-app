package com.easyearnpk.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.util.Locale
import kotlin.math.roundToInt

/** User-enabled floating display of real device-wide download throughput. */
class FloatingSpeedService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var lastRx = TrafficStats.getTotalRxBytes()
    private var lastAt = System.currentTimeMillis()

    private val updater = object : Runnable {
        override fun run() {
            updateSpeed()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(4104, notification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
        handler.post(updater)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) stopSelf()
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, "Floating speed meter", NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false); description = "Keeps the floating live download speed visible" })
        }
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_speed_meter)
            .setContentTitle("Floating internet speed is active")
            .setContentText("Live download speed is shown on your screen")
            .setOngoing(true).setSilent(true)
            .build()

    private fun showBubble() {
        val label = TextView(this).apply {
            text = "0 KB/s"
            textSize = 13f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 31, 55))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.rgb(49, 211, 164))
            }
            elevation = dp(8).toFloat()
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(100)
        }
        label.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = layout.x; startY = layout.y
                        touchX = event.rawX; touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        layout.x = startX + (touchX - event.rawX).roundToInt()
                        layout.y = startY + (event.rawY - touchY).roundToInt()
                        try { windowManager.updateViewLayout(v, layout) } catch (_: Exception) {}
                        return true
                    }
                }
                return true
            }
        })
        try {
            windowManager.addView(label, layout)
            bubble = label
            params = layout
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun updateSpeed() {
        val now = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes()
        val elapsed = ((now - lastAt).coerceAtLeast(1L)) / 1000.0
        val rate = if (rx >= 0L && lastRx >= 0L) ((rx - lastRx).coerceAtLeast(0L) / elapsed) else 0.0
        lastRx = rx
        lastAt = now
        bubble?.text = formatRate(rate)
    }

    private fun formatRate(bytes: Double): String = when {
        bytes >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB/s", bytes / (1024.0 * 1024.0))
        bytes >= 1024.0 -> String.format(Locale.US, "%.0f KB/s", bytes / 1024.0)
        else -> String.format(Locale.US, "%.0f B/s", bytes.coerceAtLeast(0.0))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(updater)
        try { bubble?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.easyearnpk.app.FLOATING_SPEED_START"
        const val ACTION_STOP = "com.easyearnpk.app.FLOATING_SPEED_STOP"
        private const val CHANNEL = "life_os_floating_speed"
    }
}
