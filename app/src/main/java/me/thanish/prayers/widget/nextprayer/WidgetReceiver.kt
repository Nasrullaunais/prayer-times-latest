package me.thanish.prayers.widget.nextprayer

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import me.thanish.prayers.widget.WidgetAlarmScheduler

class WidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Widget()

    /**
     * Called when the first widget instance is added.
     * Schedule alarm-driven updates at prayer boundaries (replaces
     * unreliable WorkManager periodic worker).
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetAlarmScheduler.schedule(context, WidgetAlarmScheduler.RC_NEXT_PRAYER_BASE)
    }

    /**
     * Called when the last widget instance is removed.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetAlarmScheduler.cancel(context, WidgetAlarmScheduler.RC_NEXT_PRAYER_BASE)
    }
}
