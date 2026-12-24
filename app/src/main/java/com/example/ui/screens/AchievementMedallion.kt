package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.theme.LocalDhikrPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun OctagonalMedallion(
    icon: ImageVector,
    unlocked: Boolean,
    accentColor: Color,
    size: Dp,
    @DrawableRes badgeDrawableRes: Int? = null,
    lockedContentDescription: String = "Locked",
) {
    val lockedColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0f) },
        )
    }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (badgeDrawableRes != null) {
            if (unlocked) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val r = min(cx, cy) * 1.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r,
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                }
            }

            Image(
                painter = painterResource(id = badgeDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = if (unlocked) null else lockedColorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (unlocked) 1f else 0.44f),
            )
        } else {
            val outerFill = if (unlocked) accentColor else Color(0xFF706658)
            val outerStroke = if (unlocked) Color(0xFFFFF3D1).copy(alpha = 0.85f) else Color(0xFF938775).copy(alpha = 0.55f)
            val innerRingStroke = if (unlocked) Color(0xFFFFFFFF).copy(alpha = 0.36f) else Color(0xFF453E36).copy(alpha = 0.55f)
            val iconTint = if (unlocked) Color(0xFF231A0B) else Color(0xFF463E35)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val outerR = min(cx, cy) * 0.94f
                val innerR = outerR * 0.78f

                val outerPath = octagonPath(cx, cy, outerR)
                val innerPath = octagonPath(cx, cy, innerR)

                if (unlocked) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = outerR * 1.15f,
                        ),
                        radius = outerR * 1.15f,
                        center = Offset(cx, cy),
                    )
                }

                drawPath(
                    path = outerPath,
                    brush = Brush.linearGradient(
                        colors = if (unlocked) {
                            listOf(outerFill.copy(alpha = 0.98f), outerFill.copy(alpha = 0.78f))
                        } else {
                            listOf(Color(0xFF7A6E5E), Color(0xFF5D5346))
                        },
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height),
                    ),
                )
                drawPath(
                    path = outerPath,
                    color = outerStroke,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawPath(
                    path = innerPath,
                    color = innerRingStroke,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(size * 0.42f),
            )
        }

        if (!unlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1F2130))
                    .border(1.dp, Color(0x44FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = lockedContentDescription,
                    tint = Color(0xFFD6DAE6),
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

private fun octagonPath(cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    for (i in 0 until 8) {
        val angleRad = (i * 45.0 + 22.5) * PI / 180.0
        val x = cx + (radius * cos(angleRad)).toFloat()
        val y = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
internal fun BadgeDetailDialog(
    badge: AchievementBadge,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBgElevated,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OctagonalMedallion(
                    icon = badge.icon,
                    unlocked = badge.unlocked,
                    accentColor = badge.accentTint,
                    size = 96.dp,
                    badgeDrawableRes = badge.badgeDrawableRes,
                    lockedContentDescription = DhikrTranslations.ui("ach_locked", lang, "Locked"),
                )
                AutoSizeText(
                    text = badge.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minFontSize = 14.sp,
                )
                if (!badge.subtitle.isNullOrBlank()) {
                    AutoSizeText(
                        text = badge.subtitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.mutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        minFontSize = 10.sp,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (badge.unlocked) badge.accentTint.copy(alpha = 0.22f) else palette.subtleChipBg,
                    border = BorderStroke(
                        1.dp,
                        if (badge.unlocked) badge.accentTint else palette.cardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.unlocked) badge.accentTint else palette.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                        AutoSizeText(
                            text = if (badge.unlocked) {
                                DhikrTranslations.ui("ach_unlocked", lang, "Unlocked")
                            } else {
                                DhikrTranslations.ui("ach_locked", lang, "Locked")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (badge.unlocked) badge.accentTint else palette.secondaryText,
                            maxLines = 1,
                            minFontSize = 8.5.sp,
                        )
                    }
                }

                AutoSizeText(
                    text = badge.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    minFontSize = 10.sp,
                )

                HorizontalDivider(color = palette.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("ach_progress", lang, "Progress"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                    )
                    AutoSizeText(
                        text = "${badge.clampedCurrent} / ${badge.target}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.trackColor),
                ) {
                    if (badge.progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(badge.progress)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (badge.unlocked) badge.accentTint else palette.accent),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                AutoSizeText(
                    text = DhikrTranslations.ui("close_btn", lang, "Close"),
                    color = palette.onAccent,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
    )
}
