package me.thanish.prayers.widget.clock

import android.content.Context
import android.util.Log
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.text.Text
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable

class ClockWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<PrayerTimeTable> get() = ClockWidgetState()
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
                        PrayerTimeTable.forDate(
                            context,
                            method,
                            city,
                            PrayerTimeTable.getDisplayDate()
                        )
                    }.getOrNull()
                }
            val onClickAction = actionRunCallback<RefreshClockAction>()
            val size = LocalSize.current

            GlanceTheme(GlanceTheme.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ImageProvider(R.drawable.widget_background))
                        .clickable(onClick = onClickAction)
                ) {
                    if (prayerTable != null) {
                        ClockWidgetContent(prayerTable, size)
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
        private const val TAG = "ClockWidget"
    }
}

class RefreshClockAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        ClockWidget().update(context, glanceId)
    }
}
