package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.opendua.CollectionDownloadState
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.opendua.OpenDuaConstants
import com.example.data.opendua.OpenDuaMapping
import com.example.data.translations.DhikrTranslations
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

@Composable
fun OpenDuaSettingsSection(
    state: MainUiState,
    cachedAudioKeys: Set<String>,
    cacheSizeBytes: Long,
    collectionDownloadState: CollectionDownloadState?,
    onDownloadCollection: (DhikrCategory) -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveCollection: (DhikrCategory) -> Unit,
    onClearAllCache: () -> Unit,
    lang: AppLanguage = state.settings.selectedLanguage,
) {
    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Offline Downloads Card
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
                AutoSizeText(
                    text = DhikrTranslations.ui("opendua_section_title", lang, "OpenDua Audio & Offline Cache"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 12.sp,
                )
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_opendua_audio_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("offline_library_title", lang, "Offline Audio Library"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                maxLines = 1,
                                minFontSize = 11.sp,
                            )
                            AutoSizeText(
                                text = DhikrTranslations.uiFormat(
                                    "offline_library_sub",
                                    lang,
                                    "Download only the collections you want for offline listening ({0} cached).",
                                    OpenDuaAudioRepository.formatBytes(cacheSizeBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                maxLines = 3,
                                minFontSize = 9.sp,
                            )
                        }
                    }

                    // Concise note explaining default 1× playback & expand arrow controls
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accent.copy(alpha = 0.12f),
                        border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp).padding(top = 1.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui(
                                        "audio_playback_help_title",
                                        lang,
                                        "Playback & Repeat Controls",
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 9.5.sp,
                                )
                                Text(
                                    text = DhikrTranslations.ui(
                                        "audio_playback_help_body",
                                        lang,
                                        "Recordings play 1× by default. While playing, tap the expand arrow (^) on the bottom audio bar to adjust speed, repeat to the full count (10×, 33×, or 100×), set a sleep timer, or count listening toward your streak.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }

                    // Active collection download progress bar
                    if (collectionDownloadState != null) {
                        val progress = if (collectionDownloadState.total > 0) {
                            collectionDownloadState.completed.toFloat() / collectionDownloadState.total.toFloat()
                        } else 0f
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val downloadingCat = DhikrTranslations.ui(
                                            "cat_${collectionDownloadState.category.id}",
                                            lang,
                                            collectionDownloadState.category.shortTitle,
                                        )
                                        AutoSizeText(
                                            text = DhikrTranslations.uiFormat(
                                                "downloading_fmt",
                                                lang,
                                                "Downloading {0} ({1}/{2})",
                                                downloadingCat,
                                                collectionDownloadState.completed,
                                                collectionDownloadState.total,
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.primaryText,
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                        )
                                        AutoSizeText(
                                            text = collectionDownloadState.currentTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            minFontSize = 8.sp,
                                        )
                                    }
                                    IconButton(onClick = onCancelDownload) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Cancel download",
                                            tint = palette.primaryText,
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = palette.accent,
                                    trackColor = palette.trackColor,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    OpenDuaMapping.downloadableCategories().forEachIndexed { idx, category ->
                        val items = state.allManageableItemsFor(category)
                        val uniqueRefs = OpenDuaMapping.uniqueRefsFor(items)
                        val cachedCount = uniqueRefs.count { (ref, _) -> cachedAudioKeys.contains(ref.storageKey) }
                        val totalCount = uniqueRefs.size
                        val isFullyCached = totalCount > 0 && cachedCount >= totalCount
                        val isThisDownloading = collectionDownloadState?.category == category

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isFullyCached) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = if (isFullyCached) palette.accent else palette.secondaryText,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val catTitle = when (category) {
                                    DhikrCategory.MORNING -> DhikrTranslations.ui("morning_title", lang, category.displayTitle)
                                    DhikrCategory.EVENING -> DhikrTranslations.ui("evening_title", lang, category.displayTitle)
                                    DhikrCategory.BEDTIME -> DhikrTranslations.ui("bedtime_title", lang, category.displayTitle)
                                    DhikrCategory.AFTER_SALAH -> DhikrTranslations.ui("after_salah_title", lang, category.displayTitle)
                                    else -> DhikrTranslations.ui("cat_${category.id}", lang, category.displayTitle)
                                }
                                AutoSizeText(
                                    text = catTitle,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                )
                                AutoSizeText(
                                    text = DhikrTranslations.uiFormat("cached_count_fmt", lang, "{0} of {1} recordings cached", cachedCount, totalCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFullyCached) palette.accent else palette.mutedText,
                                    maxLines = 2,
                                    minFontSize = 8.5.sp,
                                )
                            }

                            if (cachedCount > 0 && !isThisDownloading) {
                                IconButton(
                                    onClick = { onRemoveCollection(category) },
                                    enabled = collectionDownloadState == null,
                                    modifier = Modifier.testTag("audio_remove_${category.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove offline ${category.shortTitle} audio",
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            if (!isFullyCached) {
                                Surface(
                                    onClick = { onDownloadCollection(category) },
                                    enabled = collectionDownloadState == null,
                                    shape = RoundedCornerShape(50),
                                    color = if (collectionDownloadState == null) {
                                        palette.accent
                                    } else {
                                        palette.cardBg
                                    },
                                    modifier = Modifier.testTag("audio_download_${category.id}"),
                                ) {
                                    AutoSizeText(
                                        text = if (isThisDownloading) {
                                            DhikrTranslations.ui("saving", lang, "Saving…")
                                        } else {
                                            DhikrTranslations.ui("download", lang, "Download")
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (collectionDownloadState == null) palette.onAccent else palette.mutedText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        if (idx < OpenDuaMapping.downloadableCategories().lastIndex) {
                            HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
                        }
                    }

                    if (cacheSizeBytes > 0L) {
                        OutlinedButton(
                            onClick = onClearAllCache,
                            enabled = collectionDownloadState == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_audio_cache"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.cardBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoSizeText(
                                text = DhikrTranslations.uiFormat(
                                    "clear_cache_fmt",
                                    lang,
                                    "Clear audio & API cache ({0})",
                                    OpenDuaAudioRepository.formatBytes(cacheSizeBytes),
                                ),
                                color = palette.primaryText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            )
                        }
                    }
                }
            }
        }

        // Audio Attribution & Licence Card
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
                AutoSizeText(
                    text = DhikrTranslations.ui("audio_attr_title", lang, "Audio Attribution & Licence"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 12.sp,
                )
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_audio_attribution_card"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = DhikrTranslations.ui("legal_audio_attr", lang, OpenDuaConstants.ATTRIBUTION_TEXT),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                    )
                    Text(
                        text = DhikrTranslations.ui("audio_attr_licence", lang, OpenDuaConstants.LICENCE_TEXT),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.14f))
                            .clickable {
                                com.example.ui.screens.openExternalLinkSafely(
                                    context = context,
                                    url = OpenDuaConstants.LICENCE_URL,
                                    language = lang,
                                    onShowMessage = { msg ->
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("settings_audio_licence_link"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AutoSizeText(
                            text = OpenDuaConstants.LICENCE_URL,
                            style = MaterialTheme.typography.labelLarge.copy(
                                textDecoration = TextDecoration.Underline,
                            ),
                            color = palette.accent,
                            maxLines = 1,
                            minFontSize = 8.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open OpenDua audio licence",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    TextButton(
                        onClick = {
                            com.example.ui.screens.openExternalLinkSafely(
                                context = context,
                                url = "https://opendua.org/developers",
                                language = lang,
                                onShowMessage = { msg ->
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                },
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = DhikrTranslations.ui("opendua_docs_link", lang, "OpenDua API documentation (opendua.org/developers)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                        )
                    }
                }
            }
        }
    }
}
