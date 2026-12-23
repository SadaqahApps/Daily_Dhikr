package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Shared Streak Dot Colors (Morning, Evening, Bedtime — After Salah is excluded)
val StreakMorningColor = Color(0xFFFFB648)
val StreakEveningColor = Color(0xFF9C9BFF)
val StreakBedtimeColor = Color(0xFF4FD1C5)

fun salahStreakColor(prayer: com.example.data.model.SalahPrayer, isLightContainer: Boolean): Color =
    when (prayer) {
        com.example.data.model.SalahPrayer.FAJR -> if (isLightContainer) Color(0xFF9B5A00) else Color(0xFFFFB648)
        com.example.data.model.SalahPrayer.DHUHR -> if (isLightContainer) Color(0xFF1B5E9A) else Color(0xFF64B5F6)
        com.example.data.model.SalahPrayer.ASR -> if (isLightContainer) Color(0xFF1E7A34) else Color(0xFF63D471)
        com.example.data.model.SalahPrayer.MAGHRIB -> if (isLightContainer) Color(0xFFB23C17) else Color(0xFFFF8A65)
        com.example.data.model.SalahPrayer.ISHA -> if (isLightContainer) Color(0xFF423AA8) else Color(0xFF9C9BFF)
    }

// High-visibility Day Palette (over bright golden sunrise bg_day.png)
val DayCardBg85 = Color(0xD90E1B2B)            // 85% opaque deep twilight slate
val DayCardBgElevated85 = Color(0xE016273B)    // slightly stronger for nested pills/headers
val DayCardBorder = Color(0x47FFE0A3)          // warm sunlit hairline
val DayPrimaryText = Color(0xFFFFFFFF)
val DaySecondaryText = Color(0xFFE5ECF6)
val DayMutedText = Color(0xFFB8C7DC)
val DayAccent = Color(0xFFFFCB6B)
val DayOnAccent = Color(0xFF1A1408)
val DayHeroStart = Color(0xD91C365A)           // 85% cobalt blue
val DayHeroMid = Color(0xD9704218)             // 85% warm amber shadow
val DayHeroEnd = Color(0xD9C27D24)             // 85% golden sunrise glow
val DayStartButtonBg = Color(0xFFFFFFFF)
val DayStartButtonText = Color(0xFF142136)
val DayScrimTop = Color(0x4A081220)
val DayScrimBottom = Color(0x6B081220)
val DayTodayHighlight = Color(0x4DFFCB6B)
val DayDivider = Color(0x2EFFFFFF)

// High-visibility Night Palette (over moonlit mountain bg_night.png)
val NightCardBg85 = Color(0xD9111428)          // 85% opaque deep indigo obsidian
val NightCardBgElevated85 = Color(0xE01A1F3B)  // slightly stronger nested surface
val NightCardBorder = Color(0x3D9FB4FF)        // cool moonlight hairline
val NightPrimaryText = Color(0xFFF8FAFF)
val NightSecondaryText = Color(0xFFD9E0F7)
val NightMutedText = Color(0xFFA7B3D6)
val NightAccent = Color(0xFFA4A2FF)
val NightOnAccent = Color(0xFF0E1026)
val NightEveningHeroStart = Color(0xD9201B4D)  // 85% deep violet
val NightEveningHeroMid = Color(0xD93F398F)    // 85% twilight purple
val NightEveningHeroEnd = Color(0xD96D62DE)    // 85% luminous lavender
val NightBedtimeHeroStart = Color(0xD90D2438)  // 85% deep midnight blue
val NightBedtimeHeroMid = Color(0xD9194461)    // 85% serene slate blue
val NightBedtimeHeroEnd = Color(0xD92D738E)    // 85% moonlit teal
val NightStartButtonBg = Color(0xFFFFFFFF)
val NightStartButtonText = Color(0xFF1C1D42)
val NightScrimTop = Color(0x40050814)
val NightScrimBottom = Color(0x73050814)
val NightTodayHighlight = Color(0x4D7C7AFF)
val NightDivider = Color(0x26FFFFFF)

// Semantic colors for folder icons & badges
val FolderPaletteColors = listOf(
    Color(0xFFFFB648), // Sun Gold
    Color(0xFF9C9BFF), // Lavender
    Color(0xFF4FD1C5), // Moonlight Teal
    Color(0xFFFF7A90), // Rose
    Color(0xFF63D471), // Emerald
    Color(0xFF64B5F6), // Sky Blue
    Color(0xFFF4A261), // Terracotta
    Color(0xFFC084FC), // Amethyst
)
