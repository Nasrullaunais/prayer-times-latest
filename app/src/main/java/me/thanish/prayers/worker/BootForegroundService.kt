package me.thanish.prayers.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import me.thanish.prayers.MainActivity
import me.thanish.prayers.R
import kotlin.concurrent.thread

/**
 * Short-lived foreground service started by BootReceiver to keep the
 * process alive just long enough to rearm all prayer alarms after a
 * device reboot. During early boot Android trims background processes
 * aggressively, and BOOT_COMPLETED receivers are not exempt from that
 * trim — this service holds a foreground slot for ~1 second while the
 * alarm rearm completes.
 *
 * The service runs as a dataSync foreground service type (Android 14+)
 * with a minimal low-priority notification. It stops itself as soon as
 * SchedulerWorker.initialize completes.
 */
class BootForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildBootNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val appCtx = applicationContext
        // Offload to a thread so the service doesn't block on alarm setup,
        // but keep the service alive until the work is done.
        thread(name = "BootAlarmRearm") {
            try {
                Log.i(TAG, "Rearming alarms after boot")
                SchedulerWorker.initialize(appCtx)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to rearm alarms on boot", e)
            } finally {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun buildBootNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(BOOT_CHANNEL_ID) == null
        ) {
            val channel = NotificationChannel(
                BOOT_CHANNEL_ID,
                "Boot rearm",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Short-lived channel used only during boot alarm rearm"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, BOOT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Re-arming prayer alarms")
            .setContentText("This notification will disappear in a moment.")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .build()
    }

    companion object {
        private const val TAG = "BootForegroundService"
        private const val NOTIFICATION_ID = 8100
        private const val BOOT_CHANNEL_ID = "boot_rearm"
    }
}
