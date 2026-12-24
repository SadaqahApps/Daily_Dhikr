package com.example.ui.tour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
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
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDhikrPalette
import kotlin.math.roundToInt

// Exact normalized index fingertip contact point inside ic_guided_tour_hand.xml
// (viewportWidth=96, viewportHeight=100; finger center X=39.0, fingertip contact Y=11.0)
private const val HAND_HOTSPOT_X = 39f / 96f
private const val HAND_HOTSPOT_Y = 11f / 100f

@Composable
fun GuidedTourOverlay(
    tourState: GuidedTourState,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onNavigateSubRoute: (AppRoute) -> Unit = {},
    onStopDemoAudio: () -> Unit = {},
) {
    BackHandler(enabled = tourState.isActive) {
        onStopDemoAudio()
        onSkip()
    }

    AnimatedVisibility(
        visible = tourState.isActive && tourState.currentSection != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
    ) {
        val section = tourState.currentSection ?: return@AnimatedVisibility
        val palette = LocalDhikrPalette.current
        val density = LocalDensity.current
        val focusManager = LocalFocusManager.current
        val driver = remember(tourState.sectionIndex, tourState.runToken) { TourDemoDriver() }

        DisposableEffect(section, tourState.runToken) {
            onDispose {
                if (section == GuidedTourSection.MORNING_ADHKAR) {
                    onStopDemoAudio()
                }
            }
        }

        var overlayOrigin by remember { mutableStateOf(Offset.Zero) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        overlayOrigin = coords.positionInRoot()
                    }
                }
                .pointerInput(tourState.sectionIndex, tourState.runToken) {
                    // Absorb background touches cleanly while tour overlay is shown
                    detectTapGestures { }
                }
                .testTag("guided_tour_overlay"),
        ) {
            val rootWidthPx = with(density) { maxWidth.toPx() }
            val rootHeightPx = with(density) { maxHeight.toPx() }

            val rawSpotlight = driver.spotlightRect?.translate(-overlayOrigin.x, -overlayOrigin.y)
            val targetSpotlight = rawSpotlight ?: Rect(
                left = rootWidthPx * 0.12f,
                top = rootHeightPx * 0.36f,
                right = rootWidthPx * 0.88f,
                bottom = rootHeightPx * 0.56f,
            )

            val animatedSpotlight by animateRectAsState(
                targetValue = targetSpotlight,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "tour_spotlight_rect",
            )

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

            // 1. Transparent spotlight scrim preserving the live application screen underneath
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                drawRect(color = Color(0xA6060A14))

                if (driver.spotlightRect != null) {
                    val cornerPx = with(density) { driver.spotlightCornerDp.dp.toPx() }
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

            // 2 & 3. Physical TopLeft container so all boundsInRoot()-driven absoluteOffsets stay un-mirrored in RTL
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
            when (section) {
                GuidedTourSection.MORNING_ADHKAR -> MorningAdhkarTourDemo(
                    runToken = tourState.runToken,
                    driver = driver,
                    registry = registry,
                    lang = lang,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    overlayOrigin = overlayOrigin,
                    onNavigateSubRoute = onNavigateSubRoute,
                    onStopDemoAudio = onStopDemoAudio,
                )

                GuidedTourSection.MANAGE_ADHKAR -> ManageAdhkarTourDemo(
                    runToken = tourState.runToken,
                    driver = driver,
                    registry = registry,
                    lang = lang,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    overlayOrigin = overlayOrigin,
                    onNavigateSubRoute = onNavigateSubRoute,
                )

                GuidedTourSection.CUSTOM_FOLDERS_DHIKR -> CollectionsFoldersTourDemo(
                    runToken = tourState.runToken,
                    driver = driver,
                    registry = registry,
                    lang = lang,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    overlayOrigin = overlayOrigin,
                    onNavigateSubRoute = onNavigateSubRoute,
                )

                GuidedTourSection.BOOKMARKS -> BookmarksTourDemo(
                    runToken = tourState.runToken,
                    driver = driver,
                    registry = registry,
                    lang = lang,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    overlayOrigin = overlayOrigin,
                    onNavigateSubRoute = onNavigateSubRoute,
                )

                GuidedTourSection.SEARCH_ADHKAR -> SearchAdhkarTourDemo(
                    runToken = tourState.runToken,
                    driver = driver,
                    registry = registry,
                    lang = lang,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    overlayOrigin = overlayOrigin,
                    onNavigateSubRoute = onNavigateSubRoute,
                )
            }

            // 3. Touch glow / tap ripple & preserved 3D SVG pointing hand (matching exact 96:100 aspect)
            val handWidthDp = 68.dp
            val handHeightDp = (68f * 100f / 96f).dp
            val handWidthPx = with(density) { handWidthDp.toPx() }
            val handHeightPx = with(density) { handHeightDp.toPx() }

            val localHandX = driver.handX.value - overlayOrigin.x
            val localHandY = driver.handY.value - overlayOrigin.y

            val tipMarginPx = with(density) { 8.dp.toPx() }
            val minClampX = tipMarginPx
            val maxClampX = (rootWidthPx - tipMarginPx).coerceAtLeast(minClampX)
            val clampedX = localHandX.coerceIn(minClampX, maxClampX)

            val minClampY = tipMarginPx
            val maxClampY = (rootHeightPx - tipMarginPx).coerceAtLeast(minClampY)
            val clampedY = localHandY.coerceIn(minClampY, maxClampY)
            val handOffsetPx = with(density) { driver.tapDepthDp.value.dp.toPx() }

            if (driver.handVisible && (driver.rippleProgress.value > 0f || driver.touchGlowAlpha.value > 0.01f)) {
                val contactX = clampedX
                val contactY = clampedY + handOffsetPx
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glowAlpha = driver.touchGlowAlpha.value
                    if (glowAlpha > 0.01f) {
                        val gAlpha = glowAlpha * 0.75f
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
                    val rProg = driver.rippleProgress.value
                    if (rProg > 0f) {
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
                x = (clampedX - handWidthPx * HAND_HOTSPOT_X).roundToInt(),
                y = (clampedY - handHeightPx * HAND_HOTSPOT_Y + handOffsetPx).roundToInt(),
            )

            Image(
                painter = painterResource(id = R.drawable.ic_guided_tour_hand),
                contentDescription = DhikrTranslations.ui(
                    "tour_hand_cd",
                    lang,
                    stringResource(R.string.tour_hand_cd),
                ),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .absoluteOffset { handTopLeft }
                    .size(width = handWidthDp, height = handHeightDp)
                    .graphicsLayer {
                        alpha = if (driver.handVisible) 1f else 0.02f
                        scaleX = driver.handScale.value
                        scaleY = driver.handScale.value
                        rotationZ = driver.handRotationDeg.value
                        transformOrigin = TransformOrigin(HAND_HOTSPOT_X, HAND_HOTSPOT_Y)
                    }
                    .testTag("guided_tour_hand"),
            )
            }

            // 4. Concise Caption + Major Section Navigation Bar (Back / Next or Finish)
            val cardAlignment = if (driver.preferCardAtTop) Alignment.TopCenter else Alignment.BottomCenter
            val sectionFmtDefault = stringResource(R.string.tour_section_fmt)
            val skipDefault = stringResource(R.string.tour_skip)
            val backDefault = stringResource(R.string.tour_back)
            val finishDefault = stringResource(R.string.tour_finish_btn)
            val nextDefault = stringResource(R.string.tour_next)
            val sectionTitleDefault = stringResource(section.titleRes)

            CompositionLocalProvider(
                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                Box(
                    modifier = Modifier
                        .align(cardAlignment)
                        .fillMaxWidth()
                        .then(
                            if (driver.preferCardAtTop) Modifier.statusBarsPadding()
                            else Modifier.navigationBarsPadding(),
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .testTag("guided_tour_card"),
                        shape = RoundedCornerShape(24.dp),
                        containerColor = palette.cardBgElevated.copy(alpha = 1f),
                        borderColor = palette.accent.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                                "tour_section_fmt",
                                                lang,
                                                sectionFmtDefault,
                                                tourState.sectionIndex + 1,
                                                tourState.totalSections,
                                            ),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accent,
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        onStopDemoAudio()
                                        onSkip()
                                    },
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
                                text = DhikrTranslations.ui(section.titleKey, lang, sectionTitleDefault),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 1,
                                minFontSize = 14.sp,
                            )

                            Text(
                                text = driver.captionText.ifBlank {
                                    DhikrTranslations.ui(
                                        tourState.currentStep?.bodyKey ?: "tour_morning_swipe_caption",
                                        lang,
                                        "",
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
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
                                    repeat(tourState.totalSections) { idx ->
                                        val active = idx == tourState.sectionIndex
                                        Box(
                                            modifier = Modifier
                                                .size(width = if (active) 20.dp else 6.dp, height = 6.dp)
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
                                    val backEnabled = !tourState.isFirstSection
                                    TextButton(
                                        onClick = onPrevious,
                                        enabled = backEnabled,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .alpha(if (backEnabled) 1f else 0.38f)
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

                                    Button(
                                        onClick = {
                                            if (tourState.isLastSection) {
                                                focusManager.clearFocus(force = true)
                                                onFinish()
                                            } else {
                                                onNext()
                                            }
                                        },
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
                                            text = if (tourState.isLastSection) {
                                                DhikrTranslations.ui("tour_finish_btn", lang, finishDefault)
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
                                            imageVector = if (tourState.isLastSection) {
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
