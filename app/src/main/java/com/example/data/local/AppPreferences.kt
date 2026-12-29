package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.example.BuildConfig
import com.example.data.model.AppFontOption
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.ColorTheme
import com.example.data.model.FontTargetPage
import com.example.data.translations.DhikrTranslations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed reactive settings store so both Compose (via StateFlow)
 * and synchronous Android components (AppWidgetProviders / AlarmManager receivers)
 * share a single source of truth.
 */
class AppPreferences(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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
        val selectedLang = resolveSelectedLanguage()
        val pinnedRaw = prefs.getString(KEY_PINNED_WIDGET_IDS, null)
        val pinnedList = when {
            !pinnedRaw.isNullOrBlank() -> pinnedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            else -> prefs.getString(KEY_PINNED_WIDGET_ID, null)?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
        }
        val disabledSet = prefs.getStringSet(KEY_DISABLED_DHIKR_IDS, emptySet())?.toSet() ?: emptySet()
        val periodMapRaw = prefs.getString(KEY_CUSTOM_DHIKR_PERIODS, null)
        val periodMap = deserializeMap(periodMapRaw)
        val orderMap = deserializeListMap(prefs.getString(KEY_DHIKR_ORDER_MAP, null))
        val streakOverrides = deserializeBoolMap(prefs.getString(KEY_STREAK_INCLUDED_OVERRIDES, null))
        val folderParentMap = deserializeLongMap(prefs.getString(KEY_FOLDER_PARENT_MAP, null))
        val folderDhikrIdsMap = deserializeListMap(prefs.getString(KEY_FOLDER_DHIKR_IDS_MAP, null))
        val fontPages = prefs.getStringSet(KEY_FONT_TARGET_PAGES, null)?.toSet()
            ?.takeIf { it.isNotEmpty() } ?: setOf(FontTargetPage.ALL.key)
        return AppSettings(
            arabicFontSizeSp = prefs.getFloat(KEY_ARABIC_SIZE, 27f),
            transliterationFontSizeSp = prefs.getFloat(KEY_TRANSLIT_SIZE, 15f),
            translationFontSizeSp = prefs.getFloat(KEY_TRANSLATION_SIZE, 15f),
            wbwFontSizeSp = prefs.getFloat(KEY_WBW_SIZE, 12f).coerceIn(9f, 22f),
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
            dhikrOrderMap = orderMap,
            streakIncludedOverrides = streakOverrides,
            morningTahlilTargetCount = if (prefs.getInt(KEY_MORNING_TAHLIL_COUNT, 10) == 100) 100 else 10,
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
            seenTutorialFeatures = prefs.getStringSet(KEY_SEEN_TUTORIAL_FEATURES, emptySet())?.toSet() ?: emptySet(),
            guidedTourCompletedVersion = prefs.getString(KEY_GUIDED_TOUR_COMPLETED_VERSION, null)?.takeIf { it.isNotBlank() },
            oneTapCompleteDhikrIds = prefs.getStringSet(KEY_ONE_TAP_COMPLETE_DHIKR_IDS, emptySet())?.toSet() ?: emptySet(),
            folderParentMap = folderParentMap,
            folderDhikrIdsMap = folderDhikrIdsMap,
        )
    }

    private fun resolveSelectedLanguage(): AppLanguage {
        val manual = prefs.getBoolean(KEY_LANGUAGE_EXPLICIT, false)
        val savedCode = prefs.getString(KEY_SELECTED_LANGUAGE, null)
        // Preserve explicit selections and non-English choices saved on earlier app versions.
        if (manual || (!savedCode.isNullOrBlank() && savedCode != AppLanguage.ENGLISH.code)) {
            return AppLanguage.entries.firstOrNull { it.code == savedCode }
                ?: DhikrTranslations.detectSystemLanguage(appContext)
        }
        return DhikrTranslations.detectSystemLanguage(appContext)
    }

    fun selectLanguage(language: AppLanguage) {
        prefs.edit()
            .putString(KEY_SELECTED_LANGUAGE, language.code)
            .putBoolean(KEY_LANGUAGE_EXPLICIT, true)
            .apply()
        _settings.value = readSettings()
    }

    fun refreshSystemLanguageIfAutomatic() {
        val manual = prefs.getBoolean(KEY_LANGUAGE_EXPLICIT, false)
        val savedCode = prefs.getString(KEY_SELECTED_LANGUAGE, null)
        if (manual || (!savedCode.isNullOrBlank() && savedCode != AppLanguage.ENGLISH.code)) {
            return
        }
        val latest = readSettings()
        if (_settings.value.selectedLanguage != latest.selectedLanguage) {
            _settings.value = latest
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val previous = readSettings()
        val updated = transform(previous)
        val languageChanged = updated.selectedLanguage != previous.selectedLanguage
        val distinctPinned = updated.pinnedWidgetDhikrIds.filter { it.isNotBlank() }.distinct()
        val clampedAlpha = updated.customContainerAlpha.coerceIn(0.20f, 1.0f)
        val cleanPages = updated.fontTargetPages.ifEmpty { setOf(FontTargetPage.ALL.key) }
        prefs.edit()
            .putFloat(KEY_ARABIC_SIZE, updated.arabicFontSizeSp)
            .putFloat(KEY_TRANSLIT_SIZE, updated.transliterationFontSizeSp)
            .putFloat(KEY_TRANSLATION_SIZE, updated.translationFontSizeSp)
            .putFloat(KEY_WBW_SIZE, updated.wbwFontSizeSp.coerceIn(9f, 22f))
            .putBoolean(KEY_SHOW_TRANSLATION, updated.showTranslation)
            .putBoolean(KEY_SHOW_TRANSLIT, updated.showTransliteration)
            .putBoolean(KEY_SHOW_WBW, updated.showWordByWord)
            .putBoolean(KEY_HAPTIC, updated.hapticFeedback)
            .putString(KEY_APPEARANCE_MODE, updated.appearanceMode.name)
            .putString(KEY_COLOR_THEME, updated.colorTheme.name)
            .apply {
                if (languageChanged) {
                    putString(KEY_SELECTED_LANGUAGE, updated.selectedLanguage.code)
                    putBoolean(KEY_LANGUAGE_EXPLICIT, true)
                }
            }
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
            .putString(KEY_DHIKR_ORDER_MAP, serializeListMap(updated.dhikrOrderMap))
            .putString(KEY_STREAK_INCLUDED_OVERRIDES, serializeBoolMap(updated.streakIncludedOverrides))
            .putInt(KEY_MORNING_TAHLIL_COUNT, if (updated.morningTahlilTargetCount == 100) 100 else 10)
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
            .putStringSet(KEY_SEEN_TUTORIAL_FEATURES, updated.seenTutorialFeatures.toSet())
            .apply {
                val ver = updated.guidedTourCompletedVersion?.takeIf { it.isNotBlank() }
                if (ver == null) remove(KEY_GUIDED_TOUR_COMPLETED_VERSION)
                else putString(KEY_GUIDED_TOUR_COMPLETED_VERSION, ver)
            }
            .putStringSet(KEY_ONE_TAP_COMPLETE_DHIKR_IDS, updated.oneTapCompleteDhikrIds.toSet())
            .putString(KEY_FOLDER_PARENT_MAP, serializeLongMap(updated.folderParentMap))
            .putString(KEY_FOLDER_DHIKR_IDS_MAP, serializeListMap(updated.folderDhikrIdsMap))
            .apply()
        _settings.value = updated.copy(
            pinnedWidgetDhikrIds = distinctPinned,
            morningTahlilTargetCount = if (updated.morningTahlilTargetCount == 100) 100 else 10,
            hijriDateCorrectionDays = updated.hijriDateCorrectionDays.coerceIn(-3, 3),
            customContainerAlpha = clampedAlpha,
            fontTargetPages = cleanPages,
            seenTutorialFeatures = updated.seenTutorialFeatures.toSet(),
            guidedTourCompletedVersion = updated.guidedTourCompletedVersion?.takeIf { it.isNotBlank() },
            oneTapCompleteDhikrIds = updated.oneTapCompleteDhikrIds.toSet(),
            folderParentMap = updated.folderParentMap.toMap(),
            folderDhikrIdsMap = updated.folderDhikrIdsMap.toMap(),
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
            .putBoolean("$KEY_WIDGET_CUSTOMIZED_PREFIX$appWidgetId", true)
            .putString("$KEY_WIDGET_IDS_PREFIX$appWidgetId", cleanIds.joinToString(","))
            .putInt("$KEY_WIDGET_ROT_PREFIX$appWidgetId", safeHours)
            .putInt("$KEY_WIDGET_IDX_PREFIX$appWidgetId", 0)
            .putLong("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId", System.currentTimeMillis())
            .apply()
        _settings.value = readSettings()
    }

    fun hasExplicitWidgetConfigForInstance(appWidgetId: Int): Boolean =
        prefs.getBoolean("$KEY_WIDGET_CUSTOMIZED_PREFIX$appWidgetId", false)

    fun getWidgetDhikrIdsForInstance(appWidgetId: Int): List<String> {
        val raw = prefs.getString("$KEY_WIDGET_IDS_PREFIX$appWidgetId", null)
        if (!raw.isNullOrBlank()) {
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }
        val legacy = prefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null)
        if (!legacy.isNullOrBlank()) {
            return listOf(legacy)
        }
        return emptyList()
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
            .remove("$KEY_WIDGET_CUSTOMIZED_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_ROT_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_IDX_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_LAST_ROT_PREFIX$appWidgetId")
            .apply()
    }

    /** Clears instance-specific overrides so widgets reflect the current bookmarked duas and rotation. */
    fun syncBookmarkWidgetConfigToInstance(appWidgetId: Int, forceClearCustom: Boolean = false) {
        val current = readSettings()
        prefs.edit().apply {
            if (forceClearCustom || !hasExplicitWidgetConfigForInstance(appWidgetId)) {
                remove("$KEY_WIDGET_PREFIX$appWidgetId")
                remove("$KEY_WIDGET_IDS_PREFIX$appWidgetId")
                remove("$KEY_WIDGET_CUSTOMIZED_PREFIX$appWidgetId")
            }
            putInt("$KEY_WIDGET_ROT_PREFIX$appWidgetId", current.widgetRotationHours)
        }.apply()
    }

    // ── Guided Tour Completion (One-Time Launch Tracking Across App Updates) ─

    fun currentAppVersionKey(): String {
        return runCatching {
            val pInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            val vName = pInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
            "$vName+$vCode"
        }.getOrElse {
            "${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
        }
    }

    fun getGuidedTourCompletedVersion(): String? =
        prefs.getString(KEY_GUIDED_TOUR_COMPLETED_VERSION, null)?.takeIf { it.isNotBlank() }

    @Suppress("UNUSED_PARAMETER")
    fun shouldAutoShowGuidedTour(installedVersion: String = currentAppVersionKey()): Boolean =
        getGuidedTourCompletedVersion() == null

    fun markGuidedTourCompleted(version: String = currentAppVersionKey()) {
        update { cur ->
            if (cur.guidedTourCompletedVersion == version) cur
            else cur.copy(guidedTourCompletedVersion = version)
        }
    }

    // ── In-App Update Check Cache ─────────────────────────────────────────────

    fun getLastUpdateCheckMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)

    fun getLastUpdateSummary(): String? = prefs.getString(KEY_LAST_UPDATE_SUMMARY, null)

    fun getLastKnownLatestVersion(): String? = prefs.getString(KEY_LAST_KNOWN_LATEST_VERSION, null)

    fun setUpdateCheckResult(
        epochMs: Long,
        latestVersion: String?,
        summary: String,
    ) {
        prefs.edit()
            .putLong(KEY_LAST_UPDATE_CHECK_MS, epochMs)
            .putString(KEY_LAST_KNOWN_LATEST_VERSION, latestVersion)
            .putString(KEY_LAST_UPDATE_SUMMARY, summary)
            .apply()
    }

    fun getDismissedUpdateVersion(): String? = prefs.getString(KEY_DISMISSED_UPDATE_VERSION, null)

    fun setDismissedUpdateVersion(version: String?) {
        prefs.edit().apply {
            if (version.isNullOrBlank()) remove(KEY_DISMISSED_UPDATE_VERSION)
            else putString(KEY_DISMISSED_UPDATE_VERSION, version)
        }.apply()
    }

    fun getDownloadedApkPath(): String? = prefs.getString(KEY_DOWNLOADED_APK_PATH, null)

    fun getDownloadedApkVersion(): String? = prefs.getString(KEY_DOWNLOADED_APK_VERSION, null)

    fun setDownloadedApk(version: String, path: String) {
        prefs.edit()
            .putString(KEY_DOWNLOADED_APK_VERSION, version)
            .putString(KEY_DOWNLOADED_APK_PATH, path)
            .apply()
    }

    fun clearDownloadedApk() {
        prefs.edit()
            .remove(KEY_DOWNLOADED_APK_VERSION)
            .remove(KEY_DOWNLOADED_APK_PATH)
            .apply()
    }

    fun getActiveUpdateDownloadId(): Long = prefs.getLong(KEY_ACTIVE_UPDATE_DOWNLOAD_ID, -1L)

    fun setActiveUpdateDownloadId(downloadId: Long) {
        prefs.edit().putLong(KEY_ACTIVE_UPDATE_DOWNLOAD_ID, downloadId).apply()
    }

    // ── Backend-Only Approximate Location Cache (After-Salah Tab Timing) ─────

    fun getApproxLocation(): Pair<Double, Double>? {
        if (!prefs.contains(KEY_APPROX_LAT_BITS) || !prefs.contains(KEY_APPROX_LON_BITS)) return null
        val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_APPROX_LAT_BITS, 0L))
        val lon = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_APPROX_LON_BITS, 0L))
        return if (lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0) {
            lat to lon
        } else {
            null
        }
    }

    fun setApproxLocation(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return
        prefs.edit()
            .putLong(KEY_APPROX_LAT_BITS, java.lang.Double.doubleToRawLongBits(latitude))
            .putLong(KEY_APPROX_LON_BITS, java.lang.Double.doubleToRawLongBits(longitude))
            .apply()
    }

    fun hasPromptedApproxLocation(): Boolean = prefs.getBoolean(KEY_APPROX_LOC_PROMPTED, false)

    fun markApproxLocationPrompted() {
        prefs.edit().putBoolean(KEY_APPROX_LOC_PROMPTED, true).apply()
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

    private fun serializeLongMap(map: Map<Long, Long>): String {
        return map.entries
            .filter { it.key != it.value }
            .joinToString(";") { "${it.key}|${it.value}" }
    }

    private fun deserializeLongMap(raw: String?): Map<Long, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<Long, Long>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size == 2) {
                val k = parts[0].toLongOrNull()
                val v = parts[1].toLongOrNull()
                if (k != null && v != null && k != v) {
                    out[k] = v
                }
            }
        }
        return out
    }

    private fun serializeListMap(map: Map<String, List<String>>): String {
        return map.entries
            .filter { it.key.isNotBlank() && it.value.isNotEmpty() }
            .joinToString(";") { (k, list) ->
                val clean = list.filter { it.isNotBlank() }.distinct().joinToString(",")
                "$k|$clean"
            }
    }

    private fun deserializeListMap(raw: String?): Map<String, List<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<String, List<String>>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                val ids = parts[1].split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                if (ids.isNotEmpty()) out[parts[0]] = ids
            }
        }
        return out
    }

    private fun serializeBoolMap(map: Map<String, Boolean>): String {
        return map.entries
            .filter { it.key.isNotBlank() }
            .joinToString(";") { "${it.key}|${if (it.value) "1" else "0"}" }
    }

    private fun deserializeBoolMap(raw: String?): Map<String, Boolean> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<String, Boolean>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size == 2 && parts[0].isNotBlank()) {
                when (parts[1]) {
                    "1", "true" -> out[parts[0]] = true
                    "0", "false" -> out[parts[0]] = false
                }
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
        private const val KEY_WBW_SIZE = "wbw_font_size"
        private const val KEY_SHOW_TRANSLATION = "show_translation"
        private const val KEY_SHOW_TRANSLIT = "show_transliteration"
        private const val KEY_SHOW_WBW = "show_word_by_word"
        private const val KEY_SEEN_TUTORIAL_FEATURES = "seen_tutorial_features"
        private const val KEY_GUIDED_TOUR_COMPLETED_VERSION = "guided_tour_completed_version"
        const val CURRENT_GUIDED_TOUR_VERSION = "1.1.0"
        private const val KEY_ONE_TAP_COMPLETE_DHIKR_IDS = "one_tap_complete_dhikr_ids"
        private const val KEY_FOLDER_PARENT_MAP = "folder_parent_map"
        private const val KEY_FOLDER_DHIKR_IDS_MAP = "folder_dhikr_ids_map"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_COLOR_THEME = "color_theme"
        private const val KEY_SELECTED_LANGUAGE = "selected_language"
        private const val KEY_LANGUAGE_EXPLICIT = "selected_language_explicit"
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
        private const val KEY_DHIKR_ORDER_MAP = "dhikr_order_map"
        private const val KEY_STREAK_INCLUDED_OVERRIDES = "streak_included_overrides"
        private const val KEY_MORNING_TAHLIL_COUNT = "morning_tahlil_target_count"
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
        private const val KEY_WIDGET_CUSTOMIZED_PREFIX = "widget_customized_"
        private const val KEY_WIDGET_ROT_PREFIX = "widget_rot_hours_"
        private const val KEY_WIDGET_IDX_PREFIX = "widget_idx_"
        private const val KEY_WIDGET_LAST_ROT_PREFIX = "widget_last_rot_"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
        private const val KEY_LAST_KNOWN_LATEST_VERSION = "last_known_latest_version"
        private const val KEY_LAST_UPDATE_SUMMARY = "last_update_summary"
        private const val KEY_DISMISSED_UPDATE_VERSION = "dismissed_update_version"
        private const val KEY_DOWNLOADED_APK_PATH = "downloaded_apk_path"
        private const val KEY_DOWNLOADED_APK_VERSION = "downloaded_apk_version"
        private const val KEY_ACTIVE_UPDATE_DOWNLOAD_ID = "active_update_download_id"
        private const val KEY_APPROX_LAT_BITS = "approx_lat_bits"
        private const val KEY_APPROX_LON_BITS = "approx_lon_bits"
        private const val KEY_APPROX_LOC_PROMPTED = "approx_location_prompted"
    }
}
