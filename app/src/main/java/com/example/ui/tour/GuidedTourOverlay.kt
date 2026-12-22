package com.example.ui.tour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Exact normalized fingertip apex inside ic_guided_tour_hand.xml (39 / 96, 9.5 / 100)
private const val HAND_HOTSPOT_X = 0.406f
private const val HAND_HOTSPOT_Y = 0.095f

@Composable
fun GuidedTourOverlay(
    tourState: GuidedTourState,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    BackHandler(enabled = tourState.isActive) {
        onSkip()
    }

    AnimatedVisibility(
        visible = tourState.isActive && tourState.currentStep != null,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(180)),
    ) {
        val step = tourState.currentStep ?: return@AnimatedVisibility
        val palette = LocalDhikrPalette.current
        val density = LocalDensity.current

        DisposableEffect(step.id) {
            onDispose {
                registry.dotsMenuSwipeFraction = null
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tourState.stepIndex) {
                    // Consume background taps while tour overlay is shown
                    detectTapGestures { }
                }
                .testTag("guided_tour_overlay"),
        ) {
            val rootWidthPx = with(density) { maxWidth.toPx() }
            val rootHeightPx = with(density) { maxHeight.toPx() }

            val liveBounds = registry.boundsFor(step.id)
            var lastValidBoundsForStep by remember(step.id) { mutableStateOf<Rect?>(null) }

            val validLiveBounds = liveBounds?.takeIf {
                it.width > 4f && it.height > 4f &&
                    it.bottom > 0f && it.top < rootHeightPx
            }
            LaunchedEffect(step.id, validLiveBounds) {
                if (validLiveBounds != null) {
                    lastValidBoundsForStep = validLiveBounds
                }
            }

            val defaultFallbackBounds = remember(rootWidthPx, rootHeightPx) {
                val w = (rootWidthPx * 0.62f).coerceAtLeast(120f)
                val h = with(density) { 56.dp.toPx() }
                Rect(
                    left = (rootWidthPx - w) / 2f,
                    top = rootHeightPx * 0.42f,
                    right = (rootWidthPx + w) / 2f,
                    bottom = rootHeightPx * 0.42f + h,
                )
            }

            val hasLiveBounds = (validLiveBounds ?: lastValidBoundsForStep) != null
            val targetBounds = validLiveBounds ?: lastValidBoundsForStep ?: defaultFallbackBounds
            val padPx = with(density) { step.spotlightPaddingDp.dp.toPx() }
            val spotlightTarget = Rect(
                left = (targetBounds.left - padPx).coerceIn(4f, (rootWidthPx - 24f).coerceAtLeast(4f)),
                top = (targetBounds.top - padPx).coerceIn(4f, (rootHeightPx - 24f).coerceAtLeast(4f)),
                right = (targetBounds.right + padPx).coerceIn(24f, (rootWidthPx - 4f).coerceAtLeast(24f)),
                bottom = (targetBounds.bottom + padPx).coerceIn(24f, (rootHeightPx - 4f).coerceAtLeast(24f)),
            )

            val animatedSpotlight by animateRectAsState(
                targetValue = spotlightTarget,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "tour_spotlight_rect",
            )

            // Fade pointer smoothly in only once the destination page has loaded and registered bounds
            val pointerVisibilityAlpha by animateFloatAsState(
                targetValue = if (hasLiveBounds) 1f else 0f,
                animationSpec = tween(220),
                label = "tour_pointer_visibility",
            )

            // Subtle breathing halo on spotlight ring
            val haloTransition = rememberInfiniteTransition(label = "tour_halo")
            val haloProgress by haloTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "tour_halo_progress",
            )

            // 1. Scrim + Clear Spotlight Cutout + Accent Outline
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                drawRect(color = Color(0xB4060A14))

                if (hasLiveBounds) {
                    val cornerPx = with(density) { 20.dp.toPx() }
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(animatedSpotlight.left, animatedSpotlight.top),
                        size = Size(animatedSpotlight.width, animatedSpotlight.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        blendMode = BlendMode.Clear,
                    )

                    val expandPx = with(density) { (3f + 4f * haloProgress).dp.toPx() }
                    drawRoundRect(
                        color = palette.accent.copy(alpha = 0.28f + 0.16f * (1f - haloProgress)),
                        topLeft = Offset(animatedSpotlight.left - expandPx, animatedSpotlight.top - expandPx),
                        size = Size(
                            animatedSpotlight.width + expandPx * 2f,
                            animatedSpotlight.height + expandPx * 2f,
                        ),
                        cornerRadius = CornerRadius(cornerPx + expandPx, cornerPx + expandPx),
                        style = Stroke(width = with(density) { 2.dp.toPx() }),
                    )

                    drawRoundRect(
                        color = palette.accent.copy(alpha = 0.92f),
                        topLeft = Offset(animatedSpotlight.left, animatedSpotlight.top),
                        size = Size(animatedSpotlight.width, animatedSpotlight.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = with(density) { 2.4.dp.toPx() }),
                    )
                }
            }

            // 2. Smoothly moving + visibly tapping or horizontal-swiping 3D SVG hand pointer
            val handWidthDp = 68.dp
            val handHeightDp = 72.dp
            val handWidthPx = with(density) { handWidthDp.toPx() }
            val handHeightPx = with(density) { handHeightDp.toPx() }

            val swipeProgress = remember { Animatable(0f) }
            val tapOffsetDp = remember { Animatable(0f) }
            val tapScale = remember { Animatable(1f) }
            val handRotationDeg = remember { Animatable(0f) }
            val touchGlowAlpha = remember { Animatable(0f) }
            val rippleProgress = remember { Animatable(0f) }

            LaunchedEffect(step.id, tourState.stepIndex, hasLiveBounds, lang.isRtl) {
                tapOffsetDp.snapTo(0f)
                tapScale.snapTo(1f)
                handRotationDeg.snapTo(0f)
                touchGlowAlpha.snapTo(0f)
                rippleProgress.snapTo(0f)
                swipeProgress.snapTo(0f)
                registry.dotsMenuSwipeFraction = if (step.gesture == GuidedTourGesture.HORIZONTAL_SWIPE) 0f else null

                if (!hasLiveBounds) return@LaunchedEffect

                // Allow navigated screen to finish rendering and settle before starting demonstration
                delay(340L)

                if (step.gesture == GuidedTourGesture.HORIZONTAL_SWIPE) {
                    val tiltDeg = if (lang.isRtl) 8f else -8f
                    while (true) {
                        // Start at beginning edge of the swipe, slightly poised above the dot menu
                        swipeProgress.snapTo(0f)
                        registry.dotsMenuSwipeFraction = 0f
                        coroutineScope {
                            launch { tapOffsetDp.animateTo(-4f, tween(220, easing = FastOutSlowInEasing)) }
                            launch { tapScale.animateTo(1.03f, tween(220, easing = FastOutSlowInEasing)) }
                            launch { handRotationDeg.animateTo(0f, tween(220)) }
                        }

                        // Touch index finger onto the scrolling dot menu
                        coroutineScope {
                            launch { tapOffsetDp.animateTo(9f, tween(170, easing = FastOutSlowInEasing)) }
                            launch { tapScale.animateTo(0.91f, tween(170, easing = FastOutSlowInEasing)) }
                            launch { touchGlowAlpha.animateTo(1f, tween(170)) }
                            launch { handRotationDeg.animateTo(tiltDeg, tween(180)) }
                        }
                        delay(150L)

                        // Swipe horizontally across the strip while scrolling the actual dot menu in lockstep
                        swipeProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                        ) {
                            registry.dotsMenuSwipeFraction = value
                        }
                        registry.dotsMenuSwipeFraction = 1f

                        // Lift finger gently so users can inspect the newly revealed dots
                        coroutineScope {
                            launch { touchGlowAlpha.animateTo(0f, tween(220)) }
                            launch {
                                tapOffsetDp.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                            launch {
                                tapScale.animateTo(
                                    1f,
                                    spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                            launch { handRotationDeg.animateTo(0f, tween(240)) }
                        }

                        // Pause so the user can see the newly revealed dots/options clearly
                        delay(1300L)

                        // Return strip and hand smoothly back to starting edge for the next loop
                        swipeProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                        ) {
                            registry.dotsMenuSwipeFraction = value
                        }
                        registry.dotsMenuSwipeFraction = 0f
                        delay(420L)
                    }
                } else {
                    while (true) {
                        coroutineScope {
                            launch { tapOffsetDp.animateTo(-5f, tween(240, easing = FastOutSlowInEasing)) }
                            launch { tapScale.animateTo(1.03f, tween(240, easing = FastOutSlowInEasing)) }
                        }
                        coroutineScope {
                            launch { tapOffsetDp.animateTo(13f, tween(165, easing = FastOutSlowInEasing)) }
                            launch { tapScale.animateTo(0.90f, tween(165, easing = FastOutSlowInEasing)) }
                        }
                        coroutineScope {
                            launch {
                                rippleProgress.snapTo(0.05f)
                                rippleProgress.animateTo(1f, tween(520, easing = LinearEasing))
                                rippleProgress.snapTo(0f)
                            }
                            launch {
                                tapOffsetDp.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                            launch {
                                tapScale.animateTo(
                                    1f,
                                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        }
                        delay(620L)
                    }
                }
            }

            val anchorFractionX = if (step.gesture == GuidedTourGesture.HORIZONTAL_SWIPE) {
                val p = swipeProgress.value
                // In LTR: finger touches near right side of strip (0.80f) and swipes left (0.20f)
                // so content glides leftward revealing later dots on the right. Flip in RTL.
                if (lang.isRtl) {
                    0.20f + (0.80f - 0.20f) * p
                } else {
                    0.80f - (0.80f - 0.20f) * p
                }
            } else {
                step.anchorFractionX
            }

            val rawAnchorX = targetBounds.left + targetBounds.width * anchorFractionX
            val rawAnchorY = targetBounds.top + targetBounds.height * step.anchorFractionY
            val clampedAnchor = Offset(
                x = rawAnchorX.coerceIn(
                    handWidthPx * HAND_HOTSPOT_X + 8f,
                    (rootWidthPx - handWidthPx * (1f - HAND_HOTSPOT_X) - 6f).coerceAtLeast(handWidthPx * HAND_HOTSPOT_X + 8f),
                ),
                y = rawAnchorY.coerceIn(
                    handHeightPx * HAND_HOTSPOT_Y + 8f,
                    (rootHeightPx - handHeightPx * 0.72f).coerceAtLeast(handHeightPx * HAND_HOTSPOT_Y + 8f),
                ),
            )

            // Instant tracking during horizontal swipe so finger & scrolled dots remain in lockstep;
            // spring transition between separate stops.
            val animatedAnchor by animateOffsetAsState(
                targetValue = clampedAnchor,
                animationSpec = if (step.gesture == GuidedTourGesture.HORIZONTAL_SWIPE && hasLiveBounds) {
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                } else {
                    spring(dampingRatio = 0.80f, stiffness = 240f)
                },
                label = "tour_hand_anchor",
            )

            val handOffsetPx = with(density) { tapOffsetDp.value.dp.toPx() }

            // Contact indicator / tap ripple at the fingertip touch spot
            if (hasLiveBounds && (rippleProgress.value > 0f || touchGlowAlpha.value > 0.01f)) {
                val contactX = animatedAnchor.x
                val contactY = animatedAnchor.y + with(density) { 8.dp.toPx() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (touchGlowAlpha.value > 0.01f) {
                        val gAlpha = touchGlowAlpha.value * 0.75f
                        drawCircle(
                            color = palette.accent.copy(alpha = gAlpha * 0.32f),
                            radius = with(density) { 15.dp.toPx() },
                            center = Offset(contactX, contactY),
                        )
                        drawCircle(
                            color = palette.accent.copy(alpha = gAlpha),
                            radius = with(density) { 15.dp.toPx() },
                            center = Offset(contactX, contactY),
                            style = Stroke(width = with(density) { 2.dp.toPx() }),
                        )
                    }
                    if (rippleProgress.value > 0f) {
                        val rProg = rippleProgress.value
                        val maxRadius = with(density) { 26.dp.toPx() }
                        val minRadius = with(density) { 6.dp.toPx() }
                        val radius = minRadius + (maxRadius - minRadius) * rProg
                        val alpha = (1f - rProg).coerceIn(0f, 1f) * 0.72f
                        drawCircle(
                            color = palette.accent.copy(alpha = alpha * 0.35f),
                            radius = radius,
                            center = Offset(contactX, contactY),
                        )
                        drawCircle(
                            color = palette.accent.copy(alpha = alpha),
                            radius = radius,
                            center = Offset(contactX, contactY),
                            style = Stroke(width = with(density) { 2.2.dp.toPx() }),
                        )
                    }
                }
            }

            val handTopLeft = IntOffset(
                x = (animatedAnchor.x - handWidthPx * HAND_HOTSPOT_X).roundToInt(),
                y = (animatedAnchor.y - handHeightPx * HAND_HOTSPOT_Y + handOffsetPx).roundToInt(),
            )

            Image(
                painter = painterResource(id = R.drawable.ic_guided_tour_hand),
                contentDescription = DhikrTranslations.ui(
                    "tour_hand_cd",
                    lang,
                    stringResource(R.string.tour_hand_cd),
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset { handTopLeft }
                    .size(width = handWidthDp, height = handHeightDp)
                    .graphicsLayer {
                        alpha = if (hasLiveBounds) pointerVisibilityAlpha else 0.02f
                        scaleX = tapScale.value
                        scaleY = tapScale.value
                        rotationZ = handRotationDeg.value
                        transformOrigin = TransformOrigin(HAND_HOTSPOT_X, HAND_HOTSPOT_Y)
                    }
                    .testTag("guided_tour_hand"),
            )

            // 3. Dynamic explanation card placed opposite the target so controls stay visible
            val showCardAtBottom = targetBounds.center.y < rootHeightPx * 0.52f
            val cardAlignment = if (showCardAtBottom) Alignment.BottomCenter else Alignment.TopCenter

            val stepFmtDefault = stringResource(R.string.tour_step_fmt)
            val skipDefault = stringResource(R.string.tour_skip)
            val backDefault = stringResource(R.string.tour_back)
            val finishDefault = stringResource(R.string.tour_finish)
            val nextDefault = stringResource(R.string.tour_next)
            val stepTitleDefault = stringResource(step.titleRes)
            val stepBodyDefault = stringResource(step.bodyRes)

            CompositionLocalProvider(
                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Box(
                    modifier = Modifier
                        .align(cardAlignment)
                        .fillMaxWidth()
                        .then(
                            if (showCardAtBottom) Modifier.navigationBarsPadding()
                            else Modifier.statusBarsPadding()
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val isLastStep = tourState.stepIndex >= tourState.totalSteps - 1
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .testTag("guided_tour_card"),
                        shape = RoundedCornerShape(24.dp),
                        containerColor = palette.cardBgElevated.copy(alpha = 0.97f),
                        borderColor = palette.accent.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TouchApp,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        AutoSizeText(
                                            text = DhikrTranslations.uiFormat(
                                                "tour_step_fmt",
                                                lang,
                                                stepFmtDefault,
                                                tourState.stepIndex + 1,
                                                tourState.totalSteps,
                                            ),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accent,
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = onSkip,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("guided_tour_skip_button"),
                                ) {
                                    AutoSizeText(
                                        text = DhikrTranslations.ui("tour_skip", lang, skipDefault),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        minFontSize = 10.sp,
                                    )
                                }
                            }

                            AutoSizeText(
                                text = DhikrTranslations.ui(step.titleKey, lang, stepTitleDefault),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 2,
                                minFontSize = 14.sp,
                            )

                            Text(
                                text = DhikrTranslations.ui(step.bodyKey, lang, stepBodyDefault),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = palette.secondaryText,
                            )

                            Spacer(Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(tourState.totalSteps) { idx ->
                                        val active = idx == tourState.stepIndex
                                        Box(
                                            modifier = Modifier
                                                .size(
                                                    width = if (active) 18.dp else 6.dp,
                                                    height = 6.dp,
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) palette.accent
                                                    else palette.mutedText.copy(alpha = 0.34f),
                                                ),
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (tourState.stepIndex > 0) {
                                        TextButton(
                                            onClick = onPrevious,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("guided_tour_prev_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = null,
                                                tint = palette.secondaryText,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            AutoSizeText(
                                                text = DhikrTranslations.ui("tour_back", lang, backDefault),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.secondaryText,
                                                maxLines = 1,
                                                minFontSize = 10.sp,
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { if (isLastStep) onFinish() else onNext() },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("guided_tour_next_button"),
                                    ) {
                                        AutoSizeText(
                                            text = if (isLastStep) {
                                                DhikrTranslations.ui("tour_finish", lang, finishDefault)
                                            } else {
                                                DhikrTranslations.ui("tour_next", lang, nextDefault)
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.onAccent,
                                            maxLines = 1,
                                            minFontSize = 10.sp,
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = if (isLastStep) {
                                                Icons.Rounded.Check
                                            } else {
                                                Icons.AutoMirrored.Rounded.ArrowForward
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
