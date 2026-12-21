package com.example.ui.tour

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
    HOME_COLLECTIONS,
}

data class GuidedTourStep(
    val id: GuidedTourTargetId,
    val titleKey: String,
    val defaultTitle: String,
    val bodyKey: String,
    val defaultBody: String,
    val route: AppRoute,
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
        defaultTitle = "Start Your Daily Adhkar",
        bodyKey = "tour_stop_home_body",
        defaultBody = "Tap Start or choose Morning, Evening, or Bedtime below to begin your daily remembrances and build your streak.",
        route = AppRoute.Home,
        anchorFractionX = 0.52f,
        anchorFractionY = 0.54f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_COUNTER,
        titleKey = "tour_stop_counter_title",
        defaultTitle = "Count & Track Progress",
        bodyKey = "tour_stop_counter_body",
        defaultBody = "Tap the counter ring as you recite—completed cards advance automatically. Long adhkar can also use 1-tap complete.",
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        anchorFractionX = 0.50f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_DOTS_MAP,
        titleKey = "tour_stop_dots_title",
        defaultTitle = "Fast-Scroll Dot Map",
        bodyKey = "tour_stop_dots_body",
        defaultBody = "Tap any dot or drag across the strip to jump quickly to any remembrance in your session.",
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        anchorFractionX = 0.52f,
        anchorFractionY = 0.50f,
        spotlightPaddingDp = 8f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.READER_AUDIO,
        titleKey = "tour_stop_audio_title",
        defaultTitle = "Recitation Audio & Mini Player",
        bodyKey = "tour_stop_audio_body",
        defaultBody = "Stream or save recitations offline, or use Play All above. While playing, tap Adjust on the mini player for speed, repeat, and sleep timer, or ↓ to minimize it.",
        route = AppRoute.Reader(category = DhikrCategory.MORNING),
        anchorFractionX = 0.14f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 10f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.MANAGE_DHIKR_CARD,
        titleKey = "tour_stop_manage_title",
        defaultTitle = "Manage Daily Adhkar",
        bodyKey = "tour_stop_manage_body",
        defaultBody = "Toggle items on or off, reorder with ↑/↓ arrows, set Morning Tahlil to 10× or 100×, and choose Tap counter or 1-tap complete for finger counting.",
        route = AppRoute.ManageDhikr(DhikrCategory.MORNING),
        anchorFractionX = 0.36f,
        anchorFractionY = 0.58f,
        spotlightPaddingDp = 8f,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_COLLECTIONS,
        titleKey = "tour_stop_collections_title",
        defaultTitle = "Bookmarks & Collections",
        bodyKey = "tour_stop_collections_body",
        defaultBody = "Open your saved bookmarks anytime and organize custom folders or pinned widget duas right here.",
        route = AppRoute.Home,
        anchorFractionX = 0.48f,
        anchorFractionY = 0.52f,
        spotlightPaddingDp = 8f,
    ),
)

/**
 * Live coordinate registry mapping [GuidedTourTargetId] to its current window-root [Rect].
 * Uses registration tokens so disposing an outgoing composable never clears a newer page's bounds.
 */
class TourTargetRegistry {
    private val boundsMap = mutableStateMapOf<GuidedTourTargetId, Rect>()
    private val ownerTokens = mutableMapOf<GuidedTourTargetId, Any>()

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
