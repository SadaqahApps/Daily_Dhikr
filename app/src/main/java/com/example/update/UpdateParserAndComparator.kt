package com.example.update

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure parsing and semantic version comparison logic for GitHub Releases responses.
 */
object UpdateParserAndComparator {

    private val VERSION_REGEX = Regex("^(\\d+(?:\\.\\d+)*)(?:[-+][A-Za-z0-9._-]+)?$")

    fun normalizeVersionString(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().removePrefix("v").removePrefix("V").trim()
    }

    fun parseVersion(raw: String?): SemanticVersion? {
        val cleaned = normalizeVersionString(raw)
        if (cleaned.isEmpty()) return null
        val match = VERSION_REGEX.matchEntire(cleaned) ?: return null
        val numericPart = match.groupValues[1]
        val parts = numericPart.split(".").mapNotNull { it.toIntOrNull() }
        if (parts.isEmpty()) return null
        return SemanticVersion(parts = parts, raw = cleaned)
    }

    /**
     * Returns true strictly when [candidateVersion] is higher than [installedVersion].
     * Unparseable versions return false to avoid false update prompts.
     */
    fun isNewerVersion(installedVersion: String, candidateVersion: String): Boolean {
        val installed = parseVersion(installedVersion) ?: return false
        val candidate = parseVersion(candidateVersion) ?: return false
        return candidate > installed
    }

    /**
     * Parses the JSON payload returned by GitHub's `/releases/latest` endpoint.
     * Automatically selects the best `.apk` asset and never picks source ZIP/tarball URLs.
     */
    fun parseLatestRelease(jsonBody: String): Result<GitHubReleaseInfo> {
        return try {
            val root = JSONObject(jsonBody)
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Release response is missing tag_name."))
            }
            val versionName = normalizeVersionString(tagName)
            if (parseVersion(versionName) == null) {
                return Result.failure(IllegalArgumentException("Release tag '$tagName' is not a valid version number."))
            }
            val isDraft = root.optBoolean("draft", false)
            val isPrerelease = root.optBoolean("prerelease", false)
            val title = root.optString("name", "").trim().ifEmpty { "Version $versionName" }
            val notes = root.optString("body", "").trim()
            val htmlUrl = root.optString("html_url", UpdateConstants.GITHUB_REPO_URL)
                .trim()
                .ifEmpty { UpdateConstants.GITHUB_REPO_URL }

            val selectedAsset = selectApkAsset(root.optJSONArray("assets"))

            Result.success(
                GitHubReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    releaseTitle = title,
                    releaseNotes = notes,
                    htmlUrl = htmlUrl,
                    isDraft = isDraft,
                    isPrerelease = isPrerelease,
                    apkAssetName = selectedAsset?.name,
                    apkDownloadUrl = selectedAsset?.downloadUrl,
                    apkSizeBytes = selectedAsset?.sizeBytes ?: 0L,
                ),
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Could not parse GitHub release response: ${e.message}"))
        }
    }

    private data class ApkAssetCandidate(
        val name: String,
        val downloadUrl: String,
        val sizeBytes: Long,
        val priority: Int,
    )

    private fun selectApkAsset(assets: JSONArray?): ApkAssetCandidate? {
        if (assets == null || assets.length() == 0) return null
        val candidates = mutableListOf<ApkAssetCandidate>()

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").trim()
            val url = asset.optString("browser_download_url", "").trim()
            val size = asset.optLong("size", 0L).coerceAtLeast(0L)

            if (!name.lowercase().endsWith(".apk")) continue
            if (!url.startsWith("https://", ignoreCase = true)) continue

            val lower = name.lowercase()
            // Prefer signed/release universal APKs over debug or unsigned variants if multiple are attached.
            val priority = when {
                lower.contains("release") && !lower.contains("unsigned") -> 3
                !lower.contains("debug") && !lower.contains("unsigned") -> 2
                lower.contains("debug") -> 1
                else -> 0
            }
            candidates += ApkAssetCandidate(
                name = name,
                downloadUrl = url,
                sizeBytes = size,
                priority = priority,
            )
        }

        return candidates.maxByOrNull { it.priority }
    }

    /**
     * Checks whether the given release should trigger an update prompt for the installed version.
     */
    fun evaluateRelease(
        installedVersion: String,
        release: GitHubReleaseInfo,
    ): Boolean {
        if (release.isDraft || release.isPrerelease) return false
        return isNewerVersion(installedVersion, release.versionName)
    }
}
