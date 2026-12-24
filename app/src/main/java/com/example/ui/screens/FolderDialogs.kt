package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInHisnul
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.FolderHierarchy
import com.example.data.model.HisnulCategory
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.FolderIconHelper
import com.example.ui.theme.LocalDhikrPalette

fun categoryLabelForDhikr(item: DhikrItem, lang: AppLanguage): String {
    if (item.isCustom) return DhikrTranslations.ui("custom_badge", lang, "Custom")
    val hisnulCat = BuiltInHisnul.hisnulCategoryForDhikrId(item.id)
    if (hisnulCat != null) return DhikrTranslations.ui(hisnulCat.titleKey, lang, hisnulCat.defaultTitle)
    return DhikrTranslations.ui("cat_${item.category.id}", lang, item.category.shortTitle)
}

sealed interface FolderPickerCategoryFilter {
    val key: String

    data object All : FolderPickerCategoryFilter {
        override val key: String = "all"
    }

    data class Daily(val category: DhikrCategory) : FolderPickerCategoryFilter {
        override val key: String = "daily_${category.id}"
    }

    data class Hisnul(val category: HisnulCategory) : FolderPickerCategoryFilter {
        override val key: String = "hisnul_${category.id}"
    }

    data object CustomOnly : FolderPickerCategoryFilter {
        override val key: String = "custom_only"
    }

    fun matches(item: DhikrItem): Boolean = when (this) {
        All -> true
        is Daily -> !item.isCustom &&
            item.category == category &&
            BuiltInHisnul.hisnulCategoryForDhikrId(item.id) == null
        is Hisnul -> !item.isCustom &&
            BuiltInHisnul.hisnulCategoryForDhikrId(item.id) == category
        CustomOnly -> item.isCustom
    }

    fun label(lang: AppLanguage): String = when (this) {
        All -> DhikrTranslations.ui("filter_all", lang, "All")
        is Daily -> DhikrTranslations.ui("cat_${category.id}", lang, category.shortTitle)
        is Hisnul -> DhikrTranslations.ui(category.titleKey, lang, category.defaultTitle)
        CustomOnly -> DhikrTranslations.ui("cat_custom", lang, "Custom")
    }

