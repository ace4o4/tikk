package com.tikk.app.ui.wrapped

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.tikk.app.domain.WrappedSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

internal const val WRAPPED_TOTAL_SLIDES = 10
internal const val WRAPPED_CARD_WIDTH = 1080
internal const val WRAPPED_CARD_HEIGHT = 1920

internal fun clampWrappedSlideIndex(index: Int, totalSlides: Int = WRAPPED_TOTAL_SLIDES): Int {
    if (totalSlides <= 0) return 0
    return index.coerceIn(0, totalSlides - 1)
}

internal fun wrappedShareFileName(year: Int): String = "tikk-wrapped-$year.png"

internal fun renderWrappedCardBitmap(
    summary: WrappedSummary,
    hideTaskNames: Boolean
): Bitmap {
    val bmp = Bitmap.createBitmap(
        WRAPPED_CARD_WIDTH,
        WRAPPED_CARD_HEIGHT,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bmp)
    val w = WRAPPED_CARD_WIDTH.toFloat()
    val h = WRAPPED_CARD_HEIGHT.toFloat()

    // Soft layered background gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xFFF6F8FF.toInt(), 0xFFE9EEFF.toInt(), 0xFFDCE6FF.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w, h, bgPaint)

    // Subtle ambient blobs
    val blob1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.85f, h * 0.16f, 520f,
            0x337C96FF, 0x007C96FF,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(w * 0.85f, h * 0.16f, 520f, blob1)

    val blob2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.15f, h * 0.82f, 480f,
            0x30B8A6FF, 0x00B8A6FF,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(w * 0.15f, h * 0.82f, 480f, blob2)

    // Outer frosted card
    val cardRect = RectF(64f, 84f, w - 64f, h - 84f)
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, cardFill)

    val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            0xE6FFFFFF.toInt(), 0x265B7CFF,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, cardBorder)

    // Draw Bloop (pure Canvas gradients, no AGSL)
    drawBloopOnCanvas(canvas, cx = w * 0.5f, cy = 410f, size = 250f)

    val displayBold = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    val uiMedium = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    val uiBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5B7CFF.toInt()
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = uiBold
        letterSpacing = 0.12f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111113.toInt()
        textSize = 86f
        textAlign = Paint.Align.CENTER
        typeface = displayBold
    }
    val bigNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5B7CFF.toInt()
        textSize = 180f
        textAlign = Paint.Align.CENTER
        typeface = displayBold
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4A4A52.toInt()
        textSize = 42f
        textAlign = Paint.Align.CENTER
        typeface = uiMedium
    }
    val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF6B6B73.toInt()
        textSize = 30f
        typeface = uiMedium
    }
    val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111113.toInt()
        textSize = 54f
        typeface = displayBold
    }

    canvas.drawText("TIKK WRAPPED", w * 0.5f, 610f, eyebrowPaint)
    canvas.drawText("${summary.year}", w * 0.5f, 695f, titlePaint)
    canvas.drawText("${summary.totalCompleted}", w * 0.5f, 895f, bigNumberPaint)
    canvas.drawText(
        String.format(Locale.getDefault(), "tasks completed · %.1f/week", summary.avgPerWeek),
        w * 0.5f, 955f, subtitlePaint
    )

    // 2x2 stat grid
    val tileFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4F6FF.toInt() }
    val tileBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x1F5B7CFF
    }

    fun drawStatTile(left: Float, top: Float, right: Float, bottom: Float, label: String, value: String) {
        val rect = RectF(left, top, right, bottom)
        canvas.drawRoundRect(rect, 34f, 34f, tileFill)
        canvas.drawRoundRect(rect, 34f, 34f, tileBorder)
        canvas.drawText(label, left + 36f, top + 66f, statLabelPaint)
        canvas.drawText(value, left + 36f, top + 138f, statValuePaint)
    }

    val colGap = 28f
    val gridLeft = 112f
    val gridRight = w - 112f
    val tileW = (gridRight - gridLeft - colGap) / 2f
    val tileH = 185f
    val row1Top = 1035f
    val row2Top = row1Top + tileH + 28f

    drawStatTile(gridLeft, row1Top, gridLeft + tileW, row1Top + tileH, "Longest streak", "${summary.longestStreak} days")
    drawStatTile(gridLeft + tileW + colGap, row1Top, gridRight, row1Top + tileH, "Best month", summary.bestMonthName)
    drawStatTile(gridLeft, row2Top, gridLeft + tileW, row2Top + tileH, "Perfect days", "${summary.perfectDaysCount}")
    drawStatTile(gridLeft + tileW + colGap, row2Top, gridRight, row2Top + tileH, "Plans achieved", "${summary.plansAchievedCount}")

    // Personality banner
    val bannerRect = RectF(gridLeft, row2Top + tileH + 36f, gridRight, row2Top + tileH + 178f)
    val bannerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE9EEFF.toInt() }
    canvas.drawRoundRect(bannerRect, 34f, 34f, bannerFill)
    val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5B7CFF.toInt()
        textSize = 44f
        textAlign = Paint.Align.CENTER
        typeface = displayBold
    }
    canvas.drawText(
        summary.personalityTitle.uppercase(Locale.getDefault()),
        w * 0.5f,
        bannerRect.top + 66f,
        bannerTitlePaint
    )
    val repeatLine = if (!hideTaskNames && summary.topRepeatedTasks.isNotEmpty()) {
        "Top repeat: ${summary.topRepeatedTasks.first()}"
    } else {
        "Top repeat: Personal habit"
    }
    val smallBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4A4A52.toInt()
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = uiMedium
    }
    canvas.drawText(truncateText(repeatLine, 34), w * 0.5f, bannerRect.top + 114f, smallBodyPaint)

    // Footer
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8E8E93.toInt()
        textSize = 34f
        textAlign = Paint.Align.CENTER
        typeface = uiMedium
    }
    canvas.drawText("One tick at a time. · Tikk", w * 0.5f, h - 140f, footerPaint)

    return bmp
}

