package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.IslamicLunarCalendar
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrPeriod
import com.example.data.model.StreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.RealisticMoonGraphic
import com.example.ui.components.RealisticSunGraphic
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: MainUiState,
    activeTourTarget: GuidedTourTargetId? = null,
    onNavigate: (AppRoute) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val nowCategory = TimeSchedule.periodToCategory(state.currentPeriod)
    val companionCategories = remember(nowCategory) {
        listOf(DhikrCategory.MORNING, DhikrCategory.EVENING, DhikrCategory.BEDTIME)
            .filter { it != nowCategory }
    }

    val lang = state.settings.selectedLanguage
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    var scrolledForTourMoreAdhkar by remember { mutableStateOf(false) }
    LaunchedEffect(activeTourTarget) {
        when (activeTourTarget) {
            GuidedTourTargetId.HOME_START_DAILY -> {
                scrolledForTourMoreAdhkar = false
                listState.animateScrollToItem(0)
            }
            GuidedTourTargetId.HOME_MORE_ADHKAR,
            GuidedTourTargetId.HOME_COLLECTIONS,
            GuidedTourTargetId.HOME_BOOKMARKS,
            -> {
                scrolledForTourMoreAdhkar = true
                listState.animateScrollToItem(5)
            }
            null -> {
                if (scrolledForTourMoreAdhkar) {
                    scrolledForTourMoreAdhkar = false
                    focusManager.clearFocus(force = true)
                    listState.scrollToItem(0)
                    delay(220L)
                    focusManager.clearFocus(force = true)
                    listState.scrollToItem(0)
                }
            }
            else -> Unit
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(clip = false),
            contentPadding = PaddingValues(top = statusBarTop + 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top App Bar matching Picture 1 structure
            item {
                HomeListItem {
                    HomeTopBar(
                        lang = lang,
                        onOpenSettings = { onNavigate(AppRoute.Settings) },
                    )
                }
            }

            // Hero "Now" Card — elevated zIndex so unclipped Sun rays flow freely across card edges
            item {
                HomeListItem(modifier = Modifier.zIndex(1f)) {
                    HeroNowCard(
                        period = state.currentPeriod,
                        lang = lang,
                        hijriCorrectionDays = state.settings.hijriDateCorrectionDays,
                        completed = state.completedCountFor(nowCategory),
                        total = state.totalCountFor(nowCategory),
                        onStart = { onNavigate(AppRoute.Reader(nowCategory)) },
                    )
                }
            }

            // Companion daily streak dhikr cards
            items(companionCategories.size) { idx ->
                val cat = companionCategories[idx]
                HomeListItem {
                    CompanionDhikrCard(
                        category = cat,
                        lang = lang,
                        completed = state.completedCountFor(cat),
                        total = state.totalCountFor(cat),
                        onClick = { onNavigate(AppRoute.Reader(cat)) },
                    )
                }
            }

            // "Your week" 3-dot streak card (Morning, Evening, Bedtime — After Salah excluded)
            item {
                HomeListItem {
                    YourWeekStreakSection(
                        state = state,
                        lang = lang,
                        onOpenHistory = { onNavigate(AppRoute.StreakHistory) },
                        onOpenAchievements = { onNavigate(AppRoute.Achievements) },
                    )
                }
            }

            // "More dhikr" section
            item {
                HomeListItem {
                    MoreDhikrSection(
                        lang = lang,
                        bookmarkCount = state.bookmarkIds.size,
                        folderCount = state.folders.size,
                        customCount = state.customDhikrs.size,
                        onAfterSalah = { onNavigate(AppRoute.Reader(DhikrCategory.AFTER_SALAH)) },
                        onMoreAdhkar = { onNavigate(AppRoute.MoreAdhkar) },
                        onBookmarks = { onNavigate(AppRoute.Bookmarks) },
                        onCollections = { onNavigate(AppRoute.Collections) },
                    )
                }
            }

            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun HomeListItem(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(clip = false),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 18.dp)
                .graphicsLayer(clip = false),
        ) {
            content()
        }
    }
}

