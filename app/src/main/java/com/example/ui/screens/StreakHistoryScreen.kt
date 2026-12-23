package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeSchedule
import com.example.data.model.SalahPrayer
import com.example.data.model.SalahStreakDay
import com.example.data.model.StreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.theme.salahStreakColor
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StreakHistoryScreen(
    state: MainUiState,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    val locale = remember(lang) { DhikrTranslations.localeFor(lang) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var salahMonthOffset by remember { mutableIntStateOf(0) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(displayCal, locale) {
        SimpleDateFormat("MMMM yyyy", locale).format(displayCal.time)
    }
    val weekdayLabels = remember(locale) {
        val fmt = SimpleDateFormat("EEE", locale)
        val cal = Calendar.getInstance()
        (Calendar.SUNDAY..Calendar.SATURDAY).map { dayOfWeek ->
            cal.set(Calendar.DAY_OF_WEEK, dayOfWeek)
            fmt.format(cal.time)
        }
    }
    val firstDayOfWeek = displayCal.get(Calendar.DAY_OF_WEEK) - 1 // Sun = 0
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val year = displayCal.get(Calendar.YEAR)
    val month = displayCal.get(Calendar.MONTH)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
                        .testTag("streak_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("streak_history_title", lang, "Streak History"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        minFontSize = 14.sp,
                    )
                    AutoSizeText(
                        text = DhikrTranslations.ui(
                            "streak_history_sub",
                            lang,
                            "Morning · Evening · Bedtime",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        maxLines = 2,
                        minFontSize = 8.sp,
                    )
                }
            }
        }

        // Top stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(
                    title = DhikrTranslations.ui("current_streak", lang, "Current streak"),
                    value = DhikrTranslations.uiFormat("days_fmt", lang, "{0} days", state.streakStats.currentStreakDays),
                    accent = palette.streakMorning,
                    icon = {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.streakMorning,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    title = DhikrTranslations.ui("longest_streak", lang, "Longest streak"),
                    value = DhikrTranslations.uiFormat("days_fmt", lang, "{0} days", state.streakStats.longestStreakDays),
                    accent = palette.streakEvening,
                    icon = {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = palette.streakEvening,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Category breakdown pills
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CategoryCountCol(DhikrTranslations.ui("cat_morning", lang, "Morning"), state.streakStats.totalMorning, palette.streakMorning, Modifier.weight(1f))
                    CategoryCountCol(DhikrTranslations.ui("cat_evening", lang, "Evening"), state.streakStats.totalEvening, palette.streakEvening, Modifier.weight(1f))
                    CategoryCountCol(DhikrTranslations.ui("cat_bedtime", lang, "Bedtime"), state.streakStats.totalBedtime, palette.streakBedtime, Modifier.weight(1f))
                    CategoryCountCol(DhikrTranslations.ui("all_three", lang, "All 3"), state.streakStats.totalPerfectDays, palette.primaryText, Modifier.weight(1f))
                }
            }
        }

        // Monthly calendar with 3 dots per day
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("streak_calendar_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { monthOffset-- },
                            modifier = Modifier.testTag("streak_prev_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = palette.primaryText,
                            )
                        }
                        AutoSizeText(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                            minFontSize = 11.sp,
                        )
                        IconButton(
                            onClick = { if (monthOffset < 0) monthOffset++ },
                            enabled = monthOffset < 0,
                            modifier = Modifier.testTag("streak_next_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = if (monthOffset < 0) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdayLabels.forEach { d ->
                            AutoSizeText(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.mutedText,
                                textAlign = TextAlign.Center,
                                minFontSize = 7.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    val totalCells = firstDayOfWeek + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstDayOfWeek + 1
                                if (dayNum in 1..daysInMonth) {
                                    val dateKey = TimeSchedule.dateKeyFor(year, month, dayNum)
                                    val isToday = dateKey == state.todayDateKey
                                    val rec = state.streakRecords[dateKey] ?: StreakDay(dateKey)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isToday) palette.todayHighlight else Color.Transparent)
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        AutoSizeText(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isToday) palette.primaryText else palette.secondaryText,
                                            minFontSize = 7.5.sp,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            MiniDot(rec.morningDone, palette.streakMorning)
                                            MiniDot(rec.eveningDone, palette.streakEvening)
                                            MiniDot(rec.bedtimeDone, palette.streakBedtime)
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── After Salah Streak History Section ──────────────────────────────────
        item {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("salah_history_header"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
                AutoSizeText(
                    text = DhikrTranslations.ui("after_salah_title", lang, "After salah"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    minFontSize = 14.sp,
                )
            }
        }

        // Row 1: Current streak then Longest streak
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salah_streak_stats_row"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(
                    title = DhikrTranslations.ui("current_streak", lang, "Current streak"),
                    value = DhikrTranslations.uiFormat("days_fmt", lang, "{0} days", state.salahStreakStats.currentStreakDays),
                    accent = salahStreakColor(SalahPrayer.FAJR, palette.isLightContainer),
                    icon = {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = salahStreakColor(SalahPrayer.FAJR, palette.isLightContainer),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    title = DhikrTranslations.ui("longest_streak", lang, "Longest streak"),
                    value = DhikrTranslations.uiFormat("days_fmt", lang, "{0} days", state.salahStreakStats.longestStreakDays),
                    accent = salahStreakColor(SalahPrayer.ISHA, palette.isLightContainer),
                    icon = {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = salahStreakColor(SalahPrayer.ISHA, palette.isLightContainer),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Row 2: Fajr, Dhuhr, Asr, Maghrib, Isha, All 5 counts
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salah_five_prayers_row"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SalahPrayer.entries.forEach { prayer ->
                        CategoryCountCol(
                            label = DhikrTranslations.ui(prayer.titleKey, lang, prayer.defaultTitle),
                            count = state.salahStreakStats.totalFor(prayer),
                            color = salahStreakColor(prayer, palette.isLightContainer),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CategoryCountCol(
                        label = DhikrTranslations.ui("all_five", lang, "All 5"),
                        count = state.salahStreakStats.totalAllFive,
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Row 3: Weekly calendar with 5 dots upon completion
        item {
            val salahWeekDays = remember(state.todayDateKey, locale) {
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
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salah_weekly_card"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        salahWeekDays.forEach { (dateKey, label, isToday) ->
                            val rec = state.salahStreakRecords[dateKey] ?: SalahStreakDay(dateKey)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isToday) palette.todayHighlight else Color.Transparent)
                                    .padding(horizontal = 1.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AutoSizeText(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isToday) palette.primaryText else palette.secondaryText,
                                    textAlign = TextAlign.Center,
                                    minFontSize = 7.sp,
                                )
                                SalahPrayer.entries.forEach { prayer ->
                                    MiniDot(
                                        filled = rec.isDone(prayer),
                                        color = salahStreakColor(prayer, palette.isLightContainer),
                                        sizeDp = 8f,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SalahPrayer.entries.forEach { prayer ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MiniDot(
                                    filled = true,
                                    color = salahStreakColor(prayer, palette.isLightContainer),
                                    sizeDp = 7f,
                                )
                                Text(
                                    text = DhikrTranslations.ui(prayer.titleKey, lang, prayer.defaultTitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Row 4: Monthly calendar for After Salah history
        item {
            val salahDisplayCal = remember(salahMonthOffset) {
                Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, salahMonthOffset)
                }
            }
            val salahMonthTitle = remember(salahDisplayCal, locale) {
                SimpleDateFormat("MMMM yyyy", locale).format(salahDisplayCal.time)
            }
            val salahFirstDayOfWeek = salahDisplayCal.get(Calendar.DAY_OF_WEEK) - 1
            val salahDaysInMonth = salahDisplayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val salahYear = salahDisplayCal.get(Calendar.YEAR)
            val salahMonth = salahDisplayCal.get(Calendar.MONTH)

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salah_monthly_calendar_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { salahMonthOffset-- },
                            modifier = Modifier.testTag("salah_prev_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = palette.primaryText,
                            )
                        }
                        AutoSizeText(
                            text = salahMonthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                            minFontSize = 11.sp,
                        )
                        IconButton(
                            onClick = { if (salahMonthOffset < 0) salahMonthOffset++ },
                            enabled = salahMonthOffset < 0,
                            modifier = Modifier.testTag("salah_next_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = if (salahMonthOffset < 0) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdayLabels.forEach { d ->
                            AutoSizeText(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.mutedText,
                                textAlign = TextAlign.Center,
                                minFontSize = 7.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    val totalCells = salahFirstDayOfWeek + salahDaysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - salahFirstDayOfWeek + 1
                                if (dayNum in 1..salahDaysInMonth) {
                                    val dateKey = TimeSchedule.dateKeyFor(salahYear, salahMonth, dayNum)
                                    val isToday = dateKey == state.todayDateKey
                                    val rec = state.salahStreakRecords[dateKey] ?: SalahStreakDay(dateKey)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isToday) palette.todayHighlight else Color.Transparent)
                                            .padding(vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        AutoSizeText(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isToday) palette.primaryText else palette.secondaryText,
                                            minFontSize = 7.5.sp,
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.5.dp),
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                listOf(SalahPrayer.FAJR, SalahPrayer.DHUHR, SalahPrayer.ASR).forEach { prayer ->
                                                    MiniDot(
                                                        filled = rec.isDone(prayer),
                                                        color = salahStreakColor(prayer, palette.isLightContainer),
                                                        sizeDp = 6.5f,
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                listOf(SalahPrayer.MAGHRIB, SalahPrayer.ISHA).forEach { prayer ->
                                                    MiniDot(
                                                        filled = rec.isDone(prayer),
                                                        color = salahStreakColor(prayer, palette.isLightContainer),
                                                        sizeDp = 6.5f,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    accent: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                icon()
                AutoSizeText(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondaryText,
                    minFontSize = 8.sp,
                )
            }
            AutoSizeText(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                minFontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun CategoryCountCol(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AutoSizeText(
            text = "$count",
            style = MaterialTheme.typography.headlineSmall,
            color = color,
            minFontSize = 11.sp,
        )
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText,
            textAlign = TextAlign.Center,
            minFontSize = 6.sp,
        )
    }
}

@Composable
private fun MiniDot(filled: Boolean, color: Color, sizeDp: Float = 6f) {
    val palette = LocalDhikrPalette.current
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        if (filled) {
            drawCircle(color = color)
        } else {
            drawCircle(
                color = if (palette.isLightContainer) Color(0x664A5F52) else Color(0x66CBD5E1),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}
