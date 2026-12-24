package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.FolderIconHelper
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState

@Composable
fun CollectionsScreen(
    state: MainUiState,
    activeTourTarget: GuidedTourTargetId? = null,
    onBack: () -> Unit,
    onOpenFolder: (Long) -> Unit,
    onOpenReader: (AppRoute.Reader) -> Unit,
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit,
    onUpdateFolder: (CustomFolder) -> Unit,
    onDeleteFolder: (Long) -> Unit,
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
    var showFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<CustomFolder?>(null) }
    var folderPendingDelete by remember { mutableStateOf<CustomFolder?>(null) }
    var showDhikrDialog by remember { mutableStateOf(false) }
    var editingDhikr by remember { mutableStateOf<DhikrItem?>(null) }
    var folderAssignItem by remember { mutableStateOf<DhikrItem?>(null) }

    val rootFolders = remember(state.folders) { state.rootFolders() }
    val unfiledDhikrs = remember(state.customDhikrs, state.folders, state.settings.folderDhikrIdsMap) {
        state.unfiledCustomDhikrs()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                        .testTag("collections_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("collections_screen_title", lang, "Custom & Collections"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        minFontSize = 14.sp,
                    )
                    AutoSizeText(
                        text = DhikrTranslations.ui("collections_screen_sub", lang, "Create folders with icons & personal duas"),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        maxLines = 2,
                        minFontSize = 8.5.sp,
                    )
                }
            }
        }

        // Action Buttons Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { editingFolder = null; showFolderDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tourTarget(GuidedTourTargetId.COLLECTIONS_NEW_FOLDER)
                        .testTag("new_folder_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("new_folder", lang, "New Folder"),
                        color = palette.onAccent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                OutlinedButton(
                    onClick = { editingDhikr = null; showDhikrDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tourTarget(GuidedTourTargetId.CUSTOM_DHIKR_ADD)
                        .testTag("new_custom_dhikr_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        if (activeTourTarget == GuidedTourTargetId.CUSTOM_DHIKR_ADD) 2.dp else 1.dp,
                        palette.accent,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("add_dhikr", lang, "Add Dhikr"),
                        color = palette.primaryText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
        }

        // Folders header
        item {
            Spacer(Modifier.height(4.dp))
            AutoSizeText(
                text = DhikrTranslations.uiFormat("folders_header_fmt", lang, "Collection Folders ({0})", rootFolders.size),
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                minFontSize = 12.sp,
            )
        }

        if (rootFolders.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui("folders_empty", lang, "No folders yet. Tap \"New Folder\" to organize duas."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                    )
                }
            }
        } else {
            items(rootFolders, key = { "folder_${it.id}" }) { folder ->
                CollectionFolderCard(
                    folder = folder,
                    lang = lang,
                    isSubfolder = false,
                    onClick = { onOpenFolder(folder.id) },
                    onEdit = { editingFolder = folder; showFolderDialog = true },
                    onDelete = {
                        if (folder.subfolderCount > 0 || folder.itemCount > 0) {
                            folderPendingDelete = folder
                        } else {
                            onDeleteFolder(folder.id)
                        }
                    },
                    modifier = Modifier.testTag("folder_card_${folder.id}"),
                )
            }
        }

        // General Custom Dhikrs header
        item {
            Spacer(Modifier.height(4.dp))
            AutoSizeText(
                text = DhikrTranslations.uiFormat("general_custom_fmt", lang, "General Custom Dhikrs ({0})", unfiledDhikrs.size),
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                minFontSize = 12.sp,
            )
        }

        if (unfiledDhikrs.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui("general_custom_empty", lang, "Personal dhikrs saved outside a folder will appear here."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                    )
                }
            }
        } else {
            items(unfiledDhikrs, key = { it.id }) { item ->
                val assignedCat = state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                    DhikrCategory.entries.firstOrNull { it.id == catId }
                }
                CustomDhikrSummaryCard(
                    item = item,
                    lang = lang,
                    inStreak = state.settings.isDhikrIncludedInStreak(item),
                    assignedPeriodLabel = assignedCat?.let { DhikrTranslations.ui("cat_${it.id}", lang, it.shortTitle) },
                    onClick = {
                        onOpenReader(
                            AppRoute.Reader(
                                category = DhikrCategory.CUSTOM,
                                initialDhikrId = item.id,
                            )
                        )
                    },
                    onToggleBookmark = { onToggleBookmark(item.id) },
                    onToggleStreak = if (assignedCat != null) ({ onToggleDhikrStreakIncluded(item) }) else null,
                    onManageFolders = { folderAssignItem = item },
                    onEdit = { editingDhikr = item; showDhikrDialog = true },
                    onDelete = {
                        val rawId = item.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                        if (rawId != null) onDeleteCustomDhikr(rawId)
                    },
                )
            }
        }
    }

    if (showFolderDialog) {
        FolderEditorDialog(
            initial = editingFolder,
            allFolders = state.folders,
            lang = lang,
            onDismiss = { showFolderDialog = false },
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
                showFolderDialog = false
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

    if (showDhikrDialog) {
        val currentEdit = editingDhikr
        val initCat = currentEdit?.let { item ->
            state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                DhikrCategory.entries.firstOrNull { it.id == catId }
            }
        }
        val initStreak = currentEdit?.let { state.settings.isDhikrIncludedInStreak(it) } ?: false
        val initFolders = currentEdit?.let { state.folderIdsForDhikr(it) } ?: emptySet()
        CustomDhikrEditorDialog(
            folders = state.folders,
            initialFolderIds = initFolders,
            lang = lang,
            initial = currentEdit,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            onDismiss = { showDhikrDialog = false },
            onSave = { folderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = currentEdit?.id?.removePrefix(DhikrRepository.CUSTOM_PREFIX)?.toLongOrNull()
                onSaveCustomDhikr(rawId, folderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                showDhikrDialog = false
            },
        )
    }
}

@Composable
fun CollectionFolderCard(
    folder: CustomFolder,
    lang: AppLanguage,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isSubfolder: Boolean = false,
    containerColor: Color = LocalDhikrPalette.current.cardBg,
    borderColor: Color = LocalDhikrPalette.current.cardBorder,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val color = FolderIconHelper.colorFor(folder.colorIndex)
    val boxSize = if (isSubfolder) 44.dp else 48.dp
    val boxRadius = if (isSubfolder) 12.dp else 14.dp
    val iconSize = if (isSubfolder) 22.dp else 24.dp
    val vPad = if (isSubfolder) 12.dp else 14.dp

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = vPad),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(boxSize)
                    .clip(RoundedCornerShape(boxRadius))
                    .background(color.copy(alpha = 0.24f))
                    .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(boxRadius)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FolderIconHelper.iconFor(folder.iconKey),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(iconSize),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoSizeText(
                    text = folder.name,
                    style = if (isSubfolder) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 11.sp,
                )
                val countText = formatFolderCountSummary(folder, lang)
                AutoSizeText(
                    text = if (folder.description.isNotBlank()) {
                        "$countText · ${folder.description}"
                    } else {
                        countText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    minFontSize = 8.5.sp,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = if (isSubfolder) "Edit subfolder" else "Edit folder",
                    tint = palette.secondaryText,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = if (isSubfolder) "Delete subfolder" else "Delete folder",
                    tint = palette.mutedText,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.mutedText)
        }
    }
}

