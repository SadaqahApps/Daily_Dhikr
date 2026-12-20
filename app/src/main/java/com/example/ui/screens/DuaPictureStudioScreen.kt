package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class CardAspectRatio(val label: String, val ratio: Float, val exportW: Int, val exportH: Int) {
    SQUARE("1:1", 1f, 1080, 1080),
    PORTRAIT("3:4", 3f / 4f, 1080, 1440),
}

private enum class FrameMotif {
    ARTWORK,
    GOLDEN_DUSK,
    SAPPHIRE_SANCTUARY,
    MISTY_FAJR,
    OBSIDIAN_LANTERN,
    ROSE_COURTYARD,
    TEAL_MOSAIC,
    SANDSTONE_SCROLL,
}

private data class IslamicFramePreset(
    val id: String,
    val nameKey: String,
    val defaultName: String,
    val motif: FrameMotif,
    val defaultAspect: CardAspectRatio,
    @DrawableRes val artworkRes: Int? = null,
    val bgTop: Int,
    val bgMid: Int,
    val bgBottom: Int,
    val glowColor: Int,
    val silhouetteColor: Int,
    val framePrimary: Int,
    val frameSecondary: Int,
    val titleColor: Int,
    val arabicColor: Int,
    val bodyColor: Int,
    val mutedColor: Int,
    val isDark: Boolean,
    val topInsetFactor: Float = 0.14f,
    val bottomInsetFactor: Float = 0.16f,
    val sideInsetFactor: Float = 0.12f,
)

