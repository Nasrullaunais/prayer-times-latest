package me.thanish.prayers.widget.allprayers

import android.content.Context
import android.os.Build
import androidx.compose.ui.unit.DpSize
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
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTimeTable

class AllPrayersWidget : GlanceAppWidget() {
    /**
     * stateDefinition is used to store the state of the widget.
     */
    override val stateDefinition: GlanceStateDefinition<PrayerTimeTable> get() = AllPrayersWidgetState()

    /**
     * Use Exact sizing for true continuous size responsiveness.
     * This ensures the widget adapts to the EXACT size continuously,
     * not just predefined breakpoints.
     */
    override val sizeMode: SizeMode = SizeMode.Exact

    /**
     * provideGlance is called when the widget is created.
     */
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prayerTable = currentState<PrayerTimeTable>()
            val onClickAction = actionRunCallback<RefreshAllPrayersAction>()
            val size = LocalSize.current

            // Calculate padding compensation for different Android versions and launchers
            // Older Android versions and some launchers add extra padding
            val needsPaddingCompensation = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            val compensationPadding = if (needsPaddingCompensation) {
                // Negative padding to counteract launcher padding on older devices
                0.dp
            } else {
                0.dp
            }

            GlanceTheme(GlanceTheme.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(compensationPadding)
                        .cornerRadius(16.dp)
                        .background(ImageProvider(R.drawable.widget_background))
                        .clickable(onClick = onClickAction)
                ) {
                    AllPrayersWidgetContent(prayerTable, size)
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
