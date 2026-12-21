package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.ColorTheme
import com.example.data.model.DhikrPeriod

internal data class ThemeTint(
    val cardBase: Color,
    val cardElevatedBase: Color,
    val accent: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val border: Color,
)

internal fun accentForTheme(colorTheme: ColorTheme, isDay: Boolean, period: DhikrPeriod = DhikrPeriod.MORNING): Color =
    tintFor(colorTheme, isDay, period).accent

internal fun tintFor(colorTheme: ColorTheme, isDay: Boolean, period: DhikrPeriod): ThemeTint {
    if (isDay) {
        return when (colorTheme) {
            ColorTheme.DEFAULT -> ThemeTint(
                cardBase = Color(0xFFF7F3EA),
                cardElevatedBase = Color(0xFFFFFDF8),
                accent = Color(0xFF23613B),
                heroStart = Color(0xFF1A3324),
                heroMid = Color(0xFF2E573C),
                heroEnd = Color(0xFF4A7D5B),
                border = Color(0x4723613B),
            )
            ColorTheme.INDIGO -> ThemeTint(
                cardBase = Color(0xFFF3F2FA),
                cardElevatedBase = Color(0xFFFCFBFF),
                accent = Color(0xFF3F349C),
                heroStart = Color(0xFF1E1A4E),
                heroMid = Color(0xFF3E388E),
                heroEnd = Color(0xFF6B60DB),
                border = Color(0x473F349C),
            )
            ColorTheme.EMERALD -> ThemeTint(
                cardBase = Color(0xFFEEF7F2),
                cardElevatedBase = Color(0xFFFAFEFC),
                accent = Color(0xFF0B5F44),
                heroStart = Color(0xFF0A2E25),
                heroMid = Color(0xFF145E4A),
                heroEnd = Color(0xFF269B77),
                border = Color(0x470B5F44),
            )
            ColorTheme.SAPPHIRE -> ThemeTint(
                cardBase = Color(0xFFEDF4FB),
                cardElevatedBase = Color(0xFFF9FCFF),
                accent = Color(0xFF14559E),
                heroStart = Color(0xFF0B274D),
                heroMid = Color(0xFF194B87),
                heroEnd = Color(0xFF2F7AD1),
                border = Color(0x4714559E),
            )
            ColorTheme.AMBER -> ThemeTint(
                cardBase = Color(0xFFFAF4E8),
                cardElevatedBase = Color(0xFFFFFDF7),
                accent = Color(0xFF8A4700),
                heroStart = Color(0xFF3B240C),
                heroMid = Color(0xFF7D4813),
                heroEnd = Color(0xFFC98022),
                border = Color(0x478A4700),
            )
            ColorTheme.ROSE -> ThemeTint(
                cardBase = Color(0xFFFAF0F4),
                cardElevatedBase = Color(0xFFFFFAFC),
                accent = Color(0xFFA62655),
                heroStart = Color(0xFF3A1528),
                heroMid = Color(0xFF7A2850),
                heroEnd = Color(0xFFC24C7D),
                border = Color(0x47A62655),
            )
            ColorTheme.TEAL -> ThemeTint(
                cardBase = Color(0xFFEDF6F7),
                cardElevatedBase = Color(0xFFF9FEFF),
                accent = Color(0xFF0A5B63),
                heroStart = Color(0xFF0C2A35),
                heroMid = Color(0xFF165768),
                heroEnd = Color(0xFF268DA3),
                border = Color(0x470A5B63),
            )
            ColorTheme.PLUM -> ThemeTint(
                cardBase = Color(0xFFF5EFFA),
                cardElevatedBase = Color(0xFFFDF9FF),
                accent = Color(0xFF6B2FA0),
                heroStart = Color(0xFF2B1340),
                heroMid = Color(0xFF5D2A87),
                heroEnd = Color(0xFF9653CC),
                border = Color(0x476B2FA0),
            )
            ColorTheme.SLATE -> ThemeTint(
                cardBase = Color(0xFFF1F4F7),
                cardElevatedBase = Color(0xFFFAFCFE),
                accent = Color(0xFF334A66),
                heroStart = Color(0xFF1A2534),
                heroMid = Color(0xFF32455E),
                heroEnd = Color(0xFF567294),
                border = Color(0x47334A66),
            )
            ColorTheme.GARNET -> ThemeTint(
                cardBase = Color(0xFFF9EFF1),
                cardElevatedBase = Color(0xFFFFFAFB),
                accent = Color(0xFF96233C),
                heroStart = Color(0xFF36121B),
                heroMid = Color(0xFF702337),
                heroEnd = Color(0xFFB5415C),
                border = Color(0x4796233C),
            )
            ColorTheme.COPPER -> ThemeTint(
                cardBase = Color(0xFFF8F1ED),
                cardElevatedBase = Color(0xFFFFFCFA),
                accent = Color(0xFF8C4324),
                heroStart = Color(0xFF361E14),
                heroMid = Color(0xFF733F28),
                heroEnd = Color(0xFFB86D4B),
                border = Color(0x478C4324),
            )
            ColorTheme.LAVENDER -> ThemeTint(
                cardBase = Color(0xFFF4F2FA),
                cardElevatedBase = Color(0xFFFCFBFF),
                accent = Color(0xFF4B3DA6),
                heroStart = Color(0xFF231D47),
                heroMid = Color(0xFF4C4191),
                heroEnd = Color(0xFF8173D9),
                border = Color(0x474B3DA6),
            )
        }
    }

    return when (colorTheme) {
        ColorTheme.DEFAULT -> if (period == DhikrPeriod.BEDTIME) {
            ThemeTint(
                cardBase = Color(0xFF0E1628),
                cardElevatedBase = Color(0xFF16243D),
                accent = Color(0xFF4FD1C5),
                heroStart = Color(0xFF0D2438),
                heroMid = Color(0xFF194461),
                heroEnd = Color(0xFF2D738E),
                border = Color(0x594FD1C5),
            )
        } else {
            ThemeTint(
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
