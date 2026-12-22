package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.BuiltInHisnul
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.FolderHierarchy
import com.example.data.model.HisnulCategory
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.FolderPickerCategoryFilter
import com.example.ui.screens.categoryLabelForDhikr
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NestedFoldersAndMultiFolderTest {

    private fun folder(id: Long, name: String, parentId: Long? = null) = CustomFolder(
        id = id,
        name = name,
        description = "",
        iconKey = "star",
        colorIndex = 0,
        createdAt = id,
        parentFolderId = parentId,
    )

    @Test
    fun `folder hierarchy supports nesting breadcrumbs flattening and cycle guards`() {
        val folders = listOf(
            folder(1, "Travel"),
            folder(2, "Airport", parentId = 1),
            folder(3, "Boarding", parentId = 2),
            folder(4, "Family"),
        )

        assertEquals(listOf(1L, 4L), FolderHierarchy.childFoldersOf(null, folders).map { it.id })
        assertEquals(listOf(2L), FolderHierarchy.childFoldersOf(1L, folders).map { it.id })
        assertEquals(listOf(3L), FolderHierarchy.childFoldersOf(2L, folders).map { it.id })
        assertEquals(listOf("Travel", "Airport", "Boarding"), FolderHierarchy.breadcrumb(3L, folders).map { it.name })
        assertEquals("Travel / Airport / Boarding", FolderHierarchy.pathLabel(3L, folders))

        val flat = FolderHierarchy.flattenTree(folders)
        assertEquals(listOf(1L, 2L, 3L, 4L), flat.map { it.folder.id })
        assertEquals(listOf(0, 1, 2, 0), flat.map { it.depth })

        // Cycle prevention
        assertTrue(FolderHierarchy.wouldCreateCycle(1L, 1L, folders))
        assertTrue(FolderHierarchy.wouldCreateCycle(1L, 2L, folders))
        assertTrue(FolderHierarchy.wouldCreateCycle(1L, 3L, folders))
        assertFalse(FolderHierarchy.wouldCreateCycle(1L, 4L, folders))
        assertFalse(FolderHierarchy.wouldCreateCycle(3L, 1L, folders))

        // Excluding subtree removes folder and its descendants
        val validParentsForTravel = FolderHierarchy.flattenTree(folders, excludeSubtreeOfId = 1L)
        assertEquals(listOf(4L), validParentsForTravel.map { it.folder.id })

        // Deleting a middle node re-parents its child up to its parent
        val parentMap = mapOf(2L to 1L, 3L to 2L)
        val afterDeleteAirport = FolderHierarchy.reParentMapOnDelete(2L, parentMap)
        assertEquals(mapOf(3L to 1L), afterDeleteAirport)

        // Deleting a root promotes its child to root while preserving grandchild link
        val afterDeleteTravel = FolderHierarchy.reParentMapOnDelete(1L, parentMap)
        assertEquals(mapOf(3L to 2L), afterDeleteTravel)
    }

    @Test
    fun `any built in or custom dhikr can belong to multiple folders with legacy fallback`() {
        val folders = listOf(
            folder(1, "Morning Extras"),
            folder(2, "Travel", parentId = 1),
            folder(3, "Favorites"),
        )
        val customLegacy = DhikrItem(
            id = "custom_10",
            category = DhikrCategory.CUSTOM,
            title = "Legacy Folder Dua",
            arabic = "الله أكبر",
            transliteration = "",
            translation = "",
            benefits = "",
            reference = "",
            targetCount = 1,
            isCustom = true,
            folderId = 1L,
        )
        val customUnfiled = DhikrItem(
            id = "custom_11",
            category = DhikrCategory.CUSTOM,
            title = "Unfiled Dua",
            arabic = "سبحان الله",
            transliteration = "",
            translation = "",
            benefits = "",
            reference = "",
            targetCount = 1,
            isCustom = true,
            folderId = null,
        )
        val builtInId = BuiltInDhikrs.all.first().id

        val settings = AppSettings(
            folderParentMap = mapOf(2L to 1L),
            folderDhikrIdsMap = mapOf(
                "1" to listOf(builtInId),
                "2" to listOf(builtInId, "custom_10"),
                "3" to listOf(builtInId),
            ),
        )
        val state = MainUiState(
            settings = settings,
            folders = folders,
            customDhikrs = listOf(customLegacy, customUnfiled),
        )

        // Built-in appears in all 3 folders
        assertEquals(setOf(1L, 2L, 3L), state.folderIdsForDhikrId(builtInId))
        // Legacy custom dhikr appears in its legacy folder (1) AND explicit folder (2)
        assertEquals(setOf(1L, 2L), state.folderIdsForDhikr(customLegacy))
        // Unfiled list excludes custom_10 and includes custom_11
        assertEquals(listOf("custom_11"), state.unfiledCustomDhikrs().map { it.id })

        // Reader for folder 1 resolves both built-in and legacy custom dhikr
        val folder1ReaderIds = state.itemsForReader(AppRoute.Reader(category = DhikrCategory.CUSTOM, folderId = 1L)).map { it.id }
        assertEquals(listOf(builtInId, "custom_10"), folder1ReaderIds)

        // Reader for subfolder 2 resolves both built-in and custom_10
        val folder2ReaderIds = state.itemsForReader(AppRoute.Reader(category = DhikrCategory.CUSTOM, folderId = 2L)).map { it.id }
        assertEquals(listOf(builtInId, "custom_10"), folder2ReaderIds)
    }

    @Test
    fun `preferences persist folderParentMap and folderDhikrIdsMap across reads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferences(context)
        val builtInId = BuiltInDhikrs.all.first().id

        prefs.update {
            it.copy(
                folderParentMap = mapOf(2L to 1L, 3L to 2L),
                folderDhikrIdsMap = mapOf(
                    "1" to listOf(builtInId, "custom_5"),
                    "2" to listOf(builtInId),
                ),
            )
        }

        val reloaded = prefs.current()
        assertEquals(mapOf(2L to 1L, 3L to 2L), reloaded.folderParentMap)
        assertEquals(
            mapOf(
                "1" to listOf(builtInId, "custom_5"),
                "2" to listOf(builtInId),
            ),
            reloaded.folderDhikrIdsMap,
        )
    }

    @Test
    fun `folder picker category filters cover every app category exclusively`() {
        val filters = FolderPickerCategoryFilter.allFilters
        val nonSalahHisnul = HisnulCategory.entries.filter { it != HisnulCategory.SALAH_DUAS }
        assertEquals(1 + 4 + nonSalahHisnul.size + 1, filters.size)

        assertTrue(filters.contains(FolderPickerCategoryFilter.All))
        assertTrue(filters.contains(FolderPickerCategoryFilter.Daily(DhikrCategory.MORNING)))
        assertTrue(filters.contains(FolderPickerCategoryFilter.Daily(DhikrCategory.EVENING)))
        assertTrue(filters.contains(FolderPickerCategoryFilter.Daily(DhikrCategory.BEDTIME)))
        assertTrue(filters.contains(FolderPickerCategoryFilter.Daily(DhikrCategory.AFTER_SALAH)))
        assertTrue(filters.contains(FolderPickerCategoryFilter.CustomOnly))
        nonSalahHisnul.forEach { hisnul ->
            assertTrue(
                "Missing filter for $hisnul",
                filters.contains(FolderPickerCategoryFilter.Hisnul(hisnul)),
            )
        }
        assertFalse(filters.contains(FolderPickerCategoryFilter.Hisnul(HisnulCategory.SALAH_DUAS)))

        val specificFilters = filters.filter { it != FolderPickerCategoryFilter.All }
        BuiltInDhikrs.all.forEach { item ->
            assertTrue(FolderPickerCategoryFilter.All.matches(item))
            val matching = specificFilters.filter { it.matches(item) }
            assertEquals(
                "Expected ${item.id} to match exactly 1 specific filter, got $matching",
                1,
                matching.size,
            )
        }

        val customItem = DhikrItem(
            id = "custom_test_99",
            category = DhikrCategory.CUSTOM,
            title = "My Dua",
            arabic = "الحمد لله",
            transliteration = "",
            translation = "",
            benefits = "",
            reference = "",
            targetCount = 1,
            isCustom = true,
        )
        assertEquals(
            listOf(FolderPickerCategoryFilter.CustomOnly),
            specificFilters.filter { it.matches(customItem) },
        )

        val travelItem = BuiltInHisnul.byCategory(HisnulCategory.TRAVEL).first()
        assertEquals(
            HisnulCategory.TRAVEL.defaultTitle,
            categoryLabelForDhikr(travelItem, AppLanguage.ENGLISH),
        )
        assertEquals(
            "Custom",
            categoryLabelForDhikr(customItem, AppLanguage.ENGLISH),
        )
    }
}
