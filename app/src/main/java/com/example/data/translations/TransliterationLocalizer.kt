package com.example.data.translations

import com.example.data.model.AppLanguage

/**
 * Localizes Arabic transliteration into the native script or phonetic alphabet
 * of the user's selected [AppLanguage].
 *
 * - English (`en`): preserves the curated Latin transliteration.
 * - Arabic (`ar`): returns empty (pure Arabic mode hides transliteration).
 * - Urdu (`ur`), Farsi (`fa`), Pashto (`ps`): renders vocalized Perso-Arabic
 *   phonetic reading directly from the Arabic text when available.
 * - Russian (`ru`): converts to Cyrillic phonetic script.
 * - Bengali (`bn`): converts to Bengali phonetic script.
 * - Somali (`so`): converts from vocalized Arabic when available so `x` (ح) and
 *   `c` (ع) follow authentic Somali Islamic orthography.
 * - Turkish (`tr`), Bosnian (`bs`), Polish (`pl`), German (`de`), French (`fr`),
 *   Spanish (`es`), Hausa (`ha`): adapts digraphs and vowel/consonant conventions
 *   to match each language's phonetic alphabet.
 */
object TransliterationLocalizer {

    fun usesRtlScript(language: AppLanguage): Boolean =
        language == AppLanguage.URDU || language == AppLanguage.FARSI || language == AppLanguage.PASHTO

    fun usesArabicFont(language: AppLanguage): Boolean =
        usesRtlScript(language)

    fun localize(
        englishTransliteration: String,
        language: AppLanguage,
        arabicSource: String = "",
    ): String {
        if (language.hidesTranslationAndTransliteration) return ""
        if (englishTransliteration.isBlank() && arabicSource.isBlank()) return ""
        return when (language) {
            AppLanguage.ARABIC -> ""
            AppLanguage.ENGLISH -> englishTransliteration
            AppLanguage.URDU -> toPersoArabic(arabicSource, englishTransliteration, language)
            AppLanguage.FARSI -> toPersoArabic(arabicSource, englishTransliteration, language)
            AppLanguage.PASHTO -> toPersoArabic(arabicSource, englishTransliteration, language)
            AppLanguage.RUSSIAN -> toCyrillic(englishTransliteration)
            AppLanguage.BENGALI -> toBengali(englishTransliteration)
            AppLanguage.SOMALI -> {
                if (arabicSource.isNotBlank()) arabicToSomali(arabicSource)
                else adaptLatin(englishTransliteration, language)
            }
            AppLanguage.TURKISH,
            AppLanguage.BOSNIAN,
            AppLanguage.POLISH,
            AppLanguage.GERMAN,
            AppLanguage.FRENCH,
            AppLanguage.SPANISH,
            AppLanguage.HAUSA,
            -> adaptLatin(englishTransliteration, language)
        }
    }