    companion object {
        // Lazy avoids JVM interface/object <clinit> cycle when All or CustomOnly is loaded before Companion.
        val allFilters: List<FolderPickerCategoryFilter> by lazy {
            buildList {
                add(All)
                add(Daily(DhikrCategory.MORNING))
                add(Daily(DhikrCategory.EVENING))
                add(Daily(DhikrCategory.BEDTIME))
                add(Daily(DhikrCategory.AFTER_SALAH))
                HisnulCategory.entries
                    .filter { it != HisnulCategory.SALAH_DUAS }
                    .forEach { add(Hisnul(it)) }
                add(CustomOnly)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryFilterDropdown(
    selectedFilter: FolderPickerCategoryFilter,
    filterCounts: Map<FolderPickerCategoryFilter, Int>,
    lang: AppLanguage,
    onSelectFilter: (FolderPickerCategoryFilter) -> Unit,
    modifier: Modifier = Modifier,
    dropdownTestTag: String = "folder_picker_category_dropdown",
    itemTestTagPrefix: String = "folder_picker_cat_",
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        CategoryFilterDropdownTrigger(
            selectedFilter = selectedFilter,
            count = filterCounts[selectedFilter] ?: 0,
            expanded = expanded,
            lang = lang,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(dropdownTestTag),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            FolderPickerCategoryFilter.allFilters.forEach { filter ->
                CategoryFilterDropdownRowItem(
                    filter = filter,
                    count = filterCounts[filter] ?: 0,
                    isSelected = selectedFilter == filter,
                    lang = lang,
                    onClick = {
                        onSelectFilter(filter)
                        expanded = false
                    },
                    modifier = Modifier.testTag("$itemTestTagPrefix${filter.key}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryFilterDropdownTrigger(
    selectedFilter: FolderPickerCategoryFilter,
    count: Int,
    expanded: Boolean,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalDhikrPalette.current.cardBg,
    borderColor: Color? = null,
) {
    val palette = LocalDhikrPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(
            1.dp,
            borderColor ?: if (expanded) palette.accent else palette.cardBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selectedFilter.label(lang)} ($count)",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }
    }
}

@Composable
fun CategoryFilterDropdownRowItem(
    filter: FolderPickerCategoryFilter,
    count: Int,
    isSelected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = filter.label(lang),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isSelected) palette.accent else palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) palette.accent else palette.mutedText,
                )
            }
        },
        onClick = onClick,
        modifier = modifier,
    )
}

fun formatFolderCountSummary(folder: CustomFolder, lang: AppLanguage): String {
    val itemsText = DhikrTranslations.uiFormat("items_count_fmt", lang, "{0} items", folder.itemCount)
    return if (folder.subfolderCount > 0) {
        val subText = if (folder.subfolderCount == 1) {
            DhikrTranslations.uiFormat("subfolder_count_one_fmt", lang, "{0} subfolder", folder.subfolderCount)
        } else {
            DhikrTranslations.uiFormat("subfolder_count_fmt", lang, "{0} subfolders", folder.subfolderCount)
        }
        "$subText · $itemsText"
    } else {
        itemsText
    }
}

@Composable
fun AssignFoldersDialog(
    dhikrTitle: String,
    folders: List<CustomFolder>,
    initialSelectedIds: Set<Long>,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Set<Long>) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    var selectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }
    var showNewFolderEditor by remember { mutableStateOf(false) }
    val flatFolders = remember(folders) { FolderHierarchy.flattenTree(folders) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AutoSizeText(
                    text = DhikrTranslations.ui("assign_folders_title", lang, "Add to Folders"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 14.sp,
                )
                AutoSizeText(
                    text = dhikrTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 1,
                    minFontSize = 9.sp,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showNewFolderEditor = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("assign_folders_new_folder_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("new_folder", lang, "New Folder"),
                        color = palette.primaryText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    )
                }

                if (flatFolders.isEmpty()) {
                    Text(
                        text = DhikrTranslations.ui(
                            "folders_empty",
                            lang,
                            "No folders yet. Tap \"New Folder\" to organize duas.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(flatFolders, key = { it.folder.id }) { entry ->
                            val folder = entry.folder
                            val isSelected = folder.id in selectedIds
                            val color = FolderIconHelper.colorFor(folder.colorIndex)
                            val indent = (entry.depth.coerceAtMost(4) * 16).dp
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) color.copy(alpha = 0.16f) else palette.cardBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) color.copy(alpha = 0.7f) else palette.cardBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = indent)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedIds = if (isSelected) {
                                            selectedIds - folder.id
                                        } else {
                                            selectedIds + folder.id
                                        }
                                    }
                                    .testTag("assign_folder_option_${folder.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(color.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = FolderIconHelper.iconFor(folder.iconKey),
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = palette.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatFolderCountSummary(folder, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedText,
                                            maxLines = 1,
                                        )
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) {
                                                selectedIds + folder.id
                                            } else {
                                                selectedIds - folder.id
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = color,
                                            checkmarkColor = palette.onAccent,
                                            uncheckedColor = palette.secondaryText,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedIds) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.testTag("assign_folders_save_button"),
            ) {
                Text(DhikrTranslations.ui("save_btn", lang, "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
            }
        },
    )

    if (showNewFolderEditor) {
        FolderEditorDialog(
            allFolders = folders,
            lang = lang,
            onDismiss = { showNewFolderEditor = false },
            onSave = { name, desc, iconKey, colorIdx, parentId ->
                onCreateFolder(name, desc, iconKey, colorIdx, parentId)
                showNewFolderEditor = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDhikrToFolderDialog(
    folderName: String,
    allDhikrs: List<DhikrItem>,
    initialMemberIds: Set<String>,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onToggleMember: (dhikrId: String) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<FolderPickerCategoryFilter>(FolderPickerCategoryFilter.All) }

    val filterCounts = remember(allDhikrs) {
        FolderPickerCategoryFilter.allFilters.associateWith { filter ->
            allDhikrs.count { filter.matches(it) }
        }
    }

    val filtered = remember(allDhikrs, query, selectedFilter, lang) {
        val q = query.trim().lowercase()
        allDhikrs.filter { item ->
            if (!selectedFilter.matches(item)) return@filter false
            if (q.isEmpty()) return@filter true
            val title = DhikrTranslations.titleFor(item.id, lang, item.title).lowercase()
            val trans = DhikrTranslations.translationFor(item.id, lang, item.translation).lowercase()
            val localizedRef = DhikrTranslations.referenceFor(item.reference, lang).lowercase()
            title.contains(q) ||
                item.title.lowercase().contains(q) ||
                item.arabic.contains(q) ||
                item.reference.lowercase().contains(q) ||
                localizedRef.contains(q) ||
                trans.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            AddDhikrToFolderTitle(folderName = folderName, lang = lang)
        },
        text = {
            AddDhikrToFolderBody(
                filtered = filtered,
                memberIds = initialMemberIds,
                query = query,
                onQueryChange = { query = it },
                selectedFilter = selectedFilter,
                filterCounts = filterCounts,
                onSelectFilter = { selectedFilter = it },
                onToggleMember = onToggleMember,
                lang = lang,
                enableTestTags = true,
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.testTag("folder_picker_done_button"),
            ) {
                Text(DhikrTranslations.ui("done_btn", lang, "Done"))
            }
        },
    )
}

@Composable
fun AddDhikrToFolderDialogCard(
    folderName: String,
    allDhikrs: List<DhikrItem>,
    memberIds: Set<String>,
    lang: AppLanguage = AppLanguage.ENGLISH,
    highlightItemId: String? = null,
    modifier: Modifier = Modifier,
    confirmButtonModifier: Modifier = Modifier,
    onHighlightCheckboxBounds: ((Rect) -> Unit)? = null,
) {
    val palette = LocalDhikrPalette.current
    val filterCounts = remember(allDhikrs) {
        FolderPickerCategoryFilter.allFilters.associateWith { filter ->
            allDhikrs.count { filter.matches(it) }
        }
    }

    ModalAlertDialogCard(
        modifier = modifier,
        title = { AddDhikrToFolderTitle(folderName = folderName, lang = lang) },
        text = {
            AddDhikrToFolderBody(
                filtered = allDhikrs,
                memberIds = memberIds,
                query = "",
                onQueryChange = {},
                selectedFilter = FolderPickerCategoryFilter.All,
                filterCounts = filterCounts,
                onSelectFilter = {},
                onToggleMember = {},
                lang = lang,
                enableTestTags = false,
                readOnlySearch = true,
                highlightItemId = highlightItemId,
                onHighlightCheckboxBounds = onHighlightCheckboxBounds,
            )
        },
        confirmButton = {
            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = confirmButtonModifier,
            ) {
                Text(DhikrTranslations.ui("done_btn", lang, "Done"))
            }
        },
    )
}

@Composable
private fun AddDhikrToFolderTitle(
    folderName: String,
    lang: AppLanguage,
) {
    val palette = LocalDhikrPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AutoSizeText(
            text = DhikrTranslations.ui("add_existing_dhikr_title", lang, "Add Dhikrs to Folder"),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.primaryText,
            maxLines = 1,
            minFontSize = 14.sp,
        )
        AutoSizeText(
            text = folderName,
            style = MaterialTheme.typography.bodySmall,
            color = palette.accent,
            maxLines = 1,
            minFontSize = 9.sp,
        )
    }
}

