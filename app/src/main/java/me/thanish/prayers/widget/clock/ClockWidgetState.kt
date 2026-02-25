package me.thanish.prayers.widget.clock

import android.content.Context
import androidx.glance.state.GlanceStateDefinition
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.widget.clock.store.ClockWidgetStore
import java.io.File

class ClockWidgetState : GlanceStateDefinition<PrayerTimeTable> {
    override suspend fun getDataStore(
        context: Context,
        fileKey: String
    ): ClockWidgetStore {
        return ClockWidgetStore(context)
    }

    override fun getLocation(context: Context, fileKey: String): File {
        return File(context.filesDir, "datastore/$fileKey")
    }
}
