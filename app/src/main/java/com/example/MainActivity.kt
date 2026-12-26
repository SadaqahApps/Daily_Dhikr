package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrCategory
import com.example.data.model.FontTargetPage
import com.example.data.model.HisnulCategory
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.translations.DhikrTranslations
import com.example.notifications.NotificationHelper
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.FloatingAudioOverlay
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.SalahAchievementsScreen
import com.example.ui.screens.AppLicenseScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.CustomThemeScreen
import com.example.ui.screens.DhikrReaderScreen
import com.example.ui.screens.DuaPictureStudioScreen
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.LegalScreen
import com.example.ui.screens.ManageDhikrScreen
import com.example.data.search.SearchCategoryKind
import com.example.ui.screens.AdhkarSearchResultsScreen
import com.example.ui.screens.MoreAdhkarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StreakHistoryScreen
import com.example.ui.screens.ThemeSettingsScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.tour.GuidedTourOverlay
import com.example.ui.tour.LocalTourRegistry
import com.example.ui.tour.TourTargetRegistry
import com.example.ui.viewmodel.DhikrViewModel
import com.example.widgets.CustomDuaWidgetProvider

class MainActivity : ComponentActivity() {

    private val viewModel: DhikrViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DhikrViewModel(application) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(applicationContext)
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val route by viewModel.currentRoute.collectAsStateWithLifecycle()
            val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
            val cachedAudioKeys by viewModel.cachedAudioKeys.collectAsStateWithLifecycle()
            val activeAudioDownloads by viewModel.activeAudioDownloads.collectAsStateWithLifecycle()
            val audioCacheSizeBytes by viewModel.audioCacheSizeBytes.collectAsStateWithLifecycle()
            val collectionDownloadState by viewModel.collectionDownloadState.collectAsStateWithLifecycle()
            val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
            val tourState by viewModel.guidedTourState.collectAsStateWithLifecycle()
            val tourRegistry = remember { TourTargetRegistry() }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(route) {
                if (route is AppRoute.Home) {
                    viewModel.maybeAutoStartGuidedTour()
                }
            }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearStatusMessage()
            }

            val activeFontPage = when (route) {
                is AppRoute.Home -> FontTargetPage.HOME
                is AppRoute.Reader, is AppRoute.DuaPictureStudio -> FontTargetPage.READER
                is AppRoute.Settings,
                is AppRoute.LanguageSettings,
                is AppRoute.ThemeSettings,
                is AppRoute.CustomTheme,
                is AppRoute.About,
                is AppRoute.Legal,
                is AppRoute.AppLicense,
                -> FontTargetPage.SETTINGS
                is AppRoute.Bookmarks,
                is AppRoute.Collections,
                is AppRoute.FolderDetail,
                is AppRoute.ManageDhikr,
                is AppRoute.MoreAdhkar,
                is AppRoute.AdhkarSearchResults,
                -> FontTargetPage.COLLECTIONS
                is AppRoute.StreakHistory,
                is AppRoute.Achievements,
                is AppRoute.SalahAchievements,
                -> FontTargetPage.PROGRESS
            }

            DailyDhikrTheme(
                period = state.currentPeriod,
                isDay = state.isDayBackground,
                colorTheme = state.settings.colorTheme,
                settings = state.settings,
                activePage = activeFontPage,
            ) {
                AtmosphericBackground(
                    isDay = state.isDayBackground,
                    customMorningPath = state.settings.customBgMorningPath,
                    customEveningPath = state.settings.customBgEveningPath,
                ) {
                    CompositionLocalProvider(LocalTourRegistry provides tourRegistry) {
                        Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                        ) {
                        val activeTourTarget = tourState.currentStep?.id
                        when (val current = route) {
                            is AppRoute.Home -> HomeScreen(
                                state = state,
                                activeTourTarget = activeTourTarget,
                                onNavigate = { viewModel.navigateTo(it) },
                            )

                            is AppRoute.Reader -> DhikrReaderScreen(
                                route = current,
                                state = state,
                                audioState = audioState,
                                cachedAudioKeys = cachedAudioKeys,
                                activeAudioDownloads = activeAudioDownloads,
                                activeTourTarget = activeTourTarget,
                                shouldRequestApproxLocation = viewModel.shouldRequestApproxLocation(),
                                onApproxLocationPermissionResult = { viewModel.onApproxLocationPermissionResult(it) },
                                onBack = { viewModel.navigateBack() },
                                onIncrement = { viewModel.incrementDhikrCount(it) },
                                onMarkComplete = { viewModel.markDhikrComplete(it) },
                                onResetSingle = { viewModel.resetDhikrCount(it) },
                                onResetSession = { viewModel.resetCategoryProgress(it) },
                                onIncrementForKey = { item, key -> viewModel.incrementDhikrCount(item, key) },
                                onMarkCompleteForKey = { item, key -> viewModel.markDhikrComplete(item, key) },
                                onResetSingleForKey = { item, key -> viewModel.resetDhikrCount(item, key) },
                                onResetSalahPrayer = { prayer -> viewModel.resetSalahPrayerProgress(prayer) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onSetDhikrFolders = { id, fids -> viewModel.setDhikrFolders(id, fids) },
                                onCreateFolder = { n, d, i, c, pid -> viewModel.createFolder(n, d, i, c, pid) },
                                onDismissBanner = { viewModel.dismissBanner() },
                                onOpenManage = { cat -> viewModel.navigateTo(AppRoute.ManageDhikr(cat)) },
                                onOpenAchievements = { viewModel.navigateTo(AppRoute.SalahAchievements) },
                                onOpenStreakHistory = { viewModel.navigateTo(AppRoute.StreakHistory) },
                                onSaveCustomDhikr = { id, fids, t, a, tl, tr, b, r, cnt, cat, incStreak ->
                                    viewModel.saveCustomDhikr(
                                        existingId = id,
                                        folderId = fids.firstOrNull(),
                                        folderIds = fids,
                                        title = t,
                                        arabic = a,
                                        transliteration = tl,
                                        translation = tr,
                                        benefits = b,
                                        reference = r,
                                        targetCount = cnt,
                                        assignedCategory = cat,
                                        includeInStreak = incStreak,
                                        updateAssignedCategory = true,
                                    )
                                },
                                onToggleAudioPlayPause = { viewModel.toggleAudioPlayPause(it) },
                                onStartPlayAll = { cat, list -> viewModel.startPlayAll(cat, list) },
                                onTogglePauseResumeAudio = { viewModel.togglePauseResumeAudio() },
                                onReplayAudio = { viewModel.replayAudio() },
                                onStopAudio = { viewModel.stopAudio() },
                                onSeekAudioTo = { viewModel.seekAudioTo(it) },
                                onSkipPrevAudio = { viewModel.skipPrevAudio() },
                                onSkipNextAudio = { viewModel.skipNextAudio() },
                                onDownloadOrDeleteAudio = { viewModel.toggleDownloadSingleAudio(it) },
                                onOpenPictureStudio = { item ->
                                    viewModel.navigateTo(AppRoute.DuaPictureStudio(item.id))
                                },
                            )

                            is AppRoute.MoreAdhkar -> MoreAdhkarScreen(
                                language = state.settings.selectedLanguage,
                                onBack = { viewModel.navigateBack() },
                                onOpenCategory = { hisnulCat ->
                                    if (hisnulCat == HisnulCategory.SALAH_DUAS) {
                                        viewModel.navigateTo(AppRoute.Reader(category = DhikrCategory.AFTER_SALAH))
                                    } else {
                                        viewModel.navigateTo(
                                            AppRoute.Reader(
                                                category = DhikrCategory.CUSTOM,
                                                hisnulCategoryId = hisnulCat.id,
                                            )
                                        )
                                    }
                                },
                                onSearch = { query ->
                                    viewModel.navigateTo(AppRoute.AdhkarSearchResults(query))
                                },
                            )

                            is AppRoute.AdhkarSearchResults -> AdhkarSearchResultsScreen(
                                initialQuery = current.query,
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenResult = { result ->
                                    val targetRoute = when (result.categoryKind) {
                                        SearchCategoryKind.MORNING -> {
                                            if (result.item.isCustom) {
                                                AppRoute.Reader(category = DhikrCategory.CUSTOM, initialDhikrId = result.item.id)
                                            } else {
                                                AppRoute.Reader(category = DhikrCategory.MORNING, initialDhikrId = result.item.id)
                                            }
                                        }
                                        SearchCategoryKind.EVENING -> {
                                            if (result.item.isCustom) {
                                                AppRoute.Reader(category = DhikrCategory.CUSTOM, initialDhikrId = result.item.id)
                                            } else {
                                                AppRoute.Reader(category = DhikrCategory.EVENING, initialDhikrId = result.item.id)
                                            }
                                        }
                                        SearchCategoryKind.BEDTIME -> {
                                            if (result.item.isCustom) {
                                                AppRoute.Reader(category = DhikrCategory.CUSTOM, initialDhikrId = result.item.id)
                                            } else {
                                                AppRoute.Reader(category = DhikrCategory.BEDTIME, initialDhikrId = result.item.id)
                                            }
                                        }
                                        SearchCategoryKind.AFTER_SALAH -> AppRoute.Reader(
                                            category = DhikrCategory.AFTER_SALAH,
                                            initialDhikrId = result.item.id,
                                        )
                                        SearchCategoryKind.HISNUL -> AppRoute.Reader(
                                            category = DhikrCategory.CUSTOM,
                                            initialDhikrId = result.item.id,
                                            hisnulCategoryId = result.hisnulCategory?.id,
                                        )
                                        SearchCategoryKind.CUSTOM -> AppRoute.Reader(
                                            category = DhikrCategory.CUSTOM,
                                            initialDhikrId = result.item.id,
                                        )
                                    }
                                    viewModel.navigateTo(targetRoute)
                                },
                            )

                            is AppRoute.StreakHistory -> StreakHistoryScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                            )

                            is AppRoute.Achievements -> AchievementsScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                            )

                            is AppRoute.SalahAchievements -> SalahAchievementsScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                            )

                            is AppRoute.Bookmarks -> BookmarksScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onSetDhikrFolders = { id, fids -> viewModel.setDhikrFolders(id, fids) },
                                onCreateFolder = { n, d, i, c, pid -> viewModel.createFolder(n, d, i, c, pid) },
                            )

                            is AppRoute.Collections -> CollectionsScreen(
                                state = state,
                                activeTourTarget = activeTourTarget,
                                onBack = { viewModel.navigateBack() },
                                onOpenFolder = { viewModel.navigateTo(AppRoute.FolderDetail(it)) },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onCreateFolder = { n, d, i, c, pid -> viewModel.createFolder(n, d, i, c, pid) },
                                onUpdateFolder = { viewModel.updateFolder(it) },
                                onDeleteFolder = { viewModel.deleteFolder(it) },
                                onSetDhikrFolders = { id, fids -> viewModel.setDhikrFolders(id, fids) },
                                onSaveCustomDhikr = { id, fids, t, a, tl, tr, b, r, cnt, cat, incStreak ->
                                    viewModel.saveCustomDhikr(
                                        existingId = id,
                                        folderId = fids.firstOrNull(),
                                        folderIds = fids,
                                        title = t,
                                        arabic = a,
                                        transliteration = tl,
                                        translation = tr,
                                        benefits = b,
                                        reference = r,
                                        targetCount = cnt,
                                        assignedCategory = cat,
                                        includeInStreak = incStreak,
                                        updateAssignedCategory = true,
                                    )
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onToggleDhikrStreakIncluded = { viewModel.toggleDhikrStreakIncluded(it) },
                            )

                            is AppRoute.FolderDetail -> FolderDetailScreen(
                                folderId = current.folderId,
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenFolder = { viewModel.navigateTo(AppRoute.FolderDetail(it)) },
                                onOpenCollectionsRoot = {
                                    viewModel.navigateHome()
                                    viewModel.navigateTo(AppRoute.Collections)
                                },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onCreateFolder = { n, d, i, c, pid -> viewModel.createFolder(n, d, i, c, pid) },
                                onUpdateFolder = { viewModel.updateFolder(it) },
                                onDeleteFolder = { viewModel.deleteFolder(it) },
                                onToggleDhikrInFolder = { fid, did -> viewModel.toggleDhikrInFolder(fid, did) },
                                onSetDhikrFolders = { id, fids -> viewModel.setDhikrFolders(id, fids) },
                                onSaveCustomDhikr = { id, fids, t, a, tl, tr, b, r, cnt, cat, incStreak ->
                                    viewModel.saveCustomDhikr(
                                        existingId = id,
                                        folderId = fids.firstOrNull(),
                                        folderIds = fids,
                                        title = t,
                                        arabic = a,
                                        transliteration = tl,
                                        translation = tr,
                                        benefits = b,
                                        reference = r,
                                        targetCount = cnt,
                                        assignedCategory = cat,
                                        includeInStreak = incStreak,
                                        updateAssignedCategory = true,
                                    )
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onToggleDhikrStreakIncluded = { viewModel.toggleDhikrStreakIncluded(it) },
                            )

                            is AppRoute.ManageDhikr -> ManageDhikrScreen(
                                initialCategory = current.initialCategory,
                                state = state,
                                activeTourTarget = activeTourTarget,
                                onBack = { viewModel.navigateBack() },
                                onToggleDhikrEnabled = { viewModel.toggleDhikrEnabled(it) },
                                onToggleDhikrStreakIncluded = { viewModel.toggleDhikrStreakIncluded(it) },
                                onMoveDhikr = { cat, id, dir -> viewModel.moveDhikr(cat, id, dir) },
                                onReorderDhikr = { cat, orderedIds -> viewModel.reorderDhikr(cat, orderedIds) },
                                onResetCategoryOrder = { cat -> viewModel.resetCategoryOrder(cat) },
                                onReorderSalahDhikr = { prayer, orderedIds -> viewModel.reorderSalahDhikr(prayer, orderedIds) },
                                onResetSalahOrder = { prayer -> viewModel.resetSalahOrder(prayer) },
                                onSaveCustomDhikr = { id, fids, t, a, tl, tr, b, r, cnt, cat, incStreak, updateCat ->
                                    viewModel.saveCustomDhikr(
                                        existingId = id,
                                        folderId = fids.firstOrNull(),
                                        folderIds = fids,
                                        title = t,
                                        arabic = a,
                                        transliteration = tl,
                                        translation = tr,
                                        benefits = b,
                                        reference = r,
                                        targetCount = cnt,
                                        assignedCategory = cat,
                                        includeInStreak = incStreak,
                                        updateAssignedCategory = updateCat,
                                    )
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                                onSetMorningTahlilTarget = { count ->
                                    viewModel.updateSettings {
                                        it.copy(morningTahlilTargetCount = if (count == 100) 100 else 10)
                                    }
                                },
                                onSetDhikrCounterMode = { dhikrId, oneTap ->
                                    viewModel.updateSettings { currentSettings ->
                                        val nextIds = currentSettings.oneTapCompleteDhikrIds.toMutableSet()
                                        if (oneTap) nextIds.add(dhikrId) else nextIds.remove(dhikrId)
                                        currentSettings.copy(oneTapCompleteDhikrIds = nextIds)
                                    }
                                },
                                onSetCategoryOneTapModes = { enabledIds, disabledIds ->
                                    viewModel.updateSettings { currentSettings ->
                                        val nextIds = currentSettings.oneTapCompleteDhikrIds.toMutableSet()
                                        nextIds.removeAll(disabledIds.toSet())
                                        nextIds.addAll(enabledIds)
                                        currentSettings.copy(oneTapCompleteDhikrIds = nextIds)
                                    }
                                },
                            )

                            is AppRoute.Settings -> SettingsScreen(
                                state = state,
                                cachedAudioKeys = cachedAudioKeys,
                                cacheSizeBytes = audioCacheSizeBytes,
                                collectionDownloadState = collectionDownloadState,
                                onBack = { viewModel.navigateBack() },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onSendTestNotification = { viewModel.sendTestNotification() },
                                onSetBookmarkedWidgetDhikrs = { viewModel.setBookmarkedWidgetDhikrs(it) },
                                onSetWidgetRotationHours = { viewModel.setWidgetRotationHours(it) },
                                onOpenManageDhikr = { viewModel.navigateTo(AppRoute.ManageDhikr()) },
                                onOpenLanguageSettings = { viewModel.navigateTo(AppRoute.LanguageSettings) },
                                onOpenThemeSettings = { viewModel.navigateTo(AppRoute.ThemeSettings) },
                                onOpenAbout = { viewModel.navigateTo(AppRoute.About) },
                                onOpenLegal = { viewModel.navigateTo(AppRoute.Legal) },
                                onDownloadAudioCollection = { viewModel.downloadAudioCollection(it) },
                                onCancelAudioCollectionDownload = { viewModel.cancelAudioCollectionDownload() },
                                onRemoveAudioCollection = { viewModel.removeAudioCollection(it) },
                                onClearAllAudioCache = { viewModel.clearAllAudioCache() },
                                updateState = updateState,
                                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                onShowUpdateDialog = { viewModel.showUpdateDialog() },
                                onDownloadUpdate = { viewModel.downloadUpdate(it) },
                                onInstallUpdate = { viewModel.installDownloadedUpdate() },
                                onReplayGuidedTour = { viewModel.replayGuidedTour() },
                                onShowMessage = { viewModel.showMessage(it) },
                            )

                            is AppRoute.LanguageSettings -> LanguageSettingsScreen(
                                settings = state.settings,
                                onBack = { viewModel.navigateBack() },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onShowMessage = { viewModel.showMessage(it) },
                                onSelectLanguage = { viewModel.selectLanguage(it) },
                            )

                            is AppRoute.ThemeSettings -> ThemeSettingsScreen(
                                settings = state.settings,
                                onBack = { viewModel.navigateBack() },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onOpenCustomTheme = { viewModel.navigateTo(AppRoute.CustomTheme) },
                                onShowMessage = { viewModel.showMessage(it) },
                            )

                            is AppRoute.DuaPictureStudio -> {
                                val target = BuiltInDhikrs.byId(current.dhikrId)
                                    ?: state.customDhikrs.firstOrNull { it.id == current.dhikrId }
                                if (target != null) {
                                    DuaPictureStudioScreen(
                                        item = target,
                                        language = state.settings.selectedLanguage,
                                        onBack = { viewModel.navigateBack() },
                                        onShowMessage = { viewModel.showMessage(it) },
                                    )
                                } else {
                                    LaunchedEffect(current.dhikrId) {
                                        viewModel.navigateBack()
                                    }
                                }
                            }

                            is AppRoute.CustomTheme -> CustomThemeScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onShowMessage = { viewModel.showMessage(it) },
                            )

                            is AppRoute.Legal -> LegalScreen(
                                onBack = { viewModel.navigateBack() },
                                onOpenAppLicense = { viewModel.navigateTo(AppRoute.AppLicense) },
                                onShowMessage = { viewModel.showMessage(it) },
                                language = state.settings.selectedLanguage,
                            )

                            is AppRoute.AppLicense -> AppLicenseScreen(
                                onBack = { viewModel.navigateBack() },
                                onShowMessage = { viewModel.showMessage(it) },
                                language = state.settings.selectedLanguage,
                            )

                            is AppRoute.About -> AboutScreen(
                                onBack = { viewModel.navigateBack() },
                                onOpenLegal = { viewModel.navigateTo(AppRoute.Legal) },
                                onShowMessage = { viewModel.showMessage(it) },
                                language = state.settings.selectedLanguage,
                            )
                        }
                        }

                        val currentReader = route as? AppRoute.Reader
                        val hisnulOpenCat = currentReader?.hisnulCategoryId?.let { HisnulCategory.byId(it) }
                        val playAllCategory = when {
                            hisnulOpenCat != null -> DhikrCategory.CUSTOM
                            currentReader != null && currentReader.category != DhikrCategory.CUSTOM -> currentReader.category
                            state.isDayBackground -> DhikrCategory.MORNING
                            else -> DhikrCategory.EVENING
                        }
                        val lang = state.settings.selectedLanguage
                        val playAllCatLabel = if (hisnulOpenCat != null) {
                            DhikrTranslations.ui(hisnulOpenCat.titleKey, lang, hisnulOpenCat.defaultTitle)
                        } else {
                            DhikrTranslations.ui("cat_${playAllCategory.id}", lang, playAllCategory.shortTitle)
                        }
                        val playAllBtnLabel = DhikrTranslations.uiFormat(
                            "play_all_label",
                            lang,
                            "Play All · {0}",
                            playAllCatLabel,
                        )
                        val overlayAlignment = if (audioState.uiMode == AudioPlayerUiMode.MINIMIZED_AVATAR) {
                            Alignment.BottomEnd
                        } else {
                            Alignment.BottomCenter
                        }

                        FloatingAudioOverlay(
                            audioState = audioState,
                            lang = lang,
                            playAllLabel = playAllBtnLabel,
                            onSetUiMode = { viewModel.setAudioUiMode(it) },
                            onTogglePauseResume = { viewModel.togglePauseResumeAudio() },
                            onStop = { viewModel.stopAudio() },
                            onSeekTo = { viewModel.seekAudioTo(it) },
                            onSkipPrev = { viewModel.skipPrevAudio() },
                            onSkipNext = { viewModel.skipNextAudio() },
                            onSetSpeed = { viewModel.setAudioSpeed(it) },
                            onSetRepeatFullCount = { viewModel.setAudioRepeatFullCount(it) },
                            onSetCountTowardStreak = { viewModel.setAudioCountTowardStreak(it) },
                            onSetSleepTimer = { viewModel.setAudioSleepTimer(it) },
                            onPlayAllCurrentSession = {
                                val list = if (currentReader != null && currentReader.hisnulCategoryId != null) {
                                    state.itemsForReader(currentReader)
                                } else {
                                    state.activeItemsFor(playAllCategory)
                                }
                                viewModel.startPlayAll(playAllCategory, list)
                                viewModel.setAudioUiMode(AudioPlayerUiMode.MINI_BAR)
                            },
                            modifier = Modifier
                                .align(overlayAlignment)
                                .navigationBarsPadding()
                                .padding(bottom = 8.dp),
                        )

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (audioState.uiMode == AudioPlayerUiMode.MINI_BAR) 76.dp else 16.dp),
                        )

                        UpdateAvailableDialog(
                            updateState = updateState,
                            lang = lang,
                            onDownload = { viewModel.downloadUpdate(it) },
                            onInstall = { viewModel.installDownloadedUpdate() },
                            onOpenInstallPermission = { viewModel.openUnknownSourcesSettings() },
                            onCancelDownload = { viewModel.cancelUpdateDownload() },
                            onDismissLater = { viewModel.dismissUpdateDialogLater() },
                        )

                        GuidedTourOverlay(
                            tourState = tourState,
                            registry = tourRegistry,
                            lang = lang,
                            onNext = { viewModel.nextTourStep() },
                            onPrevious = { viewModel.previousTourStep() },
                            onSkip = { viewModel.skipGuidedTour() },
                            onFinish = { viewModel.finishGuidedTour() },
                            onNavigateSubRoute = { viewModel.navigateTourSubRoute(it) },
                            onStopDemoAudio = { viewModel.stopAudio() },
                        )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshApproxLocationIfPermitted()
        viewModel.refreshClock()
        viewModel.syncReminders()
        viewModel.onResumeCheckPendingInstall()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.refreshSystemLanguage()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val categoryId = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_CATEGORY)
        val dhikrId = intent.getStringExtra(CustomDuaWidgetProvider.EXTRA_OPEN_DHIKR_ID)
        if (!dhikrId.isNullOrBlank()) {
            viewModel.openFromIntentDhikrId(dhikrId)
            intent.removeExtra(CustomDuaWidgetProvider.EXTRA_OPEN_DHIKR_ID)
        } else if (!categoryId.isNullOrBlank()) {
            viewModel.openFromIntentCategory(categoryId)
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_CATEGORY)
        }
    }
}
