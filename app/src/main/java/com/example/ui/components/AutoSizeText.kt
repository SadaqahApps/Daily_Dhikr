package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

/**
 * Responsive text composable that automatically scales the font size down when text
 * would otherwise clip, wrap excessively, or truncate on narrow screens (e.g. foldables).
 */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 8.sp,
    stepSp: Float = 0.5f,
    softWrap: Boolean = maxLines > 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val initialSp = remember(style.fontSize) {
        if (style.fontSize.isUnspecified) 14f else style.fontSize.value
    }
    val minSp = remember(minFontSize, initialSp) {
        minFontSize.value.coerceAtMost(initialSp)
    }

    var currentSizeSp by remember(text, initialSp, maxLines, minSp) {
        mutableFloatStateOf(initialSp)
    }
    var lastMeasuredWidthPx by remember(text, initialSp, maxLines, minSp) {
        mutableIntStateOf(-1)
    }

    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(
            fontSize = currentSizeSp.sp,
            fontWeight = fontWeight ?: style.fontWeight,
            lineHeight = if (!style.lineHeight.isUnspecified && currentSizeSp < initialSp) {
                (currentSizeSp * 1.24f).sp
            } else {
                style.lineHeight
            },
        ),
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = softWrap,
        overflow = overflow,
        onTextLayout = { result ->
            val measuredWidth = result.size.width
            // If available container width grew significantly (e.g. unfolding a foldable), allow scaling back up.
            if (lastMeasuredWidthPx > 0 && measuredWidth > lastMeasuredWidthPx + 12 && currentSizeSp < initialSp) {
                lastMeasuredWidthPx = measuredWidth
                currentSizeSp = initialSp
                return@Text
            }
            lastMeasuredWidthPx = measuredWidth

            val overflows = result.didOverflowWidth ||
                result.didOverflowHeight ||
                result.lineCount > maxLines
            if (overflows && currentSizeSp > minSp) {
                currentSizeSp = (currentSizeSp - stepSp).coerceAtLeast(minSp)
            }
        },
    )
}
