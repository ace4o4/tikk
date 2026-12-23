package com.tikk.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.FlameEnd
import com.tikk.app.ui.theme.FlameStart

/**
 * Proper multi-tongue flame icon with inner core, using the #FFB340 -> #FF6A3D gradient.
 */
@Composable
fun FlameIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    animateFlicker: Boolean = true,
    solidTint: Color? = null,
    isCoolFlame: Boolean = false,
    showGlow: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "flameFlicker")
    val flickerY by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flickerY"
    )
    val flickerX by infiniteTransition.animateFloat(
        initialValue = 1.03f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flickerX"
    )
    val sx = if (animateFlicker) flickerX else 1f
    val sy = if (animateFlicker) flickerY else 1f

    val outerPath = remember { Path() }
    val innerPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        if (showGlow) {
            val glowColor = if (isCoolFlame) Color(0xFF56CCF2) else Color(0xFFFF8A3D)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.58f),
                    radius = maxOf(w, h) * 0.72f
                ),
                center = Offset(w * 0.5f, h * 0.58f),
                radius = maxOf(w, h) * 0.72f
            )
        }

        // Outer flame with 3 distinct tongues
        outerPath.reset()
        outerPath.moveTo(w * 0.50f, h * 0.06f)
        outerPath.cubicTo(w * 0.60f, h * 0.22f, w * 0.70f, h * 0.30f, w * 0.68f, h * 0.44f)
        outerPath.cubicTo(w * 0.75f, h * 0.39f, w * 0.78f, h * 0.33f, w * 0.79f, h * 0.27f)
        outerPath.cubicTo(w * 0.87f, h * 0.39f, w * 0.88f, h * 0.53f, w * 0.83f, h * 0.67f)
        outerPath.cubicTo(w * 0.77f, h * 0.85f, w * 0.64f, h * 0.94f, w * 0.50f, h * 0.94f)
        outerPath.cubicTo(w * 0.33f, h * 0.94f, w * 0.19f, h * 0.83f, w * 0.16f, h * 0.64f)
        outerPath.cubicTo(w * 0.13f, h * 0.47f, w * 0.21f, h * 0.33f, w * 0.30f, h * 0.24f)
        outerPath.cubicTo(w * 0.31f, h * 0.32f, w * 0.34f, h * 0.39f, w * 0.39f, h * 0.42f)
        outerPath.cubicTo(w * 0.38f, h * 0.28f, w * 0.43f, h * 0.16f, w * 0.50f, h * 0.06f)
        outerPath.close()

        // Inner brighter flame core
        innerPath.reset()
        innerPath.moveTo(w * 0.50f, h * 0.48f)
        innerPath.cubicTo(w * 0.59f, h * 0.58f, w * 0.63f, h * 0.68f, w * 0.59f, h * 0.78f)
        innerPath.cubicTo(w * 0.56f, h * 0.86f, w * 0.53f, h * 0.89f, w * 0.50f, h * 0.89f)
        innerPath.cubicTo(w * 0.44f, h * 0.89f, w * 0.39f, h * 0.84f, w * 0.38f, h * 0.75f)
        innerPath.cubicTo(w * 0.37f, h * 0.65f, w * 0.43f, h * 0.56f, w * 0.50f, h * 0.48f)
        innerPath.close()

        scale(scaleX = sx, scaleY = sy, pivot = Offset(w * 0.5f, h * 0.94f)) {
            if (solidTint != null) {
                drawPath(outerPath, color = solidTint)
                drawPath(innerPath, color = Color.White.copy(alpha = 0.35f))
            } else if (isCoolFlame) {
                drawPath(
                    outerPath,
                    brush = Brush.verticalGradient(listOf(Color(0xFF56CCF2), Color(0xFF2F80ED)))
                )
                drawPath(
                    innerPath,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE0F7FF), Color(0xFF56CCF2).copy(alpha = 0.85f))
                    )
                )
            } else {
                drawPath(
                    outerPath,
                    brush = Brush.verticalGradient(listOf(FlameStart, FlameEnd))
                )
                drawPath(
                    innerPath,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFF1B8), FlameStart.copy(alpha = 0.85f))
                    )
                )
            }
        }
    }
}
