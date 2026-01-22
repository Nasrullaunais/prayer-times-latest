package me.thanish.prayers.widget.prayergrid

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class PrayerGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerGridWidget()

    /**
     * Called when the first widget instance is added.
     * Start both periodic updates (15-min baseline) and minute-based alarm updates.
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        PrayerGridWidgetUpdateWorker.schedulePeriodicUpdates(context)
        PrayerGridWidgetAlarmReceiver.scheduleRepeatingUpdates(context)
    }

    /**
     * Called when the last widget instance is removed.
     * Stop all periodic updates to save battery.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        PrayerGridWidgetUpdateWorker.cancelPeriodicUpdates(context)
        PrayerGridWidgetAlarmReceiver.cancelRepeatingUpdates(context)
    }

    /**
     * Called when widget instances are updated.
     * Ensure both update mechanisms are scheduled.
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        PrayerGridWidgetUpdateWorker.schedulePeriodicUpdates(context)
        PrayerGridWidgetAlarmReceiver.scheduleRepeatingUpdates(context)
    }
}
