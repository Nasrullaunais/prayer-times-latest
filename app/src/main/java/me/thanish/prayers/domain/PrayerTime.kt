package me.thanish.prayers.domain

import android.content.Context
import me.thanish.prayers.R
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * PrayerTime is a data class representing a prayer time.
 */
data class PrayerTime(
    val method: PrayerTimeMethod,
    val city: PrayerTimeCity,
    val type: PrayerTimeType,
    val time: LocalDateTime
) {
    /**
     * getIntId returns a unique integer id for the prayer time.
     */
    fun getIntId(): Int {
        return getStringId().hashCode()
    }

    /**
     * getStringId returns a unique string id for the prayer time.
     */
    fun getStringId(): String {
        return "${method}|${city}|${type}|${time}"
    }

    /**
     * getEpochSeconds returns the epoch seconds for the prayer time.
     */
    fun getEpochSeconds(): Int {
        val zone = ZoneId.systemDefault()
        return time.atZone(zone).toInstant().epochSecond.toInt()
    }

    /**
     * getEpochMilli returns the epoch milli seconds for the prayer time.
     */
    fun getEpochMilli(): Long {
        val zone = ZoneId.systemDefault()
        return time.atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * getTimeString returns the time string for the prayer time without date.
     */
    fun getTimeString(): String {
        return time.toLocalTime().toString()
    }

    /**
     * getUntilString returns the time string for the prayer time from system time.
     * Eg: "in 32min", "in 1h 20min", etc.
     */
    fun getUntilString(context: Context): String {
        val now = LocalDateTime.now()
        val duration = java.time.Duration.between(now, time).seconds
        val m = (duration / 60) % 60
        val h = duration / (60 * 60)
        if (h > 0) {
            return context.resources.getString(R.string.prayers_time_until_hm, h, m)
        }
        return context.resources.getString(R.string.prayers_time_until_m, m)
    }

    /**
     * isCurrentPrayer returns true if the prayer time is the current prayer time.
     */
    fun isCurrentPrayer(): Boolean {
        val now = LocalDateTime.now()
        return now > time && now.plusSeconds(ACTIVE_DURATION_SECONDS) < time
    }

    /**
     * isNextPrayer returns true if the prayer time is the next prayer time.
     */
    fun isNextPrayer(context: Context): Boolean {
        return getNext(context, method, city, 1).firstOrNull() == this
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * ACTIVE_DURATION_SECONDS is the duration to consider a prayer as current.
         */
        const val ACTIVE_DURATION_SECONDS: Long = 30 * 60

        /**
         * Simple cache for getNext() results to avoid regenerating same list multiple times.
         * Cache key: "method|city|count|fromMinute"
         * Cache invalidates every minute (sufficient for prayer times)
         */
        @Volatile
        private var cachedNextPrayers: Pair<String, List<PrayerTime>>? = null

        /**
         * fromStringId creates a prayer time from a string id.
         */
        fun fromStringId(id: String): PrayerTime? {
            val parts = id.split("|")
            if (parts.size != 4) {
                return null
            }
            val method = PrayerTimeMethod.valueOf(parts[0])
            val city = PrayerTimeCity.valueOf(parts[1])
            val type = PrayerTimeType.valueOf(parts[2])
            val time = LocalDateTime.parse(parts[3])
            return PrayerTime(method, city, type, time)
        }


        /**
         * getNextPrayer returns the next prayer time that hasn't started yet.
         * This ensures we don't highlight prayers that are currently happening.
         */
        fun getNextPrayer(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity): PrayerTime {
            val now = LocalDateTime.now()
            // Get next prayers and find the first one that is still in the future
            val prayers = getNext(context, method, city, 10, now)
            val item = prayers.firstOrNull { prayer ->
                // Only consider prayers that haven't started yet
                prayer.time.isAfter(now)
            } ?: prayers.firstOrNull()
            ?: throw Exception("No prayer times found for $city ($method)")
            return item
        }

        /**
         * getNext returns the next N prayer times starting from the given datetime.
         * Results are cached per minute to avoid redundant calculations during bulk operations.
         * Note: This returns all prayers >= from time. Use getNextPrayer() for the actual next prayer.
         */
        fun getNext(
            context: Context,
            method: PrayerTimeMethod,
            city: PrayerTimeCity,
            count: Int,
            from: LocalDateTime = LocalDateTime.now()
        ): List<PrayerTime> {
            // Create cache key (minute-level precision is sufficient for prayer times)
            val fromMinute = from.withSecond(0).withNano(0)
            val cacheKey = "$method|$city|$count|$fromMinute"

            // Check cache
            cachedNextPrayers?.let { (key, prayers) ->
                if (key == cacheKey) {
                    return prayers
                }
            }

            // Generate prayer list
            val list = mutableListOf<PrayerTime>()
            var date = from.toLocalDate()
            while (list.size < count) {
                val prayerTimes = PrayerTimeTable.forDate(context, method, city, date).toList()
                for (prayerTime in prayerTimes) {
                    // Only include prayers that are at or after the from time
                    if (!prayerTime.time.isBefore(from)) {
                        list.add(prayerTime)
                    }
                }
                date = date.plusDays(1)
            }

            val result = list.take(count)

            // Cache the result
            cachedNextPrayers = Pair(cacheKey, result)

            return result
        }
    }
}