    /** Generates clean Latin transliteration from vocalized Arabic for WBW gap filling. */
    fun arabicToLatin(arabic: String): String {
        if (arabic.isBlank()) return ""
        val cleaned = arabic
            .replace(Regex("[،؛؟.,!\"()﴿﴾«»\\[\\]/۝]"), "")
            .replace("ٱ", "ا")
            .replace("ٰ", "ā")
            .trim()
        if (cleaned.isEmpty()) return ""

        // Exact high-frequency tokens for crisp Islamic transliteration
        val key = stripDiacritics(cleaned)
        COMMON_AR_TO_LATIN[key]?.let { return it }

        val chars = cleaned.toCharArray()
        val out = StringBuilder()
        var i = 0
        val fatha = '\u064E'
        val damma = '\u064F'
        val kasra = '\u0650'
        val shadda = '\u0651'
        val sukun = '\u0652'
        val fathatan = '\u064B'
        val dammatan = '\u064C'
        val kasratan = '\u064D'

        fun isMark(c: Char): Boolean = c in '\u064B'..'\u065F' || c == '\u0670'

        while (i < chars.size) {
            val c = chars[i]
            if (isMark(c)) {
                i++
                continue
            }
            var doubled = false
            var vowel = ""
            var j = i + 1
            while (j < chars.size && isMark(chars[j])) {
                when (chars[j]) {
                    shadda -> doubled = true
                    fatha -> vowel = "a"
                    damma -> vowel = "u"
                    kasra -> vowel = "i"
                    sukun -> vowel = ""
                    fathatan -> vowel = "an"
                    dammatan -> vowel = "un"
                    kasratan -> vowel = "in"
                    '\u0670' -> vowel = "a"
                }
                j++
            }
            val cons = when (c) {
                'ا', 'أ', 'إ', 'آ', 'ى' -> if (i == 0 && c != 'آ') "" else if (c == 'آ') "a" else ""
                'ء', 'ؤ', 'ئ' -> "'"
                'ب' -> "b"
                'ت' -> "t"
                'ث' -> "th"
                'ج' -> "j"
                'ح' -> "h"
                'خ' -> "kh"
                'د' -> "d"
                'ذ' -> "dh"
                'ر' -> "r"
                'ز' -> "z"
                'س' -> "s"
                'ش' -> "sh"
                'ص' -> "s"
                'ض' -> "d"
                'ط' -> "t"
                'ظ' -> "z"
                'ع' -> "'"
                'غ' -> "gh"
                'ف' -> "f"
                'ق' -> "q"
                'ك' -> "k"
                'ل' -> "l"
                'م' -> "m"
                'ن' -> "n"
                'ه', 'ة' -> if (j >= chars.size && c == 'ة') "h" else "h"
                'و' -> if (vowel.isEmpty() && out.isNotEmpty() && out.last() == 'u') "" else "w"
                'ي' -> if (vowel.isEmpty() && out.isNotEmpty() && out.last() == 'i') "" else "y"
                ' ' -> " "
                '-' -> "-"
                else -> c.toString()
            }
            if (doubled && cons.isNotEmpty() && cons != "'" && cons != " ") {
                out.append(cons).append(cons)
            } else {
                out.append(cons)
            }
            out.append(vowel)
            i = j
        }
        return out.toString()
            .replace("'", "")
            .replace(Regex("a+"), "a")
            .replace(Regex("i+"), "i")
            .replace(Regex("u+"), "u")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { cleaned }
    }

