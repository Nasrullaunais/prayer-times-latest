package me.thanish.prayers.domain

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

/**
 * PrayerTimeTable is a data class representing a prayer time table.
 * This contains all the prayer times for a given date and given city.
 *
 * @property date The date used for prayer time data lookup. After 8:30 PM this shifts
 *                to the next day so tomorrow's prayer times are shown.
 * @property displayDate The actual calendar date for display purposes. This is what
 *                gets shown as the Gregorian date in widgets and UI — it always stays
 *                on today's date until midnight.
 */
data class PrayerTimeTable(
    val method: PrayerTimeMethod,
    val city: PrayerTimeCity,
    val date: LocalDate,
    val displayDate: LocalDate,
    val fajr: PrayerTime,
    val shuruk: PrayerTime,
    val dhohr: PrayerTime,
    val asr: PrayerTime,
    val maghrib: PrayerTime,
    val isha: PrayerTime,
) {
    /**
     * toList returns a list of prayer times in order.
     */
    fun toList(): List<PrayerTime> {
        return listOf(fajr, shuruk, dhohr, asr, maghrib, isha)
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * PRAYER_SWITCH_TIME is the time after which we show tomorrow's prayer times.
         * Set to 8:30 PM (20:30) — after this time, prayer display switches to next day
         * so users see upcoming times for the evening/morning ahead.
         */
        val PRAYER_SWITCH_TIME: LocalTime = LocalTime.of(20, 30)

        /**
         * HIJRI_SWITCH_TIME is the time after which the hijri date advances to the next day.
         * Set to 6:30 PM (18:30) — approximating sunset, when the Islamic day begins.
         */
        val HIJRI_SWITCH_TIME: LocalTime = LocalTime.of(18, 30)

        /**
         * getDisplayDate returns the date to use for prayer time lookup.
         * After PRAYER_SWITCH_TIME (8:30 PM), this returns tomorrow's date
         * so the next day's prayer times are shown.
         */
        fun getDisplayDate(): LocalDate {
            val now = LocalTime.now()
            return if (now.isAfter(PRAYER_SWITCH_TIME)) {
                LocalDate.now().plusDays(1)
            } else {
                LocalDate.now()
            }
        }

        /**
         * getHijriDisplayDate returns the date to use for hijri calendar lookup.
         * After HIJRI_SWITCH_TIME (6:30 PM / sunset), this returns tomorrow's date
         * because the Islamic day starts at sunset.
         */
        fun getHijriDisplayDate(): LocalDate {
            val now = LocalTime.now()
            return if (now.isAfter(HIJRI_SWITCH_TIME)) {
                LocalDate.now().plusDays(1)
            } else {
                LocalDate.now()
            }
        }

        /**
         * forDate creates a prayer time table for a specific date.
         * Both [date] and [displayDate] are set to the passed [date] — this is used
         * for browsing dates in the picker, where the display date matches the lookup.
         */
        fun forDate(
            context: Context,
            method: PrayerTimeMethod,
            city: PrayerTimeCity,
            date: LocalDate
        ): PrayerTimeTable {
            val data = PrayerTimeData.get(context, method, city)

            return PrayerTimeTable(
                method = method,
                city = city,
                date = date,
                displayDate = date,
                fajr = PrayerTime(method, city, PrayerTimeType.fajr, data.getFajr(date)),
                shuruk = PrayerTime(method, city, PrayerTimeType.shuruk, data.getShuruk(date)),
                dhohr = PrayerTime(method, city, PrayerTimeType.dhohr, data.getDhohr(date)),
                asr = PrayerTime(method, city, PrayerTimeType.asr, data.getAsr(date)),
                maghrib = PrayerTime(method, city, PrayerTimeType.maghrib, data.getMaghrib(date)),
                isha = PrayerTime(method, city, PrayerTimeType.isha, data.getIsha(date)),
            )
        }

        /**
         * forToday creates a prayer time table for today.
         * - [date] is set to [getDisplayDate] (may shift to tomorrow after 8:30 PM
         *   so users see the next day's prayer times).
         * - [displayDate] is always [LocalDate.now] so the Gregorian date shown to
         *   the user stays on today until midnight.
         */
        fun forToday(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity): PrayerTimeTable {
            val lookupDate = getDisplayDate()
            val table = forDate(context, method, city, lookupDate)
            return table.copy(displayDate = LocalDate.now())
        }
    }
}
