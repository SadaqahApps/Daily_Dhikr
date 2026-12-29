package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OpenDuaAudioPlayer
import com.example.data.ApproxLocationProvider
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.ProgressEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.BuiltInHisnul
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.DhikrPeriod
import com.example.data.model.FolderHierarchy
import com.example.data.model.SalahPrayer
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
import com.example.ui.tour.GuidedTourSection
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private data class LogicalProgressSnapshot(
    val bedtimeDateKey: String,
    val progressByDhikrId: Map<String, ProgressEntity>,
)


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

    private val _currentPeriod = MutableStateFlow(
        TimeSchedule.currentPeriod(
            latitude = preferences.getApproxLocation()?.first,
            longitude = preferences.getApproxLocation()?.second,
        ),
    )
    private val _todayKey = MutableStateFlow(TimeSchedule.todayDateKey())
    private val _bedtimeDateKey = MutableStateFlow(
        TimeSchedule.bedtimeDateKey(
            latitude = preferences.getApproxLocation()?.first,
            longitude = preferences.getApproxLocation()?.second,
        ),
    )
    private val _currentSalahPrayer = MutableStateFlow(
        SalahPrayer.forCurrentTime(
            latitude = preferences.getApproxLocation()?.first,
            longitude = preferences.getApproxLocation()?.second,
        ),
    )
    private val _banner = MutableStateFlow<DhikrCategory?>(null)
    private val _salahBanner = MutableStateFlow<SalahPrayer?>(null)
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
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val logicalProgressFlow = combine(todayProgressFlow, _bedtimeDateKey) { todayProgress, bedtimeDateKey ->
        todayProgress to bedtimeDateKey
    }.flatMapLatest { (todayProgress, bedtimeDateKey) ->
        repository.observeProgressForDate(bedtimeDateKey)
            .onStart { emit(emptyMap()) }
            .map { bedtimeProgress ->
                val nonBedtimeProgress = todayProgress.filterValues {
                    it.categoryId != DhikrCategory.BEDTIME.id
                }
                val logicalBedtimeProgress = bedtimeProgress.filterValues {
                    it.categoryId == DhikrCategory.BEDTIME.id
                }
                LogicalProgressSnapshot(
                    bedtimeDateKey = bedtimeDateKey,
                    progressByDhikrId = nonBedtimeProgress + logicalBedtimeProgress,
                )
            }
    }

    val uiState: StateFlow<MainUiState> = combine(
        _currentPeriod,
        _todayKey,
        repository.settings,
        logicalProgressFlow,
        repository.bookmarkIds,
        repository.folders,
        repository.customDhikrs,
        repository.streakRecords,
        repository.totalCompletedDhikrs,
        _banner,
        _statusMessage,
        repository.completedAfterSalahProgress,
        _salahBanner,
        _currentSalahPrayer,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val period = arr[0] as DhikrPeriod
        val today = arr[1] as String
        val settings = arr[2] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val progressSnapshot = arr[3] as LogicalProgressSnapshot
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
        @Suppress("UNCHECKED_CAST")
        val completedSalah = arr[11] as List<ProgressEntity>
        val salahBanner = arr[12] as SalahPrayer?
        val currentSalah = arr[13] as SalahPrayer

        val enrichedCustoms = rawCustoms.map { it.copy(isBookmarked = bookmarks.contains(it.id)) }
        val validFolderIds = rawFolders.map { it.id }.toSet()
        val customIdsSet = enrichedCustoms.map { it.id }.toSet()
        val builtInIdsSet = BuiltInDhikrs.all.map { it.id }.toSet()
        val resolvedParents = rawFolders.associate { folder ->
            val rawPid = settings.folderParentMap[folder.id]
            val safePid = if (rawPid != null && rawPid != folder.id && rawPid in validFolderIds) rawPid else null
            folder.id to safePid
        }
        val subfolderCounts = resolvedParents.values.filterNotNull().groupingBy { it }.eachCount()
        val enrichedFolders = rawFolders.map { folder ->
            val effectiveCount = FolderHierarchy.effectiveDhikrIdsForFolder(
                folderId = folder.id,
                customDhikrs = enrichedCustoms,
                folderDhikrIdsMap = settings.folderDhikrIdsMap,
            ).count { id -> id in builtInIdsSet || id in customIdsSet }
            folder.copy(
                parentFolderId = resolvedParents[folder.id],
                itemCount = effectiveCount,
                subfolderCount = subfolderCounts[folder.id] ?: 0,
            )
        }
        val stats = repository.calculateStreakStats(streaks)
        val salahRecords = repository.buildSalahStreakRecords(completedSalah, settings.disabledDhikrIds)
        val salahStats = repository.calculateSalahStreakStats(salahRecords)
        val salahSuffixes = SalahPrayer.entries.map { "__${it.id}" }
        val totalSalahCompleted = completedSalah.count { row ->
            salahSuffixes.any { suffix -> row.dhikrId.endsWith(suffix) }
        }

        MainUiState(
            currentPeriod = period,
            todayDateKey = today,
            bedtimeDateKey = progressSnapshot.bedtimeDateKey,
            currentSalahPrayer = currentSalah,
            settings = settings,
            progressByDhikrId = progressSnapshot.progressByDhikrId,
            bookmarkIds = bookmarks,
            folders = enrichedFolders,
            customDhikrs = enrichedCustoms,
            streakRecords = streaks,
            streakStats = stats,
            salahStreakRecords = salahRecords,
            salahStreakStats = salahStats,
            totalCompletedDhikrs = totalCompleted,
            totalCompletedSalahDhikrs = totalSalahCompleted,
            sessionCompletedBanner = banner,
            salahCompletedBanner = salahBanner,
            statusMessage = statusMsg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            currentPeriod = _currentPeriod.value,
            todayDateKey = _todayKey.value,
            bedtimeDateKey = _bedtimeDateKey.value,
            currentSalahPrayer = _currentSalahPrayer.value,
            settings = preferences.current(),
        ),
    )

    init {
        DhikrTranslations.init(appContext)
        SalahPrayer.cachedCoordinates = preferences.getApproxLocation()
        _currentPeriod.value = TimeSchedule.currentPeriod(
            latitude = SalahPrayer.cachedCoordinates?.first,
            longitude = SalahPrayer.cachedCoordinates?.second,
        )
        _bedtimeDateKey.value = TimeSchedule.bedtimeDateKey(
            latitude = SalahPrayer.cachedCoordinates?.first,
            longitude = SalahPrayer.cachedCoordinates?.second,
        )
        _currentSalahPrayer.value = SalahPrayer.forCurrentTime()
        refreshApproxLocationIfPermitted()
        ReminderScheduler.syncAll(appContext, preferences.current())
        startClockObserver()
        updateController.cleanupInstalledOrStaleApk()
        updateController.checkForUpdates(manual = false)
    }

    fun shouldRequestApproxLocation(): Boolean {
        return !ApproxLocationProvider.hasCoarseLocationPermission(appContext) &&
            !preferences.hasPromptedApproxLocation()
    }

    fun onApproxLocationPermissionResult(granted: Boolean) {
        preferences.markApproxLocationPrompted()
        if (granted) {
            refreshApproxLocationIfPermitted()
        }
    }

    fun refreshApproxLocationIfPermitted() {
        if (!ApproxLocationProvider.hasCoarseLocationPermission(appContext)) return
        ApproxLocationProvider.fetchSingleApproxLocation(appContext) { (lat, lon) ->
            preferences.setApproxLocation(lat, lon)
            SalahPrayer.cachedCoordinates = lat to lon
            val updatedPeriod = TimeSchedule.currentPeriod(
                latitude = lat,
                longitude = lon,
            )
            if (updatedPeriod != _currentPeriod.value) {
                _currentPeriod.value = updatedPeriod
                DhikrReminderWidgetProvider.updateAll(appContext)
            }
            _bedtimeDateKey.value = TimeSchedule.bedtimeDateKey(
                latitude = lat,
                longitude = lon,
            )
            val updated = SalahPrayer.forCurrentTime(latitude = lat, longitude = lon)
            if (updated != _currentSalahPrayer.value) {
                _currentSalahPrayer.value = updated
            }
        }
    }

    fun syncReminders() {
        ReminderScheduler.syncAll(appContext, preferences.current())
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
        refreshSystemLanguage()
        val now = Calendar.getInstance()
        val period = TimeSchedule.currentPeriod(
            now,
            latitude = SalahPrayer.cachedCoordinates?.first,
            longitude = SalahPrayer.cachedCoordinates?.second,
        )
        val today = TimeSchedule.todayDateKey(now)
        val bedtimeDate = TimeSchedule.bedtimeDateKey(
            now,
            latitude = SalahPrayer.cachedCoordinates?.first,
            longitude = SalahPrayer.cachedCoordinates?.second,
        )
        val salah = SalahPrayer.forCurrentTime(now)
        if (period != _currentPeriod.value) {
            _currentPeriod.value = period
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
        if (today != _todayKey.value) {
            _todayKey.value = today
        }
        if (bedtimeDate != _bedtimeDateKey.value) {
            _bedtimeDateKey.value = bedtimeDate
        }
        if (salah != _currentSalahPrayer.value) {
            _currentSalahPrayer.value = salah
        }
    }

    fun refreshSystemLanguage() {
        preferences.refreshSystemLanguageIfAutomatic()
    }

    fun selectLanguage(language: AppLanguage) {
        preferences.selectLanguage(language)
        ReminderScheduler.syncAll(appContext, preferences.current())
        DhikrReminderWidgetProvider.updateAll(appContext)
        CustomDuaWidgetProvider.updateAll(appContext)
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
        _salahBanner.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    private fun progressDateKeyFor(item: DhikrItem): String {
        val assignedCategory = preferences.current().customDhikrPeriodMap[item.id]
            ?.let { categoryId -> DhikrCategory.entries.firstOrNull { it.id == categoryId } }
        val category = assignedCategory ?: item.category
        return if (category == DhikrCategory.BEDTIME) _bedtimeDateKey.value else _todayKey.value
    }

    private suspend fun checkAndEmitCompletionBanner(item: DhikrItem, progressKey: String, justCompletedCategory: Boolean) {
        if (justCompletedCategory) {
            _banner.value = item.category
        } else if (item.category == DhikrCategory.AFTER_SALAH) {
            val prayer = SalahPrayer.entries.firstOrNull { progressKey.endsWith("__${it.id}") }
            if (prayer != null && repository.isSalahPrayerCompleteSync(_todayKey.value, prayer)) {
                _salahBanner.value = prayer
            }
        }
    }

    fun incrementDhikrCount(item: DhikrItem, progressKey: String = item.id) {
        viewModelScope.launch {
            val current = uiState.value.currentCountFor(item, progressKey)
            if (current >= item.targetCount) return@launch
            val justCompletedCategory = repository.updateDhikrProgress(
                dateKey = progressDateKeyFor(item),
                item = item,
                newCount = current + 1,
                progressKey = progressKey,
            )
            checkAndEmitCompletionBanner(item, progressKey, justCompletedCategory)
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun markDhikrComplete(item: DhikrItem, progressKey: String = item.id) {
        viewModelScope.launch {
            val current = uiState.value.currentCountFor(item, progressKey)
            if (current >= item.targetCount) return@launch
            val justCompletedCategory = repository.updateDhikrProgress(
                dateKey = progressDateKeyFor(item),
                item = item,
                newCount = item.targetCount,
                progressKey = progressKey,
            )
            checkAndEmitCompletionBanner(item, progressKey, justCompletedCategory)
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun resetDhikrCount(item: DhikrItem, progressKey: String = item.id) {
        viewModelScope.launch {
            repository.updateDhikrProgress(
                dateKey = progressDateKeyFor(item),
                item = item,
                newCount = 0,
                progressKey = progressKey,
            )
            if (_banner.value == item.category) {
                _banner.value = null
            }
            if (item.category == DhikrCategory.AFTER_SALAH) {
                val prayer = SalahPrayer.entries.firstOrNull { progressKey.endsWith("__${it.id}") }
                if (prayer != null && _salahBanner.value == prayer) {
                    _salahBanner.value = null
                }
            }
            DhikrReminderWidgetProvider.updateAll(appContext)
        }
    }

    fun resetCategoryProgress(category: DhikrCategory) {
        viewModelScope.launch {
            val dateKey = if (category == DhikrCategory.BEDTIME) _bedtimeDateKey.value else _todayKey.value
            repository.resetCategoryProgress(dateKey, category)
            if (_banner.value == category) {
                _banner.value = null
            }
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

    fun resetSalahPrayerProgress(prayer: SalahPrayer) {
        viewModelScope.launch {
            repository.resetSalahPrayerProgress(_todayKey.value, prayer)
            if (_salahBanner.value == prayer) {
                _salahBanner.value = null
            }
            DhikrReminderWidgetProvider.updateAll(appContext)
            val lang = preferences.current().selectedLanguage
            val prayerLabel = DhikrTranslations.ui(prayer.titleKey, lang, prayer.defaultTitle)
            _statusMessage.value = DhikrTranslations.uiFormat(
                "msg_progress_reset_fmt",
                lang,
                "Progress reset for {0}",
                prayerLabel,
            )
        }
    }

    fun toggleBookmark(dhikrId: String) {
        viewModelScope.launch {
            repository.toggleBookmark(dhikrId)
            CustomDuaWidgetProvider.syncAllInstancesFromBookmarks(appContext)
        }
    }

    fun createFolder(
        name: String,
        description: String,
        iconKey: String,
        colorIndex: Int,
        parentFolderId: Long? = null,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createFolder(name, description, iconKey, colorIndex)
            if (parentFolderId != null) {
                preferences.update { settings ->
                    settings.copy(
                        folderParentMap = settings.folderParentMap + (newId to parentFolderId),
                    )
                }
            }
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
            val allFolders = uiState.value.folders
            val validParent = folder.parentFolderId?.takeIf { candidate ->
                candidate != folder.id &&
                    allFolders.any { it.id == candidate } &&
                    !FolderHierarchy.wouldCreateCycle(folder.id, candidate, allFolders)
            }
            preferences.update { settings ->
                val nextParentMap = if (validParent == null) {
                    settings.folderParentMap - folder.id
                } else {
                    settings.folderParentMap + (folder.id to validParent)
                }
                settings.copy(folderParentMap = nextParentMap)
            }
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_folder_updated", lang, "Collection updated")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            preferences.update { settings ->
                val nextParentMap = FolderHierarchy.reParentMapOnDelete(folderId, settings.folderParentMap)
                val nextFolderDhikrs = settings.folderDhikrIdsMap - FolderHierarchy.folderKey(folderId)
                val nextOrderMap = settings.dhikrOrderMap - FolderHierarchy.orderKeyForFolder(folderId)
                settings.copy(
                    folderParentMap = nextParentMap,
                    folderDhikrIdsMap = nextFolderDhikrs,
                    dhikrOrderMap = nextOrderMap,
                )
            }
            repository.deleteFolder(folderId)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = DhikrTranslations.ui("msg_folder_removed", lang, "Collection removed")
        }
    }

    fun setDhikrFolders(dhikrId: String, targetFolderIds: Set<Long>) {
        viewModelScope.launch {
            val currentFolders = uiState.value.folders
            val validFolderIds = currentFolders.map { it.id }.toSet()
            val cleanTargets = targetFolderIds.filter { it in validFolderIds }.toSet()
            val customRawId = dhikrId.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                ?.takeIf { dhikrId.startsWith(DhikrRepository.CUSTOM_PREFIX) }
            val currentCustom = if (customRawId != null) {
                uiState.value.customDhikrs.firstOrNull { it.id == dhikrId }
            } else null

            preferences.update { settings ->
                val nextMap = settings.folderDhikrIdsMap.toMutableMap()
                for (folder in currentFolders) {
                    val key = FolderHierarchy.folderKey(folder.id)
                    val existing = nextMap[key].orEmpty().toMutableList()
                    if (folder.id in cleanTargets) {
                        if (dhikrId !in existing) existing.add(dhikrId)
                        nextMap[key] = existing
                    } else {
                        existing.remove(dhikrId)
                        if (existing.isEmpty()) nextMap.remove(key) else nextMap[key] = existing
                    }
                }
                settings.copy(folderDhikrIdsMap = nextMap)
            }

            if (customRawId != null && currentCustom != null) {
                val nextLegacy = if (currentCustom.folderId in cleanTargets) {
                    currentCustom.folderId
                } else {
                    cleanTargets.firstOrNull()
                }
                repository.updateCustomDhikrFolderId(customRawId, nextLegacy)
            }

            val lang = preferences.current().selectedLanguage
            _statusMessage.value = if (cleanTargets.isEmpty()) {
                DhikrTranslations.ui("msg_removed_from_folders", lang, "Removed from folders")
            } else {
                DhikrTranslations.uiFormat(
                    "msg_saved_to_folders_fmt",
                    lang,
                    "Saved in {0} folder(s)",
                    cleanTargets.size,
                )
            }
        }
    }

    fun toggleDhikrInFolder(folderId: Long, dhikrId: String) {
        viewModelScope.launch {
            val currentSet = uiState.value.folderIdsForDhikrId(dhikrId)
            val nextSet = if (folderId in currentSet) currentSet - folderId else currentSet + folderId
            setDhikrFolders(dhikrId, nextSet)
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
        folderIds: Set<Long>? = null,
    ) {
        if (title.isBlank() && arabic.isBlank()) return
        viewModelScope.launch {
            val validFolderIds = uiState.value.folders.map { it.id }.toSet()
            val resolvedFolderIds = (folderIds ?: setOfNotNull(folderId))
                .filter { it in validFolderIds }
                .toSet()
            val primaryFolderId = resolvedFolderIds.firstOrNull()
            val savedId = repository.saveCustomDhikr(
                existingId = existingId,
                folderId = primaryFolderId,
                title = if (title.isBlank()) "Custom Dhikr" else title,
                arabic = arabic,
                transliteration = transliteration,
                translation = translation,
                benefits = benefits,
                reference = reference,
                targetCount = targetCount,
            )
            val fullId = DhikrRepository.customDhikrId(savedId)
            val currentFolders = uiState.value.folders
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
                val nextFolderDhikrs = cur.folderDhikrIdsMap.toMutableMap()
                for (folder in currentFolders) {
                    val key = FolderHierarchy.folderKey(folder.id)
                    val list = nextFolderDhikrs[key].orEmpty().toMutableList()
                    if (folder.id in resolvedFolderIds) {
                        if (fullId !in list) list.add(fullId)
                        nextFolderDhikrs[key] = list
                    } else {
                        list.remove(fullId)
                        if (list.isEmpty()) nextFolderDhikrs.remove(key) else nextFolderDhikrs[key] = list
                    }
                }
                cur.copy(
                    customDhikrPeriodMap = nextPeriodMap,
                    disabledDhikrIds = nextDisabled,
                    streakIncludedOverrides = nextStreakOverrides,
                    folderDhikrIdsMap = nextFolderDhikrs,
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

    fun reorderDhikr(category: DhikrCategory, orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        val existingIds = uiState.value.allManageableItemsFor(category).map { it.id }
        val filtered = orderedIds.filter { it in existingIds }.distinct()
        val missing = existingIds.filter { it !in filtered }
        val finalIds = filtered + missing
        if (finalIds == existingIds) return
        preferences.update { settings ->
            settings.copy(
                dhikrOrderMap = settings.dhikrOrderMap + (category.id to finalIds),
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

    fun reorderSalahDhikr(prayer: SalahPrayer, orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        val existingIds = uiState.value.allManageableItemsForSalah(prayer).map { it.id }
        val filtered = orderedIds.filter { it in existingIds }.distinct()
        val missing = existingIds.filter { it !in filtered }
        val finalIds = filtered + missing
        if (finalIds == existingIds) return
        val orderKey = BuiltInAfterSalah.orderKey(prayer)
        preferences.update { settings ->
            settings.copy(
                dhikrOrderMap = settings.dhikrOrderMap + (orderKey to finalIds),
            )
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
    }

    fun resetSalahOrder(prayer: SalahPrayer) {
        val orderKey = BuiltInAfterSalah.orderKey(prayer)
        preferences.update { settings ->
            settings.copy(
                dhikrOrderMap = settings.dhikrOrderMap - orderKey,
            )
        }
        DhikrReminderWidgetProvider.updateAll(appContext)
        val lang = preferences.current().selectedLanguage
        _statusMessage.value = DhikrTranslations.ui("default_order_restored", lang, "Default order restored")
    }

    fun setBookmarkedWidgetDhikrs(dhikrIds: List<String>) {
        val cleanIds = dhikrIds.distinct()
        viewModelScope.launch {
            repository.setBookmarks(cleanIds)
            CustomDuaWidgetProvider.syncAllInstancesFromBookmarks(appContext, forceClearCustom = true)
            val lang = preferences.current().selectedLanguage
            _statusMessage.value = if (cleanIds.isEmpty()) {
                DhikrTranslations.ui("msg_cleared_bookmarks_widget", lang, "Cleared bookmarked widget duas")
            } else {
                DhikrTranslations.uiFormat("msg_saved_bookmarks_widget_fmt", lang, "Saved {0} bookmarked duas to widget", cleanIds.size)
            }
        }
    }

    fun setWidgetRotationHours(hours: Int) {
        preferences.update { it.copy(widgetRotationHours = hours.coerceAtLeast(0)) }
        CustomDuaWidgetProvider.syncAllInstancesFromBookmarks(appContext)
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

    // ── Animated Interactive Guided Tour ─────────────────────────────────────

    fun maybeAutoStartGuidedTour(installedVersion: String = preferences.currentAppVersionKey()) {
        if (autoTourEvaluatedThisSession || openedFromExternalIntent) return
        autoTourEvaluatedThisSession = true
        if (_guidedTourState.value.isActive) return
        if (!preferences.shouldAutoShowGuidedTour(installedVersion)) return
        preTourBackStack = listOf(AppRoute.Home)
        _guidedTourState.value = GuidedTourState(
            isActive = true,
            sectionIndex = 0,
            isManualReplay = false,
            runToken = _guidedTourState.value.runToken + 1,
        )
        navigateToTourSection(0)
    }

    fun replayGuidedTour() {
        // Never resets or clears guidedTourCompletedVersion automatic tracking
        preTourBackStack = _backStack.value.ifEmpty { listOf(AppRoute.Home) }
        _guidedTourState.value = GuidedTourState(
            isActive = true,
            sectionIndex = 0,
            isManualReplay = true,
            runToken = _guidedTourState.value.runToken + 1,
        )
        navigateToTourSection(0)
    }

    fun nextTourStep() {
        val current = _guidedTourState.value
        if (!current.isActive) return
        audioPlayer.stop()
        val nextIdx = current.sectionIndex + 1
        if (nextIdx >= current.totalSections) {
            finishGuidedTour()
        } else {
            _guidedTourState.value = current.copy(
                sectionIndex = nextIdx,
                runToken = current.runToken + 1,
            )
            navigateToTourSection(nextIdx)
        }
    }

    fun previousTourStep() {
        val current = _guidedTourState.value
        if (!current.isActive) return
        if (current.sectionIndex <= 0) return
        audioPlayer.stop()
        val prevIdx = current.sectionIndex - 1
        _guidedTourState.value = current.copy(
            sectionIndex = prevIdx,
            runToken = current.runToken + 1,
        )
        navigateToTourSection(prevIdx)
    }

    /**
     * Allows a section choreography (e.g. Manage Adhkar brief Home -> Settings -> ManageDhikr
     * transition) to step through real app screens while the overlay stays active.
     */
    fun navigateTourSubRoute(route: AppRoute) {
        if (!_guidedTourState.value.isActive) return
        _backStack.value = when (route) {
            AppRoute.Home -> listOf(AppRoute.Home)
            AppRoute.Settings -> listOf(AppRoute.Home, AppRoute.Settings)
            is AppRoute.ManageDhikr -> listOf(AppRoute.Home, AppRoute.Settings, route)
            AppRoute.MoreAdhkar -> listOf(AppRoute.Home, AppRoute.MoreAdhkar)
            is AppRoute.AdhkarSearchResults -> listOf(AppRoute.Home, AppRoute.MoreAdhkar, route)
            else -> listOf(AppRoute.Home, route)
        }
    }

    /**
     * Closes/exits the tour before finishing without marking the current version completed,
     * so it remains eligible on the next launch.
     */
    fun skipGuidedTour() {
        audioPlayer.stop()
        _guidedTourState.value = GuidedTourState(
            isActive = false,
            sectionIndex = 0,
            isManualReplay = false,
            runToken = _guidedTourState.value.runToken + 1,
        )
        _backStack.value = preTourBackStack.ifEmpty { listOf(AppRoute.Home) }
    }

    /**
     * Completes the tour when Finish is pressed on the final section, records the version
     * as completed (when launched automatically or if not yet recorded), and returns Home.
     */
    fun finishGuidedTour(installedVersion: String = preferences.currentAppVersionKey()) {
        val wasManual = _guidedTourState.value.isManualReplay
        audioPlayer.stop()
        _guidedTourState.value = GuidedTourState(
            isActive = false,
            sectionIndex = 0,
            isManualReplay = false,
            runToken = _guidedTourState.value.runToken + 1,
        )
        _backStack.value = listOf(AppRoute.Home)
        if (!wasManual) {
            preferences.markGuidedTourCompleted(installedVersion)
        }
    }

    private fun navigateToTourSection(index: Int) {
        val section = _guidedTourState.value.sections.getOrNull(index) ?: return
        val route = section.entryRoute
        _backStack.value = if (route == AppRoute.Home) {
            listOf(AppRoute.Home)
        } else {
            listOf(AppRoute.Home, route)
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
