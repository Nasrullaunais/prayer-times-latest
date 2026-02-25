package me.thanish.prayers.widget.prayergrid.store

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeType
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * PrayerGridStore provides the prayer time table for today.
 *
 * This is a simple one-shot DataStore — it emits the current prayer table once.
 * The widget is updated by AlarmManager at prayer-time boundaries;
 * the Chronometer handles smooth countdown display in the launcher process.
 */
class PrayerGridStore(
    private val context: Context
) : DataStore<PrayerTimeTable> {

    companion object {
        private const val TAG = "PrayerGridStore"

        /**
         * Creates a fallback prayer time table when data cannot be loaded.
         */
        private fun createFallbackPrayerTimeTable(context: Context): PrayerTimeTable {
            Log.w(TAG, "Using fallback prayer time table")
            val method = try {
                PrayerTimeMethod.get(context)
            } catch (e: Exception) {
                PrayerTimeMethod.acju
            }
            val city = try {
                PrayerTimeCity.get(context)
            } catch (e: Exception) {
                PrayerTimeCity.colombo
            }
            val date = LocalDate.now()
            val baseTime = LocalDateTime.now()
            return PrayerTimeTable(
                method = method,
                city = city,
                date = date,
                fajr = PrayerTime(method, city, PrayerTimeType.fajr, baseTime.withHour(5).withMinute(0)),
                shuruk = PrayerTime(method, city, PrayerTimeType.shuruk, baseTime.withHour(6).withMinute(15)),
                dhohr = PrayerTime(method, city, PrayerTimeType.dhohr, baseTime.withHour(12).withMinute(15)),
                asr = PrayerTime(method, city, PrayerTimeType.asr, baseTime.withHour(15).withMinute(30)),
                maghrib = PrayerTime(method, city, PrayerTimeType.maghrib, baseTime.withHour(18).withMinute(15)),
                isha = PrayerTime(method, city, PrayerTimeType.isha, baseTime.withHour(19).withMinute(30))
            )
        }
    }

    override val data: Flow<PrayerTimeTable>
        get() {
            return flow {
                val method = PrayerTimeMethod.get(context)
                val city = PrayerTimeCity.get(context)
                val prayerTable = PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
                Log.d(TAG, "Providing prayer table for ${prayerTable.date}")
                emit(prayerTable)
            }.catch { e ->
                Log.e(TAG, "Error loading prayer time table", e)
                emit(createFallbackPrayerTimeTable(context))
            }
        }

    override suspend fun updateData(transform: suspend (t: PrayerTimeTable) -> PrayerTimeTable): PrayerTimeTable {
        val method = PrayerTimeMethod.get(context)
        val city = PrayerTimeCity.get(context)
        return PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
    }
}
