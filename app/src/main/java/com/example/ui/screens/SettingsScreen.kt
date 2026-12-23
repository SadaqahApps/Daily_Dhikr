package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicLunarCalendar
import com.example.data.TimeSchedule
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.ColorTheme
import com.example.data.model.DhikrCategory
import com.example.data.opendua.CollectionDownloadState
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.theme.accentForTheme
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState
import com.example.update.GitHubReleaseInfo
import com.example.update.UpdateStatus
import com.example.update.UpdateUiState

private enum class ActiveSettingsPopup {
    NOTIFICATIONS,
    HIJRI_DATE,
    READING_DISPLAY,
    WIDGETS,
    OPENDUA,
    UPDATES,
    ABOUT_LEGAL,
}

@Composable
fun SettingsScreen(
    state: MainUiState,
    cachedAudioKeys: Set<String> = emptySet(),
    cacheSizeBytes: Long = 0L,
    collectionDownloadState: CollectionDownloadState? = null,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onSetBookmarkedWidgetDhikrs: (List<String>) -> Unit,
    onSetWidgetRotationHours: (Int) -> Unit,
    onOpenManageDhikr: () -> Unit,
    onOpenLanguageSettings: () -> Unit = {},
    onOpenThemeSettings: () -> Unit = {},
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
    onReplayGuidedTour: () -> Unit = {},
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val settings = state.settings
    val lang = settings.selectedLanguage
    var activePopup by remember { mutableStateOf<ActiveSettingsPopup?>(null) }
    var showBookmarkPicker by remember { mutableStateOf(false) }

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

    val bookmarkedDhikrs = state.bookmarkedDhikrs()
    val widgetCandidates = remember(state.bookmarkIds, state.customDhikrs, state.settings.morningTahlilTargetCount) {
        (bookmarkedDhikrs + state.customDhikrs).distinctBy { it.id }
    }

    val correction = settings.hijriDateCorrectionDays.coerceIn(-3, 3)
    val hijriPreview = remember(lang, correction) {
        IslamicLunarCalendar.currentMoonInfo(language = lang, correctionDays = correction).formattedDate(lang)
    }
    val hasUpdateBadge = updateState.status is UpdateStatus.UpdateAvailable ||
        updateState.status is UpdateStatus.ReadyToInstall

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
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
                AutoSizeText(
                    text = DhikrTranslations.ui("settings", lang, "Settings"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Manage Daily Dhikr Lists
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.Tune,
                title = DhikrTranslations.ui("manage_daily_title", lang, "Manage Daily Dhikr Lists"),
                subtitle = DhikrTranslations.ui("manage_daily_subtitle", lang, "Reorder, toggle items, swipe/scroll mode & custom dhikrs"),
                testTag = "settings_manage_dhikr_card",
                cardModifier = Modifier.tourTarget(GuidedTourTargetId.SETTINGS_MANAGE_DHIKR),
                onClick = onOpenManageDhikr,
            )
        }

        // Language & Translations (Full Window)
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.Translate,
                title = DhikrTranslations.ui("lang_section_title", lang, "Language & Translations"),
                subtitle = "${lang.nativeName} · ${lang.displayName}",
                testTag = "settings_language_card",
                onClick = onOpenLanguageSettings,
            )
        }

        // Theme & Colors (Full Window)
        item {
            val modeLabel = DhikrTranslations.ui("mode_${settings.appearanceMode.name.lowercase()}", lang, settings.appearanceMode.label)
            val themeLabel = DhikrTranslations.ui("theme_${settings.colorTheme.name.lowercase()}", lang, settings.colorTheme.label)
            SettingsMenuCard(
                icon = Icons.Rounded.Palette,
                title = DhikrTranslations.ui("theme_section_title", lang, "Theme & Colors"),
                subtitle = "$modeLabel · $themeLabel",
                testTag = "settings_theme_card",
                onClick = onOpenThemeSettings,
            )
        }

        // Reading Display & Font Sizes (Pop-up)
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.TextFields,
                title = DhikrTranslations.ui("display_section_title", lang, "Reading Display & Font Sizes"),
                subtitle = "${settings.arabicFontSizeSp.toInt()}sp / ${settings.translationFontSizeSp.toInt()}sp / ${settings.wbwFontSizeSp.toInt()}sp",
                testTag = "settings_display_card",
                onClick = { activePopup = ActiveSettingsPopup.READING_DISPLAY },
            )
        }

        // Notifications (Pop-up)
        item {
            val notifSummary = if (settings.notificationsEnabled) {
                DhikrTranslations.ui("settings_on_label", lang, "On")
            } else {
                DhikrTranslations.ui("off_label", lang, "Off")
            }
            SettingsMenuCard(
                icon = Icons.Rounded.NotificationsActive,
                title = DhikrTranslations.ui("notifications", lang, "Notifications"),
                subtitle = "${DhikrTranslations.ui("enable_reminders_sub", lang, "Morning, Evening & Bedtime")} · $notifSummary",
                testTag = "settings_notifications_card",
                onClick = { activePopup = ActiveSettingsPopup.NOTIFICATIONS },
            )
        }

        // Hijri Date Adjustment (Pop-up)
        item {
            val offsetLabel = if (correction > 0) "+$correction" else "$correction"
            SettingsMenuCard(
                icon = Icons.Rounded.CalendarMonth,
                title = DhikrTranslations.ui("hijri_corr_title", lang, "Hijri Date Adjustment"),
                subtitle = "$hijriPreview ($offsetLabel)",
                testTag = "settings_hijri_correction_card",
                onClick = { activePopup = ActiveSettingsPopup.HIJRI_DATE },
            )
        }

        // Home Screen Widgets (Pop-up)
        item {
            val widgetSub = if (bookmarkedDhikrs.isEmpty()) {
                DhikrTranslations.ui("widget_guide_short", lang, "Native widget sizes & setup instructions")
            } else {
                DhikrTranslations.uiFormat(
                    "widget2_bookmarked_fmt",
                    lang,
                    "Bookmarked ({0}): {1}",
                    bookmarkedDhikrs.size,
                    bookmarkedDhikrs.joinToString(", ") { DhikrTranslations.titleFor(it.id, lang, it.title) },
                )
            }
            SettingsMenuCard(
                icon = Icons.Rounded.Widgets,
                title = DhikrTranslations.ui("widgets_section_title", lang, "Home Screen Widgets"),
                subtitle = widgetSub,
                testTag = "settings_widgets_card",
                onClick = { activePopup = ActiveSettingsPopup.WIDGETS },
            )
        }

        // OpenDua Audio & Offline Cache (Pop-up)
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.GraphicEq,
                title = DhikrTranslations.ui("opendua_section_title", lang, "OpenDua Audio & Offline Cache"),
                subtitle = DhikrTranslations.uiFormat(
                    "offline_cache_short_fmt",
                    lang,
                    "{0} cached",
                    OpenDuaAudioRepository.formatBytes(cacheSizeBytes),
                ),
                testTag = "settings_opendua_audio_card",
                onClick = { activePopup = ActiveSettingsPopup.OPENDUA },
            )
        }

        // Replay Guided Tour
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.TouchApp,
                title = DhikrTranslations.ui("tour_replay_title", lang, stringResource(R.string.tour_replay_title)),
                subtitle = DhikrTranslations.ui(
                    "tour_replay_subtitle",
                    lang,
                    stringResource(R.string.tour_replay_subtitle),
                ),
                testTag = "settings_replay_tour_card",
                onClick = onReplayGuidedTour,
            )
        }

        // App Updates (Pop-up)
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.SystemUpdate,
                title = DhikrTranslations.ui("updates_section_title", lang, "App Updates"),
                subtitle = "Daily Dhikr v${updateState.currentVersion}",
                badgeText = if (hasUpdateBadge) DhikrTranslations.ui("update_badge_new", lang, "New") else null,
                testTag = "settings_updates_card",
                onClick = { activePopup = ActiveSettingsPopup.UPDATES },
            )
        }

        // About & Legal (Pop-up)
        item {
            SettingsMenuCard(
                icon = Icons.Rounded.Info,
                title = DhikrTranslations.ui("about_legal_section", lang, "About & Legal"),
                subtitle = DhikrTranslations.ui("about_row_sub", lang, "100% free · Privacy, licences & contact"),
                testTag = "settings_about_legal_card",
                onClick = { activePopup = ActiveSettingsPopup.ABOUT_LEGAL },
            )
        }
    }

    when (activePopup) {
        ActiveSettingsPopup.NOTIFICATIONS -> NotificationsPopupDialog(
            settings = settings,
            lang = lang,
            onUpdateSettings = onUpdateSettings,
            onRequestNotificationPermission = {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onSendTestNotification = onSendTestNotification,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.HIJRI_DATE -> HijriDatePopupDialog(
            settings = settings,
            lang = lang,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.READING_DISPLAY -> ReadingDisplayPopupDialog(
            settings = settings,
            lang = lang,
            onUpdateSettings = onUpdateSettings,
            onShowMessage = onShowMessage,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.WIDGETS -> WidgetsGuidePopupDialog(
            settings = settings,
            bookmarkedDhikrs = bookmarkedDhikrs,
            lang = lang,
            onOpenBookmarkPicker = { showBookmarkPicker = true },
            onSetWidgetRotationHours = onSetWidgetRotationHours,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.OPENDUA -> OpenDuaPopupDialog(
            state = state,
            cachedAudioKeys = cachedAudioKeys,
            cacheSizeBytes = cacheSizeBytes,
            collectionDownloadState = collectionDownloadState,
            onDownloadCollection = onDownloadAudioCollection,
            onCancelDownload = onCancelAudioCollectionDownload,
            onRemoveCollection = onRemoveAudioCollection,
            onClearAllCache = onClearAllAudioCache,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.UPDATES -> AppUpdatesPopupDialog(
            updateState = updateState,
            lang = lang,
            onCheckForUpdates = onCheckForUpdates,
            onShowUpdateDialog = {
                activePopup = null
                onShowUpdateDialog()
            },
            onDownloadUpdate = onDownloadUpdate,
            onInstallUpdate = onInstallUpdate,
            onDismiss = { activePopup = null },
        )

        ActiveSettingsPopup.ABOUT_LEGAL -> AboutLegalPopupDialog(
            lang = lang,
            onOpenAbout = onOpenAbout,
            onOpenLegal = onOpenLegal,
            onDismiss = { activePopup = null },
        )

        null -> Unit
    }

    if (showBookmarkPicker) {
        val draftIds = remember(showBookmarkPicker, state.bookmarkIds) {
            mutableStateListOf<String>().apply { addAll(bookmarkedDhikrs.map { it.id }) }
        }
        var showAll by remember(showBookmarkPicker) { mutableStateOf(widgetCandidates.isEmpty()) }
        val listToDisplay = remember(showAll, widgetCandidates) {
            if (showAll) (widgetCandidates + BuiltInDhikrs.all).distinctBy { it.id } else widgetCandidates
        }

        AlertDialog(
            onDismissRequest = { showBookmarkPicker = false },
            containerColor = palette.cardBgElevated,
            title = {
                AutoSizeText(
                    text = DhikrTranslations.uiFormat("bookmark_picker_title", lang, "Bookmark Duas for Widget ({0})", draftIds.size),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 14.sp,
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
                            AutoSizeText(
                                text = DhikrTranslations.uiFormat("saved_tab", lang, "Saved ({0})", widgetCandidates.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!showAll) palette.onAccent else palette.primaryText,
                                maxLines = 1,
                                minFontSize = 8.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                        Surface(
                            onClick = { showAll = true },
                            shape = RoundedCornerShape(50),
                            color = if (showAll) palette.accent else palette.cardBg,
                            border = BorderStroke(1.dp, if (showAll) palette.accent else palette.cardBorder),
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("all_dhikrs_tab", lang, "All Dhikrs"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showAll) palette.onAccent else palette.primaryText,
                                maxLines = 1,
                                minFontSize = 8.5.sp,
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
                                                text = categoryLabelForDhikr(cand, lang),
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
                        onSetBookmarkedWidgetDhikrs(draftIds.toList())
                        showBookmarkPicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat("save_btn_fmt", lang, "Save ({0})", draftIds.size),
                        color = palette.onAccent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkPicker = false }) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("cancel_btn", lang, "Cancel"),
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingsMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    badgeText: String? = null,
    cardModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    GlassCard(
        modifier = cardModifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 11.sp,
                )
                AutoSizeText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 2,
                    minFontSize = 9.sp,
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.accent,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.onAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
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
internal fun SettingSwitchRow(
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
            AutoSizeText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText.copy(alpha = contentAlpha),
                maxLines = 2,
                minFontSize = 11.sp,
            )
            AutoSizeText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText.copy(alpha = contentAlpha),
                maxLines = 2,
                minFontSize = 9.sp,
            )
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
                disabledUncheckedTrackColor = palette.subtleChipBg,
            ),
        )
    }
}

@Composable
internal fun ReminderTimeRow(
    label: String,
    enabled: Boolean,
    toggleChecked: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AutoSizeText(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) palette.primaryText else palette.mutedText,
                maxLines = 2,
                minFontSize = 11.sp,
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
                AutoSizeText(
                    text = TimeSchedule.formatTime(hour, minute, is24Hour),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                    maxLines = 1,
                    minFontSize = 9.sp,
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
internal fun FontSliderRow(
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AutoSizeText(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryText,
                maxLines = 1,
                minFontSize = 10.sp,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            AutoSizeText(
                text = "${value.toInt()} sp",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                maxLines = 1,
                minFontSize = 9.sp,
            )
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
internal fun ThemePreviewCard(
    theme: ColorTheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val dayTint = accentForTheme(theme, isDay = true)
    val nightTint = accentForTheme(theme, isDay = false)
    val badgeColor = if (palette.isLightContainer) dayTint else nightTint

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) badgeColor.copy(alpha = if (palette.isLightContainer) 0.16f else 0.22f) else palette.cardBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) badgeColor else palette.cardBorder,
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
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.45f)),
                    )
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
                            tint = if (badgeColor.luminance() > 0.45f) Color(0xFF0E1420) else Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            AutoSizeText(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                ),
                color = if (selected) palette.primaryText else palette.secondaryText,
                maxLines = 1,
                minFontSize = 7.5.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
