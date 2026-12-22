package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.data.translations.TransliterationLocalizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun renderDuaCardBitmap(
    context: Context,
    frame: IslamicFramePreset,
    title: String,
    arabic: String,
    transliteration: String,
    translation: String,
    reference: String,
    targetCount: Int,
    dhikrId: String = "",
    lang: AppLanguage,
    width: Int,
    height: Int,
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val s = width / 1080f

    // 1. Background: full-bleed photographic Islamic watermark artwork (center-cropped cleanly)
    val art = runCatching { BitmapFactory.decodeResource(context.resources, frame.artworkRes) }.getOrNull()
    if (art != null) {
        drawCenterCrop(canvas, art, width, height)
        art.recycle()
    } else {
        drawGradientBackground(canvas, frame, width, height)
    }
    // Ultra-subtle center veil preserves crisp photographic watermarks while ensuring clear text readability
    val veilColor = if (frame.isDark) 0x24071426.toInt() else 0x1AFFFFFF.toInt()
    val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f,
            height * 0.46f,
            width * 0.56f,
            veilColor,
            0x00000000,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veilPaint)

    // 2. Typography setup
    val arabicTypeface = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
        ?: Typeface.SERIF
    val headingTypeface = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull()
        ?: Typeface.SERIF
    val bodyTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
        ?: Typeface.SANS_SERIF

    val sideInset = width * frame.sideInsetFactor
    val contentLeft = sideInset.toInt()
    val contentWidth = (width - sideInset * 2f).toInt().coerceAtLeast(100)
    val topSafeY = height * frame.topInsetFactor
    val watermarkReserveY = height * (1f - frame.bottomInsetFactor)
    val availableHeight = (watermarkReserveY - topSafeY).coerceAtLeast(180f * s)

    // 3. Measure & auto-scale all text blocks to guarantee zero clipping
    var titleSize = 33f * s
    var arabicSize = if (height > width) 62f * s else 54f * s
    var translitSize = 24f * s
    var translationSize = 26f * s
    var refSize = 21f * s

    val reciteText = when {
        dhikrId == "m_la_ilaha_10" -> DhikrTranslations.ui("tahlil_recite_range", lang, "Recite 10× or 100×")
        targetCount > 1 -> DhikrTranslations.uiFormat("recite_count_label", lang, "Recite {0}×", targetCount)
        else -> DhikrTranslations.ui("recite_once", lang, "Recite once")
    }
    val footerMeta = buildString {
        if (reference.isNotBlank()) append(reference.trim())
        if (reference.isNotBlank() && reciteText.isNotBlank()) append("  •  ")
        append(reciteText)
    }

    var titleLayout: StaticLayout? = null
    lateinit var arabicLayout: StaticLayout
    var translitLayout: StaticLayout? = null
    var translationLayout: StaticLayout? = null
    lateinit var metaLayout: StaticLayout
    var totalBlockHeight = 0f

    var gapTitleArabic = 24f * s
    var gapArabicTranslit = 22f * s
    var gapTranslitTranslation = 16f * s
    var gapBeforeMeta = 26f * s
    var dividerGap = 20f * s

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.frameSecondary
        strokeWidth = 2f * s
    }
    val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.framePrimary
        style = Paint.Style.FILL
    }

    for (attempt in 0 until 16) {
        val shadowColor = if (frame.isDark) 0x5A000000 else 0x00000000
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.titleColor
            textSize = titleSize
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
            letterSpacing = 0.02f
            if (frame.isDark) setShadowLayer(4f * s, 0f, 1.5f * s, shadowColor)
        }
        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.arabicColor
            textSize = arabicSize
            typeface = arabicTypeface
            if (frame.isDark) setShadowLayer(6f * s, 0f, 2f * s, shadowColor)
        }
        val translitUsesArabic = TransliterationLocalizer.usesArabicFont(lang)
        val translitNonLatin = translitUsesArabic || lang == AppLanguage.BENGALI || lang == AppLanguage.RUSSIAN
        val translitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.mutedColor
            textSize = if (translitUsesArabic) translitSize * 1.15f else translitSize
            typeface = when {
                translitUsesArabic -> arabicTypeface
                translitNonLatin -> bodyTypeface
                else -> Typeface.create(bodyTypeface, Typeface.ITALIC)
            }
            if (frame.isDark) setShadowLayer(3.5f * s, 0f, 1f * s, shadowColor)
        }
        val transPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.bodyColor
            textSize = translationSize
            typeface = bodyTypeface
            if (frame.isDark) setShadowLayer(4f * s, 0f, 1.5f * s, shadowColor)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.titleColor
            textSize = refSize
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.02f
            if (frame.isDark) setShadowLayer(3.5f * s, 0f, 1f * s, shadowColor)
        }

        titleLayout = if (title.isNotBlank()) buildCenteredLayout(title, titlePaint, contentWidth, 1.18f) else null
        arabicLayout = buildCenteredLayout(arabic, arabicPaint, contentWidth, 1.48f)
        translitLayout = if (transliteration.isNotBlank()) {
            buildCenteredLayout(transliteration, translitPaint, contentWidth, 1.32f)
        } else null
        translationLayout = if (translation.isNotBlank()) {
            buildCenteredLayout(translation, transPaint, contentWidth, 1.35f)
        } else null
        metaLayout = buildCenteredLayout(footerMeta, metaPaint, contentWidth, 1.2f)

        totalBlockHeight = (titleLayout?.let { it.height + gapTitleArabic } ?: 0f) + arabicLayout.height
        if (translitLayout != null || translationLayout != null) {
            totalBlockHeight += dividerGap + gapArabicTranslit * 0.7f
        }
        if (translitLayout != null) totalBlockHeight += translitLayout.height
        if (translitLayout != null && translationLayout != null) totalBlockHeight += gapTranslitTranslation
        if (translationLayout != null) totalBlockHeight += translationLayout.height
        totalBlockHeight += gapBeforeMeta + metaLayout.height

        if (totalBlockHeight <= availableHeight) break

        val factor = (availableHeight / totalBlockHeight).coerceIn(0.76f, 0.92f)
        titleSize = (titleSize * factor).coerceAtLeast(16f * s)
        arabicSize = (arabicSize * factor).coerceAtLeast(21f * s)
        translitSize = (translitSize * factor).coerceAtLeast(13f * s)
        translationSize = (translationSize * factor).coerceAtLeast(14f * s)
        refSize = (refSize * factor).coerceAtLeast(12f * s)
        gapTitleArabic *= 0.9f
        gapArabicTranslit *= 0.9f
        gapTranslitTranslation *= 0.9f
        gapBeforeMeta *= 0.9f
        dividerGap *= 0.9f
    }

    // 4. Draw text vertically centered within the safe area
    var y = topSafeY + ((availableHeight - totalBlockHeight) / 2f).coerceAtLeast(0f)

    titleLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height + gapTitleArabic
    }

    drawLayout(canvas, arabicLayout, contentLeft.toFloat(), y)
    y += arabicLayout.height

    if (translitLayout != null || translationLayout != null) {
        y += dividerGap * 0.5f
        val midX = width / 2f
        val lineHalf = 86f * s
        canvas.drawLine(midX - lineHalf, y, midX + lineHalf, y, dividerPaint)
        drawEightPointStar(canvas, midX, y, 8.5f * s, accentFill)
        y += dividerGap * 0.5f + gapArabicTranslit * 0.7f
    }

    translitLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height + if (translationLayout != null) gapTranslitTranslation else 0f
    }

    translationLayout?.let {
        drawLayout(canvas, it, contentLeft.toFloat(), y)
        y += it.height
    }

    y += gapBeforeMeta
    drawLayout(canvas, metaLayout, contentLeft.toFloat(), y)

    // 5. Small bottom-center Daily Dhikr logo & watermark
    drawBottomWatermark(context, canvas, frame, width, height, bodyTypeface, s)

    return bitmap
}

