package com.example.data

import com.example.data.model.AppearanceMode
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeSchedule {

    /**
     * Prayer-time based schedule (via [SalahTimeCalculator]):
     * - Morning (Day theme): 30 min before Fajr until Asr
     * - Evening (Night theme): Asr until 60 min after Maghrib
     * - Bedtime (Night theme): 60 min after Maghrib until 30 min before next Fajr
     */
    fun currentPeriod(
        calendar: Calendar = Calendar.getInstance(),
        latitude: Double? = null,
        longitude: Double? = null,
    ): DhikrPeriod = SalahTimeCalculator.activeDhikrPeriodFor(
        now = calendar,
        latitude = latitude,
        longitude = longitude,
    )

    fun periodToCategory(period: DhikrPeriod): DhikrCategory = when (period) {
        DhikrPeriod.MORNING -> DhikrCategory.MORNING
        DhikrPeriod.EVENING -> DhikrCategory.EVENING
        DhikrPeriod.BEDTIME -> DhikrCategory.BEDTIME
    }

    fun isDayBackground(mode: AppearanceMode, period: DhikrPeriod): Boolean = when (mode) {
        AppearanceMode.DAY -> true
        AppearanceMode.NIGHT -> false
        AppearanceMode.AUTO -> period == DhikrPeriod.MORNING
    }

    fun todayDateKey(calendar: Calendar = Calendar.getInstance()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(calendar.time)
    }

    /**
     * Bedtime adhkar belong to the daily cycle that ends at the next Fajr.
     * Before today's Fajr, use the preceding local calendar date; at Fajr, use
     * today's date. Other categories continue using [todayDateKey].
     */
    fun bedtimeDateKey(
        calendar: Calendar = Calendar.getInstance(),
        latitude: Double? = null,
        longitude: Double? = null,
    ): String {
        val fajrBoundary = SalahTimeCalculator.fajrBoundaryForDate(calendar, latitude, longitude)
        if (calendar.timeInMillis >= fajrBoundary.timeInMillis) return bedtimeLocalDateKey(calendar)
        val previousDate = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        return bedtimeLocalDateKey(previousDate)
    }

    private fun bedtimeLocalDateKey(calendar: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = calendar.timeZone }
            .format(calendar.time)

    fun dateKeyFor(year: Int, monthZeroIndexed: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return todayDateKey(cal)
    }

    fun parseDateKey(dateKey: String): Calendar? {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed: Date = fmt.parse(dateKey) ?: return null
            Calendar.getInstance().apply { time = parsed }
        } catch (_: Exception) {
            null
        }
    }

    fun formatTime(hour24: Int, minute: Int, is24Hour: Boolean): String {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", safeHour, safeMinute)
        } else {
            formatTime12Hour(safeHour, safeMinute)
        }
    }

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val amPm = if (safeHour < 12) "AM" else "PM"
        val hour12 = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, safeMinute, amPm)
    }
}
