package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInDhikrs
import com.example.data.translations.SourceLocalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceLocalizationTest {

    @Test
    fun allBuiltInReferencesLocalizeCleanlyAcrossNonLatinScripts() {
        val allRefs = BuiltInDhikrs.all
            .map { it.reference }
            .filter { it.isNotBlank() }
            .distinct()

        assertTrue("Expected built-in references", allRefs.size >= 200)

        val nonLatinLangs = listOf(
            AppLanguage.ARABIC,
            AppLanguage.URDU,
            AppLanguage.FARSI,
            AppLanguage.PASHTO,
            AppLanguage.RUSSIAN,
            AppLanguage.BENGALI,
        )

        val latinLeakRegex = Regex("[A-Za-z]+")
        for (lang in nonLatinLangs) {
            for (ref in allRefs) {
                val localized = SourceLocalizer.localize(ref, lang)
                assertFalse(
                    "Untranslated Latin word left in $lang for '$ref' -> '$localized'",
                    latinLeakRegex.containsMatchIn(localized),
                )
            }
        }
    }

    @Test
    fun sourceLocalizerFormatsCompoundReferencesAccurately() {
        val compound = "Surah Al-Baqarah 2:285-286 · Sahih al-Bukhari 5009, Sahih Muslim 807"
        assertEquals(compound, SourceLocalizer.localize(compound, AppLanguage.ENGLISH))
        assertEquals(
            "سورة البقرة 2:285-286 · صحيح البخاري 5009، صحيح مسلم 807",
            SourceLocalizer.localize(compound, AppLanguage.ARABIC),
        )
        assertEquals(
            "سورۃ البقرہ 2:285-286 · صحیح بخاری 5009، صحیح مسلم 807",
            SourceLocalizer.localize(compound, AppLanguage.URDU),
        )
        assertEquals(
            "Сура аль-Бакара 2:285-286 · Сахих аль-Бухари 5009, Сахих Муслим 807",
            SourceLocalizer.localize(compound, AppLanguage.RUSSIAN),
        )
        assertEquals(
            "সূরা আল-বাকারা 2:285-286 · সহীহ বুখারী 5009, সহীহ মুসলিম 807",
            SourceLocalizer.localize(compound, AppLanguage.BENGALI),
        )
        assertEquals(
            "Bakara Suresi 2:285-286 · Sahîh-i Buhârî 5009, Sahîh-i Müslim 807",
            SourceLocalizer.localize(compound, AppLanguage.TURKISH),
        )
        assertEquals(
            "Sourate Al-Baqara 2:285-286 · Sahih al-Boukhari 5009, Sahih Mouslim 807",
            SourceLocalizer.localize(compound, AppLanguage.FRENCH),
        )

        val surahsRef = "Surahs 112, 113 & 114 · Abu Dawud 5082, At-Tirmidhi 3575 (Hasan Sahih)"
        assertEquals(
            "السور 112، 113 و 114 · أبو داود 5082، الترمذي 3575 (حسن صحيح)",
            SourceLocalizer.localize(surahsRef, AppLanguage.ARABIC),
        )
        assertEquals(
            "Sureler 112, 113 ve 114 · Ebû Dâvûd 5082, Tirmizî 3575 (Hasen Sahîh)",
            SourceLocalizer.localize(surahsRef, AppLanguage.TURKISH),
        )
    }
}