private val ISLAMIC_FRAMES: List<IslamicFramePreset> = listOf(
    // 5 Scenic Original Generated Artworks
    IslamicFramePreset(
        id = "amber_arch",
        nameKey = "frame_1",
        defaultName = "Amber Arch",
        motif = FrameMotif.ARTWORK,
        defaultAspect = CardAspectRatio.PORTRAIT,
        artworkRes = R.drawable.img_frame_amber_arch,
        bgTop = 0xFFF5E9D6.toInt(),
        bgMid = 0xFFFBF5EC.toInt(),
        bgBottom = 0xFFDAB98E.toInt(),
        glowColor = 0x44FFFFFF.toInt(),
        silhouetteColor = 0xFF9F7A52.toInt(),
        framePrimary = 0xFFB07B45.toInt(),
        frameSecondary = 0x66B07B45.toInt(),
        titleColor = 0xFF7D4F24.toInt(),
        arabicColor = 0xFF281A10.toInt(),
        bodyColor = 0xFF473221.toInt(),
        mutedColor = 0xFF6B503A.toInt(),
        isDark = false,
        topInsetFactor = 0.21f,
        bottomInsetFactor = 0.21f,
        sideInsetFactor = 0.16f,
    ),
    IslamicFramePreset(
        id = "emerald_mihrab",
        nameKey = "frame_2",
        defaultName = "Emerald Mihrab",
        motif = FrameMotif.ARTWORK,
        defaultAspect = CardAspectRatio.PORTRAIT,
        artworkRes = R.drawable.img_frame_emerald_mihrab,
        bgTop = 0xFF0E4738.toInt(),
        bgMid = 0xFFF6F2E9.toInt(),
        bgBottom = 0xFF174F3F.toInt(),
        glowColor = 0x3362C29E.toInt(),
        silhouetteColor = 0xFF0B3529.toInt(),
        framePrimary = 0xFFC59B4E.toInt(),
        frameSecondary = 0x66C59B4E.toInt(),
        titleColor = 0xFF0E5341.toInt(),
        arabicColor = 0xFF132620.toInt(),
        bodyColor = 0xFF2C423B.toInt(),
        mutedColor = 0xFF4D665E.toInt(),
        isDark = false,
        topInsetFactor = 0.22f,
        bottomInsetFactor = 0.21f,
        sideInsetFactor = 0.17f,
    ),
    IslamicFramePreset(
        id = "moonlit_night",
        nameKey = "frame_3",
        defaultName = "Moonlit Night",
        motif = FrameMotif.ARTWORK,
        defaultAspect = CardAspectRatio.PORTRAIT,
        artworkRes = R.drawable.img_frame_moonlit_night,
        bgTop = 0xFF0B1C38.toInt(),
        bgMid = 0xFF102A4F.toInt(),
        bgBottom = 0xFF081427.toInt(),
        glowColor = 0x3386BFFF.toInt(),
        silhouetteColor = 0xFF071122.toInt(),
        framePrimary = 0xFF9ACCE2.toInt(),
        frameSecondary = 0x669ACCE2.toInt(),
        titleColor = 0xFFCCE7F5.toInt(),
        arabicColor = 0xFFFFFFFF.toInt(),
        bodyColor = 0xFFD9E9F5.toInt(),
        mutedColor = 0xFFA2C2DA.toInt(),
        isDark = true,
        topInsetFactor = 0.21f,
        bottomInsetFactor = 0.21f,
        sideInsetFactor = 0.16f,
    ),
    IslamicFramePreset(
        id = "olive_botanical",
        nameKey = "frame_4",
        defaultName = "Olive Botanical",
        motif = FrameMotif.ARTWORK,
        defaultAspect = CardAspectRatio.SQUARE,
        artworkRes = R.drawable.img_frame_olive_botanical,
        bgTop = 0xFFF7F4EC.toInt(),
        bgMid = 0xFFFAF8F2.toInt(),
        bgBottom = 0xFFEAE5D6.toInt(),
        glowColor = 0x44FFFFFF.toInt(),
        silhouetteColor = 0xFF5D6F4B.toInt(),
        framePrimary = 0xFF556B45.toInt(),
        frameSecondary = 0x557C916A.toInt(),
        titleColor = 0xFF3E5230.toInt(),
        arabicColor = 0xFF1E2618.toInt(),
        bodyColor = 0xFF394430.toInt(),
        mutedColor = 0xFF5F6B54.toInt(),
        isDark = false,
        topInsetFactor = 0.17f,
        bottomInsetFactor = 0.18f,
        sideInsetFactor = 0.15f,
    ),
    IslamicFramePreset(
        id = "dawn_horizon",
        nameKey = "frame_5",
        defaultName = "Dawn Horizon",
        motif = FrameMotif.ARTWORK,
        defaultAspect = CardAspectRatio.SQUARE,
        artworkRes = R.drawable.img_frame_dawn_horizon,
        bgTop = 0xFFDCE1F1.toInt(),
        bgMid = 0xFFF6EFEA.toInt(),
        bgBottom = 0xFFE8C9B5.toInt(),
        glowColor = 0x55FFF4E8.toInt(),
        silhouetteColor = 0xFFB08D7C.toInt(),
        framePrimary = 0xFF9C7268.toInt(),
        frameSecondary = 0x66B59388.toInt(),
        titleColor = 0xFF6B4743.toInt(),
        arabicColor = 0xFF281D21.toInt(),
        bodyColor = 0xFF47373B.toInt(),
        mutedColor = 0xFF6D585C.toInt(),
        isDark = false,
        topInsetFactor = 0.18f,
        bottomInsetFactor = 0.21f,
        sideInsetFactor = 0.13f,
    ),

    // 7 Cohesive Original Painterly Atmospheric Canvas Templates
    IslamicFramePreset(
        id = "golden_dusk",
        nameKey = "frame_6",
        defaultName = "Golden Dusk",
        motif = FrameMotif.GOLDEN_DUSK,
        defaultAspect = CardAspectRatio.SQUARE,
        bgTop = 0xFFB8C7DC.toInt(),
        bgMid = 0xFFF7E4D4.toInt(),
        bgBottom = 0xFFDFA97C.toInt(),
        glowColor = 0x88FFF6DC.toInt(),
        silhouetteColor = 0x668C5A44.toInt(),
        framePrimary = 0xFFA66B3C.toInt(),
        frameSecondary = 0x55C89265.toInt(),
        titleColor = 0xFF6F3E1E.toInt(),
        arabicColor = 0xFF261812.toInt(),
        bodyColor = 0xFF4A3124.toInt(),
        mutedColor = 0xFF72513E.toInt(),
        isDark = false,
        topInsetFactor = 0.14f,
        bottomInsetFactor = 0.19f,
    ),
    IslamicFramePreset(
        id = "sapphire_sanctuary",
        nameKey = "frame_7",
        defaultName = "Sapphire Sanctuary",
        motif = FrameMotif.SAPPHIRE_SANCTUARY,
        defaultAspect = CardAspectRatio.PORTRAIT,
        bgTop = 0xFF0E254B.toInt(),
        bgMid = 0xFF1A3E6E.toInt(),
        bgBottom = 0xFF09162D.toInt(),
        glowColor = 0x4485B9F8.toInt(),
        silhouetteColor = 0xAA061022.toInt(),
        framePrimary = 0xFFBCD9F7.toInt(),
        frameSecondary = 0x5594BBE6.toInt(),
        titleColor = 0xFFD6E9FF.toInt(),
        arabicColor = 0xFFFFFFFF.toInt(),
        bodyColor = 0xFFDCEAF8.toInt(),
        mutedColor = 0xFFA3BFE0.toInt(),
        isDark = true,
        topInsetFactor = 0.19f,
        bottomInsetFactor = 0.20f,
    ),
    IslamicFramePreset(
        id = "misty_fajr",
        nameKey = "frame_8",
        defaultName = "Misty Fajr",
        motif = FrameMotif.MISTY_FAJR,
        defaultAspect = CardAspectRatio.SQUARE,
        bgTop = 0xFFC5DBD8.toInt(),
        bgMid = 0xFFEDF3F1.toInt(),
        bgBottom = 0xFFB8CECA.toInt(),
        glowColor = 0x77FFFFFF.toInt(),
        silhouetteColor = 0x4D587872.toInt(),
        framePrimary = 0xFF3E6A63.toInt(),
        frameSecondary = 0x445D8B83.toInt(),
        titleColor = 0xFF28504A.toInt(),
        arabicColor = 0xFF152926.toInt(),
        bodyColor = 0xFF2E4944.toInt(),
        mutedColor = 0xFF53706B.toInt(),
        isDark = false,
        topInsetFactor = 0.14f,
        bottomInsetFactor = 0.18f,
    ),
    IslamicFramePreset(
        id = "obsidian_lantern",
        nameKey = "frame_9",
        defaultName = "Obsidian Lantern",
        motif = FrameMotif.OBSIDIAN_LANTERN,
        defaultAspect = CardAspectRatio.PORTRAIT,
        bgTop = 0xFF162127.toInt(),
        bgMid = 0xFF1D292F.toInt(),
        bgBottom = 0xFF0D1418.toInt(),
        glowColor = 0x4DECB865.toInt(),
        silhouetteColor = 0xAA0A1013.toInt(),
        framePrimary = 0xFFE5BC6C.toInt(),
        frameSecondary = 0x55E5BC6C.toInt(),
        titleColor = 0xFFF2D492.toInt(),
        arabicColor = 0xFFFFF8E8.toInt(),
        bodyColor = 0xFFDADFE2.toInt(),
        mutedColor = 0xFFABA99E.toInt(),
        isDark = true,
        topInsetFactor = 0.19f,
        bottomInsetFactor = 0.16f,
    ),
    IslamicFramePreset(
        id = "rose_courtyard",
        nameKey = "frame_10",
        defaultName = "Rose Courtyard",
        motif = FrameMotif.ROSE_COURTYARD,
        defaultAspect = CardAspectRatio.SQUARE,
        bgTop = 0xFFF2DDE2.toInt(),
        bgMid = 0xFFFCF6F7.toInt(),
        bgBottom = 0xFFE4C5CE.toInt(),
        glowColor = 0x66FFFFFF.toInt(),
        silhouetteColor = 0x449B6878.toInt(),
        framePrimary = 0xFF915768.toInt(),
        frameSecondary = 0x4DA87584.toInt(),
        titleColor = 0xFF6B3445.toInt(),
        arabicColor = 0xFF28161C.toInt(),
        bodyColor = 0xFF4A2F38.toInt(),
        mutedColor = 0xFF765660.toInt(),
        isDark = false,
        topInsetFactor = 0.15f,
        bottomInsetFactor = 0.16f,
    ),
    IslamicFramePreset(
        id = "teal_mosaic",
        nameKey = "frame_11",
        defaultName = "Teal Mosaic",
        motif = FrameMotif.TEAL_MOSAIC,
        defaultAspect = CardAspectRatio.PORTRAIT,
        bgTop = 0xFF0A4942.toInt(),
        bgMid = 0xFF105E54.toInt(),
        bgBottom = 0xFF07322D.toInt(),
        glowColor = 0x3365D4B8.toInt(),
        silhouetteColor = 0x44041F1C.toInt(),
        framePrimary = 0xFFE6C87F.toInt(),
        frameSecondary = 0x5575C7B2.toInt(),
        titleColor = 0xFFF4DFA5.toInt(),
        arabicColor = 0xFFFFFCF3.toInt(),
        bodyColor = 0xFFD9EDE7.toInt(),
        mutedColor = 0xFF9CC8BC.toInt(),
        isDark = true,
        topInsetFactor = 0.15f,
        bottomInsetFactor = 0.17f,
    ),
    IslamicFramePreset(
        id = "sandstone_scroll",
        nameKey = "frame_12",
        defaultName = "Sandstone Scroll",
        motif = FrameMotif.SANDSTONE_SCROLL,
        defaultAspect = CardAspectRatio.SQUARE,
        bgTop = 0xFFF3E6D1.toInt(),
        bgMid = 0xFFFAF3E6.toInt(),
        bgBottom = 0xFFDEC39D.toInt(),
        glowColor = 0x55FFFFFF.toInt(),
        silhouetteColor = 0x55A77F50.toInt(),
        framePrimary = 0xFF8E633A.toInt(),
        frameSecondary = 0x4DB08B63.toInt(),
        titleColor = 0xFF6B4523.toInt(),
        arabicColor = 0xFF281A0E.toInt(),
        bodyColor = 0xFF47321E.toInt(),
        mutedColor = 0xFF72573D.toInt(),
        isDark = false,
        topInsetFactor = 0.15f,
        bottomInsetFactor = 0.19f,
    ),
)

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
        if (language.hidesTranslationAndTransliteration) "" else item.transliteration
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
                reference = item.reference,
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
                AutoSizeText(
                    text = DhikrTranslations.ui("picture_studio_title", language, "Create Image"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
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
                                            reference = item.reference,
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
                                                reference = item.reference,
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
    if (frame.artworkRes != null) {
        Image(
            painter = painterResource(id = frame.artworkRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(frame.bgTop),
                        Color(frame.bgMid),
                        Color(frame.bgBottom),
                    ),
                ),
            )
            // Soft central light bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(frame.glowColor), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.width * 0.65f,
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.5f, size.height * 0.42f),
            )
            // Horizon dunes / hills for landscape motifs
            val silColor = Color(frame.silhouetteColor)
            val lineColor = Color(frame.framePrimary)
            when (frame.motif) {
                FrameMotif.GOLDEN_DUSK, FrameMotif.MISTY_FAJR, FrameMotif.SANDSTONE_SCROLL -> {
                    val hill = ComposePath().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.78f)
                        quadraticTo(size.width * 0.35f, size.height * 0.66f, size.width * 0.72f, size.height * 0.79f)
                        quadraticTo(size.width * 0.90f, size.height * 0.84f, size.width, size.height * 0.75f)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(hill, color = silColor)
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.45f),
                        topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                        size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                FrameMotif.SAPPHIRE_SANCTUARY -> {
                    val arch = ComposePath().apply {
                        moveTo(size.width * 0.14f, size.height * 0.45f)
                        quadraticTo(size.width * 0.14f, size.height * 0.16f, size.width * 0.5f, size.height * 0.08f)
                        quadraticTo(size.width * 0.86f, size.height * 0.16f, size.width * 0.86f, size.height * 0.45f)
                    }
                    drawPath(arch, color = lineColor.copy(alpha = 0.75f), style = Stroke(width = 1.4.dp.toPx()))
                    drawCircle(color = lineColor, radius = 6.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.24f))
                    drawCircle(color = Color(frame.bgTop), radius = 5.dp.toPx(), center = Offset(size.width * 0.5f + 2.5.dp.toPx(), size.height * 0.225f))
                    // Distant silhouette dome
                    drawCircle(color = silColor, radius = size.width * 0.2f, center = Offset(size.width * 0.5f, size.height * 0.96f))
                }

                FrameMotif.OBSIDIAN_LANTERN -> {
                    drawLine(
                        color = lineColor.copy(alpha = 0.8f),
                        start = Offset(size.width * 0.5f, 0f),
                        end = Offset(size.width * 0.5f, size.height * 0.18f),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = 0.9f),
                        radius = 4.dp.toPx(),
                        center = Offset(size.width * 0.5f, size.height * 0.21f),
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.55f),
                        topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                        size = Size(size.width - 12.dp.toPx(), size.height - 12.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.1.dp.toPx()),
                    )
                }

                else -> {
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.7f),
                        topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                        size = Size(size.width - 12.dp.toPx(), size.height - 12.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = 0.8f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(size.width * 0.5f, 14.dp.toPx()),
                    )
                }
            }
        }
    }
}

