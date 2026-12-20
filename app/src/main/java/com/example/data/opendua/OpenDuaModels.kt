package com.example.data.opendua

import com.example.data.model.DhikrCategory

data class OpenDuaEntryRef(
    val entryId: String,
    val preferredVariationId: String = "standard",
    val isCombinedRecording: Boolean = false,
    val combinedNote: String? = null,
    val preferredRecordingId: String? = null,
) {
    /** Stable cache key deduplicating shared recordings (e.g., Three Quls or morning/evening). */
    val storageKey: String
        get() = if (preferredRecordingId.isNullOrBlank()) {
            "${entryId}_${preferredVariationId}"
        } else {
            "${entryId}_${preferredVariationId}_${preferredRecordingId}"
        }
}

data class ResolvedRecording(
    val entryId: String,
    val variationId: String,
    val reciterId: String,
    val reciterName: String,
    val audioUrl: String,
    val durationSeconds: Int,
    val storageKey: String,
)

data class CollectionDownloadState(
    val category: DhikrCategory,
    val completed: Int,
    val total: Int,
    val currentTitle: String,
)

enum class AudioPlaybackStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    ERROR,
}

enum class AudioPlayerUiMode {
    HIDDEN,
    MINI_BAR,
    EXPANDED,
    MINIMIZED_AVATAR,
}

data class AudioPlaybackState(
    val status: AudioPlaybackStatus = AudioPlaybackStatus.IDLE,
    val currentDhikrId: String? = null,
    val currentDhikrTitle: String = "",
    val currentStorageKey: String? = null,
    val currentRepetition: Int = 1,
    val targetRepetitions: Int = 1,
    val isCombinedRecording: Boolean = false,
    val combinedNote: String? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isPlayingFromCache: Boolean = false,
    val isPlayAllActive: Boolean = false,
    val playAllCategory: DhikrCategory? = null,
    val queueIndex: Int = 0,
    val queueTotal: Int = 0,
    val errorMessage: String? = null,
    val uiMode: AudioPlayerUiMode = AudioPlayerUiMode.HIDDEN,
    val playbackSpeed: Float = 1.0f,
    val repeatToFullCount: Boolean = false,
    val countTowardStreak: Boolean = false,
    val sleepTimerRemainingSec: Int? = null,
) {
    val isActive: Boolean
        get() = status == AudioPlaybackStatus.LOADING ||
            status == AudioPlaybackStatus.PLAYING ||
            status == AudioPlaybackStatus.PAUSED
}

object OpenDuaConstants {
    const val BASE_URL = "https://api.opendua.org/v2"
    const val MUHAMMAD_JUMAH_RECITER_ID = "reciter-0001"
    const val RECITER_NAME = "Muhammad Jumah"
    const val ATTRIBUTION_TEXT = "Recitation by Muhammad Jumah for OpenDua."
    const val LICENCE_TEXT = "Creative Commons Attribution 4.0 International (CC BY 4.0)."
    const val LICENCE_URL = "https://opendua.org/licence/audio"
    const val USER_AGENT = "DailyDhikrApp/1.0 (Android; OpenDua v2 client)"
}
