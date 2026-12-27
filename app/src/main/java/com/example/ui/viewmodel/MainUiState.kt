package com.example.ui.viewmodel

import com.example.data.TimeSchedule
import com.example.data.local.ProgressEntity
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.DhikrPeriod
import com.example.data.model.FolderHierarchy
import com.example.data.model.SalahPrayer
import com.example.data.model.SalahStreakDay
import com.example.data.model.SalahStreakStats
import com.example.data.model.StreakDay
import com.example.data.model.StreakStats
import com.example.ui.navigation.AppRoute

data class MainUiState(
    val currentPeriod: DhikrPeriod = TimeSchedule.currentPeriod(),
    val todayDateKey: String = TimeSchedule.todayDateKey(),
    val bedtimeDateKey: String = todayDateKey,
    val currentSalahPrayer: SalahPrayer = SalahPrayer.forCurrentTime(),
    val settings: AppSettings = AppSettings(),
    val progressByDhikrId: Map<String, ProgressEntity> = emptyMap(),
    val bookmarkIds: Set<String> = emptySet(),
    val folders: List<CustomFolder> = emptyList(),
    val customDhikrs: List<DhikrItem> = emptyList(),
    val streakRecords: Map<String, StreakDay> = emptyMap(),
    val streakStats: StreakStats = StreakStats(),
    val salahStreakRecords: Map<String, SalahStreakDay> = emptyMap(),
    val salahStreakStats: SalahStreakStats = SalahStreakStats(),
    val totalCompletedDhikrs: Int = 0,
    val totalCompletedSalahDhikrs: Int = 0,
    val sessionCompletedBanner: DhikrCategory? = null,
    val salahCompletedBanner: SalahPrayer? = null,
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

    fun allManageableItemsForSalah(prayer: SalahPrayer): List<DhikrItem> {
        val base = BuiltInAfterSalah.itemsFor(prayer, BuiltInAfterSalah.items)
        val ordered = settings.orderedItems(BuiltInAfterSalah.orderKey(prayer), base)
        return ordered.map { applyUserTargetCount(it).copy(isBookmarked = bookmarkIds.contains(it.id)) }
    }

    fun activeItemsFor(category: DhikrCategory): List<DhikrItem> {
        return allManageableItemsFor(category).filter { !settings.disabledDhikrIds.contains(it.id) }
    }

    fun completedCountFor(category: DhikrCategory): Int {
        val items = activeItemsFor(category)
        return items.count { progressByDhikrId[it.id]?.completed == true }
    }

    fun totalCountFor(category: DhikrCategory): Int = activeItemsFor(category).size

    fun currentCountFor(item: DhikrItem, progressKey: String = item.id): Int =
        progressByDhikrId[progressKey]?.currentCount ?: 0

    fun isCompleted(item: DhikrItem, progressKey: String = item.id): Boolean =
        progressByDhikrId[progressKey]?.completed == true

    fun bookmarkedDhikrs(): List<DhikrItem> {
        val builtIn = BuiltInDhikrs.all
            .filter { bookmarkIds.contains(it.id) }
            .map { applyUserTargetCount(it).copy(isBookmarked = true) }
        val custom = customDhikrs
            .filter { bookmarkIds.contains(it.id) }
            .map { it.copy(isBookmarked = true) }
        return builtIn + custom
    }

    fun rootFolders(): List<CustomFolder> = FolderHierarchy.childFoldersOf(null, folders)

    fun childFoldersOf(parentFolderId: Long?): List<CustomFolder> =
        FolderHierarchy.childFoldersOf(parentFolderId, folders)

    fun folderIdsForDhikr(item: DhikrItem): Set<Long> {
        val validIds = folders.map { it.id }.toSet()
        return FolderHierarchy.effectiveFolderIdsForDhikr(
            dhikrId = item.id,
            legacyFolderId = if (item.isCustom) item.folderId else null,
            validFolderIds = validIds,
            folderDhikrIdsMap = settings.folderDhikrIdsMap,
        )
    }

    fun folderIdsForDhikrId(dhikrId: String): Set<Long> {
        val legacyFolderId = customDhikrs.firstOrNull { it.id == dhikrId }?.folderId
        val validIds = folders.map { it.id }.toSet()
        return FolderHierarchy.effectiveFolderIdsForDhikr(
            dhikrId = dhikrId,
            legacyFolderId = legacyFolderId,
            validFolderIds = validIds,
            folderDhikrIdsMap = settings.folderDhikrIdsMap,
        )
    }

    fun itemsInFolder(folderId: Long): List<DhikrItem> {
        val ids = FolderHierarchy.effectiveDhikrIdsForFolder(
            folderId = folderId,
            customDhikrs = customDhikrs,
            folderDhikrIdsMap = settings.folderDhikrIdsMap,
        )
        if (ids.isEmpty()) return emptyList()
        val customById = customDhikrs.associateBy { it.id }
        val resolved = ids.mapNotNull { id ->
            val found = customById[id] ?: BuiltInDhikrs.byId(id)
            found?.let { applyUserTargetCount(it).copy(isBookmarked = bookmarkIds.contains(it.id)) }
        }
        return settings.orderedItems(FolderHierarchy.orderKeyForFolder(folderId), resolved)
    }

    fun unfiledCustomDhikrs(): List<DhikrItem> =
        customDhikrs.filter { folderIdsForDhikr(it).isEmpty() }

    fun allAddableDhikrs(): List<DhikrItem> {
        val customs = customDhikrs.map { it.copy(isBookmarked = bookmarkIds.contains(it.id)) }
        val builtIns = BuiltInDhikrs.all.map { applyUserTargetCount(it).copy(isBookmarked = bookmarkIds.contains(it.id)) }
        return customs + builtIns
    }

    fun itemsForReader(route: AppRoute.Reader): List<DhikrItem> {
        val raw = when {
            route.hisnulCategoryId != null -> BuiltInDhikrs.byHisnulCategory(route.hisnulCategoryId)
            route.bookmarksOnly -> bookmarkedDhikrs()
            route.folderId != null -> itemsInFolder(route.folderId)
            route.category == DhikrCategory.CUSTOM -> settings.orderedItems(
                DhikrCategory.CUSTOM.id,
                customDhikrs,
            )
            else -> activeItemsFor(route.category)
        }
        return raw.map { it.copy(isBookmarked = bookmarkIds.contains(it.id)) }
    }
}
