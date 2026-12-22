package com.example

import com.example.data.model.BuiltInDhikrs
import com.example.ui.screens.FolderPickerCategoryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Verifies that accessing [FolderPickerCategoryFilter.All] before
 * [FolderPickerCategoryFilter.allFilters] (the exact order in AddDhikrToFolderDialog)
 * never populates null entries from JVM static initialization order.
 */
class FolderPickerInitOrderTest {

    @Test
    fun `referencing All before allFilters produces no null entries`() {
        val initial: FolderPickerCategoryFilter = FolderPickerCategoryFilter.All
        assertNotNull(initial)

        val filters = FolderPickerCategoryFilter.allFilters
        filters.forEachIndexed { index, filter ->
            assertNotNull("Filter at index $index must not be null", filter)
        }

        val sample = BuiltInDhikrs.all.first()
        val counts = filters.associateWith { filter ->
            BuiltInDhikrs.all.count { filter.matches(it) }
        }
        assertEquals(BuiltInDhikrs.all.size, counts[initial])
        assertEquals(true, initial.matches(sample))
    }
}
