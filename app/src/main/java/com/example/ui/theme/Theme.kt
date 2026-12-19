package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.AppFontOption
import com.example.data.model.AppSettings
import com.example.data.model.ColorTheme
import com.example.data.model.DhikrPeriod
import com.example.data.model.FontTargetPage

@Immutable
data class DhikrPalette(
    val isDay: Boolean,
    val colorTheme: ColorTheme,
    val cardBg: Color,
    val cardBgElevated: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val accent: Color,
    val onAccent: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val startButtonBg: Color,
    val startButtonText: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    val todayHighlight: Color,
    val divider: Color,
    val streakMorning: Color = StreakMorningColor,
    val streakEvening: Color = StreakEveningColor,
    val streakBedtime: Color = StreakBedtimeColor,
    val headerText: Color = Color(0xFFFDFEFF),
    val translitText: Color = Color(0xFFE8EEFA),
    val wbwText: Color = Color(0xFFE8EEFA),
    val containerAlpha: Float = 0.75f,
)

private data class ThemeTint(
    val cardBase: Color,
    val cardElevatedBase: Color,
    val accent: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val border: Color,
)

private fun tintFor(colorTheme: ColorTheme, isDay: Boolean, period: DhikrPeriod): ThemeTint {
    return when (colorTheme) {
        ColorTheme.DEFAULT -> when {
            isDay -> ThemeTint(
                cardBase = Color(0xFF142219),
                cardElevatedBase = Color(0xFF1D3124),
                accent = Color(0xFF86B889),
                heroStart = Color(0xFF1A3324),
                heroMid = Color(0xFF30593E),
                heroEnd = Color(0xFF538562),
                border = Color(0x6686B889),
            )
            period == DhikrPeriod.BEDTIME -> ThemeTint(
                cardBase = Color(0xFF0E1628),
                cardElevatedBase = Color(0xFF16243D),
                accent = Color(0xFF4FD1C5),
                heroStart = Color(0xFF0D2438),
                heroMid = Color(0xFF194461),
                heroEnd = Color(0xFF2D738E),
                border = Color(0x594FD1C5),
            )
            else -> ThemeTint(
                cardBase = Color(0xFF10132A),
                cardElevatedBase = Color(0xFF1A1F40),
                accent = Color(0xFFA4A2FF),
                heroStart = Color(0xFF201B4D),
                heroMid = Color(0xFF3F398F),
                heroEnd = Color(0xFF6D62DE),
                border = Color(0x599FB4FF),
            )
        }
        ColorTheme.INDIGO -> ThemeTint(
            cardBase = Color(0xFF141838),
            cardElevatedBase = Color(0xFF1D224D),
            accent = Color(0xFF9C96FF),
            heroStart = Color(0xFF1E1A4E),
            heroMid = Color(0xFF3E388E),
            heroEnd = Color(0xFF6B60DB),
            border = Color(0x66A4A2FF),
        )
        ColorTheme.EMERALD -> ThemeTint(
            cardBase = Color(0xFF0A261F),
            cardElevatedBase = Color(0xFF10382D),
            accent = Color(0xFF3AD19B),
            heroStart = Color(0xFF0A2E25),
            heroMid = Color(0xFF145E4A),
            heroEnd = Color(0xFF269B77),
            border = Color(0x663AD19B),
        )
        ColorTheme.SAPPHIRE -> ThemeTint(
            cardBase = Color(0xFF0B1F3A),
            cardElevatedBase = Color(0xFF122F56),
            accent = Color(0xFF5FAEFF),
            heroStart = Color(0xFF0B274D),
            heroMid = Color(0xFF194B87),
            heroEnd = Color(0xFF2F7AD1),
            border = Color(0x665FAEFF),
        )
        ColorTheme.AMBER -> ThemeTint(
            cardBase = Color(0xFF2A1C0A),
            cardElevatedBase = Color(0xFF3B2810),
            accent = Color(0xFFFFC154),
            heroStart = Color(0xFF3B240C),
            heroMid = Color(0xFF7D4813),
            heroEnd = Color(0xFFC98022),
            border = Color(0x66FFC154),
        )
        ColorTheme.ROSE -> ThemeTint(
            cardBase = Color(0xFF2C1220),
            cardElevatedBase = Color(0xFF3D1B2D),
            accent = Color(0xFFF582A7),
            heroStart = Color(0xFF3A1528),
            heroMid = Color(0xFF7A2850),
            heroEnd = Color(0xFFC24C7D),
            border = Color(0x66F582A7),
        )
        ColorTheme.TEAL -> ThemeTint(
            cardBase = Color(0xFF09242C),
            cardElevatedBase = Color(0xFF103540),
            accent = Color(0xFF4CD6DD),
            heroStart = Color(0xFF0C2A35),
            heroMid = Color(0xFF165768),
            heroEnd = Color(0xFF268DA3),
            border = Color(0x664CD6DD),
        )
        ColorTheme.PLUM -> ThemeTint(
            cardBase = Color(0xFF241333),
            cardElevatedBase = Color(0xFF341C4A),
            accent = Color(0xFFC58CF5),
            heroStart = Color(0xFF2B1340),
            heroMid = Color(0xFF5D2A87),
            heroEnd = Color(0xFF9653CC),
            border = Color(0x66C58CF5),
        )
        ColorTheme.SLATE -> ThemeTint(
            cardBase = Color(0xFF17202C),
            cardElevatedBase = Color(0xFF222F40),
            accent = Color(0xFF9BB4D4),
            heroStart = Color(0xFF1A2534),
            heroMid = Color(0xFF32455E),
            heroEnd = Color(0xFF567294),
            border = Color(0x669BB4D4),
        )
        ColorTheme.GARNET -> ThemeTint(
            cardBase = Color(0xFF2B1218),
            cardElevatedBase = Color(0xFF3D1A23),
            accent = Color(0xFFED6D86),
            heroStart = Color(0xFF36121B),
            heroMid = Color(0xFF702337),
            heroEnd = Color(0xFFB5415C),
            border = Color(0x66ED6D86),
        )
        ColorTheme.COPPER -> ThemeTint(
            cardBase = Color(0xFF2A1912),
            cardElevatedBase = Color(0xFF3D251B),
            accent = Color(0xFFE89B74),
            heroStart = Color(0xFF361E14),
            heroMid = Color(0xFF733F28),
            heroEnd = Color(0xFFB86D4B),
            border = Color(0x66E89B74),
        )
        ColorTheme.LAVENDER -> ThemeTint(
            cardBase = Color(0xFF1C1836),
            cardElevatedBase = Color(0xFF28224D),
            accent = Color(0xFFB8AEFF),
            heroStart = Color(0xFF231D47),
            heroMid = Color(0xFF4C4191),
            heroEnd = Color(0xFF8173D9),
            border = Color(0x66B8AEFF),
        )
    }
}

