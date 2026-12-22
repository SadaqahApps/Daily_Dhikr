package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import kotlinx.coroutines.delay
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.SalahPrayer
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState

private val MANAGEABLE_CATEGORIES = listOf(
    Triple(DhikrCategory.MORNING, "Morning", Icons.Rounded.WbSunny),
    Triple(DhikrCategory.EVENING, "Evening", Icons.Rounded.Bedtime),
    Triple(DhikrCategory.BEDTIME, "Before bed", Icons.Rounded.AutoAwesome),
    Triple(DhikrCategory.AFTER_SALAH, "After salah", Icons.Rounded.VolunteerActivism),
    Triple(DhikrCategory.CUSTOM, "Custom", Icons.Rounded.Favorite),
)

@Composable
fun ManageDhikrScreen(
    initialCategory: DhikrCategory,
    state: MainUiState,
    activeTourTarget: GuidedTourTargetId? = null,
    onBack: () -> Unit,
    onToggleDhikrEnabled: (String) -> Unit,
    onToggleDhikrStreakIncluded: (DhikrItem) -> Unit,
    onMoveDhikr: (DhikrCategory, String, Int) -> Unit,
    onReorderDhikr: (DhikrCategory, List<String>) -> Unit = { _, _ -> },
    onResetCategoryOrder: (DhikrCategory) -> Unit,
    onReorderSalahDhikr: (SalahPrayer, List<String>) -> Unit = { _, _ -> },
    onResetSalahOrder: (SalahPrayer) -> Unit = {},
    onSetMorningTahlilTarget: (Int) -> Unit = {},
    onSetDhikrCounterMode: (dhikrId: String, oneTapComplete: Boolean) -> Unit = { _, _ -> },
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
        updateAssignedCategory: Boolean,
    ) -> Unit,
    onDeleteCustomDhikr: (Long) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    val safeInitial = if (
        initialCategory.includedInStreak ||
        initialCategory == DhikrCategory.AFTER_SALAH ||
        initialCategory == DhikrCategory.CUSTOM
    ) {
        initialCategory
    } else {
        DhikrCategory.MORNING
    }
    var selectedCategory by remember(safeInitial) { mutableStateOf(safeInitial) }
    var selectedSalahPrayer by remember { mutableStateOf(SalahPrayer.forCurrentTime()) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingDhikr by remember { mutableStateOf<DhikrItem?>(null) }

    val isSalahMode = selectedCategory == DhikrCategory.AFTER_SALAH
    val listScopeKey = if (isSalahMode) BuiltInAfterSalah.orderKey(selectedSalahPrayer) else selectedCategory.id
    val items = if (isSalahMode) {
        state.allManageableItemsForSalah(selectedSalahPrayer)
    } else {
        state.allManageableItemsFor(selectedCategory)
    }
    val enabledCount = items.count { !state.settings.disabledDhikrIds.contains(it.id) }
    val hiddenCount = items.size - enabledCount
    val hasCustomOrder = !state.settings.dhikrOrderMap[listScopeKey].isNullOrEmpty()
    val salahLabel = DhikrTranslations.ui("cat_${DhikrCategory.AFTER_SALAH.id}", lang, DhikrCategory.AFTER_SALAH.shortTitle)
    val prayerLabel = DhikrTranslations.ui(selectedSalahPrayer.titleKey, lang, selectedSalahPrayer.defaultTitle)
    val catLabel = if (isSalahMode) {
        "$salahLabel · $prayerLabel"
    } else {
        DhikrTranslations.ui("cat_${selectedCategory.id}", lang, selectedCategory.shortTitle)
    }
    val addButtonLabel = if (isSalahMode) {
        DhikrTranslations.ui("cat_${DhikrCategory.CUSTOM.id}", lang, "Custom")
    } else {
        catLabel
    }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val autoScrollEdgePx = with(density) { 64.dp.toPx() }
    val maxAutoScrollStepPx = with(density) { 14.dp.toPx() }

    val displayItems = remember { mutableStateListOf<DhikrItem>() }
    var draggedItemId by remember(listScopeKey) { mutableStateOf<String?>(null) }
    var draggedOffsetY by remember(listScopeKey) { mutableFloatStateOf(0f) }
    var autoScrollVelocity by remember(listScopeKey) { mutableFloatStateOf(0f) }
    val currentOnReorder by rememberUpdatedState(onReorderDhikr)
    val currentOnReorderSalah by rememberUpdatedState(onReorderSalahDhikr)
    val currentIsSalahMode by rememberUpdatedState(isSalahMode)
    val currentSalahPrayer by rememberUpdatedState(selectedSalahPrayer)
    val currentSelectedCategory by rememberUpdatedState(selectedCategory)

    fun swapIfNeeded(activeId: String): Float {
        val layoutInfo = listState.layoutInfo
        val prefix = "${listScopeKey}_"
        val draggedKey = "$prefix$activeId"
        val draggedInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggedKey }
            ?: return 0f
        val fromIdx = displayItems.indexOfFirst { it.id == activeId }
        if (fromIdx < 0) return 0f
        val draggedCenter = draggedInfo.offset + draggedOffsetY + draggedInfo.size / 2f

        val swapTarget = layoutInfo.visibleItemsInfo.firstOrNull { info ->
            val infoKey = info.key as? String ?: return@firstOrNull false
            if (!infoKey.startsWith(prefix)) return@firstOrNull false
            val otherId = infoKey.removePrefix(prefix)
            if (otherId == activeId) return@firstOrNull false
            val otherIdx = displayItems.indexOfFirst { it.id == otherId }
            if (otherIdx < 0) return@firstOrNull false
            val otherCenter = info.offset + info.size / 2f
            (otherIdx > fromIdx && draggedCenter > otherCenter) ||
                (otherIdx < fromIdx && draggedCenter < otherCenter)
        }
        if (swapTarget != null) {
            val otherId = (swapTarget.key as String).removePrefix(prefix)
            val toIdx = displayItems.indexOfFirst { it.id == otherId }
            if (toIdx >= 0 && toIdx != fromIdx) {
                val moved = displayItems.removeAt(fromIdx)
                displayItems.add(toIdx, moved)
                val step = swapTarget.size + layoutInfo.mainAxisItemSpacing
                draggedOffsetY += if (toIdx > fromIdx) -step else step
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        return draggedCenter
    }

    LaunchedEffect(items, listScopeKey, draggedItemId) {
        if (draggedItemId == null) {
            displayItems.clear()
            displayItems.addAll(items)
        }
    }

    LaunchedEffect(draggedItemId, autoScrollVelocity) {
        val activeId = draggedItemId ?: return@LaunchedEffect
        val velocity = autoScrollVelocity
        if (velocity == 0f) return@LaunchedEffect
        while (draggedItemId == activeId && autoScrollVelocity == velocity) {
            val scrolled = listState.scrollBy(velocity)
            if (scrolled != 0f) {
                draggedOffsetY += scrolled
                swapIfNeeded(activeId)
            }
            delay(16L)
        }
    }

    val tourTargetRowId = remember(displayItems.toList()) {
        displayItems.firstOrNull { it.id == "m_la_ilaha_10" }?.id
            ?: displayItems.firstOrNull { it.targetCount >= 10 }?.id
            ?: displayItems.firstOrNull()?.id
    }

    LaunchedEffect(activeTourTarget) {
        if (activeTourTarget == GuidedTourTargetId.MANAGE_DHIKR_CARD) {
            selectedCategory = DhikrCategory.MORNING
        }
    }

    LaunchedEffect(activeTourTarget, selectedCategory, tourTargetRowId, displayItems.size) {
        if (activeTourTarget == GuidedTourTargetId.MANAGE_DHIKR_CARD && tourTargetRowId != null) {
            val targetIdx = displayItems.indexOfFirst { it.id == tourTargetRowId }
            if (targetIdx >= 0) {
                listState.animateScrollToItem(targetIdx)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("manage_dhikr_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("manage_screen_title", lang, "Manage Dhikr"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        minFontSize = 14.sp,
                    )
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat(
                            "manage_counts_fmt",
                            lang,
                            "{0} active · {1} hidden · {2}",
                            enabledCount,
                            hiddenCount,
                            catLabel,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        minFontSize = 8.sp,
                    )
                }
                if (hasCustomOrder) {
                    IconButton(
                        onClick = {
                            if (isSalahMode) onResetSalahOrder(selectedSalahPrayer)
                            else onResetCategoryOrder(selectedCategory)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("manage_reset_order_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset default order",
                            tint = palette.accent,
                        )
                    }
                }
            }

            // Top segmented period selector: Morning / Evening / Before bed / After Salah / Custom
            PeriodSwitcherRow(
                selected = selectedCategory,
                lang = lang,
                onSelect = { selectedCategory = it },
                modifier = Modifier.padding(horizontal = 16.dp),
                tagPrefix = "manage_top_tab",
            )

            // 5-prayer sub-menu when After Salah is selected
            if (isSalahMode) {
                Spacer(Modifier.height(8.dp))
                SalahPrayerSubMenuRow(
                    selected = selectedSalahPrayer,
                    lang = lang,
                    onSelect = { selectedSalahPrayer = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (items.size > 1) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("manage_drag_hint_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        AutoSizeText(
                            text = DhikrTranslations.ui(
                                "manage_drag_hint",
                                lang,
                                stringResource(R.string.manage_drag_hint),
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.primaryText,
                            maxLines = 2,
                            minFontSize = 9.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(22.dp),
                    ) {
                        AutoSizeText(
                            text = DhikrTranslations.ui(
                                "no_dhikrs_yet",
                                lang,
                                "No custom dhikrs yet. Tap + below to add your first one.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            minFontSize = 10.sp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(displayItems, key = { _, it -> "${listScopeKey}_${it.id}" }) { index, item ->
                        val enabled = !state.settings.disabledDhikrIds.contains(item.id)
                        val isDragging = draggedItemId == item.id
                        val assignedCatId = state.settings.customDhikrPeriodMap[item.id]
                        val assignedLabel = assignedCatId?.let { id ->
                            DhikrCategory.entries.firstOrNull { it.id == id }?.let { c ->
                                DhikrTranslations.ui("cat_${c.id}", lang, c.shortTitle)
                            }
                        }

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .then(if (!isDragging) Modifier.animateItem() else Modifier)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = draggedOffsetY
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                        shadowElevation = 14.dp.toPx()
                                    }
                                }
                                .alpha(if (enabled || isDragging) 1f else 0.64f)
                                .tourTarget(
                                    id = GuidedTourTargetId.MANAGE_DHIKR_CARD,
                                    enabled = item.id == tourTargetRowId,
                                )
                                .testTag("manage_dhikr_row_${item.id}"),
                            borderColor = if (isDragging) palette.accent else palette.cardBorder,
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Main info row: index badge + title/arabic + enable switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (enabled) palette.accent.copy(alpha = 0.22f)
                                                else palette.subtleChipBg
                                            )
                                            .border(
                                                1.dp,
                                                if (enabled) palette.accent.copy(alpha = 0.55f) else palette.cardBorder,
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AutoSizeText(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (enabled) palette.accent else palette.mutedText,
                                            minFontSize = 8.sp,
                                        )
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AutoSizeText(
                                                text = DhikrTranslations.titleFor(item.id, lang, item.title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.primaryText,
                                                modifier = Modifier.weight(1f, fill = false),
                                                minFontSize = 10.sp,
                                            )
                                            if (item.isCustom) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = palette.accent.copy(alpha = 0.22f),
                                                ) {
                                                    AutoSizeText(
                                                        text = DhikrTranslations.ui("custom_badge", lang, "Custom"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.accent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        minFontSize = 7.5.sp,
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        if (item.arabic.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = item.arabic,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = ArabicFont,
                                                        fontSize = 16.sp,
                                                    ),
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Right,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                        val metaText = buildString {
                                            if (item.id == "m_la_ilaha_10") {
                                                append(DhikrTranslations.ui("tahlil_recite_range", lang, "Recite 10× or 100×"))
                                            } else {
                                                append("${DhikrTranslations.ui("recite_prefix", lang, "Recite")} ${item.targetCount}×")
                                            }
                                            if (selectedCategory == DhikrCategory.CUSTOM && assignedLabel != null) {
                                                append(" · $assignedLabel")
                                            }
                                            if (item.reference.isNotBlank()) {
                                                append(" · ${item.reference}")
                                            }
                                        }
                                        AutoSizeText(
                                            text = metaText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedText,
                                            minFontSize = 8.sp,
                                        )
                                    }

                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleDhikrEnabled(item.id) },
                                        modifier = Modifier.testTag("manage_dhikr_switch_${item.id}"),
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.onAccent,
                                            checkedTrackColor = palette.accent,
                                        ),
                                    )
                                }

                                // Morning Tahlil 10× / 100× count selector
                                if (item.id == "m_la_ilaha_10") {
                                    val activeTarget = if (state.settings.morningTahlilTargetCount == 100) 100 else 10
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        AutoSizeText(
                                            text = DhikrTranslations.ui("tahlil_count_switch_label", lang, "Daily target:"),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            minFontSize = 8.5.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        listOf(10, 100).forEach { option ->
                                            val selected = activeTarget == option
                                            Surface(
                                                onClick = { onSetMorningTahlilTarget(option) },
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) palette.accent else palette.subtleChipBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) palette.accent else palette.cardBorder,
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("manage_tahlil_target_$option"),
                                            ) {
                                                AutoSizeText(
                                                    text = "${option}×",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (selected) palette.onAccent else palette.primaryText,
                                                    maxLines = 1,
                                                    minFontSize = 9.sp,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Individual 10+ count counter mode selector: Tap counter (default) vs 1-tap complete
                                if (item.targetCount >= 10) {
                                    val oneTapSelected = state.settings.isOneTapComplete(item.id)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                            Triple(false, Icons.Rounded.TouchApp, "counter_mode_tap" to "Tap counter"),
                                            Triple(true, Icons.Rounded.DoneAll, "counter_mode_done" to "1-tap complete"),
                                        ).forEach { (isOneTap, icon, labelPair) ->
                                            val selected = oneTapSelected == isOneTap
                                            val tagSuffix = if (isOneTap) "done" else "tap"
                                            Surface(
                                                onClick = { onSetDhikrCounterMode(item.id, isOneTap) },
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) palette.accent else palette.subtleChipBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) palette.accent else palette.cardBorder,
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("manage_counter_${tagSuffix}_${item.id}"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (selected) palette.onAccent else palette.primaryText,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    AutoSizeText(
                                                        text = DhikrTranslations.ui(labelPair.first, lang, labelPair.second),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        color = if (selected) palette.onAccent else palette.primaryText,
                                                        maxLines = 1,
                                                        minFontSize = 8.5.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))

                                // Action row: drag handle to reorder + custom edit/delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isDragging) palette.accent.copy(alpha = 0.18f)
                                                else Color.Transparent
                                            )
                                            .minimumInteractiveComponentSize()
                                            .pointerInput(listScopeKey, item.id) {
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        draggedItemId = item.id
                                                        draggedOffsetY = 0f
                                                        autoScrollVelocity = 0f
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        if (draggedItemId != item.id) return@detectVerticalDragGestures
                                                        change.consume()
                                                        draggedOffsetY += dragAmount
                                                        val draggedCenter = swapIfNeeded(item.id)
                                                        if (draggedCenter != 0f) {
                                                            val layoutInfo = listState.layoutInfo
                                                            val viewportTop = layoutInfo.viewportStartOffset.toFloat()
                                                            val viewportBottom = layoutInfo.viewportEndOffset.toFloat()
                                                            autoScrollVelocity = when {
                                                                draggedCenter < viewportTop + autoScrollEdgePx -> -maxAutoScrollStepPx
                                                                draggedCenter > viewportBottom - autoScrollEdgePx -> maxAutoScrollStepPx
                                                                else -> 0f
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        autoScrollVelocity = 0f
                                                        if (draggedItemId == item.id) {
                                                            val finalIds = displayItems.map { it.id }
                                                            draggedItemId = null
                                                            draggedOffsetY = 0f
                                                            if (currentIsSalahMode) {
                                                                currentOnReorderSalah(currentSalahPrayer, finalIds)
                                                            } else {
                                                                currentOnReorder(currentSelectedCategory, finalIds)
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        autoScrollVelocity = 0f
                                                        draggedItemId = null
                                                        draggedOffsetY = 0f
                                                    },
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("manage_drag_handle_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragIndicator,
                                            contentDescription = DhikrTranslations.ui(
                                                "manage_drag_hint",
                                                lang,
                                                stringResource(R.string.manage_drag_hint),
                                            ),
                                            tint = if (isDragging) palette.accent else palette.secondaryText,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    if (item.isCustom) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingDhikr = item
                                                    showEditorDialog = true
                                                },
                                                modifier = Modifier.testTag("manage_edit_custom_${item.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit custom dhikr",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val rawId = item.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                                                    if (rawId != null) onDeleteCustomDhikr(rawId)
                                                },
                                                modifier = Modifier.testTag("manage_delete_custom_${item.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Delete custom dhikr",
                                                    tint = palette.mutedText,
                                                    modifier = Modifier.size(18.dp),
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

            // Bottom dock with Morning / Evening / Before bed / Custom switcher AND "+ Dhikr" button
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PeriodSwitcherRow(
                        selected = selectedCategory,
                        lang = lang,
                        onSelect = { selectedCategory = it },
                        tagPrefix = "manage_bottom_tab",
                        compact = true,
                    )
                    Button(
                        onClick = {
                            editingDhikr = null
                            showEditorDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("manage_add_dhikr_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("add_dhikr_btn_fmt", lang, "Dhikr ({0})", addButtonLabel),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.onAccent,
                            minFontSize = 9.sp,
                        )
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        val currentEdit = editingDhikr
        val assignedCat = currentEdit?.let { item ->
            state.settings.customDhikrPeriodMap[item.id]?.let { catId ->
                DhikrCategory.entries.firstOrNull { it.id == catId }
            }
        } ?: selectedCategory.takeIf { it.includedInStreak }
        val initialStreak = if (currentEdit != null) {
            state.settings.isDhikrIncludedInStreak(currentEdit)
        } else {
            selectedCategory.includedInStreak
        }

        val initialFolders = currentEdit?.let { state.folderIdsForDhikr(it) } ?: emptySet()

        CustomDhikrEditorDialog(
            folders = state.folders,
            initialFolderIds = initialFolders,
            lang = lang,
            initial = currentEdit,
            initialAssignedCategory = assignedCat,
            initialIncludeInStreak = initialStreak,
            onDismiss = {
                showEditorDialog = false
                editingDhikr = null
            },
            onSave = { folderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = currentEdit?.id?.removePrefix(DhikrRepository.CUSTOM_PREFIX)?.toLongOrNull()
                onSaveCustomDhikr(
                    rawId,
                    folderIds,
                    title,
                    arabic,
                    translit,
                    translat,
                    benefits,
                    ref,
                    count,
                    nextCat,
                    incStreak,
                    true,
                )
                showEditorDialog = false
                editingDhikr = null
            },
        )
    }
}

@Composable
private fun PeriodSwitcherRow(
    selected: DhikrCategory,
    lang: AppLanguage,
    onSelect: (DhikrCategory) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
    ) {
        MANAGEABLE_CATEGORIES.forEach { (cat, fallbackLabel, icon) ->
            val label = DhikrTranslations.ui("cat_${cat.id}", lang, fallbackLabel)
            val isSelected = selected == cat
            val tint = when (cat) {
                DhikrCategory.MORNING -> palette.streakMorning
                DhikrCategory.EVENING -> palette.streakEvening
                DhikrCategory.BEDTIME -> palette.streakBedtime
                else -> palette.accent
            }
            Surface(
                onClick = { onSelect(cat) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) palette.accent else palette.cardBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) palette.accent else palette.cardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("${tagPrefix}_${cat.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) palette.onAccent else tint,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.height(1.dp))
                    AutoSizeText(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) palette.onAccent else palette.primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        minFontSize = 6.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SalahPrayerSubMenuRow(
    selected: SalahPrayer,
    lang: AppLanguage,
    onSelect: (SalahPrayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("manage_salah_prayer_tabs"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SalahPrayer.entries.forEach { prayer ->
            val label = DhikrTranslations.ui(prayer.titleKey, lang, prayer.defaultTitle)
            val isSelected = selected == prayer
            Surface(
                onClick = { onSelect(prayer) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) palette.accent else palette.cardBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) palette.accent else palette.cardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("manage_salah_tab_${prayer.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoSizeText(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) palette.onAccent else palette.primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        minFontSize = 8.sp,
                    )
                }
            }
        }
    }
}
