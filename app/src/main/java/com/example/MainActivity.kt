package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationHelper
import com.example.ui.components.AtmosphericBackground
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DhikrReaderScreen
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalScreen
import com.example.ui.screens.ManageDhikrScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StreakHistoryScreen
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.DhikrViewModel
import com.example.widgets.CustomDuaWidgetProvider

class MainActivity : ComponentActivity() {

    private val viewModel: DhikrViewModel by viewModels()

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
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearStatusMessage()
            }

            DailyDhikrTheme(
                period = state.currentPeriod,
                isDay = state.isDayBackground,
                colorTheme = state.settings.colorTheme,
            ) {
                AtmosphericBackground(isDay = state.isDayBackground) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (val current = route) {
                            is AppRoute.Home -> HomeScreen(
                                state = state,
                                onNavigate = { viewModel.navigateTo(it) },
                            )

                            is AppRoute.Reader -> DhikrReaderScreen(
                                route = current,
                                state = state,
                                audioState = audioState,
                                cachedAudioKeys = cachedAudioKeys,
                                activeAudioDownloads = activeAudioDownloads,
                                onBack = { viewModel.navigateBack() },
                                onIncrement = { viewModel.incrementDhikrCount(it) },
                                onResetSingle = { viewModel.resetDhikrCount(it) },
                                onResetSession = { viewModel.resetCategoryProgress(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onPinToWidget = { viewModel.pinDhikrToWidget(it) },
                                onDismissBanner = { viewModel.dismissBanner() },
                                onOpenManage = { cat -> viewModel.navigateTo(AppRoute.ManageDhikr(cat)) },
                                onToggleAudioPlayPause = { viewModel.toggleAudioPlayPause(it) },
                                onStartPlayAll = { cat, list -> viewModel.startPlayAll(cat, list) },
                                onTogglePauseResumeAudio = { viewModel.togglePauseResumeAudio() },
                                onReplayAudio = { viewModel.replayAudio() },
                                onStopAudio = { viewModel.stopAudio() },
                                onSeekAudioTo = { viewModel.seekAudioTo(it) },
                                onSkipPrevAudio = { viewModel.skipPrevAudio() },
                                onSkipNextAudio = { viewModel.skipNextAudio() },
                                onDownloadOrDeleteAudio = { viewModel.toggleDownloadSingleAudio(it) },
                            )

                            is AppRoute.StreakHistory -> StreakHistoryScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                            )

                            is AppRoute.Achievements -> AchievementsScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                            )

                            is AppRoute.Bookmarks -> BookmarksScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onPinToWidget = { viewModel.pinDhikrToWidget(it) },
                            )

                            is AppRoute.Collections -> CollectionsScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenFolder = { viewModel.navigateTo(AppRoute.FolderDetail(it)) },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onCreateFolder = { n, d, i, c -> viewModel.createFolder(n, d, i, c) },
                                onUpdateFolder = { viewModel.updateFolder(it) },
                                onDeleteFolder = { viewModel.deleteFolder(it) },
                                onSaveCustomDhikr = { id, fid, t, a, tl, tr, b, r, cnt ->
                                    viewModel.saveCustomDhikr(id, fid, t, a, tl, tr, b, r, cnt)
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onPinToWidget = { viewModel.pinDhikrToWidget(it) },
                            )

                            is AppRoute.FolderDetail -> FolderDetailScreen(
                                folderId = current.folderId,
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenReader = { viewModel.navigateTo(it) },
                                onSaveCustomDhikr = { id, fid, t, a, tl, tr, b, r, cnt ->
                                    viewModel.saveCustomDhikr(id, fid, t, a, tl, tr, b, r, cnt)
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onPinToWidget = { viewModel.pinDhikrToWidget(it) },
                            )

                            is AppRoute.ManageDhikr -> ManageDhikrScreen(
                                initialCategory = current.initialCategory,
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onToggleDhikrEnabled = { viewModel.toggleDhikrEnabled(it) },
                                onSaveCustomDhikr = { id, fid, t, a, tl, tr, b, r, cnt, cat ->
                                    viewModel.saveCustomDhikr(id, fid, t, a, tl, tr, b, r, cnt, cat)
                                },
                                onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                            )

                            is AppRoute.Settings -> SettingsScreen(
                                state = state,
                                cachedAudioKeys = cachedAudioKeys,
                                cacheSizeBytes = audioCacheSizeBytes,
                                collectionDownloadState = collectionDownloadState,
                                onBack = { viewModel.navigateBack() },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onSendTestNotification = { viewModel.sendTestNotification() },
                                onSetPinnedWidgetDhikrs = { viewModel.setPinnedWidgetDhikrs(it) },
                                onSetWidgetRotationHours = { viewModel.setWidgetRotationHours(it) },
                                onOpenManageDhikr = { viewModel.navigateTo(AppRoute.ManageDhikr()) },
                                onOpenAbout = { viewModel.navigateTo(AppRoute.About) },
                                onOpenLegal = { viewModel.navigateTo(AppRoute.Legal) },
                                onDownloadAudioCollection = { viewModel.downloadAudioCollection(it) },
                                onCancelAudioCollectionDownload = { viewModel.cancelAudioCollectionDownload() },
                                onRemoveAudioCollection = { viewModel.removeAudioCollection(it) },
                                onClearAllAudioCache = { viewModel.clearAllAudioCache() },
                                onShowMessage = { viewModel.showMessage(it) },
                            )

                            is AppRoute.Legal -> LegalScreen(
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

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 16.dp),
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshClock()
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
