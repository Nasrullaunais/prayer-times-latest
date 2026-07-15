package me.thanish.prayers.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import java.time.ZonedDateTime

/**
 * Self-rescheduling alarm receiver that periodically refreshes prayer time notifications.
 *
 * Replaces WorkManager-based scheduling because periodic WorkManager workers are
 * deferred by App Standby and Doze on Android 12+. A self-rescheduling AlarmManager
 * alarm using setAlarmClock survives Doze and App Standby reliably and is not
 * subject to the per-app setExactAndAllowWhileIdle quota.
 *
 * Flow:
 * - initialize() / schedule() → schedules 42 prayers (7 days) + next 03:00 daily alarm
 * - onReceive() (daily alarm fires) → re-schedules prayers + next 03:00 alarm
 * - BootReceiver → initialize() → full reschedule after reboot
 */
class SchedulerWorker : BroadcastReceiver() {

    /**
     * Fires daily at 03:00 local to refresh the prayer notification schedule.
     * Wrapped in goAsync so the process is not killed mid-reschedule on aggressive OEMs.
     */
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != ACTION_RESCHEDULE || context == null) return
        val appCtx = context.applicationContext
        goAsync {
            schedule(appCtx, PrayerTimeMethod.get(appCtx), PrayerTimeCity.get(appCtx))
        }
    }

    companion object {
        private const val TAG = "SchedulerWorker"
        private const val DAYS_TO_SCHEDULE = 7
        private const val PRAYERS_TO_SCHEDULE = DAYS_TO_SCHEDULE * 6 // 42
        private const val RESCHEDULE_HOUR_LOCAL = 3
        private const val ACTION_RESCHEDULE = "me.thanish.prayers.RESCHEDULE"
        // Use a high request code well outside PrayerTime ID range to avoid collisions
        private const val RESCHEDULE_REQUEST_CODE = 2_000_000
        private const val RESCHEDULE_SHOW_REQUEST_CODE = 2_000_001

        /**
         * Initialize: schedule upcoming prayers and start the self-rescheduling loop.
         * Called on app launch (MainActivity) and after boot (BootReceiver).
         */
        fun initialize(context: Context) {
            Log.i(TAG, "Initializing scheduler")
            schedule(context, PrayerTimeMethod.get(context), PrayerTimeCity.get(context))
        }

        /**
         * Cancel all old prayer alarms, schedule the next PRAYERS_TO_SCHEDULE prayers,
         * and arm/reset the self-rescheduling alarm that will fire again at 03:00 local.
         *
         * Idempotent — call as often as needed (settings changes, boot, periodic refresh).
         */
        fun schedule(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity) {
            if (!NotificationOffset.isEnabled(context)) {
                Log.i(TAG, "Notifications are disabled — cancelling reschedule alarm")
                cancelRescheduleAlarm(context)
                return
            }

            Log.i(TAG, "Scheduling $PRAYERS_TO_SCHEDULE prayers for $method, $city")

            // Cancel all existing scheduled alarms and active notifications first
            NotificationWorker.cancelAll(context)

            // Schedule new prayer notifications
            PrayerTime.getNext(context, method, city, PRAYERS_TO_SCHEDULE)
                .filter { it.type.shouldNotify() }
                .forEach { NotificationWorker.schedule(context, it) }

            // Arm the next self-reschedule alarm
            scheduleNextDailyReschedule(context)
        }

        /**
         * Arm (or update) a setAlarmClock at 03:00 local that will fire tomorrow to
         * refresh the prayer schedule. Uses setAlarmClock so it survives Doze and is
         * treated as a real alarm by OEMs.
         */
        private fun scheduleNextDailyReschedule(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

            if (!AlarmManagerCompat.canScheduleExactAlarms(alarmManager)) {
                Log.w(TAG, "Cannot schedule exact alarms — reschedule skipped")
                return
            }

            val now = ZonedDateTime.now()
            var next = now
                .withHour(RESCHEDULE_HOUR_LOCAL)
                .withMinute(0)
                .withSecond(0)
                .withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)

            val showIntent = Intent(context, me.thanish.prayers.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val showPendingIntent = PendingIntent.getActivity(
                context,
                RESCHEDULE_SHOW_REQUEST_CODE,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val info = AlarmManager.AlarmClockInfo(
                next.toInstant().toEpochMilli(),
                showPendingIntent
            )

            val opIntent = Intent(context, SchedulerWorker::class.java).apply {
                action = ACTION_RESCHEDULE
            }
            val op = PendingIntent.getBroadcast(
                context,
                RESCHEDULE_REQUEST_CODE,
                opIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(info, op)

            Log.i(TAG, "Daily reschedule set for $next")
        }

        /**
         * Cancel the self-rescheduling alarm. Called when notifications are disabled
         * to prevent pointless wake-ups.
         */
        private fun cancelRescheduleAlarm(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, SchedulerWorker::class.java).apply {
                action = ACTION_RESCHEDULE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                RESCHEDULE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
                Log.i(TAG, "Reschedule alarm cancelled (notifications disabled)")
            }
        }
    }
}
