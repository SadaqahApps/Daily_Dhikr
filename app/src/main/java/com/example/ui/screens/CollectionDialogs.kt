package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import com.example.data.model.FlatFolderEntry
import com.example.data.model.FolderHierarchy
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.FolderIconHelper
import com.example.ui.components.FolderArtworkIcon
import com.example.ui.theme.FolderPaletteColors
import com.example.ui.theme.LocalDhikrPalette

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FolderEditorDialog(
    initial: CustomFolder? = null,
    allFolders: List<CustomFolder> = emptyList(),
    defaultParentFolderId: Long? = null,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "star") }
    var colorIndex by remember { mutableIntStateOf(initial?.colorIndex ?: 0) }
    var selectedParentId by remember { mutableStateOf(initial?.parentFolderId ?: defaultParentFolderId) }
    var parentMenuExpanded by remember { mutableStateOf(false) }

    val parentCandidates = remember(allFolders, initial?.id) {
        FolderHierarchy.flattenTree(allFolders, excludeSubtreeOfId = initial?.id)
    }
    val rootLabel = DhikrTranslations.ui("root_folder_label", lang, "Top level (no parent)")
    val selectedParentLabel = parentCandidates.firstOrNull { it.folder.id == selectedParentId }?.pathLabel ?: rootLabel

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
            FolderEditorTitle(
                text = if (initial == null) {
                    DhikrTranslations.ui("dialog_new_folder", lang, "New Collection Folder")
                } else {
                    DhikrTranslations.ui("dialog_edit_folder", lang, "Edit Folder")
                },
            )
        },
        text = {
            FolderEditorBody(
                name = name,
                onNameChange = { name = it },
                description = description,
                onDescriptionChange = { description = it },
                iconKey = iconKey,
                onIconKeyChange = { iconKey = it },
                colorIndex = colorIndex,
                onColorIndexChange = { colorIndex = it },
                selectedParentLabel = selectedParentLabel,
                parentCandidates = parentCandidates,
                parentMenuExpanded = parentMenuExpanded,
                onParentMenuExpandedChange = { parentMenuExpanded = it },
                rootLabel = rootLabel,
                onSelectParentId = { selectedParentId = it },
                textFieldColors = textFieldColors,
                lang = lang,
                enableTestTags = true,
            )
        },
        confirmButton = {
            FolderEditorConfirmButton(
                enabled = name.isNotBlank(),
                label = if (initial == null) {
                    DhikrTranslations.ui("create_btn", lang, "Create")
                } else {
                    DhikrTranslations.ui("save_btn", lang, "Save")
                },
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, description, iconKey, colorIndex, selectedParentId)
                    }
                },
                modifier = Modifier.testTag("folder_save_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FolderEditorDialogCard(
    titleText: String,
    name: String,
    description: String = "",
    iconKey: String = "star",
    colorIndex: Int = 0,
    allFolders: List<CustomFolder> = emptyList(),
    selectedParentId: Long? = null,
    lang: AppLanguage = AppLanguage.ENGLISH,
    confirmLabel: String = DhikrTranslations.ui("create_btn", lang, "Create"),
    modifier: Modifier = Modifier,
    confirmButtonModifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val parentCandidates = remember(allFolders) { FolderHierarchy.flattenTree(allFolders) }
    val rootLabel = DhikrTranslations.ui("root_folder_label", lang, "Top level (no parent)")
    val selectedParentLabel = parentCandidates.firstOrNull { it.folder.id == selectedParentId }?.pathLabel ?: rootLabel
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.cardBorder,
        focusedTextColor = palette.primaryText,
        unfocusedTextColor = palette.primaryText,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.secondaryText,
        cursorColor = palette.accent,
    )

    ModalAlertDialogCard(
        modifier = modifier,
        title = { FolderEditorTitle(text = titleText) },
        text = {
            FolderEditorBody(
                name = name,
                onNameChange = {},
                description = description,
                onDescriptionChange = {},
                iconKey = iconKey,
                onIconKeyChange = {},
                colorIndex = colorIndex,
                onColorIndexChange = {},
                selectedParentLabel = selectedParentLabel,
                parentCandidates = parentCandidates,
                parentMenuExpanded = false,
                onParentMenuExpandedChange = {},
                rootLabel = rootLabel,
                onSelectParentId = {},
                textFieldColors = textFieldColors,
                lang = lang,
                readOnlyInputs = true,
                enableTestTags = false,
            )
        },
        confirmButton = {
            FolderEditorConfirmButton(
                enabled = name.isNotBlank(),
                label = confirmLabel,
                onClick = {},
                modifier = confirmButtonModifier,
            )
        },
        dismissButton = {
            TextButton(onClick = {}) {
                Text(DhikrTranslations.ui("cancel_btn", lang, "Cancel"), color = palette.secondaryText)
            }
        },
    )
}

