package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhikrOrderAndStreakTest {

    private fun sampleItem(
        id: String,
        category: DhikrCategory,
        isCustom: Boolean = false,
    ) = DhikrItem(
        id = id,
        category = category,
        title = id,
        arabic = "سُبْحَانَ اللَّهِ",
        transliteration = "Subhanallah",
        translation = "Glory be to Allah",
        benefits = "",
        reference = "",
        targetCount = 1,
        isCustom = isCustom,
    )

    @Test
    fun `orderedItems applies saved order and appends unknown items in default order`() {
        val a = sampleItem("a", DhikrCategory.MORNING)
        val b = sampleItem("b", DhikrCategory.MORNING)
        val c = sampleItem("c", DhikrCategory.MORNING)
        val d = sampleItem("d", DhikrCategory.MORNING)

        val settings = AppSettings(
            dhikrOrderMap = mapOf(DhikrCategory.MORNING.id to listOf("c", "deleted_id", "a")),
        )

        val ordered = settings.orderedItems(DhikrCategory.MORNING.id, listOf(a, b, c, d))
        assertEquals(listOf("c", "a", "b", "d"), ordered.map { it.id })
    }

    @Test
    fun `isDhikrIncludedInStreak respects defaults, period assignment, and overrides`() {
        val morningBuiltIn = sampleItem("m1", DhikrCategory.MORNING)
        val morningExcluded = sampleItem("m2", DhikrCategory.MORNING)
        val customUnassigned = sampleItem("c1", DhikrCategory.CUSTOM, isCustom = true)
        val customAssigned = sampleItem("c2", DhikrCategory.CUSTOM, isCustom = true)
        val customAssignedExcluded = sampleItem("c3", DhikrCategory.CUSTOM, isCustom = true)
        val afterSalah = sampleItem("s1", DhikrCategory.AFTER_SALAH)

        val settings = AppSettings(
            customDhikrPeriodMap = mapOf(
                "c2" to DhikrCategory.EVENING.id,
                "c3" to DhikrCategory.BEDTIME.id,
            ),
            streakIncludedOverrides = mapOf(
                "m2" to false,
                "c3" to false,
            ),
        )

        assertTrue(settings.isDhikrIncludedInStreak(morningBuiltIn))
        assertFalse(settings.isDhikrIncludedInStreak(morningExcluded))
        assertFalse(settings.isDhikrIncludedInStreak(customUnassigned))
        assertTrue(settings.isDhikrIncludedInStreak(customAssigned))
        assertFalse(settings.isDhikrIncludedInStreak(customAssignedExcluded))
        assertFalse(settings.isDhikrIncludedInStreak(afterSalah))
    }

    @Test
    fun `AppPreferences persists dhikrOrderMap and streakIncludedOverrides across instances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferences(context)

        val updated = prefs.settings.value.copy(
            dhikrOrderMap = mapOf(
                DhikrCategory.MORNING.id to listOf("m_3", "m_1", "m_2"),
                DhikrCategory.CUSTOM.id to listOf("custom_9", "custom_2"),
            ),
            streakIncludedOverrides = mapOf(
                "m_2" to false,
                "custom_9" to true,
            ),
        )
        prefs.update { updated }

        val reloaded = AppPreferences(context).settings.value
        assertEquals(
            mapOf(
                DhikrCategory.MORNING.id to listOf("m_3", "m_1", "m_2"),
                DhikrCategory.CUSTOM.id to listOf("custom_9", "custom_2"),
            ),
            reloaded.dhikrOrderMap,
        )
        assertEquals(
            mapOf(
                "m_2" to false,
                "custom_9" to true,
            ),
            reloaded.streakIncludedOverrides,
        )
    }
}