private fun renderDuaCardBitmap(
    context: Context,
    frame: IslamicFramePreset,
    title: String,
    arabic: String,
    transliteration: String,
    translation: String,
    reference: String,
    targetCount: Int,
    dhikrId: String = "",
    lang: AppLanguage,
    width: Int,
    height: Int,
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val s = width / 1080f

    // 1. Background: either full-bleed scenic artwork (center-cropped cleanly) or painterly atmospheric canvas
    if (frame.artworkRes != null) {
        val art = runCatching { BitmapFactory.decodeResource(context.resources, frame.artworkRes) }.getOrNull()
        if (art != null) {
            drawCenterCrop(canvas, art, width, height)
            art.recycle()
        } else {
            drawGradientBackground(canvas, frame, width, height)
        }
        // Subtle soft veil inside text safe center so typography is razor-sharp even across varied ratios
        val veilColor = if (frame.isDark) 0x3A0A1B33.toInt() else 0x38FFFDF8.toInt()
        val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f,
                height * 0.48f,
                width * 0.54f,
                veilColor,
                0x00000000,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veilPaint)
    } else {
        drawGradientBackground(canvas, frame, width, height)
        drawAtmosphericCanvasMotif(canvas, frame, width, height, s)
    }

    // 2. Typography setup
    val arabicTypeface = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
        ?: Typeface.SERIF
    val headingTypeface = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull()
        ?: Typeface.SERIF
    val bodyTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
        ?: Typeface.SANS_SERIF

    val sideInset = width * frame.sideInsetFactor
    val contentLeft = sideInset.toInt()
    val contentWidth = (width - sideInset * 2f).toInt().coerceAtLeast(100)
    val topSafeY = height * frame.topInsetFactor
    val watermarkReserveY = height * (1f - frame.bottomInsetFactor)
    val availableHeight = (watermarkReserveY - topSafeY).coerceAtLeast(180f * s)

    // 3. Measure & auto-scale all text blocks to guarantee zero clipping
    var titleSize = 33f * s
    var arabicSize = if (height > width) 62f * s else 54f * s
    var translitSize = 24f * s
    var translationSize = 26f * s
    var refSize = 21f * s

    val reciteText = when {
        dhikrId == "m_la_ilaha_10" -> DhikrTranslations.ui("tahlil_recite_range", lang, "Recite 10× or 100×")
        targetCount > 1 -> DhikrTranslations.uiFormat("recite_count_label", lang, "Recite {0}×", targetCount)
        else -> DhikrTranslations.ui("recite_once", lang, "Recite once")
    }
    val footerMeta = buildString {
        if (reference.isNotBlank()) append(reference.trim())
        if (reference.isNotBlank() && reciteText.isNotBlank()) append("  •  ")
        append(reciteText)
    }

    var titleLayout: StaticLayout? = null
    lateinit var arabicLayout: StaticLayout
    var translitLayout: StaticLayout? = null
    var translationLayout: StaticLayout? = null
    lateinit var metaLayout: StaticLayout
    var totalBlockHeight = 0f

    var gapTitleArabic = 24f * s
    var gapArabicTranslit = 22f * s
    var gapTranslitTranslation = 16f * s
    var gapBeforeMeta = 26f * s
    var dividerGap = 20f * s

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.frameSecondary
        strokeWidth = 2f * s
    }
    val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.framePrimary
        style = Paint.Style.FILL
    }

    for (attempt in 0 until 16) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.titleColor
            textSize = titleSize
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.arabicColor
            textSize = arabicSize
            typeface = arabicTypeface
        }
        val translitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.mutedColor
            textSize = translitSize
            typeface = Typeface.create(bodyTypeface, Typeface.ITALIC)
        }
        val transPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.bodyColor
            textSize = translationSize
            typeface = bodyTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.titleColor
            textSize = refSize
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.02f
        }

        titleLayout = if (title.isNotBlank()) buildCenteredLayout(title, titlePaint, contentWidth, 1.18f) else null
        arabicLayout = buildCenteredLayout(arabic, arabicPaint, contentWidth, 1.48f)
        translitLayout = if (transliteration.isNotBlank()) {
            buildCenteredLayout(transliteration, translitPaint, contentWidth, 1.32f)
        } else null
        translationLayout = if (translation.isNotBlank()) {
            buildCenteredLayout(translation, transPaint, contentWidth, 1.35f)
        } else null
        metaLayout = buildCenteredLayout(footerMeta, metaPaint, contentWidth, 1.2f)

        totalBlockHeight = (titleLayout?.let { it.height + gapTitleArabic } ?: 0f) + arabicLayout.height
        if (translitLayout != null || translationLayout != null) {
            totalBlockHeight += dividerGap + gapArabicTranslit * 0.7f
        }
        if (translitLayout != null) totalBlockHeight += translitLayout.height
        if (translitLayout != null && translationLayout != null) totalBlockHeight += gapTranslitTranslation
        if (translationLayout != null) totalBlockHeight += translationLayout.height
        totalBlockHeight += gapBeforeMeta + metaLayout.height

        if (totalBlockHeight <= availableHeight) break

        val factor = (availableHeight / totalBlockHeight).coerceIn(0.76f, 0.92f)
        titleSize = (titleSize * factor).coerceAtLeast(16f * s)
        arabicSize = (arabicSize * factor).coerceAtLeast(21f * s)
        translitSize = (translitSize * factor).coerceAtLeast(13f * s)
        translationSize = (translationSize * factor).coerceAtLeast(14f * s)
        refSize = (refSize * factor).coerceAtLeast(12f * s)
        gapTitleArabic *= 0.9f
        gapArabicTranslit *= 0.9f
        gapTranslitTranslation *= 0.9f
        gapBeforeMeta *= 0.9f
        dividerGap *= 0.9f
    }

    // 4. Draw text vertically centered within the safe area
    var y = topSafeY + ((availableHeight - totalBlockHeight) / 2f).coerceAtLeast(0f)

    titleLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height + gapTitleArabic
    }

    drawLayout(canvas, arabicLayout, contentLeft.toFloat(), y)
    y += arabicLayout.height

    if (translitLayout != null || translationLayout != null) {
        y += dividerGap * 0.5f
        val midX = width / 2f
        val lineHalf = 86f * s
        canvas.drawLine(midX - lineHalf, y, midX + lineHalf, y, dividerPaint)
        drawEightPointStar(canvas, midX, y, 8.5f * s, accentFill)
        y += dividerGap * 0.5f + gapArabicTranslit * 0.7f
    }

    translitLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height + if (translationLayout != null) gapTranslitTranslation else 0f
    }

    translationLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height
    }

    y += gapBeforeMeta
    drawLayout(canvas, metaLayout, contentLeft.toFloat(), y)

    // 5. Small bottom-center Daily Dhikr logo & watermark
    drawBottomWatermark(context, canvas, frame, width, height, bodyTypeface, s)

    return bitmap
}

