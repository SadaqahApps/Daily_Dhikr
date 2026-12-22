package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.IslamicLunarCalendar
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.CollectionDownloadState
import com.example.data.translations.DhikrTranslations
import com.example.notifications.NotificationHelper
import com.example.ui.components.AppUpdatesSettingsSection
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.components.OpenDuaSettingsSection
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState
import com.example.update.GitHubReleaseInfo
import com.example.update.UpdateUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadingDisplayPopupDialog(
    settings: AppSettings,
    lang: AppLanguage,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val isArabicOnly = lang.hidesTranslationAndTransliteration
    val previewTranslation = remember(lang) {
        DhikrTranslations.ui("preview_subhanallah", lang, "Glory be to Allah and all praise is due to Him.")
    }

    SettingsPopupDialog(
        title = DhikrTranslations.ui("display_section_title", lang, "Reading Display & Font Sizes"),
        icon = Icons.Rounded.TextFields,
        onDismiss = onDismiss,
        testTag = "popup_reading_display",
    ) {
        // Live preview box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.subtleChipBg)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (settings.showWordByWord && !isArabicOnly) {
                val previewWords = listOf(
                    Triple("سُبْحَانَ", "Subhana", "Glory be to"),
                    Triple("اللَّهِ", "Allahi", "Allah"),
                    Triple("وَبِحَمْدِهِ", "wa bihamdihi", "and praise to Him"),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        previewWords.forEach { (ar, tl, tr) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = ar,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = ArabicFont,
                                        fontSize = settings.arabicFontSizeSp.sp,
                                        lineHeight = (settings.arabicFontSizeSp * 1.45f).sp,
                                    ),
                                    color = palette.primaryText,
                                )
                                if (settings.showTransliteration) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = tl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontStyle = FontStyle.Italic,
                                                fontSize = settings.wbwFontSizeSp.sp,
                                                lineHeight = (settings.wbwFontSizeSp * 1.25f).sp,
                                            ),
                                            color = palette.accent,
                                        )
                                    }
                                }
                                val localizedGloss = DhikrTranslations.wordMeaningFor(tr, lang)
                                if (localizedGloss.isNotBlank()) {
                                    CompositionLocalProvider(
                                        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    ) {
                                        Text(
                                            text = localizedGloss,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = settings.wbwFontSizeSp.sp,
                                                lineHeight = (settings.wbwFontSizeSp * 1.25f).sp,
                                            ),
                                            color = palette.secondaryText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ArabicFont,
                            fontSize = settings.arabicFontSizeSp.sp,
                            lineHeight = (settings.arabicFontSizeSp * 1.55f).sp,
                        ),
                        color = palette.primaryText,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (!isArabicOnly && settings.showTransliteration) {
                Text(
                    text = "Subhanallahi wa bihamdihi.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = settings.transliterationFontSizeSp.sp,
                        fontStyle = FontStyle.Italic,
                    ),
                    color = palette.secondaryText,
                )
            }
            if (!isArabicOnly && settings.showTranslation && previewTranslation.isNotBlank()) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = previewTranslation,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = settings.translationFontSizeSp.sp,
                        ),
                        color = palette.primaryText,
                        textAlign = if (lang.isRtl) TextAlign.Right else TextAlign.Left,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        SettingSwitchRow(
            title = DhikrTranslations.ui("show_translation", lang, "Show translation"),
            subtitle = if (isArabicOnly) {
                DhikrTranslations.ui("hidden_in_arabic", lang, "Hidden automatically in Arabic mode")
            } else {
                DhikrTranslations.uiFormat("show_translation_sub", lang, "Complete {0} meaning", lang.displayName)
            },
            checked = settings.showTranslation && !isArabicOnly,
            dimmed = isArabicOnly,
            testTag = "toggle_translation",
            onCheckedChange = { on ->
                if (isArabicOnly) {
                    onShowMessage(DhikrTranslations.ui("arabic_pure_notice", lang, "Arabic mode hides translation and transliteration"))
                } else {
                    onUpdateSettings { it.copy(showTranslation = on) }
                }
            },
        )
        SettingSwitchRow(
            title = DhikrTranslations.ui("show_transliteration", lang, "Show transliteration"),
            subtitle = if (isArabicOnly) {
                DhikrTranslations.ui("hidden_in_arabic", lang, "Hidden automatically in Arabic mode")
            } else {
                DhikrTranslations.ui("show_transliteration_sub", lang, "Complete phonetic reading guide")
            },
            checked = settings.showTransliteration && !isArabicOnly,
            dimmed = isArabicOnly,
            testTag = "toggle_transliteration",
            onCheckedChange = { on ->
                if (isArabicOnly) {
                    onShowMessage(DhikrTranslations.ui("arabic_pure_notice", lang, "Arabic mode hides translation and transliteration"))
                } else {
                    onUpdateSettings { it.copy(showTransliteration = on) }
                }
            },
        )
        SettingSwitchRow(
            title = DhikrTranslations.ui("show_wbw", lang, "Show word by word"),
            subtitle = if (isArabicOnly) {
                DhikrTranslations.ui("hidden_in_arabic", lang, "Hidden automatically in Arabic mode")
            } else {
                DhikrTranslations.ui("show_wbw_sub", lang, "Arabic phrases paired with meanings")
            },
            checked = settings.showWordByWord && !isArabicOnly,
            dimmed = isArabicOnly,
            testTag = "toggle_word_by_word",
            onCheckedChange = { on ->
                if (isArabicOnly) {
                    onShowMessage(DhikrTranslations.ui("arabic_pure_notice", lang, "Arabic mode hides translation and transliteration"))
                } else {
                    onUpdateSettings { it.copy(showWordByWord = on) }
                }
            },
        )
        SettingSwitchRow(
            title = DhikrTranslations.ui("haptic_feedback", lang, "Haptic feedback"),
            subtitle = DhikrTranslations.ui("haptic_feedback_sub", lang, "Subtle vibration when tapping counter"),
            checked = settings.hapticFeedback,
            testTag = "toggle_haptics",
            onCheckedChange = { on -> onUpdateSettings { it.copy(hapticFeedback = on) } },
        )

        HorizontalDivider(color = palette.divider)

        FontSliderRow(
            label = DhikrTranslations.ui("arabic_font_size", lang, "Arabic font size"),
            value = settings.arabicFontSizeSp,
            valueRange = 20f..44f,
            onValueChange = { v -> onUpdateSettings { it.copy(arabicFontSizeSp = v) } },
        )
        FontSliderRow(
            label = DhikrTranslations.ui("translit_font_size", lang, "Transliteration font size"),
            value = settings.transliterationFontSizeSp,
            valueRange = 12f..24f,
            onValueChange = { v -> onUpdateSettings { it.copy(transliterationFontSizeSp = v) } },
        )
        FontSliderRow(
            label = DhikrTranslations.ui("translation_font_size", lang, "Translation font size"),
            value = settings.translationFontSizeSp,
            valueRange = 12f..24f,
            onValueChange = { v -> onUpdateSettings { it.copy(translationFontSizeSp = v) } },
        )
        FontSliderRow(
            label = DhikrTranslations.ui("wbw_font_size", lang, "Word by word font size"),
            value = settings.wbwFontSizeSp,
            valueRange = 9f..22f,
            onValueChange = { v -> onUpdateSettings { it.copy(wbwFontSizeSp = v) } },
        )
    }
}

