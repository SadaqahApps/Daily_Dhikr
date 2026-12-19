package com.example.data.opendua

import android.content.Context
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

/**
 * Manages cached OpenDua MP3 audio files inside app-private storage (zero storage permissions).
 * Never bulk-downloads all 249 recordings automatically; downloads happen strictly on user request.
 */
class OpenDuaAudioRepository(context: Context) {

    private val apiClient = OpenDuaApiClient(context)
    private val audioDir = File(context.applicationContext.filesDir, "opendua_audio").apply {
        mkdirs()
    }

    private val _cachedStorageKeys = MutableStateFlow<Set<String>>(emptySet())
    val cachedStorageKeys: StateFlow<Set<String>> = _cachedStorageKeys.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Set<String>>(emptySet())
    val activeDownloads: StateFlow<Set<String>> = _activeDownloads.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _collectionDownloadState = MutableStateFlow<CollectionDownloadState?>(null)
    val collectionDownloadState: StateFlow<CollectionDownloadState?> = _collectionDownloadState.asStateFlow()

    @Volatile
    private var cancelCollectionRequested = false

    init {
        refreshCacheState()
    }

    fun getLocalFileIfCached(ref: OpenDuaEntryRef): File? {
        val file = fileFor(ref.storageKey)
        return if (file.exists() && file.length() > 1024L) file else null
    }

    fun isDhikrCached(dhikrId: String): Boolean {
        val ref = OpenDuaMapping.refFor(dhikrId) ?: return false
        return _cachedStorageKeys.value.contains(ref.storageKey)
    }

    fun cachedCountFor(items: List<DhikrItem>): Pair<Int, Int> {
        val uniqueRefs = OpenDuaMapping.uniqueRefsFor(items)
        val cached = uniqueRefs.count { (ref, _) -> _cachedStorageKeys.value.contains(ref.storageKey) }
        return cached to uniqueRefs.size
    }

    suspend fun resolveRecording(ref: OpenDuaEntryRef): Result<ResolvedRecording> {
        return apiClient.resolveRecording(ref)
    }

    suspend fun downloadSingle(dhikrId: String): Result<File> = withContext(Dispatchers.IO) {
        val ref = OpenDuaMapping.refFor(dhikrId)
            ?: return@withContext Result.failure(IOException("No OpenDua recording mapped for this dhikr."))

        getLocalFileIfCached(ref)?.let { return@withContext Result.success(it) }

        val key = ref.storageKey
        _activeDownloads.value = _activeDownloads.value + key
        try {
            val resolved = apiClient.resolveRecording(ref).getOrElse { return@withContext Result.failure(it) }
            val savedFile = downloadMp3(resolved.audioUrl, key)
            refreshCacheState()
            Result.success(savedFile)
        } catch (e: Exception) {
            Result.failure(IOException(e.message ?: "Download failed. Please check your connection."))
        } finally {
            _activeDownloads.value = _activeDownloads.value - key
        }
    }

    suspend fun downloadCollection(
        category: DhikrCategory,
        items: List<DhikrItem>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (_collectionDownloadState.value != null) {
            return@withContext Result.failure(IOException("Another download is already in progress."))
        }
        val uniquePairs = OpenDuaMapping.uniqueRefsFor(items)
        if (uniquePairs.isEmpty()) {
            return@withContext Result.failure(IOException("No OpenDua recordings available for this collection."))
        }

        cancelCollectionRequested = false
        var successCount = 0
        var lastError: String? = null

        try {
            uniquePairs.forEachIndexed { index, (ref, item) ->
                if (cancelCollectionRequested) {
                    return@withContext Result.success(successCount)
                }
                _collectionDownloadState.value = CollectionDownloadState(
                    category = category,
                    completed = index,
                    total = uniquePairs.size,
                    currentTitle = item.title,
                )

                if (getLocalFileIfCached(ref) != null) {
                    successCount++
                    return@forEachIndexed
                }

                _activeDownloads.value = _activeDownloads.value + ref.storageKey
                try {
                    val resolved = apiClient.resolveRecording(ref).getOrThrow()
                    downloadMp3(resolved.audioUrl, ref.storageKey)
                    successCount++
                    refreshCacheState()
                } catch (e: Exception) {
                    lastError = e.message ?: "Download failed"
                } finally {
                    _activeDownloads.value = _activeDownloads.value - ref.storageKey
                }
            }
            if (successCount == 0 && lastError != null) {
                Result.failure(IOException(lastError))
            } else {
                Result.success(successCount)
            }
        } finally {
            _collectionDownloadState.value = null
            cancelCollectionRequested = false
        }
    }

    fun cancelCollectionDownload() {
        cancelCollectionRequested = true
    }

    suspend fun deleteSingle(dhikrId: String) = withContext(Dispatchers.IO) {
        val ref = OpenDuaMapping.refFor(dhikrId) ?: return@withContext
        val file = fileFor(ref.storageKey)
        if (file.exists()) {
            runCatching { file.delete() }
            refreshCacheState()
        }
    }

    suspend fun deleteCollection(items: List<DhikrItem>) = withContext(Dispatchers.IO) {
        OpenDuaMapping.uniqueRefsFor(items).forEach { (ref, _) ->
            val file = fileFor(ref.storageKey)
            if (file.exists()) {
                runCatching { file.delete() }
            }
        }
        refreshCacheState()
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        audioDir.listFiles()?.forEach { runCatching { it.delete() } }
        apiClient.clearApiCache()
        refreshCacheState()
    }

    private fun downloadMp3(url: String, storageKey: String): File {
        val destFile = fileFor(storageKey)
        val tempFile = File(audioDir, "${sanitizeKey(storageKey)}.tmp")
        val request = Request.Builder().url(url).get().build()

        apiClient.httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Audio download failed (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("Empty audio file received.")
            FileOutputStream(tempFile).use { out ->
                body.byteStream().use { input ->
                    input.copyTo(out, bufferSize = 16 * 1024)
                }
            }
        }

        if (tempFile.length() <= 1024L) {
            tempFile.delete()
            throw IOException("Downloaded audio file was incomplete.")
        }
        if (destFile.exists()) destFile.delete()
        if (!tempFile.renameTo(destFile)) {
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
        }
        return destFile
    }

    private fun fileFor(storageKey: String): File {
        return File(audioDir, "${sanitizeKey(storageKey)}.mp3")
    }

    private fun sanitizeKey(key: String): String = key.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun refreshCacheState() {
        val files = audioDir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".mp3") && it.length() > 1024L }
        _cachedStorageKeys.value = files.map { it.name.removeSuffix(".mp3") }.toSet()
        _cacheSizeBytes.value = files.sumOf { it.length() }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes <= 0L -> "0 MB"
                bytes < 1024L * 1024L -> "${(bytes / 1024.0).toInt().coerceAtLeast(1)} KB"
                else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            }
        }

        fun formatDurationMs(ms: Int): String {
            val totalSeconds = (ms / 1000).coerceAtLeast(0)
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }
}
