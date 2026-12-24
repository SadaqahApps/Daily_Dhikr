package com.example.data.search

import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInBedtime
import com.example.data.model.BuiltInEvening
import com.example.data.model.BuiltInHisnul
import com.example.data.model.BuiltInMorning
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.HisnulCategory
import com.example.data.translations.DhikrTranslations
import java.text.Normalizer
import java.util.Locale

enum class SearchCategoryKind(val rankOrder: Int) {
    MORNING(0),
    EVENING(1),
    BEDTIME(2),
    AFTER_SALAH(3),
    HISNUL(4),
    CUSTOM(5),
}

data class AdhkarSearchQuery(
    val rawQuery: String,
    val phrases: List<String>,
    val terms: List<String>,
    val ignoredStopWords: List<String>,
) {
    val hasSearchableContent: Boolean get() = phrases.isNotEmpty() || terms.isNotEmpty()
    val hasOnlyStopWords: Boolean get() = rawQuery.isNotBlank() && !hasSearchableContent
}

data class AdhkarSearchResult(
    val item: DhikrItem,
    val categoryKind: SearchCategoryKind,
    val hisnulCategory: HisnulCategory? = null,
    val score: Int,
    val matchedLanguage: AppLanguage? = null,
    val matchedSnippet: String? = null,
    val matchedHighlights: List<String> = emptyList(),
) {
    val stableKey: String get() = "${categoryKind.name}:${hisnulCategory?.id.orEmpty()}:${item.id}"

    fun localizedCategoryLabel(displayLanguage: AppLanguage): String = when (categoryKind) {
        SearchCategoryKind.MORNING -> DhikrTranslations.ui("cat_morning", displayLanguage, DhikrCategory.MORNING.displayTitle)
        SearchCategoryKind.EVENING -> DhikrTranslations.ui("cat_evening", displayLanguage, DhikrCategory.EVENING.displayTitle)
        SearchCategoryKind.BEDTIME -> DhikrTranslations.ui("cat_bedtime", displayLanguage, DhikrCategory.BEDTIME.displayTitle)
        SearchCategoryKind.AFTER_SALAH -> DhikrTranslations.ui("cat_after_salah", displayLanguage, DhikrCategory.AFTER_SALAH.displayTitle)
        SearchCategoryKind.HISNUL -> {
            val hc = hisnulCategory
            if (hc != null) DhikrTranslations.ui(hc.titleKey, displayLanguage, hc.defaultTitle)
            else DhikrTranslations.ui("more_adhkar_title", displayLanguage, "More Adhkar")
        }
        SearchCategoryKind.CUSTOM -> DhikrTranslations.ui("cat_custom", displayLanguage, DhikrCategory.CUSTOM.displayTitle)
    }
}

private class IndexedField(
    val language: AppLanguage?,
    val rawText: String,
    val normalizedTokens: List<String>,
    val tokenSet: Set<String>,
    val paddedPhraseText: String,
)

private class IndexedEntry(
    val item: DhikrItem,
    val categoryKind: SearchCategoryKind,
    val hisnulCategory: HisnulCategory?,
    val titleFields: List<IndexedField>,
    val topicFields: List<IndexedField>,
    val translationFields: List<IndexedField>,
    val arabicField: IndexedField,
    val transliterationField: IndexedField,
    val benefitsFields: List<IndexedField>,
    val referenceField: IndexedField,
)

object AdhkarSearchEngine {

    private val LATIN_DIACRITICS_REGEX = Regex("[\\u0300-\\u036F]+")
    private val ARABIC_MARKS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val QUOTED_PHRASE_REGEX = Regex("[\"“”«»„‟]([^\"“”«»„‟]+)[\"“”«»„‟]")
    private val TOKEN_SPLIT_REGEX = Regex("[^\\p{L}\\p{N}\\p{M}]+")

