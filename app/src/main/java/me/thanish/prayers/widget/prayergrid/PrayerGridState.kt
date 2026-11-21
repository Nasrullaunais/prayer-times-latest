package me.thanish.prayers.widget.prayergrid

import android.content.Context
import me.thanish.prayers.domain.HijriCalendarOffset
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.chrono.HijrahDate

/**
 * Everything the Prayer Grid widget shows at one moment, plus [refreshAt]:
 * the next moment any of it changes.
 */
internal data class PrayerGridState(
    val method: PrayerTimeMethod,
    val city: PrayerTimeCity,
    val date: LocalDate,
    val hijriDate: HijrahDate,
    val prayers: List<PrayerTime>,
    val next: PrayerTime,
    val active: ActivePrayer?,
    val refreshAt: LocalDateTime,
) {
    /** A prayer whose adhan has started and whose iqamah countdown is still running. */
    data class ActivePrayer(val prayer: PrayerTime, val endsAt: LocalDateTime)

    companion object {
        val ACTIVE_DURATION: Duration = Duration.ofMinutes(10)

        // Ending the countdown one second early means the live timer never shows negative time.
        private val ACTIVE_END_MARGIN: Duration = Duration.ofSeconds(1)

        fun load(context: Context, now: LocalDateTime = LocalDateTime.now()): PrayerGridState {
            val method = PrayerTimeMethod.get(context)
            val city = PrayerTimeCity.get(context)
            val today = now.toLocalDate()
            return at(
                now = now,
                today = PrayerTimeTable.forDate(context, method, city, today),
                tomorrow = PrayerTimeTable.forDate(context, method, city, today.plusDays(1)),
                hijriOffsetDays = HijriCalendarOffset.get(context).offset,
            )
        }

        /** Every rule compares with "now >= boundary", so a boundary and its refresh alarm always agree. */
        fun at(
            now: LocalDateTime,
            today: PrayerTimeTable,
            tomorrow: PrayerTimeTable,
            hijriOffsetDays: Int,
        ): PrayerGridState {
            val date = now.toLocalDate()
            val timeline = today.salah() + tomorrow.salah()

            val active = timeline.firstNotNullOfOrNull { prayer ->
                val endsAt = prayer.time + ACTIVE_DURATION - ACTIVE_END_MARGIN
                if (now >= prayer.time && now < endsAt) ActivePrayer(prayer, endsAt) else null
            }

            val boundaries = timeline.flatMap { listOf(it.time, it.time + ACTIVE_DURATION - ACTIVE_END_MARGIN) } +
                listOf(
                    date.atTime(PrayerTimeTable.HIJRI_SWITCH_TIME),
                    date.atTime(PrayerTimeTable.PRAYER_SWITCH_TIME),
                    date.plusDays(1).atStartOfDay(),
                )

            val hijriDay = if (now.toLocalTime() >= PrayerTimeTable.HIJRI_SWITCH_TIME) date.plusDays(1) else date
            val showTomorrow = now.toLocalTime() >= PrayerTimeTable.PRAYER_SWITCH_TIME

            return PrayerGridState(
                method = today.method,
                city = today.city,
                date = date,
                hijriDate = HijrahDate.from(hijriDay.plusDays(hijriOffsetDays.toLong())),
                prayers = if (showTomorrow) tomorrow.salah() else today.salah(),
                next = timeline.first { it.time > now },
                active = active,
                refreshAt = boundaries.filter { it > now }.min(),
            )
        }

        /** The five daily prayers; sunrise is not one of them. */
        private fun PrayerTimeTable.salah(): List<PrayerTime> =
            toList().filter { it.type != PrayerTimeType.shuruk }
    }
}
