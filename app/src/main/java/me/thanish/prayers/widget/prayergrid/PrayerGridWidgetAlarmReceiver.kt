package me.thanish.prayers.widget.prayergrid

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeCity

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
                    if (scheduleExact(alarmManager, context, end,   REQUEST_CODE_BASE + index * 2 + 1)) scheduled++
                }

                Log.d(TAG, "Scheduled $scheduled boundary alarms for ${prayers.size} prayers")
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
                // We use index*2 with max 6 prayers → max request code range of 12
                for (rc in REQUEST_CODE_BASE until (REQUEST_CODE_BASE + 20)) {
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
            Intent.ACTION_TIMEZONE_CHANGED -> {
                Log.d(TAG, "Time/timezone changed → rescheduling")
                schedulePrayerTimeAlarms(context)
                updateAllWidgets(context)
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                Log.d(TAG, "Boot completed → rescheduling")
                scheduleAll(context)
            }

            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_SCREEN_ON -> {
                // Catch up in case the alarm was throttled by battery optimization
                Log.d(TAG, "${intent.action} → refreshing widget")
                updateAllWidgets(context)
            }
        }
    }

    private fun updateAllWidgets(context: Context) {
        // goAsync() keeps the BroadcastReceiver process alive until finish() is called,
        // which prevents the OS from killing the process before the Glance update completes.
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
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
                // After every update, re-check that alarms are still scheduled
                // for upcoming prayers. Handles day rollover and cleared alarms.
                schedulePrayerTimeAlarms(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update widgets", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
