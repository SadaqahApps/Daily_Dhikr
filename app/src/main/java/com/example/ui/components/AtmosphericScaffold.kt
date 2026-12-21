package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.ColorTheme
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Full-bleed background container switching between the Day/Morning image
 * and the Night/Evening image (supporting user-uploaded internal photos with
 * graceful fallback to bg_day / bg_night) plus a subtle theme tint wash and scrim.
 */
@Composable
fun AtmosphericBackground(
    isDay: Boolean,
    modifier: Modifier = Modifier,
    customMorningPath: String? = null,
    customEveningPath: String? = null,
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

    val morningBitmap by produceState<Bitmap?>(initialValue = null, customMorningPath) {
        value = withContext(Dispatchers.IO) { decodeSampledBitmap(customMorningPath, 1440) }
    }
    val eveningBitmap by produceState<Bitmap?>(initialValue = null, customEveningPath) {
        value = withContext(Dispatchers.IO) { decodeSampledBitmap(customEveningPath, 1440) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = isDay,
            animationSpec = tween(durationMillis = 550),
            label = "day_night_bg",
        ) { dayMode ->
            val customBmp = if (dayMode) morningBitmap else eveningBitmap
            if (customBmp != null) {
                Image(
                    bitmap = customBmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(
                        id = if (dayMode) R.drawable.bg_day else R.drawable.bg_night
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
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
                            if (isDay) Color(0x1CFFFBF2) else Color.Transparent,
                            palette.scrimBottom,
                        )
                    )
                )
        )

        content()
    }
}

internal fun decodeSampledBitmap(path: String?, maxDimension: Int = 1440): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists() || !file.canRead()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var inSampleSize = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide > maxDimension) {
            var half = maxSide / 2
            while ((half / inSampleSize) >= maxDimension) {
                inSampleSize *= 2
            }
        }
        val opts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()
}
