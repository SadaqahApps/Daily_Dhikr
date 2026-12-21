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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PushPin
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
import com.example.ui.viewmodel.MainUiState

@Composable
fun CollectionsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenFolder: (Long) -> Unit,
    onOpenReader: (AppRoute.Reader) -> Unit,
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int) -> Unit,
    onUpdateFolder: (CustomFolder) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onSaveCustomDhikr: (
        existingId: Long?,
        folderId: Long?,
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
    onPinToWidget: (DhikrItem) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    var showFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<CustomFolder?>(null) }
    var showDhikrDialog by remember { mutableStateOf(false) }
    var editingDhikr by remember { mutableStateOf<DhikrItem?>(null) }

    val unfiledDhikrs = remember(state.customDhikrs) {
        state.customDhikrs.filter { it.folderId == null }
    }
    val pinnedDhikrs = state.pinnedDhikrs()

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
                        .testTag("new_custom_dhikr_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent),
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

        // Pinned Dhikrs header (shows ALL pinned built-in, bookmarked, and custom dhikrs)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(19.dp),
                )
                AutoSizeText(
                    text = DhikrTranslations.uiFormat("pinned_header_fmt", lang, "Pinned Dhikrs ({0})", pinnedDhikrs.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 12.sp,
                )
            }
        }

        if (pinnedDhikrs.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui("pinned_empty", lang, "No pinned dhikrs yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                    )
                }
            }
        } else {
            items(pinnedDhikrs, key = { "pinned_${it.id}" }) { pinned ->
                PinnedDhikrSummaryCard(
                    item = pinned,
                    lang = lang,
                    folderName = pinned.folderId?.let { fid -> state.folders.firstOrNull { it.id == fid }?.name },
                    onClick = {
                        onOpenReader(
                            AppRoute.Reader(
                                category = pinned.category,
                                initialDhikrId = pinned.id,
                                folderId = pinned.folderId,
                            )
                        )
                    },
                    onToggleBookmark = { onToggleBookmark(pinned.id) },
                    onUnpin = { onPinToWidget(pinned) },
                )
            }
        }

        // Folders header
        item {
            Spacer(Modifier.height(4.dp))
            AutoSizeText(
                text = DhikrTranslations.uiFormat("folders_header_fmt", lang, "Collection Folders ({0})", state.folders.size),
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                minFontSize = 12.sp,
            )
        }

        if (state.folders.isEmpty()) {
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
            items(state.folders, key = { "folder_${it.id}" }) { folder ->
                val color = FolderIconHelper.colorFor(folder.colorIndex)
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_card_${folder.id}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    onClick = { onOpenFolder(folder.id) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(color.copy(alpha = 0.24f))
                                .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = FolderIconHelper.iconFor(folder.iconKey),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = folder.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.primaryText,
                                minFontSize = 11.sp,
                            )
                            val countText = DhikrTranslations.uiFormat("items_count_fmt", lang, "{0} items", folder.itemCount)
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
                        IconButton(onClick = { editingFolder = folder; showFolderDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit folder", tint = palette.secondaryText)
                        }
                        IconButton(onClick = { onDeleteFolder(folder.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", tint = palette.mutedText)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.mutedText)
                    }
                }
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
                    isPinned = state.settings.pinnedWidgetDhikrIds.contains(item.id),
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
                    onPin = { onPinToWidget(item) },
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
            lang = lang,
            onDismiss = { showFolderDialog = false },
            onSave = { name, desc, iconKey, colorIdx ->
                val existing = editingFolder
                if (existing == null) {
                    onCreateFolder(name, desc, iconKey, colorIdx)
                } else {
                    onUpdateFolder(
                        existing.copy(
                            name = name,
                            description = desc,
                            iconKey = iconKey,
                            colorIndex = colorIdx,
                        )
                    )
                }
                showFolderDialog = false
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
        CustomDhikrEditorDialog(
            folders = state.folders,
            lang = lang,
            initial = currentEdit,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            onDismiss = { showDhikrDialog = false },
            onSave = { folderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = currentEdit?.id?.removePrefix(DhikrRepository.CUSTOM_PREFIX)?.toLongOrNull()
                onSaveCustomDhikr(rawId, folderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                showDhikrDialog = false
            },
        )
    }
}

@Composable
fun CustomDhikrSummaryCard(
    item: DhikrItem,
    isPinned: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    lang: AppLanguage = AppLanguage.ENGLISH,
    inStreak: Boolean = false,
    assignedPeriodLabel: String? = null,
    onToggleStreak: (() -> Unit)? = null,
) {
    val palette = LocalDhikrPalette.current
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
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        minFontSize = 11.sp,
                    )
                    val meta = buildString {
                        append("${DhikrTranslations.ui("field_count", lang, "Count")} ${item.targetCount}×")
                        if (!assignedPeriodLabel.isNullOrBlank()) append(" · $assignedPeriodLabel")
                        if (item.reference.isNotBlank()) append(" · ${item.reference}")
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

            if (!lang.hidesTranslationAndTransliteration && item.translation.isNotBlank()) {
                Text(
                    text = item.translation,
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
                IconButton(onClick = onPin) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin to widget",
                        tint = if (isPinned) palette.streakBedtime else palette.secondaryText,
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("custom_card_edit_${item.id}"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit dhikr", tint = palette.accent)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete dhikr", tint = palette.mutedText)
                }
            }
        }
    }
}

@Composable
private fun PinnedDhikrSummaryCard(
    item: DhikrItem,
    lang: AppLanguage,
    folderName: String?,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onUnpin: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val sourceLabel = when {
        !folderName.isNullOrBlank() -> folderName
        item.isCustom -> DhikrTranslations.ui("custom_badge", lang, "Custom")
        else -> DhikrTranslations.ui("cat_${item.category.id}", lang, item.category.shortTitle)
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collections_pinned_${item.id}"),
        contentPadding = PaddingValues(14.dp),
        borderColor = palette.accent.copy(alpha = 0.55f),
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.titleFor(item.id, lang, item.title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        minFontSize = 11.sp,
                    )
                    AutoSizeText(
                        text = "$sourceLabel · ${item.targetCount}× · ${DhikrTranslations.ui("pinned_to_widget", lang, "Pinned to widget")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        minFontSize = 8.sp,
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (item.isBookmarked) palette.accent else palette.secondaryText,
                    )
                }
                IconButton(onClick = onUnpin) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Unpin from widget",
                        tint = palette.accent,
                    )
                }
            }
            val localizedTranslation = remember(item.id, item.translation, lang) {
                DhikrTranslations.translationFor(item.id, lang, item.translation)
            }
            if (!lang.hidesTranslationAndTransliteration && localizedTranslation.isNotBlank()) {
                Text(
                    text = localizedTranslation,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
