package me.thanish.prayers.widget.allprayers

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTimeTable

class AllPrayersWidget : GlanceAppWidget() {
    /**
     * stateDefinition is used to store the state of the widget.
     */
    override val stateDefinition: GlanceStateDefinition<PrayerTimeTable> get() = AllPrayersWidgetState()

    /**
     * provideGlance is called when the widget is created.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prayerTable = currentState<PrayerTimeTable>()
            val onClickAction = actionRunCallback<RefreshAllPrayersAction>()

            GlanceTheme(GlanceTheme.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ImageProvider(R.drawable.widget_background))
                        .clickable(onClick = onClickAction)
                ) {
                    AllPrayersWidgetContent(prayerTable)
                }
            }
        }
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

