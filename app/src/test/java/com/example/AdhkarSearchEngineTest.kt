package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.HisnulCategory
import com.example.data.search.AdhkarSearchEngine
import com.example.data.search.SearchCategoryKind
import com.example.data.translations.DhikrTranslations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdhkarSearchEngineTest {

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)
        AdhkarSearchEngine.clearCacheForTests()
    }

    @Test
    fun `stop word only queries return zero results`() {
        for (query in listOf("a", "the", "of", "if", "a the of if and in on", "for to with")) {
            val parsed = AdhkarSearchEngine.parseQuery(query)
            assertTrue("Expected only stop words for '$query'", parsed.hasOnlyStopWords)
            val results = AdhkarSearchEngine.search(query, AppLanguage.ENGLISH)
            assertTrue("Expected 0 results for stop-word-only query '$query', got ${results.size}", results.isEmpty())
        }
    }

    @Test
    fun `search avoids partial word only matches`() {
        // "sin" should NOT match words like "blessing", "single", "since", "praising", "fasting"
        val sinResults = AdhkarSearchEngine.search("sin", AppLanguage.ENGLISH)
        for (r in sinResults) {
            val tokens = AdhkarSearchEngine.tokenize(
                listOf(
                    r.item.title,
                    r.item.translation,
                    r.item.transliteration,
                    r.item.benefits,
                    r.item.reference,
                    r.localizedCategoryLabel(AppLanguage.ENGLISH),
                ).joinToString(" "),
            ) + DhikrTranslations.allLocalizedTextsFor(r.item.id).flatMap {
                AdhkarSearchEngine.tokenize("${it.title} ${it.translation} ${it.benefits}")
            }
            assertTrue(
                "Result ${r.item.id} (${r.item.title}) matched 'sin' without whole-word 'sin'",
                tokens.contains("sin"),
            )
        }

        // Nonsense partial substring of common English word "forgiveness" -> "giveness"
        val partialResults = AdhkarSearchEngine.search("giveness", AppLanguage.ENGLISH)
        assertTrue("Expected 0 results for partial word 'giveness'", partialResults.isEmpty())

        // "morn" is only a prefix of "morning" — must NOT match
        val mornResults = AdhkarSearchEngine.search("morn", AppLanguage.ENGLISH)
        assertTrue("Expected 0 results for partial word 'morn'", mornResults.isEmpty())
    }

    @Test
    fun `quoted phrase search matches exact contiguous words only`() {
        val exactResults = AdhkarSearchEngine.search("\"worshipped except Allah\"", AppLanguage.ENGLISH)
        assertTrue("Expected matches for quoted phrase \"worshipped except Allah\"", exactResults.isNotEmpty())
        assertTrue(
            exactResults.any {
                it.categoryKind == SearchCategoryKind.MORNING ||
                    it.categoryKind == SearchCategoryKind.AFTER_SALAH ||
                    it.categoryKind == SearchCategoryKind.EVENING
            },
        )

        val translitPhrase = AdhkarSearchEngine.search("\"La ilaha illallah\"", AppLanguage.ENGLISH)
        assertTrue("Expected matches for quoted transliteration phrase", translitPhrase.isNotEmpty())

        val arabicPhrase = AdhkarSearchEngine.search("\"لا إله إلا الله\"", AppLanguage.ENGLISH)
        assertTrue("Expected matches for quoted Arabic phrase", arabicPhrase.isNotEmpty())

        // Scrambled words in quotes must NOT match
        val scrambled = AdhkarSearchEngine.search("\"Allah except worshipped\"", AppLanguage.ENGLISH)
        assertTrue("Expected 0 results for scrambled quoted phrase", scrambled.isEmpty())
    }

    @Test
    fun `includes morning evening bedtime after salah hisnul muslim and custom dhikrs`() {
        val customDua = DhikrItem(
            id = "custom_999",
            category = DhikrCategory.CUSTOM,
            title = "My Special Exam Lantern Supplication",
            arabic = "رَبِّ يَسِّرْ وَلَا تُعَسِّرْ",
            transliteration = "Rabbi yassir wa la tu'assir",
            translation = "My Lord make this lantern journey easy",
            benefits = "Unique keyword zephyrtest for search verification",
            reference = "Personal",
            targetCount = 3,
            isCustom = true,
        )

        // Ayat al-Kursi appears across Morning, Evening, Bedtime, and After Salah
        val kursiResults = AdhkarSearchEngine.search("Kursi", AppLanguage.ENGLISH)
        val kinds = kursiResults.map { it.categoryKind }.toSet()
        assertTrue("Missing MORNING in $kinds", SearchCategoryKind.MORNING in kinds)
        assertTrue("Missing EVENING in $kinds", SearchCategoryKind.EVENING in kinds)
        assertTrue("Missing BEDTIME in $kinds", SearchCategoryKind.BEDTIME in kinds)
        assertTrue("Missing AFTER_SALAH in $kinds", SearchCategoryKind.AFTER_SALAH in kinds)

        // Topic search finds Hisnul Muslim Travel category
        val travelResults = AdhkarSearchEngine.search("Travel", AppLanguage.ENGLISH)
        assertTrue(
            travelResults.any {
                it.categoryKind == SearchCategoryKind.HISNUL && it.hisnulCategory == HisnulCategory.TRAVEL
            },
        )

        // Custom dhikr search finds custom item with CUSTOM category
        val customResults = AdhkarSearchEngine.search("zephyrtest", AppLanguage.ENGLISH, customDhikrs = listOf(customDua))
        assertEquals(1, customResults.size)
        assertEquals("custom_999", customResults.first().item.id)
        assertEquals(SearchCategoryKind.CUSTOM, customResults.first().categoryKind)
    }

    @Test
    fun `cross language search finds matches across app languages and arabic without diacritics`() {
        // Spanish topic query while app language is English
        val spanishTravelLabel = DhikrTranslations.ui("hisnul_travel", AppLanguage.SPANISH, "Travel")
        assertFalse(spanishTravelLabel == "Travel")
        val spanishResults = AdhkarSearchEngine.search(spanishTravelLabel, AppLanguage.ENGLISH)
        assertTrue(
            "Expected Spanish topic '$spanishTravelLabel' to return Travel items",
            spanishResults.any { it.hisnulCategory == HisnulCategory.TRAVEL },
        )

        // Arabic search WITHOUT tashkeel/diacritics should still match Ayat al-Kursi (الكرسي)
        val arabicResults = AdhkarSearchEngine.search("الكرسي", AppLanguage.ENGLISH)
        assertTrue("Expected Arabic search for الكرسي to match Ayat al-Kursi", arabicResults.any { it.item.id == "m_ayat_kursi" })

        // Best result (Ayat al-Kursi itself) should rank at the top of "Kursi" search
        val kursiEn = AdhkarSearchEngine.search("Ayat al-Kursi", AppLanguage.ENGLISH)
        assertTrue(kursiEn.isNotEmpty())
        assertTrue(
            "Expected Ayat al-Kursi near top, got ${kursiEn.first().item.id} (${kursiEn.first().item.title})",
            kursiEn.first().item.title.contains("Kursi", ignoreCase = true),
        )

        // Non-Latin script (Bengali/Russian/Urdu) token integrity test
        val bnTopic = DhikrTranslations.ui("hisnul_travel", AppLanguage.BENGALI, "Travel")
        if (bnTopic != "Travel") {
            val bnResults = AdhkarSearchEngine.search(bnTopic, AppLanguage.ENGLISH)
            assertTrue("Expected Bengali topic '$bnTopic' to match Travel", bnResults.any { it.hisnulCategory == HisnulCategory.TRAVEL })
        }
    }
}