fun dhikrPaletteFor(
    period: DhikrPeriod,
    isDay: Boolean,
    colorTheme: ColorTheme = ColorTheme.DEFAULT,
    settings: AppSettings? = null,
): DhikrPalette {
    val tint = tintFor(colorTheme, isDay, period)
    val onAccentColor = if (tint.accent.luminance() > 0.42f) Color(0xFF0E1420) else Color.White

    val alpha = (settings?.customContainerAlpha ?: 0.75f).coerceIn(0.20f, 1.0f)
    val elevatedAlpha = (alpha + 0.13f).coerceIn(0.32f, 1.0f)
    val containerBase = settings?.customContainerColorHex?.let { Color(it) } ?: tint.cardBase
    val elevatedBase = settings?.customContainerColorHex?.let { baseHex ->
        val base = Color(baseHex)
        Color(
            red = (base.red * 1.15f).coerceAtMost(1f),
            green = (base.green * 1.15f).coerceAtMost(1f),
            blue = (base.blue * 1.15f).coerceAtMost(1f),
            alpha = 1f,
        )
    } ?: tint.cardElevatedBase

    val defaultPrimary = Color(0xFFFDFEFF)
    val defaultSecondary = Color(0xFFE8EEFA)
    val primaryText = settings?.customPrimaryTextHex?.let { Color(it) } ?: defaultPrimary
    val secondaryText = settings?.customSecondaryTextHex?.let { Color(it) } ?: defaultSecondary
    val headerText = settings?.customHeaderColorHex?.let { Color(it) } ?: primaryText
    val translitText = settings?.customTranslitColorHex?.let { Color(it) } ?: secondaryText
    val wbwText = settings?.customWbwColorHex?.let { Color(it) } ?: secondaryText
    val mutedText = settings?.customSecondaryTextHex?.let { Color(it).copy(alpha = 0.78f) } ?: Color(0xFFC6D1EB)

    return DhikrPalette(
        isDay = isDay,
        colorTheme = colorTheme,
        cardBg = containerBase.copy(alpha = alpha),
        cardBgElevated = elevatedBase.copy(alpha = elevatedAlpha),
        cardBorder = tint.border,
        primaryText = primaryText,
        secondaryText = secondaryText,
        mutedText = mutedText,
        accent = tint.accent,
        onAccent = onAccentColor,
        heroStart = (settings?.customContainerColorHex?.let { Color(it) } ?: tint.heroStart).copy(alpha = alpha),
        heroMid = (settings?.customContainerColorHex?.let { Color(it) } ?: tint.heroMid).copy(alpha = alpha),
        heroEnd = tint.heroEnd.copy(alpha = alpha),
        startButtonBg = tint.accent,
        startButtonText = onAccentColor,
        scrimTop = if (isDay) Color(0x36081220) else Color(0x2E050814),
        scrimBottom = if (isDay) Color(0x4E081220) else Color(0x5C050814),
        todayHighlight = tint.accent.copy(alpha = 0.32f),
        divider = tint.accent.copy(alpha = 0.22f),
        headerText = headerText,
        translitText = translitText,
        wbwText = wbwText,
        containerAlpha = alpha,
    )
}

