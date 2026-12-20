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
        assertEquals(21, morning.size)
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
    fun `versioned tutorial filters unseen features and all 14 languages translate new keys`() {
        val all = com.example.ui.components.TutorialFeature.unseenFor(emptySet())
        assertEquals(3, all.size)

        val partial = com.example.ui.components.TutorialFeature.unseenFor(
            setOf("reader_scroll", "audio_player")
        )
        assertEquals(listOf(com.example.ui.components.TutorialFeature.MANAGE_DHIKR), partial)

        val none = com.example.ui.components.TutorialFeature.unseenFor(
            com.example.ui.components.TutorialFeature.allKeys
        )
        assertTrue(none.isEmpty())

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
            "tut_badge" to "Quick Tour",
            "tut_skip" to "Skip",
            "tut_next" to "Next",
            "tut_got_it" to "Got it",
            "tut_reader_title" to "Swipe, Count & Virtues",
            "tut_reader_body" to "Swipe left or right between cards.",
            "tut_audio_title" to "Audio Player Controls",
            "tut_audio_body" to "Recordings play 1× by default.",
            "tut_manage_title" to "Manage Your Dhikr",
            "tut_manage_body" to "Reorder cards, hide or show items.",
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
        }
    }
}
