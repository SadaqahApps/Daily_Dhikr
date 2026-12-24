package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.StreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.viewmodel.MainUiState
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class AchievementSection(
    val titleKey: String,
    val fallbackTitle: String,
    val subtitleKey: String = "",
    val fallbackSubtitle: String = "",
) {
    // Morning, Evening & Bedtime Dhikrs (5 sections, 34 badges)
    DAILY_STARTER("ach_sec_daily_starter", "Starter & Early Steps", "ach_sub_meb", "Morning, Evening & Bedtime"),
    DAILY_STREAKS("ach_sec_daily_streaks", "Daily Consistency Streaks", "ach_sub_consec_days", "Consecutive Days"),
    DAILY_WEEKLY("ach_sec_daily_weekly", "Weekly Steadfastness", "ach_sub_consec_weeks", "Consecutive Weeks"),
    DAILY_VOLUME("ach_sec_daily_volume", "Total Dhikr Count", "ach_sub_cum_volume", "Cumulative Volume"),
    DAILY_SPECIAL("ach_sec_daily_special", "Special Habits & Challenges", "ach_sub_milestones_mastery", "Milestones & Mastery"),

    // After Salah Awards (6 sections, 46 badges)
    SALAH_STREAKS("ach_sec_salah_streaks", "Streak Progression", "ach_sub_consec_days", "Consecutive Days"),
    SALAH_WEEKLY("ach_sec_salah_weekly", "Weekly Consistency", "ach_sub_consec_weeks", "Consecutive Weeks"),
    SALAH_FULL_MASTERY("ach_sec_salah_full_mastery", "Daily Full Mastery", "ach_sub_all5_one_day", "All 5 Prayers in One Day"),
    SALAH_INDIVIDUAL("ach_sec_salah_individual", "Individual Prayer Habit", "ach_sub_eg_fajr", "E.g., Fajr / Dawn"),
    SALAH_VOLUME("ach_sec_salah_volume", "Total Dhikr Volume", "ach_sub_cum_count", "Cumulative Count"),
    SALAH_FRIDAY("ach_sec_salah_friday", "Friday Blessings", "ach_sub_jumuah", "Jumu'ah"),
}

internal fun badgeDays(days: Int, lang: AppLanguage): String =
    if (days == 1) {
        DhikrTranslations.ui("ach_unit_day_one", lang, "1 Day")
    } else {
        DhikrTranslations.uiFormat("ach_unit_days_fmt", lang, "{0} Days", days)
    }

internal fun badgeWkShort(weeks: Int, lang: AppLanguage): String =
    if (weeks == 1) {
        DhikrTranslations.ui("ach_unit_wk_one", lang, "1 Wk")
    } else {
        DhikrTranslations.uiFormat("ach_unit_wks_fmt", lang, "{0} Wks", weeks)
    }

internal fun badgeWeeksFull(weeks: Int, lang: AppLanguage): String =
    if (weeks == 1) {
        DhikrTranslations.ui("ach_unit_week_one", lang, "1 Week")
    } else {
        DhikrTranslations.uiFormat("ach_unit_weeks_fmt", lang, "{0} Weeks", weeks)
    }

internal fun badgeMoShort(months: Int, lang: AppLanguage): String =
    if (months == 1) {
        DhikrTranslations.ui("ach_unit_mo_one", lang, "1 Mo")
    } else {
        DhikrTranslations.uiFormat("ach_unit_mos_fmt", lang, "{0} Mos", months)
    }

internal fun badgeMonthsFull(months: Int, lang: AppLanguage): String =
    if (months == 1) {
        DhikrTranslations.ui("ach_unit_month_one", lang, "1 Month")
    } else {
        DhikrTranslations.uiFormat("ach_unit_months_fmt", lang, "{0} Months", months)
    }

internal fun badgeYearOne(lang: AppLanguage): String =
    DhikrTranslations.ui("ach_unit_year_one", lang, "1 Year")

