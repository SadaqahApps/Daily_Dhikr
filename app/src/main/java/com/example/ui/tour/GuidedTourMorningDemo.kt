package com.example.ui.tour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInMorningPart1
import com.example.data.model.DhikrCategory
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlaybackStatus
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.OpenDuaMapping
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.FloatingAudioOverlay
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.BenefitsPopupCard
import com.example.ui.screens.DhikrCardContent
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class MorningSubPhase {
    HOME_INTRO,
    CARD_SWIPE,
    DOTS_DRAG,
    AUDIO_PLAY_SETTINGS,
    CARD_CONTROLS,
}

/**
 * Section 1 — Morning Adhkar overlay choreography reusing real [DhikrCardContent],
 * [SidewaysScrollDotsMap] visual geometry, [FloatingAudioOverlay], and [BenefitsPopupCard]
 * with isolated temporary tour state only.
 */
@Composable
fun MorningAdhkarTourDemo(
    runToken: Int,
    driver: TourDemoDriver,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    rootWidthPx: Float,
    rootHeightPx: Float,
    overlayOrigin: Offset = Offset.Zero,
    onNavigateSubRoute: (AppRoute) -> Unit = {},
    onStopDemoAudio: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }

    val morningItems = remember { BuiltInMorningPart1.items }
    val demoUiState = remember(lang) {
        MainUiState(settings = AppSettings(selectedLanguage = lang))
    }

    var phase by remember(runToken) { mutableStateOf(MorningSubPhase.HOME_INTRO) }
    var cardSwipeProgress by remember(runToken) { mutableFloatStateOf(0f) } // 0 = card 1 centered, 1 = card 2 centered
    var dotsDragFraction by remember(runToken) { mutableFloatStateOf(0f) } // 0..1 across dot strip

    var showSimAudioBar by remember(runToken) { mutableStateOf(false) }
    var simAudioPlaying by remember(runToken) { mutableStateOf(false) }
    var simAudioExpanded by remember(runToken) { mutableStateOf(false) }
    var simShowOptionsCard by remember(runToken) { mutableStateOf(false) }
    var simAudioSpeed by remember(runToken) { mutableFloatStateOf(1.0f) }
    var simAudioRepeat by remember(runToken) { mutableStateOf(false) }

    var showBookmarkFill by remember(runToken) { mutableStateOf(false) }
    var showBenefitsSheet by remember(runToken) { mutableStateOf(false) }

    var simMiniBarRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simMiniPlayRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simMiniExpandRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simAudioExpandedRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simSpeedPillRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simMoreOptionsRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simRepeatCheckboxRect by remember(runToken) { mutableStateOf<Rect?>(null) }

    val homeStartCaptionDefault = stringResource(R.string.tour_stop_home_body)
    val swipeCaptionDefault = stringResource(R.string.tour_morning_swipe_caption)
    val dotsCaptionDefault = stringResource(R.string.tour_morning_dots_caption)
    val audioCaptionDefault = stringResource(R.string.tour_morning_audio_caption)
    val controlsCaptionDefault = stringResource(R.string.tour_morning_controls_caption)

    val homeStartCaption = DhikrTranslations.ui("tour_stop_home_body", lang, homeStartCaptionDefault)
    val swipeCaption = DhikrTranslations.ui("tour_morning_swipe_caption", lang, swipeCaptionDefault)
    val dotsCaption = DhikrTranslations.ui("tour_morning_dots_caption", lang, dotsCaptionDefault)
    val audioCaption = DhikrTranslations.ui("tour_morning_audio_caption", lang, audioCaptionDefault)
    val controlsCaption = DhikrTranslations.ui("tour_morning_controls_caption", lang, controlsCaptionDefault)

    LaunchedEffect(runToken, lang.isRtl) {
        driver.resetVisuals()
        phase = MorningSubPhase.HOME_INTRO
        cardSwipeProgress = 0f
        dotsDragFraction = 0f
        showSimAudioBar = false
        simAudioExpanded = false
        simShowOptionsCard = false
        showBookmarkFill = false
        showBenefitsSheet = false

        // ── 1.0: Start on Home screen, highlight & tap Start Daily into Morning Adhkar ──
        driver.preferCardAtTop = false
        driver.captionText = homeStartCaption
        onNavigateSubRoute(AppRoute.Home)
        val homeStartBounds = awaitSettledRect(timeoutMs = 1500L) {
            registry.boundsFor(GuidedTourTargetId.HOME_START_DAILY)
        } ?: Rect(rootWidthPx * 0.12f, rootHeightPx * 0.34f, rootWidthPx * 0.88f, rootHeightPx * 0.42f)
        driver.spotlightRect = homeStartBounds.padded(padPx, rootWidthPx, rootHeightPx)
        driver.spotlightCornerDp = 28f
        delay(720L)
        driver.performTap(homeStartBounds.center)
        delay(260L)
        onNavigateSubRoute(AppRoute.Reader(category = DhikrCategory.MORNING))

        val initialPagerBounds = awaitSettledRect(timeoutMs = 1500L) {
            registry.boundsFor(GuidedTourTargetId.READER_PAGER)
        }

        while (true) {
            // ── 1A: Normal Card Swiping (R->L then L->R) ────────────────────────
            phase = MorningSubPhase.CARD_SWIPE
            driver.preferCardAtTop = true
            driver.captionText = swipeCaption
            cardSwipeProgress = 0f
            val pagerBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.READER_PAGER)
            } ?: initialPagerBounds
                ?: Rect(rootWidthPx * 0.06f, rootHeightPx * 0.24f, rootWidthPx * 0.94f, rootHeightPx * 0.78f)
            driver.spotlightRect = pagerBounds.padded(padPx * 0.4f, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 24f

            val swipeStart = pagerBounds.pointAt(if (lang.isRtl) 0.26f else 0.74f, 0.48f)
            val swipeEnd = pagerBounds.pointAt(if (lang.isRtl) 0.74f else 0.26f, 0.48f)
            driver.performContinuousDrag(
                from = swipeStart,
                to = swipeEnd,
                durationMs = 940,
                tiltDeg = if (lang.isRtl) 8f else -8f,
            ) { f -> cardSwipeProgress = f }
            delay(860L)

            driver.performContinuousDrag(
                from = swipeEnd,
                to = swipeStart,
                durationMs = 860,
                tiltDeg = if (lang.isRtl) -8f else 8f,
            ) { f -> cardSwipeProgress = 1f - f }
            delay(760L)

            // ── 1B: Overlay-only Horizontally Scrollable Dot Navigation ─────────
            phase = MorningSubPhase.DOTS_DRAG
            driver.preferCardAtTop = true
            driver.captionText = dotsCaption
            dotsDragFraction = 0f
            val dotsBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.READER_DOTS_MAP)
            } ?: Rect(rootWidthPx * 0.14f, rootHeightPx * 0.80f, rootWidthPx * 0.86f, rootHeightPx * 0.87f)
            driver.spotlightRect = dotsBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 24f

            val dotsRight = dotsBounds.pointAt(if (lang.isRtl) 0.22f else 0.78f, 0.50f)
            val dotsLeft = dotsBounds.pointAt(if (lang.isRtl) 0.78f else 0.22f, 0.50f)
            driver.performContinuousDrag(
                from = dotsRight,
                to = dotsLeft,
                durationMs = 1080,
                tiltDeg = if (lang.isRtl) 8f else -8f,
            ) { f -> dotsDragFraction = f }
            delay(860L)

            driver.performContinuousDrag(
                from = dotsLeft,
                to = dotsRight,
                durationMs = 960,
                tiltDeg = if (lang.isRtl) -8f else 8f,
            ) { f -> dotsDragFraction = 1f - f }
            delay(780L)

            // ── 1C: Audio Playback & Expanded Audio Player Settings ───────────
            phase = MorningSubPhase.AUDIO_PLAY_SETTINGS
            driver.preferCardAtTop = true
            driver.captionText = audioCaption
            simAudioPlaying = false
            simAudioExpanded = false
            simShowOptionsCard = false
            simAudioSpeed = 1.0f
            simAudioRepeat = false

            val playBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.READER_AUDIO_PLAY)
            } ?: registry.boundsFor(GuidedTourTargetId.READER_AUDIO)
                ?: Rect(rootWidthPx * 0.12f, rootHeightPx * 0.34f, rootWidthPx * 0.28f, rootHeightPx * 0.41f)
            driver.spotlightRect = (registry.boundsFor(GuidedTourTargetId.READER_AUDIO) ?: playBounds)
                .padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 24f

            driver.performTap(playBounds.center)
            simMiniBarRect = null
            simMiniPlayRect = null
            simMiniExpandRect = null
            simAudioExpandedRect = null
            simSpeedPillRect = null
            simMoreOptionsRect = null
            simRepeatCheckboxRect = null
            showSimAudioBar = true
            simAudioPlaying = true

            val liveMiniRect = awaitSettledRect(timeoutMs = 800L) { simMiniBarRect }
                ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.80f, rootWidthPx * 0.92f, rootHeightPx * 0.91f)
            val liveMiniPlayCenter = (awaitSettledRect(timeoutMs = 600L) { simMiniPlayRect })?.center
                ?: liveMiniRect.pointAt(if (lang.isRtl) 0.22f else 0.78f, 0.50f)
            val liveMiniExpandCenter = (awaitSettledRect(timeoutMs = 600L) { simMiniExpandRect })?.center
                ?: liveMiniRect.pointAt(if (lang.isRtl) 0.55f else 0.45f, 0.50f)
            delay(620L)

            // Pause & Resume using real FloatingAudioOverlay MINI_BAR play circle bounds
            driver.spotlightRect = liveMiniRect.padded(padPx, rootWidthPx, rootHeightPx)
            driver.performTap(liveMiniPlayCenter)
            simAudioPlaying = false
            delay(580L)

            driver.performTap(liveMiniPlayCenter)
            simAudioPlaying = true
            delay(580L)

            // Tap title/Adjust region on MINI_BAR to open expanded FloatingAudioOverlay + settings options
            driver.performTap(liveMiniExpandCenter)
            simAudioExpandedRect = null
            simSpeedPillRect = null
            simRepeatCheckboxRect = null
            simAudioExpanded = true
            simShowOptionsCard = true
            val settledExpandedRect = awaitSettledRect(timeoutMs = 1000L) { simAudioExpandedRect }
            val settledSpeedRect = awaitSettledRect(timeoutMs = 800L) { simSpeedPillRect }
            val settledRepeatRect = awaitSettledRect(timeoutMs = 800L) { simRepeatCheckboxRect }
            val liveExpandedRect = simAudioExpandedRect ?: settledExpandedRect
                ?: Rect(rootWidthPx * 0.06f, rootHeightPx * 0.50f, rootWidthPx * 0.94f, rootHeightPx * 0.90f)
            driver.spotlightRect = liveExpandedRect.padded(padPx, rootWidthPx, rootHeightPx)
            delay(520L)

            val speedBtnPos = (simSpeedPillRect ?: settledSpeedRect)?.center
                ?: liveExpandedRect.pointAt(if (lang.isRtl) 0.25f else 0.75f, 0.58f)
            driver.performTap(speedBtnPos)
            simAudioSpeed = 1.25f
            delay(580L)

            val repeatPos = (simRepeatCheckboxRect ?: settledRepeatRect)?.center
                ?: liveExpandedRect.pointAt(if (lang.isRtl) 0.14f else 0.86f, 0.26f)
            driver.performTap(repeatPos)
            simAudioRepeat = true
            delay(920L)

            showSimAudioBar = false
            simAudioExpanded = false
            simShowOptionsCard = false
            simAudioPlaying = false
            simMiniBarRect = null
            simMiniPlayRect = null
            simMiniExpandRect = null
            simAudioExpandedRect = null
            simSpeedPillRect = null
            simMoreOptionsRect = null
            simRepeatCheckboxRect = null
            onStopDemoAudio()

            // ── 1D: Card Controls (Bookmark & Benefits) ───────────────────────
            phase = MorningSubPhase.CARD_CONTROLS
            driver.preferCardAtTop = false
            driver.captionText = controlsCaption

            val bmBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.READER_BOOKMARK)
            } ?: Rect(rootWidthPx * 0.20f, rootHeightPx * 0.29f, rootWidthPx * 0.34f, rootHeightPx * 0.36f)
            driver.spotlightRect = bmBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 18f
            driver.performTap(bmBounds.center)
            showBookmarkFill = true
            delay(1050L)
            showBookmarkFill = false

            driver.preferCardAtTop = true
            val benefitsBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.READER_BENEFITS)
            } ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.68f, rootWidthPx * 0.55f, rootHeightPx * 0.76f)
            driver.spotlightRect = benefitsBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 18f
            driver.performTap(benefitsBounds.center)
            showBenefitsSheet = true
            delay(1550L)
            showBenefitsSheet = false
            delay(520L)
        }
    }

    // ── Overlay Temporary Visual Demonstrations ──────────────────────────────
    val pagerRect = (registry.boundsFor(GuidedTourTargetId.READER_PAGER)
        ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.24f, rootWidthPx * 0.95f, rootHeightPx * 0.76f))
        .translate(-overlayOrigin.x, -overlayOrigin.y)
    val dotsRect = (registry.boundsFor(GuidedTourTargetId.READER_DOTS_MAP)
        ?: Rect(rootWidthPx * 0.14f, rootHeightPx * 0.80f, rootWidthPx * 0.86f, rootHeightPx * 0.87f))
        .translate(-overlayOrigin.x, -overlayOrigin.y)

    val hPadPx = with(density) { 16.dp.toPx() }
    val vPadPx = with(density) { 10.dp.toPx() }
    val pageSpacingPx = with(density) { 12.dp.toPx() }
    val cardWidthPx = (pagerRect.width - hPadPx * 2f).coerceAtLeast(120f)
    val cardHeightPx = (pagerRect.height - vPadPx * 2f).coerceAtLeast(180f)
    val pagePitchPx = cardWidthPx + pageSpacingPx

    val stageBackdropBrush = remember(palette.heroStart, palette.heroMid, palette.heroEnd) {
        Brush.verticalGradient(
            colors = listOf(
                palette.heroStart.copy(alpha = 1f),
                palette.heroMid.copy(alpha = 1f),
                palette.heroEnd.copy(alpha = 1f),
            ),
        )
    }

    // 1A: Exact production DhikrCardContent sliding horizontally inside pager viewport
    if (phase == MorningSubPhase.CARD_SWIPE && cardSwipeProgress > 0.01f && morningItems.size >= 2) {
        val dirSign = if (lang.isRtl) 1f else -1f
        val deltaX = dirSign * pagePitchPx * cardSwipeProgress
        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(pagerRect.left.roundToInt(), pagerRect.top.roundToInt()) }
                .size(
                    width = with(density) { pagerRect.width.toDp() },
                    height = with(density) { pagerRect.height.toDp() },
                )
                .clip(RoundedCornerShape(24.dp))
                .background(stageBackdropBrush)
                .clipToBounds(),
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            val card1 = morningItems[0]
            val card2 = morningItems[1]
            // Card 1 sliding out
            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset((hPadPx + deltaX).roundToInt(), vPadPx.roundToInt()) }
                    .size(
                        width = with(density) { cardWidthPx.toDp() },
                        height = with(density) { cardHeightPx.toDp() },
                    ),
            ) {
                TourDhikrCardSnapshot(item = card1, state = demoUiState, lang = lang)
            }
            // Card 2 (m_three_quls) sliding in at exact pageSpacing
            val secondBaseX = hPadPx - dirSign * pagePitchPx
            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset((secondBaseX + deltaX).roundToInt(), vPadPx.roundToInt()) }
                    .size(
                        width = with(density) { cardWidthPx.toDp() },
                        height = with(density) { cardHeightPx.toDp() },
                    ),
            ) {
                TourDhikrCardSnapshot(item = card2, state = demoUiState, lang = lang)
            }
        }
    }

    // 1B: Exact SidewaysScrollDotsMap geometry + sliding real DhikrCardContent track
    if (phase == MorningSubPhase.DOTS_DRAG) {
        val maxDotIdx = (morningItems.size - 1).coerceAtLeast(1)
        val exactCardProgress = (dotsDragFraction * 5f).coerceIn(0f, maxDotIdx.toFloat())
        val activeDotIdx = exactCardProgress.roundToInt().coerceIn(0, maxDotIdx)
        val dotScrollState = rememberScrollState()
        LaunchedEffect(dotsDragFraction, dotScrollState.maxValue) {
            val targetScroll = (dotsDragFraction.coerceIn(0f, 1f) * dotScrollState.maxValue).roundToInt()
            dotScrollState.scrollTo(targetScroll)
        }

        // Real sliding DhikrCardContent window inside pager bounds
        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(pagerRect.left.roundToInt(), pagerRect.top.roundToInt()) }
                .size(
                    width = with(density) { pagerRect.width.toDp() },
                    height = with(density) { pagerRect.height.toDp() },
                )
                .clip(RoundedCornerShape(24.dp))
                .background(stageBackdropBrush)
                .clipToBounds()
                .semantics {
                    stateDescription = "simCard=$activeDotIdx;drag=${(dotsDragFraction * 100).roundToInt()}"
                }
                .testTag("tour_sim_card_track"),
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            val dirSign = if (lang.isRtl) 1f else -1f
            val baseOffsetPx = dirSign * exactCardProgress * pagePitchPx
            val startRenderIdx = (activeDotIdx - 1).coerceAtLeast(0)
            val endRenderIdx = (activeDotIdx + 1).coerceAtMost(morningItems.lastIndex)
            for (idx in startRenderIdx..endRenderIdx) {
                val itemOffsetX = hPadPx + baseOffsetPx - dirSign * idx * pagePitchPx
                Box(
                    modifier = Modifier
                        .absoluteOffset { IntOffset(itemOffsetX.roundToInt(), vPadPx.roundToInt()) }
                        .size(
                            width = with(density) { cardWidthPx.toDp() },
                            height = with(density) { cardHeightPx.toDp() },
                        ),
                ) {
                    TourDhikrCardSnapshot(item = morningItems[idx], state = demoUiState, lang = lang)
                }
            }
        }

        // Exact transparent dot strip over READER_DOTS_MAP (matching SidewaysScrollDotsMap metrics)
        val dotCount = morningItems.size
        val baseDotSize = if (dotCount > 12) 10.dp else 8.dp
        val dotSpacing = if (dotCount > 12) 18.dp else 9.dp
        val activeWidth = if (dotCount > 12) 26.dp else 20.dp
        BoxWithConstraints(
            modifier = Modifier
                .absoluteOffset { IntOffset(dotsRect.left.roundToInt(), dotsRect.top.roundToInt()) }
                .size(
                    width = with(density) { dotsRect.width.toDp() },
                    height = with(density) { dotsRect.height.toDp() },
                )
                .semantics {
                    stateDescription = "simOffset=${(dotsDragFraction * 100).roundToInt()};activeDot=$activeDotIdx"
                }
                .testTag("tour_sim_dots_strip"),
            contentAlignment = Alignment.Center,
        ) {
            val viewportWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(dotScrollState, enabled = false)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(min = viewportWidth)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(dotSpacing, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(dotCount) { idx ->
                        val isActive = idx == activeDotIdx
                        Box(
                            modifier = Modifier
                                .size(width = if (isActive) activeWidth else baseDotSize, height = baseDotSize)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) palette.accent
                                    else palette.mutedText.copy(alpha = 0.34f),
                                ),
                        )
                    }
                }
            }
        }
    }

    // 1C: Exact production FloatingAudioOverlay driven by isolated AudioPlaybackState
    AnimatedVisibility(
        visible = phase == MorningSubPhase.AUDIO_PLAY_SETTINGS && showSimAudioBar,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val currentDhikr = morningItems.firstOrNull { OpenDuaMapping.refFor(it.id) != null } ?: morningItems.first()
        val demoAudioState = AudioPlaybackState(
            currentDhikrId = currentDhikr.id,
            currentDhikrTitle = DhikrTranslations.titleFor(currentDhikr.id, lang, currentDhikr.title),
            status = if (simAudioPlaying) AudioPlaybackStatus.PLAYING else AudioPlaybackStatus.PAUSED,
            uiMode = if (simAudioExpanded) AudioPlayerUiMode.EXPANDED else AudioPlayerUiMode.MINI_BAR,
            positionMs = 14_000,
            durationMs = 34_000,
            playbackSpeed = simAudioSpeed,
            repeatToFullCount = simAudioRepeat,
            countTowardStreak = false,
            playAllCategory = DhikrCategory.MORNING,
            isPlayAllActive = false,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            FloatingAudioOverlay(
                audioState = demoAudioState,
                lang = lang,
                onSetUiMode = {},
                onTogglePauseResume = {},
                onStop = {},
                onSeekTo = {},
                onSkipPrev = {},
                onSkipNext = {},
                onSetSpeed = {},
                onSetRepeatFullCount = {},
                onSetCountTowardStreak = {},
                onSetSleepTimer = {},
                onPlayAllCurrentSession = {},
                modifier = Modifier.testTag(if (simAudioExpanded) "tour_sim_audio_settings" else "tour_sim_audio_mini"),
                forcedShowOptionsMenu = simShowOptionsCard,
                onTourLayoutBounds = { key, rect ->
                    when (key) {
                        "mini_bar" -> simMiniBarRect = rect
                        "mini_play" -> simMiniPlayRect = rect
                        "mini_expand" -> simMiniExpandRect = rect
                        "expanded_container" -> simAudioExpandedRect = rect
                        "speed_pill" -> simSpeedPillRect = rect
                        "more_options" -> simMoreOptionsRect = rect
                        "repeat_checkbox" -> simRepeatCheckboxRect = rect
                    }
                },
            )
        }
    }

    // 1D: In-place filled bookmark icon over READER_BOOKMARK & exact BenefitsPopupCard
    AnimatedVisibility(
        visible = phase == MorningSubPhase.CARD_CONTROLS && showBookmarkFill,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val bmAnchor = (registry.boundsFor(GuidedTourTargetId.READER_BOOKMARK)
            ?: Rect(rootWidthPx * 0.2f, rootHeightPx * 0.28f, rootWidthPx * 0.3f, rootHeightPx * 0.35f))
            .translate(-overlayOrigin.x, -overlayOrigin.y)
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset(bmAnchor.left.roundToInt(), bmAnchor.top.roundToInt()) }
                    .size(
                        width = with(density) { bmAnchor.width.toDp() },
                        height = with(density) { bmAnchor.height.toDp() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = phase == MorningSubPhase.CARD_CONTROLS && showBenefitsSheet,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val firstItem = morningItems.first()
        val localizedTitle = DhikrTranslations.titleFor(firstItem.id, lang, firstItem.title)
        val localizedBenefits = DhikrTranslations.benefitsFor(firstItem.id, lang, firstItem.benefits)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            BenefitsPopupCard(
                localizedTitle = localizedTitle,
                localizedBenefits = localizedBenefits,
                reference = firstItem.reference,
                lang = lang,
                onDismiss = {},
                modifier = Modifier.widthIn(max = 520.dp),
            )
        }
    }
}

@Composable
private fun TourDhikrCardSnapshot(
    item: com.example.data.model.DhikrItem,
    state: MainUiState,
    lang: AppLanguage,
) {
    val palette = LocalDhikrPalette.current
    DhikrCardContent(
        item = item,
        state = state,
        lang = lang,
        audioState = AudioPlaybackState(),
        cachedAudioKeys = emptySet(),
        activeAudioDownloads = emptySet(),
        currentCount = 0,
        isDone = false,
        showCounter = true,
        useOneTapComplete = false,
        isCurrentPage = false,
        inFolderCount = 0,
        containerColorOverride = palette.cardBg.copy(alpha = 1f),
        onIncrementTap = {},
        onResetTap = {},
        onOpenBenefits = {},
        onToggleBookmark = {},
        onManageFolders = {},
        onOpenPictureStudio = {},
        onEditCustom = {},
        onToggleAudioPlayPause = {},
        onReplayAudio = {},
        onStopAudio = {},
        onSeekAudioTo = {},
        onDownloadOrDeleteAudio = {},
    )
}