private fun truncateText(text: String, maxChars: Int): String {
    return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}

private fun drawBloopOnCanvas(canvas: Canvas, cx: Float, cy: Float, size: Float) {
    val bodyW = size * 0.86f
    val bodyH = size
    val left = cx - bodyW / 2f
    val top = cy - bodyH / 2f
    val bodyRect = RectF(left, top, left + bodyW, top + bodyH)

    // Soft shadow beneath Bloop
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x265B7CFF
    }
    canvas.drawOval(
        RectF(cx - bodyW * 0.36f, top + bodyH * 0.90f, cx + bodyW * 0.36f, top + bodyH * 1.05f),
        shadowPaint
    )

    // Clay/jelly rounded body
    val bodyPath = Path().apply {
        moveTo(cx, top)
        cubicTo(
            left + bodyW * 0.88f, top,
            left + bodyW, top + bodyH * 0.34f,
            left + bodyW, top + bodyH * 0.62f
        )
        cubicTo(
            left + bodyW, top + bodyH * 0.90f,
            left + bodyW * 0.78f, top + bodyH,
            cx, top + bodyH
        )
        cubicTo(
            left + bodyW * 0.22f, top + bodyH,
            left, top + bodyH * 0.90f,
            left, top + bodyH * 0.62f
        )
        cubicTo(
            left, top + bodyH * 0.34f,
            left + bodyW * 0.12f, top,
            cx, top
        )
        close()
    }

    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            left, top, left + bodyW, top + bodyH,
            intArrayOf(0xFFB5CCFF.toInt(), 0xFF7B9CFF.toInt(), 0xFF5B7CFF.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(bodyPath, bodyPaint)

    // Glossy specular highlight
    val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            left + bodyW * 0.32f, top + bodyH * 0.24f, bodyW * 0.26f,
            0xB8FFFFFF.toInt(), 0x00FFFFFF,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawOval(
        RectF(left + bodyW * 0.16f, top + bodyH * 0.10f, left + bodyW * 0.52f, top + bodyH * 0.36f),
        glossPaint
    )

    // Little arms
    val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7B9CFF.toInt() }
    canvas.drawOval(RectF(left - size * 0.10f, top + bodyH * 0.44f, left + size * 0.08f, top + bodyH * 0.64f), armPaint)
    canvas.drawOval(RectF(left + bodyW - size * 0.08f, top + bodyH * 0.36f, left + bodyW + size * 0.10f, top + bodyH * 0.56f), armPaint)

    // Blush
    val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FF9BB3 }
    canvas.drawOval(RectF(cx - bodyW * 0.34f, top + bodyH * 0.47f, cx - bodyW * 0.18f, top + bodyH * 0.55f), blushPaint)
    canvas.drawOval(RectF(cx + bodyW * 0.18f, top + bodyH * 0.47f, cx + bodyW * 0.34f, top + bodyH * 0.55f), blushPaint)

    // Eyes
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF141418.toInt() }
    val eyeW = size * 0.10f
    val eyeH = size * 0.14f
    val eyeOffsetX = bodyW * 0.17f
    val eyeCy = top + bodyH * 0.41f
    canvas.drawOval(RectF(cx - eyeOffsetX - eyeW / 2f, eyeCy - eyeH / 2f, cx - eyeOffsetX + eyeW / 2f, eyeCy + eyeH / 2f), eyePaint)
    canvas.drawOval(RectF(cx + eyeOffsetX - eyeW / 2f, eyeCy - eyeH / 2f, cx + eyeOffsetX + eyeW / 2f, eyeCy + eyeH / 2f), eyePaint)

    // Eye highlights
    val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val hlR = eyeW * 0.22f
    canvas.drawCircle(cx - eyeOffsetX - eyeW * 0.18f, eyeCy - eyeH * 0.20f, hlR, hlPaint)
    canvas.drawCircle(cx + eyeOffsetX - eyeW * 0.18f, eyeCy - eyeH * 0.20f, hlR, hlPaint)

    // Smile
    val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF141418.toInt()
        style = Paint.Style.STROKE
        strokeWidth = size * 0.022f
        strokeCap = Paint.Cap.ROUND
    }
    val smileRect = RectF(cx - size * 0.07f, eyeCy + size * 0.02f, cx + size * 0.07f, eyeCy + size * 0.12f)
    canvas.drawArc(smileRect, 15f, 150f, false, smilePaint)
    @Suppress("UNUSED_VARIABLE")
    val unused = bodyRect
}

