package me.thanish.prayers.widget.nextprayer

import android.content.Context
import android.util.Log
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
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
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod

class Widget : GlanceAppWidget() {
    /**
     * stateDefinition is used to store the state of the widget. This affects
     * when the widget is updated and new data gets rendered on the widget.
     */
    override val stateDefinition: GlanceStateDefinition<PrayerTime> get() = WidgetState()

    /**
     * Use Exact sizing for true continuous size responsiveness.
     */
    override val sizeMode: SizeMode = SizeMode.Exact

    /**
     * provideGlance is called when the widget is created and maybe after a long time interval.
     *
     * If the state has not been populated yet (first render after add), we compute
     * the next prayer time synchronously here so the widget does not stay stuck on
     * the loading layout while waiting for the DataStore flow to emit.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prayerTime = currentState<PrayerTime>()
                ?: run {
                    Log.w(TAG, "State was null on provideGlance, computing initial value")
                    val method = runCatching { PrayerTimeMethod.get(context) }
                        .getOrDefault(PrayerTimeMethod.acju)
                    val city = runCatching { PrayerTimeCity.get(context) }
                        .getOrDefault(PrayerTimeCity.colombo)
                    runCatching { PrayerTime.getNextPrayer(context, method, city) }
                        .getOrNull()
                }
            val onClickAction = actionRunCallback<RefreshAction>()

            GlanceTheme(GlanceTheme.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ImageProvider(R.drawable.widget_background))
                        .clickable(onClick = onClickAction)
                ) {
                    if (prayerTime != null) {
                        WidgetContent(prayerTime)
                    } else {
                        // Last-resort fallback so the widget always renders something
                        Box(modifier = GlanceModifier.fillMaxSize()) {
                            Text("—")
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "NextPrayerWidget"
    }
}

/**
 * RefreshAction is an action to refresh values shown on the widget.
 */
class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        Widget().update(context, glanceId)
    }
}
