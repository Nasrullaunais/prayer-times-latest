package me.thanish.prayers.widget.prayergrid

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.worker.goAsync

/**
 * PrayerGridWidgetAlarmReceiver
 *
 * Drives widget updates at prayer-time boundaries using exact one-time alarms.
 *
 * For each prayer (except shuruk) two alarms are scheduled:
 *   1. At adhan time        → widget re-renders with green pill + Chronometer
 *   2. At adhan + 10 min    → widget re-renders back to normal
 *
 * The Chronometer (embedded via AndroidRemoteViews) ticks in the launcher process
 * with zero background CPU cost. No per-second alarms or workers are needed.
 *
 * A 30-minute periodic WorkManager job acts as a safety net for edge cases
 * (reboot, aggressive battery optimization, etc.).
 */
class PrayerGridWidgetAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PrayerGridAlarm"
        private const val ACTION_UPDATE_WIDGET = "me.thanish.prayers.UPDATE_PRAYER_GRID_WIDGET"

        private const val REQUEST_CODE_BASE = 7000
        private const val PERIODIC_WORK_NAME = "PrayerGridWidgetPeriodicRefresh"
        private const val COUNTDOWN_DURATION_MILLIS = 10 * 60 * 1000L

        // Backup alarm offsets after countdown end — ensures the green pill reverts even
        // if the primary end alarm is delayed by Doze mode / aggressive battery optimisation
        // (common on Xiaomi/MIUI).  Without these, the Chronometer can tick into negative
        // territory for as long as the primary alarm is delayed.
        private const val BACKUP_1_OFFSET_MILLIS =  5_000L   // end + 5 s
        private const val BACKUP_2_OFFSET_MILLIS = 60_000L  // end + 60 s

        // Request-code ranges:
        //   [BASE, BASE+20)   — primary start/end alarms  (index*2 offsets)
        //   [BASE+100, BASE+120) — backup-1 alarms (end + 5 s)
        //   [BASE+200, BASE+220) — backup-2 alarms (end + 60 s)

        // ------------------------------------------------------------------
        // Alarm scheduling
        // ------------------------------------------------------------------

        /**
         * Schedule exact alarms at prayer-time boundaries for today.
         *
         * Two alarms per prayer (skip shuruk):
         *   index*2 + 0  →  prayer start  (green pill on)
         *   index*2 + 1  →  prayer + 10m  (green pill off)
         */
        fun schedulePrayerTimeAlarms(context: Context) {
            try {
                val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

                cancelPrayerTimeAlarms(context)

                val method = runCatching { PrayerTimeMethod.get(context) }.getOrDefault(PrayerTimeMethod.acju)
                val city   = runCatching { PrayerTimeCity.get(context) }.getOrDefault(PrayerTimeCity.colombo)

                val prayerTable = PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
                val prayers = prayerTable.toList()

                var scheduled = 0
                prayers.forEachIndexed { index, prayer ->
                    if (prayer.type.name.equals("shuruk", ignoreCase = true)) return@forEachIndexed

                    val start = prayer.getEpochMilli()
                    val end   = start + COUNTDOWN_DURATION_MILLIS

                    if (scheduleExact(alarmManager, context, start, REQUEST_CODE_BASE + index * 2)) scheduled++
                    // Primary end alarm
                    if (scheduleExact(alarmManager, context, end,   REQUEST_CODE_BASE + index * 2 + 1)) scheduled++
                    // Backup alarms: fire after the primary end time in case Doze/battery
                    // optimisation delays or drops the primary alarm.  Each one triggers a
                    // widget re-render which re-evaluates findActiveCountdown with fresh time
                    // and reverts the green pill to normal state.
                    if (scheduleExact(alarmManager, context, end + BACKUP_1_OFFSET_MILLIS, REQUEST_CODE_BASE + 100 + index)) scheduled++
                    if (scheduleExact(alarmManager, context, end + BACKUP_2_OFFSET_MILLIS, REQUEST_CODE_BASE + 200 + index)) scheduled++
                }

                Log.d(TAG, "Scheduled $scheduled boundary alarms for ${prayers.size} prayers (primary + backups)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule prayer-time alarms", e)
            }
        }

        /** Schedule a single exact alarm. Returns true if actually scheduled (not in the past). */
        private fun scheduleExact(
            alarmManager: AlarmManager,
            context: Context,
            epochMillis: Long,
            requestCode: Int
        ): Boolean {
            if (epochMillis <= System.currentTimeMillis()) return false

            val intent = Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            val pi = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, epochMillis, pi)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, epochMillis, pi)
                }
            } catch (e: SecurityException) {
                // Exact alarm permission denied — fall back to inexact
                Log.w(TAG, "Exact alarm denied rc=$requestCode, using inexact", e)
                try { alarmManager.set(AlarmManager.RTC_WAKEUP, epochMillis, pi) } catch (_: Exception) {}
            }
            return true
        }

        /**
         * Cancel all previously scheduled prayer-time boundary alarms.
         */
        fun cancelPrayerTimeAlarms(context: Context) {
            try {
                val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
                // Primary range: index*2 offsets for up to 10 prayers → BASE .. BASE+20
                // Backup-1 range: BASE+100 .. BASE+120
                // Backup-2 range: BASE+200 .. BASE+220
                val ranges = listOf(
                    REQUEST_CODE_BASE until REQUEST_CODE_BASE + 20,
                    REQUEST_CODE_BASE + 100 until REQUEST_CODE_BASE + 120,
                    REQUEST_CODE_BASE + 200 until REQUEST_CODE_BASE + 220
                )
                for (range in ranges) {
                    for (rc in range) {
                        val pi = PendingIntent.getBroadcast(
                            context, rc,
                            Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply { action = ACTION_UPDATE_WIDGET },
                            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                        )
                        if (pi != null) {
                            alarmManager.cancel(pi)
                            pi.cancel()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel prayer-time alarms", e)
            }
        }

        // ------------------------------------------------------------------
        // Periodic safety-net worker (30 min)
        // ------------------------------------------------------------------

        fun schedulePeriodicWorkRefresh(context: Context) {
            try {
                val request = PeriodicWorkRequestBuilder<PrayerGridWidgetUpdateWorker>(
                    30, TimeUnit.MINUTES
                ).setInitialDelay(0, TimeUnit.SECONDS).build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule periodic refresh", e)
            }
        }

        fun cancelPeriodicWorkRefresh(context: Context) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel periodic refresh", e)
            }
        }

        // ------------------------------------------------------------------
        // Convenience helpers
        // ------------------------------------------------------------------

        /** Schedule both alarm-based and periodic-worker updates. */
        fun scheduleAll(context: Context) {
            schedulePrayerTimeAlarms(context)
            schedulePeriodicWorkRefresh(context)
        }

        /** Cancel everything and re-schedule (e.g. after city/method change). */
        fun forceReschedule(context: Context) {
            cancelPrayerTimeAlarms(context)
            cancelPeriodicWorkRefresh(context)
            scheduleAll(context)
            // Immediate update so the UI reflects the changed config right away
            context.sendBroadcast(
                Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply {
                    action = ACTION_UPDATE_WIDGET
                }
            )
        }
    }

    // ------------------------------------------------------------------
    // BroadcastReceiver
    // ------------------------------------------------------------------

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_UPDATE_WIDGET -> {
                Log.d(TAG, "Boundary alarm → updating widget")
                updateAllWidgets(context)
            }

            "android.intent.action.TIME_SET",
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                Log.d(TAG, "${intent.action} → rescheduling alarms and updating widget")
                schedulePrayerTimeAlarms(context)
                updateAllWidgets(context)
            }
        }
    }

    private fun updateAllWidgets(context: Context) {
        // Use the shared goAsync helper to keep the process alive until the
        // Glance update completes. Re-schedules alarms for upcoming prayers
        // after the update so day rollovers are handled automatically.
        goAsync {
            try {
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(PrayerGridWidget::class.java)
                glanceIds.forEach { id ->
                    try {
                        PrayerGridWidget().update(context, id)
                    } catch (t: Throwable) {
                        Log.e(TAG, "Failed to update widget $id", t)
                    }
                }
                schedulePrayerTimeAlarms(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update widgets", e)
            }
        }
    }
}
