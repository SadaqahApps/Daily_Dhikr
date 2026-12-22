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
     * Exact schedule:
     * - Morning (Day theme): 02:00 AM – 01:59 PM (hour 2..13)
     * - Evening (Night theme): 02:00 PM – 08:59 PM (hour 14..20)
     * - Bedtime (Night theme): 09:00 PM – 01:59 AM (hour 21..23, 0, 1)
     */
    fun currentPeriod(calendar: Calendar = Calendar.getInstance()): DhikrPeriod {
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 2..13 -> DhikrPeriod.MORNING
            in 14..20 -> DhikrPeriod.EVENING
            else -> DhikrPeriod.BEDTIME // 21, 22, 23, 0, 1
        }
    }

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
