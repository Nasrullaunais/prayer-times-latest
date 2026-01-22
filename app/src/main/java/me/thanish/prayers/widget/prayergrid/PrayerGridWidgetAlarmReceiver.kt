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
import java.util.Calendar

/**
 * PrayerGridWidgetAlarmReceiver handles precise widget updates using AlarmManager.
 * This ensures the widget updates every minute for accurate countdown display.
 */
class PrayerGridWidgetAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PrayerGridAlarm"
        private const val ACTION_UPDATE_WIDGET = "me.thanish.prayers.UPDATE_PRAYER_GRID_WIDGET"
        private const val REQUEST_CODE = 7001

        /**
         * Schedule repeating alarms to update the widget every minute.
         * Uses RTC (not WAKEUP) to avoid waking the device unnecessarily.
         */
        fun scheduleRepeatingUpdates(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Calculate next minute boundary
            val now = Calendar.getInstance()
            val nextMinute = Calendar.getInstance().apply {
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, 1)
            }

            try {
                // Use setRepeating for efficiency (batched alarms)
                // This updates at the start of each minute
                alarmManager.setRepeating(
                    AlarmManager.RTC,
                    nextMinute.timeInMillis,
                    60 * 1000L, // 1 minute
                    pendingIntent
                )
                Log.d(TAG, "Scheduled repeating widget updates at minute boundaries")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule repeating updates", e)
            }
        }

        /**
         * Cancel scheduled repeating alarms.
         */
        fun cancelRepeatingUpdates(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            pendingIntent?.let {
                alarmManager.cancel(it)
                it.cancel()
                Log.d(TAG, "Cancelled repeating widget updates")
            }
        }

        /**
         * Schedule a one-time update at a specific timestamp.
         * Useful for updating exactly when Iqamah time ends.
         * @param id Unique identifier to allow multiple scheduled updates (default 0)
         */
        fun scheduleOneTimeUpdate(context: Context, timestamp: Long, id: Int = 0) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, PrayerGridWidgetAlarmReceiver::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            // Use a different request code for one-time updates to avoid conflict with repeating alarm
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE + 1 + id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC,
                        timestamp,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC,
                        timestamp,
                        pendingIntent
                    )
                }
                Log.d(TAG, "Scheduled one-time widget update (id=$id) at $timestamp")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule one-time update", e)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_UPDATE_WIDGET) {
            Log.d(TAG, "Alarm triggered - updating prayer grid widget")

            // Update widget asynchronously
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            scope.launch {
                try {
                    val manager = GlanceAppWidgetManager(context)
                    val glanceIds = manager.getGlanceIds(PrayerGridWidget::class.java)
                    glanceIds.forEach { glanceId ->
                        PrayerGridWidget().update(context, glanceId)
                    }
                    Log.d(TAG, "Widget update completed")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to update widget", e)
                }
            }
        }
    }
}
