package com.example.ui.tour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrCategory
import com.example.data.translations.DhikrTranslations
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.ManageDhikrRowCard
import com.example.ui.screens.ManageTahlilTargetPill
import com.example.ui.screens.ONE_TAP_CATEGORY_OPTIONS
import com.example.ui.screens.OneTapCompleteBannerButton
import com.example.ui.screens.OneTapCompleteSetupDialogCard
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ManageSubPhase {
    NAVIGATE_FROM_SETTINGS,
    REORDER_DRAG_DROP,
    REPETITION_COUNT,
    ONE_TAP_POPUP,
}

/**
 * Section 2 — Manage Adhkar overlay choreography:
 * A. Brief navigation demonstration: Home (Settings button) -> Settings (Manage Daily Dhikr Lists) -> ManageDhikrScreen.
 * B. Drag-and-drop reordering of adhkar tiles using the handle under the row number (reusing [ManageDhikrRowCard], nothing persisted).
 * C. Changing repetition count (10× -> 100×) reusing [ManageTahlilTargetPill].
 * D. Opening the top 1-tap complete setup button and configuring Category + Dhikr ("All" or individual)
 *    inside the reused [OneTapCompleteSetupDialogCard] with isolated temporary state.
 */
@Composable
fun ManageAdhkarTourDemo(
    runToken: Int,
    driver: TourDemoDriver,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    rootWidthPx: Float,
    rootHeightPx: Float,
    overlayOrigin: Offset = Offset.Zero,
    onNavigateSubRoute: (AppRoute) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }

    val morningBuiltIn = remember { BuiltInDhikrs.byCategory(DhikrCategory.MORNING) }
    val eveningBuiltIn = remember { BuiltInDhikrs.byCategory(DhikrCategory.EVENING) }
    val bedtimeBuiltIn = remember { BuiltInDhikrs.byCategory(DhikrCategory.BEDTIME) }
    val targetRowPair = remember(morningBuiltIn) {
        val idx = morningBuiltIn.indexOfFirst { it.id == "m_la_ilaha_10" }.takeIf { it >= 0 } ?: 0
        idx to morningBuiltIn[idx]
    }

    var phase by remember(runToken) { mutableStateOf(ManageSubPhase.NAVIGATE_FROM_SETTINGS) }
    var dragFraction by remember(runToken) { mutableFloatStateOf(0f) }
    var dragSwapped by remember(runToken) { mutableStateOf(false) }
    var activeDragLiftPx by remember(runToken) { mutableFloatStateOf(with(density) { 58.dp.toPx() }) }
    var showTemp100xBadge by remember(runToken) { mutableStateOf(false) }

    // Isolated temporary state for the 1-tap complete popup demonstration
    var showSimOneTapDialog by remember(runToken) { mutableStateOf(false) }
    var simCategory by remember(runToken) { mutableStateOf(DhikrCategory.MORNING) }
    var simCatMenuOpen by remember(runToken) { mutableStateOf(false) }
    var simDhikrMenuOpen by remember(runToken) { mutableStateOf(false) }
    var simSelectedDhikrIds by remember(runToken) { mutableStateOf<Set<String>>(emptySet()) }
    var simSavedBannerCount by remember(runToken) { mutableStateOf<Int?>(null) }
    val dialogBounds = remember(runToken) { mutableStateMapOf<String, Rect>() }

    val navCaption = DhikrTranslations.ui(
        "tour_manage_nav_caption",
        lang,
        stringResource(R.string.tour_manage_nav_caption),
    )
    val reorderCaption = DhikrTranslations.ui(
        "tour_manage_reorder_caption",
        lang,
        stringResource(R.string.tour_manage_reorder_caption),
    )
    val countCaption = DhikrTranslations.ui(
        "tour_manage_count_caption",
        lang,
        stringResource(R.string.tour_manage_count_caption),
    )
    val oneTapOpenCaption = DhikrTranslations.ui(
        "tour_manage_one_tap_caption",
        lang,
        stringResource(R.string.tour_manage_one_tap_caption),
    )
    val oneTapPopupCaption = DhikrTranslations.ui(
        "tour_manage_tap_counter_caption",
        lang,
        stringResource(R.string.tour_manage_tap_counter_caption),
    )

    val simCategoryItems = remember(simCategory, morningBuiltIn, eveningBuiltIn, bedtimeBuiltIn) {
        when (simCategory) {
            DhikrCategory.EVENING -> eveningBuiltIn
            DhikrCategory.BEDTIME -> bedtimeBuiltIn
            else -> morningBuiltIn
        }
    }
    val simCategoryCounts = remember(simCategory, simSelectedDhikrIds, morningBuiltIn, eveningBuiltIn, bedtimeBuiltIn) {
        ONE_TAP_CATEGORY_OPTIONS.associate { opt ->
            val total = when (opt.category) {
                DhikrCategory.MORNING -> morningBuiltIn.size
                DhikrCategory.EVENING -> eveningBuiltIn.size
                DhikrCategory.BEDTIME -> bedtimeBuiltIn.size
                else -> 6
            }
            opt.category to (0 to total)
        }
    }

    LaunchedEffect(runToken, lang.isRtl) {
        driver.resetVisuals()
        phase = ManageSubPhase.NAVIGATE_FROM_SETTINGS
        dragFraction = 0f
        dragSwapped = false
        showTemp100xBadge = false
        showSimOneTapDialog = false
        simCategory = DhikrCategory.MORNING
        simCatMenuOpen = false
        simDhikrMenuOpen = false
        simSelectedDhikrIds = emptySet()
        simSavedBannerCount = null
        dialogBounds.clear()

        // ── 2A: Brief Navigation Home -> Settings -> Manage Adhkar ───────────
        onNavigateSubRoute(AppRoute.Home)
        driver.preferCardAtTop = false
        driver.captionText = navCaption
        val homeSettingsBounds = awaitSettledRect(timeoutMs = 1200L) {
            registry.boundsFor(GuidedTourTargetId.HOME_SETTINGS)
        } ?: Rect(rootWidthPx * 0.04f, rootHeightPx * 0.06f, rootWidthPx * 0.16f, rootHeightPx * 0.13f)
        driver.spotlightRect = homeSettingsBounds.padded(padPx, rootWidthPx, rootHeightPx)
        driver.spotlightCornerDp = 24f
        driver.performTap(homeSettingsBounds.center)

        onNavigateSubRoute(AppRoute.Settings)
        val settingsManageBounds = awaitSettledRect(timeoutMs = 1200L) {
            registry.boundsFor(GuidedTourTargetId.SETTINGS_MANAGE_DHIKR)
        } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.14f, rootWidthPx * 0.95f, rootHeightPx * 0.24f)
        driver.spotlightRect = settingsManageBounds.padded(padPx, rootWidthPx, rootHeightPx)
        driver.spotlightCornerDp = 20f
        driver.performTap(settingsManageBounds.center)

        // Enter actual Manage Adhkar screen and wait for auto-scroll to m_la_ilaha_10 to settle completely
        onNavigateSubRoute(AppRoute.ManageDhikr(DhikrCategory.MORNING))
        awaitSettledRect(timeoutMs = 1800L, settleDelayMs = 48L) {
            val card = registry.boundsFor(GuidedTourTargetId.MANAGE_DHIKR_CARD)
            val handle = registry.boundsFor(GuidedTourTargetId.MANAGE_DRAG_HANDLE)
            val target100 = registry.boundsFor(GuidedTourTargetId.MANAGE_TAHLIL_100)
            val banner = registry.boundsFor(GuidedTourTargetId.MANAGE_ONE_TAP_BUTTON)
            if (card != null && handle != null && target100 != null && banner != null) card else null
        }

        while (true) {
            // ── 2B: Drag-and-drop Tile Reordering (handle under number badge) ─
            phase = ManageSubPhase.REORDER_DRAG_DROP
            showSimOneTapDialog = false
            simSavedBannerCount = null
            driver.captionText = reorderCaption
            dragFraction = 0f
            dragSwapped = false

            val cardBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.MANAGE_DHIKR_CARD)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.36f, rootWidthPx * 0.95f, rootHeightPx * 0.58f)
            val handleBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.MANAGE_DRAG_HANDLE)
            } ?: Rect(cardBounds.left + 8f, cardBounds.top + 44f, cardBounds.left + 56f, cardBounds.top + 92f)

            val placeAtTop = cardBounds.center.y > rootHeightPx * 0.44f
            driver.preferCardAtTop = placeAtTop
            driver.spotlightRect = cardBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 20f

            val desiredLiftPx = with(density) { 58.dp.toPx() }
            val dragFrom = handleBounds.center
            val minRootY = overlayOrigin.y + rootHeightPx * 0.18f
            val clampedLiftPx = (dragFrom.y - minRootY).coerceIn(20f, desiredLiftPx)
            activeDragLiftPx = clampedLiftPx
            val dragTo = Offset(dragFrom.x, dragFrom.y - clampedLiftPx)

            driver.performContinuousDrag(
                from = dragFrom,
                to = dragTo,
                durationMs = 980,
                tiltDeg = -5f,
            ) { f -> dragFraction = f }
            dragSwapped = true
            delay(1000L)
            dragFraction = 0f
            dragSwapped = false
            delay(460L)

            // ── 2C: Changing Repetition Count (10× -> 100×) ──────────────────
            phase = ManageSubPhase.REPETITION_COUNT
            driver.captionText = countCaption
            showTemp100xBadge = false
            val target100Bounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.MANAGE_TAHLIL_100)
            } ?: cardBounds
            driver.preferCardAtTop = target100Bounds.center.y > rootHeightPx * 0.44f
            driver.spotlightRect = target100Bounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 22f

            driver.performTap(target100Bounds.center)
            showTemp100xBadge = true
            delay(1250L)
            showTemp100xBadge = false

            // ── 2D: Top 1-Tap Complete Button -> Setup Popup Dialog ──────────
            phase = ManageSubPhase.ONE_TAP_POPUP
            simCategory = DhikrCategory.MORNING
            simCatMenuOpen = false
            simDhikrMenuOpen = false
            simSelectedDhikrIds = emptySet()
            simSavedBannerCount = null
            dialogBounds.clear()

            val oneTapBannerBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.MANAGE_ONE_TAP_BUTTON)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.16f, rootWidthPx * 0.95f, rootHeightPx * 0.23f)
            driver.preferCardAtTop = false
            driver.captionText = oneTapOpenCaption
            driver.spotlightRect = oneTapBannerBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 16f
            driver.performTap(oneTapBannerBounds.center)

            // Show the exact production popup dialog card with isolated state
            showSimOneTapDialog = true
            driver.spotlightRect = null
            driver.captionText = oneTapPopupCaption
            val catTriggerBounds = awaitSettledRect(timeoutMs = 1000L) {
                dialogBounds["category_trigger"]
            }

            // Open Category dropdown and choose Evening
            catTriggerBounds?.let { trigger ->
                driver.performTap(trigger.center)
                dialogBounds.remove("cat_option_evening")
                simCatMenuOpen = true
                awaitSettledRect(timeoutMs = 800L) {
                    dialogBounds["cat_option_evening"]
                }?.let { optBounds ->
                    driver.performTap(optBounds.center)
                }
                simCategory = DhikrCategory.EVENING
                simCatMenuOpen = false
                delay(520L)
            }

            // Open Dhikr dropdown (initially unchecked), tap All to check every item, then tap Apply
            awaitSettledRect(timeoutMs = 800L) {
                dialogBounds["dhikr_trigger"]
            }?.let { trigger ->
                driver.performTap(trigger.center)
                dialogBounds.remove("dhikr_option_all")
                simDhikrMenuOpen = true
                awaitSettledRect(timeoutMs = 800L) {
                    dialogBounds["dhikr_option_all"]
                }?.let { allBounds ->
                    driver.performTap(allBounds.center)
                }
                simSelectedDhikrIds = eveningBuiltIn.map { it.id }.toSet()
                delay(900L)
                simDhikrMenuOpen = false
                delay(460L)
            }

            // Tap Apply directly (checked items become 1-tap complete)
            awaitSettledRect(timeoutMs = 800L) {
                dialogBounds["apply_button"]
            }?.let { applyBounds ->
                driver.performTap(applyBounds.center)
            }

            // Close simulated popup and briefly preview the updated top banner count
            showSimOneTapDialog = false
            simSavedBannerCount = eveningBuiltIn.size
            driver.spotlightRect = oneTapBannerBounds.padded(padPx, rootWidthPx, rootHeightPx)
            delay(1750L)
            simSavedBannerCount = null
        }
    }

    // ── Overlay Visual Simulations (Reusing Production Components) ───────────
    val anchorCard = (registry.boundsFor(GuidedTourTargetId.MANAGE_DHIKR_CARD)
        ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.36f, rootWidthPx * 0.95f, rootHeightPx * 0.58f))
        .translate(-overlayOrigin.x, -overlayOrigin.y)

    // 2B: Exact ManageDhikrRowCard floating during drag-and-drop reorder
    if (phase == ManageSubPhase.REORDER_DRAG_DROP && (dragFraction > 0.02f || dragSwapped)) {
        val currentOffsetY = if (dragSwapped) -activeDragLiftPx else -activeDragLiftPx * dragFraction
        val (rowIndex, rowItem) = targetRowPair
        ManageDhikrRowCard(
            item = rowItem,
            index = rowIndex,
            lang = lang,
            enabled = true,
            isDragging = true,
            morningTahlilTargetCount = 10,
            assignedLabel = null,
            onToggleEnabled = {},
            onSetMorningTahlilTarget = {},
            dragHandleModifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent.copy(alpha = 0.18f))
                .minimumInteractiveComponentSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            enableTourTargets = false,
            enableTestTags = false,
            containerColor = palette.cardBgElevated.copy(alpha = 1f),
            modifier = Modifier
                .absoluteOffset {
                    IntOffset(
                        x = anchorCard.left.roundToInt(),
                        y = (anchorCard.top + currentOffsetY).roundToInt(),
                    )
                }
                .width(with(density) { anchorCard.width.toDp() })
                .graphicsLayer {
                    scaleX = if (dragSwapped) 1f else 1.02f
                    scaleY = if (dragSwapped) 1f else 1.02f
                    shadowElevation = 14.dp.toPx()
                }
                .testTag("tour_sim_drag_tile"),
        )
    }

    // 2C: Exact ManageTahlilTargetPill (100× selected) overlaid on MANAGE_TAHLIL_100
    AnimatedVisibility(
        visible = phase == ManageSubPhase.REPETITION_COUNT && showTemp100xBadge,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val target100 = registry.boundsFor(GuidedTourTargetId.MANAGE_TAHLIL_100)
            ?.translate(-overlayOrigin.x, -overlayOrigin.y)
        if (target100 != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
                Box(
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset(target100.left.roundToInt(), target100.top.roundToInt())
                        },
                ) {
                    ManageTahlilTargetPill(
                        option = 100,
                        selected = true,
                        onClick = {},
                        modifier = Modifier
                            .size(
                                width = with(density) { target100.width.toDp() },
                                height = with(density) { target100.height.toDp() },
                            )
                            .testTag("tour_sim_100x_pill"),
                    )
                }
            }
        }
    }

    // 2D: Updated OneTapCompleteBannerButton preview after applying in isolated state
    AnimatedVisibility(
        visible = phase == ManageSubPhase.ONE_TAP_POPUP && simSavedBannerCount != null,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val bannerBounds = registry.boundsFor(GuidedTourTargetId.MANAGE_ONE_TAP_BUTTON)
            ?.translate(-overlayOrigin.x, -overlayOrigin.y)
        if (bannerBounds != null && simSavedBannerCount != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
                Box(
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset(bannerBounds.left.roundToInt(), bannerBounds.top.roundToInt())
                        },
                ) {
                    OneTapCompleteBannerButton(
                        activeCount = simSavedBannerCount ?: 0,
                        lang = lang,
                        onClick = {},
                        containerColor = palette.cardBgElevated.copy(alpha = 1f),
                        modifier = Modifier
                            .width(with(density) { bannerBounds.width.toDp() })
                            .testTag("tour_sim_one_tap_banner"),
                    )
                }
            }
        }
    }

    // 2D: Exact OneTapCompleteSetupDialogCard overlaid with isolated demo state
    AnimatedVisibility(
        visible = phase == ManageSubPhase.ONE_TAP_POPUP && showSimOneTapDialog,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 148.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            OneTapCompleteSetupDialogCard(
                selectedCategory = simCategory,
                categoryItems = simCategoryItems,
                categoryCounts = simCategoryCounts,
                selectedDhikrIds = simSelectedDhikrIds,
                oneTapEnabledIds = emptySet(),
                lang = lang,
                forcedInlineCategoryMenu = simCatMenuOpen,
                forcedInlineDhikrMenu = simDhikrMenuOpen,
                enableTestTags = false,
                onTourElementBounds = { key, rect ->
                    dialogBounds[key] = rect
                },
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("tour_sim_one_tap_dialog"),
            )
        }
    }
}
