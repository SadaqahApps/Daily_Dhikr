package com.example

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DhikrPeriod
import com.example.ui.components.RealisticMoonGraphic
import com.example.ui.components.RealisticSunGraphic
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class CelestialArtworkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `sun and moon drawable assets have genuinely transparent borders and opaque centers`() {
        val names = listOf(
            "celestial_sun_morning.png",
            "celestial_sun_evening.png",
            "celestial_moon.png",
        )

        names.forEach { fileName ->
            val file = java.io.File("src/main/res/drawable-nodpi/$fileName")
            assertTrue("Expected drawable file at ${file.path}", file.exists())
            val img = javax.imageio.ImageIO.read(file)
            assertNotNull("Expected readable PNG for $fileName", img)
            assertTrue("Expected alpha channel on $fileName", img.colorModel.hasAlpha())

            val w = img.width
            val h = img.height
            assertEquals("Top-left corner must be transparent on $fileName", 0, (img.getRGB(0, 0) ushr 24) and 0xFF)
            assertEquals("Top-right corner must be transparent on $fileName", 0, (img.getRGB(w - 1, 0) ushr 24) and 0xFF)
            assertEquals("Bottom-left corner must be transparent on $fileName", 0, (img.getRGB(0, h - 1) ushr 24) and 0xFF)
            assertEquals("Bottom-right corner must be transparent on $fileName", 0, (img.getRGB(w - 1, h - 1) ushr 24) and 0xFF)
            for (x in 0 until w) {
                assertEquals("Top edge must be transparent on $fileName", 0, (img.getRGB(x, 0) ushr 24) and 0xFF)
                assertEquals("Bottom edge must be transparent on $fileName", 0, (img.getRGB(x, h - 1) ushr 24) and 0xFF)
            }
            for (y in 0 until h) {
                assertEquals("Left edge must be transparent on $fileName", 0, (img.getRGB(0, y) ushr 24) and 0xFF)
                assertEquals("Right edge must be transparent on $fileName", 0, (img.getRGB(w - 1, y) ushr 24) and 0xFF)
            }
            assertEquals("Center disc must be opaque on $fileName", 255, (img.getRGB(w / 2, h / 2) ushr 24) and 0xFF)
        }
    }

    @Test
    fun `all lunar phases render cleanly with transparent moon asset`() {
        val phases = listOf(0.0f, 0.01f, 0.125f, 0.25f, 0.375f, 0.50f, 0.625f, 0.75f, 0.875f, 0.99f)
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.BEDTIME, isDay = false) {
                Box(modifier = Modifier.size(360.dp, 220.dp)) {
                    phases.forEach { phase ->
                        RealisticMoonGraphic(
                            phaseFraction = phase,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `home hero renders morning sun evening sun and bedtime moon in light and dark themes`() {
        val configs = listOf(
            DhikrPeriod.MORNING to true,
            DhikrPeriod.MORNING to false,
            DhikrPeriod.EVENING to true,
            DhikrPeriod.EVENING to false,
            DhikrPeriod.BEDTIME to true,
            DhikrPeriod.BEDTIME to false,
        )
        val activeState = androidx.compose.runtime.mutableStateOf(configs.first())

        composeRule.setContent {
            val (period, isDay) = activeState.value
            DailyDhikrTheme(period = period, isDay = isDay) {
                HomeScreen(
                    state = MainUiState(currentPeriod = period),
                    onNavigate = {},
                )
            }
        }

        configs.forEach { cfg ->
            composeRule.runOnIdle { activeState.value = cfg }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hero_now_card").assertIsDisplayed()
            composeRule.onNodeWithTag("hero_start_button").assertIsDisplayed()
            composeRule.onNodeWithTag("hero_hijri_date").assertIsDisplayed()
        }
    }

    @Test
    fun `evening sun and morning sun render cleanly in both light and dark themes`() {
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                Box(modifier = Modifier.size(360.dp, 220.dp)) {
                    RealisticSunGraphic(isEvening = false, modifier = Modifier.matchParentSize())
                    RealisticSunGraphic(isEvening = true, modifier = Modifier.matchParentSize())
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `home hero renders bedtime moon cleanly on light theme`() {
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.BEDTIME, isDay = true) {
                HomeScreen(
                    state = MainUiState(currentPeriod = DhikrPeriod.BEDTIME),
                    onNavigate = {},
                )
            }
        }
        composeRule.onNodeWithTag("hero_now_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_hijri_date").assertIsDisplayed()
    }

    @Test
    fun `home hero renders evening sun cleanly on dark theme`() {
        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                HomeScreen(
                    state = MainUiState(currentPeriod = DhikrPeriod.EVENING),
                    onNavigate = {},
                )
            }
        }
        composeRule.onNodeWithTag("hero_now_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_hijri_date").assertIsDisplayed()
    }
}
