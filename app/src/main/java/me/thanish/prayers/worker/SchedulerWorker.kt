package me.thanish.prayers.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import me.thanish.prayers.domain.GlobalPrayerOffset
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.ScheduledAlarms
import java.time.ZonedDateTime

/**
 * Self-rescheduling alarm receiver that periodically refreshes prayer time notifications.
 *
 * Primary mechanism: a setAlarmClock alarm fires daily at 03:00 local to reschedule
 * the next 7 days of prayer notifications. setAlarmClock is Doze-exempt and quota-free,
 * making it far more reliable than a WorkManager periodic task on Android 12+.
 *
 * Safety net: a WorkManager OneTimeWorkRequest is queued after each reschedule to run
 * ~15 minutes later. If the 03:00 alarm fires but the broadcast dies before completing
 * (aggressive OEM process kill), WorkManager retries the reschedule.
 *
 * Direct Boot: responds to LOCKED_BOOT_COMPLETED so alarms are rearmed before the
 * user's first unlock — critical for Fajr notifications on a freshly rebooted device.
 * (The class must also be android:directBootAware="true" in the manifest.)
 */
class SchedulerWorker : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val appCtx = context.applicationContext

        when (intent?.action) {
            ACTION_RESCHEDULE -> {
                Log.i(TAG, "Daily reschedule alarm fired")
                goAsync {
                    schedule(appCtx, PrayerTimeMethod.get(appCtx), PrayerTimeCity.get(appCtx))
                }
            }
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED -> {
                // Handled by BootReceiver / BootForegroundService in the normal path.
                // SchedulerWorker also registers for these so that in direct-boot mode
                // (before first unlock) the notification schedule is rearmed.
                Log.i(TAG, "Boot detected (${intent.action}) — rescheduling notifications")
                goAsync {
                    schedule(appCtx, PrayerTimeMethod.get(appCtx), PrayerTimeCity.get(appCtx))
                }
            }
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                // Android cancels every alarm an app owns when the app is updated.
                // Without this the schedule stays dead until the user next opens the app.
                Log.i(TAG, "App updated — rescheduling notifications")
                goAsync {
                    schedule(appCtx, PrayerTimeMethod.get(appCtx), PrayerTimeCity.get(appCtx))
                }
            }
            "android.intent.action.TIME_SET",
            "android.intent.action.TIMEZONE_CHANGED" -> {
                // System clock/timezone changed — all existing alarms point to wrong times.
                Log.i(TAG, "Time/timezone changed (${intent.action}) — rescheduling all notifications")
                goAsync {
                    schedule(appCtx, PrayerTimeMethod.get(appCtx), PrayerTimeCity.get(appCtx))
                }
            }
        }
    }

    companion object {
        private const val TAG = "SchedulerWorker"
        private const val DAYS_TO_SCHEDULE = 7
        private const val PRAYERS_TO_SCHEDULE = DAYS_TO_SCHEDULE * 6 // 42
        private const val RESCHEDULE_HOUR_LOCAL = 3
        private const val ACTION_RESCHEDULE = "me.thanish.prayers.RESCHEDULE"
        private const val RESCHEDULE_REQUEST_CODE = 2_000_000
        private const val RESCHEDULE_SHOW_REQUEST_CODE = 2_000_001
        // WorkManager safety-net work name
        private const val SAFETY_NET_WORK_NAME = "SchedulerSafetyNet"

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
         * arm the self-rescheduling daily alarm, and queue a WorkManager safety-net.
         *
         * Idempotent — safe to call multiple times.
         */
        fun schedule(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity) {
            if (!NotificationOffset.isEnabled(context)) {
                Log.i(TAG, "Notifications are disabled — cancelling reschedule alarm")
                cancelRescheduleAlarm(context)
                return
            }

            Log.i(TAG, "Scheduling $PRAYERS_TO_SCHEDULE prayers for $method, $city")

            // Cancel existing scheduled alarms. Active notifications are left alone —
            // a routine reschedule must not wipe a countdown the user is looking at.
            NotificationWorker.cancelAll(context)

            // Read the offsets once and pass them down. Reading them per prayer meant six
            // blocking DataStore hits × 42 prayers inside a broadcast's 15s budget.
            val globalOffset = GlobalPrayerOffset.get(context)
            val prayerOffsets = PrayerNotificationOffsets.get(context)

            // Schedule new prayer notifications, remembering exactly what was armed so it
            // can be cancelled later even if the city/method changes in the meantime.
            val armed = PrayerTime.getNext(context, method, city, PRAYERS_TO_SCHEDULE)
                .filter { it.type.shouldNotify() }
                .mapNotNull { NotificationWorker.schedule(context, it, globalOffset, prayerOffsets) }
            ScheduledAlarms.set(context, armed)
            Log.i(TAG, "Armed ${armed.size} prayer alarms")

            // Arm the next self-reschedule alarm (03:00 local, setAlarmClock).
            scheduleNextDailyReschedule(context)

            // Queue WorkManager safety-net: if the broadcast receiver is killed before
            // completing, WorkManager will retry the reschedule ~15 min later.
            enqueueSafetyNetWorker(context)
        }

        /**
         * Arm (or update) a setAlarmClock at 03:00 local that will fire tomorrow to
         * refresh the prayer schedule. Uses setAlarmClock so it survives Doze and is
         * treated as a real alarm by OEMs — not subject to throttling or App Standby.
         */
        private fun scheduleNextDailyReschedule(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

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

            try {
                alarmManager.setAlarmClock(info, op)
                Log.i(TAG, "Daily reschedule set for $next")
            } catch (e: SecurityException) {
                Log.w(TAG, "setAlarmClock denied for daily reschedule, trying setExactAndAllowWhileIdle", e)
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        next.toInstant().toEpochMilli(),
                        op
                    )
                } catch (e2: Exception) {
                    Log.e(TAG, "All alarm APIs failed for daily reschedule", e2)
                }
            }
        }

        /**
         * Queue a WorkManager OneTimeWorkRequest to run ~15 minutes after scheduling.
         *
         * This is a safety net: if the 03:00 broadcast alarm fires but the receiver
         * is killed mid-execution (aggressive OEM like Xiaomi/MIUI), WorkManager
         * will retry the reschedule. WorkManager's REPLACE policy ensures only one
         * instance is ever queued.
         *
         * Note: WorkManager workers can be deferred in Doze/App Standby, which is
         * why they are a safety net (not the primary mechanism). The setAlarmClock
         * alarm is the primary reliability layer.
         */
        private fun enqueueSafetyNetWorker(context: Context) {
            try {
                val request = OneTimeWorkRequestBuilder<NotificationUpdateWorker>()
                    .setInitialDelay(15, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    SAFETY_NET_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
                Log.d(TAG, "WorkManager safety-net queued (runs in ~15 min)")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to queue WorkManager safety-net", e)
            }
        }

        /**
         * Cancel the self-rescheduling alarm. Called when notifications are disabled.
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
