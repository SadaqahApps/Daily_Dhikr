package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.OpenDuaMapping
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.localizeUpdateError
import com.example.ui.components.localizeUpdateSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AfterSalahAudioAndUpdateL10nTest {

    private fun salahItem(id: String) = DhikrItem(
        id = id,
        category = DhikrCategory.AFTER_SALAH,
        title = id,
        arabic = "",
        transliteration = "",
        translation = "",
        benefits = "",
        reference = "",
        targetCount = 33,
    )

    @Test
    fun `after salah cards 3 to 6 map to four distinct standalone recordings`() {
        val ids = listOf(
            "s_subhanallah_33",
            "s_alhamdulillah_33",
            "s_allahu_akbar_33",
            "s_complete_100",
        )
        val refs = ids.map { id ->
            val ref = OpenDuaMapping.refFor(id)
            assertNotNull("Missing mapping for $id", ref)
            ref!!
        }

        // None should use the old combined entry-000069 recording
        assertTrue(refs.none { it.entryId == "entry-000069" })
        assertTrue(refs.none { it.isCombinedRecording })

        // Specific verified OpenDua v2 IDs
        assertEquals("entry-000240", refs[0].entryId)
        assertEquals("entry-000264", refs[1].entryId)
        assertEquals("recording-000247", refs[1].preferredRecordingId)
        assertEquals("entry-000241", refs[2].entryId)
        assertEquals("entry-000092", refs[3].entryId)

        // All four must have distinct storage keys so caching never collides
        assertEquals(4, refs.map { it.storageKey }.toSet().size)

        val items = ids.map(::salahItem)
        assertEquals(4, OpenDuaMapping.uniqueRefsFor(items).size)
        assertEquals(ids, OpenDuaMapping.buildPlayAllQueue(items).map { it.id })
    }

    @Test
    fun `all 14 non-English languages translate every update checker key`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val keysWithFallbacks = mapOf(
            "updates_section_title" to "App Updates",
            "update_installed_version" to "Installed Version",
            "update_status_current" to "Up to date",
            "update_checking_msg" to "Checking GitHub Releases…",
            "update_uptodate_msg" to "You are on the latest version (v{0}).",
            "update_found_msg" to "Version {0} is available to download.",
            "update_downloading_pct" to "Downloading v{0} ({1}%)…",
            "update_ready_msg" to "Update v{0} downloaded and ready to install.",
            "update_auto_hint" to "Checks GitHub Releases automatically once every 24 hours.",
            "update_last_checked_fmt" to "Last checked: {0}",
            "check_for_updates_btn" to "Check for updates",
            "update_download_btn" to "Download Update",
            "update_install_btn" to "Install Update",
            "update_view_release_btn" to "View Release",
            "update_later_btn" to "Later",
            "update_allow_install_btn" to "Open Settings",
            "update_available_title" to "Update Available",
            "update_downloading_title" to "Downloading Update",
            "update_ready_title" to "Update Ready to Install",
            "update_current_label" to "Installed",
            "update_new_label" to "New Version",
            "update_release_notes" to "What's New",
            "update_no_apk_msg" to "This GitHub release does not have an .apk file attached yet.",
            "update_downloading_sub" to "Downloading APK…",
            "update_perm_hint" to "Allow Daily Dhikr to install unknown apps.",
            "update_no_releases_msg" to "No published releases found yet (current: v{0}).",
            "update_download_cancelled_msg" to "Update download cancelled.",
            "update_apk_missing_msg" to "Downloaded APK file could not be found. Please download again.",
            "update_settings_open_err" to "Could not open Install Unknown Apps settings.",
            "update_installer_open_err" to "Could not open Android's package installer.",
            "update_check_network_err" to "Unable to check for updates. Please check your internet connection.",
            "update_summary_available" to "Version {0} is available.",
            "update_summary_current" to "Up to date (v{0}).",
            "update_rate_limit_err" to "GitHub rate limit reached. Please try again later.",
            "update_server_err" to "GitHub is temporarily unavailable (HTTP {0}).",
            "update_http_err" to "Update check failed (HTTP {0}).",
            "update_empty_response_err" to "Received an empty response from GitHub.",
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

    @Test
    fun `update summary and error helpers localize dynamically`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val arAvailable = localizeUpdateSummary("Version 1.2 is available.", AppLanguage.ARABIC)
        assertTrue(arAvailable.contains("1.2"))
        assertNotEquals("Version 1.2 is available.", arAvailable)

        val trCurrent = localizeUpdateSummary("Up to date (v1.0).", AppLanguage.TURKISH)
        assertTrue(trCurrent.contains("1.0"))
        assertNotEquals("Up to date (v1.0).", trCurrent)

        val frNetErr = localizeUpdateError(
            "Unable to check for updates. Please check your internet connection.",
            isNetworkError = true,
            lang = AppLanguage.FRENCH,
        )
        assertNotEquals("Unable to check for updates. Please check your internet connection.", frNetErr)

        val urServerErr = localizeUpdateError(
            "GitHub is temporarily unavailable (HTTP 503).",
            isNetworkError = true,
            lang = AppLanguage.URDU,
        )
        assertTrue(urServerErr.contains("503"))
        assertNotEquals("GitHub is temporarily unavailable (HTTP 503).", urServerErr)
    }

    @Test
    fun `bedtime tasbih of fatimah cards map to three distinct standalone recordings`() {
        val ids = listOf(
            "b_tasbih_fatimah",
            "b_tahmid_fatimah",
            "b_takbir_fatimah",
        )
        val refs = ids.map { id ->
            val ref = OpenDuaMapping.refFor(id)
            assertNotNull("Missing mapping for $id", ref)
            ref!!
        }

        assertTrue(refs.none { it.isCombinedRecording })
        assertEquals("entry-000240", refs[0].entryId)
        assertEquals("entry-000264", refs[1].entryId)
        assertEquals("recording-000247", refs[1].preferredRecordingId)
        assertEquals("entry-000241", refs[2].entryId)
        assertEquals(3, refs.map { it.storageKey }.toSet().size)
    }

    @Test
    fun `all 14 non-English languages translate every new settings widget reader and studio key`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val newKeysWithFallbacks = mapOf(
            "wbw_font_size" to "Word by word font size",
            "settings_on_label" to "On",
            "widget_guide_short" to "Native widget sizes & setup instructions",
            "offline_cache_short_fmt" to "{0} cached",
            "update_badge_new" to "New",
            "widget_guide_heading" to "How to add & customize",
            "widget_step_1" to "1. Touch and hold an empty space on your phone's home screen.",
            "widget_step_2" to "2. Tap Widgets, then scroll to Daily Dhikr.",
            "widget_step_3" to "3. Pick your preferred size (Compact 2×2, Medium 4×2, or Large 4×3) and drag it onto your screen.",
            "widget_step_4" to "4. When you drop the Custom Dua widget, the customization screen opens automatically so you can choose your duas and rotation.",
            "widget_sizes_title" to "Available widget sizes",
            "widget_size_compact" to "Compact",
            "widget_size_medium" to "Medium",
            "widget_size_large" to "Large",
            "widget_pinned_available_fmt" to "Pinned Duas Available ({0})",
            "reader_mode_swipe" to "Swipe left/right",
            "reader_mode_scroll" to "Continuous scroll",
            "reader_mode_hint" to "Choose how dua cards open when reciting.",
            "create_picture_btn" to "Create dua picture",
            "picture_studio_title" to "Dua Picture Studio",
            "choose_frame_label" to "Choose a frame (12 styles)",
            "share_image_btn" to "Share Image",
            "save_gallery_btn" to "Save to Gallery",
            "image_saved_msg" to "Image saved to your Gallery",
            "image_save_err_msg" to "Could not save image. Please try again.",
            "image_share_err_msg" to "Could not share image. Please try again.",
            "include_translation_toggle" to "Include translation",
            "include_translit_toggle" to "Include transliteration",
            "recite_count_label" to "Recite {0}×",
            "recite_once" to "Recite once",
            "in_streak_label" to "In streak",
            "no_streak_label" to "Excluded",
            "frame_1" to "Amber Arch",
            "frame_2" to "Emerald Mihrab",
            "frame_3" to "Moonlit Night",
            "frame_4" to "Olive Botanical",
            "frame_5" to "Dawn Horizon",
            "frame_6" to "Golden Dusk",
            "frame_7" to "Sapphire Sanctuary",
            "frame_8" to "Misty Fajr",
            "frame_9" to "Obsidian Lantern",
            "frame_10" to "Rose Courtyard",
            "frame_11" to "Teal Mosaic",
            "frame_12" to "Sandstone Scroll",
        )

        val nonEnglish = AppLanguage.entries.filter { it != AppLanguage.ENGLISH }
        assertEquals(14, nonEnglish.size)

        val allowedCognates = setOf("fr.widget_size_compact")

        for (lang in nonEnglish) {
            for ((key, fallback) in newKeysWithFallbacks) {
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
    }

    @Test
    fun `morning tahlil cards are combined with default 10x and audio defaults to 1x`() {
        val morning = com.example.data.model.BuiltInDhikrs.byCategory(DhikrCategory.MORNING)
        val evening = com.example.data.model.BuiltInDhikrs.byCategory(DhikrCategory.EVENING)
        val bedtime = com.example.data.model.BuiltInDhikrs.byCategory(DhikrCategory.BEDTIME)
        assertEquals(22, morning.size)
        assertEquals(21, evening.size)
        assertEquals(10, bedtime.size)
        assertTrue(morning.any { it.id == "m_alimal_ghayb" })
        assertTrue(evening.any { it.id == "e_alimal_ghayb" })
        assertTrue(bedtime.any { it.id == "b_alimal_ghayb" })
        assertEquals("entry-000085", OpenDuaMapping.refFor("m_alimal_ghayb")?.entryId)
        assertEquals("entry-000085", OpenDuaMapping.refFor("e_alimal_ghayb")?.entryId)
        assertEquals("entry-000085", OpenDuaMapping.refFor("b_alimal_ghayb")?.entryId)
        assertTrue(morning.none { it.id == "m_la_ilaha_100" })

        val tahlil = morning.first { it.id == "m_la_ilaha_10" }
        assertEquals(10, tahlil.targetCount)
        assertTrue(tahlil.benefits.contains("10×"))
        assertTrue(tahlil.benefits.contains("100×"))

        assertFalse(com.example.data.opendua.AudioPlaybackState().repeatToFullCount)

        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val keysWithFallbacks = mapOf(
            "tahlil_recite_range" to "Recite 10× or 100×",
            "tahlil_count_switch_label" to "Daily target:",
            "audio_expand_hint" to "Adjust",
            "audio_playback_help_title" to "Playback & Repeat Controls",
            "audio_playback_help_body" to "Recordings play 1× by default.",
        )

        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in keysWithFallbacks) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                assertNotEquals("Fallback returned for ${lang.code}.$key", fallback, translated)
            }
            val benefits = DhikrTranslations.benefitsFor("m_la_ilaha_10", lang, "")
            assertTrue("Missing 100× benefit in ${lang.code}", benefits.contains("100×"))
            assertTrue("Missing Sahih Muslim 2691 ref in ${lang.code}", benefits.contains("2691"))
        }
    }

    @Test
    fun `realistic frame assets and studio keys are complete and old quick tour keys are removed`() {

        // Verify all 21 generated realistic frame drawable assets exist cleanly
        val drawables = listOf(
            R.drawable.img_frame_amber_arch,
            R.drawable.img_frame_emerald_mihrab,
            R.drawable.img_frame_moonlit_night,
            R.drawable.img_frame_olive_botanical,
            R.drawable.img_frame_dawn_horizon,
            R.drawable.img_frame_golden_dusk,
            R.drawable.img_frame_sapphire_sanctuary,
            R.drawable.img_frame_misty_fajr,
            R.drawable.img_frame_obsidian_lantern,
            R.drawable.img_frame_rose_courtyard,
            R.drawable.img_frame_teal_mosaic,
            R.drawable.img_frame_sandstone_scroll,
            R.drawable.img_frame_desert_caravan,
            R.drawable.img_frame_distant_masjid,
            R.drawable.img_frame_misty_mountains,
            R.drawable.img_frame_oasis_masjid,
            R.drawable.img_frame_alpine_masjid,
            R.drawable.img_frame_olive_hills,
            R.drawable.img_frame_starlit_desert,
            R.drawable.img_frame_marble_courtyard,
            R.drawable.img_frame_wadi_dawn,
        )
        assertEquals(21, drawables.size)
        assertTrue(drawables.all { it != 0 })

        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val newKeys = mapOf(
            "counter_of_fmt" to "of {0}",
            "benefits_btn_short" to "Benefits & Virtues",
            "close_btn" to "Close",
            "studio_tab_templates" to "Templates",
            "studio_tab_customize" to "Customize",
            "studio_aspect_label" to "Image Ratio",
            "studio_aspect_square" to "Square",
            "studio_aspect_portrait" to "Portrait",
            "include_title_toggle" to "Include title",
            "frame_13" to "Desert Caravan",
            "frame_14" to "Distant Masjid",
            "frame_15" to "Misty Peaks",
            "frame_16" to "Oasis Masjid",
            "frame_17" to "Alpine Masjid",
            "frame_18" to "Olive Hills",
            "frame_19" to "Starlit Desert",
            "frame_20" to "Marble Courtyard",
            "frame_21" to "Wadi Dawn",
        )

        val allowedCognates = setOf("fr.studio_aspect_portrait")
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in newKeys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                if ("${lang.code}.$key" !in allowedCognates) {
                    assertNotEquals("Untranslated fallback for ${lang.code}.$key", fallback, translated)
                }
            }
            for (removedKey in listOf(
                "tut_badge", "tut_skip", "tut_next", "tut_got_it",
                "tut_reader_title", "tut_reader_body",
                "tut_audio_title", "tut_audio_body",
                "tut_manage_title", "tut_manage_body",
                "tut_drag_dots_hint", "tut_tap_adjust_hint",
                "tut_reorder_hint", "tut_swipe_hint",
            )) {
                assertEquals(
                    "Obsolete quick tour key $removedKey should be removed from ${lang.code}",
                    "__ABSENT__",
                    DhikrTranslations.ui(removedKey, lang, "__ABSENT__"),
                )
            }
        }
    }

    @Test
    fun `hisnul muslim categories and visual tour and license link keys are translated`() {
        val categories = com.example.data.model.HisnulCategory.entries
        assertEquals(22, categories.size)
        assertEquals(22, categories.map { it.id }.toSet().size)

        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val keys = mutableMapOf(
            "more_adhkar_title" to "More Adhkar",
            "more_adhkar_subtitle" to "Travel, Umrah, Hajj, Wellness & more",
            "hisnul_header_sub" to "Hisnul Muslim categories",
            "hisnul_coming_soon" to "Coming soon",
            "hisnul_empty_title" to "Ready for adhkar",
            "hisnul_empty_body" to "No adhkar have been added to this category yet. Authentic supplications from Hisnul Muslim will appear here soon.",
            "link_offline_copied_fmt" to "Offline — link copied: {0}",
            "link_copied_fallback_fmt" to "Link copied: {0}",
            "legal_licences_offline_note" to "Licences link to their official pages. When offline, tapping copies the link for later.",
            "legal_cc_by_label" to "Creative Commons Attribution 4.0 (CC BY 4.0)",
            "legal_apache_label" to "Apache License 2.0",
            "legal_ofl_label" to "SIL Open Font License 1.1",
        )
        categories.forEach { cat ->
            keys[cat.titleKey] = cat.defaultTitle
        }

        val allowedCognates = setOf(
            "fr.legal_cc_by_label",
            "fr.hisnul_ramadan",
            "de.hisnul_ramadan",
            "ha.hisnul_ramadan",
            "pl.hisnul_ramadan",
            "fr.hisnul_nature",
            "es.hisnul_ruqyah",
            "de.hisnul_ruqyah",
        )
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in keys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                if ("${lang.code}.$key" !in allowedCognates) {
                    assertNotEquals("Fallback returned for ${lang.code}.$key", fallback, translated)
                }
            }
        }
    }

    @Test
    fun `salah tabs hisnul collections opendua mappings and new ui keys are complete`() {
        val salah = com.example.data.model.BuiltInAfterSalah
        val fajr = salah.itemsFor(com.example.data.model.SalahPrayer.FAJR)
        val dhuhr = salah.itemsFor(com.example.data.model.SalahPrayer.DHUHR)
        val asr = salah.itemsFor(com.example.data.model.SalahPrayer.ASR)
        val maghrib = salah.itemsFor(com.example.data.model.SalahPrayer.MAGHRIB)
        val isha = salah.itemsFor(com.example.data.model.SalahPrayer.ISHA)

        assertEquals(13, fajr.size)
        assertEquals(10, dhuhr.size)
        assertEquals(10, asr.size)
        assertEquals(12, maghrib.size)
        assertEquals(10, isha.size)

        val tasbihIds = listOf(
            "s_subhanallah_33",
            "s_alhamdulillah_33",
            "s_allahu_akbar_33",
            "s_complete_100",
        )
        listOf(fajr, dhuhr, asr, maghrib, isha).forEach { list ->
            val ids = list.map { it.id }
            assertTrue("Missing separated tasbih", ids.containsAll(tasbihIds))
        }
        assertTrue(fajr.any { it.id == "s_ilman_nafian_fajr" })
        assertTrue(dhuhr.none { it.id == "s_ilman_nafian_fajr" })
        assertTrue(maghrib.none { it.id == "s_ilman_nafian_fajr" })

        assertEquals("entry-000068", OpenDuaMapping.refFor("s_tahlil_mukhlishin")?.entryId)
        assertEquals("entry-000070", OpenDuaMapping.refFor("s_three_quls_1")?.entryId)
        assertEquals("entry-000070", OpenDuaMapping.refFor("s_three_quls_3")?.entryId)
        assertEquals("entry-000072", OpenDuaMapping.refFor("s_tahlil_yuhyi_yumit_10")?.entryId)
        assertEquals("entry-000073", OpenDuaMapping.refFor("s_ilman_nafian_fajr")?.entryId)
        assertEquals(null, OpenDuaMapping.refFor("s_ajirni_minan_nar_7"))

        val nonSalahCats = com.example.data.model.HisnulCategory.entries
            .filter { it != com.example.data.model.HisnulCategory.SALAH_DUAS }
        assertEquals(21, nonSalahCats.size)
        var totalNonSalah = 0
        nonSalahCats.forEach { cat ->
            val catItems = com.example.data.model.BuiltInHisnul.byCategory(cat)
            assertTrue("Category ${cat.id} should be non-empty", catItems.isNotEmpty())
            assertTrue(
                "Category ${cat.id} items must use DhikrCategory.CUSTOM",
                catItems.all { it.category == DhikrCategory.CUSTOM },
            )
            totalNonSalah += catItems.size
        }
        assertEquals(202, totalNonSalah)

        val allBuiltIns = com.example.data.model.BuiltInDhikrs.all
        assertEquals(269, allBuiltIns.size)
        assertEquals(269, allBuiltIns.map { it.id }.toSet().size)

        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val newUiKeys = mapOf(
            "hisnul_count_fmt" to "{0} duas",
            "salah_fajr" to "Fajr",
            "salah_dhuhr" to "Dhuhr",
            "salah_asr" to "Asr",
            "salah_maghrib" to "Maghrib",
            "salah_isha" to "Isha",
            "default_order_restored" to "Default order restored",
            "audio_err_no_session" to "Audio session unavailable. Please try again.",
            "audio_err_no_recording" to "No recording found for this dhikr.",
            "audio_err_offline" to "Connect to the internet to stream or download this recording.",
            "audio_err_focus" to "Could not start playback because audio focus was unavailable.",
            "audio_err_failed" to "Could not play this recording. Please try again.",
        )

        val allowedSalahCognates = setOf(
            "fr.salah_fajr", "fr.salah_asr", "fr.salah_maghrib",
            "es.salah_fajr", "es.salah_dhuhr", "es.salah_asr", "es.salah_maghrib", "es.salah_isha",
            "de.salah_dhuhr", "de.salah_asr", "de.salah_maghrib",
            "pl.salah_asr", "pl.salah_maghrib",
        )

        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            allBuiltIns.forEach { item ->
                assertTrue(
                    "Blank title for ${item.id} in ${lang.code}",
                    DhikrTranslations.titleFor(item.id, lang, item.title).isNotBlank(),
                )
                assertTrue(
                    "Blank benefits for ${item.id} in ${lang.code}",
                    DhikrTranslations.benefitsFor(item.id, lang, item.benefits).isNotBlank(),
                )
                if (!lang.hidesTranslationAndTransliteration) {
                    assertTrue(
                        "Blank translation for ${item.id} in ${lang.code}",
                        DhikrTranslations.translationFor(item.id, lang, item.translation).isNotBlank(),
                    )
                }
            }
            for ((key, fallback) in newUiKeys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                if ("${lang.code}.$key" !in allowedSalahCognates) {
                    assertNotEquals(
                        "Untranslated fallback for ${lang.code}.$key",
                        fallback,
                        translated,
                    )
                }
            }
            assertEquals(
                "not_in_streak should be removed from ${lang.code}",
                "__ABSENT__",
                DhikrTranslations.ui("not_in_streak", lang, "__ABSENT__"),
            )
            val streakHistorySub = DhikrTranslations.ui("streak_history_sub", lang, "")
            assertFalse(
                "streak_history_sub should not have parenthetical salah exclusion in ${lang.code}: $streakHistorySub",
                streakHistorySub.contains("(") || streakHistorySub.contains(")"),
            )
            val streakNote = DhikrTranslations.ui("streak_note", lang, "")
            assertFalse(
                "streak_note should not append salah exclusion note in ${lang.code}: $streakNote",
                streakNote.contains("·"),
            )
        }

        val highCountKeys = mapOf(
            "counter_mode_tap" to "Tap counter",
            "counter_mode_done" to "1-tap complete",
            "complete_btn" to "Complete",
            "tap_to_complete_btn" to "Tap to Complete",
            "completed_btn" to "Completed",
        )
        assertFalse(
            "Default per-dhikr counter mode should be Tap counter",
            com.example.data.model.AppSettings().isOneTapComplete("m_subhanallah_wabihamdihi"),
        )
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in highCountKeys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                assertNotEquals("Untranslated fallback for ${lang.code}.$key", fallback, translated)
            }
            for (removedKey in listOf("high_count_mode_title", "master_total_adhkar_fmt")) {
                assertEquals(
                    "$removedKey should be removed from ${lang.code}",
                    "__ABSENT__",
                    DhikrTranslations.ui(removedKey, lang, "__ABSENT__"),
                )
            }
        }

        val tourKeys = mapOf(
            "tour_skip" to "Skip",
            "tour_next" to "Next",
            "tour_back" to "Back",
            "tour_finish" to "Done",
            "tour_step_fmt" to "Step {0} of {1}",
            "tour_hand_cd" to "Animated pointing hand indicator",
            "tour_replay_title" to "Replay Guided Tour",
            "tour_replay_subtitle" to "Interactive walkthrough of Daily Dhikr's key features",
            "tour_stop_home_title" to "Start Your Daily Adhkar",
            "tour_stop_home_body" to "Tap Start or choose Morning, Evening, or Bedtime below to begin your daily remembrances and build your streak.",
            "tour_stop_counter_title" to "Count & Track Progress",
            "tour_stop_counter_body" to "Tap the counter ring as you recite—completed cards advance automatically. Long adhkar can also use 1-tap complete.",
            "tour_stop_dots_title" to "Scrolling Dot Menu",
            "tour_stop_dots_body" to "Swipe sideways across the scrolling dot menu—or tap any dot or arrow—to reveal more cards and jump quickly to any remembrance.",
            "tour_stop_audio_title" to "Recitation Audio & Mini Player",
            "tour_stop_audio_body" to "Stream or save recitations offline, or use Play All above. While playing, tap Adjust on the mini player for speed, repeat, and sleep timer, or ↓ to minimize it.",
            "tour_stop_manage_title" to "Manage Daily Adhkar",
            "tour_stop_manage_body" to "Toggle items on or off, reorder with ↑/↓ arrows, set Morning Tahlil to 10× or 100×, and choose Tap counter or 1-tap complete for finger counting.",
            "tour_stop_collections_title" to "Create Custom Dhikr",
            "tour_stop_collections_body" to "Access Custom & Collections from More dhikr on Home, then tap Add Dhikr here to create your own personal dhikr with custom Arabic, translation, target count, and folders.",
        )
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in tourKeys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                assertNotEquals("Untranslated fallback for ${lang.code}.$key", fallback, translated)
            }
        }
    }

    @Test
    fun `daytime palette maintains readable contrast across all presets and cross mode custom colors`() {
        fun composeLum(c: androidx.compose.ui.graphics.Color): Double =
            androidx.core.graphics.ColorUtils.calculateLuminance(
                android.graphics.Color.rgb(
                    (c.red * 255).toInt(),
                    (c.green * 255).toInt(),
                    (c.blue * 255).toInt(),
                ),
            )
        fun ratio(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
            val l1 = maxOf(composeLum(a), composeLum(b))
            val l2 = minOf(composeLum(a), composeLum(b))
            return (l1 + 0.05) / (l2 + 0.05)
        }

        // 1. All 12 daytime presets meet readable contrast on their frosted card surface
        for (theme in com.example.data.model.ColorTheme.entries) {
            val p = com.example.ui.theme.dhikrPaletteFor(
                period = com.example.data.model.DhikrPeriod.MORNING,
                isDay = true,
                colorTheme = theme,
            )
            assertTrue("Expected light card for day $theme", p.isLightContainer)
            assertTrue("Low primary contrast for day $theme", ratio(p.primaryText, p.cardBg) >= 10.0)
            assertTrue("Low secondary contrast for day $theme", ratio(p.secondaryText, p.cardBg) >= 7.0)
            assertTrue("Low muted contrast for day $theme", ratio(p.mutedText, p.cardBg) >= 5.5)
            assertTrue("Low accent contrast for day $theme", ratio(p.accent, p.cardBg) >= 5.0)
        }

        // 2. Reduced opacity stays readable on daytime light cards without altering stored preference
        val lowAlphaSettings = com.example.data.model.AppSettings(customContainerAlpha = 0.25f)
        val lowAlphaPalette = com.example.ui.theme.dhikrPaletteFor(
            period = com.example.data.model.DhikrPeriod.MORNING,
            isDay = true,
            colorTheme = com.example.data.model.ColorTheme.AMBER,
            settings = lowAlphaSettings,
        )
        assertTrue("Expected readable day opacity floor >= 0.54f (got ${lowAlphaPalette.cardBg.alpha})", lowAlphaPalette.cardBg.alpha >= 0.54f)
        assertEquals(0.25f, lowAlphaPalette.containerAlpha, 0.001f)

        // 3. Dark custom container during daytime lifts dark preset accent so it stays readable
        val darkDaySettings = com.example.data.model.AppSettings(customContainerColorHex = 0xFF10132A)
        for (theme in com.example.data.model.ColorTheme.entries) {
            val p = com.example.ui.theme.dhikrPaletteFor(
                period = com.example.data.model.DhikrPeriod.MORNING,
                isDay = true,
                colorTheme = theme,
                settings = darkDaySettings,
            )
            assertFalse(p.isLightContainer)
            assertTrue(
                "Accent too dark on dark day container for $theme: ${ratio(p.accent, p.cardBg)}",
                ratio(p.accent, p.cardBg) >= 4.0,
            )
        }

        // 4. White custom text saved for night falls back cleanly on daytime light cards (and dark text on night cards)
        val whiteTextSettings = com.example.data.model.AppSettings(
            customPrimaryTextHex = 0xFFFDFEFF,
            customSecondaryTextHex = 0xFFFFF4DC,
        )
        val guardedDay = com.example.ui.theme.dhikrPaletteFor(
            period = com.example.data.model.DhikrPeriod.MORNING,
            isDay = true,
            colorTheme = com.example.data.model.ColorTheme.DEFAULT,
            settings = whiteTextSettings,
        )
        assertTrue(ratio(guardedDay.primaryText, guardedDay.cardBg) >= 10.0)
        assertTrue(ratio(guardedDay.secondaryText, guardedDay.cardBg) >= 7.0)

        val darkTextSettings = com.example.data.model.AppSettings(
            customPrimaryTextHex = 0xFF142018,
            customSecondaryTextHex = 0xFF1E242B,
        )
        val guardedNight = com.example.ui.theme.dhikrPaletteFor(
            period = com.example.data.model.DhikrPeriod.EVENING,
            isDay = false,
            colorTheme = com.example.data.model.ColorTheme.DEFAULT,
            settings = darkTextSettings,
        )
        assertTrue(ratio(guardedNight.primaryText, guardedNight.cardBg) >= 10.0)
        assertTrue(ratio(guardedNight.secondaryText, guardedNight.cardBg) >= 7.0)
    }

    @Test
    fun `after salah manage state supports per prayer ordering and 10 plus one tap mode`() {
        val salah = com.example.data.model.BuiltInAfterSalah
        val fajrDefault = salah.itemsFor(com.example.data.model.SalahPrayer.FAJR).map { it.id }
        val dhuhrDefault = salah.itemsFor(com.example.data.model.SalahPrayer.DHUHR).map { it.id }

        val customFajrOrder = listOf("s_ayat_kursi", "s_subhanallah_33") +
            fajrDefault.filter { it != "s_ayat_kursi" && it != "s_subhanallah_33" }

        val settings = com.example.data.model.AppSettings(
            dhikrOrderMap = mapOf(
                salah.orderKey(com.example.data.model.SalahPrayer.FAJR) to customFajrOrder,
            ),
            oneTapCompleteDhikrIds = setOf("s_subhanallah_33", "s_tahlil_yuhyi_yumit_10"),
        )
        val uiState = com.example.ui.viewmodel.MainUiState(settings = settings)

        val fajrManaged = uiState.allManageableItemsForSalah(com.example.data.model.SalahPrayer.FAJR)
        val dhuhrManaged = uiState.allManageableItemsForSalah(com.example.data.model.SalahPrayer.DHUHR)

        assertEquals(customFajrOrder, fajrManaged.map { it.id })
        assertEquals(dhuhrDefault, dhuhrManaged.map { it.id })

        com.example.data.model.SalahPrayer.entries.forEach { prayer ->
            val items = uiState.allManageableItemsForSalah(prayer)
            val tenPlusIds = items.filter { it.targetCount >= 10 }.map { it.id }.toSet()
            assertTrue("Missing 33x tasbih in $prayer", tenPlusIds.contains("s_subhanallah_33"))
            assertTrue("Missing 33x tahmid in $prayer", tenPlusIds.contains("s_alhamdulillah_33"))
            assertTrue("Missing 33x takbir in $prayer", tenPlusIds.contains("s_allahu_akbar_33"))
            if (prayer == com.example.data.model.SalahPrayer.FAJR || prayer == com.example.data.model.SalahPrayer.MAGHRIB) {
                assertTrue("Missing 10x tahlil in $prayer", tenPlusIds.contains("s_tahlil_yuhyi_yumit_10"))
            }
        }

        assertTrue(settings.isOneTapComplete("s_subhanallah_33"))
        assertTrue(settings.isOneTapComplete("s_tahlil_yuhyi_yumit_10"))
        assertFalse(settings.isOneTapComplete("s_alhamdulillah_33"))
    }
}
