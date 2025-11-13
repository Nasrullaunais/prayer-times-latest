package me.thanish.prayers.worker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import me.thanish.prayers.R
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeType
import java.time.LocalDateTime

/**
 * Worker to show a notification before Iqamah time (which is 10 minutes after Adhan).
 * The notification shows at (Adhan + 10 mins - offset) and counts down to Iqamah time.
 */
class NotificationWorker : BroadcastReceiver() {
    /**
     * Runs at the scheduled time to show the notification
     */
    override fun onReceive(context: Context?, intent: Intent?) {
        val prayerTimeId = intent?.getStringExtra(INPUT_PRAYER_TIME_ID) ?: return
        val prayerTime = PrayerTime.fromStringId(prayerTimeId) ?: return
        doNotify(context!!, prayerTime)
    }

    /**
     * Create a timer notification for a specific prayer time showing countdown to Iqamah
     */
    private fun doNotify(context: Context, prayerTime: PrayerTime) {
        if (!NotificationOffset.isEnabled(context)) {
            Log.i(TAG, "Notifications are disabled")
            return
        }
        if (PrayerTimeCity.get(context) != prayerTime.city) {
            Log.i(TAG, "Notifications are for a different city")
            return
        }
        Log.i(TAG, "Creating notification for prayer time: $prayerTime")
        val manager = context.getSystemService(NotificationManager::class.java)
        val notificationId = prayerTime.getEpochSeconds()
        val iqamahTime = getIqamahTime(prayerTime)
        val notificationExpiresIn = getNotificationExpireTime(iqamahTime)
        if (notificationExpiresIn <= 0.toLong()) {
            Log.i(TAG, "Notification already expired. Ignoring it.")
            return
        }

        // Format prayer time in 12-hour format
        val formatter = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
        val prayerTimeString = prayerTime.time.toLocalTime().format(formatter)

        val notificationBuilder = NotificationCompat.Builder(context, CH_ID)
            .setUsesChronometer(true)
            .setShowWhen(true)
            .setWhen(iqamahTime)
            .setTimeoutAfter(notificationExpiresIn)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notification_title, prayerTime.type.getLabel(context)))
            .setContentText(context.getString(R.string.notification_body, prayerTime.type.getLabel(context), prayerTimeString))

        manager.notify(notificationId, notificationBuilder.build())
    }

    companion object {
        private const val TAG = "NotificationWorker"
        private const val ACTION = "me.thanish.prayers.NOTIFY"
        private const val CH_ID = "prayer_time"
        private const val INPUT_PRAYER_TIME_ID = "prayerTimeId"


        /**
         * Initialize the notification channel for prayer time notifications.
         */
        fun initialize(context: Context) {
            // Create the notification channel
            val manager = context.getSystemService(NotificationManager::class.java)
            val channelName = context.getString(R.string.notification_channel_title)
            val channelPrio = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CH_ID, channelName, channelPrio).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            // Create the notification channel
            manager.createNotificationChannel(channel)
        }

        /**
         * Schedule a notification for a specific prayer time.
         */
        fun schedule(context: Context, prayerTime: PrayerTime) {
            Log.i(TAG, "Scheduling notification for prayer time: $prayerTime")
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val alarmIntent = buildIntent(context, prayerTime)
            if (!AlarmManagerCompat.canScheduleExactAlarms(alarmManager)) {
                Log.w(TAG, "Cannot schedule exact alarms")
                return
            }
            AlarmManagerCompat.setAlarmClock(
                alarmManager,
                getNotificationTime(context, prayerTime),
                alarmIntent,
                alarmIntent
            )
        }

        /**
         * Schedule a test notification for a testing prayer time.
         * Only used for testing scheduling notifications.
         */
        fun scheduleTestNotification(context: Context, delay: Long) {
            Log.i(TAG, "Scheduling test notification with a $delay minutes delay")
            val testPrayerTime = PrayerTime(
                method = PrayerTimeMethod.get(context),
                city = PrayerTimeCity.get(context),
                type = PrayerTimeType.asr,
                time = LocalDateTime.now().plusMinutes(delay).withSecond(0).withNano(0)
            )
            schedule(context, testPrayerTime)
        }

        /**
         * Helper function to build a notification worker for a specific prayer time.
         */
        private fun buildIntent(context: Context, prayerTime: PrayerTime): PendingIntent {
            val intent = Intent(context, NotificationWorker::class.java).apply {
                action = ACTION
                putExtra(INPUT_PRAYER_TIME_ID, prayerTime.getStringId())
            }
            return PendingIntent.getBroadcast(
                context,
                prayerTime.getIntId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * Helper function to get the notification time for a prayer.
         * Notification time = Adhan time + IQAMAH_OFFSET - user's offset setting - prayer-specific offset
         */
        private fun getNotificationTime(context: Context, prayerTime: PrayerTime): Long {
            val offset = NotificationOffset.get(context)
            val prayerOffsets = PrayerNotificationOffsets.get(context)
            val prayerSpecificOffset = prayerOffsets.getOffset(prayerTime.type)

            // Base time is: Adhan + IQAMAH_OFFSET - global offset - prayer-specific offset (in minutes)
            val timestamp = prayerTime.getEpochMilli() + offset.getMilli() - (prayerSpecificOffset * 60 * 1000L)
            if (timestamp < System.currentTimeMillis()) {
                return System.currentTimeMillis() + 1000 * 5
            }
            return timestamp
        }

        /**
         * Helper function to get Iqamah time (10 minutes after Adhan).
         */
        private fun getIqamahTime(prayerTime: PrayerTime): Long {
            return prayerTime.getEpochMilli() + (NotificationOffset.IQAMAH_OFFSET_MINUTES * 60 * 1000L)
        }

        /**
         * Helper function to get the expire time for the notification worker.
         * Returns the duration until the notification expires in milliseconds.
         * Notification expires at Iqamah time.
         */
        private fun getNotificationExpireTime(iqamahTime: Long): Long {
            val currentTimestamp = System.currentTimeMillis()
            if (iqamahTime <= currentTimestamp) {
                return 0
            }
            return iqamahTime - currentTimestamp
        }
    }
}
