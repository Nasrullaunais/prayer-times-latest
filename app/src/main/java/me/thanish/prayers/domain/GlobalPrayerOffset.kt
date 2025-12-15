package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey

/**
 * GlobalPrayerOffset represents the global notification offset relative to prayer time.
 * Negative values: notify BEFORE prayer time (e.g., -5 = 5 minutes before)
 * Positive values: notify AFTER prayer time (e.g., +5 = 5 minutes after)
 * Zero: notify AT prayer time
 */
class GlobalPrayerOffset(val offset: Int) {
    /**
     * getLabel returns a user-friendly label for the offset
     */
    fun getLabel(context: Context): String {
        return when {
            offset < 0 -> "${-offset} min before"
            offset > 0 -> "$offset min after"
            else -> "At prayer time"
        }
    }

    /**
     * getMilli returns the offset in milliseconds relative to prayer time
     */
    fun getMilli(): Long {
        return offset * 60 * 1000L
    }

    companion object {
        /**
         * MIN_OFFSET is the minimum offset (10 minutes before prayer time)
         */
        const val MIN_OFFSET: Int = -10

        /**
         * MAX_OFFSET is the maximum offset (10 minutes after prayer time)
         */
        const val MAX_OFFSET: Int = 10

        /**
         * DEFAULT_OFFSET is the default (notify at prayer time)
         */
        const val DEFAULT_OFFSET: Int = 0

        /**
         * STORE_KEY for storing the global offset
         */
        private val STORE_KEY = intPreferencesKey("GlobalPrayerOffset")

        /**
         * set stores the global prayer offset
         */
        fun set(context: Context, offset: GlobalPrayerOffset) {
            val value = offset.offset.coerceIn(MIN_OFFSET, MAX_OFFSET)
            setIntegerSync(context, STORE_KEY, value)
        }

        /**
         * get retrieves the global prayer offset
         */
        fun get(context: Context): GlobalPrayerOffset {
            val offset = getIntegerSync(context, STORE_KEY, DEFAULT_OFFSET)
            return GlobalPrayerOffset(offset)
        }
    }
}

