package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

private val MANAGEABLE_CATEGORIES = listOf(
    Triple(DhikrCategory.MORNING, "Morning", Icons.Rounded.WbSunny),
    Triple(DhikrCategory.EVENING, "Evening", Icons.Rounded.Bedtime),
    Triple(DhikrCategory.BEDTIME, "Before bed", Icons.Rounded.AutoAwesome),
)

@Composable
fun ManageDhikrScreen(
    initialCategory: DhikrCategory,
    state: MainUiState,
    onBack: () -> Unit,
    onToggleDhikrEnabled: (String) -> Unit,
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
    ) -> Unit,
    onDeleteCustomDhikr: (Long) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = state.settings.selectedLanguage
    val safeInitial = if (initialCategory.includedInStreak) initialCategory else DhikrCategory.MORNING
    var selectedCategory by remember(safeInitial) { mutableStateOf(safeInitial) }
    var showAddDialog by remember { mutableStateOf(false) }

    val items = state.allManageableItemsFor(selectedCategory)
    val enabledCount = items.count { !state.settings.disabledDhikrIds.contains(it.id) }
    val hiddenCount = items.size - enabledCount
    val catLabel = DhikrTranslations.ui("cat_${selectedCategory.id}", lang, selectedCategory.shortTitle)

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
                    .padding(horizontal = 18.dp, vertical = 10.dp),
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
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DhikrTranslations.ui("manage_screen_title", lang, "Manage Dhikr"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                    )
                    Text(
                        text = DhikrTranslations.uiFormat("manage_counts_fmt", lang, "{0} active · {1} hidden · {2}", enabledCount, hiddenCount, catLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                }
            }

            // Top segmented period selector: Morning / Evening / Before bed
            PeriodSwitcherRow(
                selected = selectedCategory,
                lang = lang,
                onSelect = { selectedCategory = it },
                modifier = Modifier.padding(horizontal = 18.dp),
                tagPrefix = "manage_top_tab",
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 4.dp,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(items, key = { _, it -> "${selectedCategory.id}_${it.id}" }) { index, item ->
                    val enabled = !state.settings.disabledDhikrIds.contains(item.id)
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (enabled) 1f else 0.62f)
                            .testTag("manage_dhikr_row_${item.id}"),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                        onClick = { onToggleDhikrEnabled(item.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (enabled) palette.accent.copy(alpha = 0.22f)
                                        else Color(0x22FFFFFF)
                                    )
                                    .border(
                                        1.dp,
                                        if (enabled) palette.accent.copy(alpha = 0.55f) else palette.cardBorder,
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (enabled) palette.accent else palette.mutedText,
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = DhikrTranslations.titleFor(item.id, lang, item.title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (item.isCustom) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = palette.accent.copy(alpha = 0.22f),
                                        ) {
                                            Text(
                                                text = DhikrTranslations.ui("custom_badge", lang, "Custom"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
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
                                Text(
                                    text = "${DhikrTranslations.ui("recite_prefix", lang, "Recite")} ${item.targetCount}×" +
                                        if (item.reference.isNotBlank()) " · ${item.reference}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (item.isCustom) {
                                IconButton(
                                    onClick = {
                                        val rawId = item.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                                        if (rawId != null) onDeleteCustomDhikr(rawId)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete custom dhikr",
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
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
                    }
                }
            }

            // Bottom dock with Morning / Evening / Before bed switcher AND "+ Dhikr" button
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
                        onClick = { showAddDialog = true },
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
                            text = DhikrTranslations.uiFormat("add_dhikr_btn_fmt", lang, "Dhikr ({0})", catLabel),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.onAccent,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomDhikrEditorDialog(
            folders = state.folders,
            lang = lang,
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { folderId, title, arabic, translit, translat, benefits, ref, count ->
                onSaveCustomDhikr(
                    null,
                    folderId,
                    title,
                    arabic,
                    translit,
                    translat,
                    benefits,
                    ref,
                    count,
                    selectedCategory,
                )
                showAddDialog = false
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    .height(if (compact) 48.dp else 48.dp)
                    .testTag("${tagPrefix}_${cat.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) palette.onAccent else tint,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) palette.onAccent else palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