@Composable
fun CustomDhikrSummaryCard(
    item: DhikrItem,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onManageFolders: (() -> Unit)? = null,
    onRemoveFromFolder: (() -> Unit)? = null,
    lang: AppLanguage = AppLanguage.ENGLISH,
    inStreak: Boolean = false,
    assignedPeriodLabel: String? = null,
    sourceBadgeLabel: String? = null,
    folderCount: Int = 0,
    onToggleStreak: (() -> Unit)? = null,
) {
    val palette = LocalDhikrPalette.current
    val displayTitle = remember(item.id, item.title, lang) {
        if (item.isCustom) item.title else DhikrTranslations.titleFor(item.id, lang, item.title)
    }
    val displayTranslation = remember(item.id, item.translation, lang) {
        if (item.isCustom) item.translation else DhikrTranslations.translationFor(item.id, lang, item.translation)
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        minFontSize = 11.sp,
                    )
                    val meta = buildString {
                        if (!sourceBadgeLabel.isNullOrBlank()) append("$sourceBadgeLabel · ")
                        append("${DhikrTranslations.ui("field_count", lang, "Count")} ${item.targetCount}×")
                        if (!assignedPeriodLabel.isNullOrBlank()) append(" · $assignedPeriodLabel")
                        if (folderCount > 1) {
                            append(" · ")
                            append(DhikrTranslations.uiFormat("in_folders_fmt", lang, "In {0} folders", folderCount))
                        }
                        if (item.reference.isNotBlank()) append(" · ${DhikrTranslations.referenceFor(item.reference, lang)}")
                    }
                    AutoSizeText(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        minFontSize = 8.sp,
                    )
                }
                if (onToggleStreak != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (inStreak) palette.streakMorning.copy(alpha = 0.22f) else palette.subtleChipBg,
                        border = BorderStroke(
                            1.dp,
                            if (inStreak) palette.streakMorning.copy(alpha = 0.65f) else palette.cardBorder,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleStreak)
                            .testTag("custom_card_streak_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = if (inStreak) "Included in streak" else "Not in streak",
                                tint = if (inStreak) palette.streakMorning else palette.mutedText,
                                modifier = Modifier.size(13.dp),
                            )
                            AutoSizeText(
                                text = if (inStreak) {
                                    DhikrTranslations.ui("in_streak_label", lang, "Streak")
                                } else {
                                    DhikrTranslations.ui("off_label", lang, "Off")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (inStreak) palette.streakMorning else palette.secondaryText,
                                minFontSize = 7.5.sp,
                            )
                        }
                    }
                }
            }

            if (!lang.hidesTranslationAndTransliteration && displayTranslation.isNotBlank()) {
                Text(
                    text = displayTranslation,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (item.isBookmarked) palette.accent else palette.secondaryText,
                    )
                }
                if (onManageFolders != null) {
                    IconButton(
                        onClick = onManageFolders,
                        modifier = Modifier.testTag("dhikr_card_folders_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = "Manage folders",
                            tint = if (folderCount > 0) palette.accent else palette.secondaryText,
                        )
                    }
                }
                if (onRemoveFromFolder != null) {
                    IconButton(
                        onClick = onRemoveFromFolder,
                        modifier = Modifier.testTag("dhikr_card_remove_folder_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOff,
                            contentDescription = "Remove from folder",
                            tint = palette.mutedText,
                        )
                    }
                }
                if (onEdit != null) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("custom_card_edit_${item.id}"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit dhikr", tint = palette.accent)
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete dhikr", tint = palette.mutedText)
                    }
                }
            }
        }
    }
}