    // Common stop words across English and the app's other supported languages.
    // Excluded as standalone unquoted search terms so queries like "a", "the", "of", "if"
    // never produce noisy matches (they ARE preserved inside quoted "exact phrases").
    private val STOP_WORDS: Set<String> = setOf(
        // English
        "a", "an", "the", "and", "or", "but", "if", "nor", "so", "yet",
        "of", "in", "on", "at", "to", "for", "with", "by", "from", "as",
        "into", "onto", "upon", "over", "under", "about", "after", "before",
        "between", "through", "during", "without", "within", "against", "among",
        "is", "am", "are", "was", "were", "be", "been", "being",
        "do", "does", "did", "done", "has", "have", "had",
        "will", "would", "shall", "should", "can", "could", "may", "might", "must",
        "it", "its", "this", "that", "these", "those",
        "i", "me", "my", "mine", "we", "us", "our", "ours",
        "you", "your", "yours", "he", "him", "his", "she", "her", "hers",
        "they", "them", "their", "theirs",
        "who", "whom", "whose", "which", "what", "when", "where", "why", "how",
        "no", "not", "only", "just", "also", "very", "too", "than", "then",
        "up", "out", "off", "all", "any", "some", "such", "both", "each", "own",
        // French
        "le", "la", "les", "un", "une", "des", "du", "de", "et", "ou", "si", "en",
        "dans", "sur", "pour", "par", "avec", "sans", "ce", "cet", "cette", "ces",
        "est", "sont", "ne", "pas", "que", "qui", "au", "aux", "se", "sa", "son",
        // Spanish
        "el", "la", "los", "las", "un", "una", "unos", "unas", "y", "o", "si",
        "de", "del", "en", "por", "para", "con", "sin", "sobre", "entre", "es",
        "son", "no", "que", "se", "su", "sus", "al", "lo", "mi", "tu",
        // German
        "der", "die", "das", "ein", "eine", "einen", "einem", "einer", "und",
        "oder", "aber", "wenn", "als", "in", "im", "auf", "zu", "zum", "zur",
        "von", "vom", "mit", "bei", "aus", "fur", "ist", "sind", "nicht", "ich",
        // Polish / Bosnian / Russian (transliterated/native)
        "i", "w", "z", "na", "do", "od", "po", "za", "ze", "o", "lub", "czy", "nie",
        "jest", "sa", "si", "da", "je", "su", "ili", "kao", "od", "u", "и", "в",
        "на", "с", "к", "по", "о", "от", "за", "из", "не", "но", "или", "что", "как", "это",
        // Turkish
        "ve", "veya", "ile", "icin", "gibi", "bir", "bu", "su", "de", "da", "ki", "mi",
        // Arabic / Urdu / Farsi / Pashto
        "في", "من", "الي", "على", "عن", "مع", "او", "و", "ان", "لا", "ما", "هو", "هي",
        "هذا", "هذه", "التي", "الذي", "كان", "قد", "لم", "لن", "بل", "ثم", "يا",
        "کا", "کی", "کے", "میں", "سے", "کو", "پر", "اور", "یا", "ہے", "ہیں", "تھا", "نہیں", "بھی", "یہ", "وہ",
        "از", "در", "به", "با", "که", "را", "این", "ان", "است", "نیست", "یا", "و",
        "د", "په", "ته", "له", "او", "يا", "چې", "دا", "هغه", "ده", "دي",
        // Somali / Hausa
        "iyo", "oo", "ku", "ka", "la", "ee", "ah", "uu", "ay", "da", "wa", "na", "ba",
    )

    @Volatile
    private var cachedBuiltInEntries: List<IndexedEntry>? = null
    private val cacheLock = Any()

    fun warmUpIndex() {
        ensureBuiltInIndex()
    }

    fun clearCacheForTests() {
        synchronized(cacheLock) {
            cachedBuiltInEntries = null
        }
    }

