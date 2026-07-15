package me.thanish.prayers.widget.clock

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import me.thanish.prayers.widget.WidgetAlarmScheduler

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()

    /**
     * Called when the first widget instance is added.
     * Schedule alarm-driven updates at prayer boundaries (replaces
     * unreliable WorkManager periodic worker).
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetAlarmScheduler.schedule(context, WidgetAlarmScheduler.RC_CLOCK_BASE)
    }

    /**
     * Called when the last widget instance is removed.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetAlarmScheduler.cancel(context, WidgetAlarmScheduler.RC_CLOCK_BASE)
    }
}
