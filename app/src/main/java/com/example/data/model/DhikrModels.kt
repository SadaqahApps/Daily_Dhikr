package com.example.data.model

enum class DhikrPeriod(val title: String, val badgeLabel: String, val shortSubtitle: String) {
    MORNING(
        title = "Morning Dhikr",
        badgeLabel = "Now · morning",
        shortSubtitle = "Recite from Fajr prayer until Sunrise"
    ),
    EVENING(
        title = "Evening Dhikr",
        badgeLabel = "Now · evening",
        shortSubtitle = "Recite from Asr until Maghrib"
    ),
    BEDTIME(
        title = "Bedtime Dhikr",
        badgeLabel = "Now · bedtime",
        shortSubtitle = "Recite before Sleep"
    ),
}

enum class DhikrCategory(
    val id: String,
    val displayTitle: String,
    val shortTitle: String,
    val subtitle: String,
    val includedInStreak: Boolean,
) {
    MORNING(
        id = "morning",
        displayTitle = "Morning Dhikr",
        shortTitle = "Morning",
        subtitle = "Recite from Fajr prayer until Sunrise",
        includedInStreak = true,
    ),
    EVENING(
        id = "evening",
        displayTitle = "Evening Dhikr",
        shortTitle = "Evening",
        subtitle = "Recite from Asr until Maghrib",
        includedInStreak = true,
    ),
    BEDTIME(
        id = "bedtime",
        displayTitle = "Before sleep",
        shortTitle = "Bedtime",
        subtitle = "Recite before Sleep",
        includedInStreak = true,
    ),
    AFTER_SALAH(
        id = "after_salah",
        displayTitle = "After salah",
        shortTitle = "After salah",
        subtitle = "After every obligatory prayer",
        includedInStreak = false,
    ),
    CUSTOM(
        id = "custom",
        displayTitle = "Custom Dhikr",
        shortTitle = "Custom",
        subtitle = "Personal duas & collections",
        includedInStreak = false,
    ),
}

enum class AppearanceMode(val label: String) {
    AUTO("Auto (Time)"),
    DAY("Day"),
    NIGHT("Night"),
}

enum class ColorTheme(val label: String, val swatchHex: Long) {
    DEFAULT("Default", 0xFF86B889),
    INDIGO("Indigo", 0xFF7B74F5),
    EMERALD("Emerald", 0xFF28B884),
    SAPPHIRE("Sapphire", 0xFF3E95F7),
    AMBER("Amber", 0xFFF2A93B),
    ROSE("Rose", 0xFFEC6B8F),
    TEAL("Teal", 0xFF29BAC2),
    PLUM("Plum", 0xFFB06BE8),
    SLATE("Slate", 0xFF8CA4C0),
    GARNET("Garnet", 0xFFD9536F),
    COPPER("Copper", 0xFFD4845C),
    LAVENDER("Lavender", 0xFFA799FF),
}

enum class AppFontOption(val key: String, val label: String) {
    DEFAULT("default", "Lora"),
    PLUS_JAKARTA("jakarta", "Jakarta"),
    INTER("inter", "Inter"),
    MERRIWEATHER("merriweather", "Merriweather"),
    NUNITO("nunito", "Nunito");

