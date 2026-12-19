package com.example

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import com.example.update.ApkUpdateDownloader
import com.example.update.GitHubUpdateChecker
import com.example.update.ReleaseFetchResult
import com.example.update.UpdateConstants
import com.example.update.UpdateParserAndComparator
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckerTest {

    // ── 1. Version Parsing & Comparisons ─────────────────────────────────────

    @Test
    fun `version comparison treats 1_0 and 1_0_0 as equal`() {
        val v10 = UpdateParserAndComparator.parseVersion("1.0")
        val v100 = UpdateParserAndComparator.parseVersion("1.0.0")
        assertNotNull(v10)
        assertNotNull(v100)
        assertEquals(0, v10!!.compareTo(v100!!))
        assertFalse(UpdateParserAndComparator.isNewerVersion("1.0", "1.0.0"))
        assertFalse(UpdateParserAndComparator.isNewerVersion("1.0.0", "1.0"))
    }

    @Test
    fun `version comparison handles major minor patch and leading v prefix`() {
        assertTrue(UpdateParserAndComparator.isNewerVersion("1.0", "1.1"))
        assertTrue(UpdateParserAndComparator.isNewerVersion("1.0.0", "v1.0.1"))
        assertTrue(UpdateParserAndComparator.isNewerVersion("1.1", "V2.0"))
        assertTrue(UpdateParserAndComparator.isNewerVersion("1.9", "1.10"))
        assertTrue(UpdateParserAndComparator.isNewerVersion("1.9.9", "2.0"))
        assertFalse(UpdateParserAndComparator.isNewerVersion("2.0", "1.9.9"))
        assertFalse(UpdateParserAndComparator.isNewerVersion("1.2.3", "v1.2.3"))
        assertFalse(UpdateParserAndComparator.isNewerVersion("1.0", "invalid"))
    }

    // ── 2. GitHub API Response Parsing & Draft/Prerelease Filtering ──────────

    @Test
    fun `parseLatestRelease selects release apk asset and ignores zipball`() {
        val json = """
            {
              "tag_name": "v1.2.0",
              "name": "Daily Dhikr 1.2.0",
              "body": "- Improved audio\n- Added widgets",
              "html_url": "https://github.com/SadaqahApps/Daily_Dhikr/releases/tag/v1.2.0",
              "draft": false,
              "prerelease": false,
              "zipball_url": "https://api.github.com/repos/SadaqahApps/Daily_Dhikr/zipball/v1.2.0",
              "assets": [
                {
                  "name": "source-code.zip",
                  "browser_download_url": "https://github.com/SadaqahApps/Daily_Dhikr/releases/download/v1.2.0/source-code.zip",
                  "size": 12000000
                },
                {
                  "name": "DailyDhikr-1.2.0-debug.apk",
                  "browser_download_url": "https://github.com/SadaqahApps/Daily_Dhikr/releases/download/v1.2.0/DailyDhikr-1.2.0-debug.apk",
                  "size": 28000000
                },
                {
                  "name": "DailyDhikr-1.2.0-release.apk",
                  "browser_download_url": "https://github.com/SadaqahApps/Daily_Dhikr/releases/download/v1.2.0/DailyDhikr-1.2.0-release.apk",
                  "size": 24000000
                },
                {
                  "name": "insecure.apk",
                  "browser_download_url": "http://example.com/insecure.apk",
                  "size": 1000
                }
              ]
            }
        """.trimIndent()

        val result = UpdateParserAndComparator.parseLatestRelease(json)
        assertTrue(result.isSuccess)
        val release = result.getOrThrow()
        assertEquals("1.2.0", release.versionName)
        assertEquals("Daily Dhikr 1.2.0", release.releaseTitle)
        assertEquals("DailyDhikr-1.2.0-release.apk", release.apkAssetName)
        assertEquals(
            "https://github.com/SadaqahApps/Daily_Dhikr/releases/download/v1.2.0/DailyDhikr-1.2.0-release.apk",
            release.apkDownloadUrl,
        )
        assertEquals(24000000L, release.apkSizeBytes)
        assertTrue(UpdateParserAndComparator.evaluateRelease("1.0", release))
        assertFalse(UpdateParserAndComparator.evaluateRelease("1.2.0", release))
    }

    @Test
    fun `evaluateRelease ignores drafts and prereleases`() {
        val draftJson = """
            {"tag_name":"v2.0.0","name":"Draft","draft":true,"prerelease":false,"assets":[]}
        """.trimIndent()
        val preJson = """
            {"tag_name":"v2.0.0","name":"Beta","draft":false,"prerelease":true,"assets":[]}
        """.trimIndent()

        val draft = UpdateParserAndComparator.parseLatestRelease(draftJson).getOrThrow()
        val pre = UpdateParserAndComparator.parseLatestRelease(preJson).getOrThrow()
        assertNull(draft.apkDownloadUrl)
        assertFalse(UpdateParserAndComparator.evaluateRelease("1.0", draft))
        assertFalse(UpdateParserAndComparator.evaluateRelease("1.0", pre))
    }

    @Test
    fun `parseLatestRelease rejects malformed json and missing tag`() {
        assertTrue(UpdateParserAndComparator.parseLatestRelease("{bad json").isFailure)
        assertTrue(UpdateParserAndComparator.parseLatestRelease("""{"name":"No tag"}""").isFailure)
        assertTrue(UpdateParserAndComparator.parseLatestRelease("""{"tag_name":"nightly"}""").isFailure)
    }

    @Test
    fun `apk asset selection returns null when only source zip exists`() {
        val json = """
            {
              "tag_name": "v1.1",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "Daily_Dhikr-1.1.zip",
                  "browser_download_url": "https://github.com/SadaqahApps/Daily_Dhikr/archive/refs/tags/v1.1.zip",
                  "size": 500000
                }
              ]
            }
        """.trimIndent()

        val release = UpdateParserAndComparator.parseLatestRelease(json).getOrThrow()
        assertNull(release.apkAssetName)
        assertNull(release.apkDownloadUrl)
    }

    // ── 3. Network Fetch, Up-to-Date, 404, Rate Limit & Offline Errors ───────

    @Test
    fun `GitHubUpdateChecker handles 200 newer release, 404, 403, 500, and IOException`() = runBlocking {
        val okJson = """{"tag_name":"v1.5","name":"Update 1.5","body":"Fixes","draft":false,"prerelease":false,"assets":[{"name":"app.apk","browser_download_url":"https://github.com/SadaqahApps/Daily_Dhikr/releases/download/v1.5/app.apk","size":1024}]}"""

        val okClient = clientWithResponse(code = 200, body = okJson)
        val okResult = GitHubUpdateChecker(okClient).fetchLatestRelease()
        assertTrue(okResult is ReleaseFetchResult.Success)
        assertEquals("1.5", (okResult as ReleaseFetchResult.Success).release.versionName)

        val notFoundResult = GitHubUpdateChecker(clientWithResponse(code = 404, body = "{}")).fetchLatestRelease()
        assertTrue(notFoundResult is ReleaseFetchResult.NoPublishedRelease)

        val rateLimitResult = GitHubUpdateChecker(clientWithResponse(code = 403, body = "{}")).fetchLatestRelease()
        assertTrue(rateLimitResult is ReleaseFetchResult.Failure)
        assertTrue((rateLimitResult as ReleaseFetchResult.Failure).isNetworkError)

        val serverErrResult = GitHubUpdateChecker(clientWithResponse(code = 503, body = "err")).fetchLatestRelease()
        assertTrue(serverErrResult is ReleaseFetchResult.Failure)
        assertTrue((serverErrResult as ReleaseFetchResult.Failure).isNetworkError)

        val offlineClient = OkHttpClient.Builder()
            .addInterceptor { throw IOException("No internet") }
            .build()
        val offlineResult = GitHubUpdateChecker(offlineClient).fetchLatestRelease()
        assertTrue(offlineResult is ReleaseFetchResult.Failure)
        assertTrue((offlineResult as ReleaseFetchResult.Failure).isNetworkError)
    }

    // ── 4. Filename Sanitization & Package Installer Intent / FileProvider ───

    @Test
    fun `sanitizeApkFileName removes unsafe characters and enforces apk suffix`() {
        assertEquals(
            ".._.._evil.apk",
            ApkUpdateDownloader.sanitizeApkFileName("../../evil.apk", "1.1"),
        )
        assertEquals(
            "daily_dhikr_1.1.apk",
            ApkUpdateDownloader.sanitizeApkFileName("release-archive.zip", "1.1"),
        )
    }

    @Test
    fun `createInstallIntent builds valid FileProvider content URI intent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val updatesDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), UpdateConstants.UPDATES_SUBDIR)
        updatesDir.mkdirs()
        val apkFile = File(updatesDir, "daily_dhikr_1.1.apk")
        apkFile.writeBytes(ByteArray(2048) { 1 })

        val intent = ApkUpdateDownloader.createInstallIntent(context, apkFile)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(UpdateConstants.APK_MIME_TYPE, intent.type)
        assertNotNull(intent.data)
        assertEquals("content", intent.data!!.scheme)
        assertEquals("${context.packageName}${UpdateConstants.FILE_PROVIDER_SUFFIX}", intent.data!!.authority)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertTrue((intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        apkFile.delete()
    }

    private fun clientWithResponse(code: Int, body: String): OkHttpClient {
        val interceptor = Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Test")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }
}
