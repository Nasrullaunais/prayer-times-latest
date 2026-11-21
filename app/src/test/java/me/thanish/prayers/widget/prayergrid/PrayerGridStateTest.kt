package me.thanish.prayers.widget.prayergrid

import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.chrono.HijrahDate

class PrayerGridStateTest {

    private val today: LocalDate = LocalDate.of(2026, 11, 17)
    private val tomorrow: LocalDate = today.plusDays(1)
    private val todayTable = table(today, "04:41", "05:58", "11:57", "15:19", "17:51", "19:03")
    private val tomorrowTable = table(tomorrow, "04:42", "05:59", "11:58", "15:20", "17:52", "19:04")

    private fun stateAt(time: String, hijriOffsetDays: Int = 0) =
        PrayerGridState.at(today.atTime(LocalTime.parse(time)), todayTable, tomorrowTable, hijriOffsetDays)

    @Test
    fun `before fajr the next prayer is fajr and the widget refreshes at fajr`() {
        val state = stateAt("03:00")
        assertEquals(todayTable.fajr, state.next)
        assertNull(state.active)
        assertEquals(todayTable.fajr.time, state.refreshAt)
    }

    @Test
    fun `the countdown starts exactly at the adhan`() {
        val state = stateAt("15:19")
        assertEquals(todayTable.asr, state.active?.prayer)
        assertEquals(today.atTime(15, 28, 59), state.active?.endsAt)
        assertEquals(todayTable.maghrib, state.next)
        assertEquals(today.atTime(15, 28, 59), state.refreshAt)
    }

    @Test
    fun `the countdown ends one second early so the timer never goes negative`() {
        assertEquals(todayTable.asr, stateAt("15:28:58").active?.prayer)
        val state = stateAt("15:28:59")
        assertNull(state.active)
        assertEquals(todayTable.maghrib.time, state.refreshAt)
    }

    @Test
    fun `sunrise is skipped when choosing the next prayer`() {
        val state = stateAt("05:00")
        assertEquals(todayTable.dhohr, state.next)
        assertEquals(todayTable.dhohr.time, state.refreshAt)
        assertEquals(5, state.prayers.size)
    }

    @Test
    fun `the hijri date moves forward at sunset`() {
        val beforeSunset = stateAt("18:29:59")
        assertEquals(HijrahDate.from(today), beforeSunset.hijriDate)
        assertEquals(today.atTime(PrayerTimeTable.HIJRI_SWITCH_TIME), beforeSunset.refreshAt)
        assertEquals(HijrahDate.from(tomorrow), stateAt("18:30").hijriDate)
    }

    @Test
    fun `the hijri offset setting is applied`() {
        assertEquals(HijrahDate.from(today.minusDays(1)), stateAt("12:00", hijriOffsetDays = -1).hijriDate)
    }

    @Test
    fun `after isha the next prayer is tomorrow's fajr while today's times stay on screen`() {
        val state = stateAt("19:30")
        assertEquals(tomorrowTable.fajr, state.next)
        assertEquals(todayTable.fajr, state.prayers.first())
        assertEquals(today.atTime(PrayerTimeTable.PRAYER_SWITCH_TIME), state.refreshAt)
    }

    @Test
    fun `from 8_30 pm the grid shows tomorrow's times and refreshes at midnight`() {
        val state = stateAt("20:30")
        assertEquals(tomorrowTable.fajr, state.prayers.first())
        assertEquals(tomorrowTable.fajr, state.next)
        assertEquals(today, state.date)
        assertEquals(tomorrow.atStartOfDay(), state.refreshAt)
    }

    private fun table(date: LocalDate, vararg times: String): PrayerTimeTable {
        val method = PrayerTimeMethod.acju
        val city = PrayerTimeCity.colombo
        val (fajr, shuruk, dhohr, asr, maghrib, isha) = PrayerTimeType.entries.mapIndexed { i, type ->
            PrayerTime(method, city, type, LocalDateTime.of(date, LocalTime.parse(times[i])))
        }
        return PrayerTimeTable(method, city, date, date, fajr, shuruk, dhohr, asr, maghrib, isha)
    }

    private operator fun <T> List<T>.component6(): T = this[5]
}
