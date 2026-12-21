package com.tikk.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.FlameStart
import com.tikk.app.ui.theme.PurplePrimary
import com.tikk.app.ui.theme.PurpleSecondary
import com.tikk.app.ui.theme.SuccessGreen
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val color: Color,
    val rotationSpeed: Float
)

@Composable
fun ConfettiOverlay(
    trigger: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!trigger) return

    val progress = remember { Animatable(0f) }
    val particles = remember {
        val colors = listOf(
            PurplePrimary,
            PurpleSecondary,
            SuccessGreen,
            FlameStart,
            Color(0xFFFF5C77),
            Color(0xFF4FC3F7)
        )
        List(56) { index ->
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 0.25f + Random.nextFloat() * 0.55f
            ConfettiParticle(
                xFraction = 0.5f + (Random.nextFloat() - 0.5f) * 0.25f,
                startYFraction = 0.28f + (Random.nextFloat() - 0.5f) * 0.1f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.45f,
                sizeDp = 6f + Random.nextFloat() * 6f,
                color = colors[index % colors.size],
                rotationSpeed = (Random.nextFloat() - 0.5f) * 720f
            )
        }
    }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = LinearEasing)
        )
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = (1f - (t - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
        val gravity = 1.4f

        particles.forEach { p ->
            val x = (p.xFraction + p.vx * t) * size.width
            val y = (p.startYFraction + p.vy * t + 0.5f * gravity * t * t) * size.height
            val particleSize = p.sizeDp.dp.toPx()
            rotate(degrees = p.rotationSpeed * t, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - particleSize / 2f, y - particleSize / 2f),
                    size = Size(particleSize, particleSize * 0.65f)
                )
            }
        }
    }
}