private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
    val srcAspect = src.width.toFloat() / src.height.toFloat()
    val dstAspect = dstW.toFloat() / dstH.toFloat()
    val srcRect = if (srcAspect > dstAspect) {
        val cropW = (src.height * dstAspect).toInt()
        val left = (src.width - cropW) / 2
        Rect(left, 0, left + cropW, src.height)
    } else {
        val cropH = (src.width / dstAspect).toInt()
        val top = (src.height - cropH) / 2
        Rect(0, top, src.width, top + cropH)
    }
    val dstRect = Rect(0, 0, dstW, dstH)
    canvas.drawBitmap(src, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
}

private fun drawGradientBackground(canvas: Canvas, frame: IslamicFramePreset, width: Int, height: Int) {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(frame.bgTop, frame.bgMid, frame.bgBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f, height * 0.42f, width * 0.65f,
            frame.glowColor, 0x00000000,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
}

private fun drawAtmosphericCanvasMotif(
    canvas: Canvas,
    frame: IslamicFramePreset,
    width: Int,
    height: Int,
    s: Float,
) {
    val cx = width / 2f
    val outer = RectF(46f * s, 46f * s, width - 46f * s, height - 46f * s)
    val inner = RectF(68f * s, 68f * s, width - 68f * s, height - 68f * s)

    val primary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.framePrimary
        style = Paint.Style.STROKE
        strokeWidth = 3f * s
    }
    val secondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.frameSecondary
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * s
    }
    val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.framePrimary
        style = Paint.Style.FILL
    }
    val silPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.silhouetteColor
        style = Paint.Style.FILL
    }

    when (frame.motif) {
        FrameMotif.GOLDEN_DUSK, FrameMotif.MISTY_FAJR, FrameMotif.SANDSTONE_SCROLL -> {
            // Soft rolling layered hills/dunes along bottom horizon
            val hillBack = Path().apply {
                moveTo(0f, height.toFloat())
                lineTo(0f, height * 0.80f)
                quadTo(width * 0.28f, height * 0.72f, width * 0.62f, height * 0.82f)
                quadTo(width * 0.85f, height * 0.88f, width.toFloat(), height * 0.77f)
                lineTo(width.toFloat(), height.toFloat())
                close()
            }
            canvas.drawPath(hillBack, silPaint)
            val frontSil = Paint(silPaint).apply { alpha = (silPaint.alpha * 1.35f).toInt().coerceAtMost(255) }
            val hillFront = Path().apply {
                moveTo(0f, height.toFloat())
                lineTo(0f, height * 0.89f)
                quadTo(width * 0.42f, height * 0.82f, width * 0.78f, height * 0.90f)
                quadTo(width * 0.92f, height * 0.93f, width.toFloat(), height * 0.86f)
                lineTo(width.toFloat(), height.toFloat())
                close()
            }
            canvas.drawPath(hillFront, frontSil)
            canvas.drawRoundRect(outer, 34f * s, 34f * s, secondary)
            drawEightPointStar(canvas, cx, outer.top + 32f * s, 11f * s, accentFill)
        }

        FrameMotif.SAPPHIRE_SANCTUARY -> {
            canvas.drawRoundRect(outer, 36f * s, 36f * s, secondary)
            val arch = Path().apply {
                val left = inner.left + 20f * s
                val right = inner.right - 20f * s
                val shoulderY = inner.top + 190f * s
                moveTo(left, shoulderY)
                quadTo(left, inner.top + 52f * s, cx, inner.top - 4f * s)
                quadTo(right, inner.top + 52f * s, right, shoulderY)
                lineTo(right, inner.bottom - 18f * s)
                lineTo(left, inner.bottom - 18f * s)
                close()
            }
            canvas.drawPath(arch, primary)
            drawCrescent(canvas, cx, inner.top + 78f * s, 26f * s, accentFill, frame.bgTop)
            drawEightPointStar(canvas, cx + 38f * s, inner.top + 60f * s, 8f * s, accentFill)
            drawEightPointStar(canvas, cx - 120f * s, inner.top + 96f * s, 5f * s, accentFill)
            drawEightPointStar(canvas, cx + 135f * s, inner.top + 112f * s, 5f * s, accentFill)
            // Soft bottom mosque dome silhouette
            val dome = Path().apply {
                moveTo(0f, height.toFloat())
                lineTo(0f, height * 0.90f)
                lineTo(cx - 140f * s, height * 0.90f)
                cubicTo(cx - 130f * s, height * 0.80f, cx - 36f * s, height * 0.78f, cx, height * 0.75f)
                cubicTo(cx + 36f * s, height * 0.78f, cx + 130f * s, height * 0.80f, cx + 140f * s, height * 0.90f)
                lineTo(width.toFloat(), height * 0.90f)
                lineTo(width.toFloat(), height.toFloat())
                close()
            }
            canvas.drawPath(dome, silPaint)
        }

        FrameMotif.OBSIDIAN_LANTERN -> {
            canvas.drawRoundRect(outer, 36f * s, 36f * s, primary)
            canvas.drawRoundRect(inner, 28f * s, 28f * s, secondary)
            canvas.drawLine(cx, outer.top, cx, inner.top + 38f * s, primary)
            val lantern = Path().apply {
                moveTo(cx - 12f * s, inner.top + 38f * s)
                lineTo(cx + 12f * s, inner.top + 38f * s)
                lineTo(cx + 28f * s, inner.top + 62f * s)
                lineTo(cx + 22f * s, inner.top + 104f * s)
                lineTo(cx, inner.top + 122f * s)
                lineTo(cx - 22f * s, inner.top + 104f * s)
                lineTo(cx - 28f * s, inner.top + 62f * s)
                close()
            }
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, inner.top + 80f * s, 110f * s,
                    0x55F0BC65.toInt(), 0x00000000,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, inner.top + 80f * s, 110f * s, glow)
            canvas.drawPath(lantern, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66F2C978.toInt() })
            canvas.drawPath(lantern, primary)
            canvas.drawCircle(cx, inner.top + 80f * s, 7f * s, accentFill)
        }

        FrameMotif.ROSE_COURTYARD, FrameMotif.TEAL_MOSAIC -> {
            canvas.drawRoundRect(outer, 38f * s, 38f * s, primary)
            canvas.drawRoundRect(inner, 30f * s, 30f * s, secondary)
            val inset = 22f * s
            drawCornerRosette(canvas, outer.left + inset, outer.top + inset, 16f * s, primary, accentFill)
            drawCornerRosette(canvas, outer.right - inset, outer.top + inset, 16f * s, primary, accentFill)
            drawCornerRosette(canvas, outer.left + inset, outer.bottom - inset, 16f * s, primary, accentFill)
            drawCornerRosette(canvas, outer.right - inset, outer.bottom - inset, 16f * s, primary, accentFill)
            drawEightPointStar(canvas, cx, outer.top + 22f * s, 13f * s, accentFill)
            drawEightPointStar(canvas, cx, outer.bottom - 22f * s, 10f * s, accentFill)
        }

        FrameMotif.ARTWORK -> Unit
    }
}

