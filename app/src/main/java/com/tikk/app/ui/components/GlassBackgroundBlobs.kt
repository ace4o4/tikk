package com.tikk.app.ui.components

import androidx.compose.animation.animateColorAsState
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
import com.tikk.app.ui.theme.LocalTikkColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, theme-aware soft gradient background ("apnapan" vibe):
 * - Light: base #F6F8FF + sky blue #CFE0FF, lavender #E3DBFF, peach #FFE6DA (35% opacity)
 * - Dark: base #0C0F1A + deep blue #1E2B5C, indigo #2A2150, teal hint #10343A (35% opacity)
 * 60s ultra-slow drift; static in Reduce motion.
 */
@Composable
fun GlassBackgroundBlobs(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val baseColor by animateColorAsState(
        targetValue = if (colors.isDark) Color(0xFF0C0F1A) else Color(0xFFF6F8FF),
        animationSpec = tween(300),
        label = "bgBase"
    )
    val blob1Color by animateColorAsState(
        targetValue = if (colors.isDark) Color(0xFF1E2B5C) else Color(0xFFCFE0FF),
        animationSpec = tween(300),
        label = "blob1"
    )
    val blob2Color by animateColorAsState(
        targetValue = if (colors.isDark) Color(0xFF2A2150) else Color(0xFFE3DBFF),
        animationSpec = tween(300),
        label = "blob2"
    )
    val blob3Color by animateColorAsState(
        targetValue = if (colors.isDark) Color(0xFF10343A) else Color(0xFFFFE6DA),
        animationSpec = tween(300),
        label = "blob3"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bgBlobs60s")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blobPhase60s"
    )
    val t = if (reduceMotion) 0f else phase

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        val w = size.width
        val h = size.height
        val alpha = 0.36f

        val c1 = Offset(w * (0.20f + 0.08f * cos(t)), h * (0.18f + 0.06f * sin(t)))
        val r1 = maxOf(w, h) * 0.62f
        drawCircle(
            brush = Brush.radialGradient(listOf(blob1Color.copy(alpha = alpha), Color.Transparent), center = c1, radius = r1),
            radius = r1,
            center = c1
        )

        val c2 = Offset(w * (0.82f - 0.08f * sin(t)), h * (0.48f + 0.07f * cos(t)))
        val r2 = maxOf(w, h) * 0.58f
        drawCircle(
            brush = Brush.radialGradient(listOf(blob2Color.copy(alpha = alpha), Color.Transparent), center = c2, radius = r2),
            radius = r2,
            center = c2
        )

        val c3 = Offset(w * (0.35f + 0.07f * sin(t * 0.8f)), h * (0.85f - 0.06f * cos(t * 0.8f)))
        val r3 = maxOf(w, h) * 0.54f
        drawCircle(
            brush = Brush.radialGradient(listOf(blob3Color.copy(alpha = alpha), Color.Transparent), center = c3, radius = r3),
            radius = r3,
            center = c3
        )
    }
}
