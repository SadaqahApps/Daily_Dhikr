package com.example.ui.tour

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.R
import com.example.data.model.DhikrCategory
import com.example.ui.navigation.AppRoute

/**
 * Semantic targets highlighted during the interactive 3D-hand guided tour.
 * All positions are measured live via [Modifier.tourTarget] (`boundsInRoot()`) so
 * the spotlight and pointing hand adapt dynamically across screen sizes, foldables,
 * tablets, and RTL layouts.
 */
enum class GuidedTourTargetId {
    HOME_START_DAILY,
    READER_COUNTER,
    READER_DOTS_MAP,
    READER_AUDIO,
    MANAGE_DHIKR_CARD,
    CUSTOM_DHIKR_ADD,
}

enum class GuidedTourGesture {
    TAP,
    HORIZONTAL_SWIPE,
}

data class GuidedTourStep(
    val id: GuidedTourTargetId,
    val titleKey: String,
    @StringRes val titleRes: Int,
    val bodyKey: String,
    @StringRes val bodyRes: Int,
    val route: AppRoute,
    val gesture: GuidedTourGesture = GuidedTourGesture.TAP,
    val anchorFractionX: Float = 0.50f,
    val anchorFractionY: Float = 0.50f,
    val spotlightPaddingDp: Float = 10f,
)

data class GuidedTourState(
    val isActive: Boolean = false,
    val stepIndex: Int = 0,
    val isManualReplay: Boolean = false,
    val steps: List<GuidedTourStep> = GuidedTourSteps,
) {
    val currentStep: GuidedTourStep?
        get() = if (isActive) steps.getOrNull(stepIndex) else null

    val totalSteps: Int
        get() = steps.size
}

val GuidedTourSteps: List<GuidedTourStep> = listOf(
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_START_DAILY,
        titleKey = "tour_stop_home_title",
        titleRes = R.string.tour_stop_home_title,
        bodyKey = "tour_stop_home_body",
        bodyRes = R.string.tour_stop_home_body,
        route = AppRoute.Home,
        gesture = GuidedTourGesture.TAP,
        anchorFractionX = 0.52f,
        anchorFractionY = 0.54f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_COUNTER,
        titleKey = "tour_stop_counter_title",
        titleRes = R.string.tour_stop_counter_title,
        bodyKey = "tour_stop_counter_body",
        bodyRes = R.string.tour_stop_counter_body,
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        gesture = GuidedTourGesture.TAP,
        anchorFractionX = 0.50f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_DOTS_MAP,
        titleKey = "tour_stop_dots_title",
        titleRes = R.string.tour_stop_dots_title,
        bodyKey = "tour_stop_dots_body",
        bodyRes = R.string.tour_stop_dots_body,
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        gesture = GuidedTourGesture.HORIZONTAL_SWIPE,
        anchorFractionX = 0.50f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 8f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_AUDIO,
        titleKey = "tour_stop_audio_title",
        titleRes = R.string.tour_stop_audio_title,
        bodyKey = "tour_stop_audio_body",
        bodyRes = R.string.tour_stop_audio_body,
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        gesture = GuidedTourGesture.TAP,
        anchorFractionX = 0.14f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.MANAGE_DHIKR_CARD,
        titleKey = "tour_stop_manage_title",
        titleRes = R.string.tour_stop_manage_title,
        bodyKey = "tour_stop_manage_body",
        bodyRes = R.string.tour_stop_manage_body,
        route = AppRoute.ManageDhikr(DhikrCategory.MORNING),
        gesture = GuidedTourGesture.TAP,
        anchorFractionX = 0.36f,
        anchorFractionY = 0.58f,
        spotlightPaddingDp = 8f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.CUSTOM_DHIKR_ADD,
        titleKey = "tour_stop_collections_title",
        titleRes = R.string.tour_stop_collections_title,
        bodyKey = "tour_stop_collections_body",
        bodyRes = R.string.tour_stop_collections_body,
        route = AppRoute.Collections,
        gesture = GuidedTourGesture.TAP,
        anchorFractionX = 0.50f,
        anchorFractionY = 0.54f,
        spotlightPaddingDp = 10f,
    ),
)

/**
 * Live coordinate registry mapping [GuidedTourTargetId] to its current window-root [Rect],
 * plus an optional synchronized horizontal swipe fraction (`0f..1f`) when the tour is
 * demonstrating the scrolling dot menu gesture.
 */
class TourTargetRegistry {
    private val boundsMap = mutableStateMapOf<GuidedTourTargetId, Rect>()
    private val ownerTokens = mutableMapOf<GuidedTourTargetId, Any>()

    var dotsMenuSwipeFraction by mutableStateOf<Float?>(null)

    fun register(id: GuidedTourTargetId, bounds: Rect, token: Any) {
        if (bounds.width <= 1f || bounds.height <= 1f) return
        ownerTokens[id] = token
        boundsMap[id] = bounds
    }

    fun unregister(id: GuidedTourTargetId, token: Any) {
        if (ownerTokens[id] === token) {
            ownerTokens.remove(id)
            boundsMap.remove(id)
        }
    }

    fun boundsFor(id: GuidedTourTargetId?): Rect? = if (id == null) null else boundsMap[id]
}

val LocalTourRegistry = staticCompositionLocalOf<TourTargetRegistry?> { null }

/**
 * Registers this composable's live screen bounds in [LocalTourRegistry] whenever [enabled] is true.
 */
@Composable
fun Modifier.tourTarget(
    id: GuidedTourTargetId,
    enabled: Boolean = true,
): Modifier {
    val registry = LocalTourRegistry.current ?: return this
    if (!enabled) return this
    return composed {
        val token = remember(id) { Any() }
        DisposableEffect(registry, id) {
            onDispose { registry.unregister(id, token) }
        }
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(id, coords.boundsInRoot(), token)
            }
        }
    }
}
