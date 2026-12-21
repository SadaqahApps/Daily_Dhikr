package com.example.ui.viewmodel

import com.example.data.TimeSchedule
import com.example.data.local.ProgressEntity
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.DhikrPeriod
import com.example.data.model.StreakDay
import com.example.data.model.StreakStats
import com.example.ui.navigation.AppRoute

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
            route.hisnulCategoryId != null -> BuiltInDhikrs.byHisnulCategory(route.hisnulCategoryId)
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
