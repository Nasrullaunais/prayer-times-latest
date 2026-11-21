package me.thanish.prayers.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import me.thanish.prayers.widget.allprayers.AllPrayersWidget
import me.thanish.prayers.widget.clock.ClockWidget
import me.thanish.prayers.widget.nextprayer.Widget
import me.thanish.prayers.worker.goAsync

/**
 * Single broadcast receiver that handles all widget boundary-alarm
 * refreshes. Listens for [WidgetAlarmScheduler.ACTION_REFRESH_WIDGETS]
 * and triggers an immediate update of every widget type. Uses goAsync
 * to keep the process alive long enough for all Glance updates to
 * complete, even on aggressive OEMs.
 *
 * For the next-prayer / all-prayers / clock widgets, the per-widget
 * store is a continuous Flow (`while(true) { emit(...); delay(...) }`)
 * so plain `widget.update(context, id)` is enough to force a recompose.
 */
class WidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetAlarmScheduler.ACTION_REFRESH_WIDGETS) return
        Log.d(TAG, "Boundary alarm → refreshing all widgets")
        val appCtx = context.applicationContext
        goAsync {
            val manager = GlanceAppWidgetManager(appCtx)

            // Next-prayer, all-prayers, clock: continuous-flow stores, plain update.
            val flowBasedWidgets: List<Class<out GlanceAppWidget>> = listOf(
                Widget::class.java,
                AllPrayersWidget::class.java,
                ClockWidget::class.java,
            )
            for (widgetClass in flowBasedWidgets) {
                try {
                    val glanceIds = manager.getGlanceIds(widgetClass)
                    if (glanceIds.isEmpty()) continue
                    val widget = widgetClass.getDeclaredConstructor().newInstance()
                    for (id in glanceIds) {
                        try {
                            widget.update(appCtx, id)
                        } catch (t: Throwable) {
                            Log.e(TAG, "Failed to refresh ${widgetClass.simpleName} id=$id", t)
                        }
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed to refresh widget $widgetClass", t)
                }
            }

            // Self-reschedule the shared one-shot alarms after each boundary so
            // their two-day window stays topped up.
            try {
                WidgetAlarmScheduler.schedule(appCtx, WidgetAlarmScheduler.RC_NEXT_PRAYER_BASE)
                WidgetAlarmScheduler.schedule(appCtx, WidgetAlarmScheduler.RC_ALL_PRAYERS_BASE)
                WidgetAlarmScheduler.schedule(appCtx, WidgetAlarmScheduler.RC_CLOCK_BASE)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to rearm widget boundary alarms", t)
            }
        }
    }

    companion object {
        private const val TAG = "WidgetAlarmReceiver"
    }
}
