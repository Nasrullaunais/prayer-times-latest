package me.thanish.prayers.widget.nextprayer

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class WidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Widget()

    /**
     * Called when the first widget instance is added.
     * Start periodic updates to keep widget data fresh.
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.schedulePeriodicUpdates(context)
    }

    /**
     * Called when the last widget instance is removed.
     * Stop periodic updates to save battery.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetUpdateWorker.cancelPeriodicUpdates(context)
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
        WidgetUpdateWorker.schedulePeriodicUpdates(context)
    }
}
