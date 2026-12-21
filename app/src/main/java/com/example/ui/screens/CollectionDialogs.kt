package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.FolderIconHelper
import com.example.ui.theme.FolderPaletteColors
import com.example.ui.theme.LocalDhikrPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderEditorDialog(
    initial: CustomFolder? = null,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, iconKey: String, colorIndex: Int) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "star") }
    var colorIndex by remember { mutableIntStateOf(initial?.colorIndex ?: 0) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.cardBorder,
        focusedTextColor = palette.primaryText,
        unfocusedTextColor = palette.primaryText,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.secondaryText,
        cursorColor = palette.accent,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            AutoSizeText(
                text = if (initial == null) {
                    DhikrTranslations.ui("dialog_new_folder", lang, "New Collection Folder")
                } else {
                    DhikrTranslations.ui("dialog_edit_folder", lang, "Edit Folder")
                },
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText,
                maxLines = 2,
                minFontSize = 14.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(DhikrTranslations.ui("folder_name", lang, "Folder name")) },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(DhikrTranslations.ui("description_opt", lang, "Description (optional)")) },
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = DhikrTranslations.ui("choose_icon", lang, "Choose icon"),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val accent = FolderIconHelper.colorFor(colorIndex)
                    FolderIconHelper.choices.forEach { choice ->
                        val selected = iconKey == choice.key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.copy(alpha = 0.30f) else palette.subtleChipBg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) accent else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { iconKey = choice.key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = choice.icon,
                                contentDescription = choice.label,
                                tint = if (selected) accent else palette.secondaryText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Text(
                    text = DhikrTranslations.ui("choose_color", lang, "Choose accent color"),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FolderPaletteColors.forEachIndexed { idx, color ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (selected) 1f else 0.7f))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape,
                                )
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color(0xFF101828),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, description, iconKey, colorIndex)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.testTag("folder_save_button"),
            ) {
                Text(
                    if (initial == null) {
                        DhikrTranslations.ui("create_btn", lang, "Create")
                    } else {
                        DhikrTranslations.ui("save_btn", lang, "Save")
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDhikrEditorDialog(
    folders: List<CustomFolder>,
    defaultFolderId: Long? = null,
    initial: DhikrItem? = null,
    initialAssignedCategory: DhikrCategory? = null,
    initialIncludeInStreak: Boolean = initialAssignedCategory?.includedInStreak ?: false,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (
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
) {
    val palette = LocalDhikrPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var arabic by remember { mutableStateOf(initial?.arabic ?: "") }
    var transliteration by remember { mutableStateOf(initial?.transliteration ?: "") }
    var translation by remember { mutableStateOf(initial?.translation ?: "") }
    var benefits by remember { mutableStateOf(initial?.benefits ?: "") }
    var reference by remember { mutableStateOf(initial?.reference ?: "") }
    var targetText by remember { mutableStateOf((initial?.targetCount ?: 1).toString()) }
    var selectedFolderId by remember { mutableStateOf(initial?.folderId ?: defaultFolderId) }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    var assignedCategory by remember {
        mutableStateOf(
            initialAssignedCategory?.takeIf { it.includedInStreak }
        )
    }
    var includeInStreak by remember { mutableStateOf(initialIncludeInStreak) }

    val noFolderLabel = DhikrTranslations.ui("no_folder_general", lang, "No folder (General)")
    val selectedFolderName = folders.firstOrNull { it.id == selectedFolderId }?.name ?: noFolderLabel

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.cardBorder,
        focusedTextColor = palette.primaryText,
        unfocusedTextColor = palette.primaryText,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.secondaryText,
        cursorColor = palette.accent,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            AutoSizeText(
                text = if (initial == null) {
                    DhikrTranslations.ui("dialog_new_dhikr", lang, "Add Custom Dhikr / Dua")
                } else {
                    DhikrTranslations.ui("dialog_edit_dhikr", lang, "Edit Custom Dhikr")
                },
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText,
                maxLines = 2,
                minFontSize = 14.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(DhikrTranslations.ui("field_title", lang, "Title")) },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_title_input"),
                )

                ExposedDropdownMenuBox(
                    expanded = folderMenuExpanded,
                    onExpandedChange = { folderMenuExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedFolderName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(DhikrTranslations.ui("field_folder", lang, "Collection folder")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderMenuExpanded) },
                        colors = textFieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = folderMenuExpanded,
                        onDismissRequest = { folderMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(noFolderLabel) },
                            onClick = { selectedFolderId = null; folderMenuExpanded = false },
                        )
                        folders.forEach { folder ->
                            DropdownMenuItem(
                                text = { Text(folder.name) },
                                onClick = { selectedFolderId = folder.id; folderMenuExpanded = false },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text(DhikrTranslations.ui("field_arabic", lang, "Arabic text")) },
                    minLines = 2,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = transliteration,
                    onValueChange = { transliteration = it },
                    label = { Text(DhikrTranslations.ui("field_translit", lang, "Transliteration (complete)")) },
                    minLines = 2,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = { Text(DhikrTranslations.ui("field_translation", lang, "Translation (complete)")) },
                    minLines = 2,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = benefits,
                    onValueChange = { benefits = it },
                    label = { Text(DhikrTranslations.ui("field_benefits", lang, "Benefits / virtues (optional)")) },
                    minLines = 2,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { s -> targetText = s.filter { it.isDigit() } },
                        label = { Text(DhikrTranslations.ui("field_count", lang, "Count")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier.weight(0.35f),
                    )
                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text(DhikrTranslations.ui("field_source", lang, "Source (optional)")) },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.weight(0.65f),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (includeInStreak) palette.streakMorning.copy(alpha = 0.6f) else palette.cardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (includeInStreak) palette.streakMorning else palette.mutedText,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("include_in_streak_label", lang, "Include in daily streak"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                )
                                AutoSizeText(
                                    text = if (includeInStreak) {
                                        DhikrTranslations.ui("streak_on_hint", lang, "Counts toward selected daily list streak")
                                    } else {
                                        DhikrTranslations.ui("streak_off_hint", lang, "Recite freely without affecting streak")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText,
                                    maxLines = 2,
                                    minFontSize = 8.sp,
                                )
                            }
                            Switch(
                                checked = includeInStreak,
                                onCheckedChange = { checked ->
                                    includeInStreak = checked
                                    if (checked && assignedCategory == null) {
                                        assignedCategory = DhikrCategory.MORNING
                                    }
                                },
                                modifier = Modifier.testTag("custom_dhikr_streak_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.streakMorning,
                                ),
                            )
                        }

                        AutoSizeText(
                            text = DhikrTranslations.ui("assign_daily_list", lang, "Daily list (optional)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val listOptions: List<Pair<String, DhikrCategory?>> = listOf(
                                DhikrTranslations.ui("none_label", lang, "None") to null,
                                DhikrTranslations.ui("cat_morning", lang, "Morning") to DhikrCategory.MORNING,
                                DhikrTranslations.ui("cat_evening", lang, "Evening") to DhikrCategory.EVENING,
                                DhikrTranslations.ui("cat_bedtime", lang, "Bedtime") to DhikrCategory.BEDTIME,
                            )
                            listOptions.forEach { (label, cat) ->
                                val selected = assignedCategory == cat
                                Surface(
                                    onClick = {
                                        assignedCategory = cat
                                        if (cat == null) includeInStreak = false
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) palette.accent else palette.subtleChipBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) palette.accent else palette.cardBorder,
                                    ),
                                    modifier = Modifier.testTag("custom_dhikr_period_${cat?.id ?: "none"}"),
                                ) {
                                    AutoSizeText(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) palette.onAccent else palette.primaryText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        minFontSize = 8.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val count = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val effectiveInclude = if (assignedCategory == null) false else includeInStreak
                    onSave(
                        selectedFolderId,
                        title,
                        arabic,
                        transliteration,
                        translation,
                        benefits,
                        reference,
                        count,
                        assignedCategory,
                        effectiveInclude,
                    )
                },
                enabled = title.isNotBlank() || arabic.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.testTag("custom_dhikr_save_button"),
            ) {
                AutoSizeText(
                    text = if (initial == null) {
                        DhikrTranslations.ui("add_btn", lang, "Add")
                    } else {
                        DhikrTranslations.ui("save_btn", lang, "Save")
                    },
                    color = palette.onAccent,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AutoSizeText(
                    text = DhikrTranslations.ui("cancel_btn", lang, "Cancel"),
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}
