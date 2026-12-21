package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
    val isLightContainer: Boolean = false,
    val subtleChipBg: Color = Color(0x22FFFFFF),
    val trackColor: Color = Color(0x45FFFFFF),
    val errorText: Color = Color(0xFFFFDAD6),
    val errorIcon: Color = Color(0xFFFFB4AB),
)

private fun contrastRatio(fg: Color, bg: Color): Float {
    val l1 = maxOf(fg.luminance(), bg.luminance())
    val l2 = minOf(fg.luminance(), bg.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

private fun resolveReadableCustomText(
    customHex: Long?,
    fallback: Color,
    cardBase: Color,
    minContrast: Float = 3.2f,
): Color {
    if (customHex == null) return fallback
    val candidate = Color(customHex)
    return if (contrastRatio(candidate, cardBase) >= minContrast) candidate else fallback
}

fun dhikrPaletteFor(
    period: DhikrPeriod,
    isDay: Boolean,
    colorTheme: ColorTheme = ColorTheme.DEFAULT,
    settings: AppSettings? = null,
): DhikrPalette {
    val tint = tintFor(colorTheme, isDay, period)

    val rawAlpha = (settings?.customContainerAlpha ?: 0.75f).coerceIn(0.20f, 1.0f)
    val containerBase = settings?.customContainerColorHex?.let { Color(it) } ?: tint.cardBase
    val isLightContainer = containerBase.luminance() > 0.45f
    val alpha = when {
        isDay && settings?.customContainerColorHex == null -> (rawAlpha + 0.14f).coerceIn(0.55f, 0.96f)
        isDay && isLightContainer -> rawAlpha.coerceIn(0.48f, 1.0f)
        else -> rawAlpha
    }
    val elevatedAlpha = (alpha + 0.08f).coerceIn(0.48f, 1.0f)
    val elevatedBase = settings?.customContainerColorHex?.let { baseHex ->
        val base = Color(baseHex)
        if (base.luminance() > 0.45f) {
            Color(
                red = (base.red + 0.04f).coerceAtMost(1f),
                green = (base.green + 0.04f).coerceAtMost(1f),
                blue = (base.blue + 0.04f).coerceAtMost(1f),
                alpha = 1f,
            )
        } else {
            Color(
                red = (base.red * 1.15f).coerceAtMost(1f),
                green = (base.green * 1.15f).coerceAtMost(1f),
                blue = (base.blue * 1.15f).coerceAtMost(1f),
                alpha = 1f,
            )
        }
    } ?: tint.cardElevatedBase

    // High-contrast ink adapts cleanly between sunlit light cards and nocturnal dark cards.
    val defaultPrimary = if (isLightContainer) Color(0xFF142018) else Color(0xFFFDFEFF)
    val defaultSecondary = if (isLightContainer) Color(0xFF283A2F) else Color(0xFFE8EEFA)
    val defaultMuted = if (isLightContainer) Color(0xFF394D41) else Color(0xFFC6D1EB)
    // Guard saved custom text colors against low contrast when switching between light and dark containers
    // without overwriting or deleting the user's saved hex preferences.
    val primaryText = resolveReadableCustomText(settings?.customPrimaryTextHex, defaultPrimary, containerBase, minContrast = 4.0f)
    val secondaryText = resolveReadableCustomText(settings?.customSecondaryTextHex, defaultSecondary, containerBase, minContrast = 3.5f)
    val headerText = resolveReadableCustomText(settings?.customHeaderColorHex, primaryText, containerBase, minContrast = 3.5f)
    val translitText = resolveReadableCustomText(settings?.customTranslitColorHex, secondaryText, containerBase, minContrast = 3.2f)
    val wbwText = resolveReadableCustomText(settings?.customWbwColorHex, secondaryText, containerBase, minContrast = 3.2f)
    val mutedText = settings?.customSecondaryTextHex?.let {
        val guarded = resolveReadableCustomText(it, defaultMuted, containerBase, minContrast = 3.5f)
        if (guarded == defaultMuted) defaultMuted else guarded.copy(alpha = 0.84f)
    } ?: defaultMuted

    val heroAlpha = if (isDay) rawAlpha.coerceAtLeast(0.86f) else alpha
    val effectiveAccent = when {
        !isDay && isLightContainer -> {
            // Darken bright night accent if a user manually selects a light custom container at night
            Color(
                red = (tint.accent.red * 0.58f).coerceIn(0f, 1f),
                green = (tint.accent.green * 0.58f).coerceIn(0f, 1f),
                blue = (tint.accent.blue * 0.58f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        }
        isDay && !isLightContainer -> {
            // Lift dark daytime accent when a user selects a dark custom container during daytime
            val lifted = tintFor(colorTheme, isDay = false, period = period).accent
            if (contrastRatio(lifted, containerBase) >= 4.0f) lifted else Color(
                red = (tint.accent.red + (1f - tint.accent.red) * 0.58f).coerceIn(0f, 1f),
                green = (tint.accent.green + (1f - tint.accent.green) * 0.58f).coerceIn(0f, 1f),
                blue = (tint.accent.blue + (1f - tint.accent.blue) * 0.58f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        }
        else -> tint.accent
    }
    val effectiveOnAccent = if (effectiveAccent.luminance() > 0.42f) Color(0xFF0E1420) else Color.White

    val effectiveStreakMorning = if (isLightContainer) Color(0xFF9B5A00) else StreakMorningColor
    val effectiveStreakEvening = if (isLightContainer) Color(0xFF423AA8) else StreakEveningColor
    val effectiveStreakBedtime = if (isLightContainer) Color(0xFF0A6660) else StreakBedtimeColor

    return DhikrPalette(
        isDay = isDay,
        colorTheme = colorTheme,
        cardBg = containerBase.copy(alpha = alpha),
        cardBgElevated = elevatedBase.copy(alpha = elevatedAlpha),
        cardBorder = if (isLightContainer) effectiveAccent.copy(alpha = 0.28f) else tint.border,
        primaryText = primaryText,
        secondaryText = secondaryText,
        mutedText = mutedText,
        accent = effectiveAccent,
        onAccent = effectiveOnAccent,
        heroStart = tint.heroStart.copy(alpha = heroAlpha),
        heroMid = tint.heroMid.copy(alpha = heroAlpha),
        heroEnd = tint.heroEnd.copy(alpha = heroAlpha),
        startButtonBg = if (isDay) Color(0xFFFDFBF6) else effectiveOnAccent.takeIf { it == Color.White } ?: effectiveAccent,
        startButtonText = if (isDay) Color(0xFF1A3324) else if (effectiveOnAccent == Color.White) Color(0xFF1C1D42) else effectiveOnAccent,
        scrimTop = if (isDay) Color(0x48FFFBF2) else Color(0x2E050814),
        scrimBottom = if (isDay) Color(0xC2F5EFE2) else Color(0x5C050814),
        todayHighlight = effectiveAccent.copy(alpha = if (isLightContainer) 0.16f else 0.32f),
        divider = effectiveAccent.copy(alpha = if (isLightContainer) 0.18f else 0.22f),
        streakMorning = effectiveStreakMorning,
        streakEvening = effectiveStreakEvening,
        streakBedtime = effectiveStreakBedtime,
        headerText = headerText,
        translitText = translitText,
        wbwText = wbwText,
        containerAlpha = rawAlpha,
        isLightContainer = isLightContainer,
        subtleChipBg = if (isLightContainer) Color(0x14142018) else Color(0x22FFFFFF),
        trackColor = if (isLightContainer) Color(0x2E142018) else Color(0x45FFFFFF),
        errorText = if (isLightContainer) Color(0xFF9F1D18) else Color(0xFFFFDAD6),
        errorIcon = if (isLightContainer) Color(0xFFB3261E) else Color(0xFFFFB4AB),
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
    val colorScheme = if (palette.isLightContainer) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.cardBgElevated,
            onPrimaryContainer = palette.primaryText,
            secondary = palette.streakBedtime,
            onSecondary = Color.White,
            tertiary = palette.streakMorning,
            onTertiary = Color.White,
            background = Color(0xFFF5EFE2),
            onBackground = palette.primaryText,
            surface = palette.cardBg,
            onSurface = palette.primaryText,
            surfaceVariant = palette.cardBgElevated,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.cardBorder,
            outlineVariant = palette.divider,
        )
    } else {
        darkColorScheme(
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
    }

    CompositionLocalProvider(LocalDhikrPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = chosenTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
