package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
 * Responsive text composable that automatically scales the font size down when the label
 * would otherwise clip or truncate inside a narrow button, card, or foldable screen.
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
    minFontSize: TextUnit = 9.sp,
    stepSp: Float = 0.75f,
    softWrap: Boolean = maxLines > 1,
) {
    val initialSp = remember(style) {
        if (style.fontSize.isUnspecified) 14f else style.fontSize.value
    }
    val minSp = remember(minFontSize, initialSp) {
        minFontSize.value.coerceAtMost(initialSp)
    }

    var currentSizeSp by remember(text, style, maxLines, minSp) {
        mutableFloatStateOf(initialSp)
    }

    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(
            fontSize = currentSizeSp.sp,
            fontWeight = fontWeight ?: style.fontWeight,
            lineHeight = if (!style.lineHeight.isUnspecified && currentSizeSp < initialSp) {
                (currentSizeSp * 1.25f).sp
            } else {
                style.lineHeight
            },
        ),
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = softWrap,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            val overflows = result.didOverflowWidth ||
                result.didOverflowHeight ||
                result.lineCount > maxLines
            if (overflows && currentSizeSp > minSp) {
                currentSizeSp = (currentSizeSp - stepSp).coerceAtLeast(minSp)
            }
        },
    )
}
