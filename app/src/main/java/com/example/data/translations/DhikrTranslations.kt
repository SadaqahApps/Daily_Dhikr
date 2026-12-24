package com.example.data.translations

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.core.os.ConfigurationCompat
import com.example.data.model.AppLanguage
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads bundled JSON translation packs from assets/translations/<code>.json.
 * Zero network calls, instant offline lookup, supports all 14 requested languages
 * plus English. When AppLanguage.ARABIC is selected, translation and transliteration
 * are hidden automatically.
 */
object DhikrTranslations {

    private data class LanguagePack(
        val ui: Map<String, String>,
        val titles: Map<String, String>,
        val translations: Map<String, String>,
        val benefits: Map<String, String>,
    )

    private val cache = ConcurrentHashMap<String, LanguagePack>()
    private val wbwCache = ConcurrentHashMap<String, Map<String, String>>()
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** Maps every built-in dhikr ID to a canonical translation key to share identical texts cleanly. */
    private val canonicalKeyById: Map<String, String> = mapOf(
        // Shared Quran & Core
        "m_ayat_kursi" to "ayat_kursi",
        "e_ayat_kursi" to "ayat_kursi",
        "b_ayat_kursi" to "ayat_kursi",
        "s_ayat_kursi" to "ayat_kursi",

        "m_three_quls" to "three_quls",
        "e_three_quls" to "three_quls",
        "b_three_quls_blow" to "three_quls",

        // Morning specific
        "m_asbahna_mulku" to "morning_mulku",
        "m_bika_asbahna" to "morning_bika",
        "m_ushhiduka" to "morning_ushhiduka",
        "m_ma_asbaha_nimah" to "morning_nimah",
        "m_rabbil_alamin" to "morning_rabbil",
        "m_fitratil_islam" to "morning_fitrah",
        "m_adada_khalqihi" to "adada_khalqihi",
        "m_ilman_nafian" to "ilman_nafian",

        // Evening specific
        "e_amsayna_mulku" to "evening_mulku",
        "e_bika_amsayna" to "evening_bika",
        "e_ushhiduka" to "evening_ushhiduka",
        "e_ma_amsa_nimah" to "evening_nimah",
        "e_rabbil_alamin" to "evening_rabbil",
        "e_fitratil_islam" to "evening_fitrah",
        "e_kalimat_tammat" to "kalimat_tammat",

        // Shared Morning / Evening
        "m_sayyid_istighfar" to "sayyid_istighfar",
        "e_sayyid_istighfar" to "sayyid_istighfar",
        "m_afini" to "afini",
        "e_afini" to "afini",
        "m_hasbiyallah" to "hasbiyallah",
        "e_hasbiyallah" to "hasbiyallah",
        "m_raditu" to "raditu",
        "e_raditu" to "raditu",
        "m_ya_hayyu" to "ya_hayyu",
        "e_ya_hayyu" to "ya_hayyu",
        "m_afwa_wal_afiyah" to "afwa_wal_afiyah",
        "e_afwa_wal_afiyah" to "afwa_wal_afiyah",
        "m_alimal_ghayb" to "alimal_ghayb",
        "e_alimal_ghayb" to "alimal_ghayb",
        "b_alimal_ghayb" to "alimal_ghayb",
        "m_bismillah_la_yadurru" to "bismillah_la_yadurru",
        "e_bismillah_la_yadurru" to "bismillah_la_yadurru",
        "m_subhanallah_wabihamdihi" to "subhanallah_wabihamdihi",
        "e_subhanallah_wabihamdihi" to "subhanallah_wabihamdihi",
        "m_la_ilaha_10" to "tahlil_full",
        "m_la_ilaha_100" to "tahlil_full",
        "e_la_ilaha_10" to "tahlil_full",
        "m_istighfar_100" to "istighfar_short",
        "e_istighfar_100" to "istighfar_short",
        "m_salawat_10" to "salawat",
        "e_salawat_10" to "salawat",

        // Bedtime
        "b_last_two_baqarah" to "last_two_baqarah",
        "b_bismika_amutu" to "bismika_amutu",
        "b_tasbih_fatimah" to "subhanallah_only",
        "b_tahmid_fatimah" to "alhamdulillah_only",
        "b_takbir_fatimah" to "allahu_akbar_only",
        "b_qini_adhabaka" to "qini_adhabaka",
        "b_alhamdulillah_atamana" to "alhamdulillah_atamana",

        // After Salah
        "s_istighfar_salam" to "istighfar_salam",
        "s_tahlil_la_mania" to "tahlil_la_mania",
        "s_tahlil_mukhlishin" to "tahlil_mukhlishin",
        "s_subhanallah_33" to "subhanallah_only",
        "s_alhamdulillah_33" to "alhamdulillah_only",
        "s_allahu_akbar_33" to "allahu_akbar_only",
        "s_complete_100" to "tahlil_full",
        "s_three_quls_1" to "three_quls_once",
        "s_three_quls_3" to "three_quls_three",
        "s_tahlil_yuhyi_yumit_10" to "tahlil_yuhyi_yumit",
        "s_ajirni_minan_nar_7" to "ajirni_minan_nar",
        "s_ainni_ala_dhikrika" to "ainni_ala_dhikrika",
        "s_ilman_nafian_fajr" to "ilman_nafian_fajr",
    ) + com.example.data.model.BuiltInHisnul.allItems.associate { it.id to it.id }

