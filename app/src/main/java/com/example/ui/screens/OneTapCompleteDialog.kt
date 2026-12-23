package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.theme.DhikrPalette
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

data class OneTapCategoryOption(
    val category: DhikrCategory,
    val fallbackLabel: String,
    val icon: ImageVector,
)

val ONE_TAP_CATEGORY_OPTIONS: List<OneTapCategoryOption> = listOf(
    OneTapCategoryOption(DhikrCategory.MORNING, "Morning", Icons.Rounded.WbSunny),
    OneTapCategoryOption(DhikrCategory.EVENING, "Evening", Icons.Rounded.Bedtime),
    OneTapCategoryOption(DhikrCategory.BEDTIME, "Bedtime", Icons.Rounded.AutoAwesome),
    OneTapCategoryOption(DhikrCategory.AFTER_SALAH, "After salah", Icons.Rounded.VolunteerActivism),
)

private fun categoryAccentColor(category: DhikrCategory, palette: DhikrPalette): Color = when (category) {
    DhikrCategory.MORNING -> palette.streakMorning
    DhikrCategory.EVENING -> palette.streakEvening
    DhikrCategory.BEDTIME -> palette.streakBedtime
    else -> palette.accent
}

fun dhikrItemsForOneTapCategory(state: MainUiState, category: DhikrCategory): List<DhikrItem> {
    return if (category == DhikrCategory.AFTER_SALAH) {
        BuiltInAfterSalah.items.distinctBy { it.id }
    } else {
        state.allManageableItemsFor(category)
    }
}

