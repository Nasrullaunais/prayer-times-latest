package me.thanish.prayers.widget.clock.store

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import kotlinx.coroutines.delay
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
 * ClockWidgetStore is a data store for the clock widget.
 * This will emit the prayer times table every second to trigger UI updates.
 */
class ClockWidgetStore(
    private val context: Context,
    private val interval: Long = 1_000 // Update every second
) : DataStore<PrayerTimeTable> {

    companion object {
        private const val TAG = "ClockWidgetStore"

        /**
         * Creates a fallback prayer time table when data cannot be loaded.
         * This ensures the widget doesn't crash but shows reasonable data.
         */
        private fun createFallbackPrayerTimeTable(context: Context): PrayerTimeTable {
            Log.w(TAG, "Using fallback prayer time table")
            val method = try {
                PrayerTimeMethod.get(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get method, using default", e)
                PrayerTimeMethod.acju
            }

            val city = try {
                PrayerTimeCity.get(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get city, using default", e)
                PrayerTimeCity.colombo
            }

            val date = LocalDate.now()
            val baseTime = LocalDateTime.now()

            // Create fallback prayer times with reasonable defaults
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
                while (true) {
                    val method = PrayerTimeMethod.get(context)
                    val city = PrayerTimeCity.get(context)
                    val prayerTable = PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
                    emit(prayerTable)
                    delay(interval)
                }
            }.catch { e ->
                Log.e(TAG, "Error in prayer time table flow", e)
                emit(createFallbackPrayerTimeTable(context))
            }
        }

    override suspend fun updateData(transform: suspend (t: PrayerTimeTable) -> PrayerTimeTable): PrayerTimeTable {
        val method = PrayerTimeMethod.get(context)
        val city = PrayerTimeCity.get(context)
        return PrayerTimeTable.forDate(context, method, city, PrayerTimeTable.getDisplayDate())
    }
}
