package me.thanish.prayers.widget.prayergrid

import android.content.Context
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.state.GlanceStateDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

class PrayerGridWidget : GlanceAppWidget() {

    // Nothing is saved to disk: every redraw reads the prayer times fresh.
    override val stateDefinition: GlanceStateDefinition<*>? = null

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadAndScheduleNextRefresh(context)
        provideContent {
            // Redraw on every refresh, even an "equal" one: after a clock change the countdown needs a new start.
            val state = remember { mutableStateOf(initial, neverEqualPolicy()) }
            LaunchedEffect(Unit) {
                refreshes.collect { state.value = loadAndScheduleNextRefresh(context) }
            }
            GlanceTheme {
                PrayerGridWidgetContent(state.value)
            }
        }
    }

    companion object {
        private const val TAG = "PrayerGridWidget"
        private const val RETRY_MINUTES = 15L

        // Glance ignores update() while a widget's session is still open, so open sessions watch this instead.
        private val refreshes = MutableStateFlow(0)

        /** Marks open sessions stale; pair it with an update() so closed ones redraw too. */
        internal fun invalidate() = refreshes.update { it + 1 }

        suspend fun refreshAll(context: Context) {
            invalidate()
            PrayerGridWidget().updateAll(context)
        }

        private suspend fun loadAndScheduleNextRefresh(context: Context): PrayerGridState? =
            withContext(Dispatchers.IO) {
                val state = runCatching { PrayerGridState.load(context) }
                    .onFailure { Log.e(TAG, "Could not load prayer times", it) }
                    .getOrNull()
                val refreshAt = state?.refreshAt ?: LocalDateTime.now().plusMinutes(RETRY_MINUTES)
                PrayerGridWidgetAlarmReceiver.schedule(context, refreshAt)
                state
            }
    }
}
