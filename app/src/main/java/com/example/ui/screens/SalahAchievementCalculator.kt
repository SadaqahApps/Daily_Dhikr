package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.SalahStreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.viewmodel.MainUiState
import java.util.Calendar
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

private fun countActiveFridays(records: Map<String, SalahStreakDay>): Int {
    return records.values
        .filter { it.anyDone }
        .mapNotNull { TimeSchedule.parseDateKey(it.dateKey) }
        .count { it.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY }
}

private object SalahTierColors {
    val Bronze = Color(0xFFC8834B)
    val Silver = Color(0xFFB8C0CC)
    val Gold = Color(0xFFE5B84B)
    val Emerald = Color(0xFF47B881)
    val Sapphire = Color(0xFF5A9CF0)
    val Amethyst = Color(0xFFB07CE8)
    val EmeraldGold = Color(0xFFD4A74A)
    val ImperialGold = Color(0xFFF0C95A)
}

internal fun computeSalahAchievements(state: MainUiState, lang: AppLanguage): List<AchievementBadge> {
    val stats = state.salahStreakStats
    val totalSalahDhikrs = state.totalCompletedSalahDhikrs
    val longestStreak = stats.longestStreakDays
    val longestWeeks = maxConsecutiveWeeks(
        state.salahStreakRecords.values.filter { it.anyDone }.map { it.dateKey },
    )
    val longestAllFiveRun = maxConsecutiveSalahRun(state.salahStreakRecords) { it.allFiveDone }
    val bestIndividualPrayer = maxOf(
        stats.totalFajr,
        stats.totalDhuhr,
        stats.totalAsr,
        stats.totalMaghrib,
        stats.totalIsha,
    )
    val activeFridays = countActiveFridays(state.salahStreakRecords)

    fun streakDesc(days: Int): String =
        if (days == 1) {
            DhikrTranslations.ui("ach_d_salah_streak_1", lang, "Maintain an After Salah dhikr streak for 1 day.")
        } else {
            DhikrTranslations.uiFormat("ach_d_salah_streak_fmt", lang, "Maintain an After Salah dhikr streak for {0} consecutive days.", days)
        }

    fun weekDesc(weeks: Int): String =
        if (weeks == 1) {
            DhikrTranslations.ui("ach_d_salah_week_1", lang, "Complete After Salah dhikr in 1 week.")
        } else {
            DhikrTranslations.uiFormat("ach_d_salah_week_fmt", lang, "Complete After Salah dhikr for {0} consecutive weeks.", weeks)
        }

    fun allFiveDesc(days: Int): String =
        if (days == 1) {
            DhikrTranslations.ui("ach_d_salah_all5_1", lang, "Complete After Salah dhikr for all 5 prayers in one day.")
        } else {
            DhikrTranslations.uiFormat("ach_d_salah_all5_fmt", lang, "Complete all 5 prayers' After Salah dhikr for {0} consecutive days.", days)
        }

    fun individualDesc(times: Int): String =
        if (times == 1) {
            DhikrTranslations.ui("ach_d_salah_ind_1", lang, "Complete the same prayer's After Salah dhikr 1 time (e.g., Fajr / Dawn).")
        } else {
            DhikrTranslations.uiFormat("ach_d_salah_ind_fmt", lang, "Complete the same prayer's After Salah dhikr {0} times (e.g., Fajr / Dawn).", times)
        }

    fun volDesc(formattedCount: String): String =
        DhikrTranslations.uiFormat("ach_d_salah_vol_fmt", lang, "Complete {0} After Salah dhikr entries across Fajr–Isha.", formattedCount)

    fun fridayDesc(fridays: Int): String =
        if (fridays == 1) {
            DhikrTranslations.ui("ach_d_salah_fri_1", lang, "Complete After Salah dhikr on 1 Friday (Jumu'ah).")
        } else {
            DhikrTranslations.uiFormat("ach_d_salah_fri_fmt", lang, "Complete After Salah dhikr on {0} Fridays (Jumu'ah).", fridays)
        }

    return listOf(
        // Row 1: Streak Progression — Consecutive Days (9)
        AchievementBadge(
            id = "salah_streak_1d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(1, lang),
            description = streakDesc(1),
            current = longestStreak,
            target = 1,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_streak_1d,
        ),
        AchievementBadge(
            id = "salah_streak_3d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(3, lang),
            description = streakDesc(3),
            current = longestStreak,
            target = 3,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_streak_3d,
        ),
        AchievementBadge(
            id = "salah_streak_7d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(7, lang),
            description = streakDesc(7),
            current = longestStreak,
            target = 7,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_streak_7d,
        ),
        AchievementBadge(
            id = "salah_streak_14d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(14, lang),
            description = streakDesc(14),
            current = longestStreak,
            target = 14,
            icon = Icons.Rounded.LocalFireDepartment,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_streak_14d,
        ),
        AchievementBadge(
            id = "salah_streak_30d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(30, lang),
            description = streakDesc(30),
            current = longestStreak,
            target = 30,
            icon = Icons.Rounded.LocalFireDepartment,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_streak_30d,
        ),
        AchievementBadge(
            id = "salah_streak_60d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(60, lang),
            subtitle = badgeMonthsFull(2, lang),
            description = streakDesc(60),
            current = longestStreak,
            target = 60,
            icon = Icons.Rounded.Star,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_streak_60d,
        ),
        AchievementBadge(
            id = "salah_streak_90d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeDays(90, lang),
            subtitle = badgeMonthsFull(3, lang),
            description = streakDesc(90),
            current = longestStreak,
            target = 90,
            icon = Icons.Rounded.Diamond,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_streak_90d,
        ),
        AchievementBadge(
            id = "salah_streak_180d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeMonthsFull(6, lang),
            subtitle = badgeDays(180, lang),
            description = streakDesc(180),
            current = longestStreak,
            target = 180,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.EmeraldGold,
            badgeDrawableRes = R.drawable.badge_salah_streak_180d,
        ),
        AchievementBadge(
            id = "salah_streak_365d",
            section = AchievementSection.SALAH_STREAKS,
            title = badgeYearOne(lang),
            subtitle = badgeDays(365, lang),
            description = streakDesc(365),
            current = longestStreak,
            target = 365,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_streak_365d,
        ),

        // Row 2: Weekly Consistency — Consecutive Weeks (7)
        AchievementBadge(
            id = "salah_week_1",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(1, lang),
            description = weekDesc(1),
            current = longestWeeks,
            target = 1,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_week_1,
        ),
        AchievementBadge(
            id = "salah_week_2",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(2, lang),
            description = weekDesc(2),
            current = longestWeeks,
            target = 2,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_week_2,
        ),
        AchievementBadge(
            id = "salah_week_4",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(4, lang),
            subtitle = badgeMonthsFull(1, lang),
            description = weekDesc(4),
            current = longestWeeks,
            target = 4,
            icon = Icons.Rounded.Verified,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_week_4,
        ),
        AchievementBadge(
            id = "salah_week_12",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(12, lang),
            subtitle = badgeMonthsFull(3, lang),
            description = weekDesc(12),
            current = longestWeeks,
            target = 12,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_week_12,
        ),
        AchievementBadge(
            id = "salah_week_26",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(26, lang),
            description = weekDesc(26),
            current = longestWeeks,
            target = 26,
            icon = Icons.Rounded.Diamond,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_week_26,
        ),
        AchievementBadge(
            id = "salah_week_38",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeWeeksFull(38, lang),
            description = weekDesc(38),
            current = longestWeeks,
            target = 38,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_week_38,
        ),
        AchievementBadge(
            id = "salah_week_52",
            section = AchievementSection.SALAH_WEEKLY,
            title = badgeYearOne(lang),
            subtitle = badgeWkShort(52, lang),
            description = weekDesc(52),
            current = longestWeeks,
            target = 52,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_week_52,
        ),

        // Row 3: Daily Full Mastery — All 5 Prayers in One Day (8)
        AchievementBadge(
            id = "salah_all5_1d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(1, lang),
            description = allFiveDesc(1),
            current = longestAllFiveRun,
            target = 1,
            icon = Icons.Rounded.DoneAll,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_all5_1d,
        ),
        AchievementBadge(
            id = "salah_all5_3d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(3, lang),
            description = allFiveDesc(3),
            current = longestAllFiveRun,
            target = 3,
            icon = Icons.Rounded.DoneAll,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_all5_3d,
        ),
        AchievementBadge(
            id = "salah_all5_7d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(7, lang),
            description = allFiveDesc(7),
            current = longestAllFiveRun,
            target = 7,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_all5_7d,
        ),
        AchievementBadge(
            id = "salah_all5_14d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(14, lang),
            description = allFiveDesc(14),
            current = longestAllFiveRun,
            target = 14,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_all5_14d,
        ),
        AchievementBadge(
            id = "salah_all5_30d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(30, lang),
            description = allFiveDesc(30),
            current = longestAllFiveRun,
            target = 30,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_all5_30d,
        ),
        AchievementBadge(
            id = "salah_all5_90d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeDays(90, lang),
            description = allFiveDesc(90),
            current = longestAllFiveRun,
            target = 90,
            icon = Icons.Rounded.Diamond,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_all5_90d,
        ),
        AchievementBadge(
            id = "salah_all5_180d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeMonthsFull(6, lang),
            description = allFiveDesc(180),
            current = longestAllFiveRun,
            target = 180,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.EmeraldGold,
            badgeDrawableRes = R.drawable.badge_salah_all5_180d,
        ),
        AchievementBadge(
            id = "salah_all5_365d",
            section = AchievementSection.SALAH_FULL_MASTERY,
            title = badgeYearOne(lang),
            description = allFiveDesc(365),
            current = longestAllFiveRun,
            target = 365,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_all5_365d,
        ),

        // Row 4: Individual Prayer Habit — E.g., Fajr / Dawn (8)
        AchievementBadge(
            id = "salah_ind_1",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(1, lang),
            description = individualDesc(1),
            current = bestIndividualPrayer,
            target = 1,
            icon = Icons.Rounded.WbTwilight,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_ind_1,
        ),
        AchievementBadge(
            id = "salah_ind_3",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(3, lang),
            description = individualDesc(3),
            current = bestIndividualPrayer,
            target = 3,
            icon = Icons.Rounded.WbTwilight,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_ind_3,
        ),
        AchievementBadge(
            id = "salah_ind_7",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(7, lang),
            description = individualDesc(7),
            current = bestIndividualPrayer,
            target = 7,
            icon = Icons.Rounded.WbTwilight,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_ind_7,
        ),
        AchievementBadge(
            id = "salah_ind_14",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(14, lang),
            description = individualDesc(14),
            current = bestIndividualPrayer,
            target = 14,
            icon = Icons.Rounded.WbTwilight,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_ind_14,
        ),
        AchievementBadge(
            id = "salah_ind_30",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(30, lang),
            description = individualDesc(30),
            current = bestIndividualPrayer,
            target = 30,
            icon = Icons.Rounded.WbTwilight,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_ind_30,
        ),
        AchievementBadge(
            id = "salah_ind_90",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeTimes(90, lang),
            description = individualDesc(90),
            current = bestIndividualPrayer,
            target = 90,
            icon = Icons.Rounded.Star,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_ind_90,
        ),
        AchievementBadge(
            id = "salah_ind_180",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeMonthsFull(6, lang),
            subtitle = badgeTimes(180, lang),
            description = individualDesc(180),
            current = bestIndividualPrayer,
            target = 180,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_ind_180,
        ),
        AchievementBadge(
            id = "salah_ind_365",
            section = AchievementSection.SALAH_INDIVIDUAL,
            title = badgeYearOne(lang),
            subtitle = badgeTimes(365, lang),
            description = individualDesc(365),
            current = bestIndividualPrayer,
            target = 365,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_ind_365,
        ),

        // Row 5: Total Dhikr Volume — Cumulative Count (8)
        AchievementBadge(
            id = "salah_dhikrs_33",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("33", lang),
            description = volDesc("33"),
            current = totalSalahDhikrs,
            target = 33,
            icon = Icons.Rounded.Grain,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_33,
        ),
        AchievementBadge(
            id = "salah_dhikrs_100",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("100", lang),
            description = volDesc("100"),
            current = totalSalahDhikrs,
            target = 100,
            icon = Icons.Rounded.Grain,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_100,
        ),
        AchievementBadge(
            id = "salah_dhikrs_500",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("500", lang),
            description = volDesc("500"),
            current = totalSalahDhikrs,
            target = 500,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_500,
        ),
        AchievementBadge(
            id = "salah_dhikrs_1000",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("1,000", lang),
            description = volDesc("1,000"),
            current = totalSalahDhikrs,
            target = 1000,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_1000,
        ),
        AchievementBadge(
            id = "salah_dhikrs_5000",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("5,000", lang),
            description = volDesc("5,000"),
            current = totalSalahDhikrs,
            target = 5000,
            icon = Icons.Rounded.Star,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_5000,
        ),
        AchievementBadge(
            id = "salah_dhikrs_10000",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("10,000", lang),
            description = volDesc("10,000"),
            current = totalSalahDhikrs,
            target = 10000,
            icon = Icons.Rounded.Diamond,
            accentTint = SalahTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_10000,
        ),
        AchievementBadge(
            id = "salah_dhikrs_50000",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("50,000", lang),
            description = volDesc("50,000"),
            current = totalSalahDhikrs,
            target = 50000,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = SalahTierColors.EmeraldGold,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_50000,
        ),
        AchievementBadge(
            id = "salah_dhikrs_100000",
            section = AchievementSection.SALAH_VOLUME,
            title = badgeDhikrs("100,000", lang),
            description = volDesc("100,000"),
            current = totalSalahDhikrs,
            target = 100000,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_dhikrs_100000,
        ),

        // Row 6: Friday Blessings — Jumu'ah (6)
        AchievementBadge(
            id = "salah_fri_1",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(1, lang),
            description = fridayDesc(1),
            current = activeFridays,
            target = 1,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_salah_fri_1,
        ),
        AchievementBadge(
            id = "salah_fri_3",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(3, lang),
            description = fridayDesc(3),
            current = activeFridays,
            target = 3,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_salah_fri_3,
        ),
        AchievementBadge(
            id = "salah_fri_4",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(4, lang),
            description = fridayDesc(4),
            current = activeFridays,
            target = 4,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_salah_fri_4,
        ),
        AchievementBadge(
            id = "salah_fri_12",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(12, lang),
            description = fridayDesc(12),
            current = activeFridays,
            target = 12,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_salah_fri_12,
        ),
        AchievementBadge(
            id = "salah_fri_26",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(26, lang),
            description = fridayDesc(26),
            current = activeFridays,
            target = 26,
            icon = Icons.Rounded.Mosque,
            accentTint = SalahTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_salah_fri_26,
        ),
        AchievementBadge(
            id = "salah_fri_52",
            section = AchievementSection.SALAH_FRIDAY,
            title = badgeFridays(52, lang),
            subtitle = badgeYearOne(lang),
            description = fridayDesc(52),
            current = activeFridays,
            target = 52,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = SalahTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_salah_fri_52,
        ),
    )
}
