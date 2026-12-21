package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.theme.LocalDhikrPalette
import com.example.update.GitHubReleaseInfo
import com.example.update.UpdateStatus
import com.example.update.UpdateUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun UpdateAvailableDialog(
    updateState: UpdateUiState,
    lang: AppLanguage,
    onDownload: (GitHubReleaseInfo) -> Unit,
    onInstall: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismissLater: () -> Unit,
) {
    if (!updateState.showUpdateDialog) return

    val status = updateState.status
    val release = when (status) {
        is UpdateStatus.UpdateAvailable -> status.release
        is UpdateStatus.Downloading -> status.release
        is UpdateStatus.ReadyToInstall -> status.release
        else -> null
    } ?: return

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    Dialog(
        onDismissRequest = {
            if (status !is UpdateStatus.Downloading) onDismissLater()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("update_available_dialog"),
            shape = RoundedCornerShape(26.dp),
            containerColor = palette.cardBgElevated.copy(alpha = 0.98f),
            borderColor = palette.accent.copy(alpha = 0.6f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header with badge icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when (status) {
                                is UpdateStatus.ReadyToInstall -> Icons.Rounded.InstallMobile
                                is UpdateStatus.Downloading -> Icons.Rounded.CloudDownload
                                else -> Icons.Rounded.SystemUpdate
                            },
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AutoSizeText(
                            text = when (status) {
                                is UpdateStatus.ReadyToInstall ->
                                    DhikrTranslations.ui("update_ready_title", lang, "Update Ready to Install")
                                is UpdateStatus.Downloading ->
                                    DhikrTranslations.ui("update_downloading_title", lang, "Downloading Update")
                                else ->
                                    DhikrTranslations.ui("update_available_title", lang, "Update Available")
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            maxLines = 2,
                            minFontSize = 12.sp,
                        )
                        if (release.releaseTitle.isNotBlank()) {
                            AutoSizeText(
                                text = release.releaseTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText,
                                maxLines = 1,
                                minFontSize = 9.sp,
                            )
                        }
                    }
                }

                // Current -> New version pill
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("update_current_label", lang, "Installed"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                                maxLines = 1,
                                minFontSize = 8.sp,
                            )
                            AutoSizeText(
                                text = "v${updateState.currentVersion}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.secondaryText,
                                maxLines = 1,
                                minFontSize = 10.sp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("update_new_label", lang, "New Version"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 8.sp,
                            )
                            AutoSizeText(
                                text = "v${release.versionName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 1,
                                minFontSize = 10.sp,
                            )
                        }
                    }
                }

                // Release notes
                if (release.releaseNotes.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = DhikrTranslations.ui("update_release_notes", lang, "What's New"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp, max = 180.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.subtleChipBg,
                            border = BorderStroke(0.75.dp, palette.cardBorder),
                        ) {
                            Text(
                                text = release.releaseNotes,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = palette.secondaryText,
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                            )
                        }
                    }
                }

                // Asset info / size when available
                if (status is UpdateStatus.UpdateAvailable && release.apkAssetName != null) {
                    val sizeText = if (release.apkSizeBytes > 0L) {
                        " · ${OpenDuaAudioRepository.formatBytes(release.apkSizeBytes)}"
                    } else ""
                    Text(
                        text = "${release.apkAssetName}$sizeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                    )
                }

                // Missing APK asset warning
                if (status is UpdateStatus.UpdateAvailable && release.apkDownloadUrl.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x28FFB74D),
                        border = BorderStroke(1.dp, Color(0x66FFB74D)),
                    ) {
                        Text(
                            text = DhikrTranslations.ui(
                                "update_no_apk_msg",
                                lang,
                                "This GitHub release does not have an .apk file attached yet. You can open the release page to inspect it.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primaryText,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Downloading progress
                if (status is UpdateStatus.Downloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AutoSizeText(
                                text = if (status.totalBytes > 0L) {
                                    "${OpenDuaAudioRepository.formatBytes(status.bytesDownloaded)} / ${OpenDuaAudioRepository.formatBytes(status.totalBytes)}"
                                } else {
                                    DhikrTranslations.ui("update_downloading_sub", lang, "Downloading APK…")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText,
                                maxLines = 1,
                                minFontSize = 8.5.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoSizeText(
                                text = "${status.progressPercent}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 9.sp,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (status.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = palette.accent,
                            trackColor = palette.trackColor,
                        )
                    }
                }

                // Permission required hint before launching installer
                if (status is UpdateStatus.ReadyToInstall && status.waitingForInstallPermission) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = DhikrTranslations.ui(
                                    "update_perm_hint",
                                    lang,
                                    "Allow Daily Dhikr to install unknown apps in Android Settings, then return here to finish installing.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.primaryText,
                            )
                        }
                    }
                }

                // Action buttons with AutoSizeText so full labels always fit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (status) {
                        is UpdateStatus.Downloading -> {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("update_cancel_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("cancel_btn", lang, "Cancel"),
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }

                        is UpdateStatus.ReadyToInstall -> {
                            OutlinedButton(
                                onClick = onDismissLater,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_later_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("update_later_btn", lang, "Later"),
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Button(
                                onClick = {
                                    if (status.waitingForInstallPermission) onOpenInstallPermission()
                                    else onInstall()
                                },
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(48.dp)
                                    .testTag("update_install_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                AutoSizeText(
                                    text = if (status.waitingForInstallPermission) {
                                        DhikrTranslations.ui("update_allow_install_btn", lang, "Open Settings")
                                    } else {
                                        DhikrTranslations.ui("update_install_btn", lang, "Install Update")
                                    },
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        else -> {
                            OutlinedButton(
                                onClick = onDismissLater,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_later_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("update_later_btn", lang, "Later"),
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Button(
                                onClick = {
                                    if (!release.apkDownloadUrl.isNullOrBlank()) {
                                        onDownload(release)
                                    } else {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl)),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(48.dp)
                                    .testTag("update_download_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                AutoSizeText(
                                    text = if (!release.apkDownloadUrl.isNullOrBlank()) {
                                        DhikrTranslations.ui("update_download_btn", lang, "Download Update")
                                    } else {
                                        DhikrTranslations.ui("update_view_release_btn", lang, "View Release")
                                    },
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
fun AppUpdatesSettingsSection(
    updateState: UpdateUiState,
    lang: AppLanguage,
    onCheckForUpdates: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit,
    onInstallUpdate: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val status = updateState.status

    val formattedLastCheck = remember(updateState.lastCheckEpochMs) {
        if (updateState.lastCheckEpochMs <= 0L) null
        else DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(updateState.lastCheckEpochMs))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            AutoSizeText(
                text = DhikrTranslations.ui("updates_section_title", lang, "App Updates"),
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                maxLines = 1,
                minFontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_updates_card"),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("update_installed_version", lang, "Installed Version"),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 11.sp,
                        )
                        AutoSizeText(
                            text = "Daily Dhikr v${updateState.currentVersion} (${updateState.currentVersionCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            maxLines = 1,
                            minFontSize = 9.sp,
                        )
                    }

                    when (status) {
                        is UpdateStatus.UpToDate -> {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.accent.copy(alpha = 0.18f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    AutoSizeText(
                                        text = DhikrTranslations.ui("update_status_current", lang, "Up to date"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accent,
                                    )
                                }
                            }
                        }

                        is UpdateStatus.UpdateAvailable, is UpdateStatus.ReadyToInstall -> {
                            val nextVer = when (status) {
                                is UpdateStatus.UpdateAvailable -> status.release.versionName
                                is UpdateStatus.ReadyToInstall -> status.release.versionName
                                else -> ""
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.accent,
                            ) {
                                AutoSizeText(
                                    text = "v$nextVer",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        else -> Unit
                    }
                }

                // Availability / last check summary
                val statusText = when (status) {
                    is UpdateStatus.Checking ->
                        DhikrTranslations.ui("update_checking_msg", lang, "Checking GitHub Releases…")
                    is UpdateStatus.UpToDate ->
                        DhikrTranslations.uiFormat(
                            "update_uptodate_msg",
                            lang,
                            "You are on the latest version (v{0}).",
                            status.currentVersion,
                        )
                    is UpdateStatus.UpdateAvailable ->
                        DhikrTranslations.uiFormat(
                            "update_found_msg",
                            lang,
                            "Version {0} is available to download.",
                            status.release.versionName,
                        )
                    is UpdateStatus.Downloading ->
                        DhikrTranslations.uiFormat(
                            "update_downloading_pct",
                            lang,
                            "Downloading v{0} ({1}%)…",
                            status.release.versionName,
                            status.progressPercent,
                        )
                    is UpdateStatus.ReadyToInstall ->
                        DhikrTranslations.uiFormat(
                            "update_ready_msg",
                            lang,
                            "Update v{0} downloaded and ready to install.",
                            status.release.versionName,
                        )
                    is UpdateStatus.Error ->
                        localizeUpdateError(status.message, status.isNetworkError, lang)
                    is UpdateStatus.Idle -> updateState.lastCheckSummary?.let {
                        localizeUpdateSummary(it, lang)
                    } ?: DhikrTranslations.ui(
                        "update_auto_hint",
                        lang,
                        "Checks GitHub Releases automatically once every 24 hours.",
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (status is UpdateStatus.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent,
                        )
                    } else if (status is UpdateStatus.Error) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = palette.errorIcon,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status is UpdateStatus.Error) palette.errorText else palette.mutedText,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (status is UpdateStatus.Downloading) {
                    LinearProgressIndicator(
                        progress = { (status.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = palette.accent,
                        trackColor = palette.trackColor,
                    )
                }

                if (formattedLastCheck != null) {
                    Text(
                        text = DhikrTranslations.uiFormat(
                            "update_last_checked_fmt",
                            lang,
                            "Last checked: {0}",
                            formattedLastCheck,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                    )
                }

                HorizontalDivider(color = palette.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = status !is UpdateStatus.Checking && status !is UpdateStatus.Downloading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_check_updates_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("check_for_updates_btn", lang, "Check for updates"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }

                    when (status) {
                        is UpdateStatus.UpdateAvailable -> {
                            Button(
                                onClick = {
                                    if (!status.release.apkDownloadUrl.isNullOrBlank()) {
                                        onShowUpdateDialog()
                                    } else {
                                        onShowUpdateDialog()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_view_update_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("update_download_btn", lang, "Download Update"),
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        is UpdateStatus.ReadyToInstall -> {
                            Button(
                                onClick = onInstallUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_install_update_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("update_install_btn", lang, "Install Update"),
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

internal fun localizeUpdateSummary(raw: String, lang: AppLanguage): String {
    val availableRegex = Regex("""^Version\s+(.+?)\s+is available\.$""")
    availableRegex.matchEntire(raw)?.groupValues?.getOrNull(1)?.let { ver ->
        return DhikrTranslations.uiFormat("update_summary_available", lang, "Version {0} is available.", ver)
    }
    val currentRegex = Regex("""^Up to date\s+\(v(.+?)\)\.$""")
    currentRegex.matchEntire(raw)?.groupValues?.getOrNull(1)?.let { ver ->
        return DhikrTranslations.uiFormat("update_summary_current", lang, "Up to date (v{0}).", ver)
    }
    val noReleasesRegex = Regex("""^No published releases found yet\s+\(current:\s*v(.+?)\)\.$""")
    noReleasesRegex.matchEntire(raw)?.groupValues?.getOrNull(1)?.let { ver ->
        return DhikrTranslations.uiFormat(
            "update_no_releases_msg",
            lang,
            "No published releases found yet (current: v{0}).",
            ver,
        )
    }
    return raw
}

internal fun localizeUpdateError(raw: String, isNetworkError: Boolean, lang: AppLanguage): String {
    if (raw.startsWith("Unable to check for updates")) {
        return DhikrTranslations.ui(
            "update_check_network_err",
            lang,
            "Unable to check for updates. Please check your internet connection.",
        )
    }
    if (raw.startsWith("GitHub rate limit reached")) {
        return DhikrTranslations.ui(
            "update_rate_limit_err",
            lang,
            "GitHub rate limit reached. Please try again later.",
        )
    }
    Regex("""^GitHub is temporarily unavailable \(HTTP (\d+)\)\.$""").matchEntire(raw)
        ?.groupValues?.getOrNull(1)?.let { code ->
            return DhikrTranslations.uiFormat(
                "update_server_err",
                lang,
                "GitHub is temporarily unavailable (HTTP {0}).",
                code,
            )
        }
    Regex("""^Update check failed \(HTTP (\d+)\)\.$""").matchEntire(raw)
        ?.groupValues?.getOrNull(1)?.let { code ->
            return DhikrTranslations.uiFormat(
                "update_http_err",
                lang,
                "Update check failed (HTTP {0}).",
                code,
            )
        }
    if (raw.startsWith("Received an empty response from GitHub")) {
        return DhikrTranslations.ui(
            "update_empty_response_err",
            lang,
            "Received an empty response from GitHub.",
        )
    }
    if (raw.startsWith("Downloaded APK file could not be found")) {
        return DhikrTranslations.ui(
            "update_apk_missing_msg",
            lang,
            "Downloaded APK file could not be found. Please download again.",
        )
    }
    if (isNetworkError && raw.contains("internet", ignoreCase = true)) {
        return DhikrTranslations.ui(
            "update_check_network_err",
            lang,
            "Unable to check for updates. Please check your internet connection.",
        )
    }
    return raw
}

