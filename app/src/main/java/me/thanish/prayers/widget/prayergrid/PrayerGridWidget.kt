package me.thanish.prayers.widget.prayergrid

import android.content.Context
import android.util.Log
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.text.Text
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable

class PrayerGridWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<PrayerTimeTable> get() = PrayerGridWidgetState()
    override val sizeMode: SizeMode = SizeMode.Exact

    /**
     * If the state has not been populated yet, we compute today's prayer table
     * synchronously here so the widget does not stay stuck on the loading layout
     * while waiting for the DataStore flow to emit.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prayerTable = currentState<PrayerTimeTable>()
                ?: run {
                    Log.w(TAG, "State was null on provideGlance, computing initial value")
                    val method = runCatching { PrayerTimeMethod.get(context) }
                        .getOrDefault(PrayerTimeMethod.acju)
                    val city = runCatching { PrayerTimeCity.get(context) }
                        .getOrDefault(PrayerTimeCity.colombo)
                    runCatching {
                        PrayerTimeTable.forToday(context, method, city)
                    }.getOrNull()
                }
            val size = LocalSize.current

            GlanceTheme(GlanceTheme.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(GlanceTheme.colors.surface)
                ) {
                    if (prayerTable != null) {
                        PrayerGridWidgetContent(prayerTable, size)
                    } else {
                        Box(modifier = GlanceModifier.fillMaxSize()) {
                            Text("—")
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "PrayerGridWidget"
    }
}

/**
 * Action triggered by tapping the refresh button on the widget.
 * Reschedules all prayer-time alarms and updates all widget instances
 * to ensure the widget is fully up-to-date.
 */
class RefreshPrayerGridAction : ActionCallback {
    companion object {
        private const val TAG = "RefreshPrayerGrid"
    }

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        Log.d(TAG, "Manual refresh triggered — rescheduling alarms and updating all widgets")
        // Reschedule all prayer-time exact alarms + periodic safety-net worker.
        // This ensures that even if alarms were dropped by battery optimization,
        // the user can recover by tapping refresh.
        PrayerGridWidgetAlarmReceiver.scheduleAll(context)

        // Update all widget instances (not just the tapped one)
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(PrayerGridWidget::class.java)
        glanceIds.forEach { id ->
            try {
                PrayerGridWidget().update(context, id)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to update widget $id", t)
            }
        }
    }
}
