package me.thanish.prayers.widget.allprayers

import android.content.Context
import androidx.glance.state.GlanceStateDefinition
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.widget.allprayers.store.AllPrayersStore
import java.io.File

class AllPrayersWidgetState : GlanceStateDefinition<PrayerTimeTable> {
    override suspend fun getDataStore(
        context: Context,
        fileKey: String
    ): AllPrayersStore {
        return AllPrayersStore(context)
    }

    override fun getLocation(context: Context, fileKey: String): File {
        return File(context.filesDir, "datastore/$fileKey")
    }
}
