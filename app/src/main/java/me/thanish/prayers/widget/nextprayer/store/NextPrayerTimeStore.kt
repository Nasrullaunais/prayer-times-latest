package me.thanish.prayers.widget.nextprayer.store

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
import me.thanish.prayers.domain.PrayerTimeType
import java.time.LocalDateTime

/**
 * NextPrayerTimeStore is a data store for getting next prayer time from system time.
 * This will emit the next prayer time every minute.
 */
class NextPrayerTimeStore(
    private val context: Context,
    private val interval: Long = 1_000
) : DataStore<PrayerTime> {

    companion object {
        private const val TAG = "NextPrayerTimeStore"

        /**
         * Creates a fallback prayer time when data cannot be loaded.
         * This ensures the widget doesn't crash but shows reasonable data.
         */
        private fun createFallbackPrayerTime(context: Context): PrayerTime {
            Log.w(TAG, "Using fallback prayer time")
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

            // Return a prayer time 1 hour in the future as fallback
            return PrayerTime(
                method = method,
                city = city,
                type = PrayerTimeType.dhohr,
                time = LocalDateTime.now().plusHours(1)
            )
        }
    }

    override val data: Flow<PrayerTime>
        get() {
            return flow {
                while (true) {
                    val method = PrayerTimeMethod.get(context)
                    val city = PrayerTimeCity.get(context)
                    val nextPrayer = PrayerTime.getNextPrayer(context, method, city)
                    emit(nextPrayer)
                    delay(interval)
                }
            }.catch { e ->
                Log.e(TAG, "Error in next prayer time flow", e)
                emit(createFallbackPrayerTime(context))
            }
        }

    override suspend fun updateData(transform: suspend (t: PrayerTime) -> PrayerTime): PrayerTime {
        val method = PrayerTimeMethod.get(context)
        val city = PrayerTimeCity.get(context)
        return PrayerTime.getNextPrayer(context, method, city)
    }
}