    /** Normalizes Arabic/Latin/Unicode text for reliable whole-word and phrase matching. */
    fun normalizeText(input: String): String {
        if (input.isBlank()) return ""
        val pre = input
            .replace(ARABIC_MARKS_REGEX, "")
            .replace('\u0623', '\u0627') // أ -> ا
            .replace('\u0625', '\u0627') // إ -> ا
            .replace('\u0622', '\u0627') // آ -> ا
            .replace('\u0671', '\u0627') // ٱ -> ا
            .replace('\u0629', '\u0647') // ة -> ه
            .replace('\u0649', '\u064A') // ى -> ي
            .replace('\u0624', '\u0648') // ؤ -> و
            .replace('\u0626', '\u064A') // ئ -> ي
            .replace('’', ' ')
            .replace('\'', ' ')
        val decomposed = Normalizer.normalize(pre, Normalizer.Form.NFD)
        return LATIN_DIACRITICS_REGEX.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    fun tokenize(input: String): List<String> {
        val norm = normalizeText(input)
        if (norm.isEmpty()) return emptyList()
        return TOKEN_SPLIT_REGEX.split(norm).filter { it.isNotEmpty() }
    }

    /** Parses raw input into exact quoted phrases and meaningful unquoted whole-word terms. */
    fun parseQuery(rawQuery: String): AdhkarSearchQuery {
        val phrases = ArrayList<String>()
        val remainderBuilder = StringBuilder()
        var lastEnd = 0
        for (match in QUOTED_PHRASE_REGEX.findAll(rawQuery)) {
            remainderBuilder.append(rawQuery, lastEnd, match.range.first).append(' ')
            val phraseTokens = tokenize(match.groupValues[1])
            if (phraseTokens.isNotEmpty()) {
                phrases.add(phraseTokens.joinToString(" "))
            }
            lastEnd = match.range.last + 1
        }
        remainderBuilder.append(rawQuery, lastEnd, rawQuery.length)

        val terms = ArrayList<String>()
        val ignored = ArrayList<String>()
        for (tok in tokenize(remainderBuilder.toString())) {
            if (tok in STOP_WORDS) {
                if (tok !in ignored) ignored.add(tok)
            } else {
                if (tok !in terms) terms.add(tok)
            }
        }
        return AdhkarSearchQuery(
            rawQuery = rawQuery.trim(),
            phrases = phrases.distinct(),
            terms = terms,
            ignoredStopWords = ignored,
        )
    }

    fun search(
        rawQuery: String,
        preferredLanguage: AppLanguage,
        customDhikrs: List<DhikrItem> = emptyList(),
        customDhikrPeriodMap: Map<String, String> = emptyMap(),
    ): List<AdhkarSearchResult> {
        val parsed = parseQuery(rawQuery)
        if (!parsed.hasSearchableContent) return emptyList()

        val builtInEntries = ensureBuiltInIndex()
        val customEntries = if (customDhikrs.isEmpty()) {
            emptyList()
        } else {
            customDhikrs.map { buildCustomEntry(it, customDhikrPeriodMap) }
        }

        val fullNormalizedUnquoted = if (parsed.terms.size >= 2) {
            parsed.terms.joinToString(" ")
        } else {
            null
        }

        val results = ArrayList<AdhkarSearchResult>()
        val allEntries = builtInEntries + customEntries
        for (entry in allEntries) {
            val evaluated = scoreEntry(entry, parsed, fullNormalizedUnquoted, preferredLanguage)
            if (evaluated != null) {
                results.add(evaluated)
            }
        }

        return results.sortedWith(
            compareByDescending<AdhkarSearchResult> { it.score }
                .thenBy { it.item.title.length }
                .thenBy { it.categoryKind.rankOrder }
                .thenBy { it.item.orderIndex },
        )
    }

    private fun ensureBuiltInIndex(): List<IndexedEntry> {
        cachedBuiltInEntries?.let { return it }
        synchronized(cacheLock) {
            cachedBuiltInEntries?.let { return it }
            DhikrTranslations.preloadAllLanguagePacks()
            val built = ArrayList<IndexedEntry>(400)

            val morningTopics = buildCategoryTopics("cat_morning", DhikrCategory.MORNING.displayTitle, listOf("morning", "fajr", "sunrise", "dawn"))
            val eveningTopics = buildCategoryTopics("cat_evening", DhikrCategory.EVENING.displayTitle, listOf("evening", "asr", "maghrib", "dusk"))
            val bedtimeTopics = buildCategoryTopics("cat_bedtime", DhikrCategory.BEDTIME.displayTitle, listOf("bedtime", "sleep", "night", "before sleep"))
            val salahTopics = buildCategoryTopics("cat_after_salah", DhikrCategory.AFTER_SALAH.displayTitle, listOf("after salah", "after prayer", "salah", "prayer", "fajr", "dhuhr", "asr", "maghrib", "isha"))

            for (item in BuiltInMorning.items) {
                built.add(buildBuiltInEntry(item, SearchCategoryKind.MORNING, null, morningTopics))
            }
            for (item in BuiltInEvening.items) {
                built.add(buildBuiltInEntry(item, SearchCategoryKind.EVENING, null, eveningTopics))
            }
            for (item in BuiltInBedtime.items) {
                built.add(buildBuiltInEntry(item, SearchCategoryKind.BEDTIME, null, bedtimeTopics))
            }
            for (item in BuiltInAfterSalah.items) {
                built.add(buildBuiltInEntry(item, SearchCategoryKind.AFTER_SALAH, null, salahTopics))
            }
            for (hc in HisnulCategory.entries) {
                if (hc == HisnulCategory.SALAH_DUAS) continue
                val topics = buildCategoryTopics(hc.titleKey, hc.defaultTitle, listOf("hisnul muslim", "more adhkar"))
                for (item in BuiltInHisnul.byCategory(hc)) {
                    built.add(buildBuiltInEntry(item, SearchCategoryKind.HISNUL, hc, topics))
                }
            }

            cachedBuiltInEntries = built
            return built
        }
    }

    private fun buildCategoryTopics(
        uiKey: String,
        englishTitle: String,
        extraSynonyms: List<String> = emptyList(),
    ): List<IndexedField> {
        val localized = DhikrTranslations.allLocalizedUiStrings(uiKey, englishTitle)
        val out = ArrayList<IndexedField>(localized.size + extraSynonyms.size)
        for ((lang, label) in localized) {
            out.add(createField(lang, label))
        }
        for (syn in extraSynonyms) {
            out.add(createField(AppLanguage.ENGLISH, syn))
        }
        return out
    }

    private fun buildBuiltInEntry(
        item: DhikrItem,
        kind: SearchCategoryKind,
        hisnulCategory: HisnulCategory?,
        topicFields: List<IndexedField>,
    ): IndexedEntry {
        val titleFields = ArrayList<IndexedField>(16)
        val translationFields = ArrayList<IndexedField>(16)
        val benefitsFields = ArrayList<IndexedField>(16)

        titleFields.add(createField(AppLanguage.ENGLISH, item.title))
        translationFields.add(createField(AppLanguage.ENGLISH, item.translation))
        if (item.benefits.isNotBlank()) {
            benefitsFields.add(createField(AppLanguage.ENGLISH, item.benefits))
        }

        for (loc in DhikrTranslations.allLocalizedTextsFor(item.id)) {
            if (loc.title.isNotBlank()) titleFields.add(createField(loc.language, loc.title))
            if (loc.translation.isNotBlank()) translationFields.add(createField(loc.language, loc.translation))
            if (loc.benefits.isNotBlank()) benefitsFields.add(createField(loc.language, loc.benefits))
        }

        return IndexedEntry(
            item = item,
            categoryKind = kind,
            hisnulCategory = hisnulCategory,
            titleFields = titleFields,
            topicFields = topicFields,
            translationFields = translationFields,
            arabicField = createField(AppLanguage.ARABIC, item.arabic),
            transliterationField = createField(null, item.transliteration),
            benefitsFields = benefitsFields,
            referenceField = createField(AppLanguage.ENGLISH, item.reference),
        )
    }

    private fun buildCustomEntry(
        item: DhikrItem,
        customDhikrPeriodMap: Map<String, String>,
    ): IndexedEntry {
        val assignedCat = customDhikrPeriodMap[item.id]
            ?.let { id -> DhikrCategory.entries.firstOrNull { it.id == id } }
        val kind = when (assignedCat) {
            DhikrCategory.MORNING -> SearchCategoryKind.MORNING
            DhikrCategory.EVENING -> SearchCategoryKind.EVENING
            DhikrCategory.BEDTIME -> SearchCategoryKind.BEDTIME
            else -> SearchCategoryKind.CUSTOM
        }
        val topics = buildCategoryTopics(
            uiKey = when (kind) {
                SearchCategoryKind.MORNING -> "cat_morning"
                SearchCategoryKind.EVENING -> "cat_evening"
                SearchCategoryKind.BEDTIME -> "cat_bedtime"
                else -> "cat_custom"
            },
            englishTitle = assignedCat?.displayTitle ?: "Custom Dhikr",
            extraSynonyms = listOf("custom", "personal", "my dua"),
        )
        return IndexedEntry(
            item = item,
            categoryKind = kind,
            hisnulCategory = null,
            titleFields = listOf(createField(null, item.title)),
            topicFields = topics,
            translationFields = listOf(createField(null, item.translation)),
            arabicField = createField(AppLanguage.ARABIC, item.arabic),
            transliterationField = createField(null, item.transliteration),
            benefitsFields = if (item.benefits.isNotBlank()) listOf(createField(null, item.benefits)) else emptyList(),
            referenceField = createField(null, item.reference),
        )
    }

    private fun createField(language: AppLanguage?, rawText: String): IndexedField {
        val tokens = tokenize(rawText)
        val expandedSet = HashSet<String>(tokens.size * 2)
        for (t in tokens) {
            expandedSet.add(t)
            // For Arabic words starting with definite article "ال", also index the bare stem
            // (still strictly whole-word boundary matching, never arbitrary substrings!).
            if (t.length > 4 && t.startsWith("ال")) {
                expandedSet.add(t.substring(2))
            }
        }
        val padded = if (tokens.isEmpty()) "" else " ${tokens.joinToString(" ")} "
        return IndexedField(
            language = language,
            rawText = rawText,
            normalizedTokens = tokens,
            tokenSet = expandedSet,
            paddedPhraseText = padded,
        )
    }

    private fun fieldMatchesWord(field: IndexedField, word: String): Boolean {
        if (field.tokenSet.contains(word)) return true
        // Symmetric Arabic definite article check ("الرحمة" vs "رحمة")
        if (word.length > 4 && word.startsWith("ال") && field.tokenSet.contains(word.substring(2))) return true
        return false
    }

    private fun fieldMatchesPhrase(field: IndexedField, phrase: String): Boolean {
        if (field.paddedPhraseText.isEmpty()) return false
        return field.paddedPhraseText.contains(" $phrase ")
    }

    private fun scoreEntry(
        entry: IndexedEntry,
        query: AdhkarSearchQuery,
        fullNormalizedUnquoted: String?,
        preferredLanguage: AppLanguage,
    ): AdhkarSearchResult? {
        var score = 0
        var bestLanguage: AppLanguage? = null
        var bestSnippet: String? = null
        var bestSnippetPriority = -1
        val highlights = LinkedHashSet<String>()

        fun considerSnippet(priority: Int, language: AppLanguage?, raw: String) {
            if (raw.isBlank()) return
            val adjustedPriority = priority + if (language == preferredLanguage) 15 else 0
            if (adjustedPriority > bestSnippetPriority) {
                bestSnippetPriority = adjustedPriority
                bestLanguage = language
                bestSnippet = raw
            }
        }

        // 1. All quoted phrases MUST match somewhere as an exact whole-word sequence
        for (phrase in query.phrases) {
            var matchedThisPhrase = false
            for (f in entry.titleFields) {
                if (fieldMatchesPhrase(f, phrase)) {
                    score += 1200 + if (f.language == preferredLanguage) 45 else 0
                    considerSnippet(100, f.language, f.rawText)
                    matchedThisPhrase = true
                    break
                }
            }
            for (f in entry.topicFields) {
                if (fieldMatchesPhrase(f, phrase)) {
                    score += 950 + if (f.language == preferredLanguage) 35 else 0
                    considerSnippet(90, f.language, f.rawText)
                    matchedThisPhrase = true
                    break
                }
            }
            if (fieldMatchesPhrase(entry.arabicField, phrase)) {
                score += 750
                considerSnippet(85, AppLanguage.ARABIC, entry.arabicField.rawText)
                matchedThisPhrase = true
            }
            for (f in entry.translationFields) {
                if (fieldMatchesPhrase(f, phrase)) {
                    score += 700 + if (f.language == preferredLanguage) 40 else 0
                    considerSnippet(80, f.language, f.rawText)
                    matchedThisPhrase = true
                    break
                }
            }
            if (fieldMatchesPhrase(entry.transliterationField, phrase)) {
                score += 550
                considerSnippet(70, null, entry.transliterationField.rawText)
                matchedThisPhrase = true
            }
            for (f in entry.benefitsFields) {
                if (fieldMatchesPhrase(f, phrase)) {
                    score += 360 + if (f.language == preferredLanguage) 25 else 0
                    considerSnippet(60, f.language, f.rawText)
                    matchedThisPhrase = true
                    break
                }
            }
            if (fieldMatchesPhrase(entry.referenceField, phrase)) {
                score += 320
                considerSnippet(55, AppLanguage.ENGLISH, entry.referenceField.rawText)
                matchedThisPhrase = true
            }
            if (!matchedThisPhrase) return null
            highlights.add(phrase)
        }

        // 2. Meaningful unquoted terms — exact whole-word matching ONLY (no partial words)
        var matchedTermsCount = 0
        var titleTermHits = 0
        var topicTermHits = 0
        for (term in query.terms) {
            var matchedTerm = false
            var termScore = 0

            val titleMatch = entry.titleFields.firstOrNull { fieldMatchesWord(it, term) && it.language == preferredLanguage }
                ?: entry.titleFields.firstOrNull { fieldMatchesWord(it, term) }
            if (titleMatch != null) {
                termScore += 200 + if (titleMatch.language == preferredLanguage) 40 else 0
                if (normalizeText(titleMatch.rawText) == term) termScore += 180
                titleTermHits++
                matchedTerm = true
                considerSnippet(75, titleMatch.language, titleMatch.rawText)
            }

            val topicMatch = entry.topicFields.firstOrNull { fieldMatchesWord(it, term) && it.language == preferredLanguage }
                ?: entry.topicFields.firstOrNull { fieldMatchesWord(it, term) }
            if (topicMatch != null) {
                termScore += 170 + if (topicMatch.language == preferredLanguage) 35 else 0
                topicTermHits++
                matchedTerm = true
                considerSnippet(65, topicMatch.language, topicMatch.rawText)
            }

            if (fieldMatchesWord(entry.arabicField, term)) {
                termScore += 135
                matchedTerm = true
                considerSnippet(62, AppLanguage.ARABIC, entry.arabicField.rawText)
            }

            val transMatch = entry.translationFields.firstOrNull { fieldMatchesWord(it, term) && it.language == preferredLanguage }
                ?: entry.translationFields.firstOrNull { fieldMatchesWord(it, term) }
            if (transMatch != null) {
                termScore += 115 + if (transMatch.language == preferredLanguage) 35 else 0
                matchedTerm = true
                considerSnippet(58, transMatch.language, transMatch.rawText)
            }

            if (fieldMatchesWord(entry.transliterationField, term)) {
                termScore += 85
                matchedTerm = true
                considerSnippet(48, null, entry.transliterationField.rawText)
            }

            val benMatch = entry.benefitsFields.firstOrNull { fieldMatchesWord(it, term) && it.language == preferredLanguage }
                ?: entry.benefitsFields.firstOrNull { fieldMatchesWord(it, term) }
            if (benMatch != null) {
                termScore += 55 + if (benMatch.language == preferredLanguage) 20 else 0
                matchedTerm = true
                considerSnippet(42, benMatch.language, benMatch.rawText)
            }

            if (fieldMatchesWord(entry.referenceField, term)) {
                termScore += 65
                matchedTerm = true
                considerSnippet(38, AppLanguage.ENGLISH, entry.referenceField.rawText)
            }

            if (matchedTerm) {
                matchedTermsCount++
                score += termScore
                highlights.add(term)
            }
        }

        // If the query had unquoted meaningful terms and NONE matched (when no phrases were specified), reject
        if (query.terms.isNotEmpty() && matchedTermsCount == 0 && query.phrases.isEmpty()) {
            return null
        }
        // If both phrases AND unquoted terms were provided, require at least the phrase (already verified)
        // and reward matching unquoted terms strongly via coverage ratio.
        if (query.terms.isNotEmpty()) {
            val ratio = matchedTermsCount.toFloat() / query.terms.size.toFloat()
            score += (ratio * 240f).toInt()
            if (matchedTermsCount == query.terms.size && query.terms.size >= 2) {
                score += 220
            }
            if (titleTermHits == query.terms.size && query.terms.isNotEmpty()) {
                score += 200
            }
            if (topicTermHits == query.terms.size && query.terms.isNotEmpty()) {
                score += 140
            }
        }

        // 3. Bonus if an unquoted multi-word query happens to match consecutively as a phrase
        if (fullNormalizedUnquoted != null) {
            when {
                entry.titleFields.any { fieldMatchesPhrase(it, fullNormalizedUnquoted) } -> score += 520
                entry.topicFields.any { fieldMatchesPhrase(it, fullNormalizedUnquoted) } -> score += 380
                fieldMatchesPhrase(entry.arabicField, fullNormalizedUnquoted) -> score += 340
                entry.translationFields.any { fieldMatchesPhrase(it, fullNormalizedUnquoted) } -> score += 300
                fieldMatchesPhrase(entry.transliterationField, fullNormalizedUnquoted) -> score += 220
                entry.benefitsFields.any { fieldMatchesPhrase(it, fullNormalizedUnquoted) } -> score += 140
            }
        }

        if (score <= 0) return null

        val compactSnippet = bestSnippet?.let { buildCompactSnippet(it, highlights.toList()) }
        return AdhkarSearchResult(
            item = entry.item,
            categoryKind = entry.categoryKind,
            hisnulCategory = entry.hisnulCategory,
            score = score,
            matchedLanguage = bestLanguage,
            matchedSnippet = compactSnippet,
            matchedHighlights = highlights.toList(),
        )
    }

    /** Extracts a focused snippet window around the first matching word/phrase. */
    private fun buildCompactSnippet(rawText: String, highlights: List<String>): String {
        val cleaned = rawText.replace(Regex("\\s+"), " ").trim()
        if (cleaned.length <= 140) return cleaned
        val words = cleaned.split(' ')
        var matchWordIdx = -1
        for (i in words.indices) {
            val normW = normalizeText(words[i]).trim()
            if (highlights.any { h -> h.split(' ').firstOrNull() == normW }) {
                matchWordIdx = i
                break
            }
        }
        if (matchWordIdx < 0) return cleaned.take(137).trimEnd() + "…"
        val start = (matchWordIdx - 7).coerceAtLeast(0)
        val end = (matchWordIdx + 12).coerceAtMost(words.size)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < words.size) "…" else ""
        return prefix + words.subList(start, end).joinToString(" ") + suffix
    }
}
