package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

@Composable
fun BookmarksScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenReader: (AppRoute.Reader) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSetDhikrFolders: (dhikrId: String, folderIds: Set<Long>) -> Unit = { _, _ -> },
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit = { _, _, _, _, _ -> },
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    var selectedFilter by remember { mutableStateOf<FolderPickerCategoryFilter>(FolderPickerCategoryFilter.All) }
    var folderAssignItem by remember { mutableStateOf<DhikrItem?>(null) }
    val allBookmarked = state.bookmarkedDhikrs()
    val filterCounts = remember(allBookmarked) {
        FolderPickerCategoryFilter.allFilters.associateWith { filter ->
            allBookmarked.count { filter.matches(it) }
        }
    }
    val filtered = remember(allBookmarked, selectedFilter) {
        allBookmarked.filter { selectedFilter.matches(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 32.dp),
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
                        .testTag("bookmarks_back_button"),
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
                        text = DhikrTranslations.ui("bookmarks_title", lang, "Bookmarked Dhikrs"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 14.sp,
                    )
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat("bookmarks_saved_widget_fmt", lang, "{0} saved · shown on widget", allBookmarked.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                    )
                }
            }
        }

        item {
            CategoryFilterDropdown(
                selectedFilter = selectedFilter,
                filterCounts = filterCounts,
                lang = lang,
                onSelectFilter = { selectedFilter = it },
                dropdownTestTag = "bookmarks_category_dropdown",
                itemTestTagPrefix = "bookmarks_cat_",
            )
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(28.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("bookmarks_empty_title", lang, "No bookmarked dhikrs yet"),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            minFontSize = 13.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("bookmarks_empty_body", lang, "Tap the bookmark icon on any dhikr to save it here."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            minFontSize = 10.sp,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookmark_card_${item.id}"),
                    contentPadding = PaddingValues(16.dp),
                    onClick = {
                        onOpenReader(
                            AppRoute.Reader(
                                category = item.category,
                                initialDhikrId = item.id,
                                bookmarksOnly = true,
                            )
                        )
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoSizeText(
                                    text = DhikrTranslations.titleFor(item.id, lang, item.title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    minFontSize = 12.sp,
                                )
                                Spacer(Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.subtleChipBg,
                                ) {
                                    val catLabel = categoryLabelForDhikr(item, lang)
                                    AutoSizeText(
                                        text = "$catLabel · ${item.targetCount}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        maxLines = 1,
                                        minFontSize = 8.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            val folderCount = state.folderIdsForDhikr(item).size
                            IconButton(
                                onClick = { folderAssignItem = item },
                                modifier = Modifier.testTag("bookmark_folders_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = if (folderCount > 0) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                    contentDescription = DhikrTranslations.ui("assign_folders_title", lang, "Add to Folders"),
                                    tint = if (folderCount > 0) palette.accent else palette.secondaryText,
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(item.id) },
                                modifier = Modifier.testTag("bookmark_remove_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkRemove,
                                    contentDescription = "Remove bookmark",
                                    tint = palette.accent,
                                )
                            }
                        }

                        if (item.arabic.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = item.arabic,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = ArabicFont,
                                        fontSize = 20.sp,
                                        lineHeight = 32.sp,
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        val localizedTranslation = remember(item.id, item.translation, lang) {
                            DhikrTranslations.translationFor(item.id, lang, item.translation)
                        }
                        if (!lang.hidesTranslationAndTransliteration && localizedTranslation.isNotBlank()) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = localizedTranslation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = if (lang.isRtl) TextAlign.Right else TextAlign.Left,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    folderAssignItem?.let { targetItem ->
        AssignFoldersDialog(
            dhikrTitle = DhikrTranslations.titleFor(targetItem.id, lang, targetItem.title),
            folders = state.folders,
            initialSelectedIds = state.folderIdsForDhikr(targetItem),
            lang = lang,
            onCreateFolder = onCreateFolder,
            onDismiss = { folderAssignItem = null },
            onSave = { nextIds ->
                onSetDhikrFolders(targetItem.id, nextIds)
                folderAssignItem = null
            },
        )
    }
}
