package me.thanish.prayers.domain

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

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
    /**
     * Parse a time string in 24-hour format "HH:MM" to LocalTime
     */
    private fun parseTime(timeString: String): LocalTime {
        return LocalTime.parse(timeString)
    }

    /**
     * Get the day-of-year index (0-based) for a given date
     */
    private fun getDayOfYearIndex(date: LocalDate): Int {
        return date.dayOfYear - 1  // Convert from 1-based to 0-based index
    }

    /**
     * Get prayer times for a specific date
     */
    private fun getDayPrayerTimes(date: LocalDate): DayPrayerTimes {
        val index = getDayOfYearIndex(date)
        if (index < 0 || index >= data.size) {
            throw IllegalArgumentException("No data for date: $date (day of year: ${date.dayOfYear})")
        }
        return data[index]
    }

    /**
     * getFajr returns the fajr prayer time as a LocalDateTime.
     */
    fun getFajr(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.fajr).atDate(date)
    }

    /**
     * getShuruk returns the sunrise time as a LocalDateTime.
     */
    fun getShuruk(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.sunrise).atDate(date)
    }

    /**
     * getDhohr returns the dhohr prayer time as a LocalDateTime.
     */
    fun getDhohr(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.luhr).atDate(date)
    }

    /**
     * getAsr returns the asr prayer time as a LocalDateTime.
     */
    fun getAsr(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.asr).atDate(date)
    }

    /**
     * getMaghrib returns the maghrib prayer time as a LocalDateTime.
     */
    fun getMaghrib(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.magrib).atDate(date)
    }

    /**
     * getIsha returns the isha prayer time as a LocalDateTime.
     */
    fun getIsha(date: LocalDate): LocalDateTime {
        val dayData = getDayPrayerTimes(date)
        return parseTime(dayData.isha).atDate(date)
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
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
            if (current == null || currentMethod != method || currentCity != city) {
                current = PrayerTimeDataNew(readAssetFile(context, method, city), method)
                currentMethod = method
                currentCity = city
            }
            return current as PrayerTimeDataNew
        }

        /**
         * readAssetFile reads the appropriate prayer times JSON file based on method and city
         */
        private fun readAssetFile(
            context: Context,
            method: PrayerTimeMethod,
            city: PrayerTimeCity
        ): List<DayPrayerTimes> {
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
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<DayPrayerTimes>>() {}.type
            return Gson().fromJson(text, type)
        }
    }
}
