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
import kotlinx.coroutines.flow.first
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
        val emptyBadges = computeAchievements(emptyState, AppLanguage.ENGLISH)
        assertEquals(34, emptyBadges.size)
        assertTrue(emptyBadges.all { it.badgeDrawableRes != null })
        assertEquals(0, emptyBadges.count { it.unlocked })
        assertEquals(
            setOf(
                com.example.ui.screens.AchievementSection.DAILY_STARTER,
                com.example.ui.screens.AchievementSection.DAILY_STREAKS,
                com.example.ui.screens.AchievementSection.DAILY_WEEKLY,
                com.example.ui.screens.AchievementSection.DAILY_VOLUME,
                com.example.ui.screens.AchievementSection.DAILY_SPECIAL,
            ),
            emptyBadges.map { it.section }.toSet(),
        )

        val starterState = MainUiState(
            totalCompletedDhikrs = 35,
            streakStats = StreakStats(
                currentStreakDays = 3,
                longestStreakDays = 3,
                totalPerfectDays = 0,
                totalSessionsCompleted = 3,
                totalMorning = 3,
                totalEvening = 1,
                totalBedtime = 0,
            ),
            streakRecords = mapOf(
                "2026-12-19" to StreakDay("2026-12-19", morningDone = true),
                "2026-12-20" to StreakDay("2026-12-20", morningDone = true),
                "2026-12-21" to StreakDay("2026-12-21", morningDone = true, eveningDone = true),
            ),
        )
        val starterUnlocked = computeAchievements(starterState, AppLanguage.ENGLISH)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        assertEquals(
            setOf("first_steps", "early_bird", "streak_1d", "streak_3d", "week_1", "week_2", "dhikrs_33"),
            starterUnlocked,
        )

        val weekAndMilestoneState = MainUiState(
            totalCompletedDhikrs = 120,
            streakStats = StreakStats(
                currentStreakDays = 7,
                longestStreakDays = 7,
                totalPerfectDays = 7,
                totalSessionsCompleted = 21,
                totalMorning = 7,
                totalEvening = 7,
                totalBedtime = 14,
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
        assertTrue(
            unlockedIds.containsAll(
                listOf(
                    "first_steps",
                    "early_bird",
                    "evening_calm",
                    "bedtime_peace",
                    "streak_1d",
                    "streak_3d",
                    "streak_7d",
                    "week_1",
                    "week_2",
                    "dhikrs_33",
                    "dhikrs_100",
                    "perfect_day",
                    "perfect_week",
                ),
            ),
        )
        assertFalse(unlockedIds.contains("perfect_month"))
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
            "salah_achievements" to "After Salah Awards",
            "all_five" to "All 5",
            "ach_salah_first_steps_d" to "Complete your first After Salah dhikr (Fajr–Isha).",
            "ach_salah_fajr_d" to "Complete a full After Fajr dhikr session.",
            "ach_salah_all_five_d" to "Complete After Salah dhikr for Fajr, Dhuhr, Asr, Maghrib, and Isha in one day.",
            // Badge section titles (11)
            "ach_sec_daily_starter" to "Starter & Early Steps",
            "ach_sec_daily_streaks" to "Daily Consistency Streaks",
            "ach_sec_daily_weekly" to "Weekly Steadfastness",
            "ach_sec_daily_volume" to "Total Dhikr Count",
            "ach_sec_daily_special" to "Special Habits & Challenges",
            "ach_sec_salah_streaks" to "Streak Progression",
            "ach_sec_salah_weekly" to "Weekly Consistency",
            "ach_sec_salah_full_mastery" to "Daily Full Mastery",
            "ach_sec_salah_individual" to "Individual Prayer Habit",
            "ach_sec_salah_volume" to "Total Dhikr Volume",
            "ach_sec_salah_friday" to "Friday Blessings",
            // Badge section subtitles (9)
            "ach_sub_meb" to "Morning, Evening & Bedtime",
            "ach_sub_consec_days" to "Consecutive Days",
            "ach_sub_consec_weeks" to "Consecutive Weeks",
            "ach_sub_cum_volume" to "Cumulative Volume",
            "ach_sub_milestones_mastery" to "Milestones & Mastery",
            "ach_sub_all5_one_day" to "All 5 Prayers in One Day",
            "ach_sub_eg_fajr" to "E.g., Fajr / Dawn",
            "ach_sub_cum_count" to "Cumulative Count",
            "ach_sub_jumuah" to "Jumu'ah",
            // Badge duration/unit templates (16)
            "ach_unit_day_one" to "1 Day",
            "ach_unit_days_fmt" to "{0} Days",
            "ach_unit_wk_one" to "1 Wk",
            "ach_unit_wks_fmt" to "{0} Wks",
            "ach_unit_week_one" to "1 Week",
            "ach_unit_weeks_fmt" to "{0} Weeks",
            "ach_unit_mo_one" to "1 Mo",
            "ach_unit_mos_fmt" to "{0} Mos",
            "ach_unit_month_one" to "1 Month",
            "ach_unit_months_fmt" to "{0} Months",
            "ach_unit_year_one" to "1 Year",
            "ach_unit_time_one" to "1 Time",
            "ach_unit_times_fmt" to "{0} Times",
            "ach_unit_dhikrs_fmt" to "{0} Dhikrs",
            "ach_unit_friday_one" to "1 Friday",
            "ach_unit_fridays_fmt" to "{0} Fridays",
            // Unique badge titles (4)
            "ach_bedtime_peace_t" to "Bedtime Peace",
            "ach_perfect_day_t" to "Perfect Day",
            "ach_perfect_6m_t" to "6 Months Perfect",
            "ach_perfect_1y_t" to "1 Year Master",
            // Badge description templates (23)
            "ach_d_first_meb" to "Complete your first Morning, Evening, or Bedtime dhikr.",
            "ach_d_morning_times_fmt" to "Complete Morning Dhikr {0} times.",
            "ach_d_evening_times_fmt" to "Complete Evening Dhikr {0} times.",
            "ach_d_bedtime_times_fmt" to "Complete Bedtime Dhikr {0} times.",
            "ach_d_daily_streak_1" to "Maintain a daily dhikr streak for 1 day.",
            "ach_d_daily_streak_fmt" to "Maintain a daily dhikr streak for {0} consecutive days.",
            "ach_d_daily_week_1" to "Complete at least one daily dhikr session for 1 week.",
            "ach_d_daily_week_fmt" to "Stay consistent with daily dhikr for {0} consecutive weeks.",
            "ach_d_daily_vol_fmt" to "Complete {0} Morning, Evening, or Bedtime dhikr entries.",
            "ach_d_comeback" to "Rebuilding streak after 1 break.",
            "ach_d_perfect_1" to "Morning, Evening & Bedtime completed in 1 day.",
            "ach_d_perfect_fmt" to "Morning, Evening & Bedtime daily for {0} days.",
            "ach_d_salah_streak_1" to "Maintain an After Salah dhikr streak for 1 day.",
            "ach_d_salah_streak_fmt" to "Maintain an After Salah dhikr streak for {0} consecutive days.",
            "ach_d_salah_week_1" to "Complete After Salah dhikr in 1 week.",
            "ach_d_salah_week_fmt" to "Complete After Salah dhikr for {0} consecutive weeks.",
            "ach_d_salah_all5_1" to "Complete After Salah dhikr for all 5 prayers in one day.",
            "ach_d_salah_all5_fmt" to "Complete all 5 prayers' After Salah dhikr for {0} consecutive days.",
            "ach_d_salah_ind_1" to "Complete the same prayer's After Salah dhikr 1 time (e.g., Fajr / Dawn).",
            "ach_d_salah_ind_fmt" to "Complete the same prayer's After Salah dhikr {0} times (e.g., Fajr / Dawn).",
            "ach_d_salah_vol_fmt" to "Complete {0} After Salah dhikr entries across Fajr–Isha.",
            "ach_d_salah_fri_1" to "Complete After Salah dhikr on 1 Friday (Jumu'ah).",
            "ach_d_salah_fri_fmt" to "Complete After Salah dhikr on {0} Fridays (Jumu'ah).",
        )

        val nonEnglish = AppLanguage.entries.filter { it != AppLanguage.ENGLISH }
        assertEquals(14, nonEnglish.size)
        val allowedCognates = setOf("de.ach_unit_dhikrs_fmt", "fr.ach_sub_jumuah")

        for (lang in nonEnglish) {
            for ((key, fallback) in keysWithFallbacks) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                if ("${lang.code}.$key" !in allowedCognates) {
                    assertNotEquals(
                        "Untranslated fallback returned for ${lang.code}.$key",
                        fallback,
                        translated,
                    )
                }
            }
        }

        // Verify computed Daily & After Salah badges render translated text (not English fallback)
        val state = MainUiState()
        val enDaily = computeAchievements(state, AppLanguage.ENGLISH).associateBy { it.id }
        val enSalah = com.example.ui.screens.computeSalahAchievements(state, AppLanguage.ENGLISH).associateBy { it.id }
        for (lang in listOf(AppLanguage.ARABIC, AppLanguage.SPANISH, AppLanguage.URDU, AppLanguage.FRENCH, AppLanguage.TURKISH)) {
            val daily = computeAchievements(state, lang)
            assertEquals(34, daily.size)
            for (badge in daily) {
                val en = enDaily.getValue(badge.id)
                assertNotEquals("Daily title untranslated for ${lang.code}.${badge.id}", en.title, badge.title)
                assertNotEquals("Daily desc untranslated for ${lang.code}.${badge.id}", en.description, badge.description)
                if (en.subtitle != null) {
                    assertNotEquals("Daily subtitle untranslated for ${lang.code}.${badge.id}", en.subtitle, badge.subtitle)
                }
            }
            val salah = com.example.ui.screens.computeSalahAchievements(state, lang)
            assertEquals(46, salah.size)
            for (badge in salah) {
                val en = enSalah.getValue(badge.id)
                assertNotEquals("Salah title untranslated for ${lang.code}.${badge.id}", en.title, badge.title)
                assertNotEquals("Salah desc untranslated for ${lang.code}.${badge.id}", en.description, badge.description)
                if (en.subtitle != null) {
                    assertNotEquals("Salah subtitle untranslated for ${lang.code}.${badge.id}", en.subtitle, badge.subtitle)
                }
            }
        }
    }

    @Test
    fun `daily and after salah award counts and badges remain strictly separated`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dhikrDao()
            // Insert completed Morning, Evening, Bedtime rows (3 total), After Salah Fajr+Dhuhr rows (2 total), and Custom row (1 total)
            val rows = listOf(
                com.example.data.local.ProgressEntity("2026-12-23", "m_ayat_kursi", com.example.data.model.DhikrCategory.MORNING.id, 1, 1, true),
                com.example.data.local.ProgressEntity("2026-12-23", "e_ayat_kursi", com.example.data.model.DhikrCategory.EVENING.id, 1, 1, true),
                com.example.data.local.ProgressEntity("2026-12-23", "b_ayat_kursi", com.example.data.model.DhikrCategory.BEDTIME.id, 1, 1, true),
                com.example.data.local.ProgressEntity("2026-12-23", "s_ayat_kursi__fajr", com.example.data.model.DhikrCategory.AFTER_SALAH.id, 1, 1, true),
                com.example.data.local.ProgressEntity("2026-12-23", "s_ayat_kursi__dhuhr", com.example.data.model.DhikrCategory.AFTER_SALAH.id, 1, 1, true),
                com.example.data.local.ProgressEntity("2026-12-23", "h_custom_1", com.example.data.model.DhikrCategory.CUSTOM.id, 1, 1, true),
            )
            rows.forEach { dao.upsertProgress(it) }

            val dailyOnlyTotal = dao.observeTotalCompletedDhikrs().first()
            val salahOnlyRows = dao.observeCompletedProgressForCategory(
                com.example.data.model.DhikrCategory.AFTER_SALAH.id,
            ).first()
            assertEquals("Home trophy page must count ONLY Morning, Evening, and Bedtime", 3, dailyOnlyTotal)
            assertEquals("After Salah trophy page must count ONLY Fajr-Isha", 2, salahOnlyRows.size)
        } finally {
            db.close()
        }

        // Badge isolation: daily progress never unlocks Salah badges
        val onlyDailyState = MainUiState(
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
        assertTrue(computeAchievements(onlyDailyState, AppLanguage.ENGLISH).any { it.unlocked })
        assertEquals(0, com.example.ui.screens.computeSalahAchievements(onlyDailyState, AppLanguage.ENGLISH).count { it.unlocked })

        // Badge isolation: After Salah progress never unlocks Morning/Evening/Bedtime badges
        val onlySalahState = MainUiState(
            totalCompletedSalahDhikrs = 120,
            salahStreakStats = com.example.data.model.SalahStreakStats(
                currentStreakDays = 7,
                longestStreakDays = 7,
                totalAllFive = 7,
                totalFajr = 7,
                totalDhuhr = 7,
                totalAsr = 7,
                totalMaghrib = 7,
                totalIsha = 7,
            ),
            salahStreakRecords = (15..21).associate { day ->
                val key = "2026-12-$day"
                key to com.example.data.model.SalahStreakDay(
                    dateKey = key,
                    fajrDone = true,
                    dhuhrDone = true,
                    asrDone = true,
                    maghribDone = true,
                    ishaDone = true,
                )
            },
        )
        assertEquals(0, computeAchievements(onlySalahState, AppLanguage.ENGLISH).count { it.unlocked })
        val salahBadges = com.example.ui.screens.computeSalahAchievements(onlySalahState, AppLanguage.ENGLISH)
        assertEquals(46, salahBadges.size)
        assertTrue(salahBadges.all { it.badgeDrawableRes != null })
        assertEquals(
            setOf(
                com.example.ui.screens.AchievementSection.SALAH_STREAKS,
                com.example.ui.screens.AchievementSection.SALAH_WEEKLY,
                com.example.ui.screens.AchievementSection.SALAH_FULL_MASTERY,
                com.example.ui.screens.AchievementSection.SALAH_INDIVIDUAL,
                com.example.ui.screens.AchievementSection.SALAH_VOLUME,
                com.example.ui.screens.AchievementSection.SALAH_FRIDAY,
            ),
            salahBadges.map { it.section }.toSet(),
        )
        val unlockedSalahIds = salahBadges
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        assertTrue(
            unlockedSalahIds.containsAll(
                listOf(
                    "salah_streak_1d",
                    "salah_streak_3d",
                    "salah_streak_7d",
                    "salah_week_1",
                    "salah_all5_1d",
                    "salah_all5_3d",
                    "salah_all5_7d",
                    "salah_ind_1",
                    "salah_ind_3",
                    "salah_ind_7",
                    "salah_dhikrs_33",
                    "salah_dhikrs_100",
                    "salah_fri_1", // 2026-12-18 is a Friday
                ),
            ),
        )
        assertFalse(unlockedSalahIds.contains("salah_fri_3"))
    }
}