    private fun packFor(language: AppLanguage): LanguagePack? {
        if (language == AppLanguage.ENGLISH) return null
        cache[language.code]?.let { return it }
        val ctx = appContext ?: return null
        return try {
            val raw = ctx.assets.open("translations/${language.code}.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(raw)
            val ui = root.optJSONObject("ui").toStringMap()
            val titles = root.optJSONObject("titles").toStringMap()
            val translations = root.optJSONObject("translations").toStringMap()
            val benefits = root.optJSONObject("benefits").toStringMap()
            LanguagePack(
                ui = ui,
                titles = titles,
                translations = translations,
                benefits = benefits,
            ).also {
                cache[language.code] = it
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun wbwFor(language: AppLanguage): Map<String, String> {
        if (language == AppLanguage.ENGLISH || language.hidesTranslationAndTransliteration) {
            return emptyMap()
        }
        wbwCache[language.code]?.let { return it }
        val ctx = appContext ?: return emptyMap()
        return try {
            val raw = ctx.assets.open("translations/wbw/${language.code}.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val map = JSONObject(raw).toStringMap()
            wbwCache[language.code] = map
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun JSONObject?.toStringMap(): Map<String, String> {
        if (this == null) return emptyMap()
        val out = HashMap<String, String>(length())
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = optString(k, "")
        }
        return out
    }

    fun canonicalKey(dhikrId: String): String? = canonicalKeyById[dhikrId]

    fun translationFor(
        dhikrId: String,
        language: AppLanguage,
        englishFallback: String,
    ): String {
        if (language.hidesTranslationAndTransliteration) return ""
        if (language == AppLanguage.ENGLISH) return englishFallback
        val key = canonicalKeyById[dhikrId] ?: return englishFallback
        val pack = packFor(language) ?: return englishFallback
        return pack.translations[key]?.takeIf { it.isNotBlank() } ?: englishFallback
    }

    fun wordMeaningFor(
        englishMeaning: String,
        language: AppLanguage,
    ): String {
        if (language.hidesTranslationAndTransliteration) return ""
        if (language == AppLanguage.ENGLISH) return englishMeaning
        val map = wbwFor(language)
        return map[englishMeaning]?.takeIf { it.isNotBlank() } ?: englishMeaning
    }

    fun titleFor(
        dhikrId: String,
        language: AppLanguage,
        englishFallback: String,
    ): String {
        if (language == AppLanguage.ENGLISH) return englishFallback
        val key = canonicalKeyById[dhikrId] ?: return englishFallback
        val pack = packFor(language) ?: return englishFallback
        return pack.titles[key]?.takeIf { it.isNotBlank() } ?: englishFallback
    }

    /** Returns localized Benefits & Virtues text (including Arabic, which only hides translation & transliteration). */
    fun benefitsFor(
        dhikrId: String,
        language: AppLanguage,
        englishFallback: String,
    ): String {
        if (language == AppLanguage.ENGLISH) return englishFallback
        val pack = packFor(language) ?: return englishFallback
        return pack.benefits[dhikrId]?.takeIf { it.isNotBlank() } ?: englishFallback
    }

    /** Translates or transliterates hadith/Qur'an source references for the chosen language. */
    fun referenceFor(
        reference: String,
        language: AppLanguage,
    ): String = SourceLocalizer.localize(reference, language)

    fun ui(
        key: String,
        language: AppLanguage,
        englishFallback: String,
    ): String {
        if (language == AppLanguage.ENGLISH) return englishFallback
        val pack = packFor(language) ?: return englishFallback
        return pack.ui[key]?.takeIf { it.isNotBlank() } ?: englishFallback
    }

    data class LocalizedSearchTexts(
        val language: AppLanguage,
        val title: String,
        val translation: String,
        val benefits: String,
    )

    /** Ensures all bundled translation packs are loaded into memory cache for fast cross-language search. */
    fun preloadAllLanguagePacks() {
        for (lang in AppLanguage.entries) {
            if (lang != AppLanguage.ENGLISH) {
                packFor(lang)
            }
        }
    }

    /** Returns non-English localized title, translation, and benefits across all loaded language packs. */
    fun allLocalizedTextsFor(dhikrId: String): List<LocalizedSearchTexts> {
        val canonical = canonicalKeyById[dhikrId]
        val out = ArrayList<LocalizedSearchTexts>(AppLanguage.entries.size)
        for (lang in AppLanguage.entries) {
            if (lang == AppLanguage.ENGLISH) continue
            val pack = packFor(lang) ?: continue
            val title = if (canonical != null) pack.titles[canonical].orEmpty() else ""
            val translation = if (canonical != null) pack.translations[canonical].orEmpty() else ""
            val benefits = pack.benefits[dhikrId].orEmpty()
            if (title.isNotBlank() || translation.isNotBlank() || benefits.isNotBlank()) {
                out.add(
                    LocalizedSearchTexts(
                        language = lang,
                        title = title,
                        translation = translation,
                        benefits = benefits,
                    ),
                )
            }
        }
        return out
    }

    /** Returns localized UI strings across all app languages for topic/category search. */
    fun allLocalizedUiStrings(key: String, englishFallback: String): List<Pair<AppLanguage, String>> {
        val out = ArrayList<Pair<AppLanguage, String>>(AppLanguage.entries.size)
        out.add(AppLanguage.ENGLISH to englishFallback)
        for (lang in AppLanguage.entries) {
            if (lang == AppLanguage.ENGLISH) continue
            val value = packFor(lang)?.ui?.get(key)
            if (!value.isNullOrBlank()) {
                out.add(lang to value)
            }
        }
        return out
    }

    /** Formats a localized template string using `{0}`, `{1}`, etc. placeholders. */
    fun uiFormat(
        key: String,
        language: AppLanguage,
        englishFallback: String,
        vararg args: Any,
    ): String {
        var result = ui(key, language, englishFallback)
        args.forEachIndexed { idx, value ->
            result = result.replace("{$idx}", value.toString())
        }
        return result
    }

    fun hijriMonth(
        monthIndex: Int,
        language: AppLanguage,
        englishFallback: String,
    ): String = ui("hijri_month_$monthIndex", language, englishFallback)

    fun moonPhase(
        phaseKey: String,
        language: AppLanguage,
        englishFallback: String,
    ): String = ui("moon_$phaseKey", language, englishFallback)

    fun uiRes(
        key: String,
        language: AppLanguage,
        @StringRes defaultResId: Int,
        context: Context? = appContext,
    ): String {
        val defaultText = (context ?: appContext)?.getString(defaultResId).orEmpty()
        return ui(key, language, defaultText)
    }

    fun uiResFormat(
        key: String,
        language: AppLanguage,
        @StringRes defaultResId: Int,
        vararg args: Any,
    ): String {
        var result = uiRes(key, language, defaultResId)
        args.forEachIndexed { idx, value ->
            result = result.replace("{$idx}", value.toString())
        }
        return result
    }

    fun mapLocaleToAppLanguage(locale: Locale?): AppLanguage? {
        if (locale == null) return null
        val code = locale.language.lowercase(Locale.US)
        if (code.isBlank()) return null
        return when (code) {
            "prs" -> AppLanguage.FARSI
            "pus" -> AppLanguage.PASHTO
            else -> AppLanguage.entries.firstOrNull { it.code == code }
        }
    }

    fun detectSystemLanguage(context: Context? = appContext): AppLanguage {
        val ctx = context ?: appContext
        val ctxLocale = ctx?.let {
            val locales = ConfigurationCompat.getLocales(it.resources.configuration)
            if (!locales.isEmpty) locales[0] else null
        }
        val sysLocales = Resources.getSystem().configuration.locales
        val sysLocale = if (!sysLocales.isEmpty) sysLocales[0] else null
        val jvmLocale = Locale.getDefault()

        val chosen = when {
            ctxLocale != null && ctxLocale.language != Locale.ENGLISH.language -> ctxLocale
            sysLocale != null && sysLocale.language != Locale.ENGLISH.language -> sysLocale
            jvmLocale.language.isNotBlank() && jvmLocale.language != Locale.ENGLISH.language -> jvmLocale
            else -> ctxLocale ?: sysLocale ?: jvmLocale
        }
        return mapLocaleToAppLanguage(chosen) ?: AppLanguage.ENGLISH
    }

    fun localeFor(language: AppLanguage): java.util.Locale =
        java.util.Locale.forLanguageTag(language.code)
}
