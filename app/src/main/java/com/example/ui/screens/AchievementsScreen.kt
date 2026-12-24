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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

@Composable
fun AchievementsScreen(
    state: MainUiState,
    onBack: () -> Unit,
) {
    val lang = state.settings.selectedLanguage
    val badges = remember(state.streakRecords, state.streakStats, state.totalCompletedDhikrs, lang) {
        computeAchievements(state, lang)
    }
    AchievementsScaffold(
        title = DhikrTranslations.ui("achievements", lang, "Achievements"),
        backButtonTag = "achievements_back_button",
        statsCardTag = "achievements_stats_card",
        totalDhikrsCount = state.totalCompletedDhikrs,
        longestStreakDays = state.streakStats.longestStreakDays,
        badges = badges,
        lang = lang,
        onBack = onBack,
    )
}

@Composable
fun SalahAchievementsScreen(
    state: MainUiState,
    onBack: () -> Unit,
) {
    val lang = state.settings.selectedLanguage
    val badges = remember(state.salahStreakRecords, state.salahStreakStats, state.totalCompletedSalahDhikrs, lang) {
        computeSalahAchievements(state, lang)
    }
    AchievementsScaffold(
        title = DhikrTranslations.ui("salah_achievements", lang, "After Salah Awards"),
        backButtonTag = "salah_achievements_back_button",
        statsCardTag = "salah_achievements_stats_card",
        totalDhikrsCount = state.totalCompletedSalahDhikrs,
        longestStreakDays = state.salahStreakStats.longestStreakDays,
        badges = badges,
        lang = lang,
        onBack = onBack,
    )
}

@Composable
private fun AchievementsScaffold(
    title: String,
    backButtonTag: String,
    statsCardTag: String,
    totalDhikrsCount: Int,
    longestStreakDays: Int,
    badges: List<AchievementBadge>,
    lang: AppLanguage,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val unlockedCount = remember(badges) { badges.count { it.unlocked } }
    val sections = remember(badges) { badges.map { it.section }.distinct() }
    val lockedLabel = remember(lang) { DhikrTranslations.ui("ach_locked", lang, "Locked") }
    var selectedBadge by remember { mutableStateOf<AchievementBadge?>(null) }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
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
                            .testTag(backButtonTag),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AutoSizeText(
                        text = title,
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
                        .testTag(statsCardTag),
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
                            value = "$totalDhikrsCount",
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
                            value = "$longestStreakDays",
                            label = DhikrTranslations.ui("ach_longest_streak", lang, "Longest\nstreak"),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Categorized badge grids (only sections belonging to this awards screen)
            sections.forEach { section ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui(section.titleKey, lang, section.fallbackTitle),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 12.sp,
                                )
                                if (section.subtitleKey.isNotBlank() || section.fallbackSubtitle.isNotBlank()) {
                                    AutoSizeText(
                                        text = DhikrTranslations.ui(section.subtitleKey, lang, section.fallbackSubtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                        maxLines = 1,
                                        minFontSize = 9.sp,
                                    )
                                }
                            }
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
                                                lockedContentDescription = lockedLabel,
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
    lockedContentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val borderColor = if (badge.unlocked) badge.accentTint.copy(alpha = 0.72f) else palette.cardBorder

    Surface(
        modifier = modifier
            .height(178.dp)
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
                size = 66.dp,
                badgeDrawableRes = badge.badgeDrawableRes,
                lockedContentDescription = lockedContentDescription,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AutoSizeText(
                    text = badge.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (badge.unlocked) palette.primaryText else palette.secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = if (badge.subtitle.isNullOrBlank()) 2 else 1,
                    minFontSize = 8.5.sp,
                )
                if (!badge.subtitle.isNullOrBlank()) {
                    AutoSizeText(
                        text = badge.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                        ),
                        color = palette.mutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        minFontSize = 7.5.sp,
                    )
                }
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
                        .background(palette.trackColor),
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
