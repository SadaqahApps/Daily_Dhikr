package com.example.update

object UpdateConstants {
    const val GITHUB_REPO_URL = "https://github.com/SadaqahApps/Daily_Dhikr"
    const val GITHUB_LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/SadaqahApps/Daily_Dhikr/releases/latest"
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours
    const val UPDATES_SUBDIR = "updates"
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    const val FILE_PROVIDER_SUFFIX = ".fileprovider"
}

/**
 * Comparable numeric version supporting tags like "1.0", "1.0.0", "v1.1", "2.0", "1.10.2".
 * Trailing zeros are treated as equal (e.g., 1.0 == 1.0.0).
 */
data class SemanticVersion(
    val parts: List<Int>,
    val raw: String,
) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        val maxLen = maxOf(parts.size, other.parts.size)
        for (i in 0 until maxLen) {
            val a = parts.getOrElse(i) { 0 }
            val b = other.parts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val isDraft: Boolean,
    val isPrerelease: Boolean,
    val apkAssetName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
    ) : UpdateStatus

    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo,
    ) : UpdateStatus

    data class Downloading(
        val release: GitHubReleaseInfo,
        val progressPercent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : UpdateStatus

    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFilePath: String,
        val waitingForInstallPermission: Boolean = false,
    ) : UpdateStatus

    data class Error(
        val message: String,
        val isNetworkError: Boolean = false,
    ) : UpdateStatus
}

data class UpdateUiState(
    val currentVersion: String = "",
    val currentVersionCode: Int = 1,
    val status: UpdateStatus = UpdateStatus.Idle,
    val lastCheckEpochMs: Long = 0L,
    val lastCheckSummary: String? = null,
    val showUpdateDialog: Boolean = false,
    val downloadedApkPath: String? = null,
    val downloadedApkVersion: String? = null,
    val pendingInstallAfterPermission: Boolean = false,
)
