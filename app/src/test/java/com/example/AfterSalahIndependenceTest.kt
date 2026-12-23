package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.ProgressEntity
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrPeriod
import com.example.data.model.SalahPrayer
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.DhikrReaderScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class AfterSalahIndependenceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `completing all fajr adhkar leaves dhuhr asr maghrib and isha uncompleted and uses per-prayer keys`() {
        val fajrItems = BuiltInAfterSalah.itemsFor(SalahPrayer.FAJR)
        val fajrCompletedMap = fajrItems.associate { item ->
            val key = BuiltInAfterSalah.progressKey(SalahPrayer.FAJR, item.id)
            key to ProgressEntity(
                dateKey = "2026-12-23",
                dhikrId = key,
                categoryId = DhikrCategory.AFTER_SALAH.id,
                currentCount = item.targetCount,
                targetCount = item.targetCount,
                completed = true,
            )
        }
        val state = MainUiState(
            settings = AppSettings(),
            progressByDhikrId = fajrCompletedMap,
        )

        // Verify state-level independence across all 5 prayers
        assertTrue(fajrItems.all { state.isCompleted(it, BuiltInAfterSalah.progressKey(SalahPrayer.FAJR, it.id)) })
        listOf(SalahPrayer.DHUHR, SalahPrayer.ASR, SalahPrayer.MAGHRIB, SalahPrayer.ISHA).forEach { prayer ->
            val prayerItems = BuiltInAfterSalah.itemsFor(prayer)
            prayerItems.forEach { item ->
                val key = BuiltInAfterSalah.progressKey(prayer, item.id)
                assertFalse("Expected ${prayer.id}:${item.id} to be uncompleted", state.isCompleted(item, key))
                assertEquals("Expected ${prayer.id}:${item.id} count to be 0", 0, state.currentCountFor(item, key))
            }
        }

        var tappedKey: String? = null
        var resetPrayer: SalahPrayer? = null

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(
                        category = DhikrCategory.AFTER_SALAH,
                        initialDhikrId = "s_ilman_nafian_fajr", // starts on Fajr tab
                    ),
                    state = state,
                    onBack = {},
                    onIncrement = {},
                    onIncrementForKey = { _, key -> tappedKey = key },
                    onResetSingle = {},
                    onResetSession = {},
                    onResetSalahPrayer = { prayer -> resetPrayer = prayer },
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        // Reset on Fajr targets only Fajr
        composeRule.onNodeWithTag("reader_reset_session_button").performClick()
        assertEquals(SalahPrayer.FAJR, resetPrayer)

        // Switch to each other prayer tab and confirm tapping emits that prayer's own independent key
        listOf(SalahPrayer.DHUHR, SalahPrayer.ASR, SalahPrayer.MAGHRIB, SalahPrayer.ISHA).forEach { prayer ->
            tappedKey = null
            composeRule.onNodeWithTag("salah_tab_${prayer.id}").performClick()
            composeRule.waitForIdle()
            val pagerBounds = composeRule.onNodeWithTag("reader_horizontal_pager").fetchSemanticsNode().boundsInRoot
            val visibleCounters = composeRule.onAllNodesWithTag("reader_count_button").fetchSemanticsNodes()
                .filter { it.boundsInRoot.left < pagerBounds.right && it.boundsInRoot.right > pagerBounds.left }
            assertTrue("Expected tap counter visible on ${prayer.id} card", visibleCounters.isNotEmpty())
            // Tap the first visible count button
            composeRule.onAllNodesWithTag("reader_count_button")[0].performClick()
            composeRule.waitForIdle()
            assertEquals(
                BuiltInAfterSalah.progressKey(prayer, BuiltInAfterSalah.itemsFor(prayer).first().id),
                tappedKey,
            )
        }
    }

    @Test
    fun `after salah page shows fire trophy and history links above prayer tabs`() {
        var openedAchievements = false
        var openedHistory = false

        val state = MainUiState(
            settings = AppSettings(),
            salahStreakStats = com.example.data.model.SalahStreakStats(
                currentStreakDays = 3,
                longestStreakDays = 7,
                totalFajr = 4,
                totalDhuhr = 5,
                totalAsr = 3,
                totalMaghrib = 2,
                totalIsha = 4,
            ),
        )

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(category = DhikrCategory.AFTER_SALAH),
                    state = state,
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                    onOpenAchievements = { openedAchievements = true },
                    onOpenStreakHistory = { openedHistory = true },
                )
            }
        }

        val linksBounds = composeRule.onNodeWithTag("salah_streak_links_row").fetchSemanticsNode().boundsInRoot
        val tabsBounds = composeRule.onNodeWithTag("salah_prayer_tabs").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Fire/Trophy and History links must appear above the 5 salah prayer tabs",
            linksBounds.bottom <= tabsBounds.top + 1f,
        )

        composeRule.onNodeWithTag("salah_streak_summary_pill").assertIsDisplayed().performClick()
        assertTrue("Expected Fire/Trophy pill to open Achievements", openedAchievements)

        composeRule.onNodeWithTag("salah_history_link").assertIsDisplayed().performClick()
        assertTrue("Expected History link to open StreakHistory", openedHistory)
    }

    @Test
    fun `streak history screen orders after salah stats five prayers weekly and monthly calendars under main calendar`() {
        val state = MainUiState(
            settings = AppSettings(),
            todayDateKey = "2026-12-23",
            salahStreakRecords = mapOf(
                "2026-12-23" to com.example.data.model.SalahStreakDay(
                    dateKey = "2026-12-23",
                    fajrDone = true,
                    dhuhrDone = true,
                    maghribDone = true,
                ),
            ),
            salahStreakStats = com.example.data.model.SalahStreakStats(
                currentStreakDays = 1,
                longestStreakDays = 1,
                totalAllFive = 2,
                totalFajr = 1,
                totalDhuhr = 1,
                totalMaghrib = 1,
            ),
        )

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = false) {
                com.example.ui.screens.StreakHistoryScreen(
                    state = state,
                    onBack = {},
                )
            }
        }

        val listNode = composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
        val orderedTags = listOf(
            "streak_calendar_card",
            "salah_streak_stats_row",
            "salah_five_prayers_row",
            "salah_weekly_card",
            "salah_monthly_calendar_card",
        )
        orderedTags.forEach { tag ->
            listNode.performScrollToNode(androidx.compose.ui.test.hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        // Verify relative vertical order of adjacent pairs visible on screen
        listNode.performScrollToNode(androidx.compose.ui.test.hasTestTag("salah_weekly_card"))
        val statsRowBounds = composeRule.onNodeWithTag("salah_streak_stats_row").fetchSemanticsNode().boundsInRoot
        val fiveRowBounds = composeRule.onNodeWithTag("salah_five_prayers_row").fetchSemanticsNode().boundsInRoot
        val weeklyBounds = composeRule.onNodeWithTag("salah_weekly_card").fetchSemanticsNode().boundsInRoot
        assertTrue("Five prayers row must be under stats row", fiveRowBounds.top >= statsRowBounds.bottom - 1f)
        assertTrue("Weekly calendar must be under five prayers row", weeklyBounds.top >= fiveRowBounds.bottom - 1f)
        composeRule.onNode(
            androidx.compose.ui.test.hasText("All 5") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("salah_five_prayers_row")),
        ).assertIsDisplayed()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("2") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("salah_five_prayers_row")),
        ).assertIsDisplayed()

        listNode.performScrollToNode(androidx.compose.ui.test.hasTestTag("salah_monthly_calendar_card"))
        val weeklyBounds2 = composeRule.onNodeWithTag("salah_weekly_card").fetchSemanticsNode().boundsInRoot
        val monthlyBounds = composeRule.onNodeWithTag("salah_monthly_calendar_card").fetchSemanticsNode().boundsInRoot
        assertTrue("Monthly calendar must be under weekly calendar", monthlyBounds.top >= weeklyBounds2.bottom - 1f)
    }

    @Test
    fun `home achievements and after salah awards pages show only their respective counts`() {
        val mixedState = MainUiState(
            settings = AppSettings(),
            totalCompletedDhikrs = 42,
            totalCompletedSalahDhikrs = 17,
            streakStats = com.example.data.model.StreakStats(
                currentStreakDays = 4,
                longestStreakDays = 9,
                totalMorning = 3,
                totalEvening = 1,
            ),
            salahStreakStats = com.example.data.model.SalahStreakStats(
                currentStreakDays = 2,
                longestStreakDays = 5,
                totalFajr = 2,
                totalDhuhr = 1,
            ),
        )

        val modeState = androidx.compose.runtime.mutableStateOf(0) // 0=Home, 1=Achievements, 2=SalahAchievements
        var homeNavigatedRoute: AppRoute? = null

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                when (modeState.value) {
                    0 -> com.example.ui.screens.HomeScreen(
                        state = mixedState,
                        onNavigate = { homeNavigatedRoute = it },
                    )
                    1 -> com.example.ui.screens.AchievementsScreen(
                        state = mixedState,
                        onBack = {},
                    )
                    else -> com.example.ui.screens.SalahAchievementsScreen(
                        state = mixedState,
                        onBack = {},
                    )
                }
            }
        }

        // Home "Your week" Fire & Trophy pill navigates to AppRoute.Achievements
        composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("streak_summary_pill"))
        composeRule.onNodeWithTag("streak_summary_pill").assertIsDisplayed().performClick()
        assertEquals(AppRoute.Achievements, homeNavigatedRoute)

        // Home ("Your week") awards card shows 42 total dhikrs and 9 longest streak, never 17 or 5
        composeRule.runOnUiThread { modeState.value = 1 }
        composeRule.waitForIdle()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("42") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("achievements_stats_card")),
        ).assertIsDisplayed()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("9") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("achievements_stats_card")),
        ).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("salah_achievements_stats_card").fetchSemanticsNodes().size)

        // After Salah Awards screen shows 17 total dhikrs and 5 longest streak
        composeRule.runOnUiThread { modeState.value = 2 }
        composeRule.waitForIdle()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("17") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("salah_achievements_stats_card")),
        ).assertIsDisplayed()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("5") and
                androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("salah_achievements_stats_card")),
        ).assertIsDisplayed()
    }
}
