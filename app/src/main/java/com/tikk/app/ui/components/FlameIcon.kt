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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.FlameEnd
import com.tikk.app.ui.theme.FlameStart

@Composable
fun FlameIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    animateFlicker: Boolean = true,
    solidTint: Color? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "flameFlicker")
    val flicker by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flickerScale"
    )
    val scaleY = if (animateFlicker) flicker else 1f
    val path = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        path.reset()
        path.moveTo(w * 0.50f, h * 0.06f)
        path.cubicTo(
            w * 0.72f, h * 0.28f,
            w * 0.88f, h * 0.48f,
            w * 0.82f, h * 0.72f
        )
        path.cubicTo(
            w * 0.76f, h * 0.92f,
            w * 0.62f, h * 0.95f,
            w * 0.50f, h * 0.95f
        )
        path.cubicTo(
            w * 0.34f, h * 0.95f,
            w * 0.18f, h * 0.86f,
            w * 0.18f, h * 0.65f
        )
        path.cubicTo(
            w * 0.18f, h * 0.44f,
            w * 0.34f, h * 0.32f,
            w * 0.40f, h * 0.22f
        )
        path.cubicTo(
            w * 0.43f, h * 0.16f,
            w * 0.46f, h * 0.10f,
            w * 0.50f, h * 0.06f
        )
        path.close()

        scale(scaleX = 1f, scaleY = scaleY, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.95f)) {
            if (solidTint != null) {
                drawPath(path = path, color = solidTint)
            } else {
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(listOf(FlameStart, FlameEnd))
                )
            }
        }
    }
}

