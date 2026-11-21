package me.thanish.prayers.widget.prayergrid

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.work.WorkManager
import me.thanish.prayers.MainActivity
import me.thanish.prayers.worker.goAsync
import java.time.LocalDateTime
import java.time.ZoneId

/** Each redraw arms one alarm for [PrayerGridState.refreshAt], the next moment the widget changes. */
class PrayerGridWidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> Unit
            Intent.ACTION_MY_PACKAGE_REPLACED -> removeLegacySchedule(context)
            else -> return
        }
        Log.d(TAG, "Refreshing widgets after ${intent.action}")
        val appContext = context.applicationContext
        goAsync { PrayerGridWidget.refreshAll(appContext) }
    }

    companion object {
        private const val TAG = "PrayerGridAlarm"
        private const val ACTION_REFRESH = "me.thanish.prayers.UPDATE_PRAYER_GRID_WIDGET"
        private const val REQUEST_CODE = 7000

        /** Redraws every Prayer Grid widget. Safe to call from anywhere, including the main thread. */
        fun requestRefresh(context: Context) {
            context.sendBroadcast(refreshIntent(context))
        }

        fun schedule(context: Context, at: LocalDateTime) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val triggerAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val operation = refreshPendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT)!!
            val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canBeExact) {
                // Must stay setAlarmClock: battery-restricted apps get no other alarm type, and the
                // countdown then goes negative. See PRAYER_GRID_WIDGET.md, rule 1.
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, openAppIntent(context)), operation)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
            Log.d(TAG, "Next refresh at $at (exact=$canBeExact)")
        }

        private fun openAppIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context, REQUEST_CODE, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )

        fun cancel(context: Context) {
            val operation = refreshPendingIntent(context, PendingIntent.FLAG_NO_CREATE) ?: return
            context.getSystemService(AlarmManager::class.java)?.cancel(operation)
            operation.cancel()
        }

        private fun refreshIntent(context: Context) =
            Intent(context, PrayerGridWidgetAlarmReceiver::class.java).setAction(ACTION_REFRESH)

        private fun refreshPendingIntent(context: Context, flags: Int): PendingIntent? =
            PendingIntent.getBroadcast(
                context, REQUEST_CODE, refreshIntent(context), flags or PendingIntent.FLAG_IMMUTABLE
            )

        /**
         * Versions up to 5.7.2 armed up to 60 alarms and 3 background jobs for this widget.
         * The single new alarm reuses [REQUEST_CODE], so it replaces one of them.
         */
        private fun removeLegacySchedule(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val legacyCodes = (7001 until 7024) + (7100 until 7120) + (7200 until 7220)
            for (code in legacyCodes) {
                val operation = PendingIntent.getBroadcast(
                    context, code, refreshIntent(context),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                ) ?: continue
                alarmManager.cancel(operation)
                operation.cancel()
            }
            val workManager = WorkManager.getInstance(context)
            listOf(
                "PrayerGridWidgetPeriodicRefresh",
                "PrayerGridWidgetUpdateWorker",
                "PrayerGridWidgetUpdateWorker.v2",
            ).forEach(workManager::cancelUniqueWork)
        }
    }
}
