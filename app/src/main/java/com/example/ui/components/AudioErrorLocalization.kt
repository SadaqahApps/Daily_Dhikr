package com.example.ui.components

import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations

internal fun localizeAudioError(raw: String, lang: AppLanguage): String {
    if (lang == AppLanguage.ENGLISH) return raw
    return when {
        raw.contains("session", ignoreCase = true) ->
            DhikrTranslations.ui("audio_err_no_session", lang, raw)
        raw.contains("No Muhammad Jumah", ignoreCase = true) ->
            DhikrTranslations.ui("audio_err_no_recording", lang, raw)
        raw.contains("offline", ignoreCase = true) ->
            DhikrTranslations.ui("audio_err_offline", lang, raw)
        raw.contains("audio focus", ignoreCase = true) ->
            DhikrTranslations.ui("audio_err_focus", lang, raw)
        raw.contains("pause", ignoreCase = true) ||
            raw.contains("resume", ignoreCase = true) ||
            raw.contains("repeat", ignoreCase = true) ||
            raw.contains("playback failed", ignoreCase = true) ->
            DhikrTranslations.ui("audio_err_failed", lang, raw)
        else -> raw
    }
}
