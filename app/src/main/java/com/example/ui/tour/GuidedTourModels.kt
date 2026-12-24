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
 * Semantic targets anchored onto real existing composables via [Modifier.tourTarget] (`boundsInRoot()`)
 * so the transparent overlay positions the 3D SVG hand and spotlight accurately across phone,
 * foldable, tablet, and RTL layouts without modifying any underlying screen's UI.
 */
enum class GuidedTourTargetId {
    HOME_START_DAILY,
    HOME_SETTINGS,
    SETTINGS_MANAGE_DHIKR,
    READER_PAGER,
    READER_COUNTER,
    READER_DOTS_MAP,
    READER_AUDIO,
    READER_AUDIO_PLAY,
    READER_BOOKMARK,
    READER_BENEFITS,
    MANAGE_DHIKR_CARD,
    MANAGE_SECOND_CARD,
    MANAGE_DRAG_HANDLE,
    MANAGE_TAHLIL_100,
    MANAGE_ONE_TAP_BUTTON,
    COLLECTIONS_NEW_FOLDER,
    CUSTOM_DHIKR_ADD,
    BOOKMARKS_DROPDOWN,
    HOME_COLLECTIONS,
    HOME_BOOKMARKS,
    HOME_MORE_ADHKAR,
    MORE_ADHKAR_SEARCH_BAR,
    MORE_ADHKAR_SEARCH_SUBMIT,
    SEARCH_RESULTS_BAR,
    SEARCH_RESULTS_SUBMIT,
    SEARCH_RESULTS_TOTAL,
}

/**
 * The four major interactive sections of the Daily Dhikr guided tour.
 * Users navigate between major sections with Back / Next (and Finish on the final section);
 * sub-demonstrations within each section progress automatically.
 */
enum class GuidedTourSection(
    @StringRes val titleRes: Int,
    val titleKey: String,
    val entryRoute: AppRoute,
) {
    MORNING_ADHKAR(
        titleRes = R.string.tour_section_morning_title,
        titleKey = "tour_section_morning_title",
        entryRoute = AppRoute.Home,
    ),
    MANAGE_ADHKAR(
        titleRes = R.string.tour_section_manage_title,
        titleKey = "tour_section_manage_title",
        entryRoute = AppRoute.Home,
    ),
    CUSTOM_FOLDERS_DHIKR(
        titleRes = R.string.tour_section_collections_title,
        titleKey = "tour_section_collections_title",
        entryRoute = AppRoute.Home,
    ),
    BOOKMARKS(
        titleRes = R.string.tour_section_bookmarks_title,
        titleKey = "tour_section_bookmarks_title",
        entryRoute = AppRoute.Home,
    ),
    SEARCH_ADHKAR(
        titleRes = R.string.tour_section_search_title,
        titleKey = "tour_section_search_title",
        entryRoute = AppRoute.Home,
    ),
}

enum class GuidedTourGesture {
    TAP,
    HORIZONTAL_SWIPE,
}

data class GuidedTourStep(
    val id: GuidedTourTargetId,
    val section: GuidedTourSection,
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
    val sectionIndex: Int = 0,
    val isManualReplay: Boolean = false,
    val runToken: Int = 0,
    val sections: List<GuidedTourSection> = GuidedTourSection.entries,
) {
    val currentSection: GuidedTourSection?
        get() = if (isActive) sections.getOrNull(sectionIndex) else null

    val totalSections: Int
        get() = sections.size

    // Compatibility helpers preserved for callers checking current target/step index
    val stepIndex: Int
        get() = sectionIndex

    val totalSteps: Int
        get() = totalSections

    val isFirstSection: Boolean
        get() = sectionIndex <= 0

    val isLastSection: Boolean
        get() = sectionIndex >= sections.lastIndex

    val currentStep: GuidedTourStep?
        get() = currentSection?.let { GuidedTourSteps.getOrNull(sectionIndex) }
}

val GuidedTourSteps: List<GuidedTourStep> = listOf(
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_START_DAILY,
        section = GuidedTourSection.MORNING_ADHKAR,
        titleKey = "tour_section_morning_title",
        titleRes = R.string.tour_section_morning_title,
        bodyKey = "tour_stop_home_body",
        bodyRes = R.string.tour_stop_home_body,
        route = AppRoute.Home,
        gesture = GuidedTourGesture.TAP,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.MANAGE_DHIKR_CARD,
        section = GuidedTourSection.MANAGE_ADHKAR,
        titleKey = "tour_section_manage_title",
        titleRes = R.string.tour_section_manage_title,
        bodyKey = "tour_manage_reorder_caption",
        bodyRes = R.string.tour_manage_reorder_caption,
        route = AppRoute.ManageDhikr(DhikrCategory.MORNING),
        gesture = GuidedTourGesture.TAP,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_COLLECTIONS,
        section = GuidedTourSection.CUSTOM_FOLDERS_DHIKR,
        titleKey = "tour_section_collections_title",
        titleRes = R.string.tour_section_collections_title,
        bodyKey = "tour_custom_nav_caption",
        bodyRes = R.string.tour_custom_nav_caption,
        route = AppRoute.Home,
        gesture = GuidedTourGesture.TAP,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_BOOKMARKS,
        section = GuidedTourSection.BOOKMARKS,
        titleKey = "tour_section_bookmarks_title",
        titleRes = R.string.tour_section_bookmarks_title,
        bodyKey = "tour_bookmarks_nav_caption",
        bodyRes = R.string.tour_bookmarks_nav_caption,
        route = AppRoute.Home,
        gesture = GuidedTourGesture.TAP,
    ),
    GuidedTourStep(
        id = GuidedTourTargetId.HOME_MORE_ADHKAR,
        section = GuidedTourSection.SEARCH_ADHKAR,
        titleKey = "tour_section_search_title",
        titleRes = R.string.tour_section_search_title,
        bodyKey = "tour_search_nav_caption",
        bodyRes = R.string.tour_search_nav_caption,
        route = AppRoute.Home,
        gesture = GuidedTourGesture.TAP,
    ),
)

/**
 * Live coordinate registry mapping [GuidedTourTargetId] to its current window-root [Rect].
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
