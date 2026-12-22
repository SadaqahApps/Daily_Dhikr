package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.StreakDay
import com.example.data.model.StreakStats
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.screens.computeAchievements
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BookmarkWidgetAndBadgesTest {

    @Test
    fun `computeAchievements counts unlocked badges accurately`() {
        val emptyState = MainUiState()
        assertEquals(0, computeAchievements(emptyState, AppLanguage.ENGLISH).count { it.unlocked })

        val starterState = MainUiState(
            totalCompletedDhikrs = 12,
            streakStats = StreakStats(
                currentStreakDays = 2,
                longestStreakDays = 2,
                totalPerfectDays = 0,
                totalSessionsCompleted = 1,
                totalMorning = 1,
                totalEvening = 0,
                totalBedtime = 0,
            ),
            streakRecords = mapOf(
                "2026-12-21" to StreakDay("2026-12-21", morningDone = true),
            ),
        )
        val starterUnlocked = computeAchievements(starterState, AppLanguage.ENGLISH)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        assertTrue(starterUnlocked.contains("first_steps"))
        assertTrue(starterUnlocked.contains("early_bird"))
        assertEquals(2, starterUnlocked.size)

        val weekAndMilestoneState = MainUiState(
            totalCompletedDhikrs = 120,
            streakStats = StreakStats(
                currentStreakDays = 7,
                longestStreakDays = 7,
                totalPerfectDays = 7,
                totalSessionsCompleted = 21,
                totalMorning = 7,
                totalEvening = 7,
                totalBedtime = 7,
            ),
            streakRecords = (15..21).associate { day ->
                val key = "2026-12-$day"
                key to StreakDay(key, morningDone = true, eveningDone = true, bedtimeDone = true)
            },
        )
        val unlockedIds = computeAchievements(weekAndMilestoneState, AppLanguage.ENGLISH)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        assertTrue(unlockedIds.containsAll(listOf("first_steps", "early_bird", "evening_calm", "dedication", "dhikrs_100")))
        assertTrue(unlockedIds.size >= 5)
    }

    @Test
    fun `repository setBookmarks and widget instance sync follow bookmarks`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val prefs = AppPreferences(context)
            val repo = DhikrRepository(db.dhikrDao(), prefs)

            val customId = repo.saveCustomDhikr(
                existingId = null,
                folderId = null,
                title = "Personal Supplication",
                arabic = "رَبِّ زِدْنِي عِلْمًا",
                transliteration = "Rabbi zidni ilma",
                translation = "My Lord, increase me in knowledge",
                benefits = "",
                reference = "Taha 20:114",
                targetCount = 3,
            )
            val fullCustomId = DhikrRepository.customDhikrId(customId)

            repo.setBookmarks(listOf("m_ayat_kursi", fullCustomId))
            val bookmarked = repo.getBookmarkedDhikrsSync()
            assertEquals(setOf("m_ayat_kursi", fullCustomId), bookmarked.map { it.id }.toSet())
            assertTrue(bookmarked.all { it.isBookmarked })

            val widgetId = 42
            prefs.clearWidgetInstance(widgetId)
            assertFalse(prefs.hasExplicitWidgetConfigForInstance(widgetId))
            assertTrue(prefs.getWidgetDhikrIdsForInstance(widgetId).isEmpty())

            prefs.setWidgetConfigForInstance(widgetId, listOf("m_ayat_kursi"), rotationHours = 6)
            assertTrue(prefs.hasExplicitWidgetConfigForInstance(widgetId))
            assertEquals(listOf("m_ayat_kursi"), prefs.getWidgetDhikrIdsForInstance(widgetId))

            // Non-forced sync preserves explicit instance customization while keeping rotation synced
            prefs.update { it.copy(widgetRotationHours = 12) }
            prefs.syncBookmarkWidgetConfigToInstance(widgetId, forceClearCustom = false)
            assertTrue(prefs.hasExplicitWidgetConfigForInstance(widgetId))
            assertEquals(listOf("m_ayat_kursi"), prefs.getWidgetDhikrIdsForInstance(widgetId))
            assertEquals(12, prefs.getWidgetRotationHoursForInstance(widgetId))

            // Forced sync clears instance override so widget falls back to bookmarks
            prefs.syncBookmarkWidgetConfigToInstance(widgetId, forceClearCustom = true)
            assertFalse(prefs.hasExplicitWidgetConfigForInstance(widgetId))
            assertTrue(prefs.getWidgetDhikrIdsForInstance(widgetId).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `all 14 non-English languages translate bookmark widget and collection keys`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val keysWithFallbacks = mapOf(
            "collections_folders_custom_fmt" to "{0} folders · {1} custom",
            "bookmarks_saved_widget_fmt" to "{0} saved · shown on widget",
            "widget2_bookmarked_fmt" to "Bookmarked ({0}): {1}",
            "widget_bookmarked_available_fmt" to "Bookmarked Duas Available ({0})",
            "widget2_bookmarked_none" to "Bookmarked: None selected yet",
            "bookmark_picker_title" to "Bookmark Duas for Widget ({0})",
            "widget_tag_bookmarked_fmt" to "Bookmarked · {0}",
            "msg_cleared_bookmarks_widget" to "Cleared bookmarked duas for widget",
            "msg_saved_bookmarks_widget_fmt" to "Saved {0} bookmarked dua(s) for widget",
        )

        val nonEnglish = AppLanguage.entries.filter { it != AppLanguage.ENGLISH }
        assertEquals(14, nonEnglish.size)

        for (lang in nonEnglish) {
            for ((key, fallback) in keysWithFallbacks) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                assertNotEquals(
                    "Untranslated fallback returned for ${lang.code}.$key",
                    fallback,
                    translated,
                )
            }
        }
    }
}
