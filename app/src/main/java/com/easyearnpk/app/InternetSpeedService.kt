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
 * Ongoing device-wide internet speed indicator.
 * TrafficStats reports total device traffic, not only Life OS traffic.
 *
 * The status-bar notification icon is rendered dynamically as compact
 * download-speed text (for example, 31K). The notification itself keeps
 * the complete download/upload values.
 */
class InternetSpeedService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastRx = TrafficStats.getTotalRxBytes()
    private var lastTx = TrafficStats.getTotalTxBytes()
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
        startAsForeground(buildNotification("↓ 0 KB/s     ↑ 0 KB/s", "0"))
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
                    "Internet speed meter",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows live device internet download and upload speed"
                    setShowBadge(false)
                }
            )
        }
    }

    private fun updateSpeedNotification() {
        val now = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val elapsed = ((now - lastAt).coerceAtLeast(1L)) / 1000.0
        val down = if (rx >= 0L && lastRx >= 0L) ((rx - lastRx).coerceAtLeast(0L) / elapsed) else 0.0
        val up = if (tx >= 0L && lastTx >= 0L) ((tx - lastTx).coerceAtLeast(0L) / elapsed) else 0.0
        lastRx = rx
        lastTx = tx
        lastAt = now

        val text = "↓ ${formatRate(down)}     ↑ ${formatRate(up)}"
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            buildNotification(text, formatStatusBarRate(down))
        )
    }

    private fun formatRate(bytesPerSecond: Double): String {
        return when {
            bytesPerSecond >= 1024.0 * 1024.0 ->
                String.format(Locale.US, "%.2f MB/s", bytesPerSecond / (1024.0 * 1024.0))
            bytesPerSecond >= 1024.0 ->
                String.format(Locale.US, "%.1f KB/s", bytesPerSecond / 1024.0)
            else -> String.format(Locale.US, "%.0f B/s", bytesPerSecond.coerceAtLeast(0.0))
        }
    }

    /**
     * Keep the status-bar label short enough for the small notification slot:
     * 31K means 31 KB/s, 1.2M means 1.2 MB/s.
     */
    private fun formatStatusBarRate(bytesPerSecond: Double): String {
        return when {
            bytesPerSecond >= 1024.0 * 1024.0 ->
                String.format(Locale.US, "%.1fM", bytesPerSecond / (1024.0 * 1024.0))
            bytesPerSecond >= 1024.0 ->
                String.format(Locale.US, "%.0fK", bytesPerSecond / 1024.0)
            else ->
                String.format(Locale.US, "%.0f", bytesPerSecond.coerceAtLeast(0.0))
        }
    }

    /**
     * Android 6+ allows a bitmap-backed small notification icon. We draw
     * compact text into that icon so System UI can show changing digits in
     * the notification-icon position without an overlay permission.
     */
    private fun createSpeedStatusIcon(label: String): IconCompat {
        val density = resources.displayMetrics.density
        val size = (24f * density).toInt().coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = size * 0.48f
        }

        while (paint.measureText(label) > size * 0.94f && paint.textSize > size * 0.28f) {
            paint.textSize -= size * 0.025f
        }

        val metrics = paint.fontMetrics
        val baseline = size / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(label, size / 2f, baseline, paint)
        return IconCompat.createWithBitmap(bitmap)
    }

    private fun buildNotification(speed: String, statusBarRate: String): Notification {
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
            .setSmallIcon(createSpeedStatusIcon(statusBarRate))
            .setContentTitle("Internet speed • $speed")
            .setContentText("Download and upload speed • Live")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Internet speed • Life OS")
                    .bigText("$speed\\nDownload: ${speed.substringAfter("↓ ").substringBefore("     ↑ ")}\\nUpload: ${speed.substringAfter("↑ ")}\\nLive device-wide network speed")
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