internal suspend fun writeWrappedCardPng(
    context: Context,
    summary: WrappedSummary,
    hideTaskNames: Boolean
): File = withContext(Dispatchers.Default) {
    val bmp = renderWrappedCardBitmap(summary, hideTaskNames)
    try {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val outFile = File(dir, wrappedShareFileName(summary.year))
        FileOutputStream(outFile).use { fos ->
            check(bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                "Failed to encode Wrapped PNG"
            }
        }
        outFile
    } finally {
        bmp.recycle()
    }
}

internal fun buildWrappedShareIntent(context: Context, file: File): Intent {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, "Share Tikk Wrapped").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

internal suspend fun saveWrappedCardToGallery(
    context: Context,
    summary: WrappedSummary,
    hideTaskNames: Boolean
): Boolean = withContext(Dispatchers.Default) {
    val bmp = renderWrappedCardBitmap(summary, hideTaskNames)
    try {
        val fileName = "Tikk-Wrapped-${summary.year}-${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Tikk")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { os ->
                check(bmp.compress(Bitmap.CompressFormat.PNG, 100, os))
            } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Tikk"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { os ->
                check(bmp.compress(Bitmap.CompressFormat.PNG, 100, os))
            }
            @Suppress("DEPRECATION")
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.DATA, outFile.absolutePath)
            }
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            true
        }
    } finally {
        bmp.recycle()
    }
}

