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
import me.thanish.prayers.domain.GlobalPrayerOffset
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeType
import java.time.LocalDateTime

/**
 * Worker to show a notification with countdown to Iqamah time (10 minutes after Adhan).
 * Uses Android's built-in chronometer for reliable countdown display.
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
     * Create a timer notification for a specific prayer time showing countdown
     */
    private fun doNotify(context: Context, prayerTime: PrayerTime) {
        if (!NotificationOffset.isEnabled(context)) {
            Log.i(TAG, "Notifications are disabled")
            return
        }
        if (PrayerTimeCity.get(context) != prayerTime.city) {
            Log.i(TAG, "Notifications are for a different city (expected: ${PrayerTimeCity.get(context)}, got: ${prayerTime.city})")
            return
        }
        if (PrayerTimeMethod.get(context) != prayerTime.method) {
            Log.i(TAG, "Notifications are for a different method (expected: ${PrayerTimeMethod.get(context)}, got: ${prayerTime.method})")
            return
        }
        Log.i(TAG, "Creating notification for prayer time: $prayerTime")
        val manager = context.getSystemService(NotificationManager::class.java)
        val notificationId = prayerTime.getEpochSeconds()

        // Countdown until 10 minutes after prayer time (Iqamah)
        val iqamahTime = prayerTime.getEpochMilli() + (10 * 60 * 1000L)

        // Auto-dismiss after 10 minutes when countdown reaches zero
        // This prevents countdown from going negative and showing forever
        val dismissTime = iqamahTime
        val notificationExpireMs = dismissTime - System.currentTimeMillis()

        if (notificationExpireMs <= 0) {
            Log.i(TAG, "Notification already expired. Ignoring it.")
            return
        }

        // Format prayer time in 12-hour format
        val formatter = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
        val prayerTimeString = prayerTime.time.toLocalTime().format(formatter)

        val notificationBuilder = NotificationCompat.Builder(context, CH_ID)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setWhen(iqamahTime)
            .setTimeoutAfter(notificationExpireMs)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notification_title, prayerTime.type.getLabel(context)))
            .setContentText("Countdown to Iqamah")
            .setSubText(prayerTimeString)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(context.getString(R.string.notification_body, prayerTime.type.getLabel(context), prayerTimeString))
                .setBigContentTitle(context.getString(R.string.notification_title, prayerTime.type.getLabel(context)))
                .setSummaryText(context.getString(R.string.notification_expanded_title))
            )
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)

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
         * Cancel all scheduled prayer notifications and clear active notifications.
         * This should be called before rescheduling to prevent duplicate notifications.
         *
         * This is especially important when user changes prayer calculation method or city,
         * as the old scheduled alarms with different prayer times need to be cancelled.
         */
        fun cancelAll(context: Context) {
            Log.i(TAG, "Cancelling all scheduled prayer notifications")
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            // Get all possible enum values
            val methods = PrayerTimeMethod.entries
            val cities = PrayerTimeCity.entries

            // Cancel pending alarms for all method/city combinations
            // We need to do this because when user changes method or city,
            // the old alarms (with different prayer times) are still scheduled
            for (method in methods) {
                for (city in cities) {
                    try {
                        // Cancel future prayer times (next 20 prayers should be enough)
                        val futurePrayerTimes = PrayerTime.getNext(context, method, city, 20)
                        futurePrayerTimes.forEach { prayerTime ->
                            val intent = buildIntent(context, prayerTime)
                            alarmManager.cancel(intent)
                        }
                    } catch (e: Exception) {
                        // Some combinations might not be valid, just skip them
                        Log.w(TAG, "Error cancelling alarms for $method, $city", e)
                    }
                }
            }

            // Clear all active notifications
            notificationManager.cancelAll()
            Log.i(TAG, "All scheduled alarms and active notifications cancelled")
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
         * Notification time = Prayer time + global offset + prayer-specific offset
         * Global offset: -10 to +10 minutes (negative = before, positive = after)
         * Prayer-specific offset: -30 to +30 for Fajr, -10 to +10 for others
         */
        private fun getNotificationTime(context: Context, prayerTime: PrayerTime): Long {
            val globalOffset = GlobalPrayerOffset.get(context)
            val prayerOffsets = PrayerNotificationOffsets.get(context)
            val prayerSpecificOffset = prayerOffsets.getOffset(prayerTime.type)

            // Calculate total offset in milliseconds
            val totalOffsetMs = (globalOffset.offset + prayerSpecificOffset) * 60 * 1000L

            // Notification time = Prayer time + total offset
            val timestamp = prayerTime.getEpochMilli() + totalOffsetMs

            // If time is in the past, schedule for 5 seconds from now
            if (timestamp < System.currentTimeMillis()) {
                return System.currentTimeMillis() + 1000 * 5
            }
            return timestamp
        }
    }
}
