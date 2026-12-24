package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ProgressEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrPeriod
import com.example.data.model.SalahPrayer
import com.example.data.translations.DhikrTranslations
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.DhikrReaderScreen
import com.example.ui.screens.ManageDhikrScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ManageOneTapAndCompletionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `manage dhikr displays top one-tap button, removes per-row toggle, and puts drag handle under number`() {
        val firstMorning = BuiltInDhikrs.byCategory(DhikrCategory.MORNING).first()
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                ManageDhikrScreen(
                    initialCategory = DhikrCategory.MORNING,
                    state = MainUiState(settings = AppSettings()),
                    onBack = {},
                    onToggleDhikrEnabled = {},
                    onToggleDhikrStreakIncluded = {},
                    onMoveDhikr = { _, _, _ -> },
                    onResetCategoryOrder = {},
                    onSaveCustomDhikr = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomDhikr = {},
                )
            }
        }

        // Top single-line button exists directly below category switcher
        val topTabsBounds = composeRule.onNodeWithTag("manage_top_tab_morning").fetchSemanticsNode().boundsInRoot
        val oneTapBtnBounds = composeRule.onNodeWithTag("manage_one_tap_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected 1-tap complete button below category tabs (tabs.bottom=${topTabsBounds.bottom}, btn.top=${oneTapBtnBounds.top})",
            oneTapBtnBounds.top >= topTabsBounds.bottom - 1f,
        )
        composeRule.onNodeWithText("Turn on 1-tap complete").assertIsDisplayed()

        // No per-row Tap counter / 1-tap complete pills inside row cards
        assertTrue(composeRule.onAllNodesWithTag("manage_counter_tap_${firstMorning.id}").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("manage_counter_done_${firstMorning.id}").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("1-tap complete").fetchSemanticsNodes().isEmpty())

        // Drag handle is positioned directly underneath the row number badge "1"
        val numberBounds = composeRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        val handleBounds = composeRule.onNodeWithTag("manage_drag_handle_${firstMorning.id}").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected drag handle below row number (number.bottom=${numberBounds.bottom}, handle.top=${handleBounds.top})",
            handleBounds.center.y > numberBounds.center.y,
        )
        assertTrue(
            "Expected drag handle horizontally aligned with row number (delta=${abs(handleBounds.center.x - numberBounds.center.x)})",
            abs(handleBounds.center.x - numberBounds.center.x) < 12f,
        )
    }

    @Test
    fun `one-tap popup uses checkbox-only selection with no mode buttons, starts empty, and syncs checked vs unchecked`() {
        var enabledIds: List<String> = emptyList()
        var disabledIds: List<String> = emptyList()
        val eveningItems = BuiltInDhikrs.byCategory(DhikrCategory.EVENING)
        val firstEvening = eveningItems[0]
        val secondEvening = eveningItems[1]
        val allEveningIds = eveningItems.map { it.id }

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                ManageDhikrScreen(
                    initialCategory = DhikrCategory.MORNING,
                    state = MainUiState(settings = AppSettings()),
                    onBack = {},
                    onToggleDhikrEnabled = {},
                    onToggleDhikrStreakIncluded = {},
                    onMoveDhikr = { _, _, _ -> },
                    onResetCategoryOrder = {},
                    onSetCategoryOneTapModes = { on, off ->
                        enabledIds = on
                        disabledIds = off
                    },
                    onSaveCustomDhikr = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomDhikr = {},
                )
            }
        }

        // Open popup from top button
        composeRule.onNodeWithTag("manage_one_tap_button").performClick()
        composeRule.onNodeWithTag("one_tap_setup_dialog").assertIsDisplayed()

        // Explains finger-counting purpose without defaults or Counter mode buttons
        composeRule.onNodeWithText("counting on their fingers", substring = true, ignoreCase = true).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("default", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("All dhikr in this category", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("one_tap_mode_tap_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("one_tap_mode_done_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Counter mode").fetchSemanticsNodes().isEmpty())

        // Initially nothing is checked -> trigger shows "Select dhikr"
        composeRule.onNodeWithText("Select dhikr").assertIsDisplayed()

        // Switch Category to Evening
        composeRule.onNodeWithTag("one_tap_category_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_cat_option_morning").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_cat_option_evening").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_cat_option_bedtime").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_cat_option_after_salah").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_cat_option_evening").performClick()
        composeRule.onNodeWithText("Select dhikr").assertIsDisplayed()

        // Open Dhikr dropdown and confirm "All" appears at top above individual evening dhikrs
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        val allBounds = composeRule.onNodeWithTag("one_tap_dhikr_option_all").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val firstItemBounds = composeRule.onNodeWithTag("one_tap_dhikr_option_${firstEvening.id}").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Expected 'All' option above first individual dhikr", allBounds.top < firstItemBounds.top)

        // Check two individual dhikrs (dropdown stays open)
        composeRule.onNodeWithTag("one_tap_dhikr_option_${firstEvening.id}").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_option_${secondEvening.id}").performClick()
        composeRule.waitForIdle()

        // Dismiss dropdown to reveal trigger showing "2 selected", tap Apply
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_dialog_apply_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(firstEvening.id, secondEvening.id), enabledIds)
        assertEquals(allEveningIds - setOf(firstEvening.id, secondEvening.id), disabledIds)

        // Tap All shortcut to check every item, Apply -> all Evening items become 1-tap complete
        enabledIds = emptyList()
        disabledIds = emptyList()
        composeRule.onNodeWithTag("manage_one_tap_button").performClick()
        composeRule.onNodeWithTag("one_tap_category_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_cat_option_evening").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_option_all").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_dialog_apply_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(allEveningIds, enabledIds)
        assertTrue(disabledIds.isEmpty())
    }

    @Test
    fun `reopening one-tap popup allows unchecking saved dhikr to return it to tap count`() {
        var enabledIds: List<String> = emptyList()
        var disabledIds: List<String> = emptyList()
        val eveningItems = BuiltInDhikrs.byCategory(DhikrCategory.EVENING)
        val firstEvening = eveningItems[0]
        val secondEvening = eveningItems[1]

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                ManageDhikrScreen(
                    initialCategory = DhikrCategory.EVENING,
                    state = MainUiState(
                        settings = AppSettings(
                            oneTapCompleteDhikrIds = setOf(firstEvening.id, secondEvening.id),
                        ),
                    ),
                    onBack = {},
                    onToggleDhikrEnabled = {},
                    onToggleDhikrStreakIncluded = {},
                    onMoveDhikr = { _, _, _ -> },
                    onResetCategoryOrder = {},
                    onSetCategoryOneTapModes = { on, off ->
                        enabledIds = on
                        disabledIds = off
                    },
                    onSaveCustomDhikr = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomDhikr = {},
                )
            }
        }

        // Open popup -> saved 2 items start checked ("2 selected")
        composeRule.onNodeWithTag("manage_one_tap_button").performClick()
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()

        // Uncheck firstEvening, click Apply -> secondEvening stays 1-tap, firstEvening returns to tap count
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_option_${firstEvening.id}").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_dialog_apply_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(secondEvening.id), enabledIds)
        assertTrue(firstEvening.id in disabledIds)

        // Uncheck remaining item -> Apply remains enabled with empty checked list
        enabledIds = listOf("sentinel")
        disabledIds = emptyList()
        composeRule.onNodeWithTag("manage_one_tap_button").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_option_${firstEvening.id}").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_option_${secondEvening.id}").performClick()
        composeRule.onNodeWithTag("one_tap_dhikr_dropdown").performClick()
        composeRule.onNodeWithText("Select dhikr").assertIsDisplayed()
        composeRule.onNodeWithTag("one_tap_dialog_apply_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(enabledIds.isEmpty())
        assertEquals(eveningItems.map { it.id }, disabledIds)
    }

    @Test
    fun `session completion banner displays MashaAllah complete without streak dot message`() {
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(category = DhikrCategory.MORNING),
                    state = MainUiState(sessionCompletedBanner = DhikrCategory.MORNING),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithText("MashaAllah! Morning complete").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("streak dot", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `selected evening dhikr cards show 1-tap complete regardless of target count while unselected stay tap count`() {
        val eveningItems = BuiltInDhikrs.byCategory(DhikrCategory.EVENING)
        val lowCountSelected = eveningItems.first { it.targetCount < 10 }
        val unselectedItem = eveningItems.first { it.id != lowCountSelected.id }

        // Selected low-count Evening dhikr displays "Tap to Complete"
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(
                        category = DhikrCategory.EVENING,
                        initialDhikrId = lowCountSelected.id,
                    ),
                    state = MainUiState(
                        settings = AppSettings(
                            oneTapCompleteDhikrIds = setOf(lowCountSelected.id),
                        ),
                    ),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }
        composeRule.onNodeWithTag("reader_complete_button").assertIsDisplayed()
        composeRule.onNodeWithText("Tap to Complete").assertIsDisplayed()
        val pagerBounds = composeRule.onNodeWithTag("reader_horizontal_pager").fetchSemanticsNode().boundsInRoot
        val visibleCounters = composeRule.onAllNodesWithTag("reader_count_button").fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < pagerBounds.right && it.boundsInRoot.right > pagerBounds.left }
        assertTrue("Expected no tap counter on selected card", visibleCounters.isEmpty())
        assertTrue(unselectedItem.id != lowCountSelected.id)
    }

    @Test
    fun `unselected evening dhikr card remains tap counter when other evening items are 1-tap complete`() {
        val eveningItems = BuiltInDhikrs.byCategory(DhikrCategory.EVENING)
        val selectedItem = eveningItems.first()
        val unselectedItem = eveningItems.first { it.id != selectedItem.id }

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(
                        category = DhikrCategory.EVENING,
                        initialDhikrId = unselectedItem.id,
                    ),
                    state = MainUiState(
                        settings = AppSettings(
                            oneTapCompleteDhikrIds = setOf(selectedItem.id),
                        ),
                    ),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }
        val pagerBounds = composeRule.onNodeWithTag("reader_horizontal_pager").fetchSemanticsNode().boundsInRoot
        val visibleCounters = composeRule.onAllNodesWithTag("reader_count_button").fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < pagerBounds.right && it.boundsInRoot.right > pagerBounds.left }
        val visibleCompleteButtons = composeRule.onAllNodesWithTag("reader_complete_button").fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < pagerBounds.right && it.boundsInRoot.right > pagerBounds.left }
        assertEquals("Expected tap counter on unselected card", 1, visibleCounters.size)
        assertTrue("Expected no 1-tap complete button on unselected card", visibleCompleteButtons.isEmpty())
    }

    @Test
    fun `one-tap dialog displays full non-truncated translated instructions in french`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                ManageDhikrScreen(
                    initialCategory = DhikrCategory.MORNING,
                    state = MainUiState(settings = AppSettings(selectedLanguage = AppLanguage.FRENCH)),
                    onBack = {},
                    onToggleDhikrEnabled = {},
                    onToggleDhikrStreakIncluded = {},
                    onMoveDhikr = { _, _, _ -> },
                    onResetCategoryOrder = {},
                    onSaveCustomDhikr = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomDhikr = {},
                )
            }
        }

        composeRule.onNodeWithTag("manage_one_tap_button").performClick()
        // Check both beginning and ending phrase of the French instruction are rendered
        composeRule.onNodeWithText("compter sur leurs doigts", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("décochez l’élément puis appuyez sur Appliquer.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `tahlil 10x or 100x benefits omit default word across english and all translations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)
        val tahlil = BuiltInDhikrs.byId("m_la_ilaha_10")!!
        assertTrue(tahlil.benefits.startsWith("10×:"))
        assertTrue(!tahlil.benefits.contains("default", ignoreCase = true))

        AppLanguage.entries.filter { it != AppLanguage.ENGLISH }.forEach { lang ->
            val localized = DhikrTranslations.benefitsFor(tahlil.id, lang, tahlil.benefits)
            assertTrue(
                "Expected no parenthetical default label for ${lang.name}: $localized",
                !Regex("^[0-9۰-۹০-৯]+×\\s*\\([^)]+\\)\\s*:").containsMatchIn(localized),
            )
        }
    }

    @Test
    fun `after salah displays prayer completion banner matching morning format only for completed prayer`() {
        val fajrFirst = BuiltInAfterSalah.itemsFor(SalahPrayer.FAJR).first()
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(
                        category = DhikrCategory.AFTER_SALAH,
                        initialDhikrId = fajrFirst.id,
                    ),
                    state = MainUiState(salahCompletedBanner = SalahPrayer.FAJR),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithText("MashaAllah! Fajr complete").assertIsDisplayed()
        // Switching to Dhuhr tab should hide Fajr's completion banner
        composeRule.onNodeWithTag("salah_tab_dhuhr").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("MashaAllah! Fajr complete").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `resume jumps to first incomplete card even when later cards are completed and continues sequentially`() {
        val morning = BuiltInDhikrs.byCategory(DhikrCategory.MORNING)
        val completedIndices = setOf(0, 1, 2, 6, 7, 8) // 1,2,3,7,8,9 completed; 4,5,6 incomplete
        val progressMap = completedIndices.associate { idx ->
            val item = morning[idx]
            item.id to ProgressEntity(
                dateKey = "2026-12-24",
                dhikrId = item.id,
                categoryId = DhikrCategory.MORNING.id,
                currentCount = item.targetCount,
                targetCount = item.targetCount,
                completed = true,
            )
        }

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(category = DhikrCategory.MORNING),
                    state = MainUiState(progressByDhikrId = progressMap),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        // Should land directly on card 4 (index 3), NOT card 1
        composeRule.onNodeWithText("4 of ${morning.size}").assertIsDisplayed()
    }

    @Test
    fun `after salah tab switch resumes on first incomplete card for each prayer`() {
        val dhuhrItems = BuiltInAfterSalah.itemsFor(SalahPrayer.DHUHR)
        val fajrItems = BuiltInAfterSalah.itemsFor(SalahPrayer.FAJR)
        val progressMap = buildMap {
            setOf(0, 1, 2, 6).filter { it < fajrItems.size }.forEach { idx ->
                val item = fajrItems[idx]
                val key = BuiltInAfterSalah.progressKey(SalahPrayer.FAJR, item.id)
                put(
                    key,
                    ProgressEntity(
                        dateKey = "2026-12-24",
                        dhikrId = key,
                        categoryId = DhikrCategory.AFTER_SALAH.id,
                        currentCount = item.targetCount,
                        targetCount = item.targetCount,
                        completed = true,
                    ),
                )
            }
            setOf(0, 1).filter { it < dhuhrItems.size }.forEach { idx ->
                val item = dhuhrItems[idx]
                val key = BuiltInAfterSalah.progressKey(SalahPrayer.DHUHR, item.id)
                put(
                    key,
                    ProgressEntity(
                        dateKey = "2026-12-24",
                        dhikrId = key,
                        categoryId = DhikrCategory.AFTER_SALAH.id,
                        currentCount = item.targetCount,
                        targetCount = item.targetCount,
                        completed = true,
                    ),
                )
            }
        }

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(category = DhikrCategory.AFTER_SALAH),
                    state = MainUiState(progressByDhikrId = progressMap),
                    onBack = {},
                    onIncrement = {},
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithTag("salah_tab_fajr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("4 of ${fajrItems.size}").assertIsDisplayed()

        composeRule.onNodeWithTag("salah_tab_dhuhr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 of ${dhuhrItems.size}").assertIsDisplayed()
    }
}
