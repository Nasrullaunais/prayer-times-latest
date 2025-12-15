package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey

/**
 * PrayerNotificationOffsets manages individual notification offsets for each prayer time.
 * These are advanced settings that allow users to customize notification timing per prayer.
 */
data class PrayerNotificationOffsets(
    val fajr: Int = 0,
    val dhohr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    /**
     * Get offset for a specific prayer type
     */
    fun getOffset(type: PrayerTimeType): Int {
        return when (type) {
            PrayerTimeType.fajr -> fajr
            PrayerTimeType.dhohr -> dhohr
            PrayerTimeType.asr -> asr
            PrayerTimeType.maghrib -> maghrib
            PrayerTimeType.isha -> isha
            PrayerTimeType.shuruk -> 0 // No notifications for sunrise
        }
    }

    /**
     * Create a copy with updated offset for a specific prayer type
     */
    fun withOffset(type: PrayerTimeType, offset: Int): PrayerNotificationOffsets {
        return when (type) {
            PrayerTimeType.fajr -> copy(fajr = offset)
            PrayerTimeType.dhohr -> copy(dhohr = offset)
            PrayerTimeType.asr -> copy(asr = offset)
            PrayerTimeType.maghrib -> copy(maghrib = offset)
            PrayerTimeType.isha -> copy(isha = offset)
            PrayerTimeType.shuruk -> this // No offset for sunrise
        }
    }

    companion object {
        /**
         * MIN_OFFSET is the minimum offset in minutes for regular prayers (can be negative for after iqamah)
         */
        const val MIN_OFFSET: Int = -10

        /**
         * MAX_OFFSET is the maximum offset in minutes for regular prayers (before adhan)
         */
        const val MAX_OFFSET: Int = 10

        /**
         * FAJR_MIN_OFFSET is the minimum offset in minutes for Fajr (broader range)
         */
        const val FAJR_MIN_OFFSET: Int = -30

        /**
         * FAJR_MAX_OFFSET is the maximum offset in minutes for Fajr (broader range)
         */
        const val FAJR_MAX_OFFSET: Int = 30

        /**
         * Get the min offset for a specific prayer type
         */
        fun getMinOffset(type: PrayerTimeType): Int {
            return if (type == PrayerTimeType.fajr) FAJR_MIN_OFFSET else MIN_OFFSET
        }

        /**
         * Get the max offset for a specific prayer type
         */
        fun getMaxOffset(type: PrayerTimeType): Int {
            return if (type == PrayerTimeType.fajr) FAJR_MAX_OFFSET else MAX_OFFSET
        }

        /**
         * Store keys for each prayer time offset
         */
        private val FAJR_KEY = intPreferencesKey("PrayerNotificationOffset_Fajr")
        private val DHOHR_KEY = intPreferencesKey("PrayerNotificationOffset_Dhohr")
        private val ASR_KEY = intPreferencesKey("PrayerNotificationOffset_Asr")
        private val MAGHRIB_KEY = intPreferencesKey("PrayerNotificationOffset_Maghrib")
        private val ISHA_KEY = intPreferencesKey("PrayerNotificationOffset_Isha")

        /**
         * set stores the prayer notification offsets
         */
        fun set(context: Context, offsets: PrayerNotificationOffsets) {
            setIntegerSync(context, FAJR_KEY, offsets.fajr)
            setIntegerSync(context, DHOHR_KEY, offsets.dhohr)
            setIntegerSync(context, ASR_KEY, offsets.asr)
            setIntegerSync(context, MAGHRIB_KEY, offsets.maghrib)
            setIntegerSync(context, ISHA_KEY, offsets.isha)
        }

        /**
         * get returns the prayer notification offsets
         */
        fun get(context: Context): PrayerNotificationOffsets {
            return PrayerNotificationOffsets(
                fajr = getIntegerSync(context, FAJR_KEY, 0),
                dhohr = getIntegerSync(context, DHOHR_KEY, 0),
                asr = getIntegerSync(context, ASR_KEY, 0),
                maghrib = getIntegerSync(context, MAGHRIB_KEY, 0),
                isha = getIntegerSync(context, ISHA_KEY, 0)
            )
        }

        /**
         * setForPrayer sets the offset for a specific prayer time
         */
        fun setForPrayer(context: Context, type: PrayerTimeType, offset: Int) {
            val current = get(context)
            val updated = current.withOffset(type, offset)
            set(context, updated)
        }
    }
}

