package com.easyearnpk.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import java.util.Locale

/**
 * Ongoing device-wide download speed indicator.
 * TrafficStats reports total device traffic, not only Life OS traffic.
 */
class InternetSpeedService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastRx = TrafficStats.getTotalRxBytes()
    private var lastAt = System.currentTimeMillis()

    private val updateTask = object : Runnable {
        override fun run() {
            updateSpeedNotification()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startAsForeground(buildNotification("0 KB/s", "0", "KB/s"))
        handler.post(updateTask)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Internet download speed",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows live device download speed"
                    setShowBadge(false)
                }
            )
        }
    }

    private fun updateSpeedNotification() {
        val now = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes()
        val elapsed = ((now - lastAt).coerceAtLeast(1L)) / 1000.0
        val down = if (rx >= 0L && lastRx >= 0L) {
            (rx - lastRx).coerceAtLeast(0L) / elapsed
        } else {
            0.0
        }
        lastRx = rx
        lastAt = now

        val fullRate = formatRate(down)
        val (number, unit) = formatStatusBarRate(down)
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            buildNotification(fullRate, number, unit)
        )
    }

    private fun formatRate(bytesPerSecond: Double): String {
        return when {
            bytesPerSecond >= 1024.0 * 1024.0 ->
                String.format(Locale.US, "%.1f MB/s", bytesPerSecond / (1024.0 * 1024.0))
            bytesPerSecond >= 1024.0 ->
                String.format(Locale.US, "%.0f KB/s", bytesPerSecond / 1024.0)
            else ->
                String.format(Locale.US, "%.0f B/s", bytesPerSecond.coerceAtLeast(0.0))
        }
    }

    /**
     * Split the status-bar label into a large value and a smaller unit line.
     * Examples: 31 / KB/s, 1.2 / MB/s.
     */
    private fun formatStatusBarRate(bytesPerSecond: Double): Pair<String, String> {
        return when {
            bytesPerSecond >= 1024.0 * 1024.0 ->
                Pair(
                    String.format(Locale.US, "%.1f", bytesPerSecond / (1024.0 * 1024.0)),
                    "MB/s"
                )
            bytesPerSecond >= 1024.0 ->
                Pair(String.format(Locale.US, "%.0f", bytesPerSecond / 1024.0), "KB/s")
            else ->
                Pair(String.format(Locale.US, "%.0f", bytesPerSecond.coerceAtLeast(0.0)), "B/s")
        }
    }

    /**
     * Draw a two-line, bitmap-backed small notification icon:
     * larger speed value on top and its unit underneath.
     */
    private fun createSpeedStatusIcon(number: String, unit: String): IconCompat {
        val density = resources.displayMetrics.density
        // A little extra source resolution helps the two lines remain crisp
        // when Android scales the small icon into the status-bar slot.
        val size = (32f * density).toInt().coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = size * 0.88f
        }
        while (numberPaint.measureText(number) > size * 0.96f &&
            numberPaint.textSize > size * 0.66f
        ) {
            numberPaint.textSize -= size * 0.02f
        }

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = size * if (unit == "KB/s") 0.40f else 0.48f
        }
        while (unitPaint.measureText(unit) > size * 0.96f &&
            unitPaint.textSize > size * 0.38f
        ) {
            unitPaint.textSize -= size * 0.01f
        }

        val numberMetrics = numberPaint.fontMetrics
        val numberBaseline = size * 0.31f -
            (numberMetrics.ascent + numberMetrics.descent) / 2f
        val unitMetrics = unitPaint.fontMetrics
        val unitBaseline = size * 0.82f -
            (unitMetrics.ascent + unitMetrics.descent) / 2f

        canvas.drawText(number, size / 2f, numberBaseline, numberPaint)
        canvas.drawText(unit, size / 2f, unitBaseline, unitPaint)

        return IconCompat.createWithBitmap(bitmap)
    }

    private fun buildNotification(
        fullRate: String,
        statusBarNumber: String,
        statusBarUnit: String
    ): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            4102,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopService = PendingIntent.getService(
            this,
            4103,
            Intent(this, InternetSpeedService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(createSpeedStatusIcon(statusBarNumber, statusBarUnit))
            .setContentTitle("Download speed • $fullRate")
            .setContentText("Live incoming internet speed")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Internet download speed • Life OS")
                    .bigText("Download: $fullRate\\nLive device-wide incoming network speed")
            )
            .setContentIntent(openApp)
            .addAction(0, "Stop", stopService)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(updateTask)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.easyearnpk.app.INTERNET_SPEED_START"
        const val ACTION_STOP = "com.easyearnpk.app.INTERNET_SPEED_STOP"
        private const val CHANNEL_ID = "life_os_speed_meter"
        private const val NOTIFICATION_ID = 4101
    }
}