@Composable
private fun HomeTopBar(
    lang: AppLanguage,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val locale = remember(lang) { DhikrTranslations.localeFor(lang) }
    val dateFormatter = remember(locale) { SimpleDateFormat("EEE, MMM d", locale) }
    val timeFormatter = remember(locale) { SimpleDateFormat("h:mm a", locale) }
    val formattedDate = remember(nowMillis / 60_000L, dateFormatter) { dateFormatter.format(Date(nowMillis)) }
    val formattedTime = remember(nowMillis / 60_000L, timeFormatter) { timeFormatter.format(Date(nowMillis)) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        val isCompact = maxWidth < 330.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.cardBg)
                    .tourTarget(GuidedTourTargetId.HOME_SETTINGS)
                    .testTag("home_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open settings",
                    tint = palette.primaryText,
                )
            }

            if (!isCompact) Spacer(Modifier.width(4.dp))

            // Live date and time pill replacing the day/night theme toggle
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.cardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = if (isCompact) 4.dp else 6.dp)
                    .testTag("home_datetime_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isCompact) 11.dp else 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(if (isCompact) 14.dp else 16.dp),
                    )
                    AutoSizeText(
                        text = "$formattedDate · $formattedTime",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isCompact) 12.sp else 14.sp,
                        ),
                        color = palette.primaryText,
                        minFontSize = 8.5.sp,
                    )
                }
            }

            if (!isCompact) {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun HeroNowCard(
    period: DhikrPeriod,
    lang: AppLanguage,
    hijriCorrectionDays: Int,
    completed: Int,
    total: Int,
    onStart: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val allDone = total > 0 && completed >= total
    val moonInfo = remember(period, lang, hijriCorrectionDays) {
        IslamicLunarCalendar.currentMoonInfo(language = lang, correctionDays = hijriCorrectionDays)
    }
    val formattedHijri = remember(moonInfo, lang) { moonInfo.formattedDate(lang) }
    val ringAccent = when (period) {
        DhikrPeriod.MORNING -> palette.streakMorning
        DhikrPeriod.EVENING -> palette.primaryText
        DhikrPeriod.BEDTIME -> palette.streakBedtime
    }

    val heroBrush = Brush.linearGradient(
        colors = listOf(palette.heroStart, palette.heroMid, palette.heroEnd),
        start = Offset(0f, 0f),
        end = Offset(900f, 800f),
    )

    val heroShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(clip = false)
            .testTag("hero_now_card"),
    ) {
        // Layer 1: Clipped gradient card surface & border
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(heroShape)
                .background(brush = heroBrush, shape = heroShape)
                .border(1.dp, palette.cardBorder, heroShape)
                .clickable(onClick = onStart),
        )

        // Layer 2: Unclipped celestial artwork — Morning Sun, Evening Sun, or Islamic lunar phase Moon
        when (period) {
            DhikrPeriod.MORNING -> RealisticSunGraphic(
                isEvening = false,
                modifier = Modifier.matchParentSize(),
            )
            DhikrPeriod.EVENING -> RealisticSunGraphic(
                isEvening = true,
                modifier = Modifier.matchParentSize(),
            )
            DhikrPeriod.BEDTIME -> RealisticMoonGraphic(
                phaseFraction = moonInfo.phaseFraction,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Layer 3: Foreground content cleanly above the rays/glow
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            // Pill badge: Now · morning / evening / bedtime + Islamic moon phase info at night
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x45FFFFFF),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0x55FFFFFF)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = when (period) {
                                DhikrPeriod.MORNING -> Icons.Rounded.WbSunny
                                DhikrPeriod.EVENING -> Icons.Rounded.Bedtime
                                DhikrPeriod.BEDTIME -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        AutoSizeText(
                            text = when (period) {
                                DhikrPeriod.MORNING -> DhikrTranslations.ui("now_morning", lang, period.badgeLabel)
                                DhikrPeriod.EVENING -> DhikrTranslations.ui("now_evening", lang, period.badgeLabel)
                                DhikrPeriod.BEDTIME -> DhikrTranslations.ui("now_bedtime", lang, period.badgeLabel)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            minFontSize = 8.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            AutoSizeText(
                text = if (period == DhikrPeriod.MORNING) {
                    formattedHijri
                } else {
                    "${moonInfo.phaseName} · $formattedHijri"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xE8FFFFFF),
                maxLines = 2,
                minFontSize = 8.sp,
                modifier = Modifier.testTag("hero_hijri_date"),
            )

            Spacer(Modifier.height(18.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrowHero = maxWidth < 300.dp
                val ringSize = if (isNarrowHero) 72.dp else 94.dp
                val gap = if (isNarrowHero) 12.dp else 18.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    CircularProgressRing(
                        progress = progress,
                        size = ringSize,
                        strokeWidth = if (isNarrowHero) 6.dp else 7.dp,
                        trackColor = Color(0x42FFFFFF),
                        progressColor = ringAccent,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        ) {
                            if (allDone) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = ringAccent,
                                    modifier = Modifier.size(if (isNarrowHero) 22.dp else 28.dp),
                                )
                            } else {
                                AutoSizeText(
                                    text = "$completed",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    minFontSize = 11.sp,
                                )
                            }
                            AutoSizeText(
                                text = DhikrTranslations.uiFormat("of_total", lang, "of {0}", total),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xE6FFFFFF),
                                minFontSize = 7.5.sp,
                            )
                        }
                    }

                    val heroTitle = when (period) {
                        DhikrPeriod.MORNING -> DhikrTranslations.ui("morning_title", lang, period.title)
                        DhikrPeriod.EVENING -> DhikrTranslations.ui("evening_title", lang, period.title)
                        DhikrPeriod.BEDTIME -> DhikrTranslations.ui("bedtime_title", lang, period.title)
                    }
                    val heroSubtitle = when (period) {
                        DhikrPeriod.MORNING -> DhikrTranslations.ui("morning_subtitle", lang, period.shortSubtitle)
                        DhikrPeriod.EVENING -> DhikrTranslations.ui("evening_subtitle", lang, period.shortSubtitle)
                        DhikrPeriod.BEDTIME -> DhikrTranslations.ui("bedtime_subtitle", lang, period.shortSubtitle)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AutoSizeText(
                            text = heroTitle,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = if (isNarrowHero) 22.sp else 28.sp,
                                lineHeight = if (isNarrowHero) 27.sp else 33.sp,
                            ),
                            color = Color.White,
                            maxLines = 2,
                            minFontSize = 13.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        AutoSizeText(
                            text = heroSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xEBFFFFFF),
                            maxLines = 2,
                            minFontSize = 9.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tourTarget(GuidedTourTargetId.HOME_START_DAILY)
                    .testTag("hero_start_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.startButtonBg,
                    contentColor = palette.startButtonText,
                ),
            ) {
                AutoSizeText(
                    text = when {
                        allDone -> DhikrTranslations.ui("review_again", lang, "Review again")
                        completed > 0 -> DhikrTranslations.ui("continue", lang, "Continue")
                        else -> DhikrTranslations.ui("start", lang, "Start")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.startButtonText,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CompanionDhikrCard(
    category: DhikrCategory,
    lang: AppLanguage,
    completed: Int,
    total: Int,
    onClick: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val (icon, iconTint) = when (category) {
        DhikrCategory.MORNING -> Icons.Rounded.WbSunny to palette.streakMorning
        DhikrCategory.EVENING -> Icons.Rounded.Bedtime to palette.streakEvening
        DhikrCategory.BEDTIME -> Icons.Rounded.AutoAwesome to palette.streakBedtime
        else -> Icons.Rounded.VolunteerActivism to palette.accent
    }
    val titleText = when (category) {
        DhikrCategory.MORNING -> DhikrTranslations.ui("morning_title", lang, category.displayTitle)
        DhikrCategory.EVENING -> DhikrTranslations.ui("evening_title", lang, category.displayTitle)
        DhikrCategory.BEDTIME -> DhikrTranslations.ui("bedtime_title", lang, category.displayTitle)
        else -> category.displayTitle
    }
    val subtitleText = when (category) {
        DhikrCategory.MORNING -> DhikrTranslations.ui("morning_subtitle", lang, category.subtitle)
        DhikrCategory.EVENING -> DhikrTranslations.ui("evening_subtitle", lang, category.subtitle)
        DhikrCategory.BEDTIME -> DhikrTranslations.ui("bedtime_subtitle", lang, category.subtitle)
        else -> category.subtitle
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("companion_card_${category.id}"),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.22f))
                    .border(1.dp, iconTint.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 11.sp,
                )
                Spacer(Modifier.height(2.dp))
                AutoSizeText(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 2,
                    minFontSize = 8.5.sp,
                )
            }

            Spacer(Modifier.width(8.dp))

            AutoSizeText(
                text = "$completed/$total",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryText,
                minFontSize = 8.5.sp,
            )
            Spacer(Modifier.width(8.dp))
            CircularProgressRing(
                progress = progress,
                size = 28.dp,
                strokeWidth = 3.dp,
                trackColor = palette.trackColor,
                progressColor = iconTint,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.mutedText,
            )
        }
    }
}

@Composable
private fun YourWeekStreakSection(
    state: MainUiState,
    lang: AppLanguage,
    onOpenHistory: () -> Unit,
    onOpenAchievements: () -> Unit,
) {
    val palette = LocalDhikrPalette.current

    // Last 7 days ending today
    val locale = remember(lang) { DhikrTranslations.localeFor(lang) }
    val weekDays = remember(state.todayDateKey, locale) {
        val dayFmt = SimpleDateFormat("EEE", locale)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        List(7) { offset ->
            val key = TimeSchedule.todayDateKey(cal)
            val label = dayFmt.format(cal.time)
            val isToday = offset == 6
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(key, label, isToday)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AutoSizeText(
                text = DhikrTranslations.ui("your_week", lang, "Your week"),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryText,
                minFontSize = 14.sp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onOpenHistory)
                    .padding(vertical = 6.dp, horizontal = 2.dp),
            )

            Surface(
                onClick = onOpenAchievements,
                shape = RoundedCornerShape(50),
                color = palette.cardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.testTag("streak_summary_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = DhikrTranslations.ui("current_streak", lang, "Current streak"),
                            tint = palette.streakMorning,
                            modifier = Modifier.size(16.dp),
                        )
                        AutoSizeText(
                            text = "${state.streakStats.currentStreakDays}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryText,
                            minFontSize = 8.5.sp,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = DhikrTranslations.ui("longest_streak", lang, "Longest streak"),
                            tint = palette.streakEvening,
                            modifier = Modifier.size(16.dp),
                        )
                        AutoSizeText(
                            text = "${state.streakStats.longestStreakDays}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryText,
                            minFontSize = 8.5.sp,
                        )
                    }
                }
            }
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("your_week_card"),
            shape = RoundedCornerShape(22.dp),
            onClick = onOpenHistory,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    weekDays.forEach { (dateKey, label, isToday) ->
                        val record = state.streakRecords[dateKey] ?: StreakDay(dateKey)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isToday) palette.todayHighlight else Color.Transparent)
                                .padding(horizontal = 1.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AutoSizeText(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isToday) palette.primaryText else palette.secondaryText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                minFontSize = 7.sp,
                            )
                            StreakDot(filled = record.morningDone, color = palette.streakMorning)
                            StreakDot(filled = record.eveningDone, color = palette.streakEvening)
                            StreakDot(filled = record.bedtimeDone, color = palette.streakBedtime)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = palette.divider)
                Spacer(Modifier.height(12.dp))

                // 3-dot legend + "History" cue; wraps Bedtime ahead of "Not done" on narrower screens
                val morningLabel = DhikrTranslations.ui("cat_morning", lang, "Morning")
                val eveningLabel = DhikrTranslations.ui("cat_evening", lang, "Evening")
                val bedtimeLabel = DhikrTranslations.ui("cat_bedtime", lang, "Bedtime")
                val notDoneLabel = DhikrTranslations.ui("streak_note", lang, "Not done")
                val historyLabel = DhikrTranslations.ui("history", lang, "History")
                val labelSmallStyle = MaterialTheme.typography.labelSmall
                val historyStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                val textMeasurer = rememberTextMeasurer()
                val density = LocalDensity.current

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wrapBedtime = remember(
                        maxWidth,
                        morningLabel,
                        eveningLabel,
                        bedtimeLabel,
                        historyLabel,
                        labelSmallStyle,
                        historyStyle,
                        density,
                    ) {
                        with(density) {
                            val dotExtraPx = (8.dp + 4.dp).toPx()
                            val morningPx = dotExtraPx + textMeasurer.measure(
                                morningLabel,
                                style = labelSmallStyle,
                                maxLines = 1,
                                softWrap = false,
                            ).size.width
                            val eveningPx = dotExtraPx + textMeasurer.measure(
                                eveningLabel,
                                style = labelSmallStyle,
                                maxLines = 1,
                                softWrap = false,
                            ).size.width
                            val bedtimePx = dotExtraPx + textMeasurer.measure(
                                bedtimeLabel,
                                style = labelSmallStyle,
                                maxLines = 1,
                                softWrap = false,
                            ).size.width
                            val historyPx = (15.dp + 6.dp).toPx() + textMeasurer.measure(
                                historyLabel,
                                style = historyStyle,
                                maxLines = 1,
                                softWrap = false,
                            ).size.width
                            val gapsAndSafetyPx = (8.dp * 2 + 6.dp).toPx()
                            val totalSingleRowPx = morningPx + eveningPx + bedtimePx + historyPx + gapsAndSafetyPx
                            totalSingleRowPx > maxWidth.toPx()
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                LegendDot(color = palette.streakMorning, label = morningLabel)
                                LegendDot(color = palette.streakEvening, label = eveningLabel)
                                if (!wrapBedtime) {
                                    LegendDot(
                                        color = palette.streakBedtime,
                                        label = bedtimeLabel,
                                        modifier = Modifier.testTag("your_week_legend_bedtime"),
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AutoSizeText(
                                    text = historyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    minFontSize = 7.5.sp,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open streak history",
                                    tint = palette.accent,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (wrapBedtime) {
                                LegendDot(
                                    color = palette.streakBedtime,
                                    label = bedtimeLabel,
                                    modifier = Modifier.testTag("your_week_legend_bedtime"),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.testTag("your_week_legend_not_done"),
                            ) {
                                StreakDot(filled = false, color = palette.mutedText, sizeDp = 9f)
                                AutoSizeText(
                                    text = notDoneLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText,
                                    maxLines = 2,
                                    minFontSize = 8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakDot(
    filled: Boolean,
    color: Color,
    sizeDp: Float = 10.5f,
) {
    val palette = LocalDhikrPalette.current
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        if (filled) {
            drawCircle(color = color)
        } else {
            drawCircle(
                color = if (palette.isLightContainer) Color(0x884A5F52) else Color(0x99CBD5E1),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StreakDot(filled = true, color = color, sizeDp = 8f)
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText,
            minFontSize = 7.sp,
        )
    }
}

@Composable
private fun MoreDhikrSection(
    lang: AppLanguage,
    bookmarkCount: Int,
    folderCount: Int,
    customCount: Int,
    onAfterSalah: () -> Unit,
    onMoreAdhkar: () -> Unit,
    onBookmarks: () -> Unit,
    onCollections: () -> Unit,
) {
    val palette = LocalDhikrPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AutoSizeText(
            text = DhikrTranslations.ui("more_dhikr", lang, "More dhikr"),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.primaryText,
            minFontSize = 14.sp,
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MoreRow(
                    icon = Icons.Rounded.VolunteerActivism,
                    title = DhikrTranslations.ui("after_salah_title", lang, "After salah"),
                    subtitle = DhikrTranslations.ui("after_salah_subtitle", lang, "After every obligatory prayer"),
                    testTag = "more_after_salah",
                    onClick = onAfterSalah,
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow(
                    icon = Icons.Rounded.AutoStories,
                    title = DhikrTranslations.ui("more_adhkar_title", lang, "More Adhkar"),
                    subtitle = DhikrTranslations.ui(
                        "more_adhkar_subtitle",
                        lang,
                        "Travel, Umrah, Hajj, Wellness & more",
                    ),
                    iconTint = palette.streakEvening,
                    testTag = "more_adhkar_categories",
                    modifier = Modifier.tourTarget(GuidedTourTargetId.HOME_MORE_ADHKAR),
                    onClick = onMoreAdhkar,
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MoreRow(
                        icon = Icons.Rounded.Bookmark,
                        title = DhikrTranslations.ui("bookmarks_title", lang, "Bookmarked dhikrs"),
                        subtitle = if (bookmarkCount == 1) {
                            DhikrTranslations.ui("bookmarks_subtitle_one", lang, "1 saved remembrance")
                        } else {
                            DhikrTranslations.uiFormat("bookmarks_subtitle_many", lang, "{0} saved remembrances", bookmarkCount)
                        },
                        iconTint = palette.accent,
                        testTag = "more_bookmarks",
                        modifier = Modifier.tourTarget(GuidedTourTargetId.HOME_BOOKMARKS),
                        onClick = onBookmarks,
                    )
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    MoreRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        title = DhikrTranslations.ui("collections_title", lang, "Custom & collections"),
                        subtitle = DhikrTranslations.uiFormat(
                            "collections_folders_custom_fmt",
                            lang,
                            "{0} folders · {1} custom",
                            folderCount,
                            customCount,
                        ),
                        iconTint = palette.streakBedtime,
                        testTag = "more_collections",
                        modifier = Modifier.tourTarget(GuidedTourTargetId.HOME_COLLECTIONS),
                        onClick = onCollections,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    iconTint: Color? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.subtleChipBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint ?: palette.primaryText,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            AutoSizeText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                minFontSize = 11.sp,
            )
            AutoSizeText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                maxLines = 2,
                minFontSize = 8.sp,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.mutedText,
        )
    }
}
