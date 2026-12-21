package com.tikk.app.ui.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

object BloopBitmapRenderer {
    fun renderMoodBitmap(context: Context, mood: BloopMood, sizeDp: Int = 48): Bitmap {
        val density = context.resources.displayMetrics.density
        val px = (sizeDp * density).toInt().coerceAtLeast(48)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val androidCanvas = Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        val pose = BloopMoods.basePoseFor(mood)

        drawScope.draw(
            density = Density(density),
            layoutDirection = LayoutDirection.Ltr,
            canvas = ComposeCanvas(androidCanvas),
            size = Size(px.toFloat(), px.toFloat())
        ) {
            drawBloop(
                pose = pose,
                mood = mood,
                wobblePhase = 0f,
                enableWobble = false
            )
        }
        return bitmap
    }
}

