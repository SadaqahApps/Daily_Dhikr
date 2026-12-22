package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.BuiltInHisnul
import com.example.data.model.WordByWordCompleter
import com.example.data.opendua.OpenDuaMapping
import com.example.data.translations.TransliterationLocalizer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MoreAdhkarAuditTest {

    private fun wbwDir(): File {
        val candidates = listOf(
            File("app/src/main/assets/translations/wbw"),
            File("src/main/assets/translations/wbw"),
        )
        return candidates.first { it.isDirectory }
    }

    @Test
    fun allBuiltInItemsHaveCompleteArabicTokensInWordByWord() {
        val failures = mutableListOf<String>()
        for (item in BuiltInDhikrs.all) {
            if (item.arabic.isBlank()) continue
            val expected = WordByWordCompleter.normalizePhrase(item.arabic)
                .split(' ')
                .filter { it.isNotBlank() }
            val completed = WordByWordCompleter.complete(item)
            val actual = completed
                .filterNot { it.isSectionBreak }
                .flatMap {
                    WordByWordCompleter.normalizePhrase(it.arabic)
                        .split(' ')
                        .filter { tok -> tok.isNotBlank() }
                }
            if (actual != expected) {
                failures += "${item.id}: expected ${expected.size} tokens, got ${actual.size}"
            }
        }
        assertTrue(
            "WBW Arabic token mismatch:\n${failures.take(20).joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun completedWbwReportsMinimalUnmatchedArabicWords() {
        val blankMeanings = mutableListOf<String>()
        for (item in BuiltInDhikrs.all) {
            if (item.arabic.isBlank() || item.wordByWord.isEmpty()) continue
            val completed = WordByWordCompleter.complete(item)
            for (wm in completed) {
                if (!wm.isSectionBreak && wm.arabic.isNotBlank()) {
                    assertTrue(
                        "${item.id} has blank transliteration for ${wm.arabic}",
                        wm.transliteration.isNotBlank(),
                    )
                    if (wm.meaning.isBlank()) {
                        blankMeanings += "${item.id}:${wm.arabic}"
                    }
                }
            }
        }
        // Print diagnostic summary if any single gap word lacked a glossary hit
        if (blankMeanings.isNotEmpty()) {
            println("WBW gap words without glossary meaning (${blankMeanings.size}): ${blankMeanings.take(25)}")
        }
    }

    @Test
    fun allWbwMeaningsAreTranslatedInAll13NonEnglishLanguages() {
        val dir = wbwDir()
        val nonEnglishLangs = AppLanguage.entries.filter {
            it != AppLanguage.ENGLISH && !it.hidesTranslationAndTransliteration
        }
        assertEquals(13, nonEnglishLangs.size)

        val uniqueMeanings = BuiltInDhikrs.all
            .flatMap { it.wordByWord }
            .filterNot { it.isSectionBreak }
            .map { it.meaning }
            .filter { it.isNotBlank() }
            .toSet()

        val missingByLang = mutableListOf<String>()
        for (lang in nonEnglishLangs) {
            val file = File(dir, "${lang.code}.json")
            assertTrue("Missing WBW file: ${file.path}", file.exists())
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val missing = uniqueMeanings.filter { key ->
                !json.has(key) || json.optString(key, "").isBlank()
            }
            if (missing.isNotEmpty()) {
                missingByLang += "${lang.code}: ${missing.size} missing (e.g. ${missing.take(5)})"
            }
        }
        assertTrue(
            "Missing WBW translations:\n${missingByLang.joinToString("\n")}",
            missingByLang.isEmpty(),
        )
    }

    @Test
    fun openDuaMappingCoversExpandedMoreAdhkarAudio() {
        val mappedHisnul = BuiltInHisnul.allItems.count { OpenDuaMapping.refFor(it.id) != null }
        assertTrue(
            "Expected at least 180/${BuiltInHisnul.allItems.size} More Adhkar audio mappings, got $mappedHisnul",
            mappedHisnul >= 180,
        )

        val requiredNewIds = listOf(
            "h_soc_sneeze_nonmuslim",
            "h_sal_istikharah",
            "h_haj_black_stone",
            "h_haj_jamarat",
            "h_trv_ascend",
            "h_trv_descend",
            "h_msq_going",
            "h_sal_tashahhud",
            "h_slp_turn_night",
            "h_dth_deceased_child",
            "h_grt_istighfar_100",
        )
        for (id in requiredNewIds) {
            assertNotNull("Expected OpenDua mapping for $id", OpenDuaMapping.refFor(id))
        }
        assertEquals(
            "recording-000189",
            OpenDuaMapping.refFor("h_soc_sneeze_nonmuslim")?.preferredRecordingId,
        )
        assertEquals(
            "religion-life-outcome",
            OpenDuaMapping.refFor("h_sal_istikharah")?.preferredVariationId,
        )
    }

    @Test
    fun transliterationLocalizerReflectsTargetLanguageAlphabet() {
        val english = "Subhanallah, Alhamdulillah, Allahu Akbar, Ash-Shaytan"
        val arabic = "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ"

        assertEquals(english, TransliterationLocalizer.localize(english, AppLanguage.ENGLISH, arabic))
        assertEquals("", TransliterationLocalizer.localize(english, AppLanguage.ARABIC, arabic))

        val ru = TransliterationLocalizer.localize(english, AppLanguage.RUSSIAN, arabic)
        assertTrue("Expected Cyrillic in Russian transliteration: $ru", ru.any { it in '\u0400'..'\u04FF' })

        val bn = TransliterationLocalizer.localize(english, AppLanguage.BENGALI, arabic)
        assertTrue("Expected Bengali script in Bengali transliteration: $bn", bn.any { it in '\u0980'..'\u09FF' })

        for (lang in listOf(AppLanguage.URDU, AppLanguage.FARSI, AppLanguage.PASHTO)) {
            val out = TransliterationLocalizer.localize(english, lang, arabic)
            assertTrue("Expected RTL script for ${lang.code}: $out", TransliterationLocalizer.usesRtlScript(lang))
            assertTrue("Expected Arabic-script glyphs for ${lang.code}: $out", out.any { it in '\u0600'..'\u06FF' })
        }

        val so = TransliterationLocalizer.localize("Subhanallah, Al-Azim", AppLanguage.SOMALI, "سُبْحَانَ الْعَظِيمِ")
        assertTrue("Expected Somali 'x' (ح) and 'c' (ع): $so", so.contains('x') && so.contains('c'))

        val tr = TransliterationLocalizer.localize(english, AppLanguage.TURKISH, arabic)
        assertTrue("Expected Turkish orthography (ş/â/ü): $tr", tr.contains('Ş') || tr.contains('ş') || tr.contains('â'))

        val bs = TransliterationLocalizer.localize("Shaytan, Subhanallah, Jannah", AppLanguage.BOSNIAN, arabic)
        assertTrue("Expected Bosnian orthography (š/dž): $bs", bs.contains('Š') && bs.contains("Dž"))

        val pl = TransliterationLocalizer.localize("Shaytan, Wa", AppLanguage.POLISH, arabic)
        assertTrue("Expected Polish orthography (Sz/Ł): $pl", pl.contains("Sz") && pl.contains('Ł'))

        val de = TransliterationLocalizer.localize("Shaytan, Jannah", AppLanguage.GERMAN, arabic)
        assertTrue("Expected German orthography (Sch/Dsch): $de", de.contains("Sch") && de.contains("Dsch"))

        val fr = TransliterationLocalizer.localize("Subhanallah, Jannah", AppLanguage.FRENCH, arabic)
        assertTrue("Expected French orthography (ou/Dj): $fr", fr.contains("ou") && fr.contains("Dj"))
        assertFalse("French transliteration should not double 'ou': $fr", fr.contains("oou"))

        val es = TransliterationLocalizer.localize("Khayr, Jannah, Wa", AppLanguage.SPANISH, arabic)
        assertTrue("Expected Spanish orthography (J/Y/Ua): $es", es.contains('J') && es.contains('Y') && es.contains("Ua"))

        val ha = TransliterationLocalizer.localize("Khayr, Dhikr", AppLanguage.HAUSA, arabic)
        assertTrue("Expected Hausa orthography (H/Z): $ha", ha.startsWith("H") && ha.contains("Z"))
    }
}
