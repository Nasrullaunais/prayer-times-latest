package me.thanish.prayers.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import me.thanish.prayers.MainActivity
import me.thanish.prayers.R

/**
 * Short-lived foreground service started by BootReceiver to keep the
 * process alive just long enough to rearm all prayer alarms after a
 * device reboot. During early boot Android trims background processes
 * aggressively, and BOOT_COMPLETED receivers are not exempt from that
 * trim — this service holds a foreground slot for as long as the alarm
 * rearm takes.
 *
 * Implementation notes:
 *   1. startForeground() is called in onCreate (before onStartCommand) to
 *      satisfy Android 14+'s 5-second deadline.
 *   2. The rearm work runs on an IO coroutine, not the main thread inside
 *      onStartCommand. AlarmManager.setAlarmClock and
 *      AlarmManager.setExactAndAllowWhileIdle already wake the device past
 *      Doze, so no extra wake lock is required.
 *   3. The service stops itself only after the coroutine finishes rearming
 *      notification and widget alarms.
 *
 * The service runs as a dataSync foreground service type (Android 14+)
 * with a minimal low-priority notification.
 */
class BootForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Must be called within ~5s of service start on Android 14+,
        // so we do it before onStartCommand runs.
        startForeground(NOTIFICATION_ID, buildBootNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val appCtx = applicationContext
        Log.i(TAG, "Boot rearm started")

        serviceScope.launch {
            try {
                SchedulerWorker.initialize(appCtx)
                me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(appCtx)
                Log.i(TAG, "Alarm rearm completed")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to rearm alarms on boot", e)
            } finally {
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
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
            .setSmallIcon(R.drawable.ic_notification)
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