    companion object {
        fun fromKey(key: String?): AppFontOption =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class FontTargetPage(val key: String, val label: String) {
    ALL("all", "All Pages"),
    HOME("home", "Home"),
    READER("reader", "Dhikr Reader"),
    SETTINGS("settings", "Settings"),
    COLLECTIONS("collections", "Bookmarks & Custom"),
    PROGRESS("progress", "Streak & Achievements");

    companion object {
        fun fromKey(key: String?): FontTargetPage? =
            entries.firstOrNull { it.key == key }
    }
}

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false,
    val hidesTranslationAndTransliteration: Boolean = false,
) {
    ENGLISH("en", "English", "English"),
    FRENCH("fr", "French", "Français"),
    SPANISH("es", "Spanish", "Español"),
    POLISH("pl", "Polish", "Polski"),
    GERMAN("de", "German", "Deutsch"),
    RUSSIAN("ru", "Russian", "Русский"),
    HAUSA("ha", "Hausa", "Hausa"),
    BOSNIAN("bs", "Bosnian", "Bosanski"),
    SOMALI("so", "Somali", "Soomaali"),
    BENGALI("bn", "Bengali", "বাংলা"),
    FARSI("fa", "Farsi", "فارسی", isRtl = true),
    URDU("ur", "Urdu", "اردو", isRtl = true),
    PASHTO("ps", "Afghani (Pashto)", "پښتو", isRtl = true),
    TURKISH("tr", "Turkish", "Türkçe"),
    ARABIC("ar", "Arabic", "العربية", isRtl = true, hidesTranslationAndTransliteration = true),
}

data class WordMeaning(
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val isSectionBreak: Boolean = false,
)

data class DhikrItem(
    val id: String,
    val category: DhikrCategory,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val wordByWord: List<WordMeaning> = emptyList(),
    val benefits: String,
    val reference: String,
    val targetCount: Int = 1,
    val isCustom: Boolean = false,
    val folderId: Long? = null,
    val isBookmarked: Boolean = false,
    val orderIndex: Int = 0,
)

data class CustomFolder(
    val id: Long,
    val name: String,
    val description: String,
    val iconKey: String,
    val colorIndex: Int,
    val createdAt: Long,
    val itemCount: Int = 0,
    val parentFolderId: Long? = null,
    val subfolderCount: Int = 0,
)

data class StreakDay(
    val dateKey: String, // yyyy-MM-dd
    val morningDone: Boolean = false,
    val eveningDone: Boolean = false,
    val bedtimeDone: Boolean = false,
) {
    val completedCount: Int
        get() = (if (morningDone) 1 else 0) + (if (eveningDone) 1 else 0) + (if (bedtimeDone) 1 else 0)

    val allThreeDone: Boolean
        get() = morningDone && eveningDone && bedtimeDone

    val anyDone: Boolean
        get() = morningDone || eveningDone || bedtimeDone
}

data class StreakStats(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalPerfectDays: Int = 0,
    val totalSessionsCompleted: Int = 0,
    val totalMorning: Int = 0,
    val totalEvening: Int = 0,
    val totalBedtime: Int = 0,
)

data class SalahStreakDay(
    val dateKey: String, // yyyy-MM-dd
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
) {
    fun isDone(prayer: SalahPrayer): Boolean = when (prayer) {
        SalahPrayer.FAJR -> fajrDone
        SalahPrayer.DHUHR -> dhuhrDone
        SalahPrayer.ASR -> asrDone
        SalahPrayer.MAGHRIB -> maghribDone
        SalahPrayer.ISHA -> ishaDone
    }

    val completedCount: Int
        get() = (if (fajrDone) 1 else 0) +
            (if (dhuhrDone) 1 else 0) +
            (if (asrDone) 1 else 0) +
            (if (maghribDone) 1 else 0) +
            (if (ishaDone) 1 else 0)

    val allFiveDone: Boolean
        get() = completedCount == 5

    val anyDone: Boolean
        get() = completedCount > 0
}

data class SalahStreakStats(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalAllFive: Int = 0,
    val totalFajr: Int = 0,
    val totalDhuhr: Int = 0,
    val totalAsr: Int = 0,
    val totalMaghrib: Int = 0,
    val totalIsha: Int = 0,
) {
    val totalSessionsCompleted: Int
        get() = totalFajr + totalDhuhr + totalAsr + totalMaghrib + totalIsha

    fun totalFor(prayer: SalahPrayer): Int = when (prayer) {
        SalahPrayer.FAJR -> totalFajr
        SalahPrayer.DHUHR -> totalDhuhr
        SalahPrayer.ASR -> totalAsr
        SalahPrayer.MAGHRIB -> totalMaghrib
        SalahPrayer.ISHA -> totalIsha
    }
}

data class AppSettings(
    val arabicFontSizeSp: Float = 27f,
    val transliterationFontSizeSp: Float = 15f,
    val translationFontSizeSp: Float = 15f,
    val wbwFontSizeSp: Float = 12f,
    val showTranslation: Boolean = true,
    val showTransliteration: Boolean = true,
    val showWordByWord: Boolean = false,
    val hapticFeedback: Boolean = true,
    val appearanceMode: AppearanceMode = AppearanceMode.AUTO,
    val colorTheme: ColorTheme = ColorTheme.DEFAULT,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = false,
    val morningReminderEnabled: Boolean = true,
    val morningReminderHour: Int = 6,
    val morningReminderMinute: Int = 0,
    val eveningReminderEnabled: Boolean = true,
    val eveningReminderHour: Int = 16,
    val eveningReminderMinute: Int = 30,
    val bedtimeReminderEnabled: Boolean = true,
    val bedtimeReminderHour: Int = 21,
    val bedtimeReminderMinute: Int = 30,
    val pinnedWidgetDhikrIds: List<String> = emptyList(),
    val widgetRotationHours: Int = 0, // 0 = off / manual tap only
    val disabledDhikrIds: Set<String> = emptySet(),
    val customDhikrPeriodMap: Map<String, String> = emptyMap(), // custom_X -> morning/evening/bedtime
    val dhikrOrderMap: Map<String, List<String>> = emptyMap(), // category.id -> ordered dhikr IDs
    val streakIncludedOverrides: Map<String, Boolean> = emptyMap(), // dhikr.id -> included in daily streak
    val morningTahlilTargetCount: Int = 10, // 10 (default) or 100 for combined Morning Tahlil
    val hijriDateCorrectionDays: Int = 0, // -3..+3 day offset
    val customBgMorningPath: String? = null,
    val customBgEveningPath: String? = null,
    val customContainerColorHex: Long? = null,
    val customContainerAlpha: Float = 0.75f,
    val customPrimaryTextHex: Long? = null,
    val customSecondaryTextHex: Long? = null,
    val customHeaderColorHex: Long? = null,
    val customTranslitColorHex: Long? = null,
    val customWbwColorHex: Long? = null,
    val selectedFontKey: String = AppFontOption.DEFAULT.key,
    val fontTargetPages: Set<String> = setOf(FontTargetPage.ALL.key),
    val seenTutorialFeatures: Set<String> = emptySet(),
    val guidedTourCompletedVersion: String? = null,
    val oneTapCompleteDhikrIds: Set<String> = emptySet(),
    val folderParentMap: Map<Long, Long> = emptyMap(),
    val folderDhikrIdsMap: Map<String, List<String>> = emptyMap(),
) {
    val pinnedWidgetDhikrId: String?
        get() = pinnedWidgetDhikrIds.firstOrNull()

    val selectedFont: AppFontOption
        get() = AppFontOption.fromKey(selectedFontKey)

    fun fontAppliesTo(page: FontTargetPage): Boolean {
        if (selectedFontKey == AppFontOption.DEFAULT.key) return false
        return fontTargetPages.contains(FontTargetPage.ALL.key) || fontTargetPages.contains(page.key)
    }

    /** Returns items ordered by saved custom sequence for [categoryId], preserving defaults for new items. */
    fun orderedItems(categoryId: String, items: List<DhikrItem>): List<DhikrItem> {
        val savedOrder = dhikrOrderMap[categoryId] ?: return items
        if (savedOrder.isEmpty() || items.size <= 1) return items
        val rank = HashMap<String, Int>(savedOrder.size)
        savedOrder.forEachIndexed { idx, id -> rank[id] = idx }
        return items.withIndex()
            .sortedWith(
                compareBy<IndexedValue<DhikrItem>>(
                    { rank[it.value.id] ?: Int.MAX_VALUE },
                    { it.index },
                )
            )
            .map { it.value }
    }

    /** Whether [item] counts toward its category's daily streak requirement. */
    fun isDhikrIncludedInStreak(item: DhikrItem): Boolean {
        streakIncludedOverrides[item.id]?.let { return it }
        val assignedCatId = customDhikrPeriodMap[item.id]
        if (assignedCatId != null) {
            return DhikrCategory.entries.firstOrNull { it.id == assignedCatId }?.includedInStreak ?: false
        }
        return item.category.includedInStreak
    }

    /** Whether [dhikrId] uses 1-tap complete mode instead of the default tap counter. */
    fun isOneTapComplete(dhikrId: String): Boolean = oneTapCompleteDhikrIds.contains(dhikrId)
}
