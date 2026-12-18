package com.example.data.model

/**
 * Helper to format Quranic ayah-end rosette markers with Eastern Arabic-Indic digits
 * directly inside the U+06DD ornate symbol (supported natively by Amiri).
 */
fun ayahEnd(verseNumber: Int): String {
    val digits = verseNumber.toString().map { ch ->
        when (ch) {
            '0' -> '\u0660'
            '1' -> '\u0661'
            '2' -> '\u0662'
            '3' -> '\u0663'
            '4' -> '\u0664'
            '5' -> '\u0665'
            '6' -> '\u0666'
            '7' -> '\u0667'
            '8' -> '\u0668'
            '9' -> '\u0669'
            else -> ch
        }
    }.joinToString("")
    return "\u06DD$digits"
}

object QuranTexts {
    val ayatKursiArabic =
        "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ ${ayahEnd(255)}"

    val ayatKursiTranslit =
        "Allahu la ilaha illa Huwal-Hayyul-Qayyum. La ta'khudhuhu sinatun wa la nawm. Lahu ma fis-samawati wa ma fil-ard. Man dhal-ladhi yashfa'u 'indahu illa bi-idhnih. Ya'lamu ma bayna aydihim wa ma khalfahum, wa la yuhituna bishay'in min 'ilmihi illa bima sha'. Wasi'a kursiyyuhus-samawati wal-ard, wa la ya'uduhu hifdhuhuma, wa Huwal-'Aliyyul-'Adhim."

    val ayatKursiTranslation =
        "Allah — there is no deity worthy of worship except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is before them and what will be after them, and they encompass nothing of His knowledge except for what He wills. His Footstool extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great."

    val ayatKursiWords = listOf(
        WordMeaning("اللَّهُ", "Allahu", "Allah"),
        WordMeaning("لَا إِلَٰهَ", "la ilaha", "no deity"),
        WordMeaning("إِلَّا هُوَ", "illa Huwa", "except Him"),
        WordMeaning("الْحَيُّ", "Al-Hayyu", "the Ever-Living"),
        WordMeaning("الْقَيُّومُ", "Al-Qayyum", "the Sustainer"),
        WordMeaning("لَا تَأْخُذُهُ", "la ta'khudhuhu", "overtakes Him not"),
        WordMeaning("سِنَةٌ", "sinatun", "drowsiness"),
        WordMeaning("وَلَا نَوْمٌ", "wa la nawm", "nor sleep"),
        WordMeaning("لَّهُ مَا فِي", "lahu ma fi", "to Him belongs what is in"),
        WordMeaning("السَّمَاوَاتِ", "as-samawati", "the heavens"),
        WordMeaning("وَمَا فِي الْأَرْضِ", "wa ma fil-ard", "and what is on earth"),
        WordMeaning("مَن ذَا الَّذِي", "man dhal-ladhi", "who is it that"),
        WordMeaning("يَشْفَعُ عِندَهُ", "yashfa'u 'indahu", "can intercede with Him"),
        WordMeaning("إِلَّا بِإِذْنِهِ", "illa bi-idhnih", "except by His permission"),
        WordMeaning("يَعْلَمُ مَا بَيْنَ", "ya'lamu ma bayna", "He knows what is before"),
        WordMeaning("أَيْدِيهِمْ", "aydihim", "them"),
        WordMeaning("وَمَا خَلْفَهُمْ", "wa ma khalfahum", "and what is after them"),
        WordMeaning("وَلَا يُحِيطُونَ", "wa la yuhituna", "and they encompass not"),
        WordMeaning("بِشَيْءٍ مِّنْ عِلْمِهِ", "bishay'in min 'ilmihi", "anything of His knowledge"),
        WordMeaning("إِلَّا بِمَا شَاءَ", "illa bima sha'", "except what He wills"),
        WordMeaning("وَسِعَ كُرْسِيُّهُ", "wasi'a kursiyyuhu", "His Footstool extends over"),
        WordMeaning("السَّمَاوَاتِ وَالْأَرْضَ", "as-samawati wal-ard", "the heavens & earth"),
        WordMeaning("وَلَا يَئُودُهُ", "wa la ya'uduhu", "and tires Him not"),
        WordMeaning("حِفْظُهُمَا", "hifdhuhuma", "preserving them both"),
        WordMeaning("وَهُوَ الْعَلِيُّ", "wa Huwal-'Aliyyu", "and He is the Most High"),
        WordMeaning("الْعَظِيمُ ${ayahEnd(255)}", "Al-'Adhim", "the Most Great"),
    )

