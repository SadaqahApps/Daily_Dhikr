package com.example.ui.tour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.screens.BookmarkDhikrCard
import com.example.ui.screens.CategoryFilterDropdownRowItem
import com.example.ui.screens.CategoryFilterDropdownTrigger
import com.example.ui.screens.FolderPickerCategoryFilter
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val DemoBookmarkSampleIds = listOf(
    "m_ayat_kursi",
    "m_sayyid_istighfar",
    "b_alimal_ghayb",
)

/**
 * Section 4 — Bookmarks overlay choreography layered over real [BookmarksScreen].
 * Displays temporary example bookmarks cleanly using production [BookmarkDhikrCard],
 * [CategoryFilterDropdownTrigger], and [CategoryFilterDropdownRowItem], animating across
 * All -> Morning -> Before bed without mutating saved bookmarks.
 */
@Composable
fun BookmarksTourDemo(
    runToken: Int,
    driver: TourDemoDriver,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    rootWidthPx: Float,
    rootHeightPx: Float,
    overlayOrigin: Offset = Offset.Zero,
    onNavigateSubRoute: (com.example.ui.navigation.AppRoute) -> Unit = {},
) {
    val palette = LocalDhikrPalette.current
    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }

    val demoBookmarks: List<DhikrItem> = remember {
        DemoBookmarkSampleIds.mapNotNull { BuiltInDhikrs.byId(it) }
    }
    val filterCounts: Map<FolderPickerCategoryFilter, Int> = remember(demoBookmarks) {
        FolderPickerCategoryFilter.allFilters.associateWith { filter ->
            demoBookmarks.count { filter.matches(it) }
        }
    }

    var onBookmarksScreen by remember(runToken) { mutableStateOf(false) }
    var selectedFilter by remember(runToken) {
        mutableStateOf<FolderPickerCategoryFilter>(FolderPickerCategoryFilter.All)
    }
    var dropdownOpen by remember(runToken) { mutableStateOf(false) }

    var simListRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simMorningRowRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simBedtimeRowRect by remember(runToken) { mutableStateOf<Rect?>(null) }

    val navCaption = DhikrTranslations.ui(
        "tour_bookmarks_nav_caption",
        lang,
        stringResource(R.string.tour_bookmarks_nav_caption),
    )
    val introCaption = DhikrTranslations.ui(
        "tour_bookmarks_intro_caption",
        lang,
        stringResource(R.string.tour_bookmarks_intro_caption),
    )
    val filterCaption = DhikrTranslations.ui(
        "tour_bookmarks_filter_caption",
        lang,
        stringResource(R.string.tour_bookmarks_filter_caption),
    )

    val morningFilter = remember { FolderPickerCategoryFilter.Daily(DhikrCategory.MORNING) }
    val bedtimeFilter = remember { FolderPickerCategoryFilter.Daily(DhikrCategory.BEDTIME) }

    LaunchedEffect(runToken, lang) {
        driver.resetVisuals()

        while (true) {
            onBookmarksScreen = false
            selectedFilter = FolderPickerCategoryFilter.All
            dropdownOpen = false
            simListRect = null
            simMorningRowRect = null
            simBedtimeRowRect = null

            // ── 4.0: Start on Home -> Tap Bookmarked dhikrs ──────────────────
            onNavigateSubRoute(com.example.ui.navigation.AppRoute.Home)
            driver.preferCardAtTop = true
            driver.captionText = navCaption
            val homeBookmarksBounds = awaitSettledRect(timeoutMs = 2000L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.HOME_BOOKMARKS)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.66f, rootWidthPx * 0.95f, rootHeightPx * 0.76f)
            driver.spotlightRect = homeBookmarksBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 18f
            delay(650L)
            driver.performTap(homeBookmarksBounds.center)

            onNavigateSubRoute(com.example.ui.navigation.AppRoute.Bookmarks)
            onBookmarksScreen = true

            val dropBounds = awaitSettledRect(timeoutMs = 1500L) {
                registry.boundsFor(GuidedTourTargetId.BOOKMARKS_DROPDOWN)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.16f, rootWidthPx * 0.95f, rootHeightPx * 0.22f)

            // ── 4A: Show temporary example bookmarks on Bookmarks screen ──────
            selectedFilter = FolderPickerCategoryFilter.All
            dropdownOpen = false
            driver.preferCardAtTop = false
            driver.captionText = introCaption
            val listBounds = awaitSettledRect(timeoutMs = 800L) { simListRect } ?: Rect(
                dropBounds.left,
                dropBounds.bottom + 8f,
                dropBounds.right,
                (dropBounds.bottom + with(density) { 260.dp.toPx() }).coerceAtMost(rootHeightPx * 0.72f),
            )
            driver.spotlightRect = listBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 20f
            driver.moveHandTo(Offset(listBounds.center.x, listBounds.top + with(density) { 64.dp.toPx() }))
            delay(1850L)

            // ── 4B: Open Category Dropdown & Select Morning ───────────────────
            driver.captionText = filterCaption
            driver.spotlightRect = dropBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 12f
            delay(500L)
            driver.performTap(dropBounds.center)
            simMorningRowRect = null
            simBedtimeRowRect = null
            dropdownOpen = true
            val settledMorningRow = awaitSettledRect(timeoutMs = 800L) { simMorningRowRect }
            awaitSettledRect(timeoutMs = 800L) { simBedtimeRowRect }
            delay(550L)

            val morningItemPos = (simMorningRowRect ?: settledMorningRow)?.center
                ?: Offset(dropBounds.center.x, dropBounds.bottom + with(density) { 78.dp.toPx() })
            driver.performTap(morningItemPos)
            selectedFilter = morningFilter
            dropdownOpen = false
            delay(1700L)

            // ── Reopen Dropdown & Select Bedtime ──────────────────────────────
            driver.performTap(dropBounds.center)
            simMorningRowRect = null
            simBedtimeRowRect = null
            dropdownOpen = true
            val settledBedtimeRow = awaitSettledRect(timeoutMs = 800L) { simBedtimeRowRect }
            delay(550L)

            val bedtimeItemPos = (simBedtimeRowRect ?: settledBedtimeRow)?.center
                ?: Offset(dropBounds.center.x, dropBounds.bottom + with(density) { 122.dp.toPx() })
            driver.performTap(bedtimeItemPos)
            selectedFilter = bedtimeFilter
            dropdownOpen = false
            delay(1850L)
        }
    }

    if (onBookmarksScreen) {
        val dropRect = (registry.boundsFor(GuidedTourTargetId.BOOKMARKS_DROPDOWN)
            ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.16f, rootWidthPx * 0.95f, rootHeightPx * 0.22f))
            .translate(-overlayOrigin.x, -overlayOrigin.y)

        val visibleSamples = remember(demoBookmarks, selectedFilter) {
            demoBookmarks.filter { selectedFilter.matches(it) }
        }

        // Selected dropdown indicator mirrored precisely over real bookmarks_category_dropdown
        CategoryFilterDropdownTrigger(
            selectedFilter = selectedFilter,
            count = filterCounts[selectedFilter] ?: 0,
            expanded = dropdownOpen,
            lang = lang,
            containerColor = palette.cardBgElevated.copy(alpha = 1f),
            borderColor = palette.accent,
            modifier = Modifier
                .absoluteOffset { IntOffset(dropRect.left.roundToInt(), dropRect.top.roundToInt()) }
                .width(with(density) { dropRect.width.toDp() })
                .height(with(density) { dropRect.height.toDp() })
                .testTag("tour_sim_bookmarks_dropdown"),
        )

        // Simulated temporary example bookmark cards matching BookmarksScreen's 14.dp spacing
        val maxListHeightDp = with(density) {
            (rootHeightPx - dropRect.bottom - 180.dp.toPx()).coerceAtLeast(180.dp.toPx()).toDp()
        }
        Column(
            modifier = Modifier
                .absoluteOffset {
                    IntOffset(
                        x = dropRect.left.roundToInt(),
                        y = (dropRect.bottom + with(density) { 14.dp.toPx() }).roundToInt(),
                    )
                }
                .width(with(density) { dropRect.width.toDp() })
                .heightIn(max = maxListHeightDp)
                .verticalScroll(rememberScrollState())
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) simListRect = coords.boundsInRoot()
                }
                .testTag("tour_sim_bookmarks_list"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            visibleSamples.forEach { sample ->
                BookmarkDhikrCard(
                    item = sample,
                    lang = lang,
                    folderCount = 0,
                    onClick = {},
                    onManageFolders = {},
                    onRemoveBookmark = {},
                    containerColor = palette.cardBgElevated.copy(alpha = 1f),
                    enableTestTags = false,
                )
            }
        }

        // Simulated opened ExposedDropdownMenu mirroring all FolderPickerCategoryFilter options
        AnimatedVisibility(visible = dropdownOpen, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.cardBgElevated.copy(alpha = 1f),
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset(
                                x = dropRect.left.roundToInt(),
                                y = (dropRect.bottom + with(density) { 4.dp.toPx() }).roundToInt(),
                            )
                        }
                        .width(with(density) { dropRect.width.toDp() })
                        .heightIn(max = 320.dp)
                        .testTag("tour_sim_bookmarks_menu"),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                    ) {
                        FolderPickerCategoryFilter.allFilters.forEach { filter ->
                            val rowModifier = when (filter) {
                                morningFilter -> Modifier.onGloballyPositioned { coords ->
                                    if (coords.isAttached) simMorningRowRect = coords.boundsInRoot()
                                }
                                bedtimeFilter -> Modifier.onGloballyPositioned { coords ->
                                    if (coords.isAttached) simBedtimeRowRect = coords.boundsInRoot()
                                }
                                else -> Modifier
                            }
                            CategoryFilterDropdownRowItem(
                                filter = filter,
                                count = filterCounts[filter] ?: 0,
                                isSelected = selectedFilter == filter,
                                lang = lang,
                                onClick = {},
                                modifier = rowModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}
