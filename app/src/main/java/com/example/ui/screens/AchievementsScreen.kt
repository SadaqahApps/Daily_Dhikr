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

private enum class AchievementSection(val titleKey: String, val fallbackTitle: String) {
    STARTER("ach_sec_starter", "Starter"),
    CONSISTENCY("ach_sec_consistency", "Consistency"),
    MILESTONES("ach_sec_milestones", "Milestones"),
    SPECIAL("ach_sec_special", "Special"),
}

private data class AchievementBadge(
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

private fun computeAchievements(state: MainUiState, lang: AppLanguage): List<AchievementBadge> {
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

@Composable
fun AchievementsScreen(
    state: MainUiState,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    val badges = remember(state.streakRecords, state.streakStats, state.totalCompletedDhikrs, lang) {
        computeAchievements(state, lang)
    }
    val unlockedCount = remember(badges) { badges.count { it.unlocked } }
    var selectedBadge by remember { mutableStateOf<AchievementBadge?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("achievements_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("achievements", lang, "Achievements"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Hadith Quote Card with subtle geometric lattice background
            item {
                HadithLatticeQuoteCard(lang = lang)
            }

            // 3-Column Summary Stats Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("achievements_stats_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(vertical = 18.dp, horizontal = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AchievementStatColumn(
                            value = "$unlockedCount",
                            label = DhikrTranslations.ui("ach_badges_earned", lang, "Badges\nearned"),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(palette.divider),
                        )
                        AchievementStatColumn(
                            value = "${state.totalCompletedDhikrs}",
                            label = DhikrTranslations.ui("ach_total_dhikrs", lang, "Total\ndhikrs"),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(palette.divider),
                        )
                        AchievementStatColumn(
                            value = "${state.streakStats.longestStreakDays}",
                            label = DhikrTranslations.ui("ach_longest_streak", lang, "Longest\nstreak"),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Categorized 3-column badge grids
            AchievementSection.entries.forEach { section ->
                val sectionBadges = badges.filter { it.section == section }
                val sectionUnlocked = sectionBadges.count { it.unlocked }
                item(key = section.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui(section.titleKey, lang, section.fallbackTitle),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 1,
                                minFontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoSizeText(
                                text = "$sectionUnlocked/${sectionBadges.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (sectionUnlocked == sectionBadges.size && sectionBadges.isNotEmpty()) {
                                    palette.accent
                                } else {
                                    palette.mutedText
                                },
                                maxLines = 1,
                                minFontSize = 10.sp,
                            )
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = when {
                                maxWidth < 330.dp -> 2
                                maxWidth >= 560.dp -> 4
                                else -> 3
                            }
                            val rows = sectionBadges.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { badge ->
                                            AchievementBadgeCard(
                                                badge = badge,
                                                onClick = { selectedBadge = badge },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedBadge?.let { badge ->
        BadgeDetailDialog(
            badge = badge,
            lang = lang,
            onDismiss = { selectedBadge = null },
        )
    }
}

@Composable
private fun HadithLatticeQuoteCard(lang: AppLanguage) {
    val palette = LocalDhikrPalette.current
    val goldBorder = Color(0x66D4A757)
    val warmBgStart = Color(0xBF4A3519)
    val warmBgEnd = Color(0xBF2E2112)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(warmBgStart, warmBgEnd),
                )
            )
            .border(1.dp, goldBorder, RoundedCornerShape(22.dp))
            .testTag("achievements_quote_card"),
    ) {
        // Subtle geometric diamond-lattice artwork
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 42.dp.toPx()
            val strokeColor = Color(0x1EEAC37A)
            val cols = (size.width / step).toInt() + 2
            val rows = (size.height / step).toInt() + 2
            for (r in -1..rows) {
                for (c in -1..cols) {
                    val cx = c * step + if (r % 2 == 0) 0f else step / 2f
                    val cy = r * step
                    val radius = step * 0.44f
                    val diamond = Path().apply {
                        moveTo(cx, cy - radius)
                        lineTo(cx + radius, cy)
                        lineTo(cx, cy + radius)
                        lineTo(cx - radius, cy)
                        close()
                    }
                    drawPath(diamond, color = strokeColor, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(
                        color = strokeColor.copy(alpha = 0.08f),
                        radius = radius * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AutoSizeText(
                text = DhikrTranslations.ui(
                    "ach_quote",
                    lang,
                    "“The most beloved deeds to Allah are the most constant, even if small.”",
                ),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 24.sp,
                ),
                color = palette.primaryText,
                textAlign = TextAlign.Center,
                maxLines = 4,
                minFontSize = 11.sp,
            )
            AutoSizeText(
                text = DhikrTranslations.ui("ach_quote_source", lang, "Bukhari, Muslim"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFE9CFA0),
                textAlign = TextAlign.Center,
                maxLines = 1,
                minFontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun AchievementStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AutoSizeText(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryText,
            maxLines = 1,
            minFontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
            color = palette.mutedText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minFontSize = 8.sp,
        )
    }
}

@Composable
private fun AchievementBadgeCard(
    badge: AchievementBadge,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val borderColor = if (badge.unlocked) badge.accentTint.copy(alpha = 0.72f) else palette.cardBorder

    Surface(
        modifier = modifier
            .height(166.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("achievement_badge_${badge.id}"),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardBg,
        border = BorderStroke(if (badge.unlocked) 1.2.dp else 0.9.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            OctagonalMedallion(
                icon = badge.icon,
                unlocked = badge.unlocked,
                accentColor = badge.accentTint,
                size = 58.dp,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                AutoSizeText(
                    text = badge.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (badge.unlocked) palette.primaryText else palette.secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minFontSize = 8.5.sp,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AutoSizeText(
                    text = "${badge.clampedCurrent}/${badge.target}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (badge.unlocked) badge.accentTint else palette.mutedText,
                    maxLines = 1,
                    minFontSize = 8.sp,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x36FFFFFF)),
                ) {
                    if (badge.progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(badge.progress)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (badge.unlocked) badge.accentTint else palette.accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OctagonalMedallion(
    icon: ImageVector,
    unlocked: Boolean,
    accentColor: Color,
    size: Dp,
) {
    val outerFill = if (unlocked) accentColor else Color(0xFF706658)
    val outerStroke = if (unlocked) Color(0xFFFFF3D1).copy(alpha = 0.85f) else Color(0xFF938775).copy(alpha = 0.55f)
    val innerRingStroke = if (unlocked) Color(0xFFFFFFFF).copy(alpha = 0.36f) else Color(0xFF453E36).copy(alpha = 0.55f)
    val iconTint = if (unlocked) Color(0xFF231A0B) else Color(0xFF463E35)

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = min(cx, cy) * 0.94f
            val innerR = outerR * 0.78f

            val outerPath = octagonPath(cx, cy, outerR)
            val innerPath = octagonPath(cx, cy, innerR)

            if (unlocked) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = outerR * 1.15f,
                    ),
                    radius = outerR * 1.15f,
                    center = Offset(cx, cy),
                )
            }

            drawPath(
                path = outerPath,
                brush = Brush.linearGradient(
                    colors = if (unlocked) {
                        listOf(outerFill.copy(alpha = 0.98f), outerFill.copy(alpha = 0.78f))
                    } else {
                        listOf(Color(0xFF7A6E5E), Color(0xFF5D5346))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height),
                ),
            )
            drawPath(
                path = outerPath,
                color = outerStroke,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawPath(
                path = innerPath,
                color = innerRingStroke,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.42f),
        )

        if (!unlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1F2130))
                    .border(1.dp, Color(0x44FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFFD6DAE6),
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

private fun octagonPath(cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    for (i in 0 until 8) {
        val angleRad = (i * 45.0 + 22.5) * PI / 180.0
        val x = cx + (radius * cos(angleRad)).toFloat()
        val y = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
private fun BadgeDetailDialog(
    badge: AchievementBadge,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OctagonalMedallion(
                    icon = badge.icon,
                    unlocked = badge.unlocked,
                    accentColor = badge.accentTint,
                    size = 76.dp,
                )
                AutoSizeText(
                    text = badge.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minFontSize = 14.sp,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (badge.unlocked) badge.accentTint.copy(alpha = 0.22f) else Color(0x28FFFFFF),
                    border = BorderStroke(
                        1.dp,
                        if (badge.unlocked) badge.accentTint else palette.cardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.unlocked) badge.accentTint else palette.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                        AutoSizeText(
                            text = if (badge.unlocked) {
                                DhikrTranslations.ui("ach_unlocked", lang, "Unlocked")
                            } else {
                                DhikrTranslations.ui("ach_locked", lang, "Locked")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (badge.unlocked) badge.accentTint else palette.secondaryText,
                            maxLines = 1,
                            minFontSize = 8.5.sp,
                        )
                    }
                }

                AutoSizeText(
                    text = badge.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    minFontSize = 10.sp,
                )

                HorizontalDivider(color = palette.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("ach_progress", lang, "Progress"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                    )
                    AutoSizeText(
                        text = "${badge.clampedCurrent} / ${badge.target}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x36FFFFFF)),
                ) {
                    if (badge.progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(badge.progress)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (badge.unlocked) badge.accentTint else palette.accent),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                AutoSizeText(
                    text = DhikrTranslations.ui("close_btn", lang, "Close"),
                    color = palette.onAccent,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
    )
}
