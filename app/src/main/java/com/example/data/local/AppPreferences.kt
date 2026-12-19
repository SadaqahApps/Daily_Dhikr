package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppFontOption
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.ColorTheme
import com.example.data.model.FontTargetPage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed reactive settings store so both Compose (via StateFlow)
 * and synchronous Android components (AppWidgetProviders / AlarmManager receivers)
 * share a single source of truth.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = readSettings()

    private fun readSettings(): AppSettings {
        val modeName = prefs.getString(KEY_APPEARANCE_MODE, AppearanceMode.AUTO.name)
        val mode = try {
            AppearanceMode.valueOf(modeName ?: AppearanceMode.AUTO.name)
        } catch (_: Exception) {
            AppearanceMode.AUTO
        }
        val colorName = prefs.getString(KEY_COLOR_THEME, ColorTheme.DEFAULT.name)
        val colorTheme = try {
            ColorTheme.valueOf(colorName ?: ColorTheme.DEFAULT.name)
        } catch (_: Exception) {
            ColorTheme.DEFAULT
        }
        val langCode = prefs.getString(KEY_SELECTED_LANGUAGE, AppLanguage.ENGLISH.code)
        val selectedLang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ENGLISH
        val pinnedRaw = prefs.getString(KEY_PINNED_WIDGET_IDS, null)
        val pinnedList = when {
            !pinnedRaw.isNullOrBlank() -> pinnedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            else -> prefs.getString(KEY_PINNED_WIDGET_ID, null)?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
        }
        val disabledSet = prefs.getStringSet(KEY_DISABLED_DHIKR_IDS, emptySet())?.toSet() ?: emptySet()
        val periodMapRaw = prefs.getString(KEY_CUSTOM_DHIKR_PERIODS, null)
        val periodMap = deserializeMap(periodMapRaw)
        val fontPages = prefs.getStringSet(KEY_FONT_TARGET_PAGES, null)?.toSet()
            ?.takeIf { it.isNotEmpty() } ?: setOf(FontTargetPage.ALL.key)
        return AppSettings(
            arabicFontSizeSp = prefs.getFloat(KEY_ARABIC_SIZE, 27f),
            transliterationFontSizeSp = prefs.getFloat(KEY_TRANSLIT_SIZE, 15f),
            translationFontSizeSp = prefs.getFloat(KEY_TRANSLATION_SIZE, 15f),
            showTranslation = prefs.getBoolean(KEY_SHOW_TRANSLATION, true),
            showTransliteration = prefs.getBoolean(KEY_SHOW_TRANSLIT, true),
            showWordByWord = prefs.getBoolean(KEY_SHOW_WBW, false),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
            appearanceMode = mode,
            colorTheme = colorTheme,
            selectedLanguage = selectedLang,
            notificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, false),
            morningReminderEnabled = prefs.getBoolean(KEY_MORNING_NOTIF_EN, true),
            morningReminderHour = prefs.getInt(KEY_MORNING_HOUR, 6),
            morningReminderMinute = prefs.getInt(KEY_MORNING_MIN, 0),
            eveningReminderEnabled = prefs.getBoolean(KEY_EVENING_NOTIF_EN, true),
            eveningReminderHour = prefs.getInt(KEY_EVENING_HOUR, 16),
            eveningReminderMinute = prefs.getInt(KEY_EVENING_MIN, 30),
            bedtimeReminderEnabled = prefs.getBoolean(KEY_BEDTIME_NOTIF_EN, true),
            bedtimeReminderHour = prefs.getInt(KEY_BEDTIME_HOUR, 21),
            bedtimeReminderMinute = prefs.getInt(KEY_BEDTIME_MIN, 30),
            pinnedWidgetDhikrIds = pinnedList,
            widgetRotationHours = prefs.getInt(KEY_WIDGET_ROTATION_HOURS, 0),
            disabledDhikrIds = disabledSet,
            customDhikrPeriodMap = periodMap,
            hijriDateCorrectionDays = prefs.getInt(KEY_HIJRI_CORRECTION, 0).coerceIn(-3, 3),
            customBgMorningPath = prefs.getString(KEY_CUSTOM_BG_MORNING, null)?.takeIf { it.isNotBlank() },
            customBgEveningPath = prefs.getString(KEY_CUSTOM_BG_EVENING, null)?.takeIf { it.isNotBlank() },
            customContainerColorHex = readOptionalLong(KEY_CUSTOM_CONTAINER_HEX),
            customContainerAlpha = prefs.getFloat(KEY_CUSTOM_CONTAINER_ALPHA, 0.75f).coerceIn(0.20f, 1.0f),
            customPrimaryTextHex = readOptionalLong(KEY_CUSTOM_PRIMARY_TEXT_HEX),
            customSecondaryTextHex = readOptionalLong(KEY_CUSTOM_SECONDARY_TEXT_HEX),
            customHeaderColorHex = readOptionalLong(KEY_CUSTOM_HEADER_HEX),
            customTranslitColorHex = readOptionalLong(KEY_CUSTOM_TRANSLIT_HEX),
            customWbwColorHex = readOptionalLong(KEY_CUSTOM_WBW_HEX),
            selectedFontKey = prefs.getString(KEY_SELECTED_FONT, AppFontOption.DEFAULT.key) ?: AppFontOption.DEFAULT.key,
            fontTargetPages = fontPages,
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(readSettings())
        val distinctPinned = updated.pinnedWidgetDhikrIds.filter { it.isNotBlank() }.distinct()
        val clampedAlpha = updated.customContainerAlpha.coerceIn(0.20f, 1.0f)
        val cleanPages = updated.fontTargetPages.ifEmpty { setOf(FontTargetPage.ALL.key) }
        prefs.edit()
            .putFloat(KEY_ARABIC_SIZE, updated.arabicFontSizeSp)
            .putFloat(KEY_TRANSLIT_SIZE, updated.transliterationFontSizeSp)
            .putFloat(KEY_TRANSLATION_SIZE, updated.translationFontSizeSp)
            .putBoolean(KEY_SHOW_TRANSLATION, updated.showTranslation)
            .putBoolean(KEY_SHOW_TRANSLIT, updated.showTransliteration)
            .putBoolean(KEY_SHOW_WBW, updated.showWordByWord)
            .putBoolean(KEY_HAPTIC, updated.hapticFeedback)
            .putString(KEY_APPEARANCE_MODE, updated.appearanceMode.name)
            .putString(KEY_COLOR_THEME, updated.colorTheme.name)
            .putString(KEY_SELECTED_LANGUAGE, updated.selectedLanguage.code)
            .putBoolean(KEY_NOTIF_ENABLED, updated.notificationsEnabled)
            .putBoolean(KEY_MORNING_NOTIF_EN, updated.morningReminderEnabled)
            .putInt(KEY_MORNING_HOUR, updated.morningReminderHour)
            .putInt(KEY_MORNING_MIN, updated.morningReminderMinute)
            .putBoolean(KEY_EVENING_NOTIF_EN, updated.eveningReminderEnabled)
            .putInt(KEY_EVENING_HOUR, updated.eveningReminderHour)
            .putInt(KEY_EVENING_MIN, updated.eveningReminderMinute)
            .putBoolean(KEY_BEDTIME_NOTIF_EN, updated.bedtimeReminderEnabled)
            .putInt(KEY_BEDTIME_HOUR, updated.bedtimeReminderHour)
            .putInt(KEY_BEDTIME_MIN, updated.bedtimeReminderMinute)
            .putString(KEY_PINNED_WIDGET_ID, distinctPinned.firstOrNull())
            .putString(KEY_PINNED_WIDGET_IDS, distinctPinned.joinToString(","))
            .putInt(KEY_WIDGET_ROTATION_HOURS, updated.widgetRotationHours.coerceAtLeast(0))
            .putStringSet(KEY_DISABLED_DHIKR_IDS, updated.disabledDhikrIds.toSet())
            .putString(KEY_CUSTOM_DHIKR_PERIODS, serializeMap(updated.customDhikrPeriodMap))
            .putInt(KEY_HIJRI_CORRECTION, updated.hijriDateCorrectionDays.coerceIn(-3, 3))
            .putString(KEY_CUSTOM_BG_MORNING, updated.customBgMorningPath)
            .putString(KEY_CUSTOM_BG_EVENING, updated.customBgEveningPath)
            .putOptionalLong(KEY_CUSTOM_CONTAINER_HEX, updated.customContainerColorHex)
            .putFloat(KEY_CUSTOM_CONTAINER_ALPHA, clampedAlpha)
            .putOptionalLong(KEY_CUSTOM_PRIMARY_TEXT_HEX, updated.customPrimaryTextHex)
            .putOptionalLong(KEY_CUSTOM_SECONDARY_TEXT_HEX, updated.customSecondaryTextHex)
            .putOptionalLong(KEY_CUSTOM_HEADER_HEX, updated.customHeaderColorHex)
            .putOptionalLong(KEY_CUSTOM_TRANSLIT_HEX, updated.customTranslitColorHex)
            .putOptionalLong(KEY_CUSTOM_WBW_HEX, updated.customWbwColorHex)
            .putString(KEY_SELECTED_FONT, updated.selectedFontKey)
            .putStringSet(KEY_FONT_TARGET_PAGES, cleanPages)
            .apply()
        _settings.value = updated.copy(
            pinnedWidgetDhikrIds = distinctPinned,
            hijriDateCorrectionDays = updated.hijriDateCorrectionDays.coerceIn(-3, 3),
            customContainerAlpha = clampedAlpha,
            fontTargetPages = cleanPages,
        )
    }

    fun setWidgetConfigForInstance(
        appWidgetId: Int,
        dhikrIds: List<String>,
        rotationHours: Int,
    ) {
        val cleanIds = dhikrIds.filter { it.isNotBlank() }.distinct()
        val safeHours = rotationHours.coerceAtLeast(0)
        prefs.edit()
            .putString(KEY_PINNED_WIDGET_ID, cleanIds.firstOrNull())
            .putString(KEY_PINNED_WIDGET_IDS, cleanIds.joinToString(","))
            .putInt(KEY_WIDGET_ROTATION_HOURS, safeHours)
            .putString("$KEY_WIDGET_IDS_PREFIX$appWidgetId", cleanIds.joinToString(","))
            .putInt("$KEY_WIDGET_ROT_PREFIX$appWidgetId", safeHours)
            .putInt("$KEY_WIDGET_IDX_PREFIX$appWidgetId", 0)
            .putLong("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId", System.currentTimeMillis())
            .apply()
        _settings.value = readSettings()
    }

    fun getWidgetDhikrIdsForInstance(appWidgetId: Int): List<String> {
        val raw = prefs.getString("$KEY_WIDGET_IDS_PREFIX$appWidgetId", null)
        if (!raw.isNullOrBlank()) {
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }
        val legacy = prefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null)
        if (!legacy.isNullOrBlank()) {
            return listOf(legacy)
        }
        return readSettings().pinnedWidgetDhikrIds
    }

    fun getWidgetRotationHoursForInstance(appWidgetId: Int): Int {
        return if (prefs.contains("$KEY_WIDGET_ROT_PREFIX$appWidgetId")) {
            prefs.getInt("$KEY_WIDGET_ROT_PREFIX$appWidgetId", 0)
        } else {
            prefs.getInt(KEY_WIDGET_ROTATION_HOURS, 0)
        }
    }

    fun getWidgetCurrentIndexForInstance(appWidgetId: Int): Int =
        prefs.getInt("$KEY_WIDGET_IDX_PREFIX$appWidgetId", 0).coerceAtLeast(0)

    fun setWidgetCurrentIndexForInstance(appWidgetId: Int, index: Int) {
        prefs.edit()
            .putInt("$KEY_WIDGET_IDX_PREFIX$appWidgetId", index.coerceAtLeast(0))
            .putLong("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId", System.currentTimeMillis())
            .apply()
    }

    fun getWidgetLastRotateMsForInstance(appWidgetId: Int): Long =
        prefs.getLong("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId", 0L)

    fun clearWidgetInstance(appWidgetId: Int) {
        prefs.edit()
            .remove("$KEY_WIDGET_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_IDS_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_ROT_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_IDX_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId")
            .apply()
    }

    /** Clears instance-specific overrides so all widgets reflect the global pin/rotation list. */
    fun syncGlobalWidgetConfigToInstance(appWidgetId: Int) {
        val current = readSettings()
        prefs.edit()
            .remove("$KEY_WIDGET_PREFIX$appWidgetId")
            .putString("$KEY_WIDGET_IDS_PREFIX$appWidgetId", current.pinnedWidgetDhikrIds.joinToString(","))
            .putInt("$KEY_WIDGET_ROT_PREFIX$appWidgetId", current.widgetRotationHours)
            .apply()
    }

    private fun serializeMap(map: Map<String, String>): String {
        return map.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .joinToString(";") { "${it.key}|${it.value}" }
    }

    private fun deserializeMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<String, String>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                out[parts[0]] = parts[1]
            }
        }
        return out
    }

    private fun readOptionalLong(key: String): Long? =
        if (prefs.contains(key)) prefs.getLong(key, 0L) else null

    private fun SharedPreferences.Editor.putOptionalLong(key: String, value: Long?): SharedPreferences.Editor {
        if (value == null) remove(key) else putLong(key, value)
        return this
    }

    companion object {
        private const val PREFS_NAME = "daily_dhikr_prefs"
        private const val KEY_ARABIC_SIZE = "arabic_font_size"
        private const val KEY_TRANSLIT_SIZE = "translit_font_size"
        private const val KEY_TRANSLATION_SIZE = "translation_font_size"
        private const val KEY_SHOW_TRANSLATION = "show_translation"
        private const val KEY_SHOW_TRANSLIT = "show_transliteration"
        private const val KEY_SHOW_WBW = "show_word_by_word"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_COLOR_THEME = "color_theme"
        private const val KEY_SELECTED_LANGUAGE = "selected_language"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_MORNING_NOTIF_EN = "morning_notif_en"
        private const val KEY_MORNING_HOUR = "morning_hour"
        private const val KEY_MORNING_MIN = "morning_min"
        private const val KEY_EVENING_NOTIF_EN = "evening_notif_en"
        private const val KEY_EVENING_HOUR = "evening_hour"
        private const val KEY_EVENING_MIN = "evening_min"
        private const val KEY_BEDTIME_NOTIF_EN = "bedtime_notif_en"
        private const val KEY_BEDTIME_HOUR = "bedtime_hour"
        private const val KEY_BEDTIME_MIN = "bedtime_min"
        private const val KEY_PINNED_WIDGET_ID = "pinned_widget_dhikr_id"
        private const val KEY_PINNED_WIDGET_IDS = "pinned_widget_dhikr_ids"
        private const val KEY_WIDGET_ROTATION_HOURS = "widget_rotation_hours"
        private const val KEY_DISABLED_DHIKR_IDS = "disabled_dhikr_ids"
        private const val KEY_CUSTOM_DHIKR_PERIODS = "custom_dhikr_periods"
        private const val KEY_HIJRI_CORRECTION = "hijri_date_correction_days"
        private const val KEY_CUSTOM_BG_MORNING = "custom_bg_morning_path"
        private const val KEY_CUSTOM_BG_EVENING = "custom_bg_evening_path"
        private const val KEY_CUSTOM_CONTAINER_HEX = "custom_container_color_hex"
        private const val KEY_CUSTOM_CONTAINER_ALPHA = "custom_container_alpha"
        private const val KEY_CUSTOM_PRIMARY_TEXT_HEX = "custom_primary_text_hex"
        private const val KEY_CUSTOM_SECONDARY_TEXT_HEX = "custom_secondary_text_hex"
        private const val KEY_CUSTOM_HEADER_HEX = "custom_header_color_hex"
        private const val KEY_CUSTOM_TRANSLIT_HEX = "custom_translit_color_hex"
        private const val KEY_CUSTOM_WBW_HEX = "custom_wbw_color_hex"
        private const val KEY_SELECTED_FONT = "selected_font_key"
        private const val KEY_FONT_TARGET_PAGES = "font_target_pages"
        private const val KEY_WIDGET_PREFIX = "widget_dhikr_"
        private const val KEY_WIDGET_IDS_PREFIX = "widget_dhikr_ids_"
        private const val KEY_WIDGET_ROT_PREFIX = "widget_rot_hours_"
        private const val KEY_WIDGET_IDX_PREFIX = "widget_idx_"
        private const val KEY_WIDGET_LAST_ROT_PREFIX = "widget_last_rot_"
    }
}
