package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Renders the genuine transparent Morning or Evening Sun artwork with long, unclipped
 * radiating rays that extend naturally well beyond the hero card boundaries.
 *
 * Asset geometry (640x640 RGBA PNG):
 * - Disc is centered at (320, 320) with radius 102px.
 * - Outer starburst rays extend to ~3.0x the disc radius and fade smoothly to
 *   exact alpha=0 before all 4 canvas edges.
 */
@Composable
fun RealisticSunGraphic(
    isEvening: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val sunBitmap = ImageBitmap.imageResource(
        id = if (isEvening) R.drawable.celestial_sun_evening else R.drawable.celestial_sun_morning
    )
    Canvas(
        modifier = modifier.graphicsLayer(clip = false),
    ) {
        val cx = size.width * 0.86f
        val cy = size.height * 0.20f
        val coreRadius = size.minDimension * 0.148f
        // Map asset disc (102px / 640px) to coreRadius so long starburst rays radiate
        // far past the hero card's top and right borders into the open app background.
        val drawSize = coreRadius * (640f / 102f)
        val halfDraw = drawSize / 2f

        drawImage(
            image = sunBitmap,
            dstOffset = IntOffset(
                x = (cx - halfDraw).roundToInt(),
                y = (cy - halfDraw).roundToInt(),
            ),
            dstSize = IntSize(
                width = drawSize.roundToInt(),
                height = drawSize.roundToInt(),
            ),
            filterQuality = FilterQuality.High,
        )
    }
}

/**
 * Renders the genuine transparent photorealistic Moon artwork masked accurately
 * to the current Islamic calendar lunar phase (Hilal crescent through Badr full
 * moon to waning crescent), with translucent earthshine, soft moonlight glow, and
 * subtle twinkling night stars.
 *
 * Asset geometry (512x512 RGBA PNG):
 * - Lunar disc is centered at (256, 256) with radius 248px and transparent exterior.
 */
@Composable
fun RealisticMoonGraphic(
    phaseFraction: Float,
    modifier: Modifier = Modifier,
) {
    val moonBitmap = ImageBitmap.imageResource(id = R.drawable.celestial_moon)
    Canvas(
        modifier = modifier.graphicsLayer(clip = false),
    ) {
        val cx = size.width * 0.84f
        val cy = size.height * 0.28f
        val r = size.minDimension * 0.165f
        val center = Offset(cx, cy)

        // Delicate twinkling starfield in the upper sky behind the moon
        val stars = listOf(
            Triple(0.62f, 0.14f, 1.8f),
            Triple(0.71f, 0.10f, 1.2f),
            Triple(0.93f, 0.13f, 1.6f),
            Triple(0.66f, 0.34f, 1.4f),
            Triple(0.95f, 0.42f, 1.2f),
            Triple(0.75f, 0.49f, 1.1f),
            Triple(0.56f, 0.24f, 1.3f),
        )
        stars.forEach { (fx, fy, sr) ->
            val pt = Offset(size.width * fx, size.height * fy)
            drawCircle(
                color = Color(0x55E8EEFF),
                radius = sr * 2.8f,
                center = pt,
            )
            drawCircle(
                color = Color(0xDDEEF2FF),
                radius = sr,
                center = pt,
            )
        }

        // Outer moonlight atmospheric glow scaled gently with illumination (unclipped)
        val illumFactor = ((1.0 - cos(phaseFraction * 2.0 * PI)) * 0.5).toFloat()
        val glowAlpha = (0.16f + 0.30f * illumFactor).coerceIn(0.16f, 0.46f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = glowAlpha),
                    Color(0xFFB3C8FF).copy(alpha = glowAlpha * 0.48f),
                    Color.Transparent,
                ),
                center = center,
                radius = r * 2.9f,
            ),
            radius = r * 2.9f,
            center = center,
        )

        val discPath = Path().apply {
            addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        }

        // Map asset lunar disc (radius 248px / 512px) onto exact phase disc radius r
        val moonDrawSize = r * (512f / 248f)
        val halfMoonDraw = moonDrawSize / 2f

        clipPath(discPath) {
            // Subtle translucent earthshine on the unlit hemisphere so phases stay transparent
            // and blend cleanly into both dark and light backgrounds
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF283452).copy(alpha = 0.40f),
                        Color(0xFF131A2E).copy(alpha = 0.52f),
                    ),
                    center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                    radius = r * 1.25f,
                ),
                radius = r,
                center = center,
            )

            // Draw real photorealistic moon texture clipped to the exact astronomical lunar phase
            val phasePath = buildLunarPhasePath(cx, cy, r, phaseFraction)
            clipPath(phasePath) {
                drawImage(
                    image = moonBitmap,
                    dstOffset = IntOffset(
                        x = (cx - halfMoonDraw).roundToInt(),
                        y = (cy - halfMoonDraw).roundToInt(),
                    ),
                    dstSize = IntSize(
                        width = moonDrawSize.roundToInt(),
                        height = moonDrawSize.roundToInt(),
                    ),
                    filterQuality = FilterQuality.High,
                )
            }

            // Very soft feathered shadow along the outer spherical edge for 3D depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color(0x30000818),
                    ),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
                blendMode = BlendMode.SrcOver,
            )
        }

        // Subtle silver limb highlight on the lit edge
        drawCircle(
            color = Color(0x28FFFFFF),
            radius = r,
            center = center,
            style = Stroke(width = 0.8f),
        )
    }
}

