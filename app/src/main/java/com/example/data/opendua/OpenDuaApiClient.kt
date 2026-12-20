package com.example.data.opendua

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Fetches entry metadata and Muhammad Jumah MP3 URLs from the official OpenDua v2 API
 * with disk response caching to avoid repeated network calls and preserve offline access.
 */
class OpenDuaApiClient(context: Context) {

    private val apiCacheDir = File(context.applicationContext.filesDir, "opendua_api_cache").apply {
        mkdirs()
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", OpenDuaConstants.USER_AGENT)
                .header("Accept", "application/json, audio/mpeg, */*")
                .build()
            chain.proceed(request)
        }
        .build()

    private val memoryCache = mutableMapOf<String, JSONObject>()

    suspend fun resolveRecording(ref: OpenDuaEntryRef): Result<ResolvedRecording> =
        withContext(Dispatchers.IO) {
            try {
                val json = fetchEntryJson(ref.entryId)
                val recording = parseRecording(json, ref)
                    ?: return@withContext Result.failure(
                        IOException("No Muhammad Jumah recording found for this dhikr."),
                    )
                Result.success(recording)
            } catch (e: IOException) {
                Result.failure(
                    IOException(e.message ?: "Unable to reach OpenDua right now. Please try again."),
                )
            } catch (e: Exception) {
                Result.failure(
                    IOException("Could not load OpenDua audio details."),
                )
            }
        }

    private fun fetchEntryJson(entryId: String): JSONObject {
        val safeId = sanitizeId(entryId)
        synchronized(memoryCache) {
            memoryCache[safeId]?.let { return it }
        }

        val cacheFile = File(apiCacheDir, "$safeId.json")
        val now = System.currentTimeMillis()
        if (cacheFile.exists() && (now - cacheFile.lastModified()) < CACHE_TTL_MS) {
            parseCachedFile(cacheFile)?.let { parsed ->
                synchronized(memoryCache) { memoryCache[safeId] = parsed }
                return parsed
            }
        }

        val url = "${OpenDuaConstants.BASE_URL}/entries/$safeId"
        val request = Request.Builder().url(url).get().build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    // Fall back to stale cached response if available
                    parseCachedFile(cacheFile)?.let { return it }
                    throw IOException("OpenDua API error (HTTP ${response.code}).")
                }
                val body = response.body?.string()
                    ?: throw IOException("Empty response from OpenDua.")
                val parsed = JSONObject(body)
                runCatching { cacheFile.writeText(body) }
                synchronized(memoryCache) { memoryCache[safeId] = parsed }
                parsed
            }
        } catch (e: IOException) {
            // Gracefully serve stale cached JSON when offline
            parseCachedFile(cacheFile)?.let { parsed ->
                synchronized(memoryCache) { memoryCache[safeId] = parsed }
                return parsed
            }
            throw IOException("You appear to be offline and this recording is not cached yet.")
        }
    }

    private fun parseCachedFile(file: File): JSONObject? {
        if (!file.exists()) return null
        return runCatching { JSONObject(file.readText()) }.getOrNull()
    }

    private fun parseRecording(json: JSONObject, ref: OpenDuaEntryRef): ResolvedRecording? {
        val variations = json.optJSONArray("variations") ?: return null

        // Prioritize preferredRecordingId (for multi-step entries), then preferredVariationId, then first match.
        var variationMatch: ResolvedRecording? = null
        var fallback: ResolvedRecording? = null

        for (i in 0 until variations.length()) {
            val variation = variations.optJSONObject(i) ?: continue
            val variationId = variation.optString("id", "standard")
            val steps = variation.optJSONArray("steps") ?: continue

            for (j in 0 until steps.length()) {
                val step = steps.optJSONObject(j) ?: continue
                val recordings = step.optJSONArray("recordings") ?: continue

                for (k in 0 until recordings.length()) {
                    val rec = recordings.optJSONObject(k) ?: continue
                    val recId = rec.optString("id", "")
                    val reciterId = rec.optString("reciterId", "")
                    val url = rec.optString("url", "")
                    if (reciterId == OpenDuaConstants.MUHAMMAD_JUMAH_RECITER_ID && url.isNotBlank()) {
                        val resolved = ResolvedRecording(
                            entryId = ref.entryId,
                            variationId = variationId,
                            reciterId = reciterId,
                            reciterName = OpenDuaConstants.RECITER_NAME,
                            audioUrl = url,
                            durationSeconds = rec.optInt("durationSeconds", 0),
                            storageKey = ref.storageKey,
                        )
                        if (!ref.preferredRecordingId.isNullOrBlank() &&
                            recId.equals(ref.preferredRecordingId, ignoreCase = true)
                        ) {
                            return resolved
                        }
                        if (ref.preferredRecordingId.isNullOrBlank() &&
                            variationId.equals(ref.preferredVariationId, ignoreCase = true)
                        ) {
                            return resolved
                        }
                        if (variationMatch == null &&
                            variationId.equals(ref.preferredVariationId, ignoreCase = true)
                        ) {
                            variationMatch = resolved
                        }
                        if (fallback == null) {
                            fallback = resolved
                        }
                    }
                }
            }
        }
        return variationMatch ?: fallback
    }

    fun clearApiCache() {
        synchronized(memoryCache) { memoryCache.clear() }
        apiCacheDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun sanitizeId(id: String): String = id.replace(Regex("[^a-zA-Z0-9_-]"), "")

    companion object {
        private const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    }
}
