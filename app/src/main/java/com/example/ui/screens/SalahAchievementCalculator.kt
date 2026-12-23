package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.SalahStreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.viewmodel.MainUiState
import kotlin.math.roundToInt

private fun maxConsecutiveSalahRun(
    records: Map<String, SalahStreakDay>,
    predicate: (SalahStreakDay) -> Boolean,
): Int {
    val dates = records.values
        .filter(predicate)
        .mapNotNull { TimeSchedule.parseDateKey(it.dateKey) }
        .sortedBy { it.timeInMillis }

    var longest = 0
    var run = 0
    var prevMillis: Long? = null
    val dayMs = 24L * 60L * 60L * 1000L
    for (cal in dates) {
        val ms = cal.timeInMillis
        if (prevMillis == null) {
            run = 1
        } else {
            val diffDays = ((ms - prevMillis).toDouble() / dayMs).roundToInt()
            run = when {
                diffDays == 1 -> run + 1
                diffDays == 0 -> run
                else -> 1
            }
        }
        if (run > longest) longest = run
        prevMillis = ms
    }
    return longest
}

internal fun computeSalahAchievements(state: MainUiState, lang: AppLanguage): List<AchievementBadge> {
    val stats = state.salahStreakStats
    val totalSalahDhikrs = state.totalCompletedSalahDhikrs
    val longestStreak = stats.longestStreakDays
    val activeDays = state.salahStreakRecords.values.count { it.anyDone }
    val longestAllFiveRun = maxConsecutiveSalahRun(state.salahStreakRecords) { it.allFiveDone }

    return listOf(
        // Starter (6: First steps + all 5 obligatory prayers Fajr-Isha)
        AchievementBadge(
            id = "salah_first_steps",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("ach_first_steps_t", lang, "First steps"),
            description = DhikrTranslations.ui(
                "ach_salah_first_steps_d",
                lang,
                "Complete your first After Salah dhikr (Fajr–Isha).",
            ),
            current = if (totalSalahDhikrs >= 1 || stats.totalSessionsCompleted >= 1) 1 else 0,
            target = 1,
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            accentTint = Color(0xFFC8B47E),
        ),
        AchievementBadge(
            id = "salah_fajr_badge",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("salah_fajr", lang, "Fajr"),
            description = DhikrTranslations.ui("ach_salah_fajr_d", lang, "Complete a full After Fajr dhikr session."),
            current = if (stats.totalFajr >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.WbTwilight,
            accentTint = Color(0xFFF0B45A),
        ),
        AchievementBadge(
            id = "salah_dhuhr_badge",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("salah_dhuhr", lang, "Dhuhr"),
            description = DhikrTranslations.ui("ach_salah_dhuhr_d", lang, "Complete a full After Dhuhr dhikr session."),
            current = if (stats.totalDhuhr >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.WbSunny,
            accentTint = Color(0xFFE8A45C),
        ),
        AchievementBadge(
            id = "salah_asr_badge",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("salah_asr", lang, "Asr"),
            description = DhikrTranslations.ui("ach_salah_asr_d", lang, "Complete a full After Asr dhikr session."),
            current = if (stats.totalAsr >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.Schedule,
            accentTint = Color(0xFFDF8B68),
        ),
        AchievementBadge(
            id = "salah_maghrib_badge",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("salah_maghrib", lang, "Maghrib"),
            description = DhikrTranslations.ui("ach_salah_maghrib_d", lang, "Complete a full After Maghrib dhikr session."),
            current = if (stats.totalMaghrib >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.NightsStay,
            accentTint = Color(0xFFB78CE2),
        ),
        AchievementBadge(
            id = "salah_isha_badge",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("salah_isha", lang, "Isha"),
            description = DhikrTranslations.ui("ach_salah_isha_d", lang, "Complete a full After Isha dhikr session."),
            current = if (stats.totalIsha >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.Bedtime,
            accentTint = Color(0xFF7CA7E8),
        ),

        // Consistency (3)
        AchievementBadge(
            id = "salah_dedication",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_dedication_t", lang, "Dedication"),
            description = DhikrTranslations.ui(
                "ach_salah_dedication_d",
                lang,
                "Maintain an After Salah dhikr streak for 7 consecutive days.",
            ),
            current = longestStreak,
            target = 7,
            icon = Icons.Rounded.Verified,
            accentTint = Color(0xFFD6A85E),
        ),
        AchievementBadge(
            id = "salah_persistence",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_persistence_t", lang, "Persistence"),
            description = DhikrTranslations.ui(
                "ach_salah_persistence_d",
                lang,
                "Maintain an After Salah dhikr streak for 30 consecutive days.",
            ),
            current = longestStreak,
            target = 30,
            icon = Icons.Rounded.LocalFireDepartment,
            accentTint = Color(0xFFDFB054),
        ),
        AchievementBadge(
            id = "salah_discipline",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_discipline_t", lang, "Discipline"),
            description = DhikrTranslations.ui(
                "ach_salah_discipline_d",
                lang,
                "Maintain an After Salah dhikr streak for 100 consecutive days.",
            ),
            current = longestStreak,
            target = 100,
            icon = Icons.Rounded.Diamond,
            accentTint = Color(0xFF83C6E8),
        ),

        // Milestones (3)
        AchievementBadge(
            id = "salah_dhikrs_100",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_100_t", lang, "100 Dhikrs"),
            description = DhikrTranslations.ui(
                "ach_salah_100_d",
                lang,
                "Complete 100 After Salah dhikr entries across Fajr–Isha.",
            ),
            current = totalSalahDhikrs,
            target = 100,
            icon = Icons.Rounded.Grain,
            accentTint = Color(0xFF95C49E),
        ),
        AchievementBadge(
            id = "salah_dhikrs_500",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_500_t", lang, "500 Dhikrs"),
            description = DhikrTranslations.ui(
                "ach_salah_500_d",
                lang,
                "Complete 500 After Salah dhikr entries across Fajr–Isha.",
            ),
            current = totalSalahDhikrs,
            target = 500,
            icon = Icons.Rounded.Mosque,
            accentTint = Color(0xFFD8B26E),
        ),
        AchievementBadge(
            id = "salah_dhikrs_1000",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_1000_t", lang, "1000 Dhikrs"),
            description = DhikrTranslations.ui(
                "ach_salah_1000_d",
                lang,
                "Complete 1,000 After Salah dhikr entries across Fajr–Isha.",
            ),
            current = totalSalahDhikrs,
            target = 1000,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = Color(0xFFE9C46A),
        ),

        // Special (4)
        AchievementBadge(
            id = "salah_all_five_day",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("all_five", lang, "All 5"),
            description = DhikrTranslations.ui(
                "ach_salah_all_five_d",
                lang,
                "Complete After Salah dhikr for Fajr, Dhuhr, Asr, Maghrib, and Isha in one day.",
            ),
            current = if (stats.totalAllFive >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.DoneAll,
            accentTint = Color(0xFF7BC4B8),
        ),
        AchievementBadge(
            id = "salah_perfect_week",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_week_t", lang, "Perfect week"),
            description = DhikrTranslations.ui(
                "ach_salah_perfect_week_d",
                lang,
                "Complete Fajr through Isha dhikr for 7 straight days.",
            ),
            current = if (longestAllFiveRun >= 7) 1 else 0,
            target = 1,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = Color(0xFFE8BA54),
        ),
        AchievementBadge(
            id = "salah_perfect_month",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_month_t", lang, "Perfect month"),
            description = DhikrTranslations.ui(
                "ach_salah_perfect_month_d",
                lang,
                "Complete Fajr through Isha dhikr for 30 straight days.",
            ),
            current = if (longestAllFiveRun >= 30) 1 else 0,
            target = 1,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = Color(0xFFF0C75E),
        ),
        AchievementBadge(
            id = "salah_thirty_days",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_30_days_t", lang, "30 days of dhikr"),
            description = DhikrTranslations.ui(
                "ach_salah_30_days_d",
                lang,
                "Record at least one After Salah dhikr session on 30 different days.",
            ),
            current = activeDays,
            target = 30,
            icon = Icons.Rounded.Star,
            accentTint = Color(0xFFE7B85A),
        ),
    )
}
