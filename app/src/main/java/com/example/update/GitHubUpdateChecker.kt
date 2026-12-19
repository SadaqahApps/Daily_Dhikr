package com.example.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface ReleaseFetchResult {
    data class Success(val release: GitHubReleaseInfo) : ReleaseFetchResult
    data object NoPublishedRelease : ReleaseFetchResult
    data class Failure(val message: String, val isNetworkError: Boolean) : ReleaseFetchResult
}

/**
 * Checks GitHub Releases API using the project's existing OkHttp client.
 * Requires no API key and no Firebase.
 */
class GitHubUpdateChecker(
    private val httpClient: OkHttpClient = defaultClient(),
    private val latestReleaseUrl: String = UpdateConstants.GITHUB_LATEST_RELEASE_API_URL,
) {

    suspend fun fetchLatestRelease(): ReleaseFetchResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(latestReleaseUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DailyDhikr-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string()
                            ?: return@withContext ReleaseFetchResult.Failure(
                                message = "Received an empty response from GitHub.",
                                isNetworkError = false,
                            )
                        val parsed = UpdateParserAndComparator.parseLatestRelease(body)
                        parsed.fold(
                            onSuccess = { release -> ReleaseFetchResult.Success(release) },
                            onFailure = { err ->
                                ReleaseFetchResult.Failure(
                                    message = err.message ?: "Could not read release information.",
                                    isNetworkError = false,
                                )
                            },
                        )
                    }

                    404 -> ReleaseFetchResult.NoPublishedRelease

                    403, 429 -> ReleaseFetchResult.Failure(
                        message = "GitHub rate limit reached. Please try again later.",
                        isNetworkError = true,
                    )

                    in 500..599 -> ReleaseFetchResult.Failure(
                        message = "GitHub is temporarily unavailable (HTTP ${response.code}).",
                        isNetworkError = true,
                    )

                    else -> ReleaseFetchResult.Failure(
                        message = "Update check failed (HTTP ${response.code}).",
                        isNetworkError = false,
                    )
                }
            }
        } catch (_: IOException) {
            ReleaseFetchResult.Failure(
                message = "Unable to check for updates. Please check your internet connection.",
                isNetworkError = true,
            )
        } catch (e: Exception) {
            ReleaseFetchResult.Failure(
                message = "Update check error: ${e.message ?: "unknown error"}.",
                isNetworkError = false,
            )
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
