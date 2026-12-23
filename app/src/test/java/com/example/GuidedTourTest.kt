package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.translations.DhikrTranslations
import com.example.ui.navigation.AppRoute
import com.example.ui.tour.GuidedTourSection
import com.example.ui.viewmodel.DhikrViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuidedTourTest {

    @Test
    fun `fresh install and version upgrade launch tour once while early exit remains eligible`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val rawPrefs = app.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)

        // Fresh install: no completed tour version recorded -> auto-launches
        rawPrefs.edit().clear().commit()
        val v1 = "1.0+1"
        val freshPrefs = AppPreferences(app)
        assertNull(freshPrefs.getGuidedTourCompletedVersion())
        assertTrue(freshPrefs.shouldAutoShowGuidedTour(v1))

        val vm1 = DhikrViewModel(app)
        vm1.maybeAutoStartGuidedTour(v1)
        assertTrue(vm1.guidedTourState.value.isActive)
        assertEquals(GuidedTourSection.MORNING_ADHKAR, vm1.guidedTourState.value.currentSection)

        // Early close/exit does NOT mark version complete so tour re-presents on next launch
        vm1.skipGuidedTour()
        assertFalse(vm1.guidedTourState.value.isActive)
        assertNull(AppPreferences(app).getGuidedTourCompletedVersion())
        assertTrue(AppPreferences(app).shouldAutoShowGuidedTour(v1))

        val vm2 = DhikrViewModel(app)
        vm2.maybeAutoStartGuidedTour(v1)
        assertTrue("Tour should re-launch after prior incomplete exit", vm2.guidedTourState.value.isActive)

        // Completing the tour marks v1 complete and stops showing on same version
        vm2.finishGuidedTour(v1)
        assertFalse(vm2.guidedTourState.value.isActive)
        assertEquals(v1, AppPreferences(app).getGuidedTourCompletedVersion())
        assertFalse(AppPreferences(app).shouldAutoShowGuidedTour(v1))
        assertEquals(AppRoute.Home, vm2.currentRoute.value)

        // Reopening same version does NOT re-launch
        val vm3 = DhikrViewModel(app)
        vm3.maybeAutoStartGuidedTour(v1)
        assertFalse("Completed tour must not relaunch on same app version", vm3.guidedTourState.value.isActive)

        // Installing a genuinely newer app version launches once again without disturbing prefs
        val v2 = "2.0+2"
        assertTrue(AppPreferences(app).shouldAutoShowGuidedTour(v2))
        val vm4 = DhikrViewModel(app)
        vm4.maybeAutoStartGuidedTour(v2)
        assertTrue("Newer app version must trigger tour once", vm4.guidedTourState.value.isActive)
        vm4.finishGuidedTour(v2)
        assertFalse(AppPreferences(app).shouldAutoShowGuidedTour(v2))
    }

    @Test
    fun `system language is detected automatically with english fallback and updates on explicit change`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val rawPrefs = app.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
        val originalLocale = Locale.getDefault()
        try {
            DhikrTranslations.init(app)

            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.FRENCH)
            val frenchPrefs = AppPreferences(app)
            assertEquals(AppLanguage.FRENCH, frenchPrefs.current().selectedLanguage)
            assertEquals("Suivant", DhikrTranslations.ui("tour_next", frenchPrefs.current().selectedLanguage, ""))
            assertEquals("Terminer", DhikrTranslations.ui("tour_finish_btn", frenchPrefs.current().selectedLanguage, ""))

            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.JAPANESE)
            val fallbackPrefs = AppPreferences(app)
            assertEquals(AppLanguage.ENGLISH, fallbackPrefs.current().selectedLanguage)
            assertEquals(AppLanguage.ENGLISH, DhikrViewModel(app).uiState.value.settings.selectedLanguage)

            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.forLanguageTag("zh"))
            assertEquals(AppLanguage.ENGLISH, DhikrTranslations.detectSystemLanguage(app))

            assertEquals(AppLanguage.FARSI, DhikrTranslations.mapLocaleToAppLanguage(Locale.forLanguageTag("prs")))
            assertEquals(AppLanguage.PASHTO, DhikrTranslations.mapLocaleToAppLanguage(Locale.forLanguageTag("pus")))

            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.FRENCH)
            val freshFrenchVm = DhikrViewModel(app)
            assertEquals(
                "Initial uiState language must immediately reflect detected system language",
                AppLanguage.FRENCH,
                freshFrenchVm.uiState.value.settings.selectedLanguage,
            )

            val vm = DhikrViewModel(app)
            vm.selectLanguage(AppLanguage.ARABIC)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertEquals(AppLanguage.ARABIC, AppPreferences(app).current().selectedLanguage)
            assertEquals("التالي", DhikrTranslations.ui("tour_next", AppPreferences(app).current().selectedLanguage, ""))
            assertEquals("إنهاء", DhikrTranslations.ui("tour_finish_btn", AppPreferences(app).current().selectedLanguage, ""))
            Locale.setDefault(Locale.GERMAN)
            vm.refreshSystemLanguage()
            assertEquals(AppLanguage.ARABIC, AppPreferences(app).current().selectedLanguage)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `bundled ISL-C 1_2 license asset is present and complete`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val text = app.assets.open("LICENSE_ISL_C_1_2.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
        assertTrue(text.contains("Islamic Software License - Copyleft (ISL-C), Version 1.2"))
        assertTrue(text.contains("Copyright (c) 2026 SadaqahApps. All rights reserved."))
        assertTrue(text.contains("SPDX-License-Identifier: LicenseRef-ISL-C-1.2"))
        assertTrue(text.contains("https://islamiclicense.org/licenses"))
        assertFalse(text.contains("[URL to license]"))
    }

    @Test
    fun `viewmodel traverses 4 major sections forward and backward without persisting demo edits`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val rawPrefs = app.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear().commit()

        val installedVer = AppPreferences(app).currentAppVersionKey()
        AppPreferences(app).markGuidedTourCompleted(installedVer)

        val vm = DhikrViewModel(app)
        vm.navigateTo(AppRoute.Settings)
        vm.replayGuidedTour()

        val s1 = vm.guidedTourState.value
        assertTrue(s1.isActive)
        assertTrue(s1.isManualReplay)
        assertEquals(4, s1.totalSections)
        assertEquals(GuidedTourSection.MORNING_ADHKAR, s1.currentSection)
        assertTrue(s1.isFirstSection)
        assertEquals(AppRoute.Home, vm.currentRoute.value)
        vm.navigateTourSubRoute(AppRoute.Reader(category = DhikrCategory.MORNING))
        assertEquals(AppRoute.Reader(category = DhikrCategory.MORNING), vm.currentRoute.value)

        // Section 1 -> Back should be a no-op
        vm.previousTourStep()
        assertEquals(GuidedTourSection.MORNING_ADHKAR, vm.guidedTourState.value.currentSection)

        // Section 2 (Manage Adhkar): supports brief Home -> Settings -> Manage sub-navigation
        vm.nextTourStep()
        assertEquals(GuidedTourSection.MANAGE_ADHKAR, vm.guidedTourState.value.currentSection)
        vm.navigateTourSubRoute(AppRoute.Settings)
        assertEquals(AppRoute.Settings, vm.currentRoute.value)
        vm.navigateTourSubRoute(AppRoute.ManageDhikr(DhikrCategory.MORNING))
        assertEquals(AppRoute.ManageDhikr(DhikrCategory.MORNING), vm.currentRoute.value)

        // Section 3 (Custom Folders & Dhikr)
        vm.nextTourStep()
        assertEquals(GuidedTourSection.CUSTOM_FOLDERS_DHIKR, vm.guidedTourState.value.currentSection)
        assertEquals(AppRoute.Collections, vm.currentRoute.value)

        // Section 4 (Bookmarks)
        vm.nextTourStep()
        val s4 = vm.guidedTourState.value
        assertEquals(GuidedTourSection.BOOKMARKS, s4.currentSection)
        assertTrue(s4.isLastSection)
        assertEquals(AppRoute.Bookmarks, vm.currentRoute.value)

        // Back cleanly returns from Section 4 to Section 3
        vm.previousTourStep()
        assertEquals(GuidedTourSection.CUSTOM_FOLDERS_DHIKR, vm.guidedTourState.value.currentSection)
        assertEquals(AppRoute.Collections, vm.currentRoute.value)

        // Advance back to Section 4 and Finish -> returns to Home and leaves data pristine
        vm.nextTourStep()
        vm.finishGuidedTour(installedVer)
        assertFalse(vm.guidedTourState.value.isActive)
        assertEquals(AppRoute.Home, vm.currentRoute.value)
        assertTrue(vm.uiState.value.customDhikrs.isEmpty())
        assertTrue(vm.uiState.value.folders.isEmpty())
        assertTrue(vm.uiState.value.bookmarkIds.isEmpty())
        assertTrue(vm.uiState.value.settings.oneTapCompleteDhikrIds.isEmpty())
        assertEquals(10, vm.uiState.value.settings.morningTahlilTargetCount)
        assertFalse(AppPreferences(app).shouldAutoShowGuidedTour(installedVer))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuidedTourUiTest {

    private val clearPrefsRule = object : TestWatcher() {
        override fun starting(description: Description) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            context.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }

    private val activityRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(clearPrefsRule).around(activityRule)

    @Test
    fun `guided tour traverses all 4 sections with Back disabled on first, overlay-only dot drag, and Finish returning Home`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.drawable.ic_guided_tour_hand))

        // Auto-launches directly onto Section 1 on Home screen first, then moves into Morning Adhkar
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithTag("guided_tour_hand").assertIsDisplayed()
        activityRule.onNodeWithTag("guided_tour_card").assertIsDisplayed()
        activityRule.onNodeWithTag("hero_start_button").assertIsDisplayed()
        activityRule.onNodeWithTag("guided_tour_prev_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()
        activityRule.onNodeWithTag("guided_tour_next_button")
            .assertIsDisplayed()
            .assertIsEnabled()

        // Wait for Home intro tap to move into Morning Adhkar reader
        activityRule.waitUntil(timeoutMillis = 6_000) {
            activityRule.onAllNodesWithTag("reader_dots_map").fetchSemanticsNodes().isNotEmpty()
        }

        // Section 1B: verify overlay-only dot strip animates forward & backward WITHOUT altering real dots or card index
        activityRule.onNodeWithTag("reader_dots_map").assertIsDisplayed()
        activityRule.onNode(hasText("1 of 22")).assertIsDisplayed()
        activityRule.mainClock.autoAdvance = false
        try {
            // Advance deterministically until DOTS_DRAG forward gesture scrolls the overlay strip
            var forwardOffset = 0
            var elapsed = 0L
            while (elapsed < 10_000L && forwardOffset < 80) {
                activityRule.mainClock.advanceTimeBy(200L)
                activityRule.waitForIdle()
                elapsed += 200L
                val stripNodes = activityRule.onAllNodesWithTag("tour_sim_dots_strip").fetchSemanticsNodes()
                if (stripNodes.isNotEmpty()) {
                    val state = stripNodes.first().config[SemanticsProperties.StateDescription]
                    forwardOffset = state.substringAfter("simOffset=").substringBefore(";").toIntOrNull() ?: 0
                }
            }
            assertTrue("Expected overlay dot strip to scroll forward (forwardOffset=$forwardOffset)", forwardOffset >= 80)

            val simCardTrack = activityRule.onNodeWithTag("tour_sim_card_track").fetchSemanticsNode()
            val simCardState = simCardTrack.config[SemanticsProperties.StateDescription]
            val simCardIdx = simCardState.substringAfter("simCard=").substringBefore(";").toInt()
            assertTrue("Expected overlay card track to move ahead ($simCardState)", simCardIdx > 0)

            // Verify real underlying dots scroll & reader card did NOT mutate
            val realDots = activityRule.onNodeWithTag("reader_dots_map").fetchSemanticsNode()
            assertTrue(
                "Real dot menu should stay at scroll=0 (${realDots.config[SemanticsProperties.StateDescription]})",
                realDots.config[SemanticsProperties.StateDescription].startsWith("scroll=0/"),
            )
            assertTrue(
                "Real card counter should still be at 1 of 22",
                activityRule.onAllNodesWithText("1 of 22").fetchSemanticsNodes().isNotEmpty(),
            )

            // Advance into reverse dot drag and confirm offset returns toward start
            var reverseOffset = forwardOffset
            var revElapsed = 0L
            while (revElapsed < 6_000L && reverseOffset >= forwardOffset) {
                activityRule.mainClock.advanceTimeBy(200L)
                activityRule.waitForIdle()
                revElapsed += 200L
                val stripNodes = activityRule.onAllNodesWithTag("tour_sim_dots_strip").fetchSemanticsNodes()
                if (stripNodes.isNotEmpty()) {
                    val state = stripNodes.first().config[SemanticsProperties.StateDescription]
                    reverseOffset = state.substringAfter("simOffset=").substringBefore(";").toIntOrNull() ?: reverseOffset
                }
            }
            assertTrue(
                "Expected overlay dot strip to return toward start (forward=$forwardOffset, reverse=$reverseOffset)",
                reverseOffset < forwardOffset,
            )
        } finally {
            activityRule.mainClock.autoAdvance = true
        }

        // Next -> Section 2 (Manage Adhkar): Back becomes enabled, navigates Home -> Settings -> ManageDhikr
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithText("Manage Adhkar").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithTag("guided_tour_prev_button").assertIsEnabled()

        // Next -> Section 3 (Custom Folders & Dhikr): displays underlying real Collections screen
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("new_folder_button").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithTag("guided_tour_prev_button").assertIsEnabled()

        // Next -> Section 4 (Bookmarks): displays Bookmarks screen + "Finish" button
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("bookmarks_category_dropdown").fetchSemanticsNodes().isNotEmpty() &&
                activityRule.onAllNodesWithText("Finish").fetchSemanticsNodes().isNotEmpty()
        }

        // Back -> cleanly returns from Section 4 to Section 3 (Collections)
        activityRule.onNodeWithTag("guided_tour_prev_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("new_folder_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Next back to Section 4 -> Finish
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithText("Finish").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNode(hasText("Finish")).performClick()

        // Overlay closes cleanly, records current version complete, and returns to Home screen
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isEmpty() &&
                activityRule.onAllNodesWithTag("home_settings_button").fetchSemanticsNodes().isNotEmpty()
        }
        val appPrefs = AppPreferences(context)
        assertEquals(
            appPrefs.currentAppVersionKey(),
            appPrefs.getGuidedTourCompletedVersion(),
        )
        assertFalse(
            "Automatic tour should not re-trigger after pressing Finish",
            appPrefs.shouldAutoShowGuidedTour(),
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "fr")
    fun `guided tour automatically detects system language and renders translated navigation and finish labels`() {
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_card").fetchSemanticsNodes().isNotEmpty()
        }
        // French translation of "Next" ("Suivant"), "Skip" ("Passer"), and "Back" ("Retour")
        assertTrue(activityRule.onAllNodesWithText("Suivant").fetchSemanticsNodes().isNotEmpty())
        assertTrue(activityRule.onAllNodesWithText("Passer").fetchSemanticsNodes().isNotEmpty())
        assertTrue(activityRule.onAllNodesWithText("Retour").fetchSemanticsNodes().isNotEmpty())

        // Advancing to Section 4 shows French "Terminer" ("Finish")
        repeat(3) {
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
        }
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithText("Terminer").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `reused production components render across all four sections without mutating user data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isNotEmpty() &&
                activityRule.onAllNodesWithTag("reader_dots_map").fetchSemanticsNodes().isNotEmpty()
        }

        activityRule.mainClock.autoAdvance = false
        try {
            // Section 1C: verify real FloatingAudioOverlay mini-bar & expanded + options panels appear
            var sawMiniBar = false
            var sawExpandedOptions = false
            var elapsed = 0L
            while (elapsed < 24_000L && !(sawMiniBar && sawExpandedOptions)) {
                activityRule.mainClock.advanceTimeBy(200L)
                activityRule.waitForIdle()
                elapsed += 200L
                if (activityRule.onAllNodesWithTag("audio_mini_bar").fetchSemanticsNodes().isNotEmpty()) {
                    sawMiniBar = true
                }
                if (activityRule.onAllNodesWithTag("audio_expanded_panel").fetchSemanticsNodes().isNotEmpty() &&
                    activityRule.onAllNodesWithTag("audio_options_card").fetchSemanticsNodes().isNotEmpty()
                ) {
                    sawExpandedOptions = true
                }
            }
            assertTrue("Expected real FloatingAudioOverlay mini-bar in Section 1C", sawMiniBar)
            assertTrue("Expected real FloatingAudioOverlay expanded + options card in Section 1C", sawExpandedOptions)

            // Section 2B: verify real ManageDhikrRowCard appears as floating drag tile
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
            var sawManageDragTile = false
            var manageElapsed = 0L
            while (manageElapsed < 12_000L && !sawManageDragTile) {
                activityRule.mainClock.advanceTimeBy(200L)
                activityRule.waitForIdle()
                manageElapsed += 200L
                if (activityRule.onAllNodesWithTag("tour_sim_drag_tile").fetchSemanticsNodes().isNotEmpty()) {
                    sawManageDragTile = true
                }
            }
            assertTrue("Expected ManageDhikrRowCard drag tile in Section 2B", sawManageDragTile)
            assertTrue(
                "Expected production Daily target label inside ManageDhikrRowCard overlay",
                activityRule.onAllNodesWithText("Daily target:", substring = true).fetchSemanticsNodes().isNotEmpty(),
            )

            // Section 2D: verify real OneTapCompleteSetupDialogCard appears without mutating user prefs
            var sawOneTapPopup = false
            var popupElapsed = 0L
            while (popupElapsed < 15_000L && !sawOneTapPopup) {
                activityRule.mainClock.advanceTimeBy(200L)
                activityRule.waitForIdle()
                popupElapsed += 200L
                if (activityRule.onAllNodesWithTag("tour_sim_one_tap_dialog").fetchSemanticsNodes().isNotEmpty()) {
                    sawOneTapPopup = true
                }
            }
            assertTrue("Expected reused OneTapCompleteSetupDialogCard in Section 2D", sawOneTapPopup)

            // Section 3A: verify real FolderEditorDialogCard renders with production fields
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
            var sawFolderDialog = false
            var collectionsElapsed = 0L
            while (collectionsElapsed < 8_000L && !sawFolderDialog) {
                activityRule.mainClock.advanceTimeBy(150L)
                activityRule.waitForIdle()
                collectionsElapsed += 150L
                if (activityRule.onAllNodesWithText("New Collection Folder").fetchSemanticsNodes().isNotEmpty() &&
                    activityRule.onAllNodesWithText("Choose icon").fetchSemanticsNodes().isNotEmpty()
                ) {
                    sawFolderDialog = true
                }
            }
            assertTrue("Expected real FolderEditorDialogCard fields in Section 3A", sawFolderDialog)

            // Section 4A/4B: verify real BookmarkDhikrCard (including translation) + full category filter list
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
            var sawBookmarkCardWithTranslation = false
            var sawFullCategoryDropdownMenu = false
            var bookmarksElapsed = 0L
            while (bookmarksElapsed < 12_000L && !(sawBookmarkCardWithTranslation && sawFullCategoryDropdownMenu)) {
                activityRule.mainClock.advanceTimeBy(150L)
                activityRule.waitForIdle()
                bookmarksElapsed += 150L
                if (activityRule.onAllNodesWithText("All (3)").fetchSemanticsNodes().isNotEmpty() &&
                    activityRule.onAllNodesWithText("there is no deity worthy of worship except Him", substring = true)
                        .fetchSemanticsNodes().isNotEmpty()
                ) {
                    sawBookmarkCardWithTranslation = true
                }
                if (activityRule.onAllNodesWithTag("tour_sim_bookmarks_menu").fetchSemanticsNodes().isNotEmpty() &&
                    activityRule.onAllNodesWithText("After salah").fetchSemanticsNodes().isNotEmpty() &&
                    activityRule.onAllNodesWithText("Custom").fetchSemanticsNodes().isNotEmpty()
                ) {
                    sawFullCategoryDropdownMenu = true
                }
            }
            assertTrue(
                "Expected production BookmarkDhikrCard with translation & CategoryFilterDropdownTrigger 'All (3)'",
                sawBookmarkCardWithTranslation,
            )
            assertTrue(
                "Expected full CategoryFilterDropdownRowItem categories in Section 4B dropdown menu",
                sawFullCategoryDropdownMenu,
            )

            // Finish tour and confirm zero persistent user preferences/bookmarks were modified
            activityRule.onNode(hasText("Finish")).performClick()
            activityRule.waitForIdle()
            val prefs = AppPreferences(context)
            assertEquals(10, prefs.current().morningTahlilTargetCount)
            assertTrue(prefs.current().oneTapCompleteDhikrIds.isEmpty())
        } finally {
            activityRule.mainClock.autoAdvance = true
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuidedTourHandAlignmentTest {

    private val clearPrefsRule = object : TestWatcher() {
        override fun starting(description: Description) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            context.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }

    private val activityRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(clearPrefsRule).around(activityRule)

    private fun fingertipOfHand(): Pair<Float, Float> {
        val handBounds = activityRule.onNodeWithTag("guided_tour_hand").fetchSemanticsNode().boundsInRoot
        val tipX = handBounds.left + handBounds.width * (39f / 96f)
        val tipY = handBounds.top + handBounds.height * (11f / 100f)
        return tipX to tipY
    }

    private fun assertFingertipHitsTarget(
        targetTag: String,
        maxAdvanceMs: Long,
        centerTolPx: Float,
        stepMs: Long = 50L,
    ) {
        var waitAppear = 0L
        val maxWaitAppearMs = maxOf(maxAdvanceMs, 6_500L)
        while (waitAppear < maxWaitAppearMs &&
            activityRule.onAllNodesWithTag(targetTag).fetchSemanticsNodes()
                .none { it.boundsInRoot.width > 1f && it.boundsInRoot.height > 1f }
        ) {
            activityRule.mainClock.advanceTimeBy(stepMs)
            activityRule.waitForIdle()
            waitAppear += stepMs
        }
        val targetNodes = activityRule.onAllNodesWithTag(targetTag).fetchSemanticsNodes()
            .filter { it.boundsInRoot.width > 1f && it.boundsInRoot.height > 1f }
        assertTrue("Expected at least one placed node with tag $targetTag", targetNodes.isNotEmpty())
        var hit = false
        var bestDx = Float.MAX_VALUE
        var bestDy = Float.MAX_VALUE
        var elapsed = 0L
        while (elapsed < maxAdvanceMs && !hit) {
            activityRule.mainClock.advanceTimeBy(stepMs)
            activityRule.waitForIdle()
            elapsed += stepMs
            val freshNodes = activityRule.onAllNodesWithTag(targetTag).fetchSemanticsNodes()
                .filter { it.boundsInRoot.width > 1f && it.boundsInRoot.height > 1f }
            val targetBounds = freshNodes.firstOrNull()?.boundsInRoot ?: continue
            val handNodes = activityRule.onAllNodesWithTag("guided_tour_hand").fetchSemanticsNodes()
            if (handNodes.isNotEmpty()) {
                val (tipX, tipY) = fingertipOfHand()
                val dx = kotlin.math.abs(tipX - targetBounds.center.x)
                val dy = kotlin.math.abs(tipY - targetBounds.center.y)
                if (dx + dy < bestDx + bestDy) {
                    bestDx = dx
                    bestDy = dy
                }
                if (dx <= centerTolPx && dy <= centerTolPx) {
                    hit = true
                }
            }
        }
        assertTrue(
            "Expected guided_tour_hand fingertip center alignment with $targetTag (tol=$centerTolPx px), closest delta=($bestDx, $bestDy)px",
            hit,
        )
    }

    @Test
    fun `hand fingertip aligns accurately with target elements across sections on phone layout`() {
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_hand").fetchSemanticsNodes().isNotEmpty() &&
                activityRule.onAllNodesWithTag("hero_start_button").fetchSemanticsNodes().isNotEmpty()
        }
        val centerTolPx = with(activityRule.density) { 8f * density }

        activityRule.mainClock.autoAdvance = false
        try {
            // Section 1.0: hand taps hero_start_button center on Home screen before entering Morning Adhkar
            assertFingertipHitsTarget("hero_start_button", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            var readerWait = 0L
            while (readerWait < 3_500L && activityRule.onAllNodesWithTag("reader_bookmark_button").fetchSemanticsNodes().isEmpty()) {
                activityRule.mainClock.advanceTimeBy(100L)
                activityRule.waitForIdle()
                readerWait += 100L
            }
            assertTrue(
                "Expected Morning Adhkar reader after Home Start tap",
                activityRule.onAllNodesWithTag("reader_bookmark_button").fetchSemanticsNodes().isNotEmpty(),
            )
            // Section 1B: hand hits reader_dots_map vertical center during horizontal drag
            val dotsNodes = activityRule.onAllNodesWithTag("reader_dots_map").fetchSemanticsNodes()
            assertTrue(dotsNodes.isNotEmpty())
            var dotsAligned = false
            var dotsElapsed = 0L
            while (dotsElapsed < 8_000L && !dotsAligned) {
                activityRule.mainClock.advanceTimeBy(50L)
                activityRule.waitForIdle()
                dotsElapsed += 50L
                val b = activityRule.onAllNodesWithTag("reader_dots_map").fetchSemanticsNodes().first().boundsInRoot
                val (tipX, tipY) = fingertipOfHand()
                if (tipX in b.left..b.right && kotlin.math.abs(tipY - b.center.y) <= centerTolPx) {
                    dotsAligned = true
                }
            }
            assertTrue("Expected fingertip to drag along reader_dots_map centerline", dotsAligned)

            // Section 1C: hand taps audio_play_pause_button, mini_bar play & expand, and expanded speed pill
            assertFingertipHitsTarget("audio_play_pause_button", maxAdvanceMs = 8_500L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("audio_mini_play_pause", maxAdvanceMs = 4_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("audio_mini_expand_target", maxAdvanceMs = 4_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("audio_speed_button", maxAdvanceMs = 4_500L, centerTolPx = centerTolPx)

            // Section 1D: hand taps reader_bookmark_button and benefits_popup_button center
            assertFingertipHitsTarget("reader_bookmark_button", maxAdvanceMs = 5_500L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("benefits_popup_button", maxAdvanceMs = 5_500L, centerTolPx = centerTolPx)

            // Section 2 (Manage Adhkar): Settings -> Manage -> Drag handle -> 100x -> One-Tap banner
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(150L)
            activityRule.waitForIdle()
            assertFingertipHitsTarget("home_settings_button", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("settings_manage_dhikr_card", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("manage_drag_handle_m_la_ilaha_10", maxAdvanceMs = 7_500L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("manage_tahlil_target_100", maxAdvanceMs = 6_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("manage_one_tap_button", maxAdvanceMs = 6_000L, centerTolPx = centerTolPx)

            // Section 3 (Custom Folders & Dhikr): Collections new_folder_button center
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(300L)
            activityRule.waitForIdle()
            assertTrue(
                "Expected Collections new_folder_button on Section 3",
                activityRule.onAllNodesWithTag("new_folder_button").fetchSemanticsNodes().isNotEmpty(),
            )
            assertFingertipHitsTarget("new_folder_button", maxAdvanceMs = 3_500L, centerTolPx = centerTolPx)

            // Section 4 (Bookmarks): Bookmarks dropdown center
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(300L)
            activityRule.waitForIdle()
            assertTrue(
                "Expected Bookmarks dropdown on Section 4",
                activityRule.onAllNodesWithTag("bookmarks_category_dropdown").fetchSemanticsNodes().isNotEmpty(),
            )
            assertFingertipHitsTarget("bookmarks_category_dropdown", maxAdvanceMs = 5_000L, centerTolPx = centerTolPx)
        } finally {
            activityRule.mainClock.autoAdvance = true
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1200dp")
    fun `hand fingertip stays aligned on tablet layout across sections`() {
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_hand").fetchSemanticsNodes().isNotEmpty() &&
                activityRule.onAllNodesWithTag("hero_start_button").fetchSemanticsNodes().isNotEmpty()
        }
        val centerTolPx = with(activityRule.density) { 8f * density }

        activityRule.mainClock.autoAdvance = false
        try {
            assertFingertipHitsTarget("hero_start_button", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            var readerWait = 0L
            while (readerWait < 3_500L && activityRule.onAllNodesWithTag("reader_bookmark_button").fetchSemanticsNodes().isEmpty()) {
                activityRule.mainClock.advanceTimeBy(100L)
                activityRule.waitForIdle()
                readerWait += 100L
            }
            assertTrue(
                "Expected Morning Adhkar reader on tablet after Home Start tap",
                activityRule.onAllNodesWithTag("reader_bookmark_button").fetchSemanticsNodes().isNotEmpty(),
            )
            assertFingertipHitsTarget("audio_play_pause_button", maxAdvanceMs = 11_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("audio_speed_button", maxAdvanceMs = 7_500L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("reader_bookmark_button", maxAdvanceMs = 6_500L, centerTolPx = centerTolPx)

            repeat(2) {
                activityRule.onNodeWithTag("guided_tour_next_button").performClick()
                activityRule.mainClock.advanceTimeBy(300L)
                activityRule.waitForIdle()
            }
            assertFingertipHitsTarget("new_folder_button", maxAdvanceMs = 3_500L, centerTolPx = centerTolPx)

            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(300L)
            activityRule.waitForIdle()
            assertFingertipHitsTarget("bookmarks_category_dropdown", maxAdvanceMs = 5_000L, centerTolPx = centerTolPx)
        } finally {
            activityRule.mainClock.autoAdvance = true
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar")
    fun `hand fingertip stays un-mirrored and aligned in RTL locale across sections`() {
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_hand").fetchSemanticsNodes().isNotEmpty() &&
                activityRule.onAllNodesWithTag("hero_start_button").fetchSemanticsNodes().isNotEmpty()
        }
        val centerTolPx = with(activityRule.density) { 8f * density }

        activityRule.mainClock.autoAdvance = false
        try {
            assertFingertipHitsTarget("hero_start_button", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            var readerWait = 0L
            while (readerWait < 3_500L && activityRule.onAllNodesWithTag("reader_bookmark_button").fetchSemanticsNodes().isEmpty()) {
                activityRule.mainClock.advanceTimeBy(100L)
                activityRule.waitForIdle()
                readerWait += 100L
            }
            assertFingertipHitsTarget("audio_play_pause_button", maxAdvanceMs = 11_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("reader_bookmark_button", maxAdvanceMs = 10_000L, centerTolPx = centerTolPx)

            // Section 2 RTL: drag handle sits on right edge -> ensure unclamped RTL horizontal hit
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(150L)
            activityRule.waitForIdle()
            assertFingertipHitsTarget("home_settings_button", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("settings_manage_dhikr_card", maxAdvanceMs = 3_000L, centerTolPx = centerTolPx)
            assertFingertipHitsTarget("manage_drag_handle_m_la_ilaha_10", maxAdvanceMs = 7_500L, centerTolPx = centerTolPx)

            // Section 4 RTL: Bookmarks dropdown center
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(200L)
            activityRule.waitForIdle()
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.mainClock.advanceTimeBy(200L)
            activityRule.waitForIdle()
            assertFingertipHitsTarget("bookmarks_category_dropdown", maxAdvanceMs = 5_000L, centerTolPx = centerTolPx)
        } finally {
            activityRule.mainClock.autoAdvance = true
        }
    }
}

