package com.tikk.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WaterProgressBar(
    level: () -> Float,
    velocity: () -> Float,
    modifier: Modifier = Modifier,
    track: Color = Color(0xFF5B7CFF).copy(alpha = 0.12f),
    liquid: List<Color> = listOf(Color(0xFF9CC3FF), Color(0xFF7C9CFF), Color(0xFFB8A6FF))
) {
    val t = rememberInfiniteTransition(label = "water")
    val phase by t.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "phase"
    )
    val path = remember { Path() }
    val clipPath = remember { Path() }

    Canvas(modifier) {
        val r = size.height / 2f
        val clip = RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r))
        drawRoundRect(track, cornerRadius = CornerRadius(r, r))
        val fill = (level().coerceIn(0f, 1f)) * size.width
        if (fill <= 0.5f) return@Canvas
        // waves grow while the level is moving (slosh), then calm down
        val amp = (1.2.dp.toPx() + abs(velocity()) * 6.dp.toPx()).coerceAtMost(4.dp.toPx())

        clipPath.reset()
        clipPath.addRoundRect(clip)
        clipPath(clipPath) {
            val liquidBrush = Brush.horizontalGradient(liquid, 0f, size.width)
            for (layer in 0..1) {
                path.reset()
                val ph = phase + layer * 1.7f
                val a = amp * (if (layer == 0) 1f else 0.6f)
                path.moveTo(0f, size.height)
                path.lineTo(0f, 0f)
                // wavy top surface
                var x = 0f
                while (x <= fill) {
                    path.lineTo(x, a * 0.35f * sin(x / 9.dp.toPx() + ph) + a * 0.35f)
                    x += 2f
                }
                // wavy leading edge
                var y = 0f
                while (y <= size.height) {
                    path.lineTo(fill + a * sin(y / 3.dp.toPx() + ph * 1.3f), y)
                    y += 1f
                }
                path.lineTo(0f, size.height)
                path.close()
                drawPath(
                    path = path,
                    brush = liquidBrush,
                    alpha = if (layer == 0) 0.55f else 1f
                )
            }
            // highlight line on top of the liquid
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(r, 1.5f),
                end = Offset((fill - r).coerceAtLeast(r), 1.5f),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