/**
 * Constructs the lit portion of the lunar disc for any normalized phase:
 * - Waxing (0.0..0.5): right side is lit.
 * - Waning (0.5..1.0): left side is lit.
 * Terminator ellipse half-width = r * cos(phase * 2π).
 */
internal fun buildLunarPhasePath(
    cx: Float,
    cy: Float,
    r: Float,
    phaseFraction: Float,
): Path {
    val p = ((phaseFraction % 1f) + 1f) % 1f
    val path = Path()
    val angle = p * 2.0 * PI
    val termX = (r * cos(angle)).toFloat()
    val isWaxing = p <= 0.5f

    val outerRect = Rect(cx - r, cy - r, cx + r, cy + r)

    // Full-ish moon
    if (abs(p - 0.5f) < 0.025f) {
        path.addOval(outerRect)
        return path
    }
    // New-ish moon (still show a tiny delicate Hilal sliver on day 1)
    if (p < 0.02f || p > 0.98f) {
        val tinyTerm = r * 0.90f
        if (isWaxing) {
            path.arcTo(outerRect, -90f, 180f, false)
            path.arcTo(Rect(cx - tinyTerm, cy - r, cx + tinyTerm, cy + r), 90f, -180f, false)
        } else {
            path.arcTo(outerRect, 90f, 180f, false)
            path.arcTo(Rect(cx - tinyTerm, cy - r, cx + tinyTerm, cy + r), -90f, -180f, false)
        }
        path.close()
        return path
    }

    val termWidth = abs(termX).coerceAtLeast(0.5f)
    val termRect = Rect(cx - termWidth, cy - r, cx + termWidth, cy + r)

    if (isWaxing) {
        // Right outer semicircle from top (-90°) to bottom (+90°)
        path.arcTo(outerRect, -90f, 180f, false)
        if (termX > 0f) {
            // Waxing crescent: terminator curves right (sweep -180 back along right side of ellipse)
            path.arcTo(termRect, 90f, -180f, false)
        } else {
            // Waxing gibbous: terminator bulges left (sweep +180 around left side of ellipse)
            path.arcTo(termRect, 90f, 180f, false)
        }
    } else {
        // Left outer semicircle from bottom (+90°) to top (+270° / -90°)
        path.arcTo(outerRect, 90f, 180f, false)
        if (termX < 0f) {
            // Waning gibbous: terminator bulges right (sweep +180 around right side)
            path.arcTo(termRect, -90f, 180f, false)
        } else {
            // Waning crescent: terminator curves left (sweep -180 back along left side)
            path.arcTo(termRect, -90f, -180f, false)
        }
    }
    path.close()
    return path
}
