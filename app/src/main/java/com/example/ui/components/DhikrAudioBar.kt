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

private val SpeedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f)
private val SleepTimerOptions = listOf<Int?>(null, 5, 10, 15, 30)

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
                        text = DhikrTranslations.uiFormat("recordings_count", lang, "{0} recordings · {1}", playableCount, OpenDuaConstants.RECITER_NAME),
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
                        trackColor = Color.White.copy(alpha = 0.2f),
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
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            color = if (isCurrent) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f),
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
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(15.dp))
                Text(
                    text = audioState.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFDAD6),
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

/**
 * Floating audio player overlay docked near the bottom of the screen:
 * - MINI_BAR: compact bar with reciter initials avatar, title/reciter (tap to expand), play/pause, minimize down arrow, close X.
 * - EXPANDED: full playback controls with seek bar, speed selector, `...` options menu (sleep timer, repeat to full count, count toward streak), Play All button, minimize down arrow.
 * - MINIMIZED_AVATAR: small circular floating badge with reciter initials (tap to restore).
 */
@Composable
fun FloatingAudioOverlay(
    audioState: AudioPlaybackState,
    lang: AppLanguage,
    onSetUiMode: (AudioPlayerUiMode) -> Unit,
    onTogglePauseResume: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetRepeatFullCount: (Boolean) -> Unit,
    onSetCountTowardStreak: (Boolean) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onPlayAllCurrentSession: () -> Unit,
    playAllLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val visible = audioState.uiMode != AudioPlayerUiMode.HIDDEN &&
        (audioState.isActive || audioState.currentDhikrId != null)
    if (!visible) return

    val palette = LocalDhikrPalette.current
    val isPlaying = audioState.status == AudioPlaybackStatus.PLAYING
    val isLoading = audioState.status == AudioPlaybackStatus.LOADING
    val displayTitle = if (!audioState.currentDhikrId.isNullOrBlank()) {
        DhikrTranslations.titleFor(audioState.currentDhikrId, lang, audioState.currentDhikrTitle)
    } else {
        audioState.currentDhikrTitle
    }

    Box(modifier = modifier.widthIn(max = 560.dp)) {
        AnimatedContent(
            targetState = audioState.uiMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "floating_audio_mode",
        ) { mode ->
            when (mode) {
                AudioPlayerUiMode.MINIMIZED_AVATAR -> {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp, bottom = 8.dp)
                            .minimumInteractiveComponentSize()
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.accent, palette.cardBgElevated)
                                )
                            )
                            .border(2.dp, if (isPlaying) palette.accent else palette.cardBorder, CircleShape)
                            .clickable { onSetUiMode(AudioPlayerUiMode.MINI_BAR) }
                            .testTag("audio_minimized_avatar"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "MJ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                        )
                    }
                }

                AudioPlayerUiMode.MINI_BAR -> {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("audio_mini_bar"),
                        shape = RoundedCornerShape(50),
                        containerColor = palette.cardBgElevated.copy(alpha = 0.94f),
                        borderColor = palette.accent.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ReciterInitialsAvatar(sizeDp = 38, isPlaying = isPlaying)
                            Spacer(Modifier.width(8.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetUiMode(AudioPlayerUiMode.EXPANDED) }
                                    .padding(vertical = 2.dp)
                                    .testTag("audio_mini_expand_target"),
                            ) {
                                AutoSizeText(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    minFontSize = 9.sp,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    AutoSizeText(
                                        text = OpenDuaConstants.RECITER_NAME,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        minFontSize = 8.sp,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = palette.accent.copy(alpha = 0.2f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                                contentDescription = "Expand audio controls",
                                                tint = palette.accent,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            AutoSizeText(
                                                text = DhikrTranslations.ui("audio_expand_hint", lang, "Adjust"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.accent,
                                                maxLines = 1,
                                                minFontSize = 7.sp,
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryText)
                                    .clickable(onClick = onTogglePauseResume)
                                    .testTag("audio_mini_play_pause"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF0E1420))
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color(0xFF0E1420),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onSetUiMode(AudioPlayerUiMode.MINIMIZED_AVATAR) },
                                modifier = Modifier.testTag("audio_mini_minimize"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Minimize player",
                                    tint = palette.secondaryText,
                                )
                            }

                            IconButton(
                                onClick = onStop,
                                modifier = Modifier.testTag("audio_mini_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close player",
                                    tint = palette.secondaryText,
                                )
                            }
                        }
                    }
                }

                AudioPlayerUiMode.EXPANDED -> {
                    var showSpeedMenu by remember { mutableStateOf(false) }
                    var showOptionsMenu by remember { mutableStateOf(false) }
                    var showSleepPicker by remember { mutableStateOf(false) }
                    var selectedSleepMins by remember { mutableStateOf<Int?>(null) }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        val isNarrowExpanded = maxWidth < 360.dp
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Inline options menu card (matching screenshot 3)
                            AnimatedVisibility(visible = showOptionsMenu) {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("audio_options_card"),
                                    shape = RoundedCornerShape(22.dp),
                                    containerColor = palette.cardBgElevated.copy(alpha = 0.96f),
                                    borderColor = palette.cardBorder,
                                    contentPadding = PaddingValues(14.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        // Sleep timer row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showSleepPicker = !showSleepPicker }
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(12.dp))
                                            AutoSizeText(
                                                text = DhikrTranslations.ui("sleep_timer_label", lang, "Sleep timer"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                minFontSize = 11.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            val timerText = audioState.sleepTimerRemainingSec?.let { sec ->
                                                "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
                                            } ?: DhikrTranslations.ui("off_label", lang, "Off")
                                            AutoSizeText(
                                                text = timerText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.accent,
                                                maxLines = 1,
                                                minFontSize = 9.sp,
                                            )
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.secondaryText)
                                        }

                                        AnimatedVisibility(visible = showSleepPicker) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                SleepTimerOptions.forEach { mins ->
                                                    val active = if (mins == null) {
                                                        audioState.sleepTimerRemainingSec == null
                                                    } else {
                                                        audioState.sleepTimerRemainingSec != null && selectedSleepMins == mins
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            selectedSleepMins = mins
                                                            onSetSleepTimer(mins)
                                                            showSleepPicker = false
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        color = if (active) palette.accent else Color(0x22FFFFFF),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 8.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            AutoSizeText(
                                                                text = if (mins == null) DhikrTranslations.ui("off_label", lang, "Off") else "${mins}m",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (active) palette.onAccent else palette.primaryText,
                                                                maxLines = 1,
                                                                minFontSize = 8.sp,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = palette.divider)

                                        // Repeat to full count checkbox row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSetRepeatFullCount(!audioState.repeatToFullCount) }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Repeat, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                AutoSizeText(
                                                    text = DhikrTranslations.ui("repeat_full_count_title", lang, "Repeat to full count"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.primaryText,
                                                    maxLines = 2,
                                                    minFontSize = 11.sp,
                                                )
                                                AutoSizeText(
                                                    text = DhikrTranslations.ui("repeat_full_count_sub", lang, "Plays 10x and 100x adhkar their full number of times"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.mutedText,
                                                    maxLines = 3,
                                                    minFontSize = 9.sp,
                                                )
                                            }
                                            Checkbox(
                                                checked = audioState.repeatToFullCount,
                                                onCheckedChange = { onSetRepeatFullCount(it) },
                                                colors = CheckboxDefaults.colors(checkedColor = palette.accent, checkmarkColor = palette.onAccent),
                                            )
                                        }

                                        HorizontalDivider(color = palette.divider)

                                        // Count toward my streak checkbox row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSetCountTowardStreak(!audioState.countTowardStreak) }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                AutoSizeText(
                                                    text = DhikrTranslations.ui("count_toward_streak_title", lang, "Count toward my streak"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.primaryText,
                                                    maxLines = 2,
                                                    minFontSize = 11.sp,
                                                )
                                                AutoSizeText(
                                                    text = DhikrTranslations.ui("count_toward_streak_sub", lang, "Mark a card done when its audio finishes"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.mutedText,
                                                    maxLines = 3,
                                                    minFontSize = 9.sp,
                                                )
                                            }
                                            Checkbox(
                                                checked = audioState.countTowardStreak,
                                                onCheckedChange = { onSetCountTowardStreak(it) },
                                                colors = CheckboxDefaults.colors(checkedColor = palette.accent, checkmarkColor = palette.onAccent),
                                            )
                                        }
                                    }
                                }
                            }

                            // Main expanded player card
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_expanded_panel"),
                                shape = RoundedCornerShape(26.dp),
                                containerColor = palette.cardBgElevated.copy(alpha = 0.96f),
                                borderColor = palette.accent.copy(alpha = 0.55f),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Top row: Avatar, Title/Reciter, and controls (stacked cleanly on narrow foldables so title is never crushed)
                                    val controlsRow: @Composable () -> Unit = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Box {
                                                Surface(
                                                    onClick = { showSpeedMenu = true },
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0x28FFFFFF),
                                                    border = BorderStroke(0.8.dp, palette.cardBorder),
                                                    modifier = Modifier.testTag("audio_speed_button"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        AutoSizeText(
                                                            text = if (audioState.playbackSpeed == 1.0f) "1x" else "${audioState.playbackSpeed}x",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.primaryText,
                                                            maxLines = 1,
                                                            minFontSize = 9.sp,
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                                            contentDescription = "Playback speed",
                                                            tint = palette.primaryText,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = showSpeedMenu,
                                                    onDismissRequest = { showSpeedMenu = false },
                                                ) {
                                                    SpeedOptions.forEach { spd ->
                                                        DropdownMenuItem(
                                                            text = { Text(if (spd == 1.0f) "1x" else "${spd}x") },
                                                            onClick = {
                                                                onSetSpeed(spd)
                                                                showSpeedMenu = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { showOptionsMenu = !showOptionsMenu },
                                                modifier = Modifier.testTag("audio_more_options_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Tune,
                                                    contentDescription = "Audio options",
                                                    tint = if (showOptionsMenu) palette.accent else palette.primaryText,
                                                )
                                            }

                                            IconButton(
                                                onClick = { onSetUiMode(AudioPlayerUiMode.MINIMIZED_AVATAR) },
                                                modifier = Modifier.testTag("audio_expanded_minimize"),
                                            ) {
                                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize player", tint = palette.primaryText)
                                            }
                                        }
                                    }

                                    if (isNarrowExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ReciterInitialsAvatar(sizeDp = 40, isPlaying = isPlaying)
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    AutoSizeText(
                                                        text = displayTitle,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.primaryText,
                                                        maxLines = 2,
                                                        minFontSize = 10.sp,
                                                    )
                                                    AutoSizeText(
                                                        text = OpenDuaConstants.RECITER_NAME,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.secondaryText,
                                                        maxLines = 1,
                                                        minFontSize = 8.sp,
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                controlsRow()
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ReciterInitialsAvatar(sizeDp = 44, isPlaying = isPlaying)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                AutoSizeText(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.primaryText,
                                                    maxLines = 2,
                                                    minFontSize = 10.sp,
                                                )
                                                AutoSizeText(
                                                    text = OpenDuaConstants.RECITER_NAME,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                    minFontSize = 8.sp,
                                                )
                                            }
                                            controlsRow()
                                        }
                                    }

                                    // Seek bar + times
                                    Column {
                                        val maxMs = audioState.durationMs.toFloat().coerceAtLeast(1f)
                                        Slider(
                                            value = audioState.positionMs.toFloat().coerceIn(0f, maxMs),
                                            onValueChange = { onSeekTo(it.toInt()) },
                                            valueRange = 0f..maxMs,
                                            colors = SliderDefaults.colors(
                                                thumbColor = palette.accent,
                                                activeTrackColor = palette.accent,
                                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                            ),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            AutoSizeText(
                                                text = OpenDuaAudioRepository.formatDurationMs(audioState.positionMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.secondaryText,
                                                maxLines = 1,
                                                minFontSize = 8.5.sp,
                                            )
                                            AutoSizeText(
                                                text = OpenDuaAudioRepository.formatDurationMs(audioState.durationMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.secondaryText,
                                                maxLines = 1,
                                                minFontSize = 8.5.sp,
                                            )
                                        }
                                    }

                                    // Prev / Large Play-Pause / Next row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = onSkipPrev,
                                            modifier = Modifier.testTag("audio_expanded_prev"),
                                        ) {
                                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = palette.primaryText, modifier = Modifier.size(30.dp))
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent)
                                                .clickable(onClick = onTogglePauseResume)
                                                .testTag("audio_expanded_play_pause"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = palette.onAccent)
                                            } else {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                                    tint = palette.onAccent,
                                                    modifier = Modifier.size(34.dp),
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = onSkipNext,
                                            modifier = Modifier.testTag("audio_expanded_next"),
                                        ) {
                                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = palette.primaryText, modifier = Modifier.size(30.dp))
                                        }
                                    }

                                    // Play all session pill button
                                    Button(
                                        onClick = onPlayAllCurrentSession,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("audio_expanded_play_all"),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0x28FFFFFF),
                                            contentColor = palette.primaryText,
                                        ),
                                        border = BorderStroke(0.8.dp, palette.cardBorder),
                                    ) {
                                        AutoSizeText(
                                            text = playAllLabel ?: DhikrTranslations.ui("play_all_session_btn", lang, "Play all Morning Adhkar"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.primaryText,
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                AudioPlayerUiMode.HIDDEN -> Unit
            }
        }
    }
}

@Composable
private fun ReciterInitialsAvatar(
    sizeDp: Int,
    isPlaying: Boolean,
) {
    val palette = LocalDhikrPalette.current
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(palette.accent.copy(alpha = 0.85f), palette.heroEnd)
                )
            )
            .border(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = if (isPlaying) palette.accent else Color.White.copy(alpha = 0.35f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "MJ",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryText,
        )
    }
}