    val bismillahArabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    val bismillahTranslit = "Bismillahir-Rahmanir-Rahim."
    val bismillahTranslation = "In the name of Allah, the Most Compassionate, the Most Merciful."
    val bismillahWords = listOf(
        WordMeaning("بِسْمِ", "Bismi", "In the name of"),
        WordMeaning("اللَّهِ", "Allahi", "Allah"),
        WordMeaning("الرَّحْمَٰنِ", "Ar-Rahmani", "the Most Compassionate"),
        WordMeaning("الرَّحِيمِ", "Ar-Rahim", "the Most Merciful"),
    )

    private val surahBreak = WordMeaning("", "", "", isSectionBreak = true)

    val ikhlasArabic =
        "$bismillahArabic\nقُلْ هُوَ اللَّهُ أَحَدٌ ${ayahEnd(1)} اللَّهُ الصَّمَدُ ${ayahEnd(2)} لَمْ يَلِدْ وَلَمْ يُولَدْ ${ayahEnd(3)} وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ ${ayahEnd(4)}"

    val ikhlasTranslit =
        "$bismillahTranslit Qul Huwallahu Ahad. Allahus-Samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad."

    val ikhlasTranslation =
        "$bismillahTranslation Say: He is Allah, the One. Allah, the Eternal Refuge. He neither begets nor is born, nor is there to Him any equivalent."

    val ikhlasWords = bismillahWords + listOf(
        WordMeaning("قُلْ", "Qul", "Say"),
        WordMeaning("هُوَ", "Huwa", "He"),
        WordMeaning("اللَّهُ", "Allahu", "is Allah"),
        WordMeaning("أَحَدٌ ${ayahEnd(1)}", "Ahad", "the One"),
        WordMeaning("اللَّهُ", "Allahu", "Allah"),
        WordMeaning("الصَّمَدُ ${ayahEnd(2)}", "As-Samad", "the Eternal Refuge"),
        WordMeaning("لَمْ يَلِدْ", "lam yalid", "He neither begets"),
        WordMeaning("وَلَمْ يُولَدْ ${ayahEnd(3)}", "wa lam yulad", "nor is born"),
        WordMeaning("وَلَمْ يَكُنْ", "wa lam yakun", "and there is not"),
        WordMeaning("لَهُ", "lahu", "to Him"),
        WordMeaning("كُفُوًا", "kufuwan", "equivalent"),
        WordMeaning("أَحَدٌ ${ayahEnd(4)}", "ahad", "anyone"),
    )

    val falaqArabic =
        "$bismillahArabic\nقُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ${ayahEnd(1)} مِنْ شَرِّ مَا خَلَقَ ${ayahEnd(2)} وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ${ayahEnd(3)} وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ${ayahEnd(4)} وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ ${ayahEnd(5)}"

    val falaqTranslit =
        "$bismillahTranslit Qul a'udhu bi-rabbil-falaq. Min sharri ma khalaq. Wa min sharri ghasiqin idha waqab. Wa min sharrin-naffathati fil-'uqad. Wa min sharri hasidin idha hasad."

    val falaqTranslation =
        "$bismillahTranslation Say: I seek refuge in the Lord of daybreak, from the evil of that which He created, and from the evil of darkness when it settles, and from the evil of the blowers in knots, and from the evil of an envier when he envies."

