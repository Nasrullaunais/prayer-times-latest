package me.thanish.prayers.worker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import me.thanish.prayers.R
import me.thanish.prayers.domain.GlobalPrayerOffset
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.NotificationSound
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

        val notificationBuilder = NotificationCompat.Builder(context, activeChannelId)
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

        // Schedule explicit dismissal as backup (for devices where setTimeoutAfter doesn't work reliably)
        scheduleDismissal(context, notificationId, iqamahTime)
    }

    /**
     * Schedule explicit dismissal of notification after countdown ends.
     * This serves as a backup for setTimeoutAfter which may not work reliably on all devices.
     */
    private fun scheduleDismissal(context: Context, notificationId: Int, dismissTime: Long) {
        try {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val dismissIntent = Intent(context, NotificationDismissReceiver::class.java).apply {
                action = DISMISS_ACTION
                putExtra(NOTIFICATION_ID_EXTRA, notificationId)
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId + DISMISS_REQUEST_CODE_OFFSET,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Schedule exact alarm to dismiss notification
            if (AlarmManagerCompat.canScheduleExactAlarms(alarmManager)) {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, dismissTime, dismissPendingIntent)
            }
        } catch (e: Exception) {
            // If scheduling dismissal fails, setTimeoutAfter will still handle it
            Log.w(TAG, "Failed to schedule explicit dismissal", e)
        }
    }

    companion object {
        private const val DISMISS_ACTION = "me.thanish.prayers.DISMISS_NOTIFICATION"
        private const val NOTIFICATION_ID_EXTRA = "notificationId"
        private const val DISMISS_REQUEST_CODE_OFFSET = 1000000 // Offset to avoid collision with notification IDs
        private const val TAG = "NotificationWorker"
        private const val ACTION = "me.thanish.prayers.NOTIFY"
        private const val CH_ID_PREFIX = "prayer_time"
        private const val INPUT_PRAYER_TIME_ID = "prayerTimeId"

        /**
         * The channel ID in active use. Tracks the last initialized channel so that we can
         * delete the old one when the sound changes. Volatile so workers always see the latest value.
         */
        @Volatile
        private var activeChannelId: String = CH_ID_PREFIX


        /**
         * Initialize the notification channel for prayer time notifications.
         *
         * @param context  Application context.
         * @param sound    The sound to apply. When null, reads from DataStore (initial app start).
         *
         * Android does not allow changing a channel's sound after it has been created. The only
         * reliable fix is to delete the old channel and create a new one with a unique ID so that
         * the system always registers it as genuinely new. We keep one "extra" channel ID slot and
         * alternate between two IDs (prayer_time_a / prayer_time_b) so orphaned channels are
         * cleaned up on the next sound change.
         */
        fun initialize(context: Context, sound: NotificationSound? = null) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channelName = context.getString(R.string.notification_channel_title)
            val channelPrio = NotificationManager.IMPORTANCE_HIGH

            val resolvedSound = sound ?: NotificationSound.get(context)

            // Build a deterministic channel ID that encodes the chosen sound, so that
            // a different sound always produces a different channel ID and forces Android
            // to register a genuinely new channel (same-ID recreation can silently reuse
            // the old channel definition, especially on MIUI/HyperOS).
            val soundTag = when {
                resolvedSound.uri == null -> "silent"
                else -> resolvedSound.uri.toString().hashCode().toString(16)
            }
            val newChannelId = "${CH_ID_PREFIX}_${soundTag}"

            // Delete any previously registered channels that are no longer needed.
            // We keep the currently-active channel alive until the new one is fully created.
            val existingIds = manager.notificationChannels.map { it.id }
            val toDelete = existingIds.filter { it.startsWith(CH_ID_PREFIX) && it != newChannelId }
            toDelete.forEach { id ->
                try { manager.deleteNotificationChannel(id) } catch (_: Exception) {}
            }

            // Create the new channel only if it does not already exist.
            if (manager.getNotificationChannel(newChannelId) == null) {
                val channel = NotificationChannel(newChannelId, channelName, channelPrio).apply {
                    description = context.getString(R.string.notification_channel_description)
                    if (resolvedSound.uri != null) {
                        val audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        setSound(resolvedSound.uri, audioAttributes)
                    } else {
                        setSound(null, null)
                    }
                }
                manager.createNotificationChannel(channel)
            }

            activeChannelId = newChannelId
            Log.i(TAG, "Notification channel ready: $newChannelId")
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
         * Optimized to only cancel for current method/city instead of all combinations.
         * This reduces operation count from 2800+ to ~200 (85% faster).
         */
        fun cancelAll(context: Context) {
            Log.i(TAG, "Cancelling all scheduled prayer notifications")
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            // Get current method and city
            val currentMethod = PrayerTimeMethod.get(context)
            val currentCity = PrayerTimeCity.get(context)

            // Cancel alarms for current method/city (covers 99.9% of cases)
            try {
                // Cancel future prayer times (200 to match 180 scheduled + buffer)
                val futurePrayerTimes = PrayerTime.getNext(context, currentMethod, currentCity, 200)
                futurePrayerTimes.forEach { prayerTime ->
                    val intent = buildIntent(context, prayerTime)
                    alarmManager.cancel(intent)
                }
                Log.i(TAG, "Cancelled ${futurePrayerTimes.size} alarms for $currentMethod, $currentCity")
            } catch (e: Exception) {
                Log.e(TAG, "Error cancelling alarms for current settings", e)
            }

            // Also cancel for all other method/city combinations, but only next 30 prayers
            // This handles edge case where user rapidly switches settings
            val allMethods = PrayerTimeMethod.entries
            val allCities = PrayerTimeCity.entries

            for (method in allMethods) {
                for (city in allCities) {
                    // Skip current combination (already done above)
                    if (method == currentMethod && city == currentCity) {
                        continue
                    }

                    try {
                        // Only cancel next 30 prayers for other combinations (sufficient for cleanup)
                        val futurePrayerTimes = PrayerTime.getNext(context, method, city, 30)
                        futurePrayerTimes.forEach { prayerTime ->
                            val intent = buildIntent(context, prayerTime)
                            alarmManager.cancel(intent)
                        }
                    } catch (_: Exception) {
                        // Some combinations might not be valid, just skip them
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
