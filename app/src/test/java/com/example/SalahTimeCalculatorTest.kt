package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.SalahTimeCalculator
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrPeriod
import com.example.data.model.SalahPrayer
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.DhikrReaderScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class SalahTimeCalculatorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun cal(tzId: String, year: Int, month1Based: Int, day: Int, hour: Int, minute: Int): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(year, month1Based - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    @Test
    fun `winter London advances to Isha well before 8pm and switches 1 hour before each prayer`() {
        val tz = TimeZone.getTimeZone("Europe/London")
        val times = SalahTimeCalculator.calculatePrayerMinutes(
            year = 2026,
            month = 12,
            day = 26,
            latitude = 51.5,
            longitude = -0.1,
            tzOffsetHours = tz.getOffset(cal("Europe/London", 2026, 12, 26, 12, 0).timeInMillis) / 3_600_000.0,
        )
        val thresholds = SalahTimeCalculator.buildSwitchThresholds(times, advanceMinutes = 60)

        // Maghrib in London late Dec is ~15:56, Isha ~17:55
        assertTrue("Expected Fajr < Dhuhr", thresholds.fajr < thresholds.dhuhr)
        assertTrue("Expected Dhuhr < Asr", thresholds.dhuhr < thresholds.asr)
        assertTrue("Expected Asr < Maghrib", thresholds.asr < thresholds.maghrib)
        assertTrue("Expected Maghrib < Isha", thresholds.maghrib < thresholds.isha)
        assertTrue("Expected Isha switch before 18:00 in winter London, was ${thresholds.isha}", thresholds.isha < 18 * 60)

        // Previously hardcoded logic kept 18:00..19:59 on MAGHRIB — now it MUST be ISHA
        val at1830 = SalahTimeCalculator.activePrayerFor(
            now = cal("Europe/London", 2026, 12, 26, 18, 30),
            latitude = 51.5,
            longitude = -0.1,
        )
        assertEquals(SalahPrayer.ISHA, at1830)

        // One minute before Isha switch -> still MAGHRIB
        val beforeIshaMin = thresholds.isha - 1
        val beforeIsha = SalahTimeCalculator.activePrayerFor(
            now = cal("Europe/London", 2026, 12, 26, beforeIshaMin / 60, beforeIshaMin % 60),
            latitude = 51.5,
            longitude = -0.1,
        )
        assertEquals(SalahPrayer.MAGHRIB, beforeIsha)

        // Exact Isha switch minute -> ISHA
        val atIshaSwitch = SalahTimeCalculator.activePrayerFor(
            now = cal("Europe/London", 2026, 12, 26, thresholds.isha / 60, thresholds.isha % 60),
            latitude = 51.5,
            longitude = -0.1,
        )
        assertEquals(SalahPrayer.ISHA, atIshaSwitch)
    }

    @Test
    fun `summer London advances smoothly through all five prayers without stuck Maghrib`() {
        val seen = mutableSetOf<SalahPrayer>()
        for (hour in 0..23) {
            val prayer = SalahTimeCalculator.activePrayerFor(
                now = cal("Europe/London", 2026, 6, 21, hour, 30),
                latitude = 51.5,
                longitude = -0.1,
            )
            seen += prayer
        }
        assertEquals(SalahPrayer.entries.toSet(), seen)
    }

    @Test
    fun `timezone fallback works without cached GPS coordinates`() {
        val at1830NoGps = SalahTimeCalculator.activePrayerFor(
            now = cal("Europe/London", 2026, 12, 26, 18, 30),
            latitude = null,
            longitude = null,
        )
        assertEquals(SalahPrayer.ISHA, at1830NoGps)

        val meccaNoon = SalahTimeCalculator.activePrayerFor(
            now = cal("Asia/Riyadh", 2026, 12, 26, 12, 15),
            latitude = null,
            longitude = null,
        )
        assertEquals(SalahPrayer.DHUHR, meccaNoon)
    }

    @Test
    fun `extreme high latitudes never produce NaN and always yield valid prayers`() {
        for (month in listOf(6, 12)) {
            val times = SalahTimeCalculator.calculatePrayerMinutes(
                year = 2026,
                month = month,
                day = 21,
                latitude = 69.6,
                longitude = 18.9,
                tzOffsetHours = if (month == 6) 2.0 else 1.0,
            )
            assertTrue(times.fajr.isFinite())
            assertTrue(times.dhuhr.isFinite())
            assertTrue(times.asr.isFinite())
            assertTrue(times.maghrib.isFinite())
            assertTrue(times.isha.isFinite())
            val thresholds = SalahTimeCalculator.buildSwitchThresholds(times)
            assertTrue(thresholds.fajr < thresholds.dhuhr)
            assertTrue(thresholds.dhuhr < thresholds.asr)
            assertTrue(thresholds.asr < thresholds.maghrib)
            assertTrue(thresholds.maghrib < thresholds.isha)
        }
    }

    @Test
    fun `reader auto-advances from Maghrib to Isha when prayer window changes even if incomplete`() {
        val currentPrayerState = mutableStateOf(SalahPrayer.MAGHRIB)

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.EVENING, isDay = false) {
                DhikrReaderScreen(
                    route = AppRoute.Reader(category = DhikrCategory.AFTER_SALAH),
                    state = MainUiState(
                        currentSalahPrayer = currentPrayerState.value,
                        settings = AppSettings(),
                        progressByDhikrId = emptyMap(), // none completed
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

        composeRule.onNodeWithTag("salah_tab_maghrib").assertIsSelected()

        composeRule.runOnUiThread {
            currentPrayerState.value = SalahPrayer.ISHA
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("salah_tab_isha").assertIsSelected()
    }
}
