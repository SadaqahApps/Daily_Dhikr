package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppFontOption
import com.example.data.model.AppSettings
import com.example.data.model.FontTargetPage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.components.decodeSampledBitmap
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.theme.fontFamilyFor
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val DayContainerColorSwatches = listOf(
    null to "Theme",
    0xFFF7F3EA to "Ivory",
    0xFFF2E8D5 to "Sand",
    0xFFE5EFE4 to "Sage",
    0xFFE6EEF6 to "Mist",
    0xFFF5E9EE to "Blush",
    0xFF1A2A22 to "Forest",
    0xFF10132A to "Midnight",
)

private val NightContainerColorSwatches = listOf(
    null to "Theme",
    0xFF10132A to "Midnight",
    0xFF142219 to "Forest",
    0xFF0E1D2F to "Ocean",
    0xFF23152A to "Plum",
    0xFF2A1C12 to "Warm",
    0xFF1C1F24 to "Charcoal",
    0xFF000000 to "Black",
)

private val DayTextColorSwatches = listOf(
    null to "Default",
    0xFF142018 to "Forest",
    0xFF1E242B to "Charcoal",
    0xFF3A2418 to "Espresso",
    0xFF142A4A to "Navy",
    0xFF0E4D54 to "Deep Teal",
    0xFF5E1D2F to "Burgundy",
    0xFF3F1D5C to "Plum",
    0xFFFDFEFF to "White",
)

