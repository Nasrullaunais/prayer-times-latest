package me.thanish.prayers.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import me.thanish.prayers.widget.allprayers.AllPrayersWidget
import me.thanish.prayers.widget.clock.ClockWidget
import me.thanish.prayers.widget.nextprayer.Widget
import me.thanish.prayers.widget.prayergrid.PrayerGridWidget
import me.thanish.prayers.worker.goAsync

/**
 * Single broadcast receiver that handles all widget boundary-alarm
 * refreshes. Listens for [WidgetAlarmScheduler.ACTION_REFRESH_WIDGETS]
 * and triggers an immediate update of every widget type. Uses goAsync
 * to keep the process alive long enough for all Glance updates to
 * complete, even on aggressive OEMs.
 */
class WidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetAlarmScheduler.ACTION_REFRESH_WIDGETS) return
        Log.d(TAG, "Boundary alarm → refreshing all widgets")
        val appCtx = context.applicationContext
        goAsync {
            val manager = GlanceAppWidgetManager(appCtx)
            // Update every widget type that might be on the home screen
            listOf(
                Widget::class.java,
                AllPrayersWidget::class.java,
                ClockWidget::class.java,
                PrayerGridWidget::class.java
            ).forEach { widgetClass ->
                try {
                    val glanceIds = manager.getGlanceIds(widgetClass)
                    glanceIds.forEach { id ->
                        when (widgetClass) {
                            Widget::class.java -> Widget().update(appCtx, id)
                            AllPrayersWidget::class.java -> AllPrayersWidget().update(appCtx, id)
                            ClockWidget::class.java -> ClockWidget().update(appCtx, id)
                            PrayerGridWidget::class.java -> PrayerGridWidget().update(appCtx, id)
                            else -> {}
                        }
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed to refresh widget $widgetClass", t)
                }
            }
        }
    }

    companion object {
        private const val TAG = "WidgetAlarmReceiver"
    }
}
