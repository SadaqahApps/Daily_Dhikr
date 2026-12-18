package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.ColorTheme
import com.example.ui.theme.LocalDhikrPalette

/**
 * Full-bleed background container switching between the Day sunrise mountain image
 * (bg_day.png) and the Night moonlit mountain image (bg_night.png) with a subtle
 * theme tint wash and vertical scrim behind the 75%-opaque frosted containers.
 */
@Composable
fun AtmosphericBackground(
    isDay: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val isDefault = palette.colorTheme == ColorTheme.DEFAULT
    val tintAlpha = if (isDefault) 0.14f else 0.22f
    val animatedTint by animateColorAsState(
        targetValue = palette.accent.copy(alpha = tintAlpha),
        animationSpec = tween(durationMillis = 450),
        label = "bg_theme_tint",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = isDay,
            animationSpec = tween(durationMillis = 550),
            label = "day_night_bg",
        ) { dayMode ->
            Image(
                painter = painterResource(
                    id = if (dayMode) R.drawable.bg_day else R.drawable.bg_night
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle color-theme wash over the background artwork matching the Settings preview cards
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedTint)
        )

        // Subtle contrast scrim keeping the scenery vibrant while securing high legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.scrimTop,
                            Color.Transparent,
                            palette.scrimBottom,
                        )
                    )
                )
        )

        content()
    }
}