    private fun stripDiacritics(s: String): String =
        s.replace(Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]"), "")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ٱ", "ا")
            .replace("ى", "ي")
            .trim()

    private fun toPersoArabic(arabicSource: String, fallbackLatin: String, lang: AppLanguage): String {
        val base = arabicSource.ifBlank { return fallbackLatin }
        return when (lang) {
            AppLanguage.URDU -> base
                .replace("ة", "ہ")
                .replace("ي", "ی")
                .replace("ك", "ک")
                .replace("ٱ", "ا")
                .replace("ؤ", "ؤ")
            AppLanguage.FARSI -> base
                .replace("ة", "ه")
                .replace("ي", "ی")
                .replace("ك", "ک")
                .replace("ٱ", "ا")
            AppLanguage.PASHTO -> base
                .replace("ة", "ه")
                .replace("ي", "ی")
                .replace("ك", "ک")
                .replace("ٱ", "ا")
            else -> base
        }
    }

    /** Somali Islamic transliteration distinguishes `x` (ح) and `c` (ع). */
    private fun arabicToSomali(arabic: String): String {
        val fatha = '\u064E'
        val damma = '\u064F'
        val kasra = '\u0650'
        val shadda = '\u0651'
        val sukun = '\u0652'
        val fathatan = '\u064B'
        val dammatan = '\u064C'
        val kasratan = '\u064D'

        fun isMark(c: Char): Boolean = c in '\u064B'..'\u065F' || c == '\u0670'

        val normalized = arabic
            .replace("ٱ", "ا")
            .replace("،", ",")
            .replace("؛", ";")
            .replace("؟", "?")
            .replace("\u0640", "")
        val chars = normalized.toCharArray()
        val out = StringBuilder()
        var i = 0
        while (i < chars.size) {
            val c = chars[i]
            if (isMark(c)) {
                i++
                continue
            }
            var doubled = false
            var vowel = ""
            var j = i + 1
            while (j < chars.size && isMark(chars[j])) {
                when (chars[j]) {
                    shadda -> doubled = true
                    fatha -> vowel = "a"
                    damma -> vowel = "u"
                    kasra -> vowel = "i"
                    sukun -> vowel = ""
                    fathatan -> vowel = "an"
                    dammatan -> vowel = "un"
                    kasratan -> vowel = "in"
                    '\u0670' -> vowel = "aa"
                }
                j++
            }
            val prev = if (out.isNotEmpty()) out.last() else ' '
            val cons = when (c) {
                'ا', 'أ', 'إ' -> if (prev == ' ' || prev == '\n' || prev == '(') "" else if (prev == 'a') "a" else ""
                'آ' -> "aa"
                'ى' -> "aa"
                'ء', 'ؤ', 'ئ' -> "'"
                'ب' -> "b"
                'ت' -> "t"
                'ث' -> "th"
                'ج' -> "j"
                'ح' -> "x"
                'خ' -> "kh"
                'د' -> "d"
                'ذ' -> "dh"
                'ر' -> "r"
                'ز' -> "z"
                'س' -> "s"
                'ش' -> "sh"
                'ص' -> "s"
                'ض' -> "d"
                'ط' -> "t"
                'ظ' -> "d"
                'ع' -> "c"
                'غ' -> "gh"
                'ف' -> "f"
                'ق' -> "q"
                'ك' -> "k"
                'ل' -> "l"
                'م' -> "m"
                'ن' -> "n"
                'ه', 'ة' -> "h"
                'و' -> if (vowel.isEmpty() && prev == 'u') "u" else "w"
                'ي' -> if (vowel.isEmpty() && prev == 'i') "i" else "y"
                else -> c.toString()
            }
            if (doubled && cons.length == 1 && cons[0].isLetter()) {
                out.append(cons).append(cons)
            } else {
                out.append(cons)
            }
            out.append(vowel)
            i = j
        }
        return out.toString()
            .replace(Regex("aaa+"), "aa")
            .replace(Regex("iii+"), "ii")
            .replace(Regex("uuu+"), "uu")
            .replace(Regex("([a-z])\\s+-"), "$1-")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .trim()
    }

    private fun adaptLatin(text: String, lang: AppLanguage): String {
        if (text.isBlank()) return ""
        return when (lang) {
            AppLanguage.TURKISH -> applyReplacements(
                text,
                listOf(
                    "Allahumma" to "Allâhümme",
                    "Alhamdulillah" to "Elhamdülillâh",
                    "alhamdulillah" to "elhamdülillâh",
                    "Subhanallah" to "Sübhânallâh",
                    "subhanallah" to "sübhânallâh",
                    "Astaghfirullah" to "Estağfirullâh",
                    "astaghfirullah" to "estağfirullâh",
                    "Bismillah" to "Bismillâh",
                    "bismillah" to "bismillâh",
                    "Allahu Akbar" to "Allâhü Ekber",
                    "La ilaha illallah" to "Lâ ilâhe illallâh",
                    "la ilaha illallah" to "lâ ilâhe illallâh",
                    "Shaytan" to "Şeytan", "shaytan" to "şeytan",
                    "Sh" to "Ş", "sh" to "ş",
                    "Kh" to "H", "kh" to "h",
                    "Gh" to "Ğ", "gh" to "ğ",
                    "Th" to "S", "th" to "s",
                    "Dh" to "Z", "dh" to "z",
                    "Ch" to "Ç", "ch" to "ç",
                    "J" to "C", "j" to "c",
                    "W" to "V", "w" to "v",
                ),
            )
            AppLanguage.BOSNIAN -> applyReplacements(
                text,
                listOf(
                    "Shaytan" to "Šejtan", "shaytan" to "šejtan",
                    "Sh" to "Š", "sh" to "š",
                    "Ch" to "Č", "ch" to "č",
                    "J" to "Dž", "j" to "dž",
                    "Kh" to "H", "kh" to "h",
                    "Gh" to "G", "gh" to "g",
                    "Th" to "S", "th" to "s",
                    "Dh" to "Z", "dh" to "z",
                    "Y" to "J", "y" to "j",
                    "W" to "V", "w" to "v",
                    "ay" to "ej", "aw" to "ev",
                ),
            )
            AppLanguage.POLISH -> applyReplacements(
                text,
                listOf(
                    "Sh" to "Sz", "sh" to "sz",
                    "Ch" to "Cz", "ch" to "cz",
                    "Kh" to "Ch", "kh" to "ch",
                    "J" to "Dż", "j" to "dż",
                    "Th" to "S", "th" to "s",
                    "Dh" to "Z", "dh" to "z",
                    "Y" to "J", "y" to "j",
                    "W" to "Ł", "w" to "ł",
                ),
            )
            AppLanguage.GERMAN -> applyReplacements(
                text,
                listOf(
                    "Sh" to "Sch", "sh" to "sch",
                    "Ch" to "Tsch", "ch" to "tsch",
                    "J" to "Dsch", "j" to "dsch",
                    "Kh" to "Ch", "kh" to "ch",
                    "Y" to "J", "y" to "j",
                    "Th" to "Th", "th" to "th",
                ),
            )
            AppLanguage.FRENCH -> applyReplacements(
                text,
                listOf(
                    "Sh" to "Ch", "sh" to "ch",
                    "J" to "Dj", "j" to "dj",
                    "oo" to "ou", "Oo" to "Ou",
                    "ou" to "ou", "Ou" to "Ou",
                    "u" to "ou", "U" to "Ou",
                ),
            )
            AppLanguage.SPANISH -> applyReplacements(
                text,
                listOf(
                    "Kh" to "J", "kh" to "j",
                    "J" to "Y", "j" to "y",
                    "Wa" to "Ua", "wa" to "ua",
                    "Wi" to "Ui", "wi" to "ui",
                ),
            )
            AppLanguage.HAUSA -> applyReplacements(
                text,
                listOf(
                    "Kh" to "H", "kh" to "h",
                    "Gh" to "G", "gh" to "g",
                    "Th" to "S", "th" to "s",
                    "Dh" to "Z", "dh" to "z",
                ),
            )
            else -> text
        }
    }

    private fun applyReplacements(input: String, rules: List<Pair<String, String>>): String {
        val out = StringBuilder()
        var i = 0
        while (i < input.length) {
            var matched = false
            for ((src, dst) in rules) {
                if (input.startsWith(src, i)) {
                    out.append(dst)
                    i += src.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                out.append(input[i])
                i++
            }
        }
        return out.toString()
    }

    private val CYRILLIC_DIGRAPHS: List<Pair<String, String>> = listOf(
        "Allahumma" to "Аллахумма",
        "allahumma" to "аллахумма",
        "Subhanallah" to "Субханаллах",
        "subhanallah" to "субханаллах",
        "Alhamdulillah" to "Альхамдулиллях",
        "alhamdulillah" to "альхамдулиллях",
        "Astaghfirullah" to "Астагфируллах",
        "astaghfirullah" to "астагфируллах",
        "Bismillah" to "Бисмиллях",
        "bismillah" to "бисмиллях",
        "illallah" to "илляллах",
        "Allah" to "Аллах",
        "allah" to "аллах",
        "shaytan" to "шайтан",
        "Shaytan" to "Шайтан",
        "sh" to "ш", "Sh" to "Ш",
        "kh" to "х", "Kh" to "Х",
        "gh" to "г", "Gh" to "Г",
        "th" to "с", "Th" to "С",
        "dh" to "з", "Dh" to "З",
        "ch" to "ч", "Ch" to "Ч",
        "ya" to "я", "Ya" to "Я",
        "yu" to "ю", "Yu" to "Ю",
        "yi" to "йи", "Yi" to "Йи",
        "yo" to "ё", "Yo" to "Ё",
        "la" to "ля", "La" to "Ля",
        "li" to "ли", "Li" to "Ли",
        "lu" to "лю", "Lu" to "Лю",
        "aa" to "а", "Aa" to "А",
        "ii" to "и", "Ii" to "И",
        "ee" to "и", "Ee" to "И",
        "uu" to "у", "Uu" to "У",
        "oo" to "у", "Oo" to "У",
        "a" to "а", "A" to "А",
        "b" to "б", "B" to "Б",
        "c" to "к", "C" to "К",
        "d" to "д", "D" to "Д",
        "e" to "э", "E" to "Э",
        "f" to "ф", "F" to "Ф",
        "g" to "г", "G" to "Г",
        "h" to "х", "H" to "Х",
        "i" to "и", "I" to "И",
        "j" to "дж", "J" to "Дж",
        "k" to "к", "K" to "К",
        "l" to "ль", "L" to "Ль",
        "m" to "м", "M" to "М",
        "n" to "н", "N" to "Н",
        "o" to "о", "O" to "О",
        "p" to "п", "P" to "П",
        "q" to "к", "Q" to "К",
        "r" to "р", "R" to "Р",
        "s" to "с", "S" to "С",
        "t" to "т", "T" to "Т",
        "u" to "у", "U" to "У",
        "v" to "в", "V" to "В",
        "w" to "в", "W" to "В",
        "x" to "кс", "X" to "Кс",
        "y" to "й", "Y" to "Й",
        "z" to "з", "Z" to "З",
    )

    private fun toCyrillic(text: String): String {
        val raw = applyReplacements(text, CYRILLIC_DIGRAPHS)
        // Clean double soft signs and soft signs before vowels
        return raw
            .replace("льа", "ла")
            .replace("льу", "лу")
            .replace("льи", "ли")
            .replace("льэ", "лэ")
            .replace("льо", "ло")
            .replace("льля", "лла")
            .replace("льл", "лл")
            .replace("'", "")
            .replace("’", "")
            .replace("‘", "")
            .replace("ʿ", "")
    }

    private val BENGALI_WORDS: Map<String, String> = mapOf(
        "allahumma" to "আল্লাহুম্মা",
        "subhanallah" to "সুবহানাল্লাহ",
        "subhanallahi" to "সুবহানাল্লাহি",
        "alhamdulillah" to "আলহামদুলিল্লাহ",
        "alhamdulillahi" to "আলহামদুলিল্লাহি",
        "astaghfirullah" to "আস্তাগফিরুল্লাহ",
        "bismillah" to "বিসমিল্লাহ",
        "bismillahi" to "বিসমিল্লাহি",
        "allahu" to "আল্লাহু",
        "allah" to "আল্লাহ",
        "akbar" to "আকবার",
        "illallah" to "ইল্লাল্লাহ",
        "la" to "লা",
        "ilaha" to "ইলাহা",
        "illa" to "ইল্লা",
        "wa" to "ওয়া",
        "wal" to "ওয়াল",
        "rabbi" to "রাব্বি",
        "rabbana" to "রাব্বানা",
        "inna" to "ইন্না",
        "inni" to "ইন্নি",
        "bika" to "বিকা",
        "min" to "মিন",
        "mina" to "মিনা",
        "fi" to "ফি",
        "li" to "লি",
        "laka" to "লাকা",
        "lahu" to "লাহু",
        "huwa" to "হুয়া",
        "anta" to "আনতা",
        "ala" to "আলা",
        "kulli" to "কুল্লি",
        "qadir" to "কাদির",
        "azim" to "আজিম",
        "karim" to "কারিম",
        "rahim" to "রাহিম",
        "rahman" to "রাহমান",
        "muhammad" to "মুহাম্মাদ",
        "salawat" to "সালাওয়াত",
    )

    private fun toBengali(text: String): String {
        val tokenRegex = Regex("[A-Za-z'’‘ʿ]+|[^A-Za-z'’‘ʿ]+")
        return tokenRegex.findAll(text).joinToString("") { match ->
            val tok = match.value
            if (tok.first().isLetter()) {
                val clean = tok.replace(Regex("['’‘ʿ]"), "").lowercase()
                BENGALI_WORDS[clean] ?: latinWordToBengali(clean)
            } else {
                tok
            }
        }
    }

    private fun latinWordToBengali(word: String): String {
        val out = StringBuilder()
        var i = 0
        var afterConsonant = false
        while (i < word.length) {
            val rem = word.substring(i)
            val consPair = when {
                rem.startsWith("sh") -> "শ" to 2
                rem.startsWith("kh") -> "খ" to 2
                rem.startsWith("gh") -> "গ" to 2
                rem.startsWith("th") -> "স" to 2
                rem.startsWith("dh") -> "য" to 2
                rem.startsWith("ch") -> "চ" to 2
                rem.startsWith("ph") -> "ফ" to 2
                rem.startsWith("bh") -> "ভ" to 2
                else -> when (word[i]) {
                    'b' -> "ব" to 1
                    'c' -> "ক" to 1
                    'd' -> "দ" to 1
                    'f' -> "ফ" to 1
                    'g' -> "গ" to 1
                    'h' -> "হ" to 1
                    'j' -> "জ" to 1
                    'k' -> "ক" to 1
                    'l' -> "ল" to 1
                    'm' -> "ম" to 1
                    'n' -> "ন" to 1
                    'p' -> "প" to 1
                    'q' -> "ক" to 1
                    'r' -> "র" to 1
                    's' -> "স" to 1
                    't' -> "ত" to 1
                    'v', 'w' -> "ওয়" to 1
                    'x' -> "ক্স" to 1
                    'y' -> "য়" to 1
                    'z' -> "জ" to 1
                    else -> null
                }
            }
            if (consPair != null) {
                if (afterConsonant) {
                    out.append('্')
                }
                out.append(consPair.first)
                i += consPair.second
                afterConsonant = true
                continue
            }
            val vowelPair = when {
                rem.startsWith("aa") -> ("া" to "আ") to 2
                rem.startsWith("ii") || rem.startsWith("ee") -> ("ী" to "ঈ") to 2
                rem.startsWith("uu") || rem.startsWith("oo") -> ("ূ" to "ঊ") to 2
                rem.startsWith("ay") || rem.startsWith("ai") -> ("ৈ" to "ঐ") to 2
                rem.startsWith("aw") || rem.startsWith("au") -> ("ৌ" to "ঔ") to 2
                else -> when (word[i]) {
                    'a' -> ("" to "আ") to 1
                    'i' -> ("ি" to "ই") to 1
                    'u' -> ("ু" to "উ") to 1
                    'e' -> ("ে" to "এ") to 1
                    'o' -> ("ো" to "ও") to 1
                    else -> null
                }
            }
            if (vowelPair != null) {
                val (matra, indep) = vowelPair.first
                out.append(if (afterConsonant) matra else indep)
                i += vowelPair.second
                afterConsonant = false
                continue
            }
            out.append(word[i])
            i++
            afterConsonant = false
        }
        return out.toString()
    }

    private val COMMON_AR_TO_LATIN: Map<String, String> = mapOf(
        "الله" to "Allah",
        "بسم" to "bismi",
        "الحمد" to "al-hamdu",
        "والحمد" to "wal-hamdu",
        "لله" to "lillah",
        "سبحان" to "subhana",
        "سبحانك" to "subhanaka",
        "اللهم" to "Allahumma",
        "اكبر" to "akbar",
        "لا" to "la",
        "اله" to "ilaha",
        "الا" to "illa",
        "انت" to "Anta",
        "اني" to "inni",
        "انا" to "inna",
        "اعوذ" to "a'udhu",
        "بك" to "bika",
        "من" to "min",
        "في" to "fi",
        "علي" to "'ala",
        "الي" to "ila",
        "رب" to "Rabbi",
        "ربنا" to "Rabbana",
        "اغفر" to "ighfir",
        "لي" to "li",
        "لنا" to "lana",
        "وارحمني" to "warhamni",
        "واهدني" to "wahdini",
        "وما" to "wa ma",
        "ولا" to "wa la",
        "و" to "wa",
        "كل" to "kulli",
        "شيء" to "shay'in",
        "قدير" to "qadir",
        "الرحمن" to "ar-Rahman",
        "الرحيم" to "ar-Rahim",
        "العظيم" to "al-'Azim",
        "الكريم" to "al-Karim",
        "العلي" to "al-'Ali",
        "الغفور" to "al-Ghafur",
        "التواب" to "at-Tawwab",
        "وحده" to "wahdahu",
        "شريك" to "sharika",
        "له" to "lahu",
        "الملك" to "al-mulku",
        "وهو" to "wa Huwa",
        "السموات" to "as-samawat",
        "السماوات" to "as-samawat",
        "والارض" to "wal-ard",
        "الارض" to "al-ard",
        "الشيطان" to "ash-shaytan",
        "الرجيم" to "ar-rajim",
        "خير" to "khayr",
        "شر" to "sharr",
        "محمد" to "Muhammad",
        "ابراهيم" to "Ibrahim",
    )
}
