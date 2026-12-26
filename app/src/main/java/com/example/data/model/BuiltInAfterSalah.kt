package com.example.data.model

import java.util.Calendar

enum class SalahPrayer(
    val id: String,
    val titleKey: String,
    val defaultTitle: String,
) {
    FAJR("fajr", "salah_fajr", "Fajr"),
    DHUHR("dhuhr", "salah_dhuhr", "Dhuhr"),
    ASR("asr", "salah_asr", "Asr"),
    MAGHRIB("maghrib", "salah_maghrib", "Maghrib"),
    ISHA("isha", "salah_isha", "Isha");

    companion object {
        @Volatile
        var cachedCoordinates: Pair<Double, Double>? = null

        fun forCurrentTime(
            now: Calendar = Calendar.getInstance(),
            latitude: Double? = cachedCoordinates?.first,
            longitude: Double? = cachedCoordinates?.second,
        ): SalahPrayer = com.example.data.SalahTimeCalculator.activePrayerFor(
            now = now,
            latitude = latitude,
            longitude = longitude,
        )
    }
}

object BuiltInAfterSalah {
    val items: List<DhikrItem> = listOf(
        DhikrItem(
            id = "s_istighfar_salam",
            category = DhikrCategory.AFTER_SALAH,
            title = "Istighfar & Allahumma Antas-Salam",
            arabic = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا). اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Astaghfirullah (3 times). Allahumma Antas-Salamu wa minkas-salam, tabarakta ya Dhal-Jalali wal-Ikram.",
            translation = "I seek the forgiveness of Allah (three times). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
            wordByWord = listOf(
                WordMeaning("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness of Allah"),
                WordMeaning("(ثَلَاثًا).", "thalathan", "(three times)"),
                WordMeaning("اللَّهُمَّ", "Allahumma", "O Allah"),
                WordMeaning("أَنْتَ السَّلَامُ", "Antas-Salamu", "You are Peace"),
                WordMeaning("وَمِنْكَ السَّلَامُ،", "wa minkas-salam", "and from You comes peace"),
                WordMeaning("تَبَارَكْتَ", "tabarakta", "Blessed are You"),
                WordMeaning("يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", "ya Dhal-Jalali wal-Ikram", "O Possessor of majesty and honor"),
            ),
            benefits = "Whenever the Prophet ﷺ concluded his obligatory prayer, he would immediately say Astaghfirullah three times and recite this remembrance.",
            reference = "Sahih Muslim 591",
            targetCount = 1,
            orderIndex = 1,
        ),
        DhikrItem(
            id = "s_tahlil_la_mania",
            category = DhikrCategory.AFTER_SALAH,
            title = "Tahlil & No Withholder of Your Gift",
            arabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in qadir. Allahumma la mani'a lima a'tayta, wa la mu'tiya lima mana'ta, wa la yanfa'u dhal-jaddi minkal-jadd.",
            translation = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and all praise, and He is over all things omnipotent. O Allah, none can withhold what You have given, and none can give what You have withheld, and no wealth or fortune can benefit its owner against Your decree.",
            wordByWord = listOf(
                WordMeaning("لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("وَحْدَهُ", "wahdahu", "alone"),
                WordMeaning("لَا شَرِيكَ لَهُ،", "la sharika lah", "without partner"),
                WordMeaning("لَهُ الْمُلْكُ", "lahul-mulku", "to Him is sovereignty"),
                WordMeaning("وَلَهُ الْحَمْدُ", "wa lahul-hamdu", "and to Him is praise"),
                WordMeaning("وَهُوَ", "wa Huwa", "and He is"),
                WordMeaning("عَلَى كُلِّ شَيْءٍ", "'ala kulli shay'in", "over all things"),
                WordMeaning("قَدِيرٌ،", "qadir", "omnipotent"),
                WordMeaning("اللَّهُمَّ", "Allahumma", "O Allah"),
                WordMeaning("لَا مَانِعَ", "la mani'a", "none can withhold"),
                WordMeaning("لِمَا أَعْطَيْتَ،", "lima a'tayta", "what You have given"),
                WordMeaning("وَلَا مُعْطِيَ", "wa la mu'tiya", "and none can give"),
                WordMeaning("لِمَا مَنَعْتَ،", "lima mana'ta", "what You have withheld"),
                WordMeaning("وَلَا يَنْفَعُ", "wa la yanfa'u", "and cannot benefit"),
                WordMeaning("ذَا الْجَدِّ", "dhal-jaddi", "one of wealth or fortune"),
                WordMeaning("مِنْكَ الْجَدُّ", "minkal-jadd", "against Your decree"),
            ),
            benefits = "Recited after every obligatory salah to affirm absolute Tawhid and complete contentment with Allah's decree.",
            reference = "Sahih al-Bukhari 844, Sahih Muslim 593",
            targetCount = 1,
            orderIndex = 2,
        ),
        DhikrItem(
            id = "s_tahlil_mukhlishin",
            category = DhikrCategory.AFTER_SALAH,
            title = "Sincere Devotion to Allah",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ، وَلَا نَعْبُدُ إِلَّا إِيَّاهُ، لَهُ النِّعْمَةُ وَلَهُ الْفَضْلُ وَلَهُ الثَّنَاءُ الْحَسَنُ، لَا إِلَٰهَ إِلَّا اللَّهُ مُخْلِصِينَ لَهُ الدِّينَ وَلَوْ كَرِهَ الْكَافِرُونَ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in qadir. La hawla wa la quwwata illa billah, la ilaha illallahu, wa la na'budu illa iyyah, lahun-ni'matu wa lahul-fadlu wa lahuth-thana'ul-hasan, la ilaha illallahu mukhlisina lahud-dina wa law karihal-kafirun.",
            translation = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and all praise, and He is over all things omnipotent. There is no might nor power except through Allah. None has the right to be worshipped except Allah, and we worship none except Him. For Him is all favor, grace, and glorious praise. None has the right to be worshipped except Allah, sincere in devotion to Him even if the disbelievers detest it.",
            wordByWord = listOf(
                WordMeaning("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("وَحْدَهُ", "wahdahu", "alone"),
                WordMeaning("لَا شَرِيكَ لَهُ،", "la sharika lah", "without partner"),
                WordMeaning("لَهُ الْمُلْكُ", "lahul-mulku", "to Him is sovereignty"),
                WordMeaning("وَلَهُ الْحَمْدُ", "wa lahul-hamdu", "and to Him is praise"),
                WordMeaning("وَهُوَ", "wa Huwa", "and He is"),
                WordMeaning("عَلَى كُلِّ شَيْءٍ", "'ala kulli shay'in", "over all things"),
                WordMeaning("قَدِيرٌ،", "qadir", "omnipotent"),
                WordMeaning("لَا حَوْلَ وَلَا قُوَّةَ", "la hawla wa la quwwata", "no might nor power"),
                WordMeaning("إِلَّا بِاللَّهِ،", "illa billah", "except through Allah"),
                WordMeaning("لَا إِلَٰهَ إِلَّا اللَّهُ،", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("وَلَا نَعْبُدُ", "wa la na'budu", "and we worship not"),
                WordMeaning("إِلَّا إِيَّاهُ،", "illa iyyah", "except Him"),
                WordMeaning("لَهُ النِّعْمَةُ", "lahun-ni'matu", "to Him belongs all favor"),
                WordMeaning("وَلَهُ الْفَضْلُ", "wa lahul-fadlu", "and to Him belongs grace"),
                WordMeaning("وَلَهُ الثَّنَاءُ الْحَسَنُ،", "wa lahuth-thana'ul-hasan", "and glorious praise"),
                WordMeaning("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("مُخْلِصِينَ لَهُ الدِّينَ", "mukhlisina lahud-din", "sincere in devotion to Him"),
                WordMeaning("وَلَوْ كَرِهَ الْكَافِرُونَ", "wa law karihal-kafirun", "even if disbelievers detest it"),
            ),
            benefits = "Ibn az-Zubayr reported that the Messenger of Allah ﷺ would proclaim this Tahlil aloud in full voice immediately after the salam of every obligatory prayer.",
            reference = "Sahih Muslim 594",
            targetCount = 1,
            orderIndex = 3,
        ),
        DhikrItem(
            id = "s_subhanallah_33",
            category = DhikrCategory.AFTER_SALAH,
            title = "SubhanAllah (33 Times)",
            arabic = "سُبْحَانَ اللَّهِ",
            transliteration = "Subhanallah.",
            translation = "Glory be to Allah.",
            wordByWord = listOf(
                WordMeaning("سُبْحَانَ اللَّهِ", "Subhanallah", "Glory be to Allah"),
            ),
            benefits = "Part of the blessed post-prayer tasbih: whoever says SubhanAllah 33 times, Alhamdulillah 33 times, Allahu Akbar 33 times, and completes the hundred with La ilaha illallah will have his minor sins forgiven even if they are like the foam of the sea.",
            reference = "Sahih Muslim 597",
            targetCount = 33,
            orderIndex = 4,
        ),
        DhikrItem(
            id = "s_alhamdulillah_33",
            category = DhikrCategory.AFTER_SALAH,
            title = "Alhamdulillah (33 Times)",
            arabic = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah.",
            translation = "All praise is due to Allah.",
            wordByWord = listOf(
                WordMeaning("الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise is due to Allah"),
            ),
            benefits = "Fills the scales of good deeds with gratitude after every obligatory prayer.",
            reference = "Sahih Muslim 597",
            targetCount = 33,
            orderIndex = 5,
        ),
        DhikrItem(
            id = "s_allahu_akbar_33",
            category = DhikrCategory.AFTER_SALAH,
            title = "Allahu Akbar (33 Times)",
            arabic = "اللَّهُ أَكْبَرُ",
            transliteration = "Allahu Akbar.",
            translation = "Allah is the Greatest.",
            wordByWord = listOf(
                WordMeaning("اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest"),
            ),
            benefits = "Recited 33 times before completing the count of 100 with Tahlil (or 34 times according to an alternate authentic narration).",
            reference = "Sahih Muslim 597",
            targetCount = 33,
            orderIndex = 6,
        ),
        DhikrItem(
            id = "s_complete_100",
            category = DhikrCategory.AFTER_SALAH,
            title = "Completion of the Hundred",
            arabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in qadir.",
            translation = "None has the right to be worshipped except Allah alone, without any partner. To Him belongs all sovereignty and all praise, and He is over all things omnipotent.",
            wordByWord = listOf(
                WordMeaning("لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("وَحْدَهُ", "wahdahu", "alone"),
                WordMeaning("لَا شَرِيكَ لَهُ،", "la sharika lah", "without any partner"),
                WordMeaning("لَهُ الْمُلْكُ", "lahul-mulku", "to Him is sovereignty"),
                WordMeaning("وَلَهُ الْحَمْدُ", "wa lahul-hamdu", "and to Him is praise"),
                WordMeaning("وَهُوَ", "wa Huwa", "and He is"),
                WordMeaning("عَلَى كُلِّ شَيْءٍ", "'ala kulli shay'in", "over all things"),
                WordMeaning("قَدِيرٌ", "qadir", "omnipotent"),
            ),
            benefits = "Completes the hundred after 33 SubhanAllah, 33 Alhamdulillah, and 33 Allahu Akbar, bringing forgiveness of sins even if like the foam of the sea.",
            reference = "Sahih Muslim 597",
            targetCount = 1,
            orderIndex = 7,
        ),
        DhikrItem(
            id = "s_ayat_kursi",
            category = DhikrCategory.AFTER_SALAH,
            title = "Ayat al-Kursi",
            arabic = QuranTexts.ayatKursiArabic,
            transliteration = QuranTexts.ayatKursiTranslit,
            translation = QuranTexts.ayatKursiTranslation,
            wordByWord = QuranTexts.ayatKursiWords,
            benefits = "Whoever recites Ayat al-Kursi immediately after every obligatory prayer, nothing prevents him from entering Paradise except death.",
            reference = "An-Nasa'i in Al-Kubra 9928 (Sahih)",
            targetCount = 1,
            orderIndex = 8,
        ),
        DhikrItem(
            id = "s_three_quls_1",
            category = DhikrCategory.AFTER_SALAH,
            title = "Al-Mu'awwidhat (Once)",
            arabic = QuranTexts.threeQulsCombinedArabic,
            transliteration = QuranTexts.threeQulsCombinedTranslit,
            translation = QuranTexts.threeQulsCombinedTranslation,
            wordByWord = QuranTexts.threeQulsCombinedWords,
            benefits = "Uqbah ibn 'Amir reported that the Messenger of Allah ﷺ commanded him to recite Al-Mu'awwidhat (Al-Ikhlas, Al-Falaq, and An-Nas) once after Dhuhr, Asr, and Isha prayers as a fortress of protection.",
            reference = "Abu Dawud 1523, An-Nasa'i 1336 (Sahih)",
            targetCount = 1,
            orderIndex = 9,
        ),
        DhikrItem(
            id = "s_three_quls_3",
            category = DhikrCategory.AFTER_SALAH,
            title = "Al-Mu'awwidhat (3 Times)",
            arabic = QuranTexts.threeQulsCombinedArabic,
            transliteration = QuranTexts.threeQulsCombinedTranslit,
            translation = QuranTexts.threeQulsCombinedTranslation,
            wordByWord = QuranTexts.threeQulsCombinedWords,
            benefits = "Recited three times specifically after Fajr and Maghrib prayers for complete spiritual protection until the evening or morning.",
            reference = "Abu Dawud 1523, At-Tirmidhi 2903 (Sahih)",
            targetCount = 3,
            orderIndex = 10,
        ),
        DhikrItem(
            id = "s_tahlil_yuhyi_yumit_10",
            category = DhikrCategory.AFTER_SALAH,
            title = "10× Tahlil After Fajr & Maghrib",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِي وَيُمِيتُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu yuhyi wa yumitu wa Huwa 'ala kulli shay'in qadir.",
            translation = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and all praise. He gives life and causes death, and He is over all things omnipotent.",
            wordByWord = listOf(
                WordMeaning("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "no deity except Allah"),
                WordMeaning("وَحْدَهُ", "wahdahu", "alone"),
                WordMeaning("لَا شَرِيكَ لَهُ،", "la sharika lah", "without partner"),
                WordMeaning("لَهُ الْمُلْكُ", "lahul-mulku", "to Him is sovereignty"),
                WordMeaning("وَلَهُ الْحَمْدُ", "wa lahul-hamdu", "and to Him is praise"),
                WordMeaning("يُحْيِي وَيُمِيتُ", "yuhyi wa yumitu", "He gives life and causes death"),
                WordMeaning("وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "wa Huwa 'ala kulli shay'in qadir", "and He has power over all things"),
            ),
            benefits = "Whoever recites this ten times right after Fajr or Maghrib while still seated with legs folded before speaking receives ten good deeds, ten sins erased, ten ranks raised, and protection from all evil and Shaytan until evening or morning.",
            reference = "At-Tirmidhi 3474, Ahmad 17990 (Hasan Sahih)",
            targetCount = 10,
            orderIndex = 11,
        ),
        DhikrItem(
            id = "s_ajirni_minan_nar_7",
            category = DhikrCategory.AFTER_SALAH,
            title = "Protection from the Fire (7×)",
            arabic = "اللَّهُمَّ أَجِرْنِي مِنَ النَّارِ",
            transliteration = "Allahumma ajirni minan-nar.",
            translation = "O Allah, protect me from the Hellfire.",
            wordByWord = listOf(
                WordMeaning("اللَّهُمَّ", "Allahumma", "O Allah"),
                WordMeaning("أَجِرْنِي", "ajirni", "protect me"),
                WordMeaning("مِنَ النَّارِ", "minan-nar", "from the Hellfire"),
            ),
            benefits = "The Prophet ﷺ taught that whoever says this seven times immediately after Maghrib or Fajr before speaking and passes away that night or day is written protection from the Fire.",
            reference = "Abu Dawud 5079, Ahmad 18054",
            targetCount = 7,
            orderIndex = 12,
        ),
        DhikrItem(
            id = "s_ainni_ala_dhikrika",
            category = DhikrCategory.AFTER_SALAH,
            title = "Help Me Remember You",
            arabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allahumma a'inni 'ala dhikrika, wa shukrika, wa husni 'ibadatik.",
            translation = "O Allah, help me to remember You, to give thanks to You, and to worship You in the best of manners.",
            wordByWord = listOf(
                WordMeaning("اللَّهُمَّ", "Allahumma", "O Allah"),
                WordMeaning("أَعِنِّي", "a'inni", "help me"),
                WordMeaning("عَلَى ذِكْرِكَ", "'ala dhikrika", "to remember You"),
                WordMeaning("وَشُكْرِكَ", "wa shukrika", "and to give thanks to You"),
                WordMeaning("وَحُسْنِ عِبَادَتِكَ", "wa husni 'ibadatik", "and to worship You well"),
            ),
            benefits = "The Prophet ﷺ held Mu'adh ibn Jabal's hand and warmly advised him never to abandon this short, profound supplication after every prayer.",
            reference = "Abu Dawud 1522, An-Nasa'i 1303 (Sahih)",
            targetCount = 1,
            orderIndex = 13,
        ),
        DhikrItem(
            id = "s_ilman_nafian_fajr",
            category = DhikrCategory.AFTER_SALAH,
            title = "Beneficial Knowledge & Pure Provision (Fajr)",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
            transliteration = "Allahumma inni as'aluka 'ilman nafi'an, wa rizqan tayyiban, wa 'amalan mutaqabbala.",
            translation = "O Allah, indeed I ask You for beneficial knowledge, good and pure provision, and deeds that are accepted.",
            wordByWord = listOf(
                WordMeaning("اللَّهُمَّ", "Allahumma", "O Allah"),
                WordMeaning("إِنِّي أَسْأَلُكَ", "inni as'aluka", "indeed I ask You"),
                WordMeaning("عِلْمًا نَافِعًا،", "'ilman nafi'an", "for beneficial knowledge"),
                WordMeaning("وَرِزْقًا طَيِّبًا،", "wa rizqan tayyiban", "and pure provision"),
                WordMeaning("وَعَمَلًا مُتَقَبَّلًا", "wa 'amalan mutaqabbala", "and accepted deeds"),
            ),
            benefits = "Umm Salamah reported that the Prophet ﷺ would recite this comprehensive supplication after completing the Fajr prayer.",
            reference = "Ibn Majah 925, Ahmad 26602 (Sahih)",
            targetCount = 1,
            orderIndex = 14,
        ),
    )

    private val sharedBaseIds = listOf(
        "s_istighfar_salam",
        "s_tahlil_la_mania",
        "s_tahlil_mukhlishin",
        "s_subhanallah_33",
        "s_alhamdulillah_33",
        "s_allahu_akbar_33",
        "s_complete_100",
        "s_ayat_kursi",
    )

    private val idsByPrayer: Map<SalahPrayer, List<String>> = mapOf(
        SalahPrayer.FAJR to (
            sharedBaseIds + listOf(
                "s_three_quls_3",
                "s_tahlil_yuhyi_yumit_10",
                "s_ajirni_minan_nar_7",
                "s_ainni_ala_dhikrika",
                "s_ilman_nafian_fajr",
            )
            ),
        SalahPrayer.DHUHR to (
            sharedBaseIds + listOf(
                "s_three_quls_1",
                "s_ainni_ala_dhikrika",
            )
            ),
        SalahPrayer.ASR to (
            sharedBaseIds + listOf(
                "s_three_quls_1",
                "s_ainni_ala_dhikrika",
            )
            ),
        SalahPrayer.MAGHRIB to (
            sharedBaseIds + listOf(
                "s_three_quls_3",
                "s_tahlil_yuhyi_yumit_10",
                "s_ajirni_minan_nar_7",
                "s_ainni_ala_dhikrika",
            )
            ),
        SalahPrayer.ISHA to (
            sharedBaseIds + listOf(
                "s_three_quls_1",
                "s_ainni_ala_dhikrika",
            )
            ),
    )

    fun orderKey(prayer: SalahPrayer): String = "${DhikrCategory.AFTER_SALAH.id}_${prayer.id}"

    fun progressKey(prayer: SalahPrayer, dhikrId: String): String = "${dhikrId}__${prayer.id}"

    fun itemsFor(prayer: SalahPrayer, sourceItems: List<DhikrItem> = items): List<DhikrItem> {
        val byId = sourceItems.associateBy { it.id }
        val targetIds = idsByPrayer[prayer] ?: idsByPrayer.getValue(SalahPrayer.DHUHR)
        return targetIds.mapNotNull { byId[it] }
    }

    fun prayerForDhikrId(dhikrId: String?): SalahPrayer {
        if (dhikrId == null) return SalahPrayer.forCurrentTime()
        return when (dhikrId) {
            "s_ilman_nafian_fajr" -> SalahPrayer.FAJR
            "s_three_quls_3", "s_tahlil_yuhyi_yumit_10", "s_ajirni_minan_nar_7" -> {
                val cur = SalahPrayer.forCurrentTime()
                if (cur == SalahPrayer.MAGHRIB) SalahPrayer.MAGHRIB else SalahPrayer.FAJR
            }
            "s_three_quls_1" -> {
                val cur = SalahPrayer.forCurrentTime()
                if (cur == SalahPrayer.DHUHR || cur == SalahPrayer.ASR || cur == SalahPrayer.ISHA) cur else SalahPrayer.DHUHR
            }
            else -> SalahPrayer.forCurrentTime()
        }
    }
}
