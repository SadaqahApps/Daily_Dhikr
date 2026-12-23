package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInHisnul
import com.example.data.model.HisnulCategory
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

@Composable
fun MoreAdhkarScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenCategory: (HisnulCategory) -> Unit,
) {
    BackHandler(onBack = onBack)
    val palette = LocalDhikrPalette.current

    CompositionLocalProvider(
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("more_adhkar_back_button"),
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
                            text = DhikrTranslations.ui("more_adhkar_title", language, "More Adhkar"),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 14.sp,
                        )
                        AutoSizeText(
                            text = DhikrTranslations.ui("hisnul_header_sub", language, "Hisnul Muslim categories"),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText,
                            maxLines = 1,
                            minFontSize = 10.sp,
                        )
                    }
                }

                // Adaptive grid of all 20 Hisnul Muslim categories
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val columns = when {
                        maxWidth >= 600.dp -> 4
                        maxWidth >= 460.dp -> 3
                        else -> 2
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hisnul_categories_grid"),
                    ) {
                        items(HisnulCategory.entries, key = { it.id }) { category ->
                            HisnulCategoryCard(
                                category = category,
                                language = language,
                                onClick = { onOpenCategory(category) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HisnulCategoryCard(
    category: HisnulCategory,
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val title = DhikrTranslations.ui(category.titleKey, language, category.defaultTitle)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hisnul_cat_${category.id}"),
        shape = RoundedCornerShape(22.dp),
        borderColor = category.accentColor.copy(alpha = 0.28f),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HisnulCategoryIconBadge(
                category = category,
                size = 116.dp,
                language = language,
                contentDescription = title,
            )

            val count = if (category == HisnulCategory.SALAH_DUAS) {
                BuiltInAfterSalah.items.size
            } else {
                BuiltInHisnul.byCategory(category).size
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.subtleChipBg,
                border = BorderStroke(1.dp, palette.cardBorder),
            ) {
                AutoSizeText(
                    text = DhikrTranslations.uiFormat("hisnul_count_fmt", language, "{0} adhkar", count),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    minFontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun HisnulCategoryIconBadge(
    category: HisnulCategory,
    size: Dp,
    language: AppLanguage = AppLanguage.ENGLISH,
    contentDescription: String? = null,
) {
    val isDay = LocalDhikrPalette.current.isDay
    val badgeWidth = size * (192f / 216f)
    BoxWithConstraints(
        modifier = Modifier
            .size(width = badgeWidth, height = size)
            .testTag("hisnul_icon_${category.id}"),
    ) {
        Image(
            painter = painterResource(id = category.iconResFor(isDay = isDay)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        if (language != AppLanguage.ENGLISH) {
            val localizedTitle = DhikrTranslations.ui(category.titleKey, language, category.defaultTitle)
            // Cover the baked-in English plaque strip cleanly inside the metallic rim
            val topFrac = when (category) {
                HisnulCategory.GRATITUDE -> 0.710f
                HisnulCategory.WELLNESS -> 0.740f
                else -> 0.752f
            }
            val bottomFrac = 0.948f
            val sideFrac = 0.058f
            val plaqueTopPadding = maxHeight * topFrac
            val plaqueBottomPadding = maxHeight * (1f - bottomFrac)
            val plaqueHorizontalPadding = maxWidth * sideFrac
            val plaqueShape = RoundedCornerShape(
                topStart = 2.dp,
                topEnd = 2.dp,
                bottomStart = 10.dp,
                bottomEnd = 10.dp,
            )
            val plaqueBrush = if (isDay) {
                Brush.verticalGradient(listOf(Color(0xFFF3ECDC), Color(0xFFE5DAC2)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF54627A), Color(0xFF3E4B61)))
            }
            val plaqueBorderColor = if (isDay) Color(0xFFBBA989) else Color(0xFF9AA7BD)
            val plaqueTextColor = if (isDay) Color(0xFF1F170F) else Color(0xFFFFFFFF)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = plaqueHorizontalPadding,
                        end = plaqueHorizontalPadding,
                        top = plaqueTopPadding,
                        bottom = plaqueBottomPadding,
                    )
                    .clip(plaqueShape)
                    .background(plaqueBrush)
                    .border(width = 0.75.dp, color = plaqueBorderColor, shape = plaqueShape)
                    .padding(horizontal = 3.dp)
                    .testTag("hisnul_icon_label_${category.id}"),
                contentAlignment = Alignment.Center,
            ) {
                AutoSizeText(
                    text = localizedTitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        lineHeight = 12.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = plaqueTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minFontSize = 7.sp,
                )
            }
        }
    }
}
