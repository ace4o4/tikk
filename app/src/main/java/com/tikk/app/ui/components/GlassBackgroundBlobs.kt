package com.tikk.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.tikk.app.ui.theme.LavenderBlob
import com.tikk.app.ui.theme.LocalTikkColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassBackgroundBlobs(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "bgBlobs")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 40_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blobPhase"
    )
    val t = if (reduceMotion) 0f else phase

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val w = size.width
        val h = size.height

        // Blob 1: Accent blue (8% opacity)
        val c1 = Offset(
            x = w * (0.25f + 0.10f * cos(t)),
            y = h * (0.22f + 0.08f * sin(t))
        )
        val r1 = maxOf(w, h) * 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = 0.09f), Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        // Blob 2: Soft lavender (7% opacity)
        val c2 = Offset(
            x = w * (0.78f - 0.10f * sin(t)),
            y = h * (0.58f + 0.09f * cos(t))
        )
        val r2 = maxOf(w, h) * 0.52f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(LavenderBlob.copy(alpha = 0.08f), Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )
    }
}