    val falaqWords = bismillahWords + listOf(
        WordMeaning("قُلْ", "Qul", "Say"),
        WordMeaning("أَعُوذُ", "a'udhu", "I seek refuge"),
        WordMeaning("بِرَبِّ", "bi-rabbi", "in the Lord of"),
        WordMeaning("الْفَلَقِ ${ayahEnd(1)}", "al-falaq", "daybreak"),
        WordMeaning("مِنْ شَرِّ", "min sharri", "from the evil of"),
        WordMeaning("مَا خَلَقَ ${ayahEnd(2)}", "ma khalaq", "what He created"),
        WordMeaning("وَمِنْ شَرِّ", "wa min sharri", "and from the evil of"),
        WordMeaning("غَاسِقٍ", "ghasiqin", "darkness"),
        WordMeaning("إِذَا وَقَبَ ${ayahEnd(3)}", "idha waqab", "when it settles"),
        WordMeaning("وَمِنْ شَرِّ", "wa min sharri", "and from the evil of"),
        WordMeaning("النَّفَّاثَاتِ", "an-naffathati", "the blowers"),
        WordMeaning("فِي الْعُقَدِ ${ayahEnd(4)}", "fil-'uqad", "in knots"),
        WordMeaning("وَمِنْ شَرِّ", "wa min sharri", "and from the evil of"),
        WordMeaning("حَاسِدٍ", "hasidin", "an envier"),
        WordMeaning("إِذَا حَسَدَ ${ayahEnd(5)}", "idha hasad", "when he envies"),
    )

    val nasArabic =
        "$bismillahArabic\nقُلْ أَعُوذُ بِرَبِّ النَّاسِ ${ayahEnd(1)} مَلِكِ النَّاسِ ${ayahEnd(2)} إِلَهِ النَّاسِ ${ayahEnd(3)} مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ${ayahEnd(4)} الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ${ayahEnd(5)} مِنَ الْجِنَّةِ وَالنَّاسِ ${ayahEnd(6)}"

    val nasTranslit =
        "$bismillahTranslit Qul a'udhu bi-rabbin-nas. Malikin-nas. Ilahin-nas. Min sharril-waswasil-khannas. Alladhi yuwaswisu fi sudurin-nas. Minal-jinnati wan-nas."

    val nasTranslation =
        "$bismillahTranslation Say: I seek refuge in the Lord of mankind, the Sovereign of mankind, the God of mankind, from the evil of the retreating whisperer, who whispers evil into the breasts of mankind, from among the jinn and mankind."

    val nasWords = bismillahWords + listOf(
        WordMeaning("قُلْ", "Qul", "Say"),
        WordMeaning("أَعُوذُ", "a'udhu", "I seek refuge"),
        WordMeaning("بِرَبِّ", "bi-rabbi", "in the Lord of"),
        WordMeaning("النَّاسِ ${ayahEnd(1)}", "an-nas", "mankind"),
        WordMeaning("مَلِكِ", "Maliki", "Sovereign of"),
        WordMeaning("النَّاسِ ${ayahEnd(2)}", "an-nas", "mankind"),
        WordMeaning("إِلَهِ", "Ilahi", "God of"),
        WordMeaning("النَّاسِ ${ayahEnd(3)}", "an-nas", "mankind"),
        WordMeaning("مِنْ شَرِّ", "min sharri", "from the evil of"),
        WordMeaning("الْوَسْوَاسِ", "al-waswasi", "the whisperer"),
        WordMeaning("الْخَنَّاسِ ${ayahEnd(4)}", "al-khannas", "the retreating"),
        WordMeaning("الَّذِي", "alladhi", "who"),
        WordMeaning("يُوَسْوِسُ", "yuwaswisu", "whispers"),
        WordMeaning("فِي صُدُورِ", "fi suduri", "into the breasts of"),
        WordMeaning("النَّاسِ ${ayahEnd(5)}", "an-nas", "mankind"),
        WordMeaning("مِنَ الْجِنَّةِ", "minal-jinnati", "from among the jinn"),
        WordMeaning("وَالنَّاسِ ${ayahEnd(6)}", "wan-nas", "and mankind"),
    )

    val threeQulsCombinedArabic = "$ikhlasArabic\n\n$falaqArabic\n\n$nasArabic"
    val threeQulsCombinedTranslit = "$ikhlasTranslit\n\n$falaqTranslit\n\n$nasTranslit"
    val threeQulsCombinedTranslation = "$ikhlasTranslation\n\n$falaqTranslation\n\n$nasTranslation"
    val threeQulsCombinedWords = ikhlasWords + surahBreak + falaqWords + surahBreak + nasWords
}
