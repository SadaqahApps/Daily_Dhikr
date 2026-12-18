package com.example.data.opendua

import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem

/**
 * Verified mapping from existing app dhikr IDs to official OpenDua v2 entry/variation IDs
 * narrated by Muhammad Jumah (reciter-0001).
 *
 * Existing Arabic text, translations, hadith references, repetition counts, and ordering
 * remain untouched. Entries without an exact OpenDua match are intentionally omitted.
 */
object OpenDuaMapping {

    private val threeQulsNote = "Combined recitation of Surahs Al-Ikhlas, Al-Falaq & An-Nas"
    private val salahTasbihNote = "Combined recitation of SubhanAllah, Alhamdulillah, Allahu Akbar & Tahlil"
    private val bedtimeTasbihNote = "Combined recitation of Tasbih of Fatimah (SubhanAllah, Alhamdulillah, Allahu Akbar)"

    private val map: Map<String, OpenDuaEntryRef> = mapOf(
        // ── Morning Adhkar (chapter-000027, 22 entries) ──────────────────────
        "m_ayat_kursi" to OpenDuaEntryRef("entry-000075"),
        "m_three_quls" to OpenDuaEntryRef(
            entryId = "entry-000076",
            isCombinedRecording = true,
            combinedNote = threeQulsNote,
        ),
        "m_asbahna_mulku" to OpenDuaEntryRef("entry-000077", preferredVariationId = "morning"),
        "m_bika_asbahna" to OpenDuaEntryRef("entry-000078", preferredVariationId = "morning"),
        "m_sayyid_istighfar" to OpenDuaEntryRef("entry-000079"),
        "m_ushhiduka" to OpenDuaEntryRef("entry-000080", preferredVariationId = "morning"),
        "m_ma_asbaha_nimah" to OpenDuaEntryRef("entry-000081", preferredVariationId = "morning"),
        "m_afini" to OpenDuaEntryRef("entry-000082"),
        "m_hasbiyallah" to OpenDuaEntryRef("entry-000083"),
        "m_raditu" to OpenDuaEntryRef("entry-000087"),
        "m_ya_hayyu" to OpenDuaEntryRef("entry-000088"),
        "m_rabbil_alamin" to OpenDuaEntryRef("entry-000089", preferredVariationId = "morning"),
        "m_fitratil_islam" to OpenDuaEntryRef("entry-000090", preferredVariationId = "morning"),
        "m_adada_khalqihi" to OpenDuaEntryRef("entry-000094"),
        "m_ilman_nafian" to OpenDuaEntryRef("entry-000095"),
        "m_afwa_wal_afiyah" to OpenDuaEntryRef("entry-000084"),
        "m_bismillah_la_yadurru" to OpenDuaEntryRef("entry-000086"),
        "m_subhanallah_wabihamdihi" to OpenDuaEntryRef("entry-000091"),
        "m_la_ilaha_10" to OpenDuaEntryRef("entry-000092"),
        "m_la_ilaha_100" to OpenDuaEntryRef("entry-000093"),
        "m_istighfar_100" to OpenDuaEntryRef("entry-000096"),
        "m_salawat_10" to OpenDuaEntryRef("entry-000098"),

        // ── Evening Adhkar (chapter-000027, 21 entries) ──────────────────────
        "e_ayat_kursi" to OpenDuaEntryRef("entry-000075"),
        "e_three_quls" to OpenDuaEntryRef(
            entryId = "entry-000076",
            isCombinedRecording = true,
            combinedNote = threeQulsNote,
        ),
        "e_amsayna_mulku" to OpenDuaEntryRef("entry-000077", preferredVariationId = "evening"),
        "e_bika_amsayna" to OpenDuaEntryRef("entry-000078", preferredVariationId = "evening"),
        "e_sayyid_istighfar" to OpenDuaEntryRef("entry-000079"),
        "e_ushhiduka" to OpenDuaEntryRef("entry-000080", preferredVariationId = "evening"),
        "e_ma_amsa_nimah" to OpenDuaEntryRef("entry-000081", preferredVariationId = "evening"),
        "e_afini" to OpenDuaEntryRef("entry-000082"),
        "e_hasbiyallah" to OpenDuaEntryRef("entry-000083"),
        "e_raditu" to OpenDuaEntryRef("entry-000087"),
        "e_ya_hayyu" to OpenDuaEntryRef("entry-000088"),
        "e_rabbil_alamin" to OpenDuaEntryRef("entry-000089", preferredVariationId = "evening"),
        "e_fitratil_islam" to OpenDuaEntryRef("entry-000090", preferredVariationId = "evening"),
        "e_afwa_wal_afiyah" to OpenDuaEntryRef("entry-000084"),
        "e_alimal_ghayb" to OpenDuaEntryRef("entry-000085"),
        "e_bismillah_la_yadurru" to OpenDuaEntryRef("entry-000086"),
        "e_kalimat_tammat" to OpenDuaEntryRef("entry-000097"),
        "e_subhanallah_wabihamdihi" to OpenDuaEntryRef("entry-000091"),
        "e_la_ilaha_10" to OpenDuaEntryRef("entry-000092"),
        "e_salawat_10" to OpenDuaEntryRef("entry-000098"),
        "e_istighfar_100" to OpenDuaEntryRef("entry-000096"),

        // ── Before Sleep (chapter-000028) ────────────────────────────────────
        "b_ayat_kursi" to OpenDuaEntryRef("entry-000100"),
        "b_last_two_baqarah" to OpenDuaEntryRef("entry-000101"),
        "b_three_quls_blow" to OpenDuaEntryRef(
            entryId = "entry-000099",
            isCombinedRecording = true,
            combinedNote = threeQulsNote,
        ),
        "b_bismika_amutu" to OpenDuaEntryRef("entry-000105"),
        "b_tasbih_fatimah" to OpenDuaEntryRef(
            entryId = "entry-000106",
            isCombinedRecording = true,
            combinedNote = bedtimeTasbihNote,
        ),
        "b_tahmid_fatimah" to OpenDuaEntryRef(
            entryId = "entry-000106",
            isCombinedRecording = true,
            combinedNote = bedtimeTasbihNote,
        ),
        "b_takbir_fatimah" to OpenDuaEntryRef(
            entryId = "entry-000106",
            isCombinedRecording = true,
            combinedNote = bedtimeTasbihNote,
        ),
        "b_qini_adhabaka" to OpenDuaEntryRef("entry-000104"),
        "b_alhamdulillah_atamana" to OpenDuaEntryRef("entry-000108"),

        // ── After Salah (chapter-000025) ─────────────────────────────────────
        "s_istighfar_salam" to OpenDuaEntryRef("entry-000066"),
        "s_tahlil_la_mania" to OpenDuaEntryRef("entry-000067"),
        "s_subhanallah_33" to OpenDuaEntryRef(
            entryId = "entry-000069",
            isCombinedRecording = true,
            combinedNote = salahTasbihNote,
        ),
        "s_alhamdulillah_33" to OpenDuaEntryRef(
            entryId = "entry-000069",
            isCombinedRecording = true,
            combinedNote = salahTasbihNote,
        ),
        "s_allahu_akbar_33" to OpenDuaEntryRef(
            entryId = "entry-000069",
            isCombinedRecording = true,
            combinedNote = salahTasbihNote,
        ),
        "s_complete_100" to OpenDuaEntryRef(
            entryId = "entry-000069",
            isCombinedRecording = true,
            combinedNote = salahTasbihNote,
        ),
        "s_ayat_kursi" to OpenDuaEntryRef("entry-000071"),
        // Note: s_ainni_ala_dhikrika has no corresponding entry in OpenDua chapter-000025.
    )

