package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicLunarCalendar
import com.example.data.TimeSchedule
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.ColorTheme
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
import com.example.widgets.CustomDuaWidgetProvider
import com.example.widgets.DhikrReminderWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    cachedAudioKeys: Set<String> = emptySet(),
    cacheSizeBytes: Long = 0L,
    collectionDownloadState: CollectionDownloadState? = null,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onSetPinnedWidgetDhikrs: (List<String>) -> Unit,
    onSetWidgetRotationHours: (Int) -> Unit,
    onOpenManageDhikr: () -> Unit,
    onOpenCustomTheme: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenLegal: () -> Unit = {},
    onDownloadAudioCollection: (DhikrCategory) -> Unit = {},
    onCancelAudioCollectionDownload: () -> Unit = {},
    onRemoveAudioCollection: (DhikrCategory) -> Unit = {},
    onClearAllAudioCache: () -> Unit = {},
    updateState: UpdateUiState = UpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onShowUpdateDialog: () -> Unit = {},
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current
    val settings = state.settings
    val lang = settings.selectedLanguage
    var showPinPicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onUpdateSettings { it.copy(notificationsEnabled = true) }
            onShowMessage(
                DhikrTranslations.ui("notif_enabled_msg", lang, "Daily dhikr reminders enabled"),
            )
        } else {
            onUpdateSettings { it.copy(notificationsEnabled = false) }
            onShowMessage(
                DhikrTranslations.ui(
                    "notif_perm_needed_msg",
                    lang,
                    "Notification permission is needed for reminders",
                ),
            )
        }
    }

    val widgetCandidates = remember(state.bookmarkIds, state.customDhikrs) {
        (state.bookmarkedDhikrs() + state.customDhikrs).distinctBy { it.id }
    }
    val pinnedDhikrs = state.pinnedDhikrs()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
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
                        .testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = DhikrTranslations.ui("settings", lang, "Settings"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primaryText,
                )
            }
        }

        // MANAGE DHIKR LISTS SHORTCUT
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_manage_dhikr_card"),
                contentPadding = PaddingValues(16.dp),
                onClick = onOpenManageDhikr,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DhikrTranslations.ui("manage_daily_title", lang, "Manage Daily Dhikr Lists"),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui("manage_daily_subtitle", lang, "Toggle Morning, Evening & Before bed items or add custom dhikrs"),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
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

        // NOTIFICATIONS SECTION
        item {
            SectionHeader(DhikrTranslations.ui("notifications", lang, "Notifications"), Icons.Rounded.NotificationsActive)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingSwitchRow(
                        title = DhikrTranslations.ui("enable_reminders", lang, "Enable daily reminders"),
                        subtitle = DhikrTranslations.ui("enable_reminders_sub", lang, "Morning, Evening & Bedtime notifications"),
                        checked = settings.notificationsEnabled,
                        testTag = "settings_notif_master",
                        onCheckedChange = { wantOn ->
                            if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                                { _, h, m ->
                                    onUpdateSettings { it.copy(morningReminderHour = h, morningReminderMinute = m) }
                                },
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
                                { _, h, m ->
                                    onUpdateSettings { it.copy(eveningReminderHour = h, eveningReminderMinute = m) }
                                },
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
                                { _, h, m ->
                                    onUpdateSettings { it.copy(bedtimeReminderHour = h, bedtimeReminderMinute = m) }
                                },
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
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_notif"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("send_test_notif", lang, "Send test notification"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }

        // LANGUAGE & TRANSLATIONS SECTION
        item {
            SectionHeader(DhikrTranslations.ui("lang_section_title", lang, "Language & Translations"), Icons.Rounded.Translate)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_language_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DhikrTranslations.uiFormat(
                            "lang_section_sub",
                            lang,
                            "Choose your translation language ({0} · {1}).",
                            lang.displayName,
                            lang.nativeName,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )
                    if (settings.selectedLanguage.hidesTranslationAndTransliteration) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = DhikrTranslations.ui(
                                    "arabic_pure_notice",
                                    lang,
                                    "Arabic mode displays pure Arabic text without translation or transliteration.",
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppLanguage.entries.forEach { language ->
                            val selected = settings.selectedLanguage == language
                            Surface(
                                onClick = {
                                    onUpdateSettings { it.copy(selectedLanguage = language) }
                                    onShowMessage(
                                        if (language.hidesTranslationAndTransliteration) {
                                            DhikrTranslations.ui(
                                                "lang_set_arabic_msg",
                                                language,
                                                "Language set to Arabic (pure Arabic)",
                                            )
                                        } else {
                                            DhikrTranslations.uiFormat(
                                                "lang_set_fmt",
                                                language,
                                                "Language set to {0}",
                                                language.nativeName,
                                            )
                                        },
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.accent else Color(0x1EFFFFFF),
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 0.8.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                ),
                                modifier = Modifier.testTag("lang_chip_${language.code}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = language.nativeName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = if (selected) palette.onAccent else palette.primaryText,
                                        maxLines = 1,
                                    )
                                    if (language.nativeName != language.displayName) {
                                        Text(
                                            text = language.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) palette.onAccent.copy(alpha = 0.82f) else palette.mutedText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // HIJRI DATE CORRECTION (+/-)
        item {
            val correction = settings.hijriDateCorrectionDays.coerceIn(-3, 3)
            val previewInfo = remember(lang, correction) {
                IslamicLunarCalendar.currentMoonInfo(language = lang, correctionDays = correction)
            }
            val previewDate = remember(previewInfo, lang) { previewInfo.formattedDate(lang) }
            val offsetLabel = if (correction > 0) "+$correction" else "$correction"

            SectionHeader(
                DhikrTranslations.ui("hijri_corr_title", lang, "Hijri Date Adjustment"),
                Icons.Rounded.CalendarMonth,
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_hijri_correction_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            Text(
                                text = DhikrTranslations.ui("hijri_preview_label", lang, "Current Islamic Date"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                            )
                            Text(
                                text = previewDate,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                modifier = Modifier.testTag("hijri_corr_preview"),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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

                            Text(
                                text = offsetLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .widthIn(min = 36.dp)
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
                        TextButton(
                            onClick = { onUpdateSettings { it.copy(hijriDateCorrectionDays = 0) } },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("hijri_corr_reset"),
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

        // DISPLAY & READING TOGGLES + LIVE PREVIEW
        item {
            val isArabicOnly = lang.hidesTranslationAndTransliteration
            val previewTranslation = remember(lang) {
                DhikrTranslations.ui("preview_subhanallah", lang, "Glory be to Allah and all praise is due to Him.")
            }

            SectionHeader(DhikrTranslations.ui("display_section_title", lang, "Reading Display & Font Sizes"), Icons.Rounded.TextFields)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Live preview box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(androidx.compose.ui.graphics.Color(0x22FFFFFF))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (settings.showWordByWord) {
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
                                            if (!isArabicOnly) {
                                                if (settings.showTransliteration) {
                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                        Text(
                                                            text = tl,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontStyle = FontStyle.Italic,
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
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.secondaryText,
                                                        )
                                                    }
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
                }
            }
        }

        // APPEARANCE & COLOR THEME
        item {
            SectionHeader(DhikrTranslations.ui("theme_section_title", lang, "Theme & Colors"), Icons.Rounded.Palette)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DhikrTranslations.ui("bg_theme_title", lang, "Background theme"),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppearanceMode.entries.forEach { mode ->
                            val selected = settings.appearanceMode == mode
                            val modeLabel = DhikrTranslations.ui("mode_${mode.name.lowercase()}", lang, mode.label)
                            Button(
                                onClick = { onUpdateSettings { it.copy(appearanceMode = mode) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("appearance_mode_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) palette.accent else androidx.compose.ui.graphics.Color(0x28FFFFFF),
                                    contentColor = if (selected) palette.onAccent else palette.primaryText,
                                ),
                            ) {
                                AutoSizeText(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) palette.onAccent else palette.primaryText,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    Text(
                        text = DhikrTranslations.ui("theme_heading", lang, "Theme"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                    )
                    Text(
                        text = DhikrTranslations.ui("theme_sub", lang, "Choose a theme that matches your preference."),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 360.dp) 4 else 3
                        val rows = ColorTheme.entries.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowThemes ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowThemes.forEach { theme ->
                                        ThemePreviewCard(
                                            theme = theme,
                                            label = DhikrTranslations.ui("theme_${theme.name.lowercase()}", lang, theme.label),
                                            selected = settings.colorTheme == theme,
                                            onClick = { onUpdateSettings { it.copy(colorTheme = theme) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    // Open Custom Colors, Background & Fonts Studio
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCustomTheme)
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("settings_custom_theme_row"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DhikrTranslations.ui("custom_theme_row_title", lang, "Custom Colors & Backgrounds"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                            )
                            Text(
                                text = DhikrTranslations.ui("custom_theme_row_sub", lang, "Upload photos, container colors, opacity & fonts"),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.mutedText,
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    // Suggest a background theme via email
                    OutlinedButton(
                        onClick = {
                            val email = "oursadaqah.app@gmail.com"
                            val subject = DhikrTranslations.ui("suggest_theme_subject", lang, "Daily Dhikr — Background Theme Suggestion")
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$email")
                                putExtra(Intent.EXTRA_SUBJECT, subject)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(mailIntent, subject))
                            }.onFailure {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Daily Dhikr email", email))
                                onShowMessage(DhikrTranslations.ui("email_copied_msg", lang, "Email copied: oursadaqah.app@gmail.com"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("suggest_theme_email_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("suggest_theme_btn", lang, "Suggest a background theme"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }

        // HOME SCREEN WIDGETS SECTION
        item {
            SectionHeader(DhikrTranslations.ui("widgets_section_title", lang, "Home Screen Widgets"), Icons.Rounded.Widgets)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DhikrTranslations.ui("widget1_title", lang, "1. Dhikr Reminder Widget"),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                    )
                    Text(
                        text = DhikrTranslations.ui("widget1_desc", lang, "Shows the current Morning, Evening, or Bedtime session with live progress and one-tap launch."),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = context.getSystemService(AppWidgetManager::class.java)
                                val provider = ComponentName(context, DhikrReminderWidgetProvider::class.java)
                                if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(provider, null, null)
                                } else {
                                    onShowMessage(
                                        DhikrTranslations.ui(
                                            "widget_add_menu_msg",
                                            lang,
                                            "Add from your launcher's Widgets menu",
                                        ),
                                    )
                                }
                            } else {
                                onShowMessage(
                                    DhikrTranslations.ui(
                                        "widget_long_press_msg",
                                        lang,
                                        "Long-press your home screen to add widgets",
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("widget1_btn", lang, "Pin Dhikr Reminder Widget"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Text(
                        text = DhikrTranslations.ui("widget2_title", lang, "2. Custom Dua & Dhikr Widget"),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                    )
                    Text(
                        text = if (pinnedDhikrs.isEmpty()) {
                            DhikrTranslations.ui("widget2_pinned_none", lang, "Pinned: None selected yet")
                        } else {
                            DhikrTranslations.uiFormat(
                                "widget2_pinned_fmt",
                                lang,
                                "Pinned ({0}): {1}",
                                pinnedDhikrs.size,
                                pinnedDhikrs.joinToString(", ") { DhikrTranslations.titleFor(it.id, lang, it.title) },
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent,
                        maxLines = 2,
                    )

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
                                color = if (selected) palette.accent else androidx.compose.ui.graphics.Color(0x1CFFFFFF),
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.8.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                ),
                                modifier = Modifier.testTag("widget_rotation_${hrs}h"),
                            ) {
                                Text(
                                    text = if (hrs == 0) DhikrTranslations.ui("off_label", lang, "Off") else "${hrs}h",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.onAccent else palette.primaryText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showPinPicker = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent),
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            AutoSizeText(
                                text = DhikrTranslations.ui("choose_duas", lang, "Choose Duas"),
                                color = palette.primaryText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            )
                        }
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val mgr = context.getSystemService(AppWidgetManager::class.java)
                                    val provider = ComponentName(context, CustomDuaWidgetProvider::class.java)
                                    if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(provider, null, null)
                                    } else {
                                        onShowMessage(
                                            DhikrTranslations.ui(
                                                "widget_add_menu_msg",
                                                lang,
                                                "Add from your launcher's Widgets menu",
                                            ),
                                        )
                                    }
                                } else {
                                    onShowMessage(
                                        DhikrTranslations.ui(
                                            "widget_long_press_msg",
                                            lang,
                                            "Long-press your home screen to add widgets",
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("add_widget", lang, "Add Widget"),
                                color = palette.onAccent,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        // OPENDUA AUDIO OFFLINE LIBRARY & LICENCE ATTRIBUTION
        item {
            OpenDuaSettingsSection(
                state = state,
                cachedAudioKeys = cachedAudioKeys,
                cacheSizeBytes = cacheSizeBytes,
                collectionDownloadState = collectionDownloadState,
                onDownloadCollection = onDownloadAudioCollection,
                onCancelDownload = onCancelAudioCollectionDownload,
                onRemoveCollection = onRemoveAudioCollection,
                onClearAllCache = onClearAllAudioCache,
            )
        }

        // APP UPDATES SECTION (GitHub Releases)
        item {
            AppUpdatesSettingsSection(
                updateState = updateState,
                lang = lang,
                onCheckForUpdates = onCheckForUpdates,
                onShowUpdateDialog = onShowUpdateDialog,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate,
            )
        }

        // ABOUT & LEGAL SECTION
        item {
            SectionHeader(DhikrTranslations.ui("about_legal_section", lang, "About & Legal"), Icons.Rounded.Info)
            Spacer(Modifier.height(8.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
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
                            Text(
                                text = DhikrTranslations.ui("about_row_title", lang, "About Daily Dhikr"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                            )
                            Text(
                                text = DhikrTranslations.ui("about_row_sub", lang, "100% free · Questions, mistakes & suggestions"),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.mutedText,
                        )
                    }

                    HorizontalDivider(
                        color = palette.divider,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLegal)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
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
                            Text(
                                text = DhikrTranslations.ui("legal_row_title", lang, "Legal, Sources & Privacy"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                            )
                            Text(
                                text = DhikrTranslations.ui("legal_row_sub", lang, "Zero data collection, licences & audio credits"),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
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
        }
    }

    if (showPinPicker) {
        val draftIds = remember(showPinPicker, settings.pinnedWidgetDhikrIds) {
            mutableStateListOf<String>().apply { addAll(settings.pinnedWidgetDhikrIds) }
        }
        var showAll by remember(showPinPicker) { mutableStateOf(widgetCandidates.isEmpty()) }
        val listToDisplay = remember(showAll, widgetCandidates) {
            if (showAll) (widgetCandidates + BuiltInDhikrs.all).distinctBy { it.id } else widgetCandidates
        }

        AlertDialog(
            onDismissRequest = { showPinPicker = false },
            containerColor = palette.cardBgElevated,
            title = {
                Text(
                    text = DhikrTranslations.uiFormat("pin_picker_title", lang, "Pin Duas to Widget ({0})", draftIds.size),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { showAll = false },
                            shape = RoundedCornerShape(50),
                            color = if (!showAll) palette.accent else palette.cardBg,
                            border = BorderStroke(1.dp, if (!showAll) palette.accent else palette.cardBorder),
                        ) {
                            Text(
                                text = DhikrTranslations.uiFormat("saved_tab", lang, "Saved ({0})", widgetCandidates.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!showAll) palette.onAccent else palette.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                        Surface(
                            onClick = { showAll = true },
                            shape = RoundedCornerShape(50),
                            color = if (showAll) palette.accent else palette.cardBg,
                            border = BorderStroke(1.dp, if (showAll) palette.accent else palette.cardBorder),
                        ) {
                            Text(
                                text = DhikrTranslations.ui("all_dhikrs_tab", lang, "All Dhikrs"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showAll) palette.onAccent else palette.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }

                    if (listToDisplay.isEmpty()) {
                        Text(
                            text = DhikrTranslations.ui("bookmarks_empty_body", lang, "Bookmark any dhikr or create a custom dua first, or switch to All Dhikrs."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listToDisplay.forEach { cand ->
                                val checked = draftIds.contains(cand.id)
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    borderColor = if (checked) palette.accent else palette.cardBorder,
                                    onClick = {
                                        if (checked) draftIds.remove(cand.id)
                                        else draftIds.add(cand.id)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = {
                                                if (checked) draftIds.remove(cand.id)
                                                else draftIds.add(cand.id)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = palette.accent,
                                                checkmarkColor = palette.onAccent,
                                                uncheckedColor = palette.secondaryText,
                                            ),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = DhikrTranslations.titleFor(cand.id, lang, cand.title),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = if (cand.isCustom) {
                                                    DhikrTranslations.ui("custom_badge", lang, "Custom")
                                                } else {
                                                    DhikrTranslations.ui("cat_${cand.category.id}", lang, cand.category.shortTitle)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPinnedWidgetDhikrs(draftIds.toList())
                        showPinPicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text(DhikrTranslations.uiFormat("save_btn_fmt", lang, "Save ({0})", draftIds.size))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinPicker = false }) {
                    Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val palette = LocalDhikrPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.primaryText,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    dimmed: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val contentAlpha = if (dimmed) 0.45f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText.copy(alpha = contentAlpha))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.mutedText.copy(alpha = contentAlpha))
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = !dimmed,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                disabledUncheckedThumbColor = palette.mutedText.copy(alpha = 0.5f),
                disabledUncheckedTrackColor = Color(0x20FFFFFF),
            ),
        )
    }
}

@Composable
private fun ReminderTimeRow(
    label: String,
    enabled: Boolean,
    toggleChecked: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) palette.primaryText else palette.mutedText,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onPickTime)
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(
                    text = TimeSchedule.formatTime12Hour(hour, minute),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                )
            }
        }
        Switch(
            checked = toggleChecked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
            ),
        )
    }
}

@Composable
private fun FontSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
            Text("${value.toInt()} sp", style = MaterialTheme.typography.labelLarge, color = palette.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
            ),
        )
    }
}

@Composable
private fun ThemePreviewCard(
    theme: ColorTheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val dayTint = if (theme == ColorTheme.DEFAULT) Color(0xFF86B889) else Color(theme.swatchHex)
    val nightTint = if (theme == ColorTheme.DEFAULT) Color(0xFF7B7CF5) else Color(theme.swatchHex)
    val badgeColor = if (theme == ColorTheme.DEFAULT) Color(0xFF86B889) else Color(theme.swatchHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) badgeColor.copy(alpha = 0.22f) else Color(0x8012151C),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) badgeColor else Color(0x38FFFFFF),
        ),
        modifier = modifier.testTag("color_theme_${theme.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left half: Day mountain background with theme color tint
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_day),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(dayTint.copy(alpha = if (theme == ColorTheme.DEFAULT) 0.26f else 0.42f)),
                        )
                    }
                    // Subtle split divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.45f)),
                    )
                    // Right half: Night moonlit mountain background with theme color tint
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_night),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(nightTint.copy(alpha = if (theme == ColorTheme.DEFAULT) 0.28f else 0.46f)),
                        )
                    }
                }

                // Selected checkmark badge in top-right corner matching reference screenshot
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${theme.label} selected",
                            tint = Color(0xFF0E1420),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                ),
                color = if (selected) badgeColor else palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
