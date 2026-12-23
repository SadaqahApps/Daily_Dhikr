package com.example.ui.tour

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared animation state & gesture choreography helpers driving the preserved 3D SVG hand,
 * spotlight cutout, tap ripples, and concise instructional captions across all 4 tour sections.
 */
@Stable
class TourDemoDriver {
    val handX = Animatable(0f)
    val handY = Animatable(0f)
    var handVisible by mutableStateOf(false)

    val tapDepthDp = Animatable(0f)
    val handScale = Animatable(1f)
    val handRotationDeg = Animatable(0f)
    val touchGlowAlpha = Animatable(0f)
    val rippleProgress = Animatable(0f)

    var spotlightRect by mutableStateOf<Rect?>(null)
    var spotlightCornerDp by mutableFloatStateOf(20f)
    var captionText by mutableStateOf("")
    var preferCardAtTop by mutableStateOf(false)

    suspend fun resetVisuals() {
        handVisible = false
        tapDepthDp.snapTo(0f)
        handScale.snapTo(1f)
        handRotationDeg.snapTo(0f)
        touchGlowAlpha.snapTo(0f)
        rippleProgress.snapTo(0f)
        spotlightRect = null
        spotlightCornerDp = 20f
    }

    suspend fun moveHandTo(
        target: Offset,
        durationMs: Int = 420,
    ) {
        if (!handVisible) {
            handX.snapTo(target.x)
            handY.snapTo(target.y)
            handVisible = true
        } else {
            coroutineScope {
                launch {
                    handX.animateTo(
                        target.x,
                        tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    handY.animateTo(
                        target.y,
                        tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    suspend fun performTap(
        at: Offset,
        moveMs: Int = 380,
    ) {
        moveHandTo(at, durationMs = moveMs)
        coroutineScope {
            launch { tapDepthDp.animateTo(-2.5f, tween(130, easing = FastOutSlowInEasing)) }
            launch { handScale.animateTo(1.04f, tween(130, easing = FastOutSlowInEasing)) }
        }
        coroutineScope {
            launch { tapDepthDp.animateTo(0f, tween(140, easing = FastOutSlowInEasing)) }
            launch { handScale.animateTo(0.90f, tween(140, easing = FastOutSlowInEasing)) }
            launch { touchGlowAlpha.animateTo(0.85f, tween(120)) }
        }
        coroutineScope {
            launch {
                rippleProgress.snapTo(0.05f)
                rippleProgress.animateTo(1f, tween(420, easing = LinearEasing))
                rippleProgress.snapTo(0f)
            }
            launch { touchGlowAlpha.animateTo(0f, tween(200)) }
            launch {
                tapDepthDp.animateTo(
                    0f,
                    spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                handScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    suspend fun performDrag(
        from: Offset,
        to: Offset,
        durationMs: Int = 820,
        tiltDeg: Float = -8f,
        onFraction: (Float) -> Unit = {},
    ) {
        moveHandTo(from, durationMs = 340)
        // Finger presses down onto exact target contact point
        coroutineScope {
            launch { tapDepthDp.animateTo(0f, tween(150, easing = FastOutSlowInEasing)) }
            launch { handScale.animateTo(0.91f, tween(150, easing = FastOutSlowInEasing)) }
            launch { touchGlowAlpha.animateTo(1f, tween(150)) }
            launch { handRotationDeg.animateTo(tiltDeg, tween(160)) }
        }
        delay(90L)

        // Smooth drag interpolation from 0f -> 1f while driving caller visual state in lockstep
        val progress = Animatable(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        ) {
            val f = value
            onFraction(f)
        }
    }

    /**
     * Variant of [performDrag] that continuously updates [handX] and [handY] via coroutineScope
     * so Compose frame rendering keeps the SVG hand glued to [from] -> [to].
     */
    suspend fun performContinuousDrag(
        from: Offset,
        to: Offset,
        durationMs: Int = 820,
        tiltDeg: Float = -8f,
        onFraction: (Float) -> Unit = {},
    ) {
        moveHandTo(from, durationMs = 320)
        coroutineScope {
            launch { tapDepthDp.animateTo(0f, tween(140, easing = FastOutSlowInEasing)) }
            launch { handScale.animateTo(0.91f, tween(140, easing = FastOutSlowInEasing)) }
            launch { touchGlowAlpha.animateTo(1f, tween(140)) }
            launch { handRotationDeg.animateTo(tiltDeg, tween(150)) }
        }
        delay(80L)

        val frac = Animatable(0f)
        coroutineScope {
            launch {
                handX.animateTo(to.x, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
            }
            launch {
                handY.animateTo(to.y, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
            }
            launch {
                frac.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing)) {
                    onFraction(value)
                }
            }
        }
        onFraction(1f)

        // Release finger gently
        coroutineScope {
            launch { touchGlowAlpha.animateTo(0f, tween(180)) }
            launch {
                tapDepthDp.animateTo(
                    0f,
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                handScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch { handRotationDeg.animateTo(0f, tween(200)) }
        }
    }
}

/**
 * Waits until [getter] produces a valid non-empty [Rect] whose 4 edges stop shifting between frames,
 * preventing premature captures during scroll, layout, or transition settle.
 */
suspend fun awaitSettledRect(
    timeoutMs: Long = 1000L,
    settleDelayMs: Long = 32L,
    getter: () -> Rect?,
): Rect? {
    var elapsed = 0L
    var previous: Rect? = null
    var stableMatches = 0
    while (elapsed < timeoutMs) {
        val current = getter()
        if (current != null && current.width > 1f && current.height > 1f) {
            if (previous != null &&
                kotlin.math.abs(current.left - previous.left) < 0.8f &&
                kotlin.math.abs(current.top - previous.top) < 0.8f &&
                kotlin.math.abs(current.right - previous.right) < 0.8f &&
                kotlin.math.abs(current.bottom - previous.bottom) < 0.8f
            ) {
                stableMatches++
                if (stableMatches >= 2) return current
            } else {
                stableMatches = 0
            }
            previous = current
        } else {
            stableMatches = 0
            previous = null
        }
        delay(settleDelayMs)
        elapsed += settleDelayMs
    }
    return getter() ?: previous
}

fun Rect.padded(px: Float, maxW: Float, maxH: Float): Rect = Rect(
    left = (left - px).coerceIn(4f, (maxW - 24f).coerceAtLeast(4f)),
    top = (top - px).coerceIn(4f, (maxH - 24f).coerceAtLeast(4f)),
    right = (right + px).coerceIn(24f, (maxW - 4f).coerceAtLeast(24f)),
    bottom = (bottom + px).coerceIn(24f, (maxH - 4f).coerceAtLeast(24f)),
)

fun Rect.pointAt(fx: Float, fy: Float): Offset =
    Offset(left + width * fx, top + height * fy)
