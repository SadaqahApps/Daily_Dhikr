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

data class MainUiState(
    val currentPeriod: DhikrPeriod = TimeSchedule.currentPeriod(),
    val todayDateKey: String = TimeSchedule.todayDateKey(),
    val settings: AppSettings = AppSettings(),
    val progressByDhikrId: Map<String, ProgressEntity> = emptyMap(),
    val bookmarkIds: Set<String> = emptySet(),
    val folders: List<CustomFolder> = emptyList(),
    val customDhikrs: List<DhikrItem> = emptyList(),
    val streakRecords: Map<String, StreakDay> = emptyMap(),
    val streakStats: StreakStats = StreakStats(),
    val totalCompletedDhikrs: Int = 0,
    val sessionCompletedBanner: DhikrCategory? = null,
    val statusMessage: String? = null,
) {
    val isDayBackground: Boolean
        get() = TimeSchedule.isDayBackground(settings.appearanceMode, currentPeriod)

    private fun applyUserTargetCount(item: DhikrItem): DhikrItem {
        return if (item.id == "m_la_ilaha_10") {
            item.copy(targetCount = if (settings.morningTahlilTargetCount == 100) 100 else 10)
        } else {
            item
        }
    }

    fun allManageableItemsFor(category: DhikrCategory): List<DhikrItem> {
        val builtIns = BuiltInDhikrs.byCategory(category)
        val assignedCustoms = if (category == DhikrCategory.MORNING || category == DhikrCategory.EVENING || category == DhikrCategory.BEDTIME) {
            customDhikrs
                .filter { settings.customDhikrPeriodMap[it.id] == category.id }
                .map { it.copy(category = category) }
        } else {
            emptyList()
        }
        val combined = when (category) {
            DhikrCategory.CUSTOM -> settings.orderedItems(category.id, customDhikrs)
            else -> settings.orderedItems(category.id, builtIns + assignedCustoms)
        }
        return combined.map { applyUserTargetCount(it).copy(isBookmarked = bookmarkIds.contains(it.id)) }
    }

    fun activeItemsFor(category: DhikrCategory): List<DhikrItem> {
        return allManageableItemsFor(category).filter { !settings.disabledDhikrIds.contains(it.id) }
    }

    fun completedCountFor(category: DhikrCategory): Int {
        val items = activeItemsFor(category)
        return items.count { progressByDhikrId[it.id]?.completed == true }
    }

    fun totalCountFor(category: DhikrCategory): Int = activeItemsFor(category).size

    fun currentCountFor(item: DhikrItem): Int = progressByDhikrId[item.id]?.currentCount ?: 0

    fun isCompleted(item: DhikrItem): Boolean = progressByDhikrId[item.id]?.completed == true

    fun bookmarkedDhikrs(): List<DhikrItem> {
        val builtIn = BuiltInDhikrs.all
            .filter { bookmarkIds.contains(it.id) }
            .map { applyUserTargetCount(it).copy(isBookmarked = true) }
        val custom = customDhikrs
            .filter { bookmarkIds.contains(it.id) }
            .map { it.copy(isBookmarked = true) }
        return builtIn + custom
    }

    fun pinnedDhikrs(): List<DhikrItem> {
        if (settings.pinnedWidgetDhikrIds.isEmpty()) return emptyList()
        val customMap = customDhikrs.associateBy { it.id }
        return settings.pinnedWidgetDhikrIds.mapNotNull { id ->
            val found = BuiltInDhikrs.byId(id) ?: customMap[id]
            found?.let { applyUserTargetCount(it).copy(isBookmarked = bookmarkIds.contains(id)) }
        }
    }

    fun itemsForReader(route: AppRoute.Reader): List<DhikrItem> {
        val raw = when {
            route.bookmarksOnly -> bookmarkedDhikrs()
            route.folderId != null -> settings.orderedItems(
                DhikrCategory.CUSTOM.id,
                customDhikrs.filter { it.folderId == route.folderId },
            )
            route.category == DhikrCategory.CUSTOM -> settings.orderedItems(
                DhikrCategory.CUSTOM.id,
                customDhikrs,
            )
            else -> activeItemsFor(route.category)
        }
        return raw.map { it.copy(isBookmarked = bookmarkIds.contains(it.id)) }
    }
}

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
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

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
        cleanupInstalledOrStaleApk()
        checkForUpdates(manual = false)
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
        _statusMessage.value = "Default order restored"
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

    fun markTutorialFeaturesSeen(featureKeys: Collection<String>) {
        if (featureKeys.isEmpty()) return
        preferences.update { cur ->
            cur.copy(seenTutorialFeatures = cur.seenTutorialFeatures + featureKeys)
        }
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
        navigateTo(AppRoute.Reader(category = category))
    }

    fun openFromIntentDhikrId(dhikrId: String?) {
        if (dhikrId.isNullOrBlank()) return
        val builtIn = BuiltInDhikrs.byId(dhikrId)
        if (builtIn != null) {
            navigateTo(AppRoute.Reader(category = builtIn.category, initialDhikrId = builtIn.id))
        } else {
            navigateTo(AppRoute.Reader(category = DhikrCategory.CUSTOM, initialDhikrId = dhikrId))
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

    // ── GitHub In-App Update Checker ──────────────────────────────────────────

    private fun cleanupInstalledOrStaleApk() {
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

        viewModelScope.launch {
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
                            _statusMessage.value = DhikrTranslations.uiFormat(
                                "update_uptodate_msg",
                                currentLang,
                                "You are on the latest version (v{0}).",
                                installed,
                            )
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
                        _statusMessage.value = DhikrTranslations.uiFormat(
                            "update_no_releases_msg",
                            currentLang,
                            "No published releases found yet (current: v{0}).",
                            installed,
                        )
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
                        _statusMessage.value = com.example.ui.components.localizeUpdateError(
                            raw = result.message,
                            isNetworkError = result.isNetworkError,
                            lang = currentLang,
                        )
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

        updateDownloadJob = viewModelScope.launch {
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
                        _statusMessage.value = DhikrTranslations.uiFormat(
                            "update_ready_msg",
                            lang,
                            "Update v{0} downloaded and ready to install.",
                            release.versionName,
                        )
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
                        _statusMessage.value = event.message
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
        _statusMessage.value = DhikrTranslations.ui(
            "update_download_cancelled_msg",
            lang,
            "Update download cancelled.",
        )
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
            _statusMessage.value = DhikrTranslations.ui(
                "update_settings_open_err",
                lang,
                "Could not open Install Unknown Apps settings.",
            )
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
            _statusMessage.value = DhikrTranslations.ui(
                "update_installer_open_err",
                lang,
                "Could not open Android's package installer.",
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        updateDownloadJob?.cancel()
        audioPlayer.release()
    }
}
