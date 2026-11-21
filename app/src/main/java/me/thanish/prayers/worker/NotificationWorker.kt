package me.thanish.prayers.worker

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import me.thanish.prayers.R
import me.thanish.prayers.domain.GlobalPrayerOffset
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.NotificationSound
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeType
import me.thanish.prayers.domain.ScheduledAlarms
import java.time.LocalDateTime

/**
 * NotificationWorker — BroadcastReceiver that fires at each scheduled prayer time
 * to post the iqamah-countdown notification.
 *
 * Uses Android's built-in Chronometer in countdown mode so the ticker runs
 * entirely in the system UI process — no background work, no wakelock.
 *
 * Key reliability fixes (Android 14):
 *  - Notifications use setAlarmClock (via SchedulerWorker) so they survive Doze.
 *  - The channel id is derived from stored settings on every post, so it is correct
 *    even when the alarm cold-starts the process (see [resolveChannelId]).
 *  - Dismissal backup uses setExactAndAllowWhileIdle (RTC_WAKEUP) so the alarm
 *    wakes the device from Doze to dismiss stale notifications.
 *  - setTimeoutAfter is also set as a belt-and-suspenders in case the dismiss
 *    alarm itself is delayed.
 */
class NotificationWorker : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val prayerTimeId = intent?.getStringExtra(INPUT_PRAYER_TIME_ID) ?: return
        val prayerTime = PrayerTime.fromStringId(prayerTimeId) ?: return

        // doNotify makes several blocking DataStore reads. When the alarm cold-starts the
        // process those hit disk, so they must not run on the receiver's main thread.
        val appCtx = context.applicationContext
        goAsync { doNotify(appCtx, prayerTime) }
    }

    internal fun doNotify(context: Context, prayerTime: PrayerTime) {
        if (!NotificationOffset.isEnabled(context)) {
            Log.i(TAG, "Notifications are disabled — skipping")
            return
        }
        if (PrayerTimeCity.get(context) != prayerTime.city) {
            Log.i(TAG, "City mismatch (expected: ${PrayerTimeCity.get(context)}, got: ${prayerTime.city}) — skipping")
            return
        }
        if (PrayerTimeMethod.get(context) != prayerTime.method) {
            Log.i(TAG, "Method mismatch (expected: ${PrayerTimeMethod.get(context)}, got: ${prayerTime.method}) — skipping")
            return
        }

        // Android 13+ runtime POST_NOTIFICATIONS check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS not granted — cannot post notification for $prayerTime")
                return
            }
        }

        Log.i(TAG, "Creating notification for prayer time: $prayerTime")
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val notificationId = prayerTime.getEpochSeconds()

        // Iqamah = adhan + 10 min — this is the countdown target and auto-dismiss time.
        val iqamahTime = prayerTime.getEpochMilli() + (10 * 60 * 1000L)

        // Skip if the iqamah window has already passed (e.g. delayed delivery).
        val notificationExpireMs = iqamahTime - System.currentTimeMillis()
        if (notificationExpireMs <= 0) {
            Log.i(TAG, "Notification already expired — skipping")
            return
        }

        // Format prayer time in 12-hour format
        val formatter = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
        val prayerTimeString = prayerTime.time.toLocalTime().format(formatter)
        val prayerLabel = prayerTime.type.getLabel(context)

        // Tap notification → open app
        val openAppIntent = Intent(context, me.thanish.prayers.MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openAppPi = PendingIntent.getActivity(
            context,
            notificationId xor 0x1A1A0000.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action pending intent
        val dismissIntent = Intent(context, NotificationDismissReceiver::class.java).apply {
            action = DISMISS_ACTION
            putExtra(NOTIFICATION_ID_EXTRA, notificationId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            context,
            notificationId + DISMISS_REQUEST_CODE_OFFSET,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(context, resolveChannelId(context))
            // Chronometer in countdown mode — ticks in the system UI process, zero battery cost.
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setWhen(iqamahTime)
            // Belt-and-suspenders: auto-remove after countdown ends, even if dismiss alarm is delayed.
            .setTimeoutAfter(notificationExpireMs)
            // Must be one colour: Android shows the full-colour app icon as a blob.
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_title, prayerLabel))
            .setContentText("Countdown to Iqamah")
            .setSubText(prayerTimeString)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.notification_body, prayerLabel, prayerTimeString))
                    .setBigContentTitle(context.getString(R.string.notification_title, prayerLabel))
                    .setSummaryText(context.getString(R.string.notification_expanded_title))
            )
            // Ongoing = false so the user can swipe it away.
            .setOngoing(false)
            // Only alert (sound/vibrate) on first post, not on subsequent updates.
            .setOnlyAlertOnce(true)
            // High priority — exempt from notification throttling on Android 14.
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            // Open app on tap.
            .setContentIntent(openAppPi)
            // Auto-cancel when tapped.
            .setAutoCancel(true)
            // Explicit dismiss action in the notification shade.
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(android.R.string.cancel),
                dismissPi
            )

        manager.notify(notificationId, notificationBuilder.build())
        Log.i(TAG, "Notification posted: id=$notificationId, expires in ${notificationExpireMs / 1000}s")

        // Schedule explicit dismiss backup for devices where setTimeoutAfter is unreliable.
        scheduleDismissal(context, notificationId, iqamahTime)
    }

    companion object {
        private const val DISMISS_ACTION = "me.thanish.prayers.DISMISS_NOTIFICATION"
        private const val NOTIFICATION_ID_EXTRA = "notificationId"
        private const val DISMISS_REQUEST_CODE_OFFSET = 1_000_000
        private const val TAG = "NotificationWorker"
        private const val ACTION = "me.thanish.prayers.NOTIFY"
        private const val CH_ID_PREFIX = "prayer_time"
        private const val INPUT_PRAYER_TIME_ID = "prayerTimeId"

        /**
         * Resolve the notification channel id for the currently selected sound, creating the
         * channel if it does not exist yet. Returns the id to post with.
         *
         * The id must be derived here rather than cached in a field. Alarms usually fire into
         * a cold process — there is no Application subclass, so nothing else runs first — and
         * a cached id would still hold its default. Posting to a channel that was never created
         * makes NotificationManagerService drop the notification silently, with no exception
         * and no clue in the app's own logs.
         *
         * Android does not allow changing a channel's sound after creation, so the sound is
         * encoded into the id: a different sound always produces a different channel id and
         * forces the system to register a genuinely new channel. Old channels are left
         * orphaned (the user can remove them from system settings) — deleting them would
         * reset any user-customised importance/sound settings.
         */
        @Synchronized
        fun resolveChannelId(context: Context, sound: NotificationSound? = null): String {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channelName = context.getString(R.string.notification_channel_title)
            val channelPrio = NotificationManager.IMPORTANCE_HIGH

            val resolvedSound = sound ?: NotificationSound.get(context)

            val soundTag = when {
                resolvedSound.uri == null -> "silent"
                else -> resolvedSound.uri.toString().hashCode().toString(16)
            }
            val channelId = "${CH_ID_PREFIX}_${soundTag}"

            if (manager.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(channelId, channelName, channelPrio).apply {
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
                Log.i(TAG, "Notification channel created: $channelId")
            }

            return channelId
        }

        /**
         * Initialize the notification channel for prayer time notifications.
         * Called from the UI when the app starts or the user picks a new sound.
         */
        fun initialize(context: Context, sound: NotificationSound? = null) {
            val channelId = resolveChannelId(context, sound)
            Log.i(TAG, "Notification channel ready: $channelId (enabled=${NotificationOffset.isEnabled(context)})")
        }

        /**
         * Schedule a notification for a specific prayer time using setAlarmClock.
         * setAlarmClock is Doze-exempt and has no per-app quota.
         *
         * The offsets are parameters rather than reads because the caller schedules dozens of
         * prayers in one pass and every read is a blocking DataStore hit.
         *
         * Returns the PendingIntent request code that was armed, or null if nothing was armed.
         */
        fun schedule(
            context: Context,
            prayerTime: PrayerTime,
            globalOffset: GlobalPrayerOffset = GlobalPrayerOffset.get(context),
            prayerOffsets: PrayerNotificationOffsets = PrayerNotificationOffsets.get(context)
        ): Int? {
            Log.i(TAG, "Scheduling notification for prayer time: $prayerTime")
            val totalOffsetMs =
                (globalOffset.offset + prayerOffsets.getOffset(prayerTime.type)) * 60 * 1000L
            return armAlarm(context, prayerTime, prayerTime.getEpochMilli() + totalOffsetMs)
        }

        /**
         * Cancel every prayer alarm this app armed.
         *
         * Uses the ids recorded in [ScheduledAlarms] rather than ids recomputed from the
         * current settings — the settings screen persists a new city/method before it
         * reschedules, so recomputed ids would not match the alarms actually armed for the
         * previous configuration and those alarms would leak.
         *
         * Active notifications are deliberately left alone; use [clearActiveNotifications]
         * when the intent is to remove them.
         */
        fun cancelAll(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val ids = ScheduledAlarms.get(context)

            var cancelled = 0
            ids.forEach { id ->
                // Extras are ignored when matching PendingIntents, so action + component is
                // enough to find the one that was armed. FLAG_NO_CREATE so we never create a
                // PendingIntent just to cancel it.
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    id,
                    Intent(context, NotificationWorker::class.java).apply { action = ACTION },
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                    pendingIntent.cancel()
                    cancelled++
                }
            }

            ScheduledAlarms.clear(context)
            Log.i(TAG, "Cancelled $cancelled of ${ids.size} scheduled prayer alarms")
        }

        /**
         * Dismiss every notification this app has posted. Only for when the user turns
         * notifications off — a routine reschedule must not wipe a live countdown.
         */
        fun clearActiveNotifications(context: Context) {
            val notificationManager =
                context.getSystemService(NotificationManager::class.java) ?: return
            notificationManager.cancelAll()
            Log.i(TAG, "Active notifications cleared")
        }

        /**
         * Schedule a test notification [delay] minutes from now.
         *
         * Deliberately bypasses the global and prayer-specific offsets: applying them would
         * shift the alarm by up to ten minutes in either direction, so "1 minute" would not
         * mean one minute and the test would prove nothing.
         */
        fun scheduleTestNotification(context: Context, delay: Long) {
            Log.i(TAG, "Scheduling test notification with $delay minute delay")
            val testPrayerTime = PrayerTime(
                method = PrayerTimeMethod.get(context),
                city = PrayerTimeCity.get(context),
                type = PrayerTimeType.asr,
                time = LocalDateTime.now().plusMinutes(delay).withSecond(0).withNano(0)
            )
            armAlarm(context, testPrayerTime, testPrayerTime.getEpochMilli())
        }

        /**
         * Arm the alarm that fires this receiver for [prayerTime] at [triggerTime].
         * If the trigger time has already passed, fires 5 seconds from now instead.
         *
         * Returns the request code that was armed, or null if no alarm API succeeded.
         */
        private fun armAlarm(context: Context, prayerTime: PrayerTime, triggerTime: Long): Int? {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return null
            val requestCode = prayerTime.getIntId()
            val alarmIntent = buildIntent(context, prayerTime, requestCode)
            val at = if (triggerTime < System.currentTimeMillis()) {
                System.currentTimeMillis() + 5_000L
            } else {
                triggerTime
            }

            // showIntent for AlarmClockInfo: tapping the status-bar clock icon opens the app.
            val showIntent = Intent(context, me.thanish.prayers.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode xor 0x5A5A0000.toInt(),
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val info = AlarmManager.AlarmClockInfo(at, showPendingIntent)
            try {
                alarmManager.setAlarmClock(info, alarmIntent)
                return requestCode
            } catch (e: SecurityException) {
                // setAlarmClock doesn't normally require SCHEDULE_EXACT_ALARM on API 31+,
                // but some OEMs enforce it anyway. Fall back gracefully.
                Log.w(TAG, "setAlarmClock denied for $prayerTime, trying setExactAndAllowWhileIdle", e)
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent)
                    return requestCode
                } catch (e2: Exception) {
                    Log.e(TAG, "All alarm APIs failed for $prayerTime", e2)
                    return null
                }
            }
        }

        private fun buildIntent(
            context: Context,
            prayerTime: PrayerTime,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, NotificationWorker::class.java).apply {
                action = ACTION
                putExtra(INPUT_PRAYER_TIME_ID, prayerTime.getStringId())
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * Schedule an explicit dismissal alarm for the notification.
         *
         * This is a backup for setTimeoutAfter(), which is not guaranteed on all
         * devices (particularly MIUI/HyperOS). Uses setExactAndAllowWhileIdle with
         * RTC_WAKEUP so it wakes the device from Doze to dismiss the notification.
         * Without RTC_WAKEUP, the alarm may be deferred indefinitely in deep Doze,
         * leaving a stale countdown notification visible for hours.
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

                // RTC_WAKEUP: wakes device from Doze so stale notifications are dismissed
                // promptly even when the screen is off (e.g. overnight Fajr notification).
                // setExactAndAllowWhileIdle: fires even in Doze (within throttle window).
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        dismissTime,
                        dismissPendingIntent
                    )
                } catch (e: SecurityException) {
                    // Quota exceeded or permission denied — use inexact as last resort.
                    Log.w(TAG, "setExactAndAllowWhileIdle denied for dismiss, using inexact", e)
                    alarmManager.set(AlarmManager.RTC_WAKEUP, dismissTime, dismissPendingIntent)
                }
            } catch (e: Exception) {
                // Non-fatal: setTimeoutAfter will still handle auto-dismiss.
                Log.w(TAG, "Failed to schedule explicit dismissal backup", e)
            }
        }
    }
}
