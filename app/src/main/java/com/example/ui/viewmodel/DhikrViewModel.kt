package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OpenDuaAudioPlayer
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.ProgressEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.BuiltInHisnul
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.DhikrPeriod
import com.example.data.model.StreakDay
import com.example.data.model.StreakStats
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.CollectionDownloadState
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.opendua.OpenDuaMapping
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.BuildConfig
import com.example.ui.navigation.AppRoute
import com.example.ui.tour.GuidedTourState
import com.example.ui.tour.GuidedTourSteps
import com.example.update.ApkDownloadEvent
import com.example.update.ApkUpdateDownloader
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateChecker
import com.example.update.ReleaseFetchResult
import com.example.update.UpdateConstants
import com.example.update.UpdateParserAndComparator
import com.example.update.UpdateStatus
import com.example.update.UpdateUiState
import com.example.widgets.CustomDuaWidgetProvider
import com.example.widgets.DhikrReminderWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar


class DhikrViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = AppPreferences(appContext)
    private val repository = DhikrRepository(
        dao = AppDatabase.getInstance(appContext).dhikrDao(),
        preferences = preferences,
    )

    val audioRepository = OpenDuaAudioRepository(appContext)
    private val audioPlayer = OpenDuaAudioPlayer(
        context = appContext,
        repository = audioRepository,
        onDhikrCompletedForStreak = { completedItem ->
            markDhikrComplete(completedItem)
        },
    )

    val audioPlaybackState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val cachedAudioKeys: StateFlow<Set<String>> = audioRepository.cachedStorageKeys
    val activeAudioDownloads: StateFlow<Set<String>> = audioRepository.activeDownloads
    val audioCacheSizeBytes: StateFlow<Long> = audioRepository.cacheSizeBytes
    val collectionDownloadState: StateFlow<CollectionDownloadState?> = audioRepository.collectionDownloadState


    private val updateController = AppUpdateController(
        appContext = appContext,
        preferences = preferences,
        scope = viewModelScope,
        onStatusMessage = { msg -> _statusMessage.value = msg },
    )
    val updateUiState: StateFlow<UpdateUiState> = updateController.state

    private val _currentPeriod = MutableStateFlow(TimeSchedule.currentPeriod())
    private val _todayKey = MutableStateFlow(TimeSchedule.todayDateKey())
    private val _banner = MutableStateFlow<DhikrCategory?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)

    private val _backStack = MutableStateFlow<List<AppRoute>>(listOf(AppRoute.Home))
    val currentRoute: StateFlow<AppRoute> = MutableStateFlow<AppRoute>(AppRoute.Home).also { flow ->
        viewModelScope.launch {
            _backStack.collect { stack ->
                flow.value = stack.lastOrNull() ?: AppRoute.Home
            }
        }
    }

    private val _guidedTourState = MutableStateFlow(GuidedTourState())
    val guidedTourState: StateFlow<GuidedTourState> = _guidedTourState.asStateFlow()
    private var preTourBackStack: List<AppRoute> = listOf(AppRoute.Home)
    private var autoTourEvaluatedThisSession = false
    private var openedFromExternalIntent = false

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val todayProgressFlow = _todayKey.flatMapLatest { dateKey ->
        repository.observeProgressForDate(dateKey)
    }

    val uiState: StateFlow<MainUiState> = combine(
        _currentPeriod,
        _todayKey,
        repository.settings,
        todayProgressFlow,
        repository.bookmarkIds,
        repository.folders,
        repository.customDhikrs,
        repository.streakRecords,
        repository.totalCompletedDhikrs,
        _banner,
        _statusMessage,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val period = arr[0] as DhikrPeriod
        val today = arr[1] as String
        val settings = arr[2] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val progress = arr[3] as Map<String, ProgressEntity>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = arr[4] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val rawFolders = arr[5] as List<CustomFolder>
        @Suppress("UNCHECKED_CAST")
        val rawCustoms = arr[6] as List<DhikrItem>
        @Suppress("UNCHECKED_CAST")
        val streaks = arr[7] as Map<String, StreakDay>
        val totalCompleted = arr[8] as Int
        val banner = arr[9] as DhikrCategory?
        val statusMsg = arr[10] as String?

        val enrichedCustoms = rawCustoms.map { it.copy(isBookmarked = bookmarks.contains(it.id)) }
        val countsByFolder = enrichedCustoms.groupingBy { it.folderId }.eachCount()
        val enrichedFolders = rawFolders.map { it.copy(itemCount = countsByFolder[it.id] ?: 0) }
        val stats = repository.calculateStreakStats(streaks)

        MainUiState(
            currentPeriod = period,
            todayDateKey = today,
            settings = settings,
            progressByDhikrId = progress,
            bookmarkIds = bookmarks,
            folders = enrichedFolders,
            customDhikrs = enrichedCustoms,
            streakRecords = streaks,
            streakStats = stats,
            totalCompletedDhikrs = totalCompleted,
            sessionCompletedBanner = banner,
            statusMessage = statusMsg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    init {
        DhikrTranslations.init(appContext)
        startClockObserver()
        updateController.cleanupInstalledOrStaleApk()
        updateController.checkForUpdates(manual = false)
    }

    private fun startClockObserver() {
        viewModelScope.launch {
            while (true) {
                refreshClock()
                delay(30_000L)
            }
        }
    }

    fun refreshClock() {
        val now = Calendar.getInstance()
        val period = TimeSchedule.currentPeriod(now)
        val today = TimeSchedule.todayDateKey(now)
        if (period != _currentPeriod.value) {
            _currentPeriod.value = period
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
        if (today != _todayKey.value) {
            _todayKey.value = today
        }
    }

    fun navigateTo(route: AppRoute) {
        val stack = _backStack.value
        if (stack.lastOrNull() != route) {
            _backStack.value = stack + route
        }
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        return if (stack.size > 1) {
            _backStack.value = stack.dropLast(1)
            true
        } else {
            false
        }
    }

    fun navigateHome() {
        _backStack.value = listOf(AppRoute.Home)
    }

    fun dismissBanner() {
        _banner.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun incrementDhikrCount(item: DhikrItem) {
        viewModelScope.launch {
            val current = uiState.value.currentCountFor(item)
            if (current >= item.targetCount) return@launch
            val justCompletedCategory = repository.updateDhikrProgress(
                dateKey = _todayKey.value,
                item = item,
                newCount = current + 1,
            )
            if (justCompletedCategory) {
                _banner.value = item.category
            }
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun markDhikrComplete(item: DhikrItem) {
        viewModelScope.launch {
            val current = uiState.value.currentCountFor(item)
            if (current >= item.targetCount) return@launch
            val justCompletedCategory = repository.updateDhikrProgress(
                dateKey = _todayKey.value,
                item = item,
                newCount = item.targetCount,
            )
            if (justCompletedCategory) {
                _banner.value = item.category
            }
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun resetDhikrCount(item: DhikrItem) {
        viewModelScope.launch {
            repository.updateDhikrProgress(
                dateKey = _todayKey.value,
                item = item,
                newCount = 0,
            )
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun resetCategoryProgress(category: DhikrCategory) {
        viewModelScope.launch {
            repository.resetCategoryProgress(_todayKey.value, category)
            DhikrReminderWidgetProvider.updateAll(appContext)
            val lang = preferences.current().selectedLanguage
            val catLabel = DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)
            _statusMessage.value = DhikrTranslations.uiFormat(
                "msg_progress_reset_fmt",
                lang,
                "Progress reset for {0}",
                catLabel,
            )
        }
    }

    fun toggleBookmark(dhikrId: String) {
        viewModelScope.launch {
            repository.toggleBookmark(dhikrId)
        }
    }

    fun createFolder(name: String, description: String, iconKey: String, colorIndex: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, description, iconKey, colorIndex)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.uiFormat(
                "msg_folder_created_fmt",
                lang,
                "Collection \"{0}\" created",
                name,
            )
        }
    }

    fun updateFolder(folder: CustomFolder) {
        if (folder.name.isBlank()) return
        viewModelScope.launch {
            repository.updateFolder(folder)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_folder_updated", lang, "Collection updated")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_folder_removed", lang, "Collection removed")
        }
    }

    fun saveCustomDhikr(
        existingId: Long? = null,
        folderId: Long?,
        title: String,
        arabic: String,
        transliteration: String,
        translation: String,
        benefits: String,
        reference: String,
        targetCount: Int,
        assignedCategory: DhikrCategory? = null,
        includeInStreak: Boolean? = null,
        updateAssignedCategory: Boolean = false,
    ) {
        if (title.isBlank() && arabic.isBlank()) return
        viewModelScope.launch {
            val savedId = repository.saveCustomDhikr(
                existingId = existingId,
                folderId = folderId,
                title = if (title.isBlank()) "Custom Dhikr" else title,
                arabic = arabic,
                transliteration = transliteration,
                translation = translation,
                benefits = benefits,
                reference = reference,
                targetCount = targetCount,
            )
            val fullId = DhikrRepository.customDhikrId(savedId)
            preferences.update { cur ->
                val nextPeriodMap = when {
                    assignedCategory != null && assignedCategory.includedInStreak ->
                        cur.customDhikrPeriodMap + (fullId to assignedCategory.id)
                    updateAssignedCategory && (assignedCategory == null || !assignedCategory.includedInStreak) ->
                        cur.customDhikrPeriodMap - fullId
                    else -> cur.customDhikrPeriodMap
                }
                val nextDisabled = if (assignedCategory != null && assignedCategory.includedInStreak) {
                    cur.disabledDhikrIds - fullId
                } else {
                    cur.disabledDhikrIds
                }
                val nextStreakOverrides = if (includeInStreak != null) {
                    cur.streakIncludedOverrides + (fullId to includeInStreak)
                } else {
                    cur.streakIncludedOverrides
                }
                cur.copy(
                    customDhikrPeriodMap = nextPeriodMap,
                    disabledDhikrIds = nextDisabled,
                    streakIncludedOverrides = nextStreakOverrides,
                )
            }
            DhikrReminderWidgetProvider.updateAll(appContext)
            CustomDuaWidgetProvider.updateAll(appContext)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = when {
                existingId != null -> DhikrTranslations.ui("msg_custom_updated", lang, "Custom dhikr updated")
                assignedCategory != null && assignedCategory.includedInStreak -> {
                    val catLabel = DhikrTranslations.ui("cat_${assignedCategory.id}", lang, assignedCategory.shortTitle)
                    DhikrTranslations.uiFormat("msg_added_to_list_fmt", lang, "Added to {0} list", catLabel)
                }
                else -> DhikrTranslations.ui("msg_custom_added", lang, "Custom dhikr added")
            }
        }
    }

    fun deleteCustomDhikr(customId: Long) {
        viewModelScope.launch {
            repository.deleteCustomDhikr(customId)
            DhikrReminderWidgetProvider.updateAll(appContext)
            CustomDuaWidgetProvider.updateAll(appContext)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_custom_deleted", lang, "Custom dhikr deleted")
        }
    }

    fun toggleDhikrEnabled(dhikrId: String) {
        preferences.update { settings ->
            val updated = if (settings.disabledDhikrIds.contains(dhikrId)) {
                settings.disabledDhikrIds - dhikrId
            } else {
                settings.disabledDhikrIds + dhikrId
            }
            settings.copy(disabledDhikrIds = updated)
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
    }

    fun toggleDhikrStreakIncluded(item: DhikrItem) {
        preferences.update { settings ->
            val current = settings.isDhikrIncludedInStreak(item)
            val next = !current
            settings.copy(
                streakIncludedOverrides = settings.streakIncludedOverrides + (item.id to next),
            )
        }
        val lang = preferences.current().selectedLanguage
        val nowIncluded = preferences.current().isDhikrIncludedInStreak(item)
        val title = if (item.isCustom) item.title else DhikrTranslations.titleFor(item.id, lang, item.title)
        _statusMessage.value = if (nowIncluded) {
            "\"$title\" included in streak"
        } else {
            "\"$title\" excluded from streak"
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
    }

    fun moveDhikr(category: DhikrCategory, dhikrId: String, direction: Int) {
        if (direction == 0) return
        val currentIds = uiState.value.allManageableItemsFor(category).map { it.id }.toMutableList()
        val index = currentIds.indexOf(dhikrId)
        if (index < 0) return
        val targetIndex = (index + direction).coerceIn(0, currentIds.lastIndex)
        if (targetIndex == index) return
        val moved = currentIds.removeAt(index)
        currentIds.add(targetIndex, moved)
        preferences.update { settings ->
            settings.copy(
                dhikrOrderMap = settings.dhikrOrderMap + (category.id to currentIds),
            )
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
    }

    fun resetCategoryOrder(category: DhikrCategory) {
        preferences.update { settings ->
            settings.copy(
                dhikrOrderMap = settings.dhikrOrderMap - category.id,
            )
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = DhikrTranslations.ui("default_order_restored", lang, "Default order restored")
    }

    fun pinDhikrToWidget(dhikr: DhikrItem) {
        val currentIds = preferences.current().pinnedWidgetDhikrIds
        val wasPinned = currentIds.contains(dhikr.id)
        val nextIds = if (wasPinned) currentIds - dhikr.id else currentIds + dhikr.id
        preferences.update { it.copy(pinnedWidgetDhikrIds = nextIds) }
        CustomDuaWidgetProvider.syncAllInstancesFromGlobal(appContext)
        val lang = preferences.current().selectedLanguage
        val title = if (dhikr.isCustom) dhikr.title else DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title)
        _statusMessage.value = if (wasPinned) {
            DhikrTranslations.uiFormat("msg_unpinned_fmt", lang, "Unpinned \"{0}\"", title)
        } else {
            DhikrTranslations.uiFormat("msg_pinned_fmt", lang, "Pinned \"{0}\" ({1} total)", title, nextIds.size)
        }
    }

    fun setPinnedWidgetDhikrs(dhikrIds: List<String>) {
        preferences.update { it.copy(pinnedWidgetDhikrIds = dhikrIds.distinct()) }
        CustomDuaWidgetProvider.syncAllInstancesFromGlobal(appContext)
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = if (dhikrIds.isEmpty()) {
            DhikrTranslations.ui("msg_cleared_pins", lang, "Cleared pinned widget duas")
        } else {
            DhikrTranslations.uiFormat("msg_saved_pins_fmt", lang, "Saved {0} pinned duas to widget", dhikrIds.size)
        }
    }

    fun setWidgetRotationHours(hours: Int) {
        preferences.update { it.copy(widgetRotationHours = hours.coerceAtLeast(0)) }
        CustomDuaWidgetProvider.syncAllInstancesFromGlobal(appContext)
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = if (hours <= 0) {
            DhikrTranslations.ui("msg_rot_manual", lang, "Widget rotation set to manual")
        } else {
            DhikrTranslations.uiFormat("msg_rot_every_fmt", lang, "Widget rotates every {0}h", hours)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        preferences.update(transform)
        ReminderScheduler.syncAll(appContext, preferences.current())
        DhikrReminderWidgetProvider.updateAll(appContext)
        CustomDuaWidgetProvider.updateAll(appContext)
    }

    fun sendTestNotification() {
        NotificationHelper.showReminder(
            appContext,
            TimeSchedule.periodToCategory(_currentPeriod.value),
        )
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = DhikrTranslations.ui("msg_test_notif_sent", lang, "Test reminder sent")
    }

    fun openFromIntentCategory(categoryId: String?) {
        if (categoryId.isNullOrBlank()) return
        val category = DhikrCategory.entries.firstOrNull { it.id == categoryId } ?: return
        openedFromExternalIntent = true
        navigateTo(AppRoute.Reader(category = category))
    }

    fun openFromIntentDhikrId(dhikrId: String?) {
        if (dhikrId.isNullOrBlank()) return
        openedFromExternalIntent = true
        val builtIn = BuiltInDhikrs.byId(dhikrId)
        if (builtIn != null) {
            val hisnulCat = BuiltInHisnul.hisnulCategoryForDhikrId(builtIn.id)
            navigateTo(
                AppRoute.Reader(
                    category = builtIn.category,
                    initialDhikrId = builtIn.id,
                    hisnulCategoryId = hisnulCat?.id,
                ),
            )
        } else {
            navigateTo(AppRoute.Reader(category = DhikrCategory.CUSTOM, initialDhikrId = dhikrId))
        }
    }

    // ── Animated Interactive Guided Tour (v1.1.0) ────────────────────────────

    fun maybeAutoStartGuidedTour() {
        if (autoTourEvaluatedThisSession || openedFromExternalIntent) return
        autoTourEvaluatedThisSession = true
        if (_guidedTourState.value.isActive) return
        if (!preferences.shouldAutoShowGuidedTour()) return
        preTourBackStack = listOf(AppRoute.Home)
        _guidedTourState.value = GuidedTourState(
            isActive = true,
            stepIndex = 0,
            isManualReplay = false,
            steps = GuidedTourSteps,
        )
        navigateToTourStep(0)
    }

    fun replayGuidedTour() {
        // Never resets or clears guidedTourCompletedVersion automatic tracking
        preTourBackStack = _backStack.value.ifEmpty { listOf(AppRoute.Home) }
        _guidedTourState.value = GuidedTourState(
            isActive = true,
            stepIndex = 0,
            isManualReplay = true,
            steps = GuidedTourSteps,
        )
        navigateToTourStep(0)
    }

    fun nextTourStep() {
        val current = _guidedTourState.value
        if (!current.isActive) return
        val nextIdx = current.stepIndex + 1
        if (nextIdx >= current.steps.size) {
            finishGuidedTour()
        } else {
            _guidedTourState.value = current.copy(stepIndex = nextIdx)
            navigateToTourStep(nextIdx)
        }
    }

    fun previousTourStep() {
        val current = _guidedTourState.value
        if (!current.isActive) return
        val prevIdx = (current.stepIndex - 1).coerceAtLeast(0)
        if (prevIdx != current.stepIndex) {
            _guidedTourState.value = current.copy(stepIndex = prevIdx)
            navigateToTourStep(prevIdx)
        }
    }

    fun skipGuidedTour() {
        endGuidedTour()
    }

    fun finishGuidedTour() {
        endGuidedTour()
    }

    private fun endGuidedTour() {
        val wasManual = _guidedTourState.value.isManualReplay
        _guidedTourState.value = GuidedTourState(isActive = false, stepIndex = 0, isManualReplay = false)
        _backStack.value = preTourBackStack.ifEmpty { listOf(AppRoute.Home) }
        if (!wasManual) {
            preferences.markGuidedTourCompleted()
        }
    }

    private fun navigateToTourStep(index: Int) {
        val step = _guidedTourState.value.steps.getOrNull(index) ?: return
        _backStack.value = if (step.route == AppRoute.Home) {
            listOf(AppRoute.Home)
        } else {
            listOf(AppRoute.Home, step.route)
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        updateSettings { it.copy(appearanceMode = mode) }
    }

    // ── OpenDua Audio Controls ────────────────────────────────────────────────

    fun toggleAudioPlayPause(item: DhikrItem) {
        audioPlayer.togglePlayPause(item)
    }

    fun startPlayAll(category: DhikrCategory, items: List<DhikrItem>) {
        audioPlayer.startPlayAll(category, items)
    }

    fun togglePauseResumeAudio() {
        val state = audioPlaybackState.value
        if (state.status == com.example.data.opendua.AudioPlaybackStatus.PLAYING) {
            audioPlayer.pause()
        } else if (state.status == com.example.data.opendua.AudioPlaybackStatus.PAUSED) {
            audioPlayer.resume()
        }
    }

    fun replayAudio() {
        audioPlayer.replay()
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    fun seekAudioTo(positionMs: Int) {
        audioPlayer.seekTo(positionMs)
    }

    fun skipNextAudio() {
        audioPlayer.skipNextInQueue()
    }

    fun skipPrevAudio() {
        audioPlayer.skipPrevInQueue()
    }

    fun setAudioUiMode(mode: AudioPlayerUiMode) {
        audioPlayer.setUiMode(mode)
    }

    fun setAudioSpeed(speed: Float) {
        audioPlayer.setPlaybackSpeed(speed)
    }

    fun setAudioRepeatFullCount(enabled: Boolean) {
        audioPlayer.setRepeatToFullCount(enabled)
    }

    fun setAudioCountTowardStreak(enabled: Boolean) {
        audioPlayer.setCountTowardStreak(enabled)
    }

    fun setAudioSleepTimer(minutes: Int?) {
        audioPlayer.setSleepTimerMinutes(minutes)
    }

    fun toggleDownloadSingleAudio(item: DhikrItem) {
        if (OpenDuaMapping.refFor(item.id) == null) return
        viewModelScope.launch {
            val lang = preferences.current().selectedLanguage
            val title = if (item.isCustom) item.title else DhikrTranslations.titleFor(item.id, lang, item.title)
            if (audioRepository.isDhikrCached(item.id)) {
                audioRepository.deleteSingle(item.id)
                _statusMessage.value = DhikrTranslations.uiFormat(
                    "msg_audio_removed_fmt",
                    lang,
                    "Removed offline audio for \"{0}\"",
                    title,
                )
            } else {
                _statusMessage.value = DhikrTranslations.uiFormat(
                    "msg_audio_downloading_fmt",
                    lang,
                    "Downloading audio for \"{0}\"…",
                    title,
                )
                val result = audioRepository.downloadSingle(item.id)
                if (result.isSuccess) {
                    _statusMessage.value = DhikrTranslations.uiFormat(
                        "msg_audio_saved_fmt",
                        lang,
                        "Saved offline: \"{0}\"",
                        title,
                    )
                } else {
                    _statusMessage.value = result.exceptionOrNull()?.message
                        ?: DhikrTranslations.ui("msg_audio_dl_err", lang, "Could not download audio.")
                }
            }
        }
    }

    fun downloadAudioCollection(category: DhikrCategory) {
        val items = uiState.value.allManageableItemsFor(category)
        viewModelScope.launch {
            val lang = preferences.current().selectedLanguage
            val catLabel = DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)
            val result = audioRepository.downloadCollection(category, items)
            if (result.isSuccess) {
                val count = result.getOrDefault(0)
                _statusMessage.value = DhikrTranslations.uiFormat(
                    "msg_audio_col_ready_fmt",
                    lang,
                    "{0}: {1} recordings available offline",
                    catLabel,
                    count,
                )
            } else {
                _statusMessage.value = result.exceptionOrNull()?.message
                    ?: DhikrTranslations.ui("msg_audio_dl_err", lang, "Could not download audio.")
            }
        }
    }

    fun cancelAudioCollectionDownload() {
        audioRepository.cancelCollectionDownload()
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = DhikrTranslations.ui("msg_download_cancelled", lang, "Download cancelled")
    }

    fun removeAudioCollection(category: DhikrCategory) {
        val items = uiState.value.allManageableItemsFor(category)
        viewModelScope.launch {
            audioRepository.deleteCollection(items)
            val lang = preferences.current().selectedLanguage
            val catLabel = DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)
            _statusMessage.value = DhikrTranslations.uiFormat(
                "msg_audio_col_removed_fmt",
                lang,
                "Removed offline {0} audio",
                catLabel,
            )
        }
    }

    fun clearAllAudioCache() {
        audioPlayer.stop()
        viewModelScope.launch {
            audioRepository.clearAllCache()
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_cache_cleared", lang, "OpenDua audio & API cache cleared")
        }
    }


    // ── GitHub In-App Update Checker (delegated to AppUpdateController) ───────

    fun checkForUpdates(manual: Boolean) = updateController.checkForUpdates(manual)

    fun showUpdateDialog() = updateController.showUpdateDialog()

    fun dismissUpdateDialogLater() = updateController.dismissUpdateDialogLater()

    fun downloadUpdate(release: GitHubReleaseInfo) = updateController.downloadUpdate(release)

    fun cancelUpdateDownload() = updateController.cancelUpdateDownload()

    fun installDownloadedUpdate() = updateController.installDownloadedUpdate()

    fun openUnknownSourcesSettings() = updateController.openUnknownSourcesSettings()

    fun onResumeCheckPendingInstall() = updateController.onResumeCheckPendingInstall()

    override fun onCleared() {
        super.onCleared()
        updateController.cancelActiveDownload()
        audioPlayer.release()
    }
}
