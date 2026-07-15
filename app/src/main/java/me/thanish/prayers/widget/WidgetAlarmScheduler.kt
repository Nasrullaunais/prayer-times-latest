package me.thanish.prayers.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import me.thanish.prayers.MainActivity
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable

/**
 * Shared widget boundary-alarm scheduler. Used by nextprayer, allprayers,
 * and clock widgets to trigger an immediate widget re-render at prayer
 * time boundaries, instead of relying on a periodic WorkManager worker
 * (which is deferred by App Standby and Doze on Android 12+).
 *
 * For the prayergrid widget, PrayerGridWidgetAlarmReceiver still has its
 * own bespoke alarm set because it has additional backup alarms and
 * edge handling.
 */
class WidgetAlarmScheduler {

    companion object {
        private const val TAG = "WidgetAlarmScheduler"
        const val ACTION_REFRESH_WIDGETS = "me.thanish.prayers.REFRESH_WIDGETS"

        private const val COUNTDOWN_DURATION_MILLIS = 10 * 60 * 1000L
        private const val DAYS_TO_SCHEDULE = 7
        private const val PRAYERS_PER_DAY = 6
        private const val BOUNDARIES_PER_PRAYER = 2 // start + end of countdown
        private const val ALARMS_PER_DAY = PRAYERS_PER_DAY * BOUNDARIES_PER_PRAYER
        private const val ALARMS_TOTAL = ALARMS_PER_DAY * DAYS_TO_SCHEDULE // 84

        // Request code ranges per widget — give each widget its own 200-wide range
        const val RC_NEXT_PRAYER_BASE = 8000
        const val RC_ALL_PRAYERS_BASE = 8200
        const val RC_CLOCK_BASE = 8400

        /**
         * Schedule exact one-time alarms at every prayer boundary (start + end
         * of countdown) for the next DAYS_TO_SCHEDULE days. Each alarm fires a
         * broadcast that the corresponding widget receiver handles to trigger
         * an immediate update.
         */
        fun schedule(context: Context, requestCodeBase: Int) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            if (!AlarmManagerCompat.canScheduleExactAlarms(alarmManager)) {
                Log.w(TAG, "Cannot schedule exact alarms — widget boundary refresh skipped")
                return
            }

            cancel(context, requestCodeBase)

            val method = runCatching { PrayerTimeMethod.get(context) }.getOrDefault(PrayerTimeMethod.acju)
            val city = runCatching { PrayerTimeCity.get(context) }.getOrDefault(PrayerTimeCity.colombo)

            val now = System.currentTimeMillis()
            var scheduled = 0
            var rcOffset = 0

            for (dayOffset in 0 until DAYS_TO_SCHEDULE) {
                val displayDate = PrayerTimeTable.getDisplayDate().plusDays(dayOffset.toLong())
                val prayers = runCatching {
                    PrayerTimeTable.forDate(context, method, city, displayDate).toList()
                }.getOrNull() ?: continue

                prayers.forEach { prayer ->
                    if (prayer.type.name.equals("shuruk", ignoreCase = true)) return@forEach
                    val start = prayer.getEpochMilli()
                    val end = start + COUNTDOWN_DURATION_MILLIS

                    if (start > now && scheduleOne(
                            alarmManager, context, start,
                            requestCodeBase + rcOffset
                        )
                    ) scheduled++
                    rcOffset++

                    if (end > now && scheduleOne(
                            alarmManager, context, end,
                            requestCodeBase + rcOffset
                        )
                    ) scheduled++
                    rcOffset++
                }
            }

            Log.d(TAG, "Scheduled $scheduled boundary alarms for widget rc-base=$requestCodeBase")
        }

        private fun scheduleOne(
            alarmManager: AlarmManager,
            context: Context,
            epochMillis: Long,
            requestCode: Int
        ): Boolean {
            val intent = Intent(context, WidgetAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_WIDGETS
            }
            val pi = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, epochMillis, pi
                )
                true
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm denied rc=$requestCode, using inexact", e)
                try {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, epochMillis, pi)
                    true
                } catch (_: Exception) { false }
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
    }
}
