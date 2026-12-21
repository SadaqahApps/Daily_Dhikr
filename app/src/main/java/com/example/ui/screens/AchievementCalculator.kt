package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.StreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class AchievementSection(val titleKey: String, val fallbackTitle: String) {
    STARTER("ach_sec_starter", "Starter"),
    CONSISTENCY("ach_sec_consistency", "Consistency"),
    MILESTONES("ach_sec_milestones", "Milestones"),
    SPECIAL("ach_sec_special", "Special"),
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
) {
    val unlocked: Boolean get() = current >= target
    val clampedCurrent: Int get() = min(current, target)
    val progress: Float get() = if (target > 0) (clampedCurrent.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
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

internal fun computeAchievements(state: MainUiState, lang: AppLanguage): List<AchievementBadge> {
    val stats = state.streakStats
    val totalDhikrs = state.totalCompletedDhikrs
    val longestStreak = stats.longestStreakDays
    val activeDays = state.streakRecords.values.count { it.anyDone }
    val longestPerfectRun = maxConsecutiveRun(state.streakRecords) { it.allThreeDone }
    val comeback = hasComeback(state.streakRecords)

    return listOf(
        // Starter (3)
        AchievementBadge(
            id = "first_steps",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("ach_first_steps_t", lang, "First steps"),
            description = DhikrTranslations.ui("ach_first_steps_d", lang, "Complete your first dhikr or daily remembrance session."),
            current = if (totalDhikrs >= 1 || stats.totalSessionsCompleted >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.DirectionsWalk,
            accentTint = Color(0xFFC8B47E),
        ),
        AchievementBadge(
            id = "early_bird",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("ach_early_bird_t", lang, "Early bird"),
            description = DhikrTranslations.ui("ach_early_bird_d", lang, "Complete a full Morning Dhikr session."),
            current = if (stats.totalMorning >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.WbTwilight,
            accentTint = Color(0xFFE8A45C),
        ),
        AchievementBadge(
            id = "evening_calm",
            section = AchievementSection.STARTER,
            title = DhikrTranslations.ui("ach_evening_calm_t", lang, "Evening calm"),
            description = DhikrTranslations.ui("ach_evening_calm_d", lang, "Complete a full Evening Dhikr session."),
            current = if (stats.totalEvening >= 1) 1 else 0,
            target = 1,
            icon = Icons.Rounded.Bedtime,
            accentTint = Color(0xFF9C98E8),
        ),

        // Consistency (3)
        AchievementBadge(
            id = "dedication",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_dedication_t", lang, "Dedication"),
            description = DhikrTranslations.ui("ach_dedication_d", lang, "Maintain a daily dhikr streak for 7 consecutive days."),
            current = longestStreak,
            target = 7,
            icon = Icons.Rounded.Verified,
            accentTint = Color(0xFFD6A85E),
        ),
        AchievementBadge(
            id = "persistence",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_persistence_t", lang, "Persistence"),
            description = DhikrTranslations.ui("ach_persistence_d", lang, "Maintain a daily dhikr streak for 30 consecutive days."),
            current = longestStreak,
            target = 30,
            icon = Icons.Rounded.WbSunny,
            accentTint = Color(0xFFDFB054),
        ),
        AchievementBadge(
            id = "discipline",
            section = AchievementSection.CONSISTENCY,
            title = DhikrTranslations.ui("ach_discipline_t", lang, "Discipline"),
            description = DhikrTranslations.ui("ach_discipline_d", lang, "Maintain a daily dhikr streak for 100 consecutive days."),
            current = longestStreak,
            target = 100,
            icon = Icons.Rounded.Diamond,
            accentTint = Color(0xFF83C6E8),
        ),

        // Milestones (3)
        AchievementBadge(
            id = "dhikrs_100",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_100_t", lang, "100 Dhikrs"),
            description = DhikrTranslations.ui("ach_100_d", lang, "Complete 100 dhikr entries across all days."),
            current = totalDhikrs,
            target = 100,
            icon = Icons.Rounded.Grain,
            accentTint = Color(0xFF95C49E),
        ),
        AchievementBadge(
            id = "dhikrs_500",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_500_t", lang, "500 Dhikrs"),
            description = DhikrTranslations.ui("ach_500_d", lang, "Complete 500 dhikr entries across all days."),
            current = totalDhikrs,
            target = 500,
            icon = Icons.Rounded.Mosque,
            accentTint = Color(0xFFD8B26E),
        ),
        AchievementBadge(
            id = "dhikrs_1000",
            section = AchievementSection.MILESTONES,
            title = DhikrTranslations.ui("ach_1000_t", lang, "1000 Dhikrs"),
            description = DhikrTranslations.ui("ach_1000_d", lang, "Complete 1,000 dhikr entries across all days."),
            current = totalDhikrs,
            target = 1000,
            icon = Icons.Rounded.AutoAwesome,
            accentTint = Color(0xFFE9C46A),
        ),

        // Special (4)
        AchievementBadge(
            id = "perfect_week",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_week_t", lang, "Perfect week"),
            description = DhikrTranslations.ui("ach_perfect_week_d", lang, "Complete Morning, Evening, and Bedtime for 7 straight days."),
            current = if (longestPerfectRun >= 7) 1 else 0,
            target = 1,
            icon = Icons.Rounded.EmojiEvents,
            accentTint = Color(0xFFE8BA54),
        ),
        AchievementBadge(
            id = "perfect_month",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_perfect_month_t", lang, "Perfect month"),
            description = DhikrTranslations.ui("ach_perfect_month_d", lang, "Complete Morning, Evening, and Bedtime for 30 straight days."),
            current = if (longestPerfectRun >= 30) 1 else 0,
            target = 1,
            icon = Icons.Rounded.WorkspacePremium,
            accentTint = Color(0xFFF0C75E),
        ),
        AchievementBadge(
            id = "comeback",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_comeback_t", lang, "Comeback"),
            description = DhikrTranslations.ui("ach_comeback_d", lang, "Return to your dhikr after taking a day or more away."),
            current = if (comeback) 1 else 0,
            target = 1,
            icon = Icons.Rounded.Refresh,
            accentTint = Color(0xFF7BC4B8),
        ),
        AchievementBadge(
            id = "thirty_days_dhikr",
            section = AchievementSection.SPECIAL,
            title = DhikrTranslations.ui("ach_30_days_t", lang, "30 days of dhikr"),
            description = DhikrTranslations.ui("ach_30_days_d", lang, "Record at least one dhikr session on 30 different days."),
            current = activeDays,
            target = 30,
            icon = Icons.Rounded.Star,
            accentTint = Color(0xFFE7B85A),
        ),
    )
}
