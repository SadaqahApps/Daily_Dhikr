package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlaybackStatus
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.opendua.OpenDuaConstants
import com.example.data.opendua.OpenDuaEntryRef
import com.example.data.translations.DhikrTranslations
import com.example.ui.theme.LocalDhikrPalette

@Composable
fun PlayAllSessionBar(
    category: DhikrCategory,
    audioState: AudioPlaybackState,
    playableCount: Int,
    onStartPlayAll: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    lang: AppLanguage = AppLanguage.ENGLISH,
) {
    val palette = LocalDhikrPalette.current
    val isThisPlayAll = audioState.isPlayAllActive && audioState.playAllCategory == category
    val catLabel = DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("play_all_bar"),
        shape = RoundedCornerShape(18.dp),
        borderColor = if (isThisPlayAll) palette.accent else palette.cardBorder,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (!isThisPlayAll) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = playableCount > 0, onClick = onStartPlayAll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play all ${category.shortTitle} adhkar",
                        tint = palette.onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DhikrTranslations.uiFormat("play_all_label", lang, "Play All · {0}", catLabel),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                    )
                    Text(
                        text = DhikrTranslations.uiFormat("recordings_count", lang, "{0} recordings · {1}", playableCount, OpenDuaConstants.RECITER_NAME),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.accent.copy(alpha = 0.2f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "OpenDua",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DhikrTranslations.uiFormat(
                                "play_all_label",
                                lang,
                                "Play All · {0}",
                                "${audioState.queueIndex + 1} / ${audioState.queueTotal}",
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                        )
                        Text(
                            text = audioState.currentDhikrTitle +
                                if (audioState.targetRepetitions > 1) {
                                    "  (${DhikrTranslations.uiFormat("rep_of", lang, "Rep {0} of {1}", audioState.currentRepetition, audioState.targetRepetitions)})"
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onPrev,
                        enabled = audioState.queueIndex > 0,
                        modifier = Modifier.testTag("play_all_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous recording",
                            tint = if (audioState.queueIndex > 0) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = onTogglePauseResume,
                        modifier = Modifier.testTag("play_all_toggle_button"),
                    ) {
                        if (audioState.status == AudioPlaybackStatus.LOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent,
                            )
                        } else {
                            Icon(
                                imageVector = if (audioState.status == AudioPlaybackStatus.PLAYING) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (audioState.status == AudioPlaybackStatus.PLAYING) "Pause" else "Resume",
                                tint = palette.accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("play_all_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next recording",
                            tint = palette.primaryText,
                        )
                    }
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("play_all_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Play All",
                            tint = palette.secondaryText,
                        )
                    }
                }
                if (audioState.durationMs > 0) {
                    LinearProgressIndicator(
                        progress = { (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                        color = palette.accent,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }
            }
        }
    }
}

@Composable
fun InlineDhikrAudioBar(
    item: DhikrItem,
    ref: OpenDuaEntryRef,
    audioState: AudioPlaybackState,
    isCached: Boolean,
    isDownloading: Boolean,
    onPlayPause: () -> Unit,
    onReplay: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onDownloadOrDelete: () -> Unit,
    modifier: Modifier = Modifier,
    lang: AppLanguage = AppLanguage.ENGLISH,
) {
    val palette = LocalDhikrPalette.current
    val isCurrent = audioState.currentDhikrId == item.id
    val isPlaying = isCurrent && audioState.status == AudioPlaybackStatus.PLAYING
    val isLoading = isCurrent && audioState.status == AudioPlaybackStatus.LOADING
    val isPaused = isCurrent && audioState.status == AudioPlaybackStatus.PAUSED
    val isError = isCurrent && audioState.status == AudioPlaybackStatus.ERROR
    val effectiveTarget = if (ref.isCombinedRecording) 1 else item.targetCount.coerceAtLeast(1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dhikr_audio_bar"),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            width = if (isCurrent) 1.dp else 0.75.dp,
            color = if (isCurrent) palette.accent.copy(alpha = 0.75f) else palette.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Play / Pause circle button (48dp touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable(onClick = onPlayPause)
                        .testTag("audio_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent,
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause recitation" else "Play recitation",
                            tint = palette.onAccent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                isLoading -> DhikrTranslations.ui("loading_recitation", lang, "Loading recitation…")
                                isPlaying -> DhikrTranslations.ui("playing", lang, "Playing")
                                isPaused -> DhikrTranslations.ui("paused", lang, "Paused")
                                else -> DhikrTranslations.uiFormat("listen_label", lang, "Listen · {0}", OpenDuaConstants.RECITER_NAME)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isCached) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.streakMorning.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = DhikrTranslations.ui("offline_badge", lang, "Offline"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.primaryText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    val subtitle = buildString {
                        if (isCurrent && (isPlaying || isPaused || isLoading)) {
                            if (ref.isCombinedRecording) {
                                append(DhikrTranslations.ui("combined_audio", lang, "Combined audio"))
                            } else {
                                append(DhikrTranslations.uiFormat("rep_of", lang, "Rep {0} of {1}", audioState.currentRepetition, audioState.targetRepetitions))
                            }
                            if (audioState.durationMs > 0) {
                                append(" · ")
                                append(OpenDuaAudioRepository.formatDurationMs(audioState.positionMs))
                                append(" / ")
                                append(OpenDuaAudioRepository.formatDurationMs(audioState.durationMs))
                            }
                        } else if (ref.isCombinedRecording) {
                            append(DhikrTranslations.ui("combined_audio", lang, ref.combinedNote ?: "Combined OpenDua recording"))
                        } else {
                            append(DhikrTranslations.uiFormat("opendua_repeats", lang, "OpenDua · Repeats {0}×", effectiveTarget))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Replay button
                IconButton(
                    onClick = if (isCurrent) onReplay else onPlayPause,
                    modifier = Modifier.testTag("audio_replay_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Replay recitation",
                        tint = if (isCurrent) palette.primaryText else palette.secondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Stop button (shown while active for this dhikr)
                if (isCurrent && (isPlaying || isPaused || isLoading)) {
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("audio_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop recitation",
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Individual download / offline cached indicator button
                IconButton(
                    onClick = onDownloadOrDelete,
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("audio_download_button"),
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent,
                        )
                    } else {
                        Icon(
                            imageVector = if (isCached) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                            contentDescription = if (isCached) "Saved offline (tap to remove)" else "Download for offline playback",
                            tint = if (isCached) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Seek bar when this recording is loaded
            AnimatedVisibility(visible = isCurrent && audioState.durationMs > 0) {
                Slider(
                    value = audioState.positionMs.toFloat().coerceIn(0f, audioState.durationMs.toFloat().coerceAtLeast(1f)),
                    onValueChange = { onSeekTo(it.toInt()) },
                    valueRange = 0f..audioState.durationMs.toFloat().coerceAtLeast(1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
            }

            // Graceful inline error feedback
            AnimatedVisibility(visible = isError && !audioState.errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33E57373))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFFB4AB),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = audioState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFDAD6),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Subtle attribution directly with audio
            Text(
                text = OpenDuaConstants.ATTRIBUTION_TEXT,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.mutedText,
            )
        }
    }
}
