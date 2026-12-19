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

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }
}
