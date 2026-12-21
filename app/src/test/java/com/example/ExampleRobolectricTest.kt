package com.example

import android.content.Context
import android.view.LayoutInflater
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslamicLunarCalendar
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInDhikrs
import com.example.data.translations.DhikrTranslations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `main activity launches without crashing`() {
    composeTestRule.waitForIdle()
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue("Expected non-blank app_name", context.getString(R.string.app_name).isNotBlank())
  }

  @Test
  fun `widget layouts inflate cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val inflater = LayoutInflater.from(context)
    val reminderView = inflater.inflate(R.layout.widget_dhikr_reminder, null)
    val customView = inflater.inflate(R.layout.widget_custom_dua, null)
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_root))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_badge))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_title))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_subtitle))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_progress))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_action))
    assertNotNull(reminderView.findViewById(R.id.widget_reminder_refresh))
    assertNotNull(customView.findViewById(R.id.widget_custom_root))
    assertNotNull(customView.findViewById(R.id.widget_custom_tag))
    assertNotNull(customView.findViewById(R.id.widget_custom_count))
    assertNotNull(customView.findViewById(R.id.widget_custom_next))
    assertNotNull(customView.findViewById(R.id.widget_custom_title))
    assertNotNull(customView.findViewById(R.id.widget_custom_arabic))
    assertNotNull(customView.findViewById(R.id.widget_custom_body))
  }

  @Test
  fun `all language packs and word by word glosses load`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    DhikrTranslations.init(context)
    val builtIns = BuiltInDhikrs.all
    assertEquals(267, builtIns.size)
    AppLanguage.entries.forEach { lang ->
      val moon = IslamicLunarCalendar.currentMoonInfo(lang, correctionDays = 0)
      assertTrue("Empty Hijri month for ${lang.code}", moon.hijriMonthName.isNotBlank())
      assertTrue("Invalid Hijri year for ${lang.code}: ${moon.hijriYear}", moon.hijriYear in 1400..1600)
      assertTrue(
        "Formatted Hijri date missing year for ${lang.code}: ${moon.formattedDate(lang)}",
        moon.formattedDate(lang).contains(moon.hijriYear.toString()),
      )
      if (!lang.hidesTranslationAndTransliteration) {
        builtIns.forEach { item ->
          val translated = DhikrTranslations.translationFor(item.id, lang, item.translation)
          assertTrue(
            "Blank translation for ${item.id} in ${lang.code}",
            translated.isNotBlank(),
          )
          if (lang != AppLanguage.ENGLISH && item.translation.isNotBlank()) {
            assertFalse(
              "Untranslated English translation fallback for ${item.id} in ${lang.code}",
              translated == item.translation,
            )
          }
          item.wordByWord.filter { !it.isSectionBreak && it.meaning.isNotBlank() }.forEach { word ->
            assertTrue(
              "Blank WBW gloss for '${word.meaning}' in ${lang.code}",
              DhikrTranslations.wordMeaningFor(word.meaning, lang).isNotBlank(),
            )
          }
        }
      } else {
        assertEquals("", DhikrTranslations.translationFor(builtIns.first().id, lang, "fallback"))
        assertEquals("", DhikrTranslations.wordMeaningFor("Allah", lang))
      }
      builtIns.forEach { item ->
        val ben = DhikrTranslations.benefitsFor(item.id, lang, item.benefits)
        assertTrue("Blank benefits for ${item.id} in ${lang.code}", ben.isNotBlank())
        if (lang != AppLanguage.ENGLISH) {
          assertFalse(
            "Untranslated English benefits fallback for ${item.id} in ${lang.code}",
            ben == item.benefits,
          )
        }
      }
      assertFalse(
        "Blank title for ${lang.code}",
        DhikrTranslations.titleFor(builtIns.first().id, lang, builtIns.first().title).isBlank(),
      )
    }

    // Verify Hijri date correction +/- shifts the day cleanly and clamps to -3..+3
    val fixedMillis = 1_797_669_000_000L // Dec 2026
    val base = IslamicLunarCalendar.currentMoonInfo(AppLanguage.ENGLISH, correctionDays = 0, nowMillis = fixedMillis)
    val plusTwo = IslamicLunarCalendar.currentMoonInfo(AppLanguage.ENGLISH, correctionDays = 2, nowMillis = fixedMillis)
    val minusTwo = IslamicLunarCalendar.currentMoonInfo(AppLanguage.ENGLISH, correctionDays = -2, nowMillis = fixedMillis)
    val clampedHigh = IslamicLunarCalendar.currentMoonInfo(AppLanguage.ENGLISH, correctionDays = 10, nowMillis = fixedMillis)
    val plusThree = IslamicLunarCalendar.currentMoonInfo(AppLanguage.ENGLISH, correctionDays = 3, nowMillis = fixedMillis)
    assertTrue("Expected +2 correction to change Hijri day", plusTwo.hijriDay != base.hijriDay)
    assertTrue("Expected -2 correction to change Hijri day", minusTwo.hijriDay != base.hijriDay)
    assertEquals(plusThree.hijriDay, clampedHigh.hijriDay)
    assertEquals(plusThree.hijriMonthName, clampedHigh.hijriMonthName)
    assertEquals(plusThree.hijriYear, clampedHigh.hijriYear)
  }
}