@Composable
private fun FolderEditorTitle(text: String) {
    val palette = LocalDhikrPalette.current
    AutoSizeText(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = palette.primaryText,
        maxLines = 2,
        minFontSize = 14.sp,
    )
}

@Composable
private fun FolderEditorConfirmButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
        ),
        modifier = modifier,
    ) {
        Text(label)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FolderEditorBody(
    name: String,
    onNameChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    iconKey: String,
    onIconKeyChange: (String) -> Unit,
    colorIndex: Int,
    onColorIndexChange: (Int) -> Unit,
    selectedParentLabel: String,
    parentCandidates: List<FlatFolderEntry>,
    parentMenuExpanded: Boolean,
    onParentMenuExpandedChange: (Boolean) -> Unit,
    rootLabel: String,
    onSelectParentId: (Long?) -> Unit,
    textFieldColors: androidx.compose.material3.TextFieldColors,
    lang: AppLanguage,
    readOnlyInputs: Boolean = false,
    enableTestTags: Boolean = true,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("folder_name", lang, "Folder name")) },
            singleLine = true,
            colors = textFieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (enableTestTags) Modifier.testTag("folder_name_input") else Modifier),
        )
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("description_opt", lang, "Description (optional)")) },
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
        )

        if (parentCandidates.isNotEmpty()) {
            ExposedDropdownMenuBox(
                expanded = parentMenuExpanded,
                onExpandedChange = onParentMenuExpandedChange,
            ) {
                OutlinedTextField(
                    value = selectedParentLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(DhikrTranslations.ui("parent_folder_label", lang, "Parent folder")) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentMenuExpanded) },
                    colors = textFieldColors,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .then(if (enableTestTags) Modifier.testTag("folder_parent_dropdown") else Modifier),
                )
                ExposedDropdownMenu(
                    expanded = parentMenuExpanded,
                    onDismissRequest = { onParentMenuExpandedChange(false) },
                ) {
                    DropdownMenuItem(
                        text = { Text(rootLabel) },
                        onClick = { onSelectParentId(null); onParentMenuExpandedChange(false) },
                    )
                    parentCandidates.forEach { entry ->
                        val prefix = if (entry.depth > 0) "└ ".padStart(entry.depth * 2 + 2, ' ') else ""
                        DropdownMenuItem(
                            text = { Text("$prefix${entry.folder.name}") },
                            onClick = { onSelectParentId(entry.folder.id); onParentMenuExpandedChange(false) },
                        )
                    }
                }
            }
        }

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
            val pickerChoices = FolderIconHelper.choices + listOfNotNull(FolderIconHelper.legacyPickerChoice(iconKey))
            val selectedChoiceKey = FolderIconHelper.pickerChoiceKey(iconKey)
            pickerChoices.forEach { choice ->
                val selected = if (choice.key.startsWith("art_")) {
                    selectedChoiceKey == choice.key
                } else {
                    iconKey == choice.key
                }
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
                        .clickable { onIconKeyChange(choice.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    FolderArtworkIcon(key = choice.key, contentDescription = choice.label, modifier = Modifier.size(30.dp), tint = if (selected) accent else palette.secondaryText)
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
                        .clickable { onColorIndexChange(idx) },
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
}

@Composable
fun ModalAlertDialogCard(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    text: @Composable BoxScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val palette = LocalDhikrPalette.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.cardBgElevated.copy(alpha = 1f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Box(modifier = Modifier.padding(bottom = 16.dp)) {
                title()
            }
            Box(
                modifier = Modifier.weight(1f, fill = false),
                content = text,
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDhikrEditorDialog(
    folders: List<CustomFolder>,
    defaultFolderId: Long? = null,
    initialFolderIds: Set<Long>? = null,
    initial: DhikrItem? = null,
    initialAssignedCategory: DhikrCategory? = null,
    initialIncludeInStreak: Boolean = initialAssignedCategory?.includedInStreak ?: false,
    lang: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (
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
) {
    val palette = LocalDhikrPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var arabic by remember { mutableStateOf(initial?.arabic ?: "") }
    var transliteration by remember { mutableStateOf(initial?.transliteration ?: "") }
    var translation by remember { mutableStateOf(initial?.translation ?: "") }
    var benefits by remember { mutableStateOf(initial?.benefits ?: "") }
    var reference by remember { mutableStateOf(initial?.reference ?: "") }
    var targetText by remember { mutableStateOf((initial?.targetCount ?: 1).toString()) }
    var selectedFolderIds by remember {
        mutableStateOf(
            initialFolderIds ?: setOfNotNull(initial?.folderId ?: defaultFolderId)
        )
    }
    var assignedCategory by remember {
        mutableStateOf(
            initialAssignedCategory?.takeIf { it.includedInStreak }
        )
    }
    var includeInStreak by remember { mutableStateOf(initialIncludeInStreak) }

    val flatFolders = remember(folders) { FolderHierarchy.flattenTree(folders) }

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
            CustomDhikrEditorTitle(
                text = if (initial == null) {
                    DhikrTranslations.ui("dialog_new_dhikr", lang, "Add Custom Dhikr / Dua")
                } else {
                    DhikrTranslations.ui("dialog_edit_dhikr", lang, "Edit Custom Dhikr")
                },
            )
        },
        text = {
            CustomDhikrEditorBody(
                title = title,
                onTitleChange = { title = it },
                arabic = arabic,
                onArabicChange = { arabic = it },
                transliteration = transliteration,
                onTransliterationChange = { transliteration = it },
                translation = translation,
                onTranslationChange = { translation = it },
                benefits = benefits,
                onBenefitsChange = { benefits = it },
                targetText = targetText,
                onTargetTextChange = { s -> targetText = s.filter { it.isDigit() } },
                reference = reference,
                onReferenceChange = { reference = it },
                flatFolders = flatFolders,
                selectedFolderIds = selectedFolderIds,
                onToggleFolderId = { folderId ->
                    selectedFolderIds = if (folderId in selectedFolderIds) {
                        selectedFolderIds - folderId
                    } else {
                        selectedFolderIds + folderId
                    }
                },
                assignedCategory = assignedCategory,
                includeInStreak = includeInStreak,
                onToggleStreak = { checked ->
                    includeInStreak = checked
                    if (checked && assignedCategory == null) {
                        assignedCategory = DhikrCategory.MORNING
                    }
                },
                onSelectCategory = { cat ->
                    assignedCategory = cat
                    if (cat == null) includeInStreak = false
                },
                textFieldColors = textFieldColors,
                lang = lang,
                enableTestTags = true,
            )
        },
        confirmButton = {
            CustomDhikrEditorConfirmButton(
                enabled = title.isNotBlank() || arabic.isNotBlank(),
                label = if (initial == null) {
                    DhikrTranslations.ui("add_btn", lang, "Add")
                } else {
                    DhikrTranslations.ui("save_btn", lang, "Save")
                },
                onClick = {
                    val count = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val effectiveInclude = if (assignedCategory == null) false else includeInStreak
                    onSave(
                        selectedFolderIds,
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
                modifier = Modifier.testTag("custom_dhikr_save_button"),
            )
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

@Composable
fun CustomDhikrEditorDialogCard(
    title: String,
    arabic: String,
    transliteration: String = "",
    translation: String = "",
    benefits: String = "",
    reference: String = "",
    targetText: String = "1",
    folders: List<CustomFolder> = emptyList(),
    selectedFolderIds: Set<Long> = emptySet(),
    assignedCategory: DhikrCategory? = DhikrCategory.MORNING,
    includeInStreak: Boolean = true,
    lang: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier,
    confirmButtonModifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    val flatFolders = remember(folders) { FolderHierarchy.flattenTree(folders) }
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.cardBorder,
        focusedTextColor = palette.primaryText,
        unfocusedTextColor = palette.primaryText,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.secondaryText,
        cursorColor = palette.accent,
    )

    ModalAlertDialogCard(
        modifier = modifier,
        title = {
            CustomDhikrEditorTitle(
                text = DhikrTranslations.ui("dialog_new_dhikr", lang, "Add Custom Dhikr / Dua"),
            )
        },
        text = {
            CustomDhikrEditorBody(
                title = title,
                onTitleChange = {},
                arabic = arabic,
                onArabicChange = {},
                transliteration = transliteration,
                onTransliterationChange = {},
                translation = translation,
                onTranslationChange = {},
                benefits = benefits,
                onBenefitsChange = {},
                targetText = targetText,
                onTargetTextChange = {},
                reference = reference,
                onReferenceChange = {},
                flatFolders = flatFolders,
                selectedFolderIds = selectedFolderIds,
                onToggleFolderId = {},
                assignedCategory = assignedCategory,
                includeInStreak = includeInStreak,
                onToggleStreak = {},
                onSelectCategory = {},
                textFieldColors = textFieldColors,
                lang = lang,
                readOnlyInputs = true,
                enableTestTags = false,
            )
        },
        confirmButton = {
            CustomDhikrEditorConfirmButton(
                enabled = title.isNotBlank() || arabic.isNotBlank(),
                label = DhikrTranslations.ui("add_btn", lang, "Add"),
                onClick = {},
                modifier = confirmButtonModifier,
            )
        },
        dismissButton = {
            TextButton(onClick = {}) {
                AutoSizeText(
                    text = DhikrTranslations.ui("cancel_btn", lang, "Cancel"),
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

@Composable
private fun CustomDhikrEditorTitle(text: String) {
    val palette = LocalDhikrPalette.current
    AutoSizeText(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = palette.primaryText,
        maxLines = 2,
        minFontSize = 14.sp,
    )
}

@Composable
private fun CustomDhikrEditorConfirmButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
        ),
        modifier = modifier,
    ) {
        AutoSizeText(
            text = label,
            color = palette.onAccent,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomDhikrEditorBody(
    title: String,
    onTitleChange: (String) -> Unit,
    arabic: String,
    onArabicChange: (String) -> Unit,
    transliteration: String,
    onTransliterationChange: (String) -> Unit,
    translation: String,
    onTranslationChange: (String) -> Unit,
    benefits: String,
    onBenefitsChange: (String) -> Unit,
    targetText: String,
    onTargetTextChange: (String) -> Unit,
    reference: String,
    onReferenceChange: (String) -> Unit,
    flatFolders: List<FlatFolderEntry>,
    selectedFolderIds: Set<Long>,
    onToggleFolderId: (Long) -> Unit,
    assignedCategory: DhikrCategory?,
    includeInStreak: Boolean,
    onToggleStreak: (Boolean) -> Unit,
    onSelectCategory: (DhikrCategory?) -> Unit,
    textFieldColors: androidx.compose.material3.TextFieldColors,
    lang: AppLanguage,
    readOnlyInputs: Boolean = false,
    enableTestTags: Boolean = true,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("field_title", lang, "Title")) },
            singleLine = true,
            colors = textFieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (enableTestTags) Modifier.testTag("custom_dhikr_title_input") else Modifier),
        )

        if (flatFolders.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AutoSizeText(
                    text = DhikrTranslations.ui("field_folders_multi", lang, "Collection folders (select any)"),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    flatFolders.forEach { entry ->
                        val folder = entry.folder
                        val isSelected = folder.id in selectedFolderIds
                        val folderColor = FolderIconHelper.colorFor(folder.colorIndex)
                        Surface(
                            onClick = { onToggleFolderId(folder.id) },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) folderColor.copy(alpha = 0.22f) else palette.subtleChipBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) folderColor else palette.cardBorder,
                            ),
                            modifier = if (enableTestTags) Modifier.testTag("custom_dhikr_folder_chip_${folder.id}") else Modifier,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = folderColor,
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    FolderArtworkIcon(key = folder.iconKey, contentDescription = null, tint = folderColor, modifier = Modifier.size(14.dp))
                                }
                                AutoSizeText(
                                    text = if (entry.depth > 0) entry.pathLabel else folder.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = palette.primaryText,
                                    minFontSize = 8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = arabic,
            onValueChange = onArabicChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("field_arabic", lang, "Arabic text")) },
            minLines = 2,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = transliteration,
            onValueChange = onTransliterationChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("field_translit", lang, "Transliteration (complete)")) },
            minLines = 2,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = translation,
            onValueChange = onTranslationChange,
            readOnly = readOnlyInputs,
            label = { Text(DhikrTranslations.ui("field_translation", lang, "Translation (complete)")) },
            minLines = 2,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = benefits,
            onValueChange = onBenefitsChange,
            readOnly = readOnlyInputs,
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
                onValueChange = onTargetTextChange,
                readOnly = readOnlyInputs,
                label = { Text(DhikrTranslations.ui("field_count", lang, "Count")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = textFieldColors,
                modifier = Modifier.weight(0.35f),
            )
            OutlinedTextField(
                value = reference,
                onValueChange = onReferenceChange,
                readOnly = readOnlyInputs,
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
                        onCheckedChange = onToggleStreak,
                        modifier = if (enableTestTags) Modifier.testTag("custom_dhikr_streak_switch") else Modifier,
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
                            onClick = { onSelectCategory(cat) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) palette.accent else palette.subtleChipBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.accent else palette.cardBorder,
                            ),
                            modifier = if (enableTestTags) Modifier.testTag("custom_dhikr_period_${cat?.id ?: "none"}") else Modifier,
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
}
