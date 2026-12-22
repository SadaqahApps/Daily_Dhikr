package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.FolderHierarchy
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.FolderIconHelper
import com.example.ui.components.GlassCard
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

@Composable
fun FolderDetailScreen(
    folderId: Long,
    state: MainUiState,
    onBack: () -> Unit,
    onOpenFolder: (Long) -> Unit = {},
    onOpenCollectionsRoot: () -> Unit = onBack,
    onOpenReader: (AppRoute.Reader) -> Unit,
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit = { _, _, _, _, _ -> },
    onUpdateFolder: (CustomFolder) -> Unit = {},
    onDeleteFolder: (Long) -> Unit = {},
    onToggleDhikrInFolder: (folderId: Long, dhikrId: String) -> Unit = { _, _ -> },
    onSetDhikrFolders: (dhikrId: String, folderIds: Set<Long>) -> Unit = { _, _ -> },
    onSaveCustomDhikr: (
        existingId: Long?,
        folderIds: Set<Long>,
        title: String,
        arabic: String,
        transliteration: String,
        translation: String,
        benefits: String,
        reference: String,
        targetCount: Int,
        assignedCategory: DhikrCategory?,
        includeInStreak: Boolean,
    ) -> Unit,
    onDeleteCustomDhikr: (Long) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleDhikrStreakIncluded: (DhikrItem) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    val folder = state.folders.firstOrNull { it.id == folderId }
    val breadcrumbs = remember(state.folders, folderId) {
        FolderHierarchy.breadcrumb(folderId, state.folders)
    }
    val subfolders = remember(state.folders, folderId) {
        state.childFoldersOf(folderId)
    }
    val folderItems = remember(
        state.customDhikrs,
        state.bookmarkIds,
        state.settings.folderDhikrIdsMap,
        state.settings.dhikrOrderMap,
        state.settings.morningTahlilTargetCount,
        folderId,
    ) {
        state.itemsInFolder(folderId)
    }
    val folderMemberIds = remember(folderItems) { folderItems.map { it.id }.toSet() }
    val allAddableDhikrs = remember(
        state.customDhikrs,
        state.bookmarkIds,
        state.settings.morningTahlilTargetCount,
    ) {
        state.allAddableDhikrs()
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<DhikrItem?>(null) }
    var showFolderEditor by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<CustomFolder?>(null) }
    var folderPendingDelete by remember { mutableStateOf<CustomFolder?>(null) }
    var showAddExistingDialog by remember { mutableStateOf(false) }
    var folderAssignItem by remember { mutableStateOf<DhikrItem?>(null) }

    val color = FolderIconHelper.colorFor(folder?.colorIndex ?: 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("folder_detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.24f))
                        .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FolderIconHelper.iconFor(folder?.iconKey ?: "folder"),
                        contentDescription = null,
                        tint = color,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = folder?.name ?: DhikrTranslations.ui("collections_title", lang, "Collection"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.primaryText,
                        minFontSize = 12.sp,
                    )
                    val summary = folder?.let { formatFolderCountSummary(it, lang) }
                        ?: DhikrTranslations.uiFormat("items_count_fmt", lang, "{0} items", folderItems.size)
                    AutoSizeText(
                        text = summary + if (!folder?.description.isNullOrBlank()) " · ${folder?.description}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        minFontSize = 8.sp,
                    )
                }
                if (folder != null) {
                    IconButton(
                        onClick = { editingFolder = folder; showFolderEditor = true },
                        modifier = Modifier.testTag("folder_edit_current_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit folder",
                            tint = palette.secondaryText,
                        )
                    }
                }
            }
        }

        // Breadcrumb trail for nested folders
        if (breadcrumbs.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("folder_breadcrumb_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui("collections_title", lang, "Collections"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenCollectionsRoot)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                    breadcrumbs.forEachIndexed { idx, crumb ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.mutedText,
                            modifier = Modifier.size(16.dp),
                        )
                        val isCurrent = idx == breadcrumbs.lastIndex
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isCurrent) palette.primaryText else palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (!isCurrent) {
                                        Modifier.clickable { onOpenFolder(crumb.id) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Primary actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showAddExistingDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("folder_add_existing_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = color,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("add_existing_btn", lang, "Add Dhikrs"),
                            color = palette.onAccent,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    OutlinedButton(
                        onClick = { editingItem = null; showEditor = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("folder_add_dhikr_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.accent),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("new_custom_short", lang, "New Custom"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { editingFolder = null; showFolderEditor = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("folder_new_subfolder_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("new_subfolder", lang, "New Subfolder"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                    if (folderItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onOpenReader(
                                    AppRoute.Reader(
                                        category = DhikrCategory.CUSTOM,
                                        folderId = folderId,
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("folder_recite_all_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.accent),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primaryText)
                            Spacer(Modifier.width(4.dp))
                            AutoSizeText(
                                text = DhikrTranslations.ui("recite_all", lang, "Recite All"),
                                color = palette.primaryText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            )
                        }
                    }
                }
            }
        }

        // Subfolders section
        if (subfolders.isNotEmpty()) {
            item {
                AutoSizeText(
                    text = DhikrTranslations.uiFormat("subfolders_header_fmt", lang, "Subfolders ({0})", subfolders.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 12.sp,
                )
            }
            items(subfolders, key = { "subfolder_${it.id}" }) { sub ->
                val subColor = FolderIconHelper.colorFor(sub.colorIndex)
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subfolder_card_${sub.id}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { onOpenFolder(sub.id) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(subColor.copy(alpha = 0.24f))
                                .border(1.dp, subColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = FolderIconHelper.iconFor(sub.iconKey),
                                contentDescription = null,
                                tint = subColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = sub.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                minFontSize = 11.sp,
                            )
                            val countText = formatFolderCountSummary(sub, lang)
                            AutoSizeText(
                                text = if (sub.description.isNotBlank()) "$countText · ${sub.description}" else countText,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                minFontSize = 8.5.sp,
                            )
                        }
                        IconButton(onClick = { editingFolder = sub; showFolderEditor = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit subfolder", tint = palette.secondaryText)
                        }
                        IconButton(
                            onClick = {
                                if (sub.subfolderCount > 0 || sub.itemCount > 0) {
                                    folderPendingDelete = sub
                                } else {
                                    onDeleteFolder(sub.id)
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete subfolder", tint = palette.mutedText)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.mutedText)
                    }
                }
            }
        }

        // Dhikrs header
        if (subfolders.isNotEmpty() || folderItems.isNotEmpty()) {
            item {
                AutoSizeText(
                    text = DhikrTranslations.uiFormat("dhikrs_in_folder_fmt", lang, "Dhikrs ({0})", folderItems.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 12.sp,
                )
            }
        }

        if (folderItems.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui(
                            "folder_empty_body_v2",
                            lang,
                            "This folder has no dhikrs yet. Tap \"Add Dhikrs\" to pick from any category, \"New Custom\" to write your own, or \"New Subfolder\" to nest folders.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                    )
                }
            }
        } else {
            items(folderItems, key = { it.id }) { item ->
                val assignedCat = if (item.isCustom) {
                    state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                        DhikrCategory.entries.firstOrNull { it.id == catId }
                    }
                } else null
                val sourceBadge = if (!item.isCustom) {
                    categoryLabelForDhikr(item, lang)
                } else null
                val folderCount = state.folderIdsForDhikr(item).size

                CustomDhikrSummaryCard(
                    item = item,
                    inStreak = state.settings.isDhikrIncludedInStreak(item),
                    assignedPeriodLabel = assignedCat?.let { DhikrTranslations.ui("cat_${it.id}", lang, it.shortTitle) },
                    sourceBadgeLabel = sourceBadge,
                    folderCount = folderCount,
                    onClick = {
                        onOpenReader(
                            AppRoute.Reader(
                                category = if (item.isCustom) DhikrCategory.CUSTOM else item.category,
                                initialDhikrId = item.id,
                                folderId = folderId,
                            )
                        )
                    },
                    onToggleBookmark = { onToggleBookmark(item.id) },
                    onToggleStreak = if (assignedCat != null) ({ onToggleDhikrStreakIncluded(item) }) else null,
                    onManageFolders = { folderAssignItem = item },
                    onRemoveFromFolder = { onToggleDhikrInFolder(folderId, item.id) },
                    onEdit = if (item.isCustom) ({ editingItem = item; showEditor = true }) else null,
                    onDelete = if (item.isCustom) ({
                        val rawId = item.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                        if (rawId != null) onDeleteCustomDhikr(rawId)
                    }) else null,
                    lang = lang,
                )
            }
        }
    }

    if (showFolderEditor) {
        FolderEditorDialog(
            initial = editingFolder,
            allFolders = state.folders,
            defaultParentFolderId = folderId,
            lang = lang,
            onDismiss = { showFolderEditor = false; editingFolder = null },
            onSave = { name, desc, iconKey, colorIdx, parentId ->
                val existing = editingFolder
                if (existing == null) {
                    onCreateFolder(name, desc, iconKey, colorIdx, parentId)
                } else {
                    onUpdateFolder(
                        existing.copy(
                            name = name,
                            description = desc,
                            iconKey = iconKey,
                            colorIndex = colorIdx,
                            parentFolderId = parentId,
                        )
                    )
                }
                showFolderEditor = false
                editingFolder = null
            },
        )
    }

    folderPendingDelete?.let { pending ->
        DeleteFolderConfirmDialog(
            folder = pending,
            lang = lang,
            onDismiss = { folderPendingDelete = null },
            onConfirm = {
                onDeleteFolder(pending.id)
                folderPendingDelete = null
            },
        )
    }

    if (showAddExistingDialog) {
        AddDhikrToFolderDialog(
            folderName = folder?.name ?: DhikrTranslations.ui("collections_title", lang, "Collection"),
            allDhikrs = allAddableDhikrs,
            initialMemberIds = folderMemberIds,
            lang = lang,
            onDismiss = { showAddExistingDialog = false },
            onToggleMember = { dhikrId -> onToggleDhikrInFolder(folderId, dhikrId) },
        )
    }

    folderAssignItem?.let { item ->
        AssignFoldersDialog(
            dhikrTitle = DhikrTranslations.titleFor(item.id, lang, item.title),
            folders = state.folders,
            initialSelectedIds = state.folderIdsForDhikr(item),
            lang = lang,
            onCreateFolder = onCreateFolder,
            onDismiss = { folderAssignItem = null },
            onSave = { nextIds ->
                onSetDhikrFolders(item.id, nextIds)
                folderAssignItem = null
            },
        )
    }

    if (showEditor) {
        val currentEdit = editingItem
        val initCat = currentEdit?.let { item ->
            state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                DhikrCategory.entries.firstOrNull { it.id == catId }
            }
        }
        val initStreak = currentEdit?.let { state.settings.isDhikrIncludedInStreak(it) } ?: false
        val initFolders = currentEdit?.let { state.folderIdsForDhikr(it) } ?: setOf(folderId)
        CustomDhikrEditorDialog(
            folders = state.folders,
            defaultFolderId = folderId,
            initialFolderIds = initFolders,
            initial = currentEdit,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            lang = lang,
            onDismiss = { showEditor = false },
            onSave = { selectedFolderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = currentEdit?.id?.removePrefix(DhikrRepository.CUSTOM_PREFIX)?.toLongOrNull()
                onSaveCustomDhikr(rawId, selectedFolderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                showEditor = false
            },
        )
    }
}
