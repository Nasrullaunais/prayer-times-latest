package me.thanish.prayers.widget.clock

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()

    /**
     * Called when the first widget instance is added.
     * Start periodic updates to keep widget data fresh.
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ClockWidgetUpdateWorker.schedulePeriodicUpdates(context)
    }

    /**
     * Called when the last widget instance is removed.
     * Stop periodic updates to save battery.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ClockWidgetUpdateWorker.cancelPeriodicUpdates(context)
    }

    /**
     * Called when widget instances are updated.
     * Ensure periodic updates are scheduled.
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ClockWidgetUpdateWorker.schedulePeriodicUpdates(context)
    }
}
