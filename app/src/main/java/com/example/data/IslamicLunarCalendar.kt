package com.example.data

import android.icu.util.IslamicCalendar
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations

data class IslamicMoonInfo(
    val hijriDay: Int,
    val hijriMonthName: String,
    val hijriYear: Int,
    /** Normalized lunar phase in [0f, 1f): 0 = New Moon, 0.25 = First Quarter, 0.5 = Full Moon (Badr), 0.75 = Last Quarter */
    val phaseFraction: Float,
    val phaseName: String,
    val illuminationPercent: Int,
) {
    val formattedHijriDate: String
        get() = "$hijriDay $hijriMonthName $hijriYear AH"

    fun formattedDate(language: AppLanguage): String {
        val yearPart = DhikrTranslations.uiFormat("hijri_year_fmt", language, "{0} AH", hijriYear)
        return "$hijriDay $hijriMonthName $yearPart"
    }
}

object IslamicLunarCalendar {

    private val monthNames = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah",
    )

    fun currentMoonInfo(
        language: AppLanguage = AppLanguage.ENGLISH,
        correctionDays: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
    ): IslamicMoonInfo {
        val cal = try {
            IslamicCalendar().apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeInMillis = nowMillis
            }
        } catch (_: Throwable) {
            IslamicCalendar().apply {
                timeInMillis = nowMillis
            }
        }

        val clampedCorrection = correctionDays.coerceIn(-3, 3)
        if (clampedCorrection != 0) {
            cal.add(IslamicCalendar.DAY_OF_MONTH, clampedCorrection)
        }

        val day = cal.get(IslamicCalendar.DAY_OF_MONTH).coerceIn(1, 30)
        val monthIdx = cal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val year = cal.get(IslamicCalendar.YEAR)

        // Synodic lunar month is ~29.53 days. Islamic day 1 begins at the sighting of the new crescent.
        val phase = ((day - 0.5f) / 29.53f).coerceIn(0f, 0.999f)
        val illumination = ((1f - kotlin.math.cos(phase * 2.0 * Math.PI)) * 50.0).toInt().coerceIn(0, 100)

        val (phaseKey, phaseFallback) = when (day) {
            1 -> "new" to "New Moon · Hilal"
            in 2..6 -> "waxing_crescent" to "Waxing Crescent"
            in 7..8 -> "first_quarter" to "First Quarter"
            in 9..12 -> "waxing_gibbous" to "Waxing Gibbous"
            in 13..15 -> "full" to "Full Moon · Badr"
            in 16..20 -> "waning_gibbous" to "Waning Gibbous"
            in 21..23 -> "last_quarter" to "Last Quarter"
            in 24..28 -> "waning_crescent" to "Waning Crescent"
            else -> "late_crescent" to "Late Crescent"
        }

        val localizedMonth = DhikrTranslations.hijriMonth(monthIdx, language, monthNames[monthIdx])
        val localizedPhase = DhikrTranslations.moonPhase(phaseKey, language, phaseFallback)

        return IslamicMoonInfo(
            hijriDay = day,
            hijriMonthName = localizedMonth,
            hijriYear = year,
            phaseFraction = phase,
            phaseName = localizedPhase,
            illuminationPercent = illumination,
        )
    }

    fun shortLabel(info: IslamicMoonInfo, language: AppLanguage = AppLanguage.ENGLISH): String =
        "${info.phaseName} · ${info.formattedDate(language)}"
}