private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
    val srcAspect = src.width.toFloat() / src.height.toFloat()
    val dstAspect = dstW.toFloat() / dstH.toFloat()
    val srcRect = if (srcAspect > dstAspect) {
        val cropW = (src.height * dstAspect).toInt()
        val left = (src.width - cropW) / 2
        Rect(left, 0, left + cropW, src.height)
    } else {
        val cropH = (src.width / dstAspect).toInt()
        val top = (src.height - cropH) / 2
        Rect(0, top, src.width, top + cropH)
    }
    val dstRect = Rect(0, 0, dstW, dstH)
    canvas.drawBitmap(src, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
}

private fun drawGradientBackground(canvas: Canvas, frame: IslamicFramePreset, width: Int, height: Int) {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(frame.bgTop, frame.bgMid, frame.bgBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f, height * 0.42f, width * 0.65f,
            frame.glowColor, 0x00000000,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
}

private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
    val p = Path()
    val innerR = r * 0.48f
    for (i in 0 until 16) {
        val angle = (i * PI / 8.0) - (PI / 2.0)
        val radius = if (i % 2 == 0) r else innerR
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    canvas.drawPath(p, paint)
}

private fun buildCenteredLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    lineSpacingMultiplier: Float,
): StaticLayout {
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(0f, lineSpacingMultiplier)
        .setIncludePad(false)
        .build()
}

private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
}

private fun drawBottomWatermark(
    context: Context,
    canvas: Canvas,
    frame: IslamicFramePreset,
    width: Int,
    height: Int,
    bodyTypeface: Typeface,
    s: Float,
) {
    val label = "Daily Dhikr"
    val centerY = height - if (height > width) 104f * s else 86f * s
    val pillColor = if (frame.isDark) 0x88071422.toInt() else 0xA8FFFFFF.toInt()
    val textColor = if (frame.isDark) 0xF0FFFFFF.toInt() else 0xFF23302B.toInt()

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 21f * s
        typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        letterSpacing = 0.04f
    }
    val logoSize = 36f * s
    val gap = 10f * s
    val textWidth = labelPaint.measureText(label)
    val contentW = logoSize + gap + textWidth
    val padH = 18f * s
    val padV = 10f * s
    val pillRect = RectF(
        width / 2f - contentW / 2f - padH,
        centerY - logoSize / 2f - padV,
        width / 2f + contentW / 2f + padH,
        centerY + logoSize / 2f + padV,
    )
    canvas.drawRoundRect(
        pillRect,
        pillRect.height() / 2f,
        pillRect.height() / 2f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillColor },
    )

    val startX = width / 2f - contentW / 2f
    val logoCx = startX + logoSize / 2f
    val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0E4036.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(logoCx, centerY, logoSize / 2f, badgeBg)

    val rawIcon = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_dhikr_foreground)
    }.getOrNull()
    if (rawIcon != null) {
        val iconSide = (logoSize * 0.88f).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(rawIcon, iconSide, iconSide, true)
        val clipPath = Path().apply {
            addCircle(logoCx, centerY, logoSize * 0.48f, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(scaled, logoCx - iconSide / 2f, centerY - iconSide / 2f, null)
        canvas.restore()
        if (scaled != rawIcon) scaled.recycle()
        rawIcon.recycle()
    } else {
        drawEightPointStar(canvas, logoCx, centerY, logoSize * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.framePrimary
        })
    }

    val fm = labelPaint.fontMetrics
    val baseline = centerY - (fm.ascent + fm.descent) / 2f
    canvas.drawText(label, startX + logoSize + gap, baseline, labelPaint)
}
