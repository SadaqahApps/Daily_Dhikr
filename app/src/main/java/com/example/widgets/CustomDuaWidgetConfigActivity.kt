package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrItem
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.data.translations.TransliterationLocalizer
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.GlassCard
import com.example.ui.screens.categoryLabelForDhikr
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.theme.LocalDhikrPalette

private val ROTATION_OPTIONS = listOf(0, 1, 2, 3, 4, 6, 8, 12, 24)

class CustomDuaWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)
        DhikrTranslations.init(applicationContext)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = AppPreferences(applicationContext)
        val repo = DhikrRepository(
            dao = AppDatabase.getInstance(applicationContext).dhikrDao(),
            preferences = prefs,
        )
        val approxLocation = prefs.getApproxLocation()
        val period = TimeSchedule.currentPeriod(
            latitude = approxLocation?.first,
            longitude = approxLocation?.second,
        )
        val settings = prefs.current()
        val lang = settings.selectedLanguage
        val isDay = TimeSchedule.isDayBackground(settings.appearanceMode, period)

        setContent {
            DailyDhikrTheme(period = period, isDay = isDay, colorTheme = settings.colorTheme) {
                val palette = LocalDhikrPalette.current
                var savedCandidates by remember { mutableStateOf<List<DhikrItem>>(emptyList()) }
                var showAllBuiltIn by remember { mutableStateOf(false) }
                val selectedIds = remember {
                    mutableStateListOf<String>().apply {
                        addAll(prefs.getWidgetDhikrIdsForInstance(appWidgetId))
                    }
                }
                var rotationHours by remember {
                    mutableIntStateOf(prefs.getWidgetRotationHoursForInstance(appWidgetId))
                }

                LaunchedEffect(Unit) {
                    savedCandidates = repo.getAllWidgetCandidateDhikrsSync()
                    if (selectedIds.isEmpty() && !prefs.hasExplicitWidgetConfigForInstance(appWidgetId)) {
                        selectedIds.addAll(repo.getBookmarkedDhikrsSync().map { it.id })
                    }
                    if (savedCandidates.isEmpty()) showAllBuiltIn = true
                }

                val displayList = remember(savedCandidates, showAllBuiltIn) {
                    if (showAllBuiltIn) {
                        (savedCandidates + BuiltInDhikrs.all).distinctBy { it.id }
                    } else {
                        savedCandidates
                    }
                }

                AtmosphericBackground(isDay = isDay) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                Text(
                                    text = DhikrTranslations.ui("widget_cfg_title", lang, "Configure Dua Widget"),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.primaryText,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = DhikrTranslations.ui(
                                        "widget_cfg_sub",
                                        lang,
                                        "Pick one or more duas from bookmarks, custom folders, or built-in lists.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                )
                                Spacer(Modifier.height(12.dp))

                                // Rotation selector
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(14.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (rotationHours <= 0) {
                                                DhikrTranslations.ui(
                                                    "widget_cfg_rot_off",
                                                    lang,
                                                    "Rotate automatically: Off (tap Next on widget)",
                                                )
                                            } else {
                                                DhikrTranslations.uiFormat(
                                                    "widget_cfg_rot_fmt",
                                                    lang,
                                                    "Rotate automatically: Every {0}h",
                                                    rotationHours,
                                                )
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.primaryText,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            ROTATION_OPTIONS.forEach { hours ->
                                                val chosen = rotationHours == hours
                                                Surface(
                                                    onClick = { rotationHours = hours },
                                                    shape = RoundedCornerShape(50),
                                                    color = if (chosen) palette.accent else palette.cardBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (chosen) palette.accent else palette.cardBorder,
                                                    ),
                                                ) {
                                                    Text(
                                                        text = if (hours == 0) {
                                                            DhikrTranslations.ui("off_label", lang, "Off")
                                                        } else {
                                                            "${hours}h"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (chosen) palette.onAccent else palette.primaryText,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                // Source filter toggle
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = { showAllBuiltIn = false },
                                        shape = RoundedCornerShape(50),
                                        color = if (!showAllBuiltIn) palette.accent else palette.cardBg,
                                        border = BorderStroke(1.dp, if (!showAllBuiltIn) palette.accent else palette.cardBorder),
                                    ) {
                                        Text(
                                            text = DhikrTranslations.uiFormat(
                                                "widget_cfg_saved_fmt",
                                                lang,
                                                "Saved & Custom ({0})",
                                                savedCandidates.size,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (!showAllBuiltIn) palette.onAccent else palette.primaryText,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                    Surface(
                                        onClick = { showAllBuiltIn = true },
                                        shape = RoundedCornerShape(50),
                                        color = if (showAllBuiltIn) palette.accent else palette.cardBg,
                                        border = BorderStroke(1.dp, if (showAllBuiltIn) palette.accent else palette.cardBorder),
                                    ) {
                                        Text(
                                            text = DhikrTranslations.ui("widget_cfg_all", lang, "All Dhikrs"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (showAllBuiltIn) palette.onAccent else palette.primaryText,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }

                            items(displayList, key = { it.id }) { dhikr ->
                                val isChecked = selectedIds.contains(dhikr.id)
                                val catLabel = categoryLabelForDhikr(dhikr, lang)
                                val displayTitle = if (dhikr.isCustom) {
                                    dhikr.title
                                } else {
                                    DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title)
                                }
                                val localizedTranslit = TransliterationLocalizer.localize(
                                    dhikr.transliteration,
                                    lang,
                                    dhikr.arabic,
                                )
                                val displayBody = when {
                                    lang.hidesTranslationAndTransliteration -> dhikr.arabic
                                    dhikr.isCustom -> dhikr.translation.ifBlank { localizedTranslit }
                                    else -> DhikrTranslations.translationFor(dhikr.id, lang, dhikr.translation)
                                        .ifBlank { localizedTranslit }
                                }
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                    borderColor = if (isChecked) palette.accent else palette.cardBorder,
                                    onClick = {
                                        if (isChecked) selectedIds.remove(dhikr.id)
                                        else selectedIds.add(dhikr.id)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = {
                                                if (isChecked) selectedIds.remove(dhikr.id)
                                                else selectedIds.add(dhikr.id)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = palette.accent,
                                                checkmarkColor = palette.onAccent,
                                                uncheckedColor = palette.secondaryText,
                                            ),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = if (dhikr.isCustom) {
                                                    DhikrTranslations.ui("widget_tag_custom", lang, "Custom · Dua")
                                                } else if (dhikr.isBookmarked) {
                                                    DhikrTranslations.uiFormat("widget_tag_bookmarked_fmt", lang, "Bookmarked · {0}", catLabel)
                                                } else {
                                                    catLabel
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent,
                                            )
                                            Text(
                                                text = displayTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = displayBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.secondaryText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Sticky save bar
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Button(
                                onClick = {
                                    prefs.setWidgetConfigForInstance(
                                        appWidgetId = appWidgetId,
                                        dhikrIds = selectedIds.toList(),
                                        rotationHours = rotationHours,
                                    )
                                    CustomDuaWidgetProvider.updateSingle(applicationContext, appWidgetId)
                                    val resultValue = Intent().putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        appWidgetId,
                                    )
                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                },
                                enabled = selectedIds.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                            ) {
                                Text(
                                    text = if (selectedIds.isEmpty()) {
                                        DhikrTranslations.ui("widget_cfg_pick_one", lang, "Select at least 1 dua")
                                    } else {
                                        DhikrTranslations.uiFormat(
                                            "widget_cfg_save_fmt",
                                            lang,
                                            "Save Widget ({0} selected)",
                                            selectedIds.size,
                                        )
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
