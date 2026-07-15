package me.thanish.prayers.widget.allprayers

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

class AllPrayersWidget : GlanceAppWidget() {
    /**
     * stateDefinition is used to store the state of the widget.
     */
    override val stateDefinition: GlanceStateDefinition<PrayerTimeTable> get() = AllPrayersWidgetState()

    /**
     * Use Exact sizing for true continuous size responsiveness.
     */
    override val sizeMode: SizeMode = SizeMode.Exact

    /**
     * provideGlance is called when the widget is created.
     *
     * We compute a synchronous initial prayer table inside the composable body
     * so the widget does not stay stuck on the loading layout while waiting for
     * the DataStore flow to emit. Both branches are wrapped in runCatching so
     * any I/O failure falls back to a placeholder rather than crashing the
     * widget composition.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val onClickAction = actionRunCallback<RefreshAllPrayersAction>()

        provideContent {
            val state = currentState<PrayerTimeTable>()
            val table = state ?: run {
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
                        .background(ImageProvider(R.drawable.widget_background))
                        .clickable(onClick = onClickAction)
                ) {
                    if (table != null) {
                        AllPrayersWidgetContent(table, size)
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
        private const val TAG = "AllPrayersWidget"
    }
}

/**
 * RefreshAllPrayersAction is an action to refresh values shown on the widget.
 */
class RefreshAllPrayersAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        AllPrayersWidget().update(context, glanceId)
    }
}
