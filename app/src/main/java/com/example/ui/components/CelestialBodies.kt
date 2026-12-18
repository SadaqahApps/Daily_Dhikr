package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a realistic atmospheric sun with layered corona bloom, delicate rays,
 * and bright photosphere gradient for the Morning hero card.
 */
@Composable
fun RealisticSunGraphic(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.84f
        val cy = size.height * 0.28f
        val coreRadius = size.minDimension * 0.145f

        // Wide atmospheric golden scatter
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x52FFE082),
                    Color(0x28FFB74D),
                    Color(0x0AFF8F00),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = coreRadius * 3.8f,
            ),
            radius = coreRadius * 3.8f,
            center = Offset(cx, cy),
        )

        // Subtle volumetric sunbeams radiating outward
        val rayCount = 16
        for (i in 0 until rayCount) {
            val angle = (i * (360.0 / rayCount)) * PI / 180.0
            val innerR = coreRadius * 1.05f
            val outerR = if (i % 2 == 0) coreRadius * 2.95f else coreRadius * 2.25f
            val start = Offset(
                cx + (cos(angle) * innerR).toFloat(),
                cy + (sin(angle) * innerR).toFloat(),
            )
            val end = Offset(
                cx + (cos(angle) * outerR).toFloat(),
                cy + (sin(angle) * outerR).toFloat(),
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(if (i % 2 == 0) 0x55FFF59D else 0x35FFE082),
                        Color.Transparent,
                    ),
                    start = start,
                    end = end,
                ),
                start = start,
                end = end,
                strokeWidth = if (i % 2 == 0) coreRadius * 0.22f else coreRadius * 0.12f,
                cap = StrokeCap.Round,
            )
        }

        // Warm inner corona
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xCCFFF8E1),
                    Color(0x88FFD54F),
                    Color(0x26FFA726),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = coreRadius * 1.75f,
            ),
            radius = coreRadius * 1.75f,
            center = Offset(cx, cy),
        )

        // Photosphere solar disc with bright core & golden amber limb darkening
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFFF8D6),
                    Color(0xFFFFD54F),
                    Color(0xFFFFA726),
                ),
                center = Offset(cx - coreRadius * 0.15f, cy - coreRadius * 0.15f),
                radius = coreRadius * 1.08f,
            ),
            radius = coreRadius,
            center = Offset(cx, cy),
        )

        // Subtle lens sheen offset toward bottom-left
        val flareCenter = Offset(cx - coreRadius * 1.45f, cy + coreRadius * 1.05f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x28FFF9C4), Color.Transparent),
                center = flareCenter,
                radius = coreRadius * 0.55f,
            ),
            radius = coreRadius * 0.55f,
            center = flareCenter,
        )
    }
}

/**
 * Renders a realistic textured moon showing the exact current Islamic calendar phase
 * (Hilal crescent through Badr full moon to waning crescent) with earthshine, subtle
 * lunar maria/craters, atmospheric halo, and soft twinkling night stars.
 */
@Composable
fun RealisticMoonGraphic(
    phaseFraction: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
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

        // Outer moonlight atmospheric glow scaled gently with illumination
        val illumFactor = ((1.0 - cos(phaseFraction * 2.0 * PI)) * 0.5).toFloat()
        val glowAlpha = (0.18f + 0.34f * illumFactor).coerceIn(0.18f, 0.52f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = glowAlpha),
                    Color(0xFFB3C8FF).copy(alpha = glowAlpha * 0.5f),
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

        clipPath(discPath) {
            // Subtle earthshine on the unlit face so the full sphere remains faintly visible
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF283452).copy(alpha = 0.72f),
                        Color(0xFF131A2E).copy(alpha = 0.85f),
                    ),
                    center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                    radius = r * 1.25f,
                ),
                radius = r,
                center = center,
            )

            // Draw mathematically accurate sunlit lunar hemisphere using elliptical terminator
            val phasePath = buildLunarPhasePath(cx, cy, r, phaseFraction)
            clipPath(phasePath) {
                // Base lit lunar surface with soft shading
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFEF8),
                            Color(0xFFEAEFF7),
                            Color(0xFFC9D4E6),
                            Color(0xFF9BAAC4),
                        ),
                        center = Offset(cx + r * 0.18f, cy - r * 0.18f),
                        radius = r * 1.22f,
                    ),
                    radius = r,
                    center = center,
                )

                // Subtle realistic lunar maria & craters
                drawLunarSurfaceDetails(cx, cy, r)
            }

            // Very soft feathered shadow along the outer spherical edge for 3D depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color(0x38000818),
                    ),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
                blendMode = BlendMode.SrcOver,
            )
        }

        // Crisp subtle silver limb highlight on the lit side
        drawCircle(
            color = Color(0x30FFFFFF),
            radius = r,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9f),
        )
    }
}

private fun DrawScope.drawLunarSurfaceDetails(cx: Float, cy: Float, r: Float) {
    val mariaColor = Color(0x2B7E8CA6)
    val craterDark = Color(0x225E6B85)
    val craterRim = Color(0x20FFFFFF)

    // Large soft lunar seas (maria)
    drawOval(
        color = mariaColor,
        topLeft = Offset(cx - r * 0.58f, cy - r * 0.48f),
        size = androidx.compose.ui.geometry.Size(r * 0.65f, r * 0.55f),
    )
    drawOval(
        color = mariaColor,
        topLeft = Offset(cx + r * 0.08f, cy - r * 0.35f),
        size = androidx.compose.ui.geometry.Size(r * 0.50f, r * 0.42f),
    )
    drawOval(
        color = mariaColor.copy(alpha = 0.14f),
        topLeft = Offset(cx - r * 0.32f, cy + r * 0.08f),
        size = androidx.compose.ui.geometry.Size(r * 0.68f, r * 0.42f),
    )

    // Scattered delicate craters
    val craters = listOf(
        Triple(-0.25f, -0.18f, 0.11f),
        Triple(0.32f, -0.05f, 0.09f),
        Triple(0.14f, 0.28f, 0.13f),
        Triple(-0.42f, 0.22f, 0.08f),
        Triple(0.05f, -0.52f, 0.07f),
        Triple(-0.12f, 0.48f, 0.06f),
    )
    craters.forEach { (ox, oy, sr) ->
        val c = Offset(cx + r * ox, cy + r * oy)
        val cr = r * sr
        drawCircle(color = craterDark, radius = cr, center = c)
        drawCircle(
            color = craterRim,
            radius = cr * 0.85f,
            center = Offset(c.x + cr * 0.12f, c.y - cr * 0.12f),
        )
    }
}

/**
 * Constructs the lit portion of the lunar disc for any normalized phase:
 * - Waxing (0.0..0.5): right side is lit.
 * - Waning (0.5..1.0): left side is lit.
 * Terminator ellipse half-width = r * cos(phase * 2π).
 */
private fun buildLunarPhasePath(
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
