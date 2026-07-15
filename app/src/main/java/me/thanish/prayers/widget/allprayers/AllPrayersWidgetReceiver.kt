package me.thanish.prayers.widget.allprayers

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import me.thanish.prayers.widget.WidgetAlarmScheduler

class AllPrayersWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AllPrayersWidget()

    /**
     * Called when the first widget instance is added.
     * Schedule alarm-driven updates at prayer boundaries (replaces
     * unreliable WorkManager periodic worker).
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetAlarmScheduler.schedule(context, WidgetAlarmScheduler.RC_ALL_PRAYERS_BASE)
    }

    /**
     * Called when the last widget instance is removed.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetAlarmScheduler.cancel(context, WidgetAlarmScheduler.RC_ALL_PRAYERS_BASE)
    }
}
