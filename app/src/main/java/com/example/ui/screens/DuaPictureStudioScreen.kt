package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.data.translations.TransliterationLocalizer
import com.example.ui.components.AutoSizeText
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DuaPictureStudioScreen(
    item: DhikrItem,
    language: AppLanguage,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalDhikrPalette.current
    val scope = rememberCoroutineScope()

    var selectedFrameIndex by remember { mutableIntStateOf(0) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Templates, 1 = Customize
    var selectedAspect by remember { mutableStateOf(ISLAMIC_FRAMES[0].defaultAspect) }
    var includeTitle by remember { mutableStateOf(true) }
    var includeTransliteration by remember { mutableStateOf(!language.hidesTranslationAndTransliteration) }
    var includeTranslation by remember { mutableStateOf(!language.hidesTranslationAndTransliteration) }
    var isExporting by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val selectedFrame = ISLAMIC_FRAMES[selectedFrameIndex]
    val displayTitle = remember(item, language) {
        if (item.isCustom) item.title else DhikrTranslations.titleFor(item.id, language, item.title)
    }
    val displayTransliteration = remember(item, language) {
        TransliterationLocalizer.localize(item.transliteration, language, item.arabic)
    }
    val displayTranslation = remember(item, language) {
        if (language.hidesTranslationAndTransliteration) {
            ""
        } else if (item.isCustom) {
            item.translation
        } else {
            DhikrTranslations.translationFor(item.id, language, item.translation)
        }
    }

    LaunchedEffect(
        selectedFrameIndex,
        selectedAspect,
        includeTitle,
        includeTransliteration,
        includeTranslation,
        item.id,
        language,
    ) {
        val prevW = if (selectedAspect == CardAspectRatio.SQUARE) 720 else 660
        val prevH = if (selectedAspect == CardAspectRatio.SQUARE) 720 else 880
        val rendered = withContext(Dispatchers.Default) {
            renderDuaCardBitmap(
                context = context,
                frame = selectedFrame,
                title = if (includeTitle) displayTitle else "",
                arabic = item.arabic,
                transliteration = if (includeTransliteration && !language.hidesTranslationAndTransliteration) displayTransliteration else "",
                translation = if (includeTranslation && !language.hidesTranslationAndTransliteration) displayTranslation else "",
                reference = DhikrTranslations.referenceFor(item.reference, language),
                targetCount = item.targetCount,
                dhikrId = item.id,
                lang = language,
                width = prevW,
                height = prevH,
            )
        }
        previewBitmap = rendered
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Compact Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("picture_studio_back_button"),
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
                        text = DhikrTranslations.ui("picture_studio_title", language, "Create Image"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 14.sp,
                    )
                    AutoSizeText(
                        text = "${DhikrTranslations.ui(selectedFrame.nameKey, language, selectedFrame.defaultName)}  ·  ${selectedAspect.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryText,
                        maxLines = 1,
                        minFontSize = 10.sp,
                    )
                }
            }

            // Centered Live Preview Area (fits both 1:1 and 3:4 cleanly on any phone/foldable)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f)
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = selectedAspect.ratio
                val fittedW = minOf(maxWidth, maxHeight * ratio)
                val fittedH = fittedW / ratio
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    color = Color(selectedFrame.bgTop),
                    modifier = Modifier
                        .size(width = fittedW, height = fittedH)
                        .testTag("picture_studio_preview"),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CircularProgressIndicator(
                                color = palette.accent,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            }

            // Tab Bar: Templates | Customize
            Surface(
                color = palette.cardBg.copy(alpha = 0.88f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        StudioTabButton(
                            label = DhikrTranslations.ui("studio_tab_templates", language, "Templates"),
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_tab_templates"),
                        )
                        StudioTabButton(
                            label = DhikrTranslations.ui("studio_tab_customize", language, "Customize"),
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_tab_customize"),
                        )
                    }
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

                    if (activeTab == 0) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("picture_studio_frame_grid"),
                        ) {
                            itemsIndexed(ISLAMIC_FRAMES, key = { _, frame -> frame.id }) { index, frame ->
                                val isSelected = index == selectedFrameIndex
                                val frameName = DhikrTranslations.ui(frame.nameKey, language, frame.defaultName)
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) palette.accent else palette.cardBorder.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable {
                                            selectedFrameIndex = index
                                            selectedAspect = frame.defaultAspect
                                        }
                                        .testTag("frame_option_${index + 1}"),
                                ) {
                                    FrameThumbnailTile(frame = frame, contentDescription = frameName)

                                    // Aspect ratio chip bottom-left
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0x99000000),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                    ) {
                                        AutoSizeText(
                                            text = frame.defaultAspect.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            minFontSize = 8.sp,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }

                                    // Selected checkmark badge top-right
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = palette.onAccent,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Aspect ratio picker
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("studio_aspect_label", language, "Image Ratio"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 10.sp,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AspectChoiceChip(
                                        title = "${DhikrTranslations.ui("studio_aspect_square", language, "Square")}  1:1",
                                        selected = selectedAspect == CardAspectRatio.SQUARE,
                                        onClick = { selectedAspect = CardAspectRatio.SQUARE },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("aspect_ratio_square"),
                                    )
                                    AspectChoiceChip(
                                        title = "${DhikrTranslations.ui("studio_aspect_portrait", language, "Portrait")}  3:4",
                                        selected = selectedAspect == CardAspectRatio.PORTRAIT,
                                        onClick = { selectedAspect = CardAspectRatio.PORTRAIT },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("aspect_ratio_portrait"),
                                    )
                                }
                            }

                            HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))

                            // Content toggles
                            StudioToggleRow(
                                label = DhikrTranslations.ui("include_title_toggle", language, "Include title"),
                                checked = includeTitle,
                                onCheckedChange = { includeTitle = it },
                                testTag = "toggle_include_title",
                            )
                            if (!language.hidesTranslationAndTransliteration && displayTransliteration.isNotBlank()) {
                                StudioToggleRow(
                                    label = DhikrTranslations.ui("include_translit_toggle", language, "Include transliteration"),
                                    checked = includeTransliteration,
                                    onCheckedChange = { includeTransliteration = it },
                                    testTag = "toggle_include_translit",
                                )
                            }
                            if (!language.hidesTranslationAndTransliteration && displayTranslation.isNotBlank()) {
                                StudioToggleRow(
                                    label = DhikrTranslations.ui("include_translation_toggle", language, "Include translation"),
                                    checked = includeTranslation,
                                    onCheckedChange = { includeTranslation = it },
                                    testTag = "toggle_include_translation",
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))

                    // Bottom Action Bar: Wide Share pill + Square Save to Gallery button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            enabled = !isExporting,
                            onClick = {
                                isExporting = true
                                scope.launch {
                                    val success = withContext(Dispatchers.IO) {
                                        val bmp = renderDuaCardBitmap(
                                            context = context,
                                            frame = selectedFrame,
                                            title = if (includeTitle) displayTitle else "",
                                            arabic = item.arabic,
                                            transliteration = if (includeTransliteration && !language.hidesTranslationAndTransliteration) displayTransliteration else "",
                                            translation = if (includeTranslation && !language.hidesTranslationAndTransliteration) displayTranslation else "",
                                            reference = DhikrTranslations.referenceFor(item.reference, language),
                                            targetCount = item.targetCount,
                                            dhikrId = item.id,
                                            lang = language,
                                            width = selectedAspect.exportW,
                                            height = selectedAspect.exportH,
                                        )
                                        shareDuaCardBitmap(context, bmp, displayTitle)
                                    }
                                    isExporting = false
                                    if (!success) {
                                        onShowMessage(
                                            DhikrTranslations.ui(
                                                "image_share_err_msg",
                                                language,
                                                "Could not share image. Please try again.",
                                            ),
                                        )
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("share_dua_image_button"),
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    color = palette.onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AutoSizeText(
                                text = DhikrTranslations.ui("share_image_btn", language, "Share"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.onAccent,
                                maxLines = 1,
                                minFontSize = 11.sp,
                            )
                        }

                        Surface(
                            onClick = {
                                if (!isExporting) {
                                    isExporting = true
                                    scope.launch {
                                        val success = withContext(Dispatchers.IO) {
                                            val bmp = renderDuaCardBitmap(
                                                context = context,
                                                frame = selectedFrame,
                                                title = if (includeTitle) displayTitle else "",
                                                arabic = item.arabic,
                                                transliteration = if (includeTransliteration && !language.hidesTranslationAndTransliteration) displayTransliteration else "",
                                                translation = if (includeTranslation && !language.hidesTranslationAndTransliteration) displayTranslation else "",
                                                reference = DhikrTranslations.referenceFor(item.reference, language),
                                                targetCount = item.targetCount,
                                                dhikrId = item.id,
                                                lang = language,
                                                width = selectedAspect.exportW,
                                                height = selectedAspect.exportH,
                                            )
                                            saveDuaCardToGallery(context, bmp, item.id)
                                        }
                                        isExporting = false
                                        onShowMessage(
                                            if (success) {
                                                DhikrTranslations.ui(
                                                    "image_saved_msg",
                                                    language,
                                                    "Image saved to your Gallery",
                                                )
                                            } else {
                                                DhikrTranslations.ui(
                                                    "image_save_err_msg",
                                                    language,
                                                    "Could not save image. Please try again.",
                                                )
                                            },
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardBgElevated,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("save_dua_image_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = DhikrTranslations.ui("save_gallery_btn", language, "Save to Gallery"),
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Spacer(Modifier.height(10.dp))
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) palette.accent else palette.secondaryText,
            maxLines = 1,
            minFontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (selected) palette.accent else Color.Transparent)
        )
    }
}

@Composable
private fun AspectChoiceChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDhikrPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.accent else palette.cardBgElevated,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            AutoSizeText(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) palette.onAccent else palette.primaryText,
                maxLines = 1,
                minFontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StudioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.primaryText,
            maxLines = 1,
            minFontSize = 11.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun FrameThumbnailTile(
    frame: IslamicFramePreset,
    contentDescription: String,
) {
    Image(
        painter = painterResource(id = frame.artworkRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
}
