package me.thanish.prayers.domain

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Data class representing a single day's prayer times from the cleaned JSON format.
 */
data class DayPrayerTimes(
    @SerializedName("date") val date: String,
    @SerializedName("fajr") val fajr: String,
    @SerializedName("sunrise") val sunrise: String,
    @SerializedName("luhr") val luhr: String,
    @SerializedName("asr") val asr: String,
    @SerializedName("magrib") val magrib: String,
    @SerializedName("isha") val isha: String
)

/**
 * PrayerTimeDataNew contains data read from the prayer_times_clean.json file.
 * This uses a simple array of 366 objects with 24-hour format times.
 */
internal class PrayerTimeDataNew(
    private val data: List<DayPrayerTimes>,
    private val method: PrayerTimeMethod
) {
    private val dataByMonthDay: Map<String, DayPrayerTimes> = data.associateBy { it.date }

    /**
     * Parse a time string in 24-hour format "HH:MM" to LocalTime
     */
    private fun parseTime(timeString: String): LocalTime {
        return LocalTime.parse(timeString)
    }

    private fun getMonthDayKey(date: LocalDate): String {
        return date.format(MONTH_DAY_FORMATTER)
    }

    /**
     * Get prayer times for a specific date
     */
    private fun getDayPrayerTimes(date: LocalDate): DayPrayerTimes {
        val key = getMonthDayKey(date)
        val dayData = dataByMonthDay[key]
        if (dayData == null) {
            val errorMsg = "No data for date: $date (key: $key, data size: ${data.size})"
            Log.e(TAG, errorMsg)
            throw IllegalArgumentException(errorMsg)
        }
        return dayData
    }

    /**
     * getFajr returns the fajr prayer time as a LocalDateTime.
     */
    fun getFajr(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.fajr).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Fajr time for date: $date", e)
            throw e
        }
    }

    /**
     * getShuruk returns the sunrise time as a LocalDateTime.
     */
    fun getShuruk(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.sunrise).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Shuruk time for date: $date", e)
            throw e
        }
    }

    /**
     * getDhohr returns the dhohr prayer time as a LocalDateTime.
     */
    fun getDhohr(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.luhr).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Dhohr time for date: $date", e)
            throw e
        }
    }

    /**
     * getAsr returns the asr prayer time as a LocalDateTime.
     */
    fun getAsr(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.asr).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Asr time for date: $date", e)
            throw e
        }
    }

    /**
     * getMaghrib returns the maghrib prayer time as a LocalDateTime.
     */
    fun getMaghrib(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.magrib).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Maghrib time for date: $date", e)
            throw e
        }
    }

    /**
     * getIsha returns the isha prayer time as a LocalDateTime.
     */
    fun getIsha(date: LocalDate): LocalDateTime {
        return try {
            val dayData = getDayPrayerTimes(date)
            parseTime(dayData.isha).atDate(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Isha time for date: $date", e)
            throw e
        }
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        private const val TAG = "PrayerTimeDataNew"
        private val MONTH_DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd")

        /**
         * current keeps the prayer times in memory for faster access.
         */
        private var currentMethod: PrayerTimeMethod? = null
        private var currentCity: PrayerTimeCity? = null
        private var current: PrayerTimeDataNew? = null

        /**
         * get returns the prayer time data, loading it from assets if needed
         */
        fun get(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity): PrayerTimeDataNew {
            return try {
                if (current == null || currentMethod != method || currentCity != city) {
                    Log.d(TAG, "Loading prayer data for method: $method, city: $city")
                    val data = readAssetFile(context, method, city)
                    Log.d(TAG, "Loaded ${data.size} days of prayer data")
                    current = PrayerTimeDataNew(data, method)
                    currentMethod = method
                    currentCity = city
                }
                current as PrayerTimeDataNew
            } catch (e: Exception) {
                Log.e(TAG, "Fatal error loading prayer data for method: $method, city: $city", e)
                throw e
            }
        }

        /**
         * readAssetFile reads the appropriate prayer times JSON file based on method and city
         */
        private fun readAssetFile(
            context: Context,
            method: PrayerTimeMethod,
            city: PrayerTimeCity
        ): List<DayPrayerTimes> {
            return try {
                val path = when (method) {
                    PrayerTimeMethod.old_method -> "values/prayer_times_old_method_clean.json"
                    PrayerTimeMethod.acju -> when (city) {
                        PrayerTimeCity.colombo -> "values/prayer_times_clean.json"
                        PrayerTimeCity.kandy -> "values/KANDY_prayer_times.json"
                        PrayerTimeCity.galle -> "values/GALLE_prayer_times.json"
                        PrayerTimeCity.batticaloa -> "values/BATTICALOA_prayer_times.json"
                        PrayerTimeCity.kurunegala -> "values/KURUNEGALA_prayer_times.json"
                        PrayerTimeCity.rathnapura_kegalle -> "values/RATHNAPURA_KEGALLE_prayer_times.json"
                        PrayerTimeCity.others -> "values/prayer_times_clean.json" // Default to Colombo
                    }
                }
                Log.d(TAG, "Reading asset file: $path")
                val text = context.assets.open(path).bufferedReader().use { it.readText() }
                Log.d(TAG, "Asset file read successfully, parsing JSON (${text.length} bytes)")
                val type = object : TypeToken<List<DayPrayerTimes>>() {}.type
                val result = Gson().fromJson<List<DayPrayerTimes>>(text, type)
                if (result.isEmpty()) {
                    Log.w(TAG, "Warning: Parsed prayer times list is empty")
                }
                result
            } catch (e: Exception) {
                Log.e(TAG, "Error reading or parsing asset file for method: $method, city: $city", e)
                throw e
            }
        }
    }
}
