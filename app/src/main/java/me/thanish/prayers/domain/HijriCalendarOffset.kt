package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import me.thanish.prayers.R

/**
 * HijriCalendarOffset is the offset for the hijri calendar.
 */
class HijriCalendarOffset(val offset: Int) {
    /**
     * getLabel returns the name of the offset with i18n.
     */
    fun getLabel(context: Context): String {
        val template = context.getString(R.string.hijri_calendar_offset_template)
        val sign = when {
            offset > 0 -> "+"
            offset < 0 -> ""  // Negative sign is already included in the number
            else -> ""
        }
        return String.format(template, sign + offset)
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * DISABLED_OFFSET represents no adjustment to the Hijri date (zero offset).
         */
        const val DISABLED_OFFSET: Int = 0

        /**
         * DEFAULT_OFFSET is the default offset applied on first launch (-1 day).
         * Hijri dates in Sri Lanka typically start one day earlier compared to
         * the astronomical calculation, so -1 is a sensible default.
         */
        const val DEFAULT_OFFSET: Int = -1

        /**
         * MIN_OFFSET is the minimum offset in days (can adjust -3 days).
         */
        const val MIN_OFFSET: Int = -3

        /**
         * MAX_OFFSET is the maximum offset in days (can adjust +3 days).
         */
        const val MAX_OFFSET: Int = 3

        /**
         * STORE_KEY is the MMKV key for storing the hijri calendar offset.
         */
        private val STORE_KEY = intPreferencesKey("HijriCalendarOffset")

        /**
         * set sets the notification offset to a specific value.
         */
        fun set(context: Context, offset: HijriCalendarOffset) {
            val value = if (offset.offset == DISABLED_OFFSET) {
                DISABLED_OFFSET
            } else if (offset.offset < MIN_OFFSET) {
                MIN_OFFSET
            } else if (offset.offset > MAX_OFFSET) {
                MAX_OFFSET
            } else {
                offset.offset
            }
            setIntegerSync(context, STORE_KEY, value)
        }

        /**
         * get returns the notification offset.
         */
        fun get(context: Context): HijriCalendarOffset {
            val offset = getIntegerSync(context, STORE_KEY, DEFAULT_OFFSET)
            return HijriCalendarOffset(offset)
        }
    }
}
