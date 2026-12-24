package com.example.data.repository

import com.example.data.TimeSchedule
import com.example.data.local.AppPreferences
import com.example.data.local.BookmarkEntity
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.CustomFolderEntity
import com.example.data.local.DhikrDao
import com.example.data.local.ProgressEntity
import com.example.data.local.StreakRecordEntity
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.SalahPrayer
import com.example.data.model.SalahStreakDay
import com.example.data.model.SalahStreakStats
import com.example.data.model.StreakDay
import com.example.data.model.StreakStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class DhikrRepository(
    private val dao: DhikrDao,
    val preferences: AppPreferences,
) {
    val settings: StateFlow<AppSettings> = preferences.settings

    val bookmarkIds: Flow<Set<String>> = dao.observeBookmarks()
        .map { list -> list.map { it.dhikrId }.toSet() }

    val folders: Flow<List<CustomFolder>> = dao.observeFolders()
        .map { list ->
            list.map {
                CustomFolder(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    iconKey = it.iconKey,
                    colorIndex = it.colorIndex,
                    createdAt = it.createdAt,
                )
            }
        }

    val customDhikrs: Flow<List<DhikrItem>> = dao.observeCustomDhikrs()
        .map { list -> list.map { it.toDomain() } }

    fun observeProgressForDate(dateKey: String): Flow<Map<String, ProgressEntity>> =
        dao.observeProgressForDate(dateKey)
            .map { list -> list.associateBy { it.dhikrId } }

    val totalCompletedDhikrs: Flow<Int> = dao.observeTotalCompletedDhikrs()

    val streakRecords: Flow<Map<String, StreakDay>> = dao.observeStreakRecords()
        .map { list ->
            list.associate {
                it.dateKey to StreakDay(
                    dateKey = it.dateKey,
                    morningDone = it.morningDone,
                    eveningDone = it.eveningDone,
                    bedtimeDone = it.bedtimeDone,
                )
            }
        }

    val completedAfterSalahProgress: Flow<List<ProgressEntity>> =
        dao.observeCompletedProgressForCategory(DhikrCategory.AFTER_SALAH.id)

    fun buildSalahStreakRecords(
        completedProgress: List<ProgressEntity>,
        disabledIds: Set<String> = emptySet(),
    ): Map<String, SalahStreakDay> {
        if (completedProgress.isEmpty()) return emptyMap()
        val activeBase = BuiltInAfterSalah.items.filterNot { disabledIds.contains(it.id) }
        val itemsByPrayer = SalahPrayer.entries.associateWith { prayer ->
            BuiltInAfterSalah.itemsFor(prayer, activeBase)
        }
        val byDate = completedProgress.groupBy { it.dateKey }
        val result = LinkedHashMap<String, SalahStreakDay>()
        for ((dateKey, rows) in byDate) {
            val doneKeys = rows.mapTo(HashSet()) { it.dhikrId }
            fun prayerDone(prayer: SalahPrayer): Boolean {
                val list = itemsByPrayer.getValue(prayer)
                return list.isNotEmpty() && list.all { doneKeys.contains(BuiltInAfterSalah.progressKey(prayer, it.id)) }
            }
            val day = SalahStreakDay(
                dateKey = dateKey,
                fajrDone = prayerDone(SalahPrayer.FAJR),
                dhuhrDone = prayerDone(SalahPrayer.DHUHR),
                asrDone = prayerDone(SalahPrayer.ASR),
                maghribDone = prayerDone(SalahPrayer.MAGHRIB),
                ishaDone = prayerDone(SalahPrayer.ISHA),
            )
            if (day.anyDone) {
                result[dateKey] = day
            }
        }
        return result
    }

    fun calculateSalahStreakStats(records: Map<String, SalahStreakDay>): SalahStreakStats {
        if (records.isEmpty()) return SalahStreakStats()
        val totalFajr = records.values.count { it.fajrDone }
        val totalDhuhr = records.values.count { it.dhuhrDone }
        val totalAsr = records.values.count { it.asrDone }
        val totalMaghrib = records.values.count { it.maghribDone }
        val totalIsha = records.values.count { it.ishaDone }
        val totalAllFive = records.values.count { it.allFiveDone }

        val cal = Calendar.getInstance()
        val todayKey = TimeSchedule.todayDateKey(cal)
        var currentStreak = 0
        if (records[todayKey]?.anyDone != true) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val key = TimeSchedule.todayDateKey(cal)
            if (records[key]?.anyDone == true) {
                currentStreak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        val activeDatesSorted = records.values
            .filter { it.anyDone }
            .mapNotNull { TimeSchedule.parseDateKey(it.dateKey) }
            .sortedBy { it.timeInMillis }

        var longestStreak = 0
        var run = 0
        var prevMillis: Long? = null
        val dayMs = 24L * 60L * 60L * 1000L
        for (dateCal in activeDatesSorted) {
            val ms = dateCal.timeInMillis
            if (prevMillis == null) {
                run = 1
            } else {
                val diffDays = Math.round((ms - prevMillis).toDouble() / dayMs).toInt()
                run = if (diffDays == 1) run + 1 else if (diffDays == 0) run else 1
            }
            if (run > longestStreak) longestStreak = run
            prevMillis = ms
        }

        return SalahStreakStats(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            totalAllFive = totalAllFive,
            totalFajr = totalFajr,
            totalDhuhr = totalDhuhr,
            totalAsr = totalAsr,
            totalMaghrib = totalMaghrib,
            totalIsha = totalIsha,
        )
    }

    fun calculateStreakStats(records: Map<String, StreakDay>): StreakStats {
        if (records.isEmpty()) return StreakStats()
        val totalMorning = records.values.count { it.morningDone }
        val totalEvening = records.values.count { it.eveningDone }
        val totalBedtime = records.values.count { it.bedtimeDone }
        val totalPerfect = records.values.count { it.allThreeDone }
        val totalSessions = totalMorning + totalEvening + totalBedtime

        // Current streak: consecutive days ending today (or yesterday if today not yet done) with at least one session
        val cal = Calendar.getInstance()
        val todayKey = TimeSchedule.todayDateKey(cal)
        var currentStreak = 0
        if (records[todayKey]?.anyDone != true) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val key = TimeSchedule.todayDateKey(cal)
            if (records[key]?.anyDone == true) {
                currentStreak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        // Longest streak across all recorded dates
        val activeDatesSorted = records.values
            .filter { it.anyDone }
            .mapNotNull { TimeSchedule.parseDateKey(it.dateKey) }
            .sortedBy { it.timeInMillis }

        var longestStreak = 0
        var run = 0
        var prevMillis: Long? = null
        val dayMs = 24L * 60L * 60L * 1000L
        for (dateCal in activeDatesSorted) {
            val ms = dateCal.timeInMillis
            if (prevMillis == null) {
                run = 1
            } else {
                val diffDays = Math.round((ms - prevMillis).toDouble() / dayMs).toInt()
                run = if (diffDays == 1) run + 1 else if (diffDays == 0) run else 1
            }
            if (run > longestStreak) longestStreak = run
            prevMillis = ms
        }

        return StreakStats(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            totalPerfectDays = totalPerfect,
            totalSessionsCompleted = totalSessions,
            totalMorning = totalMorning,
            totalEvening = totalEvening,
            totalBedtime = totalBedtime,
        )
    }

    suspend fun toggleBookmark(dhikrId: String) {
        if (dao.isBookmarked(dhikrId)) {
            dao.deleteBookmark(dhikrId)
        } else {
            dao.insertBookmark(BookmarkEntity(dhikrId = dhikrId))
        }
    }

    suspend fun setBookmarks(dhikrIds: List<String>) {
        val targetSet = dhikrIds.filter { it.isNotBlank() }.distinct().toSet()
        val currentSet = dao.getBookmarkIdsSync().toSet()
        currentSet.filterNot { it in targetSet }.forEach { dao.deleteBookmark(it) }
        targetSet.filterNot { it in currentSet }.forEach { dao.insertBookmark(BookmarkEntity(dhikrId = it)) }
    }

    suspend fun createFolder(
        name: String,
        description: String,
        iconKey: String,
        colorIndex: Int,
    ): Long {
        return dao.insertFolder(
            CustomFolderEntity(
                name = name.trim(),
                description = description.trim(),
                iconKey = iconKey,
                colorIndex = colorIndex,
            )
        )
    }

    suspend fun updateFolder(folder: CustomFolder) {
        dao.updateFolder(
            CustomFolderEntity(
                id = folder.id,
                name = folder.name.trim(),
                description = folder.description.trim(),
                iconKey = folder.iconKey,
                colorIndex = folder.colorIndex,
                createdAt = folder.createdAt,
            )
        )
    }

    suspend fun deleteFolder(folderId: Long) {
        dao.clearFolderFromDhikrs(folderId)
        dao.deleteFolder(folderId)
    }

    suspend fun saveCustomDhikr(
        existingId: Long? = null,
        folderId: Long?,
        title: String,
        arabic: String,
        transliteration: String,
        translation: String,
        benefits: String,
        reference: String,
        targetCount: Int,
    ): Long {
        val safeTarget = targetCount.coerceAtLeast(1)
        val entity = CustomDhikrEntity(
            id = existingId ?: 0L,
            folderId = folderId,
            title = title.trim(),
            arabic = arabic.trim(),
            transliteration = transliteration.trim(),
            translation = translation.trim(),
            benefits = benefits.trim(),
            reference = reference.trim(),
            targetCount = safeTarget,
        )
        return if (existingId == null || existingId == 0L) {
            dao.insertCustomDhikr(entity)
        } else {
            dao.updateCustomDhikr(entity)
            existingId
        }
    }

    suspend fun updateCustomDhikrFolderId(customId: Long, folderId: Long?) {
        dao.updateCustomDhikrFolderId(customId, folderId)
    }

    suspend fun deleteCustomDhikr(customId: Long) {
        val fullId = customDhikrId(customId)
        dao.deleteCustomDhikr(customId)
        dao.deleteBookmark(fullId)
        preferences.update {
            it.copy(
                disabledDhikrIds = it.disabledDhikrIds - fullId,
                customDhikrPeriodMap = it.customDhikrPeriodMap - fullId,
                streakIncludedOverrides = it.streakIncludedOverrides - fullId,
                dhikrOrderMap = it.dhikrOrderMap.mapValues { (_, ids) -> ids - fullId },
                pinnedWidgetDhikrIds = it.pinnedWidgetDhikrIds - fullId,
                folderDhikrIdsMap = it.folderDhikrIdsMap
                    .mapValues { (_, ids) -> ids - fullId }
                    .filterValues { list -> list.isNotEmpty() },
            )
        }
    }

    suspend fun getActiveItemsForCategorySync(category: DhikrCategory): List<DhikrItem> {
        val currentSettings = preferences.current()
        val builtIns = BuiltInDhikrs.byCategory(category)
        val assignedCustoms = if (category == DhikrCategory.MORNING || category == DhikrCategory.EVENING || category == DhikrCategory.BEDTIME) {
            dao.getCustomDhikrsSync()
                .map { it.toDomain() }
                .filter { currentSettings.customDhikrPeriodMap[it.id] == category.id }
                .map { it.copy(category = category) }
        } else {
            emptyList()
        }
        val combined = currentSettings.orderedItems(category.id, builtIns + assignedCustoms)
        return combined.filter { !currentSettings.disabledDhikrIds.contains(it.id) }
    }

    suspend fun updateDhikrProgress(
        dateKey: String,
        item: DhikrItem,
        newCount: Int,
        progressKey: String = item.id,
    ): Boolean {
        val clamped = newCount.coerceIn(0, item.targetCount)
        val isCompleted = clamped >= item.targetCount
        val currentSettings = preferences.current()
        val effectiveCategory = currentSettings.customDhikrPeriodMap[item.id]
            ?.let { catId -> DhikrCategory.entries.firstOrNull { it.id == catId } }
            ?: item.category
        dao.upsertProgress(
            ProgressEntity(
                dateKey = dateKey,
                dhikrId = progressKey,
                categoryId = effectiveCategory.id,
                currentCount = clamped,
                targetCount = item.targetCount,
                completed = isCompleted,
            )
        )

        // Check if all ACTIVE, STREAK-INCLUDED items in the category are now complete.
        if (effectiveCategory.includedInStreak) {
            val categoryItems = getActiveItemsForCategorySync(effectiveCategory)
            val streakItems = categoryItems.filter { currentSettings.isDhikrIncludedInStreak(it) }
            val progressList = dao.getProgressForCategorySync(dateKey, effectiveCategory.id)
                .associateBy { it.dhikrId }
            val allDone = streakItems.isNotEmpty() && streakItems.all { progressList[it.id]?.completed == true }
            if (allDone) {
                markStreakCategoryComplete(dateKey, effectiveCategory)
                return true
            }
        }
        return false
    }

    suspend fun markStreakCategoryComplete(dateKey: String, category: DhikrCategory) {
        if (!category.includedInStreak) return
        val existing = dao.getStreakRecordSync(dateKey) ?: StreakRecordEntity(dateKey = dateKey)
        val updated = when (category) {
            DhikrCategory.MORNING -> existing.copy(morningDone = true)
            DhikrCategory.EVENING -> existing.copy(eveningDone = true)
            DhikrCategory.BEDTIME -> existing.copy(bedtimeDone = true)
            else -> existing
        }
        dao.upsertStreakRecord(updated)
    }

    suspend fun resetCategoryProgress(dateKey: String, category: DhikrCategory) {
        dao.resetCategoryProgress(dateKey, category.id)
    }

    suspend fun resetSalahPrayerProgress(dateKey: String, prayer: com.example.data.model.SalahPrayer) {
        dao.resetProgressForSuffix(dateKey, DhikrCategory.AFTER_SALAH.id, "%__${prayer.id}")
    }

    suspend fun isSalahPrayerCompleteSync(dateKey: String, prayer: SalahPrayer): Boolean {
        val currentSettings = preferences.current()
        val activeBase = BuiltInAfterSalah.items.filterNot { currentSettings.disabledDhikrIds.contains(it.id) }
        val prayerItems = BuiltInAfterSalah.itemsFor(prayer, activeBase)
        if (prayerItems.isEmpty()) return false
        val progressList = dao.getProgressForCategorySync(dateKey, DhikrCategory.AFTER_SALAH.id)
            .associateBy { it.dhikrId }
        return prayerItems.all { progressList[BuiltInAfterSalah.progressKey(prayer, it.id)]?.completed == true }
    }

    suspend fun getDhikrByIdSync(dhikrId: String): DhikrItem? {
        BuiltInDhikrs.byId(dhikrId)?.let { return it }
        if (dhikrId.startsWith(CUSTOM_PREFIX)) {
            val id = dhikrId.removePrefix(CUSTOM_PREFIX).toLongOrNull() ?: return null
            return dao.getCustomDhikrByIdSync(id)?.toDomain()
        }
        return null
    }

    suspend fun getBookmarkedDhikrsSync(): List<DhikrItem> {
        val bookmarkIds = dao.getBookmarkIdsSync()
        if (bookmarkIds.isEmpty()) return emptyList()
        val customMap = dao.getCustomDhikrsSync().associateBy { customDhikrId(it.id) }
        return bookmarkIds.mapNotNull { id ->
            BuiltInDhikrs.byId(id)?.copy(isBookmarked = true)
                ?: customMap[id]?.toDomain(bookmarked = true)
        }
    }

    suspend fun getAllWidgetCandidateDhikrsSync(): List<DhikrItem> {
        val bookmarkSet = dao.getBookmarkIdsSync().toSet()
        val bookmarkedBuiltIns = BuiltInDhikrs.all
            .filter { bookmarkSet.contains(it.id) }
            .map { it.copy(isBookmarked = true) }
        val customs = dao.getCustomDhikrsSync().map {
            it.toDomain(bookmarked = bookmarkSet.contains(customDhikrId(it.id)))
        }
        return (bookmarkedBuiltIns + customs).distinctBy { it.id }
    }

    companion object {
        const val CUSTOM_PREFIX = "custom_"
        fun customDhikrId(id: Long): String = "$CUSTOM_PREFIX$id"
    }
}

fun CustomDhikrEntity.toDomain(bookmarked: Boolean = false): DhikrItem = DhikrItem(
    id = DhikrRepository.customDhikrId(id),
    category = DhikrCategory.CUSTOM,
    title = title,
    arabic = arabic,
    transliteration = transliteration,
    translation = translation,
    benefits = benefits,
    reference = reference,
    targetCount = targetCount.coerceAtLeast(1),
    isCustom = true,
    folderId = folderId,
    isBookmarked = bookmarked,
)
