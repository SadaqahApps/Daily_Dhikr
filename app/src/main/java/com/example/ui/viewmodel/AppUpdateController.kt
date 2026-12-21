package com.example.ui.viewmodel

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.AppPreferences
import com.example.data.translations.DhikrTranslations
import com.example.update.ApkDownloadEvent
import com.example.update.ApkUpdateDownloader
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateChecker
import com.example.update.ReleaseFetchResult
import com.example.update.UpdateConstants
import com.example.update.UpdateParserAndComparator
import com.example.update.UpdateStatus
import com.example.update.UpdateUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

internal class AppUpdateController(
    private val appContext: Context,
    private val preferences: AppPreferences,
    private val scope: CoroutineScope,
    private val onStatusMessage: (String) -> Unit,
) {
    private val updateChecker = GitHubUpdateChecker()
    private val apkDownloader = ApkUpdateDownloader(appContext)
    private var updateDownloadJob: Job? = null
    private var activeUpdateDownloadId: Long = -1L

    private val _updateUiState = MutableStateFlow(
        UpdateUiState(
            currentVersion = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE,
            lastCheckEpochMs = preferences.getLastUpdateCheckMs(),
            lastCheckSummary = preferences.getLastUpdateSummary(),
            downloadedApkPath = preferences.getDownloadedApkPath(),
            downloadedApkVersion = preferences.getDownloadedApkVersion(),
        ),
    )
    val state: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    fun cleanupInstalledOrStaleApk() {
        val savedPath = preferences.getDownloadedApkPath() ?: return
        val savedVer = preferences.getDownloadedApkVersion() ?: ""
        val file = File(savedPath)
        val stillNewer = UpdateParserAndComparator.isNewerVersion(BuildConfig.VERSION_NAME, savedVer)
        if (!file.exists() || !stillNewer) {
            apkDownloader.cleanupOldApks(keepPath = null)
            preferences.clearDownloadedApk()
            _updateUiState.value = _updateUiState.value.copy(
                downloadedApkPath = null,
                downloadedApkVersion = null,
            )
        } else {
            val cachedRelease = GitHubReleaseInfo(
                tagName = "v$savedVer",
                versionName = savedVer,
                releaseTitle = "Version $savedVer",
                releaseNotes = "",
                htmlUrl = UpdateConstants.GITHUB_REPO_URL,
                isDraft = false,
                isPrerelease = false,
                apkAssetName = file.name,
                apkDownloadUrl = null,
                apkSizeBytes = file.length(),
            )
            _updateUiState.value = _updateUiState.value.copy(
                status = UpdateStatus.ReadyToInstall(
                    release = cachedRelease,
                    apkFilePath = savedPath,
                    waitingForInstallPermission = false,
                ),
            )
        }
    }

    fun checkForUpdates(manual: Boolean) {
        val cur = _updateUiState.value
        if (cur.status is UpdateStatus.Checking || cur.status is UpdateStatus.Downloading) return

        val now = System.currentTimeMillis()
        if (!manual) {
            val lastCheck = preferences.getLastUpdateCheckMs()
            if (lastCheck > 0L && (now - lastCheck) < UpdateConstants.AUTO_CHECK_INTERVAL_MS) {
                return
            }
        }

        _updateUiState.value = cur.copy(
            status = UpdateStatus.Checking,
            showUpdateDialog = if (manual) cur.showUpdateDialog else false,
        )

        scope.launch {
            when (val result = updateChecker.fetchLatestRelease()) {
                is ReleaseFetchResult.Success -> {
                    val release = result.release
                    val installed = BuildConfig.VERSION_NAME
                    val isNewer = UpdateParserAndComparator.evaluateRelease(installed, release)
                    val summary = if (isNewer) {
                        "Version ${release.versionName} is available."
                    } else {
                        "Up to date (v$installed)."
                    }
                    preferences.setUpdateCheckResult(
                        epochMs = System.currentTimeMillis(),
                        latestVersion = release.versionName,
                        summary = summary,
                    )

                    if (isNewer) {
                        val dismissed = preferences.getDismissedUpdateVersion()
                        val alreadyDownloaded = preferences.getDownloadedApkVersion() == release.versionName &&
                            preferences.getDownloadedApkPath()?.let { File(it).exists() } == true
                        val nextStatus = if (alreadyDownloaded) {
                            UpdateStatus.ReadyToInstall(
                                release = release,
                                apkFilePath = preferences.getDownloadedApkPath()!!,
                                waitingForInstallPermission = false,
                            )
                        } else {
                            UpdateStatus.UpdateAvailable(
                                currentVersion = installed,
                                release = release,
                            )
                        }
                        val shouldShowDialog = manual || dismissed != release.versionName
                        _updateUiState.value = _updateUiState.value.copy(
                            status = nextStatus,
                            lastCheckEpochMs = System.currentTimeMillis(),
                            lastCheckSummary = summary,
                            showUpdateDialog = shouldShowDialog,
                        )
                    } else {
                        _updateUiState.value = _updateUiState.value.copy(
                            status = UpdateStatus.UpToDate(
                                currentVersion = installed,
                                latestVersion = release.versionName,
                            ),
                            lastCheckEpochMs = System.currentTimeMillis(),
                            lastCheckSummary = summary,
                            showUpdateDialog = false,
                        )
                        if (manual) {
                            val currentLang = preferences.current().selectedLanguage
                            onStatusMessage(DhikrTranslations.uiFormat(
                                "update_uptodate_msg",
                                currentLang,
                                "You are on the latest version (v{0}).",
                                installed,
                            ))
                        }
                    }
                }

                is ReleaseFetchResult.NoPublishedRelease -> {
                    val installed = BuildConfig.VERSION_NAME
                    val summary = "No published releases found yet (current: v$installed)."
                    preferences.setUpdateCheckResult(
                        epochMs = System.currentTimeMillis(),
                        latestVersion = installed,
                        summary = summary,
                    )
                    _updateUiState.value = _updateUiState.value.copy(
                        status = UpdateStatus.UpToDate(
                            currentVersion = installed,
                            latestVersion = installed,
                        ),
                        lastCheckEpochMs = System.currentTimeMillis(),
                        lastCheckSummary = summary,
                        showUpdateDialog = false,
                    )
                    if (manual) {
                        val currentLang = preferences.current().selectedLanguage
                        onStatusMessage(DhikrTranslations.uiFormat(
                            "update_no_releases_msg",
                            currentLang,
                            "No published releases found yet (current: v{0}).",
                            installed,
                        ))
                    }
                }

                is ReleaseFetchResult.Failure -> {
                    val currentLang = preferences.current().selectedLanguage
                    _updateUiState.value = _updateUiState.value.copy(
                        status = UpdateStatus.Error(
                            message = result.message,
                            isNetworkError = result.isNetworkError,
                        ),
                        showUpdateDialog = false,
                    )
                    if (manual) {
                        onStatusMessage(com.example.ui.components.localizeUpdateError(
                            raw = result.message,
                            isNetworkError = result.isNetworkError,
                            lang = currentLang,
                        ))
                    }
                }
            }
        }
    }

    fun showUpdateDialog() {
        _updateUiState.value = _updateUiState.value.copy(showUpdateDialog = true)
    }

    fun dismissUpdateDialogLater() {
        val status = _updateUiState.value.status
        val versionToDismiss = when (status) {
            is UpdateStatus.UpdateAvailable -> status.release.versionName
            is UpdateStatus.ReadyToInstall -> status.release.versionName
            else -> null
        }
        if (!versionToDismiss.isNullOrBlank()) {
            preferences.setDismissedUpdateVersion(versionToDismiss)
        }
        _updateUiState.value = _updateUiState.value.copy(
            showUpdateDialog = false,
            pendingInstallAfterPermission = false,
        )
    }

    fun downloadUpdate(release: GitHubReleaseInfo) {
        updateDownloadJob?.cancel()
        _updateUiState.value = _updateUiState.value.copy(
            status = UpdateStatus.Downloading(
                release = release,
                progressPercent = 0,
                bytesDownloaded = 0L,
                totalBytes = release.apkSizeBytes,
            ),
            showUpdateDialog = true,
        )

        updateDownloadJob = scope.launch {
            apkDownloader.downloadApk(release).collect { event ->
                when (event) {
                    is ApkDownloadEvent.Started -> {
                        activeUpdateDownloadId = event.downloadId
                        preferences.setActiveUpdateDownloadId(event.downloadId)
                    }

                    is ApkDownloadEvent.Progress -> {
                        _updateUiState.value = _updateUiState.value.copy(
                            status = UpdateStatus.Downloading(
                                release = release,
                                progressPercent = event.percent,
                                bytesDownloaded = event.bytesDownloaded,
                                totalBytes = event.totalBytes,
                            ),
                        )
                    }

                    is ApkDownloadEvent.Completed -> {
                        activeUpdateDownloadId = -1L
                        preferences.setActiveUpdateDownloadId(-1L)
                        preferences.setDownloadedApk(release.versionName, event.apkFile.absolutePath)
                        _updateUiState.value = _updateUiState.value.copy(
                            status = UpdateStatus.ReadyToInstall(
                                release = release,
                                apkFilePath = event.apkFile.absolutePath,
                                waitingForInstallPermission = false,
                            ),
                            downloadedApkPath = event.apkFile.absolutePath,
                            downloadedApkVersion = release.versionName,
                            showUpdateDialog = true,
                        )
                        val lang = preferences.current().selectedLanguage
                        onStatusMessage(DhikrTranslations.uiFormat(
                            "update_ready_msg",
                            lang,
                            "Update v{0} downloaded and ready to install.",
                            release.versionName,
                        ))
                    }

                    is ApkDownloadEvent.Failed -> {
                        activeUpdateDownloadId = -1L
                        preferences.setActiveUpdateDownloadId(-1L)
                        _updateUiState.value = _updateUiState.value.copy(
                            status = UpdateStatus.Error(
                                message = event.message,
                                isNetworkError = true,
                            ),
                            showUpdateDialog = false,
                        )
                        onStatusMessage(event.message)
                    }
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        if (activeUpdateDownloadId > 0L) {
            apkDownloader.cancelDownload(activeUpdateDownloadId)
            activeUpdateDownloadId = -1L
            preferences.setActiveUpdateDownloadId(-1L)
        }
        val currentStatus = _updateUiState.value.status
        val restoredStatus = if (currentStatus is UpdateStatus.Downloading) {
            UpdateStatus.UpdateAvailable(
                currentVersion = BuildConfig.VERSION_NAME,
                release = currentStatus.release,
            )
        } else {
            UpdateStatus.Idle
        }
        _updateUiState.value = _updateUiState.value.copy(
            status = restoredStatus,
            showUpdateDialog = false,
        )
        val lang = preferences.current().selectedLanguage
        onStatusMessage(DhikrTranslations.ui(
            "update_download_cancelled_msg",
            lang,
            "Update download cancelled.",
        ))
    }

    fun installDownloadedUpdate() {
        val status = _updateUiState.value.status
        val ready = status as? UpdateStatus.ReadyToInstall ?: return
        val apkFile = File(ready.apkFilePath)
        if (!apkFile.exists()) {
            preferences.clearDownloadedApk()
            val lang = preferences.current().selectedLanguage
            _updateUiState.value = _updateUiState.value.copy(
                status = UpdateStatus.Error(
                    DhikrTranslations.ui(
                        "update_apk_missing_msg",
                        lang,
                        "Downloaded APK file could not be found. Please download again.",
                    ),
                ),
                downloadedApkPath = null,
                downloadedApkVersion = null,
            )
            return
        }

        if (!ApkUpdateDownloader.canRequestPackageInstalls(appContext)) {
            _updateUiState.value = _updateUiState.value.copy(
                status = ready.copy(waitingForInstallPermission = true),
                pendingInstallAfterPermission = true,
                showUpdateDialog = true,
            )
            openUnknownSourcesSettings()
            return
        }

        launchPackageInstaller(apkFile)
    }

    fun openUnknownSourcesSettings() {
        val intent = ApkUpdateDownloader.createUnknownSourcesSettingsIntent(appContext)
        runCatching {
            appContext.startActivity(intent)
        }.onFailure {
            val lang = preferences.current().selectedLanguage
            onStatusMessage(DhikrTranslations.ui(
                "update_settings_open_err",
                lang,
                "Could not open Install Unknown Apps settings.",
            ))
        }
    }

    fun onResumeCheckPendingInstall() {
        val cur = _updateUiState.value
        if (!cur.pendingInstallAfterPermission) return
        if (!ApkUpdateDownloader.canRequestPackageInstalls(appContext)) return

        val ready = cur.status as? UpdateStatus.ReadyToInstall ?: return
        val apkFile = File(ready.apkFilePath)
        if (!apkFile.exists()) return

        _updateUiState.value = cur.copy(
            status = ready.copy(waitingForInstallPermission = false),
            pendingInstallAfterPermission = false,
        )
        launchPackageInstaller(apkFile)
    }

    private fun launchPackageInstaller(apkFile: File) {
        runCatching {
            val installIntent = ApkUpdateDownloader.createInstallIntent(appContext, apkFile)
            appContext.startActivity(installIntent)
        }.onFailure {
            val lang = preferences.current().selectedLanguage
            onStatusMessage(DhikrTranslations.ui(
                "update_installer_open_err",
                lang,
                "Could not open Android's package installer.",
            ))
        }
    }

    fun cancelActiveDownload() {
        updateDownloadJob?.cancel()
    }
}
