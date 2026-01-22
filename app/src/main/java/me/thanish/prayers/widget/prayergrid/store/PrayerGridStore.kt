package me.thanish.prayers.widget.prayergrid.store

import android.content.Context
import androidx.datastore.core.DataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.LocalDate

/**
 * PrayerGridStore is a data store for getting all prayer times for today.
 * This will emit the prayer times table every minute.
 */
class PrayerGridStore(
    private val context: Context,
    private val interval: Long = 60_000 // Update every minute to match alarm-based updates
) : DataStore<PrayerTimeTable> {
    override val data: Flow<PrayerTimeTable>
        get() {
            return flow {
                while (true) {
                    val method = PrayerTimeMethod.get(context)
                    val city = PrayerTimeCity.get(context)
                    emit(PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate()))
                    delay(interval)
                }
            }
        }

    override suspend fun updateData(transform: suspend (t: PrayerTimeTable) -> PrayerTimeTable): PrayerTimeTable {
        val method = PrayerTimeMethod.get(context)
        val city = PrayerTimeCity.get(context)
        return PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
    }
}
