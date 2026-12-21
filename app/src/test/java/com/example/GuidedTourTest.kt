package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.ui.navigation.AppRoute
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
    fun `viewmodel auto-starts once, persists skip, and manual replay never resets automatic tracking`() {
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

        // Walk through all stops then finish -> returns cleanly to Settings and keeps automatic completion intact
        val total = vm2.guidedTourState.value.totalSteps
        assertEquals(6, total)
        repeat(total - 1) {
            vm2.nextTourStep()
        }
        assertEquals(GuidedTourTargetId.HOME_COLLECTIONS, vm2.guidedTourState.value.currentStep?.id)
        vm2.finishGuidedTour()
        assertFalse(vm2.guidedTourState.value.isActive)
        assertEquals(AppRoute.Settings, vm2.currentRoute.value)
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
    fun `guided tour UI displays 3D SVG hand and navigates across all 6 live stops`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.drawable.ic_guided_tour_hand))

        // MainActivity automatically launches the guided tour on clean state
        activityRule.waitUntil(timeoutMillis = 5_000) {
            activityRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithTag("guided_tour_hand").assertIsDisplayed()
        activityRule.onNodeWithTag("guided_tour_card").assertIsDisplayed()

        // Step through all 6 stops using the real Next button
        repeat(5) { step ->
            activityRule.onNodeWithTag("guided_tour_next_button").performClick()
            activityRule.waitForIdle()
            activityRule.onNodeWithTag("guided_tour_hand").assertIsDisplayed()
        }

        // Previous button steps back cleanly and Next advances to Done
        activityRule.onNodeWithTag("guided_tour_prev_button").performClick()
        activityRule.waitForIdle()
        activityRule.onNodeWithTag("guided_tour_next_button").performClick()
        activityRule.waitForIdle()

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
}
