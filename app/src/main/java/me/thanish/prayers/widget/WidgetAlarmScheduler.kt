package me.thanish.prayers.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import me.thanish.prayers.MainActivity
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.LocalDate

/**
 * Shared widget boundary-alarm scheduler. Used by nextprayer, allprayers,
 * and clock widgets to trigger an immediate widget re-render at prayer
 * time boundaries, instead of relying on a periodic WorkManager worker
 * (which is deferred by App Standby and Doze on Android 12+).
 *
 * The prayer grid widget schedules its own refreshes; see PrayerGridWidgetAlarmReceiver.
 *
 * All boundary alarms use setAlarmClock — the strongest Android alarm API:
 * - Exempt from Doze mode (all idle levels including deep Doze)
 * - Exempt from App Standby bucket restrictions
 * - Not subject to per-app setExactAndAllowWhileIdle quotas (throttled to 1/min in Doze)
 * - Visible in the system clock app (bonus UX signal for the user)
 *
 * This is the correct API for any user-facing timely alarm on Android 14.
 */
class WidgetAlarmScheduler {

    companion object {
        private const val TAG = "WidgetAlarmScheduler"
        const val ACTION_REFRESH_WIDGETS = "me.thanish.prayers.REFRESH_WIDGETS"

        private const val COUNTDOWN_DURATION_MILLIS = 10 * 60 * 1000L
        private const val DAYS_TO_SCHEDULE = 2
        private const val PRAYERS_PER_DAY = 6
        private const val BOUNDARIES_PER_PRAYER = 2 // start + end of countdown
        private const val ALARMS_PER_DAY = PRAYERS_PER_DAY * BOUNDARIES_PER_PRAYER
        private const val ALARMS_TOTAL = ALARMS_PER_DAY * DAYS_TO_SCHEDULE

        // Request code ranges per widget — give each widget its own 200-wide range.
        // The complete two-day schedule fits within each range.
        const val RC_NEXT_PRAYER_BASE = 8000
        const val RC_ALL_PRAYERS_BASE = 8200
        const val RC_CLOCK_BASE = 8400

        // showIntent request code offset (outside the alarm range, unique per widget base)
        private const val RC_SHOW_OFFSET = 1000

        /**
         * Schedule exact one-time alarms at every prayer boundary (start + end
         * of countdown) for the next DAYS_TO_SCHEDULE days.
         *
         * Uses setAlarmClock (Doze-exempt) instead of setExactAndAllowWhileIdle.
         *
         * Important: day 0 is always LocalDate.now() (today's calendar date),
         * NOT PrayerTimeTable.getDisplayDate() — that helper returns tomorrow
         * after 8:30 PM, which would cause today's remaining prayers to be
         * missed. We compare each prayer's absolute time against System.currentTimeMillis()
         * and skip past prayers anyway.
         */
        fun schedule(context: Context, requestCodeBase: Int) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

            val method = runCatching { PrayerTimeMethod.get(context) }.getOrDefault(PrayerTimeMethod.acju)
            val city = runCatching { PrayerTimeCity.get(context) }.getOrDefault(PrayerTimeCity.colombo)

            val now = System.currentTimeMillis()
            var scheduled = 0
            var rcOffset = 0
            val maxRcOffset = ALARMS_TOTAL

            // Shared showIntent for all AlarmClockInfo entries in this widget range.
            // Tapping the clock icon in the status bar opens the app.
            val showIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val showPi = PendingIntent.getActivity(
                context,
                requestCodeBase + RC_SHOW_OFFSET,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // NOTE: We do NOT cancel the existing alarms first. With
            // PendingIntent.FLAG_UPDATE_CURRENT, setAlarmClock is idempotent —
            // calling it again with the same request code updates the existing alarm.
            // This is critical because schedule() is called from WidgetAlarmReceiver
            // after each alarm fires: an explicit cancel() would race with the
            // just-fired alarm and could drop tomorrow's boundary alarms.
            outer@ for (dayOffset in 0 until DAYS_TO_SCHEDULE) {
                val date = LocalDate.now().plusDays(dayOffset.toLong())
                val prayers = runCatching {
                    PrayerTimeTable.forDate(context, method, city, date).toList()
                }.getOrElse { e ->
                    Log.w(TAG, "Failed to load prayers for $date: ${e.message}")
                    continue
                }

                for (prayer in prayers) {
                    if (rcOffset >= maxRcOffset) break@outer
                    if (prayer.type.name.equals("shuruk", ignoreCase = true)) continue
                    val start = prayer.getEpochMilli()
                    val end = start + COUNTDOWN_DURATION_MILLIS

                    if (start > now) {
                        if (scheduleOne(alarmManager, context, start, requestCodeBase + rcOffset, showPi)) scheduled++
                    }
                    rcOffset++

                    if (rcOffset >= maxRcOffset) break@outer
                    if (end > now) {
                        if (scheduleOne(alarmManager, context, end, requestCodeBase + rcOffset, showPi)) scheduled++
                    }
                    rcOffset++
                }
            }

            Log.d(TAG, "Scheduled $scheduled boundary alarms for widget rc-base=$requestCodeBase")
        }

        /**
         * Schedule a single boundary alarm using setAlarmClock.
         *
         * Falls back to setExactAndAllowWhileIdle if setAlarmClock fails (e.g. SecurityException
         * from a restrictive OEM, though this is rare for setAlarmClock).
         */
        private fun scheduleOne(
            alarmManager: AlarmManager,
            context: Context,
            epochMillis: Long,
            requestCode: Int,
            showPendingIntent: PendingIntent
        ): Boolean {
            val intent = Intent(context, WidgetAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_WIDGETS
            }
            val pi = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return try {
                val info = AlarmManager.AlarmClockInfo(epochMillis, showPendingIntent)
                alarmManager.setAlarmClock(info, pi)
                true
            } catch (e: SecurityException) {
                Log.w(TAG, "setAlarmClock denied rc=$requestCode, trying setExactAndAllowWhileIdle", e)
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, epochMillis, pi)
                    true
                } catch (e2: SecurityException) {
                    Log.w(TAG, "setExactAndAllowWhileIdle also denied rc=$requestCode, using inexact", e2)
                    try {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, epochMillis, pi)
                        true
                    } catch (_: Exception) { false }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule alarm rc=$requestCode", e)
                false
            }
        }

        /**
         * Cancel all widget boundary alarms for a given request code range.
         */
        fun cancel(context: Context, requestCodeBase: Int) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            for (rc in requestCodeBase until requestCodeBase + ALARMS_TOTAL) {
                val pi = PendingIntent.getBroadcast(
                    context, rc,
                    Intent(context, WidgetAlarmReceiver::class.java).apply {
                        action = ACTION_REFRESH_WIDGETS
                    },
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                ) ?: continue
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }

        /**
         * Re-schedule alarms AND trigger an immediate widget refresh for all
         * widget types. Call this when the user changes city/method or
         * when the app first launches (after permission is granted).
         *
         * This is the single entry point used by Settings and MainActivity
         * to keep every widget in sync after a configuration change.

         */
        fun rescheduleAll(context: Context) {
            Log.d(TAG, "rescheduleAll — re-scheduling boundary alarms for all widget types")
            schedule(context, RC_NEXT_PRAYER_BASE)
            schedule(context, RC_ALL_PRAYERS_BASE)
            schedule(context, RC_CLOCK_BASE)
            me.thanish.prayers.widget.prayergrid.PrayerGridWidgetAlarmReceiver.requestRefresh(context)
        }
    }
}