private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
    val p = Path()
    val innerR = r * 0.48f
    for (i in 0 until 16) {
        val angle = (i * PI / 8.0) - (PI / 2.0)
        val radius = if (i % 2 == 0) r else innerR
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    canvas.drawPath(p, paint)
}

private fun drawCornerRosette(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    stroke: Paint,
    fill: Paint,
) {
    canvas.drawCircle(cx, cy, r, stroke)
    drawEightPointStar(canvas, cx, cy, r * 0.72f, fill)
}

private fun drawCrescent(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    r: Float,
    paint: Paint,
    cutoutColor: Int,
) {
    canvas.drawCircle(cx, cy, r, paint)
    val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cutoutColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx + r * 0.34f, cy - r * 0.14f, r * 0.82f, cutout)
}

private fun buildCenteredLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    lineSpacingMultiplier: Float,
): StaticLayout {
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(0f, lineSpacingMultiplier)
        .setIncludePad(false)
        .build()
}

private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
}

private fun drawBottomWatermark(
    context: Context,
    canvas: Canvas,
    frame: IslamicFramePreset,
    width: Int,
    height: Int,
    bodyTypeface: Typeface,
    s: Float,
) {
    val label = "Daily Dhikr"
    val centerY = height - if (height > width) 104f * s else 86f * s
    val pillColor = if (frame.isDark) 0x88071422.toInt() else 0xA8FFFFFF.toInt()
    val textColor = if (frame.isDark) 0xF0FFFFFF.toInt() else 0xFF23302B.toInt()

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 21f * s
        typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        letterSpacing = 0.04f
    }
    val logoSize = 36f * s
    val gap = 10f * s
    val textWidth = labelPaint.measureText(label)
    val contentW = logoSize + gap + textWidth
    val padH = 18f * s
    val padV = 10f * s
    val pillRect = RectF(
        width / 2f - contentW / 2f - padH,
        centerY - logoSize / 2f - padV,
        width / 2f + contentW / 2f + padH,
        centerY + logoSize / 2f + padV,
    )
    canvas.drawRoundRect(
        pillRect,
        pillRect.height() / 2f,
        pillRect.height() / 2f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillColor },
    )

    val startX = width / 2f - contentW / 2f
    val logoCx = startX + logoSize / 2f
    val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0E4036.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(logoCx, centerY, logoSize / 2f, badgeBg)

    val rawIcon = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_dhikr_foreground)
    }.getOrNull()
    if (rawIcon != null) {
        val iconSide = (logoSize * 0.88f).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(rawIcon, iconSide, iconSide, true)
        val clipPath = Path().apply {
            addCircle(logoCx, centerY, logoSize * 0.48f, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(scaled, logoCx - iconSide / 2f, centerY - iconSide / 2f, null)
        canvas.restore()
        if (scaled != rawIcon) scaled.recycle()
        rawIcon.recycle()
    } else {
        drawEightPointStar(canvas, logoCx, centerY, logoSize * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.framePrimary
        })
    }

    val fm = labelPaint.fontMetrics
    val baseline = centerY - (fm.ascent + fm.descent) / 2f
    canvas.drawText(label, startX + logoSize + gap, baseline, labelPaint)
}

private fun shareDuaCardBitmap(context: Context, bitmap: Bitmap, title: String): Boolean {
    return runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 86_400_000L
        dir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) f.delete()
        }
        val outFile = File(dir, "daily_dhikr_card_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title — Daily Dhikr")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

private fun saveDuaCardToGallery(context: Context, bitmap: Bitmap, id: String): Boolean {
    val safeId = id.replace(Regex("[^a-zA-Z0-9_]"), "_")
    val displayName = "DailyDhikr_${safeId}_${System.currentTimeMillis()}.png"
    return runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Daily Dhikr")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        resolver.openOutputStream(uri)?.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)) {
                resolver.delete(uri, null, null)
                return false
            }
        } ?: run {
            resolver.delete(uri, null, null)
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}
