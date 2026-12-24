package com.example.ui.navigation

import com.example.data.model.DhikrCategory

sealed interface AppRoute {
    data object Home : AppRoute
    data class Reader(
        val category: DhikrCategory,
        val initialDhikrId: String? = null,
        val folderId: Long? = null,
        val bookmarksOnly: Boolean = false,
        val hisnulCategoryId: String? = null,
    ) : AppRoute
    data object MoreAdhkar : AppRoute
    data class AdhkarSearchResults(val query: String) : AppRoute
    data object StreakHistory : AppRoute
    data object Achievements : AppRoute
    data object SalahAchievements : AppRoute
    data object Bookmarks : AppRoute
    data object Collections : AppRoute
    data class FolderDetail(val folderId: Long) : AppRoute
    data class ManageDhikr(val initialCategory: DhikrCategory = DhikrCategory.MORNING) : AppRoute
    data object Settings : AppRoute
    data object LanguageSettings : AppRoute
    data object ThemeSettings : AppRoute
    data object CustomTheme : AppRoute
    data class DuaPictureStudio(val dhikrId: String) : AppRoute
    data object Legal : AppRoute
    data object AppLicense : AppRoute
    data object About : AppRoute
}
