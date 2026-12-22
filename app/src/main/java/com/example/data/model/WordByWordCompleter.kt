package com.example.data.model

import com.example.data.translations.TransliterationLocalizer

/**
 * Ensures word-by-word mode never drops any Arabic word from a built-in dhikr.
 *
 * Keeps all curated [WordMeaning] entries from the item itself in exact order,
 * fills any skipped Arabic spans using curated glosses from the app's existing
 * 267-dhikr vocabulary (already translated across all 13 non-English WBW files),
 * and emits any remaining unmatched Arabic word with accurate phonetic transliteration.
 */
object WordByWordCompleter {

    private data class Token(val raw: String, val norm: String)

    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val punctRegex = Regex("[،؛؟.,!\"()﴿﴾«»\\-–—\\[\\]:/۝]")

    private val globalGlossary: Map<String, WordMeaning> by lazy {
        val out = LinkedHashMap<String, WordMeaning>()
        for (item in BuiltInDhikrs.all) {
            for (wm in item.wordByWord) {
                if (wm.isSectionBreak || wm.arabic.isBlank()) continue
                val key = normalizePhrase(wm.arabic)
                if (key.isNotBlank() && key !in out && wm.meaning.isNotBlank()) {
                    out[key] = wm
                }
            }
        }
        out
    }

    fun normalizePhrase(s: String): String =
        s.replace(diacriticsRegex, "")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ٱ", "ا")
            .replace("ى", "ي")
            .replace("ة", "ه")
            .replace("ؤ", "و")
            .replace("ئ", "ي")
            .replace(punctRegex, " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun tokenize(arabic: String): List<Token> {
        if (arabic.isBlank()) return emptyList()
        return arabic.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .map { raw -> Token(raw = raw, norm = normalizePhrase(raw)) }
            .filter { it.norm.isNotBlank() }
    }

    /**
     * Returns a complete [WordMeaning] list covering 100% of [item.arabic]'s tokens.
     * If [item.wordByWord] already covers every token in order, returns it unchanged.
     */
    fun complete(item: DhikrItem): List<WordMeaning> {
        if (item.arabic.isBlank()) return item.wordByWord
        val arabicNormAll = tokenize(item.arabic).map { it.norm }
        if (arabicNormAll.isEmpty()) return item.wordByWord

        val existingNonBreaks = item.wordByWord.filterNot { it.isSectionBreak }
        val existingNormAll = existingNonBreaks.flatMap { tokenize(it.arabic).map { t -> t.norm } }
        if (existingNormAll == arabicNormAll) {
            return item.wordByWord
        }

        // Preserve paragraph breaks when present in item.arabic
        val paragraphs = item.arabic.split("\n\n").filter { it.isNotBlank() }
        val curated = existingNonBreaks.map { wm ->
            wm to tokenize(wm.arabic).map { it.norm }
        }
        var curatedIdx = 0
        val result = mutableListOf<WordMeaning>()

        paragraphs.forEachIndexed { pIdx, paragraph ->
            if (pIdx > 0) {
                result += WordMeaning("", "", "", isSectionBreak = true)
            }
            val tokens = tokenize(paragraph)
            var i = 0
            while (i < tokens.size) {
                // 1. Check if the item's next curated WordMeaning matches here (allow looking ahead
                //    only if we haven't skipped too far, to preserve exact ordering).
                var matchedCuratedIndex = -1
                val lookAheadEnd = minOf(curated.size, curatedIdx + 1)
                for (c in curatedIdx until lookAheadEnd) {
                    val cNorms = curated[c].second
                    if (cNorms.isNotEmpty() && matchesAt(tokens, i, cNorms)) {
                        matchedCuratedIndex = c
                        break
                    }
                }
                if (matchedCuratedIndex != -1) {
                    val (wm, cNorms) = curated[matchedCuratedIndex]
                    result += wm
                    i += cNorms.size
                    curatedIdx = matchedCuratedIndex + 1
                    continue
                }

                // If curated[curatedIdx] appears later in this paragraph, don't advance past it;
                // fill the gap using global glossary / auto transliteration so order stays intact.
                val nextCuratedNorms = curated.getOrNull(curatedIdx)?.second
                val maxGapLen = if (nextCuratedNorms != null && nextCuratedNorms.isNotEmpty()) {
                    val nextPos = findSublist(tokens, i + 1, nextCuratedNorms)
                    if (nextPos != -1) nextPos - i else tokens.size - i
                } else {
                    tokens.size - i
                }

                // 2. Try matching longest curated phrase (4 down to 1 tokens) from the global glossary
                //    without crossing over the item's next curated entry.
                var glossaryHit: Pair<WordMeaning, Int>? = null
                val maxSpan = minOf(4, maxGapLen)
                for (span in maxSpan downTo 1) {
                    val phraseKey = tokens.subList(i, i + span).joinToString(" ") { it.norm }
                    val hit = globalGlossary[phraseKey]
                    if (hit != null) {
                        val arabicSlice = tokens.subList(i, i + span).joinToString(" ") { it.raw }
                        glossaryHit = hit.copy(arabic = arabicSlice) to span
                        break
                    }
                }
                if (glossaryHit != null) {
                    result += glossaryHit.first
                    i += glossaryHit.second
                    continue
                }

                // 3. Fallback: emit the exact Arabic word with generated phonetic transliteration
                //    so zero Arabic words are ever missing in word-by-word mode.
                val tok = tokens[i]
                result += WordMeaning(
                    arabic = tok.raw,
                    transliteration = TransliterationLocalizer.arabicToLatin(tok.raw),
                    meaning = "",
                )
                i++
            }
        }
        return result
    }

    private fun matchesAt(tokens: List<Token>, start: Int, pattern: List<String>): Boolean {
        if (start + pattern.size > tokens.size) return false
        for (k in pattern.indices) {
            if (tokens[start + k].norm != pattern[k]) return false
        }
        return true
    }

    private fun findSublist(tokens: List<Token>, fromIndex: Int, pattern: List<String>): Int {
        if (pattern.isEmpty()) return -1
        for (idx in fromIndex..(tokens.size - pattern.size)) {
            if (matchesAt(tokens, idx, pattern)) return idx
        }
        return -1
    }
}
