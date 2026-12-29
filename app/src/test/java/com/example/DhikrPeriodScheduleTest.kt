package com.example

import com.example.data.SalahTimeCalculator
import com.example.data.TimeSchedule
import com.example.data.model.DhikrPeriod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DhikrPeriodScheduleTest {

    private fun cal(tzId: String, year: Int, monthZeroIndexed: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(year, monthZeroIndexed, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun atPrayerOffset(
        tzId: String,
        year: Int,
        monthZeroIndexed: Int,
        day: Int,
        lat: Double,
        lon: Double,
        selector: (SalahTimeCalculator.DailyPrayerMinutes) -> Double,
        deltaMinutes: Int,
    ): Calendar {
        val noon = cal(tzId, year, monthZeroIndexed, day, 12, 0)
        val offsetHours = noon.timeZone.getOffset(noon.timeInMillis) / 3_600_000.0
        val times = SalahTimeCalculator.calculatePrayerMinutes(
            year = year,
            month = monthZeroIndexed + 1,
            day = day,
            latitude = lat,
            longitude = lon,
            tzOffsetHours = offsetHours,
        )
        val targetMinute = selector(times).toInt() + deltaMinutes
        return (noon.clone() as Calendar).apply {
            add(Calendar.MINUTE, targetMinute - 720)
        }
    }

    @Test
    fun `london winter hits all five exact boundaries across midnight`() {
        val tz = "Europe/London"
        val lat = 51.5
        val lon = -0.1

        val morningStart = atPrayerOffset(tz, 2026, Calendar.DECEMBER, 27, lat, lon, { it.fajr }, -30)
        val beforeMorning = (morningStart.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val asr = atPrayerOffset(tz, 2026, Calendar.DECEMBER, 27, lat, lon, { it.asr }, 0)
        val beforeAsr = (asr.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val bedtimeStart = atPrayerOffset(tz, 2026, Calendar.DECEMBER, 27, lat, lon, { it.maghrib }, 60)
        val beforeBedtime = (bedtimeStart.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val nextMorningStart = atPrayerOffset(tz, 2026, Calendar.DECEMBER, 28, lat, lon, { it.fajr }, -30)
        val beforeNextMorning = (nextMorningStart.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }

        // 1. 30 min before Fajr: Bedtime ends, Morning begins
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(beforeMorning, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(morningStart, lat, lon))

        // 2. At Asr: Morning ends, Evening begins
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(beforeAsr, lat, lon))
        assertEquals(DhikrPeriod.EVENING, TimeSchedule.currentPeriod(asr, lat, lon))

        // 3. One hour after Maghrib: Evening ends, Bedtime begins
        assertEquals(DhikrPeriod.EVENING, TimeSchedule.currentPeriod(beforeBedtime, lat, lon))
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(bedtimeStart, lat, lon))

        // 4. After midnight: Bedtime remains available and still counts toward previous day
        val afterMidnight1 = cal(tz, 2026, Calendar.DECEMBER, 28, 0, 1)
        val afterMidnight2 = cal(tz, 2026, Calendar.DECEMBER, 28, 2, 30)
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(afterMidnight1, lat, lon))
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(afterMidnight2, lat, lon))
        assertEquals("2026-12-27", TimeSchedule.bedtimeDateKey(afterMidnight1, lat, lon))
        assertEquals("2026-12-27", TimeSchedule.bedtimeDateKey(afterMidnight2, lat, lon))
        assertEquals("2026-12-28", TimeSchedule.todayDateKey(afterMidnight2))

        // 5. 30 min before next Fajr: Bedtime ends, Morning begins
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(beforeNextMorning, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(nextMorningStart, lat, lon))
    }

    @Test
    fun `london summer handles early fajr and late maghrib without overlap`() {
        val tz = "Europe/London"
        val lat = 51.5
        val lon = -0.1

        val morningStart = atPrayerOffset(tz, 2026, Calendar.JUNE, 21, lat, lon, { it.fajr }, -30)
        val beforeMorning = (morningStart.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val asr = atPrayerOffset(tz, 2026, Calendar.JUNE, 21, lat, lon, { it.asr }, 0)
        val beforeAsr = (asr.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val bedtimeStart = atPrayerOffset(tz, 2026, Calendar.JUNE, 21, lat, lon, { it.maghrib }, 60)
        val beforeBedtime = (bedtimeStart.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }

        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(beforeMorning, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(morningStart, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(beforeAsr, lat, lon))
        assertEquals(DhikrPeriod.EVENING, TimeSchedule.currentPeriod(asr, lat, lon))
        assertEquals(DhikrPeriod.EVENING, TimeSchedule.currentPeriod(beforeBedtime, lat, lon))
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(bedtimeStart, lat, lon))
    }

    @Test
    fun `dst spring forward and fall back days switch at exact local prayer boundaries`() {
        val tz = "Europe/London"
        val lat = 51.5
        val lon = -0.1

        // Spring forward: 2026-03-29 (01:00 GMT -> 02:00 BST)
        val springMorning = atPrayerOffset(tz, 2026, Calendar.MARCH, 29, lat, lon, { it.fajr }, -30)
        val springBefore = (springMorning.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val springAsr = atPrayerOffset(tz, 2026, Calendar.MARCH, 29, lat, lon, { it.asr }, 0)
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(springBefore, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(springMorning, lat, lon))
        assertEquals(DhikrPeriod.EVENING, TimeSchedule.currentPeriod(springAsr, lat, lon))

        // Fall back: 2026-10-25 (02:00 BST -> 01:00 GMT)
        val fallMorning = atPrayerOffset(tz, 2026, Calendar.OCTOBER, 25, lat, lon, { it.fajr }, -30)
        val fallBefore = (fallMorning.clone() as Calendar).apply { add(Calendar.MINUTE, -1) }
        val fallBedtime = atPrayerOffset(tz, 2026, Calendar.OCTOBER, 25, lat, lon, { it.maghrib }, 60)
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(fallBefore, lat, lon))
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(fallMorning, lat, lon))
        assertEquals(DhikrPeriod.BEDTIME, TimeSchedule.currentPeriod(fallBedtime, lat, lon))
    }

    @Test
    fun `null or mismatched coordinates fall back cleanly`() {
        val londonMidday = cal("Europe/London", 2026, Calendar.DECEMBER, 28, 12, 0)
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(londonMidday, null, null))

        // Stale Tokyo coordinates with Los Angeles timezone still align to LA daytime
        val laMidday = cal("America/Los_Angeles", 2026, Calendar.DECEMBER, 28, 12, 0)
        assertEquals(DhikrPeriod.MORNING, TimeSchedule.currentPeriod(laMidday, 35.7, 139.7))
    }
}
