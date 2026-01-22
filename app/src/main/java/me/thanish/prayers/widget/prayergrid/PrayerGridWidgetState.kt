package me.thanish.prayers.widget.prayergrid

import android.content.Context
import androidx.glance.state.GlanceStateDefinition
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.widget.prayergrid.store.PrayerGridStore
import java.io.File

class PrayerGridWidgetState : GlanceStateDefinition<PrayerTimeTable> {
    override suspend fun getDataStore(
        context: Context,
        fileKey: String
    ): PrayerGridStore {
        return PrayerGridStore(context)
    }

    override fun getLocation(context: Context, fileKey: String): File {
        return File(context.filesDir, "datastore/$fileKey")
    }
}