private val NightTextColorSwatches = listOf(
    null to "Default",
    0xFFFDFEFF to "White",
    0xFFFFF4DC to "Cream",
    0xFFCFE8FF to "Ice",
    0xFFC9F2DC to "Mint",
    0xFFFFD8A8 to "Gold",
    0xFFFBD1E3 to "Blush",
    0xFFD8D2FF to "Lilac",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemeScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalDhikrPalette.current
    val settings = state.settings
    val lang = settings.selectedLanguage
    val scope = rememberCoroutineScope()
    var moreExpanded by remember { mutableStateOf(false) }
    val activeContainerSwatches = if (palette.isDay) DayContainerColorSwatches else NightContainerColorSwatches
    val activeTextSwatches = if (palette.isLightContainer) DayTextColorSwatches else NightTextColorSwatches

    val morningPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = copyPickerImageToInternal(
                    context = context,
                    uri = uri,
                    prefix = "custom_bg_morning",
                    previousPath = settings.customBgMorningPath,
                )
                if (saved != null) {
                    onUpdateSettings { it.copy(customBgMorningPath = saved) }
                    onShowMessage(DhikrTranslations.ui("custom_bg_saved", lang, "Custom background updated"))
                } else {
                    onShowMessage(DhikrTranslations.ui("custom_bg_error", lang, "Could not load selected image"))
                }
            }
        }
    }

    val eveningPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = copyPickerImageToInternal(
                    context = context,
                    uri = uri,
                    prefix = "custom_bg_evening",
                    previousPath = settings.customBgEveningPath,
                )
                if (saved != null) {
                    onUpdateSettings { it.copy(customBgEveningPath = saved) }
                    onShowMessage(DhikrTranslations.ui("custom_bg_saved", lang, "Custom background updated"))
                } else {
                    onShowMessage(DhikrTranslations.ui("custom_bg_error", lang, "Could not load selected image"))
                }
            }
        }
    }

    val morningBmp by produceState<Bitmap?>(initialValue = null, settings.customBgMorningPath) {
        value = withContext(Dispatchers.IO) { decodeSampledBitmap(settings.customBgMorningPath, 480) }
    }
    val eveningBmp by produceState<Bitmap?>(initialValue = null, settings.customBgEveningPath) {
        value = withContext(Dispatchers.IO) { decodeSampledBitmap(settings.customBgEveningPath, 480) }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header bar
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
                                .testTag("custom_theme_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Navigate back",
                                tint = palette.primaryText,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("custom_theme_title", lang, "Custom Colors & Backgrounds"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.headerText,
                            maxLines = 2,
                            minFontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Live Preview Card
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = DhikrTranslations.ui("custom_preview_header", lang, "Live Preview"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.headerText,
                            )
                            Text(
                                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ArabicFont),
                                color = palette.primaryText,
                            )
                            if (!lang.hidesTranslationAndTransliteration) {
                                Text(
                                    text = "Subhanallahi wa bihamdih",
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = palette.translitText,
                                )
                                Text(
                                    text = DhikrTranslations.translationFor(
                                        "m_subhanallah_wabihamdihi",
                                        lang,
                                        "Glory and praise be to Allah",
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.wbwText,
                                )
                            }
                            Text(
                                text = "${DhikrTranslations.ui("container_opacity_label", lang, "Container opacity")}: ${(settings.customContainerAlpha * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText,
                            )
                        }
                    }
                }

                // Custom Background Photos (Morning & Evening)
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("custom_bg_section", lang, "Background Pictures"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.headerText,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BgPickerTile(
                                    label = DhikrTranslations.ui("morning_bg_label", lang, "Morning"),
                                    icon = Icons.Rounded.WbSunny,
                                    bitmap = morningBmp,
                                    fallbackRes = R.drawable.bg_day,
                                    hasCustom = !settings.customBgMorningPath.isNullOrBlank(),
                                    onPick = {
                                        morningPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemove = {
                                        settings.customBgMorningPath?.let { runCatching { File(it).delete() } }
                                        onUpdateSettings { it.copy(customBgMorningPath = null) }
                                    },
                                    uploadLabel = DhikrTranslations.ui("choose_photo_btn", lang, "Upload"),
                                    modifier = Modifier.weight(1f),
                                    testTag = "pick_morning_bg",
                                )
                                BgPickerTile(
                                    label = DhikrTranslations.ui("evening_bg_label", lang, "Evening"),
                                    icon = Icons.Rounded.NightlightRound,
                                    bitmap = eveningBmp,
                                    fallbackRes = R.drawable.bg_night,
                                    hasCustom = !settings.customBgEveningPath.isNullOrBlank(),
                                    onPick = {
                                        eveningPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemove = {
                                        settings.customBgEveningPath?.let { runCatching { File(it).delete() } }
                                        onUpdateSettings { it.copy(customBgEveningPath = null) }
                                    },
                                    uploadLabel = DhikrTranslations.ui("choose_photo_btn", lang, "Upload"),
                                    modifier = Modifier.weight(1f),
                                    testTag = "pick_evening_bg",
                                )
                            }
                        }
                    }
                }

                // Container Color & Transparency + Primary Text Color
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("container_colors_section", lang, "Containers & Text"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.headerText,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                )
                            }

                            ColorSwatchPickerRow(
                                title = DhikrTranslations.ui("container_color_label", lang, "Container color"),
                                swatches = activeContainerSwatches,
                                selectedHex = settings.customContainerColorHex,
                                onSelect = { hex -> onUpdateSettings { it.copy(customContainerColorHex = hex) } },
                            )

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AutoSizeText(
                                        text = DhikrTranslations.ui("container_opacity_label", lang, "Container opacity"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        minFontSize = 10.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AutoSizeText(
                                        text = "${(settings.customContainerAlpha * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                        maxLines = 1,
                                        minFontSize = 9.sp,
                                    )
                                }
                                Slider(
                                    value = settings.customContainerAlpha,
                                    onValueChange = { v -> onUpdateSettings { it.copy(customContainerAlpha = v) } },
                                    valueRange = 0.20f..1.0f,
                                    modifier = Modifier.testTag("container_opacity_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accent,
                                        activeTrackColor = palette.accent,
                                    ),
                                )
                            }

                            ColorSwatchPickerRow(
                                title = DhikrTranslations.ui("primary_text_color_label", lang, "Text color"),
                                swatches = activeTextSwatches,
                                selectedHex = settings.customPrimaryTextHex,
                                onSelect = { hex -> onUpdateSettings { it.copy(customPrimaryTextHex = hex) } },
                            )
                        }
                    }
                }

                // 5 Font Choices & Page Scope
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("font_choice_title", lang, "Font Style (5 Choices)"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.headerText,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppFontOption.entries.forEach { fontOpt ->
                                    val selected = settings.selectedFont == fontOpt
                                    Surface(
                                        onClick = { onUpdateSettings { it.copy(selectedFontKey = fontOpt.key) } },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.accent else palette.subtleChipBg,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 0.8.dp,
                                            color = if (selected) palette.accent else palette.cardBorder,
                                        ),
                                        modifier = Modifier.testTag("font_option_${fontOpt.key}"),
                                    ) {
                                        AutoSizeText(
                                            text = fontOpt.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = fontFamilyFor(fontOpt),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) palette.onAccent else palette.primaryText,
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = palette.divider)

                            Text(
                                text = DhikrTranslations.ui("font_apply_to_label", lang, "Apply font to pages"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryText,
                            )

                            val selectedPages = settings.fontTargetPages
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                FontTargetPage.entries.forEach { page ->
                                    val checked = if (page == FontTargetPage.ALL) {
                                        selectedPages.contains(FontTargetPage.ALL.key)
                                    } else {
                                        !selectedPages.contains(FontTargetPage.ALL.key) && selectedPages.contains(page.key)
                                    }
                                    val togglePage = {
                                        onUpdateSettings { cur ->
                                            val updated = if (page == FontTargetPage.ALL) {
                                                setOf(FontTargetPage.ALL.key)
                                            } else {
                                                val mutable = cur.fontTargetPages
                                                    .filter { it != FontTargetPage.ALL.key }
                                                    .toMutableSet()
                                                if (mutable.contains(page.key)) mutable.remove(page.key)
                                                else mutable.add(page.key)
                                                mutable.ifEmpty { setOf(FontTargetPage.ALL.key) }
                                            }
                                            cur.copy(fontTargetPages = updated)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = togglePage)
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { togglePage() },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = palette.accent,
                                                checkmarkColor = palette.onAccent,
                                                uncheckedColor = palette.secondaryText,
                                            ),
                                        )
                                        AutoSizeText(
                                            text = DhikrTranslations.ui("font_page_${page.key}", lang, page.label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.primaryText,
                                            maxLines = 1,
                                            minFontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable "More choices" arrow dropdown
                item {
                    val chevron by animateFloatAsState(
                        targetValue = if (moreExpanded) 180f else 0f,
                        label = "more_choices_chevron",
                    )
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("more_choices_card"),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { moreExpanded = !moreExpanded }
                                    .padding(vertical = 4.dp)
                                    .testTag("more_choices_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("more_choices_title", lang, "More choices"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.headerText,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = if (moreExpanded) "Collapse more choices" else "Expand more choices",
                                    tint = palette.secondaryText,
                                    modifier = Modifier.rotate(chevron),
                                )
                            }

                            AnimatedVisibility(
                                visible = moreExpanded,
                                enter = expandVertically(),
                                exit = shrinkVertically(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    HorizontalDivider(color = palette.divider)

                                    ColorSwatchPickerRow(
                                        title = DhikrTranslations.ui("secondary_text_color_label", lang, "Secondary text color"),
                                        swatches = activeTextSwatches,
                                        selectedHex = settings.customSecondaryTextHex,
                                        onSelect = { hex -> onUpdateSettings { it.copy(customSecondaryTextHex = hex) } },
                                    )
                                    ColorSwatchPickerRow(
                                        title = DhikrTranslations.ui("header_color_label", lang, "Header color"),
                                        swatches = activeTextSwatches,
                                        selectedHex = settings.customHeaderColorHex,
                                        onSelect = { hex -> onUpdateSettings { it.copy(customHeaderColorHex = hex) } },
                                    )
                                    ColorSwatchPickerRow(
                                        title = DhikrTranslations.ui("translit_color_label", lang, "Transliteration color"),
                                        swatches = activeTextSwatches,
                                        selectedHex = settings.customTranslitColorHex,
                                        onSelect = { hex -> onUpdateSettings { it.copy(customTranslitColorHex = hex) } },
                                    )
                                    ColorSwatchPickerRow(
                                        title = DhikrTranslations.ui("wbw_color_label", lang, "Word-by-word color"),
                                        swatches = activeTextSwatches,
                                        selectedHex = settings.customWbwColorHex,
                                        onSelect = { hex -> onUpdateSettings { it.copy(customWbwColorHex = hex) } },
                                    )

                                    HorizontalDivider(color = palette.divider)

                                    OutlinedButton(
                                        onClick = {
                                            settings.customBgMorningPath?.let { runCatching { File(it).delete() } }
                                            settings.customBgEveningPath?.let { runCatching { File(it).delete() } }
                                            onUpdateSettings {
                                                it.copy(
                                                    customBgMorningPath = null,
                                                    customBgEveningPath = null,
                                                    customContainerColorHex = null,
                                                    customContainerAlpha = 0.75f,
                                                    customPrimaryTextHex = null,
                                                    customSecondaryTextHex = null,
                                                    customHeaderColorHex = null,
                                                    customTranslitColorHex = null,
                                                    customWbwColorHex = null,
                                                    selectedFontKey = AppFontOption.DEFAULT.key,
                                                    fontTargetPages = setOf(FontTargetPage.ALL.key),
                                                )
                                            }
                                            onShowMessage(DhikrTranslations.ui("custom_reset_done", lang, "Custom appearance reset to default"))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("reset_custom_theme_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, palette.cardBorder),
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        AutoSizeText(
                                            text = DhikrTranslations.ui("reset_custom_theme_btn", lang, "Reset to Default"),
                                            color = palette.primaryText,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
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
}

@Composable
private fun BgPickerTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bitmap: Bitmap?,
    fallbackRes: Int,
    hasCustom: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    uploadLabel: String,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                .clickable(onClick = onPick)
                .testTag(testTag),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$label background preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = "$label default background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f)),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                AutoSizeText(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    minFontSize = 8.5.sp,
                )
            }
            if (hasCustom) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove custom $label background",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        Button(
            onClick = onPick,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
            ),
        ) {
            AutoSizeText(
                text = uploadLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.onAccent,
            )
        }
    }
}

@Composable
private fun ColorSwatchPickerRow(
    title: String,
    swatches: List<Pair<Long?, String>>,
    selectedHex: Long?,
    onSelect: (Long?) -> Unit,
) {
    val palette = LocalDhikrPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.primaryText,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            swatches.forEach { (hex, name) ->
                val selected = selectedHex == hex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(hex) }
                        .padding(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (hex != null) Color(hex) else palette.subtleChipBg)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) palette.accent else if (palette.isLightContainer) Color(0x44142018) else Color(0x66FFFFFF),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            val checkTint = when {
                                hex != null -> if (Color(hex).luminance() > 0.45f) Color(0xFF0E1420) else Color.White
                                palette.isLightContainer -> Color(0xFF0E1420)
                                else -> Color.White
                            }
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "$name selected",
                                tint = checkTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    AutoSizeText(
                        text = name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) palette.accent else palette.secondaryText,
                        maxLines = 1,
                        minFontSize = 7.5.sp,
                    )
                }
            }
        }
    }
}

private suspend fun copyPickerImageToInternal(
    context: Context,
    uri: Uri,
    prefix: String,
    previousPath: String?,
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val target = File(context.filesDir, "${prefix}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@runCatching null
        if (target.exists() && target.length() > 0L) {
            if (!previousPath.isNullOrBlank() && previousPath != target.absolutePath) {
                val prevFile = File(previousPath)
                if (prevFile.parentFile == context.filesDir && prevFile.exists()) {
                    runCatching { prevFile.delete() }
                }
            }
            target.absolutePath
        } else {
            runCatching { target.delete() }
            null
        }
    }.getOrNull()
}