@Composable
fun OneTapCompleteBannerButton(
    activeCount: Int,
    lang: AppLanguage,
    onClick: () -> Unit,
    containerColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val hasActive = activeCount > 0
    val labelText = if (hasActive) {
        DhikrTranslations.uiFormat(
            "manage_one_tap_banner_active_fmt",
            lang,
            stringResource(R.string.manage_one_tap_banner_active_fmt),
            activeCount,
        )
    } else {
        DhikrTranslations.ui(
            "manage_one_tap_banner",
            lang,
            stringResource(R.string.manage_one_tap_banner),
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor ?: if (hasActive) palette.accent.copy(alpha = 0.16f) else palette.cardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasActive) palette.accent.copy(alpha = 0.55f) else palette.cardBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = if (hasActive) 0.28f else 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            AutoSizeText(
                text = labelText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
                maxLines = 1,
                minFontSize = 10.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun OneTapCompleteSetupDialog(
    initialCategory: DhikrCategory,
    state: MainUiState,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onApply: (enabledIds: List<String>, disabledIds: List<String>) -> Unit,
) {
    val safeInitial = initialCategory.takeIf { cat ->
        ONE_TAP_CATEGORY_OPTIONS.any { it.category == cat }
    } ?: DhikrCategory.MORNING

    var selectedCategory by remember(safeInitial) { mutableStateOf(safeInitial) }
    val oneTapIds = state.settings.oneTapCompleteDhikrIds
    val categoryItems = remember(state, selectedCategory) {
        dhikrItemsForOneTapCategory(state, selectedCategory)
    }
    var selectedDhikrIds by remember(safeInitial, selectedCategory) {
        mutableStateOf(
            categoryItems.map { it.id }.filter { it in oneTapIds }.toSet(),
        )
    }
    var categoryExpanded by remember { mutableStateOf(false) }
    var dhikrExpanded by remember { mutableStateOf(false) }

    val categoryCounts = remember(state, oneTapIds) {
        ONE_TAP_CATEGORY_OPTIONS.associate { opt ->
            val items = dhikrItemsForOneTapCategory(state, opt.category)
            opt.category to (items.count { it.id in oneTapIds } to items.size)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OneTapCompleteSetupDialogCard(
            selectedCategory = selectedCategory,
            categoryItems = categoryItems,
            categoryCounts = categoryCounts,
            selectedDhikrIds = selectedDhikrIds,
            oneTapEnabledIds = oneTapIds,
            lang = lang,
            categoryExpanded = categoryExpanded,
            dhikrExpanded = dhikrExpanded,
            onCategoryExpandedChange = { categoryExpanded = it },
            onDhikrExpandedChange = { dhikrExpanded = it },
            onSelectCategory = { nextCat ->
                selectedCategory = nextCat
                categoryExpanded = false
            },
            onToggleAllDhikrs = {
                val allIds = categoryItems.map { it.id }.toSet()
                selectedDhikrIds = if (selectedDhikrIds.size == allIds.size && allIds.isNotEmpty()) {
                    emptySet()
                } else {
                    allIds
                }
            },
            onToggleDhikrId = { dhikrId ->
                selectedDhikrIds = if (dhikrId in selectedDhikrIds) {
                    selectedDhikrIds - dhikrId
                } else {
                    selectedDhikrIds + dhikrId
                }
            },
            onDismiss = onDismiss,
            onApply = {
                val allCategoryIds = categoryItems.map { it.id }
                val enabledIds = allCategoryIds.filter { it in selectedDhikrIds }
                val disabledIds = allCategoryIds.filterNot { it in selectedDhikrIds }
                onApply(enabledIds, disabledIds)
                onDismiss()
            },
            enableTestTags = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneTapCompleteSetupDialogCard(
    selectedCategory: DhikrCategory,
    categoryItems: List<DhikrItem>,
    categoryCounts: Map<DhikrCategory, Pair<Int, Int>>,
    selectedDhikrIds: Set<String>,
    oneTapEnabledIds: Set<String>,
    lang: AppLanguage,
    categoryExpanded: Boolean = false,
    dhikrExpanded: Boolean = false,
    forcedInlineCategoryMenu: Boolean? = null,
    forcedInlineDhikrMenu: Boolean? = null,
    onCategoryExpandedChange: (Boolean) -> Unit = {},
    onDhikrExpandedChange: (Boolean) -> Unit = {},
    onSelectCategory: (DhikrCategory) -> Unit = {},
    onToggleAllDhikrs: () -> Unit = {},
    onToggleDhikrId: (String) -> Unit = {},
    onDismiss: () -> Unit = {},
    onApply: () -> Unit = {},
    enableTestTags: Boolean = false,
    onTourElementBounds: ((String, Rect) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val activeCategoryOption = ONE_TAP_CATEGORY_OPTIONS.firstOrNull { it.category == selectedCategory }
        ?: ONE_TAP_CATEGORY_OPTIONS.first()
    val activeCatTint = categoryAccentColor(activeCategoryOption.category, palette)
    val activeCatLabel = DhikrTranslations.ui(
        "cat_${activeCategoryOption.category.id}",
        lang,
        activeCategoryOption.fallbackLabel,
    )
    val (catOnCount, catTotalCount) = categoryCounts[selectedCategory]
        ?: (categoryItems.count { it.id in oneTapEnabledIds } to categoryItems.size)
    val validSelectedIds = remember(categoryItems, selectedDhikrIds) {
        categoryItems.map { it.id }.filter { it in selectedDhikrIds }.toSet()
    }
    val allSelected = categoryItems.isNotEmpty() && validSelectedIds.size == categoryItems.size
    val allLabel = DhikrTranslations.ui("one_tap_all_label", lang, stringResource(R.string.one_tap_all_label))
    val selectPromptLabel = DhikrTranslations.ui(
        "one_tap_select_prompt",
        lang,
        stringResource(R.string.one_tap_select_prompt),
    )

    val inlineCatOpen = forcedInlineCategoryMenu == true
    val inlineDhikrOpen = forcedInlineDhikrMenu == true
    val useRealDropdowns = forcedInlineCategoryMenu == null && forcedInlineDhikrMenu == null

    ModalAlertDialogCard(
        modifier = modifier.then(if (enableTestTags) Modifier.testTag("one_tap_setup_dialog") else Modifier),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeText(
                        text = DhikrTranslations.ui(
                            "one_tap_dialog_title",
                            lang,
                            stringResource(R.string.one_tap_dialog_title),
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 15.sp,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Full, clearly visible translated instructions (never truncated)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = DhikrTranslations.ui(
                            "one_tap_dialog_subtitle",
                            lang,
                            stringResource(R.string.one_tap_dialog_subtitle),
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = palette.primaryText.copy(alpha = 0.9f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                // Dropdown 1: Category (Morning / Evening / Bedtime / After salah)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = DhikrTranslations.ui(
                            "one_tap_category_label",
                            lang,
                            stringResource(R.string.one_tap_category_label),
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.secondaryText,
                    )
                    if (useRealDropdowns) {
                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = onCategoryExpandedChange,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OneTapCategoryTrigger(
                                option = activeCategoryOption,
                                label = activeCatLabel,
                                iconTint = activeCatTint,
                                onCount = catOnCount,
                                totalCount = catTotalCount,
                                expanded = categoryExpanded,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .then(if (enableTestTags) Modifier.testTag("one_tap_category_dropdown") else Modifier),
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { onCategoryExpandedChange(false) },
                            ) {
                                ONE_TAP_CATEGORY_OPTIONS.forEach { option ->
                                    val optLabel = DhikrTranslations.ui(
                                        "cat_${option.category.id}",
                                        lang,
                                        option.fallbackLabel,
                                    )
                                    val (on, total) = categoryCounts[option.category] ?: (0 to 0)
                                    OneTapCategoryMenuRow(
                                        option = option,
                                        label = optLabel,
                                        iconTint = categoryAccentColor(option.category, palette),
                                        onCount = on,
                                        totalCount = total,
                                        selected = option.category == selectedCategory,
                                        onClick = { onSelectCategory(option.category) },
                                        modifier = if (enableTestTags) {
                                            Modifier.testTag("one_tap_cat_option_${option.category.id}")
                                        } else Modifier,
                                    )
                                }
                            }
                        }
                    } else {
                        OneTapCategoryTrigger(
                            option = activeCategoryOption,
                            label = activeCatLabel,
                            iconTint = activeCatTint,
                            onCount = catOnCount,
                            totalCount = catTotalCount,
                            expanded = inlineCatOpen,
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        onTourElementBounds?.invoke("category_trigger", coords.boundsInRoot())
                                    }
                                },
                        )
                        if (inlineCatOpen) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    ONE_TAP_CATEGORY_OPTIONS.forEach { option ->
                                        val optLabel = DhikrTranslations.ui(
                                            "cat_${option.category.id}",
                                            lang,
                                            option.fallbackLabel,
                                        )
                                        val (on, total) = categoryCounts[option.category] ?: (0 to 0)
                                        OneTapCategoryMenuRow(
                                            option = option,
                                            label = optLabel,
                                            iconTint = categoryAccentColor(option.category, palette),
                                            onCount = on,
                                            totalCount = total,
                                            selected = option.category == selectedCategory,
                                            onClick = {},
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                if (coords.isAttached) {
                                                    onTourElementBounds?.invoke(
                                                        "cat_option_${option.category.id}",
                                                        coords.boundsInRoot(),
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dropdown 2: Dhikr ("All" at top, followed by each individual dhikr)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = DhikrTranslations.ui(
                            "one_tap_dhikr_label",
                            lang,
                            stringResource(R.string.one_tap_dhikr_label),
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.secondaryText,
                    )
                    val singleSelectedDhikr = if (validSelectedIds.size == 1) {
                        categoryItems.firstOrNull { it.id in validSelectedIds }
                    } else null
                    val triggerTitle = when {
                        allSelected -> allLabel
                        singleSelectedDhikr != null -> DhikrTranslations.titleFor(
                            singleSelectedDhikr.id,
                            lang,
                            singleSelectedDhikr.title,
                        )
                        validSelectedIds.isEmpty() -> selectPromptLabel
                        else -> DhikrTranslations.uiFormat(
                            "one_tap_selected_count_fmt",
                            lang,
                            stringResource(R.string.one_tap_selected_count_fmt),
                            validSelectedIds.size,
                        )
                    }
                    val triggerBadgeText = when {
                        allSelected -> "$catTotalCount"
                        singleSelectedDhikr != null -> "${singleSelectedDhikr.targetCount}×"
                        else -> "${validSelectedIds.size}/$catTotalCount"
                    }
                    if (useRealDropdowns) {
                        ExposedDropdownMenuBox(
                            expanded = dhikrExpanded,
                            onExpandedChange = onDhikrExpandedChange,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OneTapDhikrTrigger(
                                isAll = allSelected,
                                isSingle = singleSelectedDhikr != null,
                                title = triggerTitle,
                                badgeText = triggerBadgeText,
                                expanded = dhikrExpanded,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .then(if (enableTestTags) Modifier.testTag("one_tap_dhikr_dropdown") else Modifier),
                            )
                            ExposedDropdownMenu(
                                expanded = dhikrExpanded,
                                onDismissRequest = { onDhikrExpandedChange(false) },
                                modifier = Modifier.heightIn(max = 280.dp),
                            ) {
                                OneTapDhikrMenuRow(
                                    isAll = true,
                                    title = allLabel,
                                    badgeText = "${validSelectedIds.size}/$catTotalCount",
                                    checked = allSelected,
                                    onClick = onToggleAllDhikrs,
                                    modifier = if (enableTestTags) {
                                        Modifier.testTag("one_tap_dhikr_option_all")
                                    } else Modifier,
                                )
                                HorizontalDivider(
                                    color = palette.divider.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                )
                                categoryItems.forEach { dhikr ->
                                    val dhikrTitle = DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title)
                                    OneTapDhikrMenuRow(
                                        isAll = false,
                                        title = dhikrTitle,
                                        badgeText = "${dhikr.targetCount}×",
                                        checked = dhikr.id in validSelectedIds,
                                        onClick = { onToggleDhikrId(dhikr.id) },
                                        modifier = if (enableTestTags) {
                                            Modifier.testTag("one_tap_dhikr_option_${dhikr.id}")
                                        } else Modifier,
                                    )
                                }
                            }
                        }
                    } else {
                        OneTapDhikrTrigger(
                            isAll = allSelected,
                            isSingle = singleSelectedDhikr != null,
                            title = triggerTitle,
                            badgeText = triggerBadgeText,
                            expanded = inlineDhikrOpen,
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        onTourElementBounds?.invoke("dhikr_trigger", coords.boundsInRoot())
                                    }
                                },
                        )
                        if (inlineDhikrOpen) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    OneTapDhikrMenuRow(
                                        isAll = true,
                                        title = allLabel,
                                        badgeText = "${validSelectedIds.size}/$catTotalCount",
                                        checked = allSelected,
                                        onClick = {},
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            if (coords.isAttached) {
                                                onTourElementBounds?.invoke("dhikr_option_all", coords.boundsInRoot())
                                            }
                                        },
                                    )
                                    HorizontalDivider(
                                        color = palette.divider.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                    )
                                    categoryItems.take(3).forEach { dhikr ->
                                        val dhikrTitle = DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title)
                                        OneTapDhikrMenuRow(
                                            isAll = false,
                                            title = dhikrTitle,
                                            badgeText = "${dhikr.targetCount}×",
                                            checked = dhikr.id in validSelectedIds,
                                            onClick = {},
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = if (enableTestTags) Modifier.testTag("one_tap_dialog_cancel_btn") else Modifier,
            ) {
                Text(
                    text = DhikrTranslations.ui("cancel_btn", lang, "Cancel"),
                    color = palette.secondaryText,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApply,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onTourElementBounds?.invoke("apply_button", coords.boundsInRoot())
                        }
                    }
                    .then(if (enableTestTags) Modifier.testTag("one_tap_dialog_apply_btn") else Modifier),
            ) {
                Text(
                    text = DhikrTranslations.ui(
                        "one_tap_apply_btn",
                        lang,
                        stringResource(R.string.one_tap_apply_btn),
                    ),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneTapCategoryTrigger(
    option: OneTapCategoryOption,
    label: String,
    iconTint: Color,
    onCount: Int,
    totalCount: Int,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.cardBg,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) palette.accent else palette.cardBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (onCount > 0) palette.accent.copy(alpha = 0.16f) else palette.subtleChipBg,
            ) {
                Text(
                    text = "$onCount/$totalCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (onCount > 0) palette.accent else palette.mutedText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }
    }
}

@Composable
private fun OneTapCategoryMenuRow(
    option: OneTapCategoryOption,
    label: String,
    iconTint: Color,
    onCount: Int,
    totalCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) palette.accent else palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$onCount/$totalCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onCount > 0) palette.accent else palette.mutedText,
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
        onClick = onClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneTapDhikrTrigger(
    isAll: Boolean,
    isSingle: Boolean,
    title: String,
    badgeText: String,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.cardBg,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) palette.accent else palette.cardBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = if (isAll || !isSingle) 0.2f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isSingle) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        maxLines = 1,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!isSingle) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.subtleChipBg,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.mutedText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }
    }
}

@Composable
private fun OneTapDhikrMenuRow(
    isAll: Boolean,
    title: String,
    badgeText: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                        checkedColor = palette.accent,
                        checkmarkColor = palette.onAccent,
                        uncheckedColor = palette.mutedText,
                    ),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (checked || isAll) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (checked) palette.accent else palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                )
            }
        },
        onClick = onClick,
        modifier = modifier,
    )
}
