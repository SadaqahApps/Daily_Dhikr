package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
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
fun FolderDetailScreen(
    folderId: Long,
    state: MainUiState,
    onBack: () -> Unit,
    onOpenReader: (AppRoute.Reader) -> Unit,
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
    val folder = state.folders.firstOrNull { it.id == folderId }
    val folderItems = remember(state.customDhikrs, folderId) {
        state.customDhikrs.filter { it.folderId == folderId }
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<DhikrItem?>(null) }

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
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat("items_count_fmt", lang, "{0} items", folderItems.size) +
                            if (!folder?.description.isNullOrBlank()) " · ${folder?.description}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        minFontSize = 8.sp,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { editingItem = null; showEditor = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("folder_add_dhikr_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = color,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("add_dhikr", lang, "Add Dhikr"),
                        color = palette.onAccent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent),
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

        if (folderItems.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Text(
                        text = DhikrTranslations.ui(
                            "folder_empty_body",
                            lang,
                            "This folder is empty. Tap \"Add Dhikr\" to save your favorite duas and remembrances here.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                    )
                }
            }
        } else {
            items(folderItems, key = { it.id }) { item ->
                val assignedCat = state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                    DhikrCategory.entries.firstOrNull { it.id == catId }
                }
                CustomDhikrSummaryCard(
                    item = item,
                    isPinned = state.settings.pinnedWidgetDhikrIds.contains(item.id),
                    inStreak = state.settings.isDhikrIncludedInStreak(item),
                    assignedPeriodLabel = assignedCat?.let { DhikrTranslations.ui("cat_${it.id}", lang, it.shortTitle) },
                    onClick = {
                        onOpenReader(
                            AppRoute.Reader(
                                category = DhikrCategory.CUSTOM,
                                initialDhikrId = item.id,
                                folderId = folderId,
                            )
                        )
                    },
                    onToggleBookmark = { onToggleBookmark(item.id) },
                    onToggleStreak = if (assignedCat != null) ({ onToggleDhikrStreakIncluded(item) }) else null,
                    onPin = { onPinToWidget(item) },
                    onEdit = { editingItem = item; showEditor = true },
                    onDelete = {
                        val rawId = item.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                        if (rawId != null) onDeleteCustomDhikr(rawId)
                    },
                    lang = lang,
                )
            }
        }
    }

    if (showEditor) {
        val currentEdit = editingItem
        val initCat = currentEdit?.let { item ->
            state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                DhikrCategory.entries.firstOrNull { it.id == catId }
            }
        }
        val initStreak = currentEdit?.let { state.settings.isDhikrIncludedInStreak(it) } ?: false
        CustomDhikrEditorDialog(
            folders = state.folders,
            defaultFolderId = folderId,
            initial = currentEdit,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            lang = lang,
            onDismiss = { showEditor = false },
            onSave = { selectedFolderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = currentEdit?.id?.removePrefix(DhikrRepository.CUSTOM_PREFIX)?.toLongOrNull()
                onSaveCustomDhikr(rawId, selectedFolderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                showEditor = false
            },
        )
    }
}
