package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import com.example.data.model.StreakDay
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar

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

    val recentHistory = remember(state.streakRecords) {
        state.streakRecords.values
            .filter { it.anyDone }
            .sortedByDescending { it.dateKey }
            .take(30)
    }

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
                            "Morning · Evening · Bedtime (After salah excluded)",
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

        // Log header
        item {
            Text(
                text = DhikrTranslations.ui("recent_log", lang, "Recent log"),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText,
            )
        }

        if (recentHistory.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui(
                            "recent_log_empty",
                            lang,
                            "Complete your first Morning, Evening, or Bedtime session to start building your streak history.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            val chipM = DhikrTranslations.ui("chip_m", lang, "M")
            val chipE = DhikrTranslations.ui("chip_e", lang, "E")
            val chipB = DhikrTranslations.ui("chip_b", lang, "B")
            items(recentHistory, key = { it.dateKey }) { day ->
                val prettyDate = remember(day.dateKey, locale) {
                    val cal = TimeSchedule.parseDateKey(day.dateKey)
                    if (cal != null) SimpleDateFormat("EEEE, MMM d", locale).format(cal.time) else day.dateKey
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = prettyDate,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                minFontSize = 10.sp,
                            )
                            AutoSizeText(
                                text = DhikrTranslations.uiFormat(
                                    "completed_of_3",
                                    lang,
                                    "{0}/3 daily adhkar completed",
                                    day.completedCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                                minFontSize = 8.sp,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            StatusChip(chipM, day.morningDone, palette.streakMorning)
                            StatusChip(chipE, day.eveningDone, palette.streakEvening)
                            StatusChip(chipB, day.bedtimeDone, palette.streakBedtime)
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
            minFontSize = 7.sp,
        )
    }
}

@Composable
private fun MiniDot(filled: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(6.dp)) {
        if (filled) {
            drawCircle(color = color)
        } else {
            drawCircle(color = Color(0x66CBD5E1), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

@Composable
private fun StatusChip(letter: String, done: Boolean, color: Color) {
    Surface(
        shape = CircleShape,
        color = if (done) color else Color(0x20FFFFFF),
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            AutoSizeText(
                text = letter,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (done) Color(0xFF0E1420) else Color(0x99FFFFFF),
                minFontSize = 7.5.sp,
            )
        }
    }
}
