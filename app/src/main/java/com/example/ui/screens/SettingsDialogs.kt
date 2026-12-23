package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.text.format.DateFormat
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.IslamicLunarCalendar
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.CollectionDownloadState
import com.example.data.translations.DhikrTranslations
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val is24Hour = DateFormat.is24HourFormat(context)
    var canScheduleExact by remember(context) {
        mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = ReminderScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.notificationsEnabled && !canScheduleExact) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accent.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_exact_alarm_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui("exact_alarm_title", lang, "Exact reminder timing"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                    )
                    Text(
                        text = DhikrTranslations.ui(
                            "exact_alarm_sub",
                            lang,
                            "Allow Alarms & reminders so notifications arrive at the exact minute you choose.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )
                    OutlinedButton(
                        onClick = { ReminderScheduler.openExactAlarmSettings(context) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_exact_alarm_button"),
                    ) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("exact_alarm_allow_btn", lang, "Allow exact timing"),
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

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
                    is24Hour,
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
                    is24Hour,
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
                    is24Hour,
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
                    color = palette.subtleChipBg,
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
                    color = palette.subtleChipBg,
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
                .background(palette.subtleChipBg)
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
                .background(palette.subtleChipBg)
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
                    text = DhikrTranslations.ui("legal_row_sub", lang, "Zero data collection, app licence (ISL-C 1.2) & credits"),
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
