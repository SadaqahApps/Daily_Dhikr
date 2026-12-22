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
        "m_alimal_ghayb" to OpenDuaEntryRef("entry-000085"),
        "m_bismillah_la_yadurru" to OpenDuaEntryRef("entry-000086"),
        "m_subhanallah_wabihamdihi" to OpenDuaEntryRef("entry-000091"),
        "m_la_ilaha_10" to OpenDuaEntryRef("entry-000092"),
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
        // Separate standalone Muhammad Jumah recordings verified from OpenDua v2 (instead of combined entry-000106)
        "b_tasbih_fatimah" to OpenDuaEntryRef(entryId = "entry-000240"), // OD-240.mp3 (2s): سُبْحَانَ اللَّهِ
        "b_tahmid_fatimah" to OpenDuaEntryRef(
            entryId = "entry-000264",
            preferredRecordingId = "recording-000247", // OD-264-1.mp3 (3s): الْحَمْدُ لِلَّهِ
        ),
        "b_takbir_fatimah" to OpenDuaEntryRef(entryId = "entry-000241"), // OD-241.mp3 (2s): اللَّهُ أَكْبَرُ
        "b_qini_adhabaka" to OpenDuaEntryRef("entry-000104"),
        "b_alhamdulillah_atamana" to OpenDuaEntryRef("entry-000108"),
        "b_alimal_ghayb" to OpenDuaEntryRef("entry-000085"),

        // ── After Salah (chapter-000025 + chapter-000024) ─────────────────────
        "s_istighfar_salam" to OpenDuaEntryRef("entry-000066"),
        "s_tahlil_la_mania" to OpenDuaEntryRef("entry-000067"),
        "s_tahlil_mukhlishin" to OpenDuaEntryRef("entry-000068"),
        // Separate standalone Muhammad Jumah recordings verified from OpenDua v2 (instead of combined entry-000069)
        "s_subhanallah_33" to OpenDuaEntryRef(entryId = "entry-000240"), // OD-240.mp3 (2s): سُبْحَانَ اللَّهِ
        "s_alhamdulillah_33" to OpenDuaEntryRef(
            entryId = "entry-000264",
            preferredRecordingId = "recording-000247", // OD-264-1.mp3 (3s): الْحَمْدُ لِلَّهِ
        ),
        "s_allahu_akbar_33" to OpenDuaEntryRef(entryId = "entry-000241"), // OD-241.mp3 (2s): اللَّهُ أَكْبَرُ
        "s_complete_100" to OpenDuaEntryRef(entryId = "entry-000092"), // OD-092.mp3 (18s): لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ...
        "s_ayat_kursi" to OpenDuaEntryRef("entry-000071"),
        "s_three_quls_1" to OpenDuaEntryRef(
            entryId = "entry-000070",
            isCombinedRecording = true,
            combinedNote = threeQulsNote,
        ),
        "s_three_quls_3" to OpenDuaEntryRef(
            entryId = "entry-000070",
            isCombinedRecording = true,
            combinedNote = threeQulsNote,
        ),
        "s_tahlil_yuhyi_yumit_10" to OpenDuaEntryRef("entry-000072"),
        "s_ainni_ala_dhikrika" to OpenDuaEntryRef("entry-000059"),
        "s_ilman_nafian_fajr" to OpenDuaEntryRef("entry-000073"),
        // Note: s_ajirni_minan_nar_7 has no OpenDua entry.

        // ── More Adhkar: Travel ───────────────────────────────────────────────
        "h_trv_vehicle" to OpenDuaEntryRef("entry-000206"),
        "h_trv_journey" to OpenDuaEntryRef("entry-000207", preferredVariationId = "outbound"),
        "h_trv_returning" to OpenDuaEntryRef("entry-000217"),
        "h_trv_enter_town" to OpenDuaEntryRef("entry-000208"),
        "h_trv_enter_market" to OpenDuaEntryRef("entry-000209"),
        "h_trv_vehicle_stumble" to OpenDuaEntryRef("entry-000210"),
        "h_trv_for_family" to OpenDuaEntryRef("entry-000211"),
        "h_trv_for_traveler_1" to OpenDuaEntryRef("entry-000212"),
        "h_trv_for_traveler_2" to OpenDuaEntryRef("entry-000213"),
        "h_trv_dawn" to OpenDuaEntryRef("entry-000215"),
        "h_trv_layover" to OpenDuaEntryRef("entry-000216"),

        // ── More Adhkar: Hajj & Umrah ─────────────────────────────────────────
        "h_haj_talbiyah" to OpenDuaEntryRef("entry-000233"),
        "h_haj_yemeni_corner" to OpenDuaEntryRef("entry-000235"),
        "h_haj_safa_marwah" to OpenDuaEntryRef("entry-000236", preferredRecordingId = "recording-000226"),
        "h_haj_arafat" to OpenDuaEntryRef("entry-000237"),

        // ── More Adhkar: Wellness & Healing ───────────────────────────────────
        "h_wel_visit_1" to OpenDuaEntryRef("entry-000147"),
        "h_wel_cure_7" to OpenDuaEntryRef("entry-000148"),
        "h_wel_body_pain" to OpenDuaEntryRef("entry-000243"),
        "h_wel_rafiq_ala" to OpenDuaEntryRef("entry-000150"),
        "h_wel_agony_dhikr" to OpenDuaEntryRef("entry-000152"),

        // ── More Adhkar: Ruqyah ───────────────────────────────────────────────
        "h_ruq_children" to OpenDuaEntryRef("entry-000146"),
        "h_ruq_foil_devil" to OpenDuaEntryRef("entry-000247"),
        "h_ruq_afraid_sleep" to OpenDuaEntryRef("entry-000113"),
        "h_ruq_prayer_distraction" to OpenDuaEntryRef("entry-000138"),
        "h_ruq_fear_shirk" to OpenDuaEntryRef("entry-000203"),

        // ── More Adhkar: Seeking Refuge ───────────────────────────────────────
        "h_ref_ruler_1" to OpenDuaEntryRef("entry-000126"),
        "h_ref_ruler_2" to OpenDuaEntryRef("entry-000127"),
        "h_ref_fear_people" to OpenDuaEntryRef("entry-000132"),
        "h_ref_doubt_1" to OpenDuaEntryRef("entry-000134"),
        "h_ref_doubt_2" to OpenDuaEntryRef("entry-000135"),
        "h_ref_evil_omen" to OpenDuaEntryRef("entry-000205"),
        "h_ref_frightened" to OpenDuaEntryRef("entry-000245"),

        // ── More Adhkar: Quranic Duas ─────────────────────────────────────────
        "h_qur_rabbana_dunya" to OpenDuaEntryRef("entry-000235"),
        "h_qur_la_ilaha_illa_anta" to OpenDuaEntryRef("entry-000124"),
        "h_qur_hasbunallah" to OpenDuaEntryRef("entry-000128"),

        // ── More Adhkar: Ramadan ──────────────────────────────────────────────
        "h_ram_new_moon" to OpenDuaEntryRef("entry-000175"),
        "h_ram_qunut_witr" to OpenDuaEntryRef("entry-000116"),
        "h_ram_after_witr" to OpenDuaEntryRef("entry-000119"),
        "h_ram_first_dates" to OpenDuaEntryRef("entry-000187"),

        // ── More Adhkar: Fasting ──────────────────────────────────────────────
        "h_fst_iftar_thirst" to OpenDuaEntryRef("entry-000176"),
        "h_fst_iftar_mercy" to OpenDuaEntryRef("entry-000177"),
        "h_fst_host_iftar" to OpenDuaEntryRef("entry-000184"),
        "h_fst_when_insulted" to OpenDuaEntryRef("entry-000186"),

        // ── More Adhkar: Food & Drink ─────────────────────────────────────────
        "h_fod_before_eating" to OpenDuaEntryRef("entry-000178", preferredVariationId = "before-eating"),
        "h_fod_forgotten_bismillah" to OpenDuaEntryRef("entry-000178", preferredVariationId = "when-forgotten"),
        "h_fod_blessing_food" to OpenDuaEntryRef("entry-000179", preferredVariationId = "food"),
        "h_fod_blessing_milk" to OpenDuaEntryRef("entry-000179", preferredVariationId = "milk"),
        "h_fod_after_eating_1" to OpenDuaEntryRef("entry-000180"),
        "h_fod_after_eating_2" to OpenDuaEntryRef("entry-000181"),
        "h_fod_for_host" to OpenDuaEntryRef("entry-000182"),
        "h_fod_for_giver" to OpenDuaEntryRef("entry-000183"),

        // ── More Adhkar: Family & Home ────────────────────────────────────────
        "h_fam_waking_up" to OpenDuaEntryRef("entry-000001"),
        "h_fam_leaving_home" to OpenDuaEntryRef("entry-000016"),
        "h_fam_entering_home" to OpenDuaEntryRef("entry-000018"),
        "h_fam_newborn" to OpenDuaEntryRef("entry-000145", preferredRecordingId = "recording-000141"),
        "h_fam_groom" to OpenDuaEntryRef("entry-000190"),
        "h_fam_wedding_night" to OpenDuaEntryRef("entry-000191"),

        // ── More Adhkar: Rizq ─────────────────────────────────────────────────
        "h_rzq_debt_1" to OpenDuaEntryRef("entry-000136"),
        "h_rzq_debt_2" to OpenDuaEntryRef("entry-000137"),
        "h_rzq_make_easy" to OpenDuaEntryRef("entry-000139"),
        "h_rzq_wealth_offer" to OpenDuaEntryRef("entry-000201"),
        "h_rzq_repay_loan" to OpenDuaEntryRef("entry-000202"),

        // ── More Adhkar: Gratitude & Repentance ───────────────────────────────
        "h_grt_istighfar_qayyum" to OpenDuaEntryRef("entry-000250"),
        "h_grt_pleased" to OpenDuaEntryRef("entry-000218", preferredVariationId = "pleased"),
        "h_grt_seeing_afflicted" to OpenDuaEntryRef("entry-000194"),
        "h_grt_comprehensive_5" to OpenDuaEntryRef("entry-000263"),

        // ── More Adhkar: Purification ─────────────────────────────────────────
        "h_pur_enter_restroom" to OpenDuaEntryRef("entry-000010"),
        "h_pur_leave_restroom" to OpenDuaEntryRef("entry-000011"),
        "h_pur_before_wudu" to OpenDuaEntryRef("entry-000012"),
        "h_pur_after_wudu_1" to OpenDuaEntryRef("entry-000013"),
        "h_pur_after_wudu_2" to OpenDuaEntryRef("entry-000014"),
        "h_pur_after_wudu_3" to OpenDuaEntryRef("entry-000015"),

        // ── More Adhkar: Clothes ──────────────────────────────────────────────
        "h_clo_getting_dressed" to OpenDuaEntryRef("entry-000005"),
        "h_clo_new_clothes" to OpenDuaEntryRef("entry-000006"),
        "h_clo_for_other_1" to OpenDuaEntryRef("entry-000007"),
        "h_clo_for_other_2" to OpenDuaEntryRef("entry-000008"),
        "h_clo_undressing" to OpenDuaEntryRef("entry-000009"),

        // ── More Adhkar: Social Manners ───────────────────────────────────────
        "h_soc_sneeze" to OpenDuaEntryRef("entry-000188", preferredRecordingId = "recording-000187"),
        "h_soc_kaffarah_majlis" to OpenDuaEntryRef("entry-000196"),
        "h_soc_forgive_reply" to OpenDuaEntryRef("entry-000197"),
        "h_soc_jazakallah" to OpenDuaEntryRef("entry-000198"),
        "h_soc_love_for_allah" to OpenDuaEntryRef("entry-000200"),
        "h_soc_barakallah_reply" to OpenDuaEntryRef("entry-000204"),
        "h_soc_praise_muslim" to OpenDuaEntryRef("entry-000231"),
        "h_soc_when_praised" to OpenDuaEntryRef("entry-000232"),

        // ── More Adhkar: Nature ───────────────────────────────────────────────
        "h_nat_wind_1" to OpenDuaEntryRef("entry-000166"),
        "h_nat_wind_2" to OpenDuaEntryRef("entry-000167"),
        "h_nat_thunder" to OpenDuaEntryRef("entry-000168"),
        "h_nat_ask_rain" to OpenDuaEntryRef("entry-000169"),
        "h_nat_during_rain" to OpenDuaEntryRef("entry-000172"),
        "h_nat_after_rain" to OpenDuaEntryRef("entry-000173"),
        "h_nat_heavy_rain" to OpenDuaEntryRef("entry-000174"),

        // ── More Adhkar: Joy & Distress ───────────────────────────────────────
        "h_joy_worry_grief" to OpenDuaEntryRef("entry-000120"),
        "h_joy_anguish_1" to OpenDuaEntryRef("entry-000122"),
        "h_joy_anguish_2" to OpenDuaEntryRef("entry-000123"),
        "h_joy_allah_rabbi" to OpenDuaEntryRef("entry-000125"),
        "h_joy_qadarullah" to OpenDuaEntryRef("entry-000144"),
        "h_joy_displeased" to OpenDuaEntryRef("entry-000218", preferredVariationId = "displeased"),
        "h_joy_anger" to OpenDuaEntryRef("entry-000193"),

        // ── More Adhkar: Praising Allah ───────────────────────────────────────
        "h_prs_subhanallah_100" to OpenDuaEntryRef("entry-000254"),
        "h_prs_beloved_words" to OpenDuaEntryRef("entry-000256"),
        "h_prs_baqiyat_salihat" to OpenDuaEntryRef("entry-000257"),
        "h_prs_tree_jannah" to OpenDuaEntryRef("entry-000259"),
        "h_prs_treasure_jannah" to OpenDuaEntryRef("entry-000260"),
        "h_prs_five_words" to OpenDuaEntryRef("entry-000265"),
        "h_prs_salawat_ibrahim" to OpenDuaEntryRef("entry-000053"),

        // ── More Adhkar: Death & Funeral ──────────────────────────────────────
        "h_dth_talqin" to OpenDuaEntryRef("entry-000153"),
        "h_dth_tragedy" to OpenDuaEntryRef("entry-000154"),
        "h_dth_closing_eyes" to OpenDuaEntryRef("entry-000155"),
        "h_dth_janazah" to OpenDuaEntryRef("entry-000156"),
        "h_dth_condolence" to OpenDuaEntryRef("entry-000162", preferredVariationId = "primary"),
        "h_dth_placing_grave" to OpenDuaEntryRef("entry-000163"),
        "h_dth_after_burial" to OpenDuaEntryRef("entry-000164"),
        "h_dth_visiting_graves" to OpenDuaEntryRef("entry-000165"),

        // ── More Adhkar: Verified Additional Mappings (Part 1, 7, 8, 9, 10) ──
        "h_haj_black_stone" to OpenDuaEntryRef("entry-000241"),
        "h_haj_jamarat" to OpenDuaEntryRef("entry-000241"),
        "h_haj_slaughter" to OpenDuaEntryRef("entry-000246"),
        "h_trv_ascend" to OpenDuaEntryRef("entry-000241"),
        "h_trv_descend" to OpenDuaEntryRef("entry-000240"),
        "h_ref_munzil_kitab" to OpenDuaEntryRef("entry-000131"),

        "h_soc_greeting_nonmuslim" to OpenDuaEntryRef("entry-000227"),
        "h_soc_sneeze_nonmuslim" to OpenDuaEntryRef("entry-000188", preferredRecordingId = "recording-000189"),
        "h_soc_sitting_gathering" to OpenDuaEntryRef("entry-000195"),
        "h_joy_startled" to OpenDuaEntryRef("entry-000240"),
        "h_joy_amazed" to OpenDuaEntryRef("entry-000241"),
        "h_dth_deceased_child" to OpenDuaEntryRef("entry-000161"),
        "h_dth_janazah_2" to OpenDuaEntryRef("entry-000157"),
        "h_grt_istighfar_100" to OpenDuaEntryRef("entry-000096"),

        "h_slp_lay_side" to OpenDuaEntryRef("entry-000102"),
        "h_slp_created_soul" to OpenDuaEntryRef("entry-000103"),
        "h_slp_seven_heavens" to OpenDuaEntryRef("entry-000107"),
        "h_slp_alimal_ghayb" to OpenDuaEntryRef("entry-000085"),
        "h_slp_aslamtu_nafsi" to OpenDuaEntryRef("entry-000111"),
        "h_slp_turn_night" to OpenDuaEntryRef("entry-000112"),
        "h_slp_bad_dream" to OpenDuaEntryRef("entry-000138"),
        "h_nat_donkey" to OpenDuaEntryRef("entry-000138"),
        "h_nat_dogs" to OpenDuaEntryRef("entry-000138"),
        "h_nat_nightfall_bismillah" to OpenDuaEntryRef("entry-000009"),

        // ── More Adhkar: Mosque & Adhan ───────────────────────────────────────
        "h_msq_going" to OpenDuaEntryRef("entry-000019"),
        "h_msq_entering" to OpenDuaEntryRef("entry-000020"),
        "h_msq_leaving" to OpenDuaEntryRef("entry-000021"),
        "h_adh_repeat" to OpenDuaEntryRef("entry-000022"),
        "h_adh_shahadah" to OpenDuaEntryRef("entry-000023"),
        "h_adh_salawat" to OpenDuaEntryRef("entry-000053"),
        "h_adh_after_dua" to OpenDuaEntryRef("entry-000025"),

        // ── More Adhkar: Inside Salah ─────────────────────────────────────────
        "h_sal_istiftah_baid" to OpenDuaEntryRef("entry-000027"),
        "h_sal_istiftah_subhanaka" to OpenDuaEntryRef("entry-000028"),
        "h_sal_istiftah_wajjahtu" to OpenDuaEntryRef("entry-000029"),
        "h_sal_istiftah_jibrail" to OpenDuaEntryRef("entry-000030"),
        "h_sal_istiftah_akbar" to OpenDuaEntryRef("entry-000031"),
        "h_sal_istiftah_nur" to OpenDuaEntryRef("entry-000032"),
        "h_sal_ruku_azim" to OpenDuaEntryRef("entry-000033"),
        "h_sal_ruku_subhanaka" to OpenDuaEntryRef("entry-000034"),
        "h_sal_ruku_subbuhun" to OpenDuaEntryRef("entry-000035"),
        "h_sal_ruku_laka" to OpenDuaEntryRef("entry-000036"),
        "h_sal_ruku_jabarut" to OpenDuaEntryRef("entry-000037"),
        "h_sal_rise_sami" to OpenDuaEntryRef("entry-000038"),
        "h_sal_rise_rabbana" to OpenDuaEntryRef("entry-000039"),
        "h_sal_rise_mil" to OpenDuaEntryRef("entry-000040"),
        "h_sal_istikharah" to OpenDuaEntryRef("entry-000074", preferredVariationId = "religion-life-outcome"),
        "h_sal_sujud_ala" to OpenDuaEntryRef("entry-000041"),
        "h_sal_sujud_subhanaka" to OpenDuaEntryRef("entry-000034"),
        "h_sal_sujud_subbuhun" to OpenDuaEntryRef("entry-000035"),
        "h_sal_sujud_laka" to OpenDuaEntryRef("entry-000044"),
        "h_sal_sujud_jabarut" to OpenDuaEntryRef("entry-000037"),
        "h_sal_sujud_dhanbi" to OpenDuaEntryRef("entry-000046"),
        "h_sal_sujud_ridaka" to OpenDuaEntryRef("entry-000047"),
        "h_sal_between_rabbighfir" to OpenDuaEntryRef("entry-000048"),
        "h_sal_between_full" to OpenDuaEntryRef("entry-000049"),
        "h_sal_tilawah_1" to OpenDuaEntryRef("entry-000050"),
        "h_sal_tilawah_2" to OpenDuaEntryRef("entry-000051"),
        "h_sal_tashahhud" to OpenDuaEntryRef("entry-000052"),
        "h_sal_salam_4" to OpenDuaEntryRef("entry-000055"),
        "h_sal_salam_debt" to OpenDuaEntryRef("entry-000056"),
        "h_sal_salam_zalamtu" to OpenDuaEntryRef("entry-000057"),
        "h_sal_salam_qaddamtu" to OpenDuaEntryRef("entry-000058"),
        "h_sal_salam_bukhl" to OpenDuaEntryRef("entry-000060"),
        "h_sal_salam_jannah" to OpenDuaEntryRef("entry-000061"),
        "h_sal_salam_ghayb" to OpenDuaEntryRef("entry-000062"),
        "h_sal_salam_ahad" to OpenDuaEntryRef("entry-000063"),
        "h_sal_salam_mannan" to OpenDuaEntryRef("entry-000064"),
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
