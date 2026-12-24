package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.BuiltInHisnul
import com.example.data.model.HisnulCategory
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget

@Composable
fun MoreAdhkarScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenCategory: (HisnulCategory) -> Unit,
    onSearch: (String) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val palette = LocalDhikrPalette.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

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

                // Search bar across all app adhkar, topics, phrases, and languages
                AdhkarSearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onSubmit = {
                        val trimmed = searchQuery.trim()
                        if (trimmed.isNotEmpty()) {
                            onSearch(trimmed)
                        }
                    },
                    language = language,
                    inputTag = "more_adhkar_search_input",
                    submitTag = "more_adhkar_search_submit",
                    clearTag = "more_adhkar_search_clear",
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        .tourTarget(GuidedTourTargetId.MORE_ADHKAR_SEARCH_BAR),
                    submitModifier = Modifier.tourTarget(GuidedTourTargetId.MORE_ADHKAR_SEARCH_SUBMIT),
                )

                // Adaptive grid of all Hisnul Muslim categories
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

private data class PlaqueMetrics(
    val topFrac: Float,
    val bottomFrac: Float,
    val isTall: Boolean,
)

private fun HisnulCategory.plaqueMetrics(): PlaqueMetrics = when (this) {
    HisnulCategory.GRATITUDE -> PlaqueMetrics(154f / 216f, 201f / 216f, isTall = true)
    HisnulCategory.WELLNESS -> PlaqueMetrics(161f / 216f, 205f / 216f, isTall = true)
    HisnulCategory.TRAVEL,
    HisnulCategory.HAJJ_UMRAH,
    HisnulCategory.SEEKING_REFUGE,
    HisnulCategory.QURANIC_DUAS,
    -> PlaqueMetrics(170f / 216f, 205f / 216f, isTall = false)
    HisnulCategory.RUQYAH -> PlaqueMetrics(169f / 216f, 205f / 216f, isTall = false)
    HisnulCategory.SALAH_DUAS,
    HisnulCategory.FOOD_DRINK,
    HisnulCategory.FAMILY_HOME,
    -> PlaqueMetrics(165f / 216f, 201f / 216f, isTall = false)
    HisnulCategory.RAMADAN,
    HisnulCategory.FASTING,
    HisnulCategory.RIZQ,
    -> PlaqueMetrics(165f / 216f, 202f / 216f, isTall = false)
    HisnulCategory.CLOTHES,
    HisnulCategory.SOCIAL_MANNERS,
    -> PlaqueMetrics(163f / 216f, 200f / 216f, isTall = false)
    HisnulCategory.INSIDE_SALAH -> PlaqueMetrics(164f / 216f, 200f / 216f, isTall = false)
    else -> PlaqueMetrics(164f / 216f, 201f / 216f, isTall = false)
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
            val metrics = category.plaqueMetrics()
            val plaqueRes = when {
                isDay && metrics.isTall -> R.drawable.ic_hisnul_plaque_day_tall
                isDay -> R.drawable.ic_hisnul_plaque_day
                metrics.isTall -> R.drawable.ic_hisnul_plaque_night_tall
                else -> R.drawable.ic_hisnul_plaque_night
            }
            val plaqueTopPadding = maxHeight * metrics.topFrac
            val plaqueBottomPadding = maxHeight * (1f - metrics.bottomFrac)
            val plaqueHeight = maxHeight * (metrics.bottomFrac - metrics.topFrac)
            val earInsetX = maxWidth * 0.145f
            val bevelInsetY = plaqueHeight * 0.08f
            val plaqueTextColor = if (isDay) Color(0xFF1B140C) else Color(0xFFF7F5F0)
            val labelFont = if (language.isRtl) ArabicFont else FontFamily.Serif
            val baseFontSize = if (metrics.isTall) 11.5.sp else 11.sp
            val baseLineHeight = if (metrics.isTall) 11.5.sp else 10.5.sp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = plaqueTopPadding,
                        bottom = plaqueBottomPadding,
                    )
                    .testTag("hisnul_icon_label_${category.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = plaqueRes),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = earInsetX,
                            vertical = bevelInsetY,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoSizeText(
                        text = localizedTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = labelFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = baseFontSize,
                            lineHeight = baseLineHeight,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        fontWeight = FontWeight.Bold,
                        color = plaqueTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        minFontSize = 4.5.sp,
                        stepSp = 0.25f,
                    )
                }
            }
        }
    }
}