val LocalDhikrPalette = staticCompositionLocalOf {
    dhikrPaletteFor(DhikrPeriod.EVENING, isDay = false, colorTheme = ColorTheme.DEFAULT)
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DailyDhikrTheme(
    period: DhikrPeriod,
    isDay: Boolean,
    colorTheme: ColorTheme = ColorTheme.DEFAULT,
    settings: AppSettings? = null,
    activePage: FontTargetPage = FontTargetPage.ALL,
    content: @Composable () -> Unit,
) {
    val palette = dhikrPaletteFor(
        period = period,
        isDay = isDay,
        colorTheme = colorTheme,
        settings = settings,
    )
    val chosenTypography = if (settings != null && settings.fontAppliesTo(activePage)) {
        typographyForOption(settings.selectedFont)
    } else {
        typographyForOption(AppFontOption.DEFAULT)
    }
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.heroMid,
        onPrimaryContainer = palette.primaryText,
        secondary = palette.streakBedtime,
        onSecondary = Color(0xFF062020),
        tertiary = palette.streakMorning,
        onTertiary = Color(0xFF241600),
        background = if (isDay) Color(0xFF0A1422) else Color(0xFF070A16),
        onBackground = palette.primaryText,
        surface = palette.cardBg,
        onSurface = palette.primaryText,
        surfaceVariant = palette.cardBgElevated,
        onSurfaceVariant = palette.secondaryText,
        outline = palette.cardBorder,
        outlineVariant = palette.divider,
    )

    CompositionLocalProvider(LocalDhikrPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = chosenTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