internal fun badgeTimes(times: Int, lang: AppLanguage): String =
    if (times == 1) {
        DhikrTranslations.ui("ach_unit_time_one", lang, "1 Time")
    } else {
        DhikrTranslations.uiFormat("ach_unit_times_fmt", lang, "{0} Times", times)
    }

internal fun badgeDhikrs(formattedCount: String, lang: AppLanguage): String =
    DhikrTranslations.uiFormat("ach_unit_dhikrs_fmt", lang, "{0} Dhikrs", formattedCount)

internal fun badgeFridays(fridays: Int, lang: AppLanguage): String =
    if (fridays == 1) {
        DhikrTranslations.ui("ach_unit_friday_one", lang, "1 Friday")
    } else {
        DhikrTranslations.uiFormat("ach_unit_fridays_fmt", lang, "{0} Fridays", fridays)
    }

internal data class AchievementBadge(
    val id: String,
    val section: AchievementSection,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val icon: ImageVector,
    val accentTint: Color,
    @DrawableRes val badgeDrawableRes: Int? = null,
    val subtitle: String? = null,
) {
    val unlocked: Boolean get() = current >= target
    val clampedCurrent: Int get() = min(current, target)
    val progress: Float get() = if (target > 0) (clampedCurrent.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
}

internal fun maxConsecutiveWeeks(dateKeys: Iterable<String>): Int {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    val weekIndices = dateKeys.mapNotNull { key ->
        val cal = TimeSchedule.parseDateKey(key) ?: return@mapNotNull null
        utc.clear()
        utc.set(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val epochDay = utc.timeInMillis / (24L * 60L * 60L * 1000L)
        // Shift so Monday = 0 (1970-01-01 was Thursday)
        Math.floorDiv(epochDay + 3L, 7L)
    }.toSortedSet()

    var longest = 0
    var run = 0
    var prev: Long? = null
    for (wk in weekIndices) {
        run = if (prev != null && wk == prev + 1L) run + 1 else 1
        if (run > longest) longest = run
        prev = wk
    }
    return longest
}

private fun maxConsecutiveRun(
    records: Map<String, StreakDay>,
    predicate: (StreakDay) -> Boolean,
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

private fun hasComeback(records: Map<String, StreakDay>): Boolean {
    val dates = records.values
        .filter { it.anyDone }
        .mapNotNull { TimeSchedule.parseDateKey(it.dateKey) }
        .sortedBy { it.timeInMillis }

    val dayMs = 24L * 60L * 60L * 1000L
    for (i in 1 until dates.size) {
        val diffDays = ((dates[i].timeInMillis - dates[i - 1].timeInMillis).toDouble() / dayMs).roundToInt()
        if (diffDays >= 2) return true
    }
    return false
}

private object DailyTierColors {
    val Bronze = Color(0xFFC8834B)
    val Silver = Color(0xFFB8C0CC)
    val Gold = Color(0xFFE5B84B)
    val Emerald = Color(0xFF47B881)
    val Sapphire = Color(0xFF5A9CF0)
    val Amethyst = Color(0xFFB07CE8)
    val RoyalPurple = Color(0xFFA070D8)
    val Ruby = Color(0xFFD65A64)
    val ImperialGold = Color(0xFFF0C95A)
}

internal fun computeAchievements(state: MainUiState, lang: AppLanguage): List<AchievementBadge> {
    val stats = state.streakStats
    val totalDhikrs = state.totalCompletedDhikrs
    val longestStreak = stats.longestStreakDays
    val longestWeeks = maxConsecutiveWeeks(
        state.streakRecords.values.filter { it.anyDone }.map { it.dateKey },
    )
    val longestPerfectRun = maxConsecutiveRun(state.streakRecords) { it.allThreeDone }
    val comeback = hasComeback(state.streakRecords)

    fun streakDesc(days: Int): String =
        if (days == 1) {
            DhikrTranslations.ui("ach_d_daily_streak_1", lang, "Maintain a daily dhikr streak for 1 day.")
        } else {
            DhikrTranslations.uiFormat("ach_d_daily_streak_fmt", lang, "Maintain a daily dhikr streak for {0} consecutive days.", days)
        }

    fun weekDesc(weeks: Int): String =
        if (weeks == 1) {
            DhikrTranslations.ui("ach_d_daily_week_1", lang, "Complete at least one daily dhikr session for 1 week.")
        } else {
            DhikrTranslations.uiFormat("ach_d_daily_week_fmt", lang, "Stay consistent with daily dhikr for {0} consecutive weeks.", weeks)
        }

    fun volDesc(formattedCount: String): String =
        DhikrTranslations.uiFormat("ach_d_daily_vol_fmt", lang, "Complete {0} Morning, Evening, or Bedtime dhikr entries.", formattedCount)

    return listOf(
        // Row 1: Starter & Early Steps (4)
        AchievementBadge(
            id = "first_steps",
            section = AchievementSection.DAILY_STARTER,
            title = DhikrTranslations.ui("ach_first_steps_t", lang, "First Steps"),
            subtitle = badgeTimes(1, lang),
            description = DhikrTranslations.ui("ach_d_first_meb", lang, "Complete your first Morning, Evening, or Bedtime dhikr."),
            current = if (totalDhikrs >= 1 || stats.totalSessionsCompleted >= 1) 1 else 0,
            target = 1,
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            accentTint = DailyTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_daily_first_steps,
        ),
        AchievementBadge(
            id = "early_bird",
            section = AchievementSection.DAILY_STARTER,
            title = DhikrTranslations.ui("ach_early_bird_t", lang, "Early Bird"),
            subtitle = badgeTimes(3, lang),
            description = DhikrTranslations.uiFormat("ach_d_morning_times_fmt", lang, "Complete Morning Dhikr {0} times.", 3),
            current = stats.totalMorning,
            target = 3,
            icon = Icons.Rounded.WbTwilight,
            accentTint = DailyTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_daily_early_bird,
        ),
        AchievementBadge(
            id = "evening_calm",
            section = AchievementSection.DAILY_STARTER,
            title = DhikrTranslations.ui("ach_evening_calm_t", lang, "Evening Calm"),
            subtitle = badgeTimes(7, lang),
            description = DhikrTranslations.uiFormat("ach_d_evening_times_fmt", lang, "Complete Evening Dhikr {0} times.", 7),
            current = stats.totalEvening,
            target = 7,
            icon = Icons.Rounded.WbSunny,
            accentTint = DailyTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_daily_evening_calm,
        ),
        AchievementBadge(
            id = "bedtime_peace",
            section = AchievementSection.DAILY_STARTER,
            title = DhikrTranslations.ui("ach_bedtime_peace_t", lang, "Bedtime Peace"),
            subtitle = badgeTimes(14, lang),
            description = DhikrTranslations.uiFormat("ach_d_bedtime_times_fmt", lang, "Complete Bedtime Dhikr {0} times.", 14),
            current = stats.totalBedtime,
            target = 14,
            icon = Icons.Rounded.Bedtime,
            accentTint = DailyTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_daily_bedtime_peace,
        ),

        // Row 2: Daily Consistency Streaks (9)
        AchievementBadge(
            id = "streak_1d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(1, lang),
            description = streakDesc(1),
            current = longestStreak,
            target = 1,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_daily_streak_1d,
        ),
        AchievementBadge(
            id = "streak_3d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(3, lang),
            description = streakDesc(3),
            current = longestStreak,
            target = 3,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_daily_streak_3d,
        ),
        AchievementBadge(
            id = "streak_7d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(7, lang),
            subtitle = badgeWkShort(1, lang),
            description = streakDesc(7),
            current = longestStreak,
            target = 7,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_daily_streak_7d,
        ),
        AchievementBadge(
            id = "streak_14d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(14, lang),
            subtitle = badgeWkShort(2, lang),
            description = streakDesc(14),
            current = longestStreak,
            target = 14,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_daily_streak_14d,
        ),
        AchievementBadge(
            id = "streak_30d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(30, lang),
            subtitle = badgeMoShort(1, lang),
            description = streakDesc(30),
            current = longestStreak,
            target = 30,
            icon = Icons.Rounded.WbSunny,
            accentTint = DailyTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_daily_streak_30d,
        ),
        AchievementBadge(
            id = "streak_60d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(60, lang),
            subtitle = badgeMoShort(2, lang),
            description = streakDesc(60),
            current = longestStreak,
            target = 60,
            icon = Icons.Rounded.Star,
            accentTint = DailyTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_daily_streak_60d,
        ),
        AchievementBadge(
            id = "streak_90d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeDays(90, lang),
            subtitle = badgeMoShort(3, lang),
            description = streakDesc(90),
            current = longestStreak,
            target = 90,
            icon = Icons.Rounded.Diamond,
            accentTint = DailyTierColors.RoyalPurple,
            badgeDrawableRes = R.drawable.badge_daily_streak_90d,
        ),
        AchievementBadge(
            id = "streak_180d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeMonthsFull(6, lang),
            subtitle = badgeDays(180, lang),
            description = streakDesc(180),
            current = longestStreak,
            target = 180,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = DailyTierColors.Ruby,
            badgeDrawableRes = R.drawable.badge_daily_streak_180d,
        ),
        AchievementBadge(
            id = "streak_365d",
            section = AchievementSection.DAILY_STREAKS,
            title = badgeYearOne(lang),
            subtitle = badgeDays(365, lang),
            description = streakDesc(365),
            current = longestStreak,
            target = 365,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = DailyTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_daily_streak_365d,
        ),

        // Row 3: Weekly Steadfastness (7)
        AchievementBadge(
            id = "week_1",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(1, lang),
            description = weekDesc(1),
            current = longestWeeks,
            target = 1,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_daily_week_1,
        ),
        AchievementBadge(
            id = "week_2",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(2, lang),
            description = weekDesc(2),
            current = longestWeeks,
            target = 2,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_daily_week_2,
        ),
        AchievementBadge(
            id = "week_4",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(4, lang),
            subtitle = badgeMonthsFull(1, lang),
            description = weekDesc(4),
            current = longestWeeks,
            target = 4,
            icon = Icons.Rounded.Verified,
            accentTint = DailyTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_daily_week_4,
        ),
        AchievementBadge(
            id = "week_12",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(12, lang),
            subtitle = badgeMonthsFull(3, lang),
            description = weekDesc(12),
            current = longestWeeks,
            target = 12,
            icon = Icons.Rounded.Mosque,
            accentTint = DailyTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_daily_week_12,
        ),
        AchievementBadge(
            id = "week_26",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(26, lang),
            subtitle = badgeMonthsFull(6, lang),
            description = weekDesc(26),
            current = longestWeeks,
            target = 26,
            icon = Icons.Rounded.Diamond,
            accentTint = DailyTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_daily_week_26,
        ),
        AchievementBadge(
            id = "week_38",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(38, lang),
            subtitle = badgeMonthsFull(9, lang),
            description = weekDesc(38),
            current = longestWeeks,
            target = 38,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = DailyTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_daily_week_38,
        ),
        AchievementBadge(
            id = "week_52",
            section = AchievementSection.DAILY_WEEKLY,
            title = badgeWeeksFull(52, lang),
            subtitle = badgeYearOne(lang),
            description = weekDesc(52),
            current = longestWeeks,
            target = 52,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = DailyTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_daily_week_52,
        ),

        // Row 4: Total Dhikr Count (8)
        AchievementBadge(
            id = "dhikrs_33",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("33", lang),
            description = volDesc("33"),
            current = totalDhikrs,
            target = 33,
            icon = Icons.Rounded.Grain,
            accentTint = DailyTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_33,
        ),
        AchievementBadge(
            id = "dhikrs_100",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("100", lang),
            description = volDesc("100"),
            current = totalDhikrs,
            target = 100,
            icon = Icons.Rounded.Grain,
            accentTint = DailyTierColors.Silver,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_100,
        ),
        AchievementBadge(
            id = "dhikrs_500",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("500", lang),
            description = volDesc("500"),
            current = totalDhikrs,
            target = 500,
            icon = Icons.Rounded.Mosque,
            accentTint = DailyTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_500,
        ),
        AchievementBadge(
            id = "dhikrs_1000",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("1,000", lang),
            description = volDesc("1,000"),
            current = totalDhikrs,
            target = 1000,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = DailyTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_1000,
        ),
        AchievementBadge(
            id = "dhikrs_5000",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("5,000", lang),
            description = volDesc("5,000"),
            current = totalDhikrs,
            target = 5000,
            icon = Icons.Rounded.Star,
            accentTint = DailyTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_5000,
        ),
        AchievementBadge(
            id = "dhikrs_10000",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("10,000", lang),
            description = volDesc("10,000"),
            current = totalDhikrs,
            target = 10000,
            icon = Icons.Rounded.Diamond,
            accentTint = DailyTierColors.Amethyst,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_10000,
        ),
        AchievementBadge(
            id = "dhikrs_50000",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("50,000", lang),
            description = volDesc("50,000"),
            current = totalDhikrs,
            target = 50000,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = DailyTierColors.Ruby,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_50000,
        ),
        AchievementBadge(
            id = "dhikrs_100000",
            section = AchievementSection.DAILY_VOLUME,
            title = badgeDhikrs("100,000", lang),
            description = volDesc("100,000"),
            current = totalDhikrs,
            target = 100000,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = DailyTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_daily_dhikrs_100000,
        ),

        // Row 5: Special Habits & Challenges (6)
        AchievementBadge(
            id = "comeback",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_comeback_t", lang, "Comeback"),
            description = DhikrTranslations.ui("ach_d_comeback", lang, "Rebuilding streak after 1 break."),
            current = if (comeback) 1 else 0,
            target = 1,
            icon = Icons.Rounded.Refresh,
            accentTint = DailyTierColors.Bronze,
            badgeDrawableRes = R.drawable.badge_daily_comeback,
        ),
        AchievementBadge(
            id = "perfect_day",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_day_t", lang, "Perfect Day"),
            description = DhikrTranslations.ui("ach_d_perfect_1", lang, "Morning, Evening & Bedtime completed in 1 day."),
            current = longestPerfectRun,
            target = 1,
            icon = Icons.Rounded.WbSunny,
            accentTint = DailyTierColors.Gold,
            badgeDrawableRes = R.drawable.badge_daily_perfect_day,
        ),
        AchievementBadge(
            id = "perfect_week",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_week_t", lang, "Perfect Week"),
            description = DhikrTranslations.uiFormat("ach_d_perfect_fmt", lang, "Morning, Evening & Bedtime daily for {0} days.", 7),
            current = longestPerfectRun,
            target = 7,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = DailyTierColors.Emerald,
            badgeDrawableRes = R.drawable.badge_daily_perfect_week,
        ),
        AchievementBadge(
            id = "perfect_month",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_month_t", lang, "Perfect Month"),
            description = DhikrTranslations.uiFormat("ach_d_perfect_fmt", lang, "Morning, Evening & Bedtime daily for {0} days.", 30),
            current = longestPerfectRun,
            target = 30,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = DailyTierColors.Sapphire,
            badgeDrawableRes = R.drawable.badge_daily_perfect_month,
        ),
        AchievementBadge(
            id = "perfect_6m",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_6m_t", lang, "6 Months Perfect"),
            description = DhikrTranslations.uiFormat("ach_d_perfect_fmt", lang, "Morning, Evening & Bedtime daily for {0} days.", 180),
            current = longestPerfectRun,
            target = 180,
            icon = Icons.Rounded.Diamond,
            accentTint = DailyTierColors.Ruby,
            badgeDrawableRes = R.drawable.badge_daily_perfect_6m,
        ),
        AchievementBadge(
            id = "perfect_1y",
            section = AchievementSection.DAILY_SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_1y_t", lang, "1 Year Master"),
            description = DhikrTranslations.uiFormat("ach_d_perfect_fmt", lang, "Morning, Evening & Bedtime daily for {0} days.", 365),
            current = longestPerfectRun,
            target = 365,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = DailyTierColors.ImperialGold,
            badgeDrawableRes = R.drawable.badge_daily_perfect_1y,
        ),
    )
}
