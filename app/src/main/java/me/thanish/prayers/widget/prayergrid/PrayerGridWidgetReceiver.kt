package me.thanish.prayers.widget.prayergrid

import android.content.Context
import android.appwidget.AppWidgetManager
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * PrayerGridWidgetReceiver
 *
 * Uses the centralized scheduling APIs on PrayerGridWidgetAlarmReceiver:
 *  - On first enable: schedule all prayer-time exact alarms + periodic refresh as safety net
 *  - On disable: cancel scheduled alarms and periodic refresh
 *  - On update: DO NOT reschedule; updates can be frequent from launcher. Instead trigger an immediate
 *    widget refresh for the Glance IDs available.
 *
 * This avoids repeatedly scheduling WorkManager or AlarmManager from onUpdate and
 * relies on explicit forceReschedule() when the city/method changes.
 */
class PrayerGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerGridWidget()

    /**
     * Called when the first widget instance is added.
     * Schedule deterministic alarms and periodic refresh (safety net).
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        // Schedule prayer-time exact alarms + periodic WorkManager refresh (30min)
        PrayerGridWidgetAlarmReceiver.scheduleAll(context)
    }

    /**
     * Called when the last widget instance is removed.
     * Cancel all scheduled work to save battery.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // Cancel deterministic alarms and periodic refresh
        PrayerGridWidgetAlarmReceiver.cancelPrayerTimeAlarms(context)
        PrayerGridWidgetAlarmReceiver.cancelPeriodicWorkRefresh(context)
    }

    /**
     * Called when widget instances are updated.
     * IMPORTANT: Do not reschedule alarms/work here because this callback can be invoked
     * frequently by the launcher. Only perform an immediate widget refresh so UI reflects state.
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)

        // Trigger immediate Glance updates for all widget instances of this widget.
        // Use GlanceAppWidgetManager to obtain glanceIds and update them safely off the main thread.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
            try {
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(PrayerGridWidget::class.java)
                glanceIds.forEach { glanceId ->
                    try {
                        PrayerGridWidget().update(context, glanceId)
                    } catch (t: Throwable) {
                        // Keep guard to prevent crashes from a single failing glance update.
                    }
                }
            } catch (e: Throwable) {
                // Swallow exceptions to avoid host launcher crashes.
            }
        }
    }
}
