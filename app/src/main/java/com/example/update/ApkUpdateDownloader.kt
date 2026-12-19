package com.example.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.File

sealed interface ApkDownloadEvent {
    data class Started(val downloadId: Long, val destinationFile: File) : ApkDownloadEvent
    data class Progress(val percent: Int, val bytesDownloaded: Long, val totalBytes: Long) : ApkDownloadEvent
    data class Completed(val apkFile: File) : ApkDownloadEvent
    data class Failed(val message: String) : ApkDownloadEvent
}

/**
 * Downloads verified `.apk` release assets via Android's native DownloadManager into
 * app-specific storage (`externalFilesDir/Download/updates/`) and launches the official
 * Android Package Installer via FileProvider. Never performs silent installs.
 */
class ApkUpdateDownloader(context: Context) {

    private val appContext = context.applicationContext
    private val downloadManager =
        appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

    fun updatesDirectory(): File? {
        val base = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
        return File(base, UpdateConstants.UPDATES_SUBDIR).apply { mkdirs() }
    }

    fun cleanupOldApks(keepPath: String? = null) {
        val dir = updatesDirectory() ?: return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".apk", ignoreCase = true) && file.absolutePath != keepPath) {
                runCatching { file.delete() }
            }
        }
    }

    fun cancelDownload(downloadId: Long) {
        if (downloadId <= 0L) return
        runCatching { downloadManager?.remove(downloadId) }
    }

    fun downloadApk(release: GitHubReleaseInfo): Flow<ApkDownloadEvent> = flow {
        val dm = downloadManager
        if (dm == null) {
            emit(ApkDownloadEvent.Failed("Android Download Manager is not available on this device."))
            return@flow
        }
        val url = release.apkDownloadUrl
        val rawName = release.apkAssetName
        if (url.isNullOrBlank() || !url.startsWith("https://", ignoreCase = true)) {
            emit(ApkDownloadEvent.Failed("This release does not include a valid HTTPS APK download link."))
            return@flow
        }
        if (rawName.isNullOrBlank() || !rawName.lowercase().endsWith(".apk")) {
            emit(ApkDownloadEvent.Failed("No installable .apk asset was found in this release."))
            return@flow
        }

        val updatesDir = updatesDirectory()
        if (updatesDir == null) {
            emit(ApkDownloadEvent.Failed("App storage is currently unavailable for downloading updates."))
            return@flow
        }

        val safeName = sanitizeApkFileName(rawName, release.versionName)
        val destinationFile = File(updatesDir, safeName)
        if (destinationFile.exists()) {
            runCatching { destinationFile.delete() }
        }
        cleanupOldApks(keepPath = null)

        val request = try {
            DownloadManager.Request(Uri.parse(url))
                .setTitle("Daily Dhikr ${release.versionName}")
                .setDescription("Downloading app update…")
                .setMimeType(UpdateConstants.APK_MIME_TYPE)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(
                    appContext,
                    Environment.DIRECTORY_DOWNLOADS,
                    "${UpdateConstants.UPDATES_SUBDIR}/$safeName",
                )
        } catch (e: Exception) {
            emit(ApkDownloadEvent.Failed("Could not start update download: ${e.message ?: "invalid request"}."))
            return@flow
        }

        val downloadId = try {
            dm.enqueue(request)
        } catch (e: Exception) {
            emit(ApkDownloadEvent.Failed("Could not enqueue update download: ${e.message ?: "storage error"}."))
            return@flow
        }

        emit(ApkDownloadEvent.Started(downloadId = downloadId, destinationFile = destinationFile))

        val query = DownloadManager.Query().setFilterById(downloadId)
        var finished = false
        var stalledCount = 0

        while (!finished && currentCoroutineContext().isActive) {
            val cursor = runCatching { dm.query(query) }.getOrNull()
            if (cursor == null || !cursor.moveToFirst()) {
                cursor?.close()
                stalledCount++
                if (stalledCount >= 5) {
                    emit(ApkDownloadEvent.Failed("Download was interrupted or cancelled."))
                    finished = true
                } else {
                    delay(400L)
                }
                continue
            }
            stalledCount = 0

            val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val reasonCol = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
            val bytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

            val status = if (statusCol >= 0) cursor.getInt(statusCol) else -1
            val reason = if (reasonCol >= 0) cursor.getInt(reasonCol) else 0
            val downloaded = if (bytesCol >= 0) cursor.getLong(bytesCol).coerceAtLeast(0L) else 0L
            val total = if (totalCol >= 0) cursor.getLong(totalCol).coerceAtLeast(0L) else 0L
            cursor.close()

            when (status) {
                DownloadManager.STATUS_PENDING,
                DownloadManager.STATUS_RUNNING,
                DownloadManager.STATUS_PAUSED,
                -> {
                    val effectiveTotal = if (total > 0L) total else release.apkSizeBytes
                    val pct = if (effectiveTotal > 0L) {
                        ((downloaded * 100L) / effectiveTotal).toInt().coerceIn(0, 99)
                    } else {
                        0
                    }
                    emit(
                        ApkDownloadEvent.Progress(
                            percent = pct,
                            bytesDownloaded = downloaded,
                            totalBytes = effectiveTotal,
                        ),
                    )
                    delay(400L)
                }

                DownloadManager.STATUS_SUCCESSFUL -> {
                    if (destinationFile.exists() && destinationFile.length() > 1024L) {
                        emit(ApkDownloadEvent.Completed(destinationFile))
                    } else {
                        emit(ApkDownloadEvent.Failed("Downloaded APK file is missing or incomplete."))
                    }
                    finished = true
                }

                DownloadManager.STATUS_FAILED -> {
                    emit(ApkDownloadEvent.Failed(mapFailureReason(reason)))
                    finished = true
                }

                else -> {
                    delay(400L)
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        fun sanitizeApkFileName(rawName: String, versionName: String): String {
            val cleaned = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val base = if (cleaned.lowercase().endsWith(".apk")) cleaned else "daily_dhikr_${versionName}.apk"
            return base.ifBlank { "daily_dhikr_update.apk" }
        }

        fun canRequestPackageInstalls(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
        }

        fun createUnknownSourcesSettingsIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }

        fun getApkContentUri(context: Context, apkFile: File): Uri {
            val authority = "${context.packageName}${UpdateConstants.FILE_PROVIDER_SUFFIX}"
            return FileProvider.getUriForFile(context, authority, apkFile)
        }

        fun createInstallIntent(context: Context, apkFile: File): Intent {
            val contentUri = getApkContentUri(context, apkFile)
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, UpdateConstants.APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        private fun mapFailureReason(reason: Int): String = when (reason) {
            DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough storage space to download the update."
            DownloadManager.ERROR_HTTP_DATA_ERROR,
            DownloadManager.ERROR_CANNOT_RESUME,
            -> "Download was interrupted. Please try again."
            DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Too many redirects while downloading the APK."
            DownloadManager.ERROR_FILE_ERROR -> "Could not save the downloaded APK file."
            DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Storage is not available on this device."
            else -> "Update download failed (code $reason). Please try again."
        }
    }
}