@Composable
internal fun WidgetsGuidePopupDialog(
    settings: AppSettings,
    bookmarkedDhikrs: List<DhikrItem>,
    lang: AppLanguage,
    onOpenBookmarkPicker: () -> Unit,
    onSetWidgetRotationHours: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current

    SettingsPopupDialog(
        title = DhikrTranslations.ui("widgets_section_title", lang, "Home Screen Widgets"),
        icon = Icons.Rounded.Widgets,
        onDismiss = onDismiss,
        testTag = "popup_widgets",
    ) {
        Text(
            text = DhikrTranslations.ui("widget_guide_heading", lang, "How to add & customize"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.accent,
        )
        val steps = listOf(
            DhikrTranslations.ui("widget_step_1", lang, "1. Touch and hold an empty space on your phone's home screen."),
            DhikrTranslations.ui("widget_step_2", lang, "2. Tap Widgets, then scroll to Daily Dhikr."),
            DhikrTranslations.ui("widget_step_3", lang, "3. Pick your preferred size (Compact 2×2, Medium 4×2, or Large 4×3) and drag it onto your screen."),
            DhikrTranslations.ui("widget_step_4", lang, "4. When you drop the Custom Dua widget, the customization screen opens automatically so you can choose your duas and rotation."),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = palette.subtleChipBg,
            border = BorderStroke(0.75.dp, palette.cardBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                steps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = palette.primaryText,
                    )
                }
            }
        }

        // Available widget sizes summary
        Text(
            text = DhikrTranslations.ui("widget_sizes_title", lang, "Available widget sizes"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "2×2" to DhikrTranslations.ui("widget_size_compact", lang, "Compact"),
                "4×2" to DhikrTranslations.ui("widget_size_medium", lang, "Medium"),
                "4×3" to DhikrTranslations.ui("widget_size_large", lang, "Large"),
            ).forEach { (dim, label) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AutoSizeText(
                            text = dim,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                        )
                        AutoSizeText(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.divider)

        // Currently bookmarked duas preview
        Text(
            text = DhikrTranslations.uiFormat(
                "widget_bookmarked_available_fmt",
                lang,
                "Bookmarked Duas Available ({0})",
                bookmarkedDhikrs.size,
            ),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryText,
        )

        if (bookmarkedDhikrs.isEmpty()) {
            Text(
                text = DhikrTranslations.ui("widget2_bookmarked_none", lang, "Bookmarked: None selected yet"),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bookmarkedDhikrs.forEach { dhikr ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.subtleChipBg,
                        border = BorderStroke(0.75.dp, palette.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AutoSizeText(
                                    text = if (dhikr.isCustom) dhikr.title else DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                )
                                AutoSizeText(
                                    text = "${categoryLabelForDhikr(dhikr, lang)} · ${dhikr.targetCount}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Default rotation preference for widget rotation
        Text(
            text = if (settings.widgetRotationHours <= 0) {
                DhikrTranslations.ui("auto_rotate_off", lang, "Auto-rotate: Off")
            } else {
                DhikrTranslations.uiFormat("auto_rotate_fmt", lang, "Auto-rotate every {0} hours", settings.widgetRotationHours)
            },
            style = MaterialTheme.typography.labelLarge,
            color = palette.primaryText,
        )
        val rotationChoices = listOf(0, 1, 2, 3, 4, 6, 8, 12, 24)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rotationChoices.forEach { hrs ->
                val selected = settings.widgetRotationHours == hrs
                Surface(
                    onClick = { onSetWidgetRotationHours(hrs) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) palette.accent else palette.subtleChipBg,
                    border = BorderStroke(
                        width = if (selected) 1.2.dp else 0.8.dp,
                        color = if (selected) palette.accent else palette.cardBorder,
                    ),
                    modifier = Modifier.testTag("widget_rotation_${hrs}h"),
                ) {
                    AutoSizeText(
                        text = if (hrs == 0) DhikrTranslations.ui("off_label", lang, "Off") else "${hrs}h",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.onAccent else palette.primaryText,
                        maxLines = 1,
                        minFontSize = 8.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenBookmarkPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("widget_manage_bookmarked_btn"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.accent),
        ) {
            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            AutoSizeText(
                text = DhikrTranslations.ui("choose_duas", lang, "Choose Duas"),
                color = palette.primaryText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}
