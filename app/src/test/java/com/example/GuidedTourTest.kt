package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.navigation.AppRoute
import com.example.ui.tour.GuidedTourGesture
import com.example.ui.tour.GuidedTourTargetId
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
    fun `fresh install and v1_0 upgrades are both eligible once for guided tour v1_1_0`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)

        // Fresh install: no completed tour version yet
        rawPrefs.edit().clear().commit()
        val freshPrefs = AppPreferences(context)
        assertNull(freshPrefs.getGuidedTourCompletedVersion())
        assertTrue(freshPrefs.shouldAutoShowGuidedTour())

        // Existing v1.0 user upgrade: legacy seen_tutorial_features exists, but v1.1.0 guided tour was never seen
        rawPrefs.edit()
            .clear()
            .putStringSet("seen_tutorial_features", setOf("reader_v1", "audio_v1", "manage_v1"))
            .putString("appearance_mode", "DAY")
            .commit()
        val upgradedPrefs = AppPreferences(context)
        assertNull(upgradedPrefs.getGuidedTourCompletedVersion())
        assertTrue("Upgraded users must receive 1.1.0 guided tour once", upgradedPrefs.shouldAutoShowGuidedTour())

        // Completing marks version 1.1.0 and survives future AppPreferences re-reads
        upgradedPrefs.markGuidedTourCompleted()
        assertEquals(AppPreferences.CURRENT_GUIDED_TOUR_VERSION, upgradedPrefs.getGuidedTourCompletedVersion())
        assertFalse(upgradedPrefs.shouldAutoShowGuidedTour())

        val restartedPrefs = AppPreferences(context)
        assertFalse("Restarting app must not re-show completed tour", restartedPrefs.shouldAutoShowGuidedTour())
    }

    @Test
    fun `system language is detected automatically with english fallback and updates on explicit change`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val rawPrefs = app.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
        val originalLocale = Locale.getDefault()
        try {
            DhikrTranslations.init(app)

            // Supported device locale -> automatically selected
            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.FRENCH)
            val frenchPrefs = AppPreferences(app)
            assertEquals(AppLanguage.FRENCH, frenchPrefs.current().selectedLanguage)
            assertEquals("Suivant", DhikrTranslations.ui("tour_next", frenchPrefs.current().selectedLanguage, ""))

            // Unsupported device locale -> falls back to app default language (English)
            rawPrefs.edit().clear().commit()
            Locale.setDefault(Locale.JAPANESE)
            val fallbackPrefs = AppPreferences(app)
            assertEquals(AppLanguage.ENGLISH, fallbackPrefs.current().selectedLanguage)

            // Explicit user selection overrides automatic system locale and persists across system refresh
            val vm = DhikrViewModel(app)
            vm.selectLanguage(AppLanguage.ARABIC)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertEquals(AppLanguage.ARABIC, AppPreferences(app).current().selectedLanguage)
            assertEquals("التالي", DhikrTranslations.ui("tour_next", AppPreferences(app).current().selectedLanguage, ""))
            Locale.setDefault(Locale.GERMAN)
            vm.refreshSystemLanguage()
            assertEquals(AppLanguage.ARABIC, AppPreferences(app).current().selectedLanguage)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `viewmodel auto-starts once, navigates to custom dhikr page without adding data, and preserves manual replay`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val rawPrefs = app.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear().commit()

        val vm1 = DhikrViewModel(app)
        vm1.maybeAutoStartGuidedTour()
        assertTrue(vm1.guidedTourState.value.isActive)
        assertFalse(vm1.guidedTourState.value.isManualReplay)
        assertEquals(0, vm1.guidedTourState.value.stepIndex)

        // Skipping records 1.1.0 completion permanently
        vm1.skipGuidedTour()
        assertFalse(vm1.guidedTourState.value.isActive)
        assertFalse(AppPreferences(app).shouldAutoShowGuidedTour())

        // New ViewModel (simulated app restart) does not auto-start tour
        val vm2 = DhikrViewModel(app)
        vm2.maybeAutoStartGuidedTour()
        assertFalse(vm2.guidedTourState.value.isActive)

        // Navigate to Settings and manually replay: runs without altering or clearing automatic completion
        vm2.navigateTo(AppRoute.Settings)
        vm2.replayGuidedTour()
        assertTrue(vm2.guidedTourState.value.isActive)
        assertTrue(vm2.guidedTourState.value.isManualReplay)
        assertFalse(AppPreferences(app).shouldAutoShowGuidedTour())

        // Step 3 (index 2) is READER_DOTS_MAP with horizontal swipe gesture
        vm2.nextTourStep()
        vm2.nextTourStep()
        val dotsStep = vm2.guidedTourState.value.currentStep
        assertEquals(GuidedTourTargetId.READER_DOTS_MAP, dotsStep?.id)
        assertEquals(GuidedTourGesture.HORIZONTAL_SWIPE, dotsStep?.gesture)

        // Advance to final step -> actually navigates to Collections/Custom Dhikr page with zero sample dhikrs saved
        val total = vm2.guidedTourState.value.totalSteps
        assertEquals(6, total)
        repeat(total - 3) {
            vm2.nextTourStep()
        }
        assertEquals(GuidedTourTargetId.CUSTOM_DHIKR_ADD, vm2.guidedTourState.value.currentStep?.id)
        assertEquals(AppRoute.Collections, vm2.currentRoute.value)
        assertTrue(vm2.uiState.value.customDhikrs.isEmpty())

        vm2.finishGuidedTour()
        assertFalse(vm2.guidedTourState.value.isActive)
        assertEquals(AppRoute.Settings, vm2.currentRoute.value)
        assertTrue(vm2.uiState.value.customDhikrs.isEmpty())
        assertEquals(
            AppPreferences.CURRENT_GUIDED_TOUR_VERSION,
            AppPreferences(app).getGuidedTourCompletedVersion(),
        )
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
    fun `guided tour UI displays 3D SVG hand, genuinely scrolls dot menu on swipe stop, navigates to custom dhikr page, and reacts to locale`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.drawable.ic_guided_tour_hand))

        // MainActivity automatically launches the guided tour on clean state
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithTag("guided_tour_hand").assertIsDisplayed()
        activityRule.onNodeWithTag("guided_tour_card").assertIsDisplayed()

        // Step 1 -> Step 2 (Counter) -> Step 3 (Scrolling Dot Menu with real swipe)
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitForIdle()
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitForIdle()

        activityRule.onNodeWithTag("reader_dots_map").assertIsDisplayed()
        activityRule.mainClock.autoAdvance = false
        try {
            // Advance past page settle + finger touch down + horizontal swipe so dot strip genuinely scrolls
            activityRule.mainClock.advanceTimeBy(1_650L)
            activityRule.waitForIdle()
            val dotsNode = activityRule.onNodeWithTag("reader_dots_map").fetchSemanticsNode()
            val scrollStateDesc = dotsNode.config[SemanticsProperties.StateDescription]
            val parts = scrollStateDesc.removePrefix("scroll=").split("/")
            val scrollValue = parts[0].toInt()
            val maxScroll = parts[1].toInt()
            assertTrue("Expected scrollable dots menu (maxScroll=$maxScroll)", maxScroll > 0)
            assertTrue("Expected dots menu to actually scroll during swipe tour (scroll=$scrollValue)", scrollValue > 0)
        } finally {
            activityRule.mainClock.autoAdvance = true
        }

        // Advance through Step 4 (Audio) -> Step 5 (Manage) -> Step 6 (Real Custom Dhikr / Collections page)
        repeat(3) {
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
        }
        activityRule.onNodeWithTag("new_custom_dhikr_button").assertIsDisplayed()
        activityRule.onNodeWithTag("guided_tour_hand").assertIsDisplayed()

        // Previous button steps back cleanly from Custom Dhikr to Manage Dhikr and Next advances again to Custom Dhikr
        activityRule.onNodeWithTag("guided_tour_prev_button").performClick()
        activityRule.waitForIdle()
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitForIdle()
        activityRule.onNodeWithTag("new_custom_dhikr_button").assertIsDisplayed()

        // Tap Done on final step
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isEmpty()
        }
        val appPrefs = AppPreferences(context)
        assertEquals(
            AppPreferences.CURRENT_GUIDED_TOUR_VERSION,
            appPrefs.getGuidedTourCompletedVersion(),
        )
        assertFalse(
            "Automatic tour should not re-trigger after completion",
            appPrefs.shouldAutoShowGuidedTour(),
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "fr")
    fun `guided tour automatically detects system language and renders translated tour text`() {
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_card").fetchSemanticsNodes().isNotEmpty()
        }
        // French translation of "Next" ("Suivant") and "Skip" ("Passer")
        assertTrue(
            activityRule.onAllNodesWithText("Suivant").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            activityRule.onAllNodesWithText("Passer").fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
