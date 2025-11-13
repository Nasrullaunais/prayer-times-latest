package me.thanish.prayers.domain

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * PrayerTimeData contains data read from asset json files.
 * Now uses the new prayer_times_updated.json format with human-readable times.
 */
internal class PrayerTimeData(
    val method: PrayerTimeMethod,
    val city: PrayerTimeCity,
    private val dataSource: PrayerTimeDataNew
) {
    /**
     * getFajr returns the fajr prayer time as a LocalDateTime.
     */
    fun getFajr(date: LocalDate): LocalDateTime {
        return dataSource.getFajr(date)
    }

    /**
     * getShuruk returns the shuruk prayer time as a LocalDateTime.
     */
    fun getShuruk(date: LocalDate): LocalDateTime {
        return dataSource.getShuruk(date)
    }

    /**
     * getDhohr returns the dhohr prayer time as a LocalDateTime.
     */
    fun getDhohr(date: LocalDate): LocalDateTime {
        return dataSource.getDhohr(date)
    }

    /**
     * getAsr returns the asr prayer time as a LocalDateTime.
     */
    fun getAsr(date: LocalDate): LocalDateTime {
        return dataSource.getAsr(date)
    }

    /**
     * getMaghrib returns the maghrib prayer time as a LocalDateTime.
     */
    fun getMaghrib(date: LocalDate): LocalDateTime {
        return dataSource.getMaghrib(date)
    }

    /**
     * getIsha returns the isha prayer time as a LocalDateTime.
     */
    fun getIsha(date: LocalDate): LocalDateTime {
        return dataSource.getIsha(date)
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * current keeps the prayer times in memory for faster access.
         */
        private var current: PrayerTimeData? = null

        /**
         * get returns prayer time data.
         * Note: method and city parameters are kept for backward compatibility
         * but the new dataset is universal (not specific to method/city).
         */
        fun get(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity): PrayerTimeData {
            if (current == null || current!!.city != city || current!!.method != method) {
                val dataSource = PrayerTimeDataNew.get(context, method, city)
                current = PrayerTimeData(method, city, dataSource)
            }
            return current as PrayerTimeData
        }
    }
}