    fun refFor(dhikrId: String): OpenDuaEntryRef? = map[dhikrId]

    fun hasRecording(dhikrId: String): Boolean = map.containsKey(dhikrId)

    /**
     * Returns unique storage keys representing all distinct audio files for the given items.
     */
    fun uniqueRefsFor(items: List<DhikrItem>): List<Pair<OpenDuaEntryRef, DhikrItem>> {
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Pair<OpenDuaEntryRef, DhikrItem>>()
        for (item in items) {
            val ref = map[item.id] ?: continue
            if (seen.add(ref.storageKey)) {
                result += ref to item
            }
        }
        return result
    }

    /**
     * Builds an ordered Play All queue, collapsing consecutive entries that share the same
     * combined recording file (such as the Three Quls) so it plays cleanly once instead of 3×.
     */
    fun buildPlayAllQueue(items: List<DhikrItem>): List<DhikrItem> {
        val queue = mutableListOf<DhikrItem>()
        var lastStorageKey: String? = null
        for (item in items) {
            val ref = map[item.id] ?: continue
            if (ref.isCombinedRecording && ref.storageKey == lastStorageKey) {
                continue
            }
            queue += item
            lastStorageKey = ref.storageKey
        }
        return queue
    }

    fun downloadableCategories(): List<DhikrCategory> = listOf(
        DhikrCategory.MORNING,
        DhikrCategory.EVENING,
        DhikrCategory.BEDTIME,
        DhikrCategory.AFTER_SALAH,
    )
}