@Composable
private fun AddDhikrToFolderBody(
    filtered: List<DhikrItem>,
    memberIds: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: FolderPickerCategoryFilter,
    filterCounts: Map<FolderPickerCategoryFilter, Int>,
    onSelectFilter: (FolderPickerCategoryFilter) -> Unit,
    onToggleMember: (String) -> Unit,
    lang: AppLanguage,
    enableTestTags: Boolean,
    readOnlySearch: Boolean = false,
    highlightItemId: String? = null,
    onHighlightCheckboxBounds: ((Rect) -> Unit)? = null,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Compact search bar
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(16.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = DhikrTranslations.ui("search_dhikrs_hint", lang, "Search..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        readOnly = readOnlySearch,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.primaryText),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (enableTestTags) Modifier.testTag("folder_picker_search_input") else Modifier),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.mutedText,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") },
                    )
                }
            }
        }

        // Category headers dropdown covering every category in the app
        if (enableTestTags) {
            CategoryFilterDropdown(
                selectedFilter = selectedFilter,
                filterCounts = filterCounts,
                lang = lang,
                onSelectFilter = onSelectFilter,
            )
        } else {
            CategoryFilterDropdownTrigger(
                selectedFilter = selectedFilter,
                count = filterCounts[selectedFilter] ?: 0,
                expanded = false,
                lang = lang,
            )
        }

        if (filtered.isEmpty()) {
            Text(
                text = DhikrTranslations.ui("no_matching_dhikrs", lang, "No matching dhikrs found."),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    val isMember = item.id in memberIds
                    val localizedTitle = DhikrTranslations.titleFor(item.id, lang, item.title)
                    val catBadge = categoryLabelForDhikr(item, lang)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMember) palette.accent.copy(alpha = 0.16f) else palette.cardBg,
                        border = BorderStroke(
                            width = if (isMember) 1.5.dp else 1.dp,
                            color = if (isMember) palette.accent.copy(alpha = 0.65f) else palette.cardBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleMember(item.id) }
                            .then(if (enableTestTags) Modifier.testTag("folder_picker_item_${item.id}") else Modifier),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isMember) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$catBadge · ${item.targetCount}×" +
                                        if (item.reference.isNotBlank()) " · ${DhikrTranslations.referenceFor(item.reference, lang)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isMember) palette.accent else palette.subtleChipBg)
                                    .border(
                                        width = 1.dp,
                                        color = if (isMember) palette.accent else palette.cardBorder,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .then(
                                        if (item.id == highlightItemId && onHighlightCheckboxBounds != null) {
                                            Modifier.onGloballyPositioned { coords ->
                                                if (coords.isAttached) onHighlightCheckboxBounds(coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isMember) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Added",
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteFolderConfirmDialog(
    folder: CustomFolder,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            Text(
                text = DhikrTranslations.ui("delete_folder_title", lang, "Delete Folder?"),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText,
            )
        },
        text = {
            Text(
                text = if (folder.subfolderCount > 0) {
                    DhikrTranslations.uiFormat(
                        "delete_folder_nested_msg",
                        lang,
                        "Remove \"{0}\"? Any subfolders will move up one level and your dhikrs will stay safe.",
                        folder.name,
                    )
                } else {
                    DhikrTranslations.uiFormat(
                        "delete_folder_msg",
                        lang,
                        "Remove \"{0}\"? All dhikrs inside will remain saved in the app.",
                        folder.name,
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_delete_folder_button"),
            ) {
                Text(DhikrTranslations.ui("delete_btn", lang, "Delete"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
            }
        },
    )
}
