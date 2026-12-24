package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.opendua.OpenDuaConstants
import com.example.data.opendua.OpenDuaEntryRef
import com.example.data.translations.DhikrTranslations
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget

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
    customLabel: String? = null,
) {
    val palette = LocalDhikrPalette.current
    val isThisPlayAll = audioState.isPlayAllActive && audioState.playAllCategory == category
    val catLabel = customLabel ?: DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)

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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play all ${category.shortTitle} adhkar",
                        tint = palette.onAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat("play_all_label", lang, "Play All · {0}", catLabel),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 9.5.sp,
                    )
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat(
                            "recordings_count",
                            lang,
                            "{0} recordings · {1}",
                            playableCount,
                            DhikrTranslations.ui("reciter_name", lang, OpenDuaConstants.RECITER_NAME),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        minFontSize = 8.sp,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.accent.copy(alpha = 0.2f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(12.dp),
                        )
                        AutoSizeText(
                            text = "OpenDua",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1,
                            minFontSize = 7.5.sp,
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
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat(
                                "play_all_label",
                                lang,
                                "Play All · {0}",
                                "${audioState.queueIndex + 1} / ${audioState.queueTotal}",
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            maxLines = 1,
                            minFontSize = 8.5.sp,
                        )
                        AutoSizeText(
                            text = audioState.currentDhikrTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 8.5.sp,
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
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                        } else {
                            Icon(
                                imageVector = if (audioState.status == AudioPlaybackStatus.PLAYING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (audioState.status == AudioPlaybackStatus.PLAYING) "Pause" else "Resume",
                                tint = palette.accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("play_all_next_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.SkipNext, contentDescription = "Next recording", tint = palette.primaryText)
                    }
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("play_all_stop_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.Stop, contentDescription = "Stop Play All", tint = palette.secondaryText)
                    }
                }
                if (audioState.durationMs > 0) {
                    LinearProgressIndicator(
                        progress = { (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                        color = palette.accent,
                        trackColor = palette.trackColor,
                    )
                }
            }
        }
    }
}

/**
 * Compact rounded audio pill near the top of the dhikr card:
 * circular Play button, dotted waveform progress indicator, divider, and time (0:00),
 * plus a compact offline download toggle.
 */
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
    tourEnabled: Boolean = false,
) {
    val palette = LocalDhikrPalette.current
    val isCurrent = audioState.currentDhikrId == item.id
    val isPlaying = isCurrent && audioState.status == AudioPlaybackStatus.PLAYING
    val isLoading = isCurrent && audioState.status == AudioPlaybackStatus.LOADING
    val isError = isCurrent && audioState.status == AudioPlaybackStatus.ERROR
    val progress = if (isCurrent && audioState.durationMs > 0) {
        (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val timeLabel = if (isCurrent && audioState.durationMs > 0) {
        OpenDuaAudioRepository.formatDurationMs(
            if (isPlaying || audioState.positionMs > 0) audioState.positionMs else audioState.durationMs
        )
    } else {
        "0:00"
    }

    Column(
        modifier = modifier.fillMaxWidth().testTag("dhikr_audio_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val audioBarInteraction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = audioBarInteraction,
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(50),
            color = if (isCurrent) palette.accent.copy(alpha = 0.16f) else palette.subtleChipBg,
            border = BorderStroke(
                width = if (isCurrent) 1.dp else 0.75.dp,
                color = if (isCurrent) palette.accent.copy(alpha = 0.7f) else palette.cardBorder,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Play / Pause circle (48dp touch zone preserved)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable(onClick = onPlayPause)
                        .tourTarget(GuidedTourTargetId.READER_AUDIO_PLAY, enabled = tourEnabled)
                        .testTag("audio_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent,
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause recitation" else "Play recitation",
                            tint = palette.onAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Dotted waveform bar
                DottedWaveformBar(
                    progress = progress,
                    activeColor = palette.accent,
                    inactiveColor = palette.secondaryText.copy(alpha = 0.35f),
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp),
                )

                // Thin vertical divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(palette.cardBorder),
                )

                AutoSizeText(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 9.sp,
                )

                // Offline download icon
                IconButton(
                    onClick = onDownloadOrDelete,
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("audio_download_button"),
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent,
                        )
                    } else {
                        Icon(
                            imageVector = if (isCached) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                            contentDescription = if (isCached) "Saved offline (tap to remove)" else "Download for offline playback",
                            tint = if (isCached) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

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
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.errorIcon, modifier = Modifier.size(15.dp))
                Text(
                    text = localizeAudioError(audioState.errorMessage.orEmpty(), lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.errorText,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DottedWaveformBar(
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val heights = remember {
        listOf(0.28f, 0.34f, 0.30f, 0.48f, 0.62f, 0.50f, 0.38f, 0.72f, 0.85f, 0.58f, 0.42f, 0.78f, 0.66f, 0.46f, 0.36f, 0.54f, 0.70f, 0.42f, 0.32f, 0.28f, 0.34f, 0.30f, 0.44f, 0.32f)
    }
    Canvas(modifier = modifier) {
        val count = heights.size
        val step = size.width / count.toFloat()
        val barWidth = (step * 0.48f).coerceAtLeast(2f)
        val centerY = size.height / 2f
        val filledCount = (progress * count).toInt()
        for (i in 0 until count) {
            val h = (size.height * heights[i]).coerceAtLeast(3f)
            val x = i * step + (step - barWidth) / 2f
            drawRoundRect(
                color = if (i <= filledCount && progress > 0f) activeColor else inactiveColor,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
