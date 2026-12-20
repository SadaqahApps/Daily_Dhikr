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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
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

@Composable
internal fun SettingsPopupDialog(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(26.dp),
            containerColor = palette.cardBgElevated.copy(alpha = 0.97f),
            borderColor = palette.accent.copy(alpha = 0.45f),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    AutoSizeText(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText,
                        maxLines = 2,
                        minFontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("${testTag}_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.secondaryText,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = palette.divider)
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun NotificationsPopupDialog(
    settings: AppSettings,
    lang: AppLanguage,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    SettingsPopupDialog(
        title = DhikrTranslations.ui("notifications", lang, "Notifications"),
        icon = Icons.Rounded.NotificationsActive,
        onDismiss = onDismiss,
        testTag = "popup_notifications",
    ) {
        SettingSwitchRow(
            title = DhikrTranslations.ui("enable_reminders", lang, "Enable daily reminders"),
            subtitle = DhikrTranslations.ui("enable_reminders_sub", lang, "Morning, Evening & Bedtime notifications"),
            checked = settings.notificationsEnabled,
            testTag = "settings_notif_master",
            onCheckedChange = { wantOn ->
                if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    onRequestNotificationPermission()
                } else {
                    onUpdateSettings { it.copy(notificationsEnabled = wantOn) }
                }
            },
        )
        HorizontalDivider(color = palette.divider)

        ReminderTimeRow(
            label = DhikrTranslations.ui("morning_reminder", lang, "Morning reminder"),
            enabled = settings.notificationsEnabled && settings.morningReminderEnabled,
            toggleChecked = settings.morningReminderEnabled,
            hour = settings.morningReminderHour,
            minute = settings.morningReminderMinute,
            onToggle = { on -> onUpdateSettings { it.copy(morningReminderEnabled = on) } },
            onPickTime = {
                TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateSettings { it.copy(morningReminderHour = h, morningReminderMinute = m) } },
                    settings.morningReminderHour,
                    settings.morningReminderMinute,
                    false,
                ).show()
            },
        )
        ReminderTimeRow(
            label = DhikrTranslations.ui("evening_reminder", lang, "Evening reminder"),
            enabled = settings.notificationsEnabled && settings.eveningReminderEnabled,
            toggleChecked = settings.eveningReminderEnabled,
            hour = settings.eveningReminderHour,
            minute = settings.eveningReminderMinute,
            onToggle = { on -> onUpdateSettings { it.copy(eveningReminderEnabled = on) } },
            onPickTime = {
                TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateSettings { it.copy(eveningReminderHour = h, eveningReminderMinute = m) } },
                    settings.eveningReminderHour,
                    settings.eveningReminderMinute,
                    false,
                ).show()
            },
        )
        ReminderTimeRow(
            label = DhikrTranslations.ui("bedtime_reminder", lang, "Bedtime reminder"),
            enabled = settings.notificationsEnabled && settings.bedtimeReminderEnabled,
            toggleChecked = settings.bedtimeReminderEnabled,
            hour = settings.bedtimeReminderHour,
            minute = settings.bedtimeReminderMinute,
            onToggle = { on -> onUpdateSettings { it.copy(bedtimeReminderEnabled = on) } },
            onPickTime = {
                TimePickerDialog(
                    context,
                    { _, h, m -> onUpdateSettings { it.copy(bedtimeReminderHour = h, bedtimeReminderMinute = m) } },
                    settings.bedtimeReminderHour,
                    settings.bedtimeReminderMinute,
                    false,
                ).show()
            },
        )

        OutlinedButton(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    onRequestNotificationPermission()
                } else {
                    onSendTestNotification()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_test_notif"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.cardBorder),
        ) {
            AutoSizeText(
                text = DhikrTranslations.ui("send_test_notif", lang, "Send test notification"),
                color = palette.primaryText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
internal fun HijriDatePopupDialog(
    settings: AppSettings,
    lang: AppLanguage,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val correction = settings.hijriDateCorrectionDays.coerceIn(-3, 3)
    val previewInfo = remember(lang, correction) {
        IslamicLunarCalendar.currentMoonInfo(language = lang, correctionDays = correction)
    }
    val previewDate = remember(previewInfo, lang) { previewInfo.formattedDate(lang) }
    val offsetLabel = if (correction > 0) "+$correction" else "$correction"

    SettingsPopupDialog(
        title = DhikrTranslations.ui("hijri_corr_title", lang, "Hijri Date Adjustment"),
        icon = Icons.Rounded.CalendarMonth,
        onDismiss = onDismiss,
        testTag = "popup_hijri",
    ) {
        Text(
            text = DhikrTranslations.ui(
                "hijri_corr_sub",
                lang,
                "Adjust the Islamic calendar date by up to 3 days to match local moon sighting.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryText,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = DhikrTranslations.ui("hijri_preview_label", lang, "Current Islamic Date"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    minFontSize = 8.5.sp,
                )
                AutoSizeText(
                    text = previewDate,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent,
                    maxLines = 2,
                    minFontSize = 10.sp,
                    modifier = Modifier.testTag("hijri_corr_preview"),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    onClick = {
                        if (correction > -3) {
                            onUpdateSettings { it.copy(hijriDateCorrectionDays = correction - 1) }
                        }
                    },
                    enabled = correction > -3,
                    shape = CircleShape,
                    color = Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hijri_corr_minus"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = DhikrTranslations.ui("hijri_corr_title", lang, "Hijri Date Adjustment"),
                            tint = if (correction > -3) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                AutoSizeText(
                    text = offsetLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 11.sp,
                    modifier = Modifier
                        .widthIn(min = 32.dp)
                        .testTag("hijri_corr_value"),
                )

                Surface(
                    onClick = {
                        if (correction < 3) {
                            onUpdateSettings { it.copy(hijriDateCorrectionDays = correction + 1) }
                        }
                    },
                    enabled = correction < 3,
                    shape = CircleShape,
                    color = Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hijri_corr_plus"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = DhikrTranslations.ui("hijri_corr_title", lang, "Hijri Date Adjustment"),
                            tint = if (correction < 3) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        if (correction != 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = { onUpdateSettings { it.copy(hijriDateCorrectionDays = 0) } },
                    modifier = Modifier.testTag("hijri_corr_reset"),
                ) {
                    Text(
                        text = DhikrTranslations.ui("hijri_corr_reset", lang, "Reset to 0"),
                        color = palette.accent,
                    )
                }
            }
        }
    }
}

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
                .background(Color(0x22FFFFFF))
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
    pinnedDhikrs: List<DhikrItem>,
    lang: AppLanguage,
    onOpenPinPicker: () -> Unit,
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
            color = Color(0x1EFFFFFF),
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

        // Currently pinned duas preview
        Text(
            text = DhikrTranslations.uiFormat(
                "widget_pinned_available_fmt",
                lang,
                "Pinned Duas Available ({0})",
                pinnedDhikrs.size,
            ),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryText,
        )

        if (pinnedDhikrs.isEmpty()) {
            Text(
                text = DhikrTranslations.ui("widget2_pinned_none", lang, "Pinned: None selected yet"),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pinnedDhikrs.forEach { dhikr ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x18FFFFFF),
                        border = BorderStroke(0.75.dp, palette.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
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
                                    text = "${DhikrTranslations.ui("cat_${dhikr.category.id}", lang, dhikr.category.shortTitle)} · ${dhikr.targetCount}×",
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

        // Default rotation preference for pre-selected list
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
                    color = if (selected) palette.accent else Color(0x1CFFFFFF),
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
            onClick = onOpenPinPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("widget_manage_pinned_btn"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.accent),
        ) {
            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            AutoSizeText(
                text = DhikrTranslations.ui("choose_duas", lang, "Choose Duas"),
                color = palette.primaryText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
internal fun OpenDuaPopupDialog(
    state: MainUiState,
    cachedAudioKeys: Set<String>,
    cacheSizeBytes: Long,
    collectionDownloadState: CollectionDownloadState?,
    onDownloadCollection: (DhikrCategory) -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveCollection: (DhikrCategory) -> Unit,
    onClearAllCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = state.settings.selectedLanguage
    SettingsPopupDialog(
        title = DhikrTranslations.ui("opendua_section_title", lang, "OpenDua Audio & Offline Cache"),
        icon = Icons.Rounded.GraphicEq,
        onDismiss = onDismiss,
        testTag = "popup_opendua",
    ) {
        OpenDuaSettingsSection(
            state = state,
            cachedAudioKeys = cachedAudioKeys,
            cacheSizeBytes = cacheSizeBytes,
            collectionDownloadState = collectionDownloadState,
            onDownloadCollection = onDownloadCollection,
            onCancelDownload = onCancelDownload,
            onRemoveCollection = onRemoveCollection,
            onClearAllCache = onClearAllCache,
        )
    }
}

@Composable
internal fun AppUpdatesPopupDialog(
    updateState: UpdateUiState,
    lang: AppLanguage,
    onCheckForUpdates: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit,
    onInstallUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsPopupDialog(
        title = DhikrTranslations.ui("updates_section_title", lang, "App Updates"),
        icon = Icons.Rounded.SystemUpdate,
        onDismiss = onDismiss,
        testTag = "popup_app_updates",
    ) {
        AppUpdatesSettingsSection(
            updateState = updateState,
            lang = lang,
            onCheckForUpdates = onCheckForUpdates,
            onShowUpdateDialog = onShowUpdateDialog,
            onDownloadUpdate = onDownloadUpdate,
            onInstallUpdate = onInstallUpdate,
        )
    }
}

@Composable
internal fun AboutLegalPopupDialog(
    lang: AppLanguage,
    onOpenAbout: () -> Unit,
    onOpenLegal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    SettingsPopupDialog(
        title = DhikrTranslations.ui("about_legal_section", lang, "About & Legal"),
        icon = Icons.Rounded.Info,
        onDismiss = onDismiss,
        testTag = "popup_about_legal",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x18FFFFFF))
                .clickable {
                    onDismiss()
                    onOpenAbout()
                }
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("settings_about_row"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = DhikrTranslations.ui("about_row_title", lang, "About Daily Dhikr"),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 11.sp,
                )
                AutoSizeText(
                    text = DhikrTranslations.ui("about_row_sub", lang, "100% free · Questions, mistakes & suggestions"),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 2,
                    minFontSize = 9.sp,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.mutedText,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x18FFFFFF))
                .clickable {
                    onDismiss()
                    onOpenLegal()
                }
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("settings_legal_row"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Gavel,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = DhikrTranslations.ui("legal_row_title", lang, "Legal, Sources & Privacy"),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 11.sp,
                )
                AutoSizeText(
                    text = DhikrTranslations.ui("legal_row_sub", lang, "Zero data collection, licences & audio credits"),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 2,
                    minFontSize = 9.sp,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.mutedText,
            )
        }
    }
}
