package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import me.thanish.prayers.R

/**
 * NotificationOffset is the offset for notifications in minutes.
 * This represents how many minutes before Iqamah (which is 10 mins after Adhan) to notify.
 * For example, if offset is 10, notification appears at Adhan time.
 * If offset is 0, notification appears at Iqamah time (10 mins after Adhan).
 */
class NotificationOffset(val offset: Int) {
    /**
     * getLabel returns the name of the city with i18n.
     */
    fun getLabel(context: Context): String {
        if (offset == DISABLED_OFFSET) {
            return context.getString(R.string.notification_offset_disabled)
        }
        val template = context.getString(R.string.notification_offset_template)
        return String.format(template, offset)
    }

    /**
     * getMilli returns the offset in milliseconds.
     * This calculates when to show notification relative to Adhan time.
     * Notification time = Adhan + IQAMAH_OFFSET - offset
     */
    fun getMilli(): Long {
        return (IQAMAH_OFFSET_MINUTES - offset) * 60 * 1000L
    }

    /**
     * isEnabled returns true if notifications are enabled.
     */
    fun isEnabled(): Boolean {
        return offset != DISABLED_OFFSET
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * IQAMAH_OFFSET_MINUTES is the time in minutes after Adhan when Iqamah occurs.
         */
        const val IQAMAH_OFFSET_MINUTES: Int = 10

        /**
         * DISABLED_OFFSET is the offset when notifications are disabled.
         */
        const val DISABLED_OFFSET: Int = -1

        /**
         * DEFAULT_OFFSET is the default offset in minutes.
         * Default is 10 mins which means notification at Adhan time.
         */
        const val DEFAULT_OFFSET: Int = 10

        /**
         * MIN_OFFSET is the minimum offset in minutes.
         * 0 means notification at Iqamah time (10 mins after Adhan).
         */
        const val MIN_OFFSET: Int = 0

        /**
         * MAX_OFFSET is the maximum offset in minutes.
         * Max equals Iqamah offset, meaning notification at Adhan time.
         */
        const val MAX_OFFSET: Int = IQAMAH_OFFSET_MINUTES

        /**
         * STORE_KEY is the MMKV key for storing the notification offset.
         */
        private val STORE_KEY = intPreferencesKey("NotificationOffset")

        /**
         * set sets the notification offset to a specific value.
         */
        fun set(context: Context, offset: NotificationOffset) {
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
         * setEnabled sets the notification offset based on whether notifications are enabled.
         */
        fun set(context: Context, enabled: Boolean) {
            val value = if (enabled) DEFAULT_OFFSET else DISABLED_OFFSET
            setIntegerSync(context, STORE_KEY, value)
        }

        /**
         * get returns the notification offset.
         */
        fun get(context: Context): NotificationOffset {
            val offset = getIntegerSync(context, STORE_KEY, DISABLED_OFFSET)
            return NotificationOffset(offset)
        }

        /**
         * isEnabled returns true if notifications are enabled.
         */
        fun isEnabled(context: Context): Boolean {
            val offset = getIntegerSync(context, STORE_KEY, DISABLED_OFFSET)
            return offset != DISABLED_OFFSET
        }
    }
}
