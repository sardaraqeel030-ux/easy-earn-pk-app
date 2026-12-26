package com.easyearnpk.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.Locale

/**
 * Ongoing device-wide internet speed indicator.
 * TrafficStats reports total device traffic, not only Life OS traffic.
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
        startAsForeground(buildNotification("↓ 0 KB/s     ↑ 0 KB/s"))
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
            buildNotification(text)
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

    private fun buildNotification(speed: String): Notification {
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
            .setSmallIcon(R.drawable.ic_speed_meter)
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
