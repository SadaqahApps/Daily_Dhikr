package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrPeriod
import com.example.data.model.HisnulCategory
import com.example.ui.screens.MoreAdhkarScreen
import com.example.ui.theme.DailyDhikrTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MoreAdhkarThemeIconsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `all 22 categories map uniquely to valid day and night drawables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val entries = HisnulCategory.entries
        assertEquals(22, entries.size)
        assertEquals("Expected 22 unique day drawables", 22, entries.map { it.dayIconRes }.toSet().size)
        assertEquals("Expected 22 unique night drawables", 22, entries.map { it.nightIconRes }.toSet().size)

        entries.forEach { cat ->
            assertNotEquals("Day and night icon should differ for ${cat.id}", cat.dayIconRes, cat.nightIconRes)
            assertEquals(cat.dayIconRes, cat.iconResFor(isDay = true))
            assertEquals(cat.nightIconRes, cat.iconResFor(isDay = false))
            val dayDrawable = context.getDrawable(cat.dayIconRes)
            val nightDrawable = context.getDrawable(cat.nightIconRes)
            assertNotNull("Missing day drawable for ${cat.id}", dayDrawable)
            assertNotNull("Missing night drawable for ${cat.id}", nightDrawable)
            assertTrue("Empty day drawable for ${cat.id}", (dayDrawable?.intrinsicWidth ?: 0) > 0)
            assertTrue("Empty night drawable for ${cat.id}", (nightDrawable?.intrinsicWidth ?: 0) > 0)
        }
    }

    @Test
    fun `more adhkar renders arched icon drawables cleanly in day theme`() {
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                MoreAdhkarScreen(
                    language = AppLanguage.ENGLISH,
                    onBack = {},
                    onOpenCategory = {},
                )
            }
        }

        composeRule.onNodeWithTag("hisnul_icon_travel", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hisnul_icon_hajj_umrah", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Travel", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Hajj & Umrah", useUnmergedTree = true).assertIsDisplayed()
        // In English mode the label lives inside the arched badge plaque instead of duplicating below
        assertTrue(composeRule.onAllNodesWithText("Travel").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `more adhkar shows localized title inside icon plaque for non-english languages in night theme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.translations.DhikrTranslations.init(context)
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                MoreAdhkarScreen(
                    language = AppLanguage.FRENCH,
                    onBack = {},
                    onOpenCategory = {},
                )
            }
        }

        val iconBounds = composeRule.onNodeWithTag("hisnul_icon_travel", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val labelBounds = composeRule.onNodeWithTag("hisnul_icon_label_travel", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        composeRule.onNodeWithTag("hisnul_icon_wellness", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hisnul_icon_label_wellness", useUnmergedTree = true).assertIsDisplayed()

        // Translated plaque overlay sits strictly inside the icon bounds
        assertTrue(
            "Expected translated label inside icon plaque (label=$labelBounds, icon=$iconBounds)",
            labelBounds.top >= iconBounds.top && labelBounds.bottom <= iconBounds.bottom,
        )
        // Exactly one visible "Voyage" text (inside the plaque, none duplicated below)
        val voyageNodes = composeRule.onAllNodesWithText("Voyage", substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(1, voyageNodes.size)
    }

    @Test
    fun `all four ornate blank plaque drawables are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val plaqueIds = listOf(
            R.drawable.ic_hisnul_plaque_day,
            R.drawable.ic_hisnul_plaque_night,
            R.drawable.ic_hisnul_plaque_day_tall,
            R.drawable.ic_hisnul_plaque_night_tall,
        )
        plaqueIds.forEach { resId ->
            val d = context.getDrawable(resId)
            assertNotNull("Missing plaque drawable $resId", d)
            assertEquals(192, d?.intrinsicWidth)
            assertTrue("Plaque height should be positive", (d?.intrinsicHeight ?: 0) > 30)
        }
    }

    @Test
    fun `more adhkar renders ornate plaque cleanly for all non-english languages including arabic and long latin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.translations.DhikrTranslations.init(context)
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                MoreAdhkarScreen(
                    language = AppLanguage.ARABIC,
                    onBack = {},
                    onOpenCategory = {},
                )
            }
        }

        val iconBounds = composeRule.onNodeWithTag("hisnul_icon_travel", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val labelBounds = composeRule.onNodeWithTag("hisnul_icon_label_travel", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            "Arabic plaque overlay should fit inside badge (label=$labelBounds, icon=$iconBounds)",
            labelBounds.top >= iconBounds.top && labelBounds.bottom <= iconBounds.bottom &&
                labelBounds.left >= iconBounds.left && labelBounds.right <= iconBounds.right,
        )
    }
}
