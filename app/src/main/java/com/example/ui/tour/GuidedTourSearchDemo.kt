package com.example.ui.tour

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AdhkarSearchBarField
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Section 5 — Search Adhkar choreography.
 * Starts from the Home screen, taps More Adhkar, types a localized single search word,
 * opens Search Results, highlights the total found count, and then demonstrates an exact
 * quoted "phrase" search on the Search Results screen in the displayed language.
 */
@Composable
fun SearchAdhkarTourDemo(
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

    val navCaption = DhikrTranslations.ui(
        "tour_search_nav_caption",
        lang,
        stringResource(R.string.tour_search_nav_caption),
    )
    val wordCaption = DhikrTranslations.ui(
        "tour_search_word_caption",
        lang,
        stringResource(R.string.tour_search_word_caption),
    )
    val resultsCaption = DhikrTranslations.ui(
        "tour_search_results_caption",
        lang,
        stringResource(R.string.tour_search_results_caption),
    )
    val phraseCaption = DhikrTranslations.ui(
        "tour_search_phrase_caption",
        lang,
        stringResource(R.string.tour_search_phrase_caption),
    )

    val demoWord = DhikrTranslations.ui(
        "tour_demo_search_word",
        lang,
        stringResource(R.string.tour_demo_search_word),
    )
    val rawDemoPhrase = DhikrTranslations.ui(
        "tour_demo_search_phrase",
        lang,
        stringResource(R.string.tour_demo_search_phrase),
    )
    val demoPhraseQuery = remember(rawDemoPhrase) {
        val cleaned = rawDemoPhrase.trim().trim('"', '“', '”')
        "\"$cleaned\""
    }

    var showOverlaySearchBar by remember(runToken, lang) { mutableStateOf(false) }
    var overlayBarTargetId by remember(runToken, lang) { mutableStateOf(GuidedTourTargetId.MORE_ADHKAR_SEARCH_BAR) }
    var typedQuery by remember(runToken, lang) { mutableStateOf("") }

    LaunchedEffect(runToken, lang) {
        driver.resetVisuals()

        while (true) {
            showOverlaySearchBar = false
            typedQuery = ""

            // ── 5A: Start on Home -> Tap More Adhkar ──────────────────────────
            onNavigateSubRoute(AppRoute.Home)
            driver.preferCardAtTop = true
            driver.captionText = navCaption
            val moreAdhkarBounds = awaitSettledRect(timeoutMs = 2000L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.HOME_MORE_ADHKAR)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.62f, rootWidthPx * 0.95f, rootHeightPx * 0.72f)
            driver.spotlightRect = moreAdhkarBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 18f
            delay(650L)
            driver.performTap(moreAdhkarBounds.center)

            // ── 5B: More Adhkar -> Type Localized Search Word & Submit ────────
            onNavigateSubRoute(AppRoute.MoreAdhkar)
            driver.preferCardAtTop = false
            driver.captionText = wordCaption
            val searchBarBounds = awaitSettledRect(timeoutMs = 1500L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.MORE_ADHKAR_SEARCH_BAR)
            } ?: Rect(rootWidthPx * 0.04f, rootHeightPx * 0.14f, rootWidthPx * 0.96f, rootHeightPx * 0.22f)
            val searchSubmitBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.MORE_ADHKAR_SEARCH_SUBMIT)
            } ?: Rect(searchBarBounds.right - with(density) { 54.dp.toPx() }, searchBarBounds.top, searchBarBounds.right, searchBarBounds.bottom)

            overlayBarTargetId = GuidedTourTargetId.MORE_ADHKAR_SEARCH_BAR
            typedQuery = ""
            showOverlaySearchBar = true
            driver.spotlightRect = searchBarBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 20f
            delay(360L)
            driver.performTap(Offset(searchBarBounds.center.x, searchBarBounds.center.y))
            for (i in 1..demoWord.length) {
                typedQuery = demoWord.substring(0, i)
                delay(65L)
            }
            delay(380L)
            driver.performTap(searchSubmitBounds.center)
            showOverlaySearchBar = false

            // ── 5C: Search Results -> Highlight Total & Categories ────────────
            onNavigateSubRoute(AppRoute.AdhkarSearchResults(demoWord))
            driver.captionText = resultsCaption
            val totalBounds = awaitSettledRect(timeoutMs = 1800L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.SEARCH_RESULTS_TOTAL)
            }
            val resultsBarBounds = awaitSettledRect(timeoutMs = 1200L) {
                registry.boundsFor(GuidedTourTargetId.SEARCH_RESULTS_BAR)
            } ?: Rect(rootWidthPx * 0.04f, rootHeightPx * 0.14f, rootWidthPx * 0.96f, rootHeightPx * 0.22f)
            driver.spotlightRect = Rect(
                left = resultsBarBounds.left,
                top = (totalBounds?.top ?: (resultsBarBounds.top - with(density) { 36.dp.toPx() })).coerceAtLeast(0f),
                right = resultsBarBounds.right,
                bottom = (rootHeightPx * 0.56f).coerceAtLeast(resultsBarBounds.bottom + with(density) { 120.dp.toPx() }),
            ).padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 22f
            delay(2100L)

            // ── 5D: On Search Results -> Type Quoted "phrase" & Submit ────────
            driver.captionText = phraseCaption
            val resSubmitBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.SEARCH_RESULTS_SUBMIT)
            } ?: Rect(resultsBarBounds.right - with(density) { 54.dp.toPx() }, resultsBarBounds.top, resultsBarBounds.right, resultsBarBounds.bottom)

            overlayBarTargetId = GuidedTourTargetId.SEARCH_RESULTS_BAR
            typedQuery = ""
            showOverlaySearchBar = true
            driver.spotlightRect = resultsBarBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 20f
            delay(360L)
            driver.performTap(Offset(resultsBarBounds.center.x, resultsBarBounds.center.y))
            for (i in 1..demoPhraseQuery.length) {
                typedQuery = demoPhraseQuery.substring(0, i)
                delay(55L)
            }
            delay(420L)
            driver.performTap(resSubmitBounds.center)
            showOverlaySearchBar = false

            onNavigateSubRoute(AppRoute.AdhkarSearchResults(demoPhraseQuery))
            val phraseTotalBounds = awaitSettledRect(timeoutMs = 1800L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.SEARCH_RESULTS_TOTAL)
            }
            val phraseBarBounds = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.SEARCH_RESULTS_BAR)
            } ?: resultsBarBounds
            driver.spotlightRect = Rect(
                left = phraseBarBounds.left,
                top = (phraseTotalBounds?.top ?: (phraseBarBounds.top - with(density) { 36.dp.toPx() })).coerceAtLeast(0f),
                right = phraseBarBounds.right,
                bottom = (rootHeightPx * 0.56f).coerceAtLeast(phraseBarBounds.bottom + with(density) { 120.dp.toPx() }),
            ).padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 22f
            delay(2500L)
        }
    }

    if (showOverlaySearchBar) {
        val barRect = registry.boundsFor(overlayBarTargetId)?.translate(-overlayOrigin.x, -overlayOrigin.y)
        if (barRect != null && barRect.width > 1f && barRect.height > 1f) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                AdhkarSearchBarField(
                    query = typedQuery,
                    onQueryChange = {},
                    onSubmit = {},
                    language = lang,
                    inputTag = "tour_sim_search_input",
                    submitTag = "tour_sim_search_submit",
                    clearTag = "tour_sim_search_clear",
                    containerColor = palette.cardBgElevated.copy(alpha = 1f),
                    borderColor = palette.accent,
                    readOnly = true,
                    modifier = Modifier
                        .absoluteOffset { IntOffset(barRect.left.roundToInt(), barRect.top.roundToInt()) }
                        .width(with(density) { barRect.width.toDp() })
                        .height(with(density) { barRect.height.toDp() })
                        .testTag("tour_sim_search_bar"),
                )
            }
        }
    }
}
