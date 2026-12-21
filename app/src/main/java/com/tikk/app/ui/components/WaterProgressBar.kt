package com.tikk.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.LocalTikkColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * 8dp glass-tube Water Progress Bar:
 * - Liquid in accent gradient with a moving wavy leading edge (2 sine layers)
 * - Tiny rising bubbles
 * - Soft highlight line on top
 * - Sloshes with a spring when progress increases
 */
@Composable
fun WaterProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    accentColor: Color = LocalTikkColors.current.accent,
    reduceMotion: Boolean = false
) {
    val colors = LocalTikkColors.current
    val clamped = progress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "waterProgressFill"
    )

    var prevProgress by remember { mutableFloatStateOf(clamped) }
    val sloshAmp = remember { Animatable(0f) }

    LaunchedEffect(clamped, reduceMotion) {
        if (!reduceMotion && clamped > prevProgress) {
            sloshAmp.snapTo(1f)
            sloshAmp.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 220f))
        }
        prevProgress = clamped
    }

    val phase = if (reduceMotion) {
        0f
    } else {
        val inf = rememberInfiniteTransition(label = "waterWave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waterWavePhase"
        ).value
    }

    val tubePath = remember { Path() }
    val liquidPath = remember { Path() }
    val darkerAccent = remember(accentColor) {
        Color(
            red = accentColor.red * 0.78f,
            green = accentColor.green * 0.78f,
            blue = accentColor.blue * 0.96f,
            alpha = 1f
        )
    }
    val lighterAccent = remember(accentColor) {
        Color(
            red = (accentColor.red + 0.22f).coerceAtMost(1f),
            green = (accentColor.green + 0.22f).coerceAtMost(1f),
            blue = (accentColor.blue + 0.14f).coerceAtMost(1f),
            alpha = 1f
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .border(
                width = 0.75.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.70f),
                shape = CircleShape
            )
    ) {
        val w = size.width
        val h = size.height
        val radius = h * 0.5f

        // Glass tube track
        drawRoundRect(
            color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider.copy(alpha = 0.65f),
            size = size,
            cornerRadius = CornerRadius(radius, radius)
        )

        if (animatedProgress <= 0.005f) return@Canvas

        tubePath.reset()
        tubePath.addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                cornerRadius = CornerRadius(radius, radius)
            )
        )

        clipPath(tubePath) {
            val baseX = (w * animatedProgress).coerceIn(0f, w)
            val amp = if (reduceMotion || animatedProgress >= 0.995f) 0f else {
                (h * 0.24f) * (1f + sloshAmp.value * 1.4f)
            }

            liquidPath.reset()
            liquidPath.moveTo(0f, 0f)
            if (amp > 0.05f) {
                val steps = 8
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val py = t * h
                    val w1 = sin(t * 4.5f + phase) * amp
                    val w2 = sin(t * 7.2f - phase * 1.4f) * (amp * 0.45f)
                    val px = (baseX + w1 + w2).coerceIn(0f, w)
                    if (i == 0) liquidPath.lineTo(px, 0f) else liquidPath.lineTo(px, py)
                }
            } else {
                liquidPath.lineTo(baseX, 0f)
                liquidPath.lineTo(baseX, h)
            }
            liquidPath.lineTo(0f, h)
            liquidPath.close()

            drawPath(
                path = liquidPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(darkerAccent, accentColor, lighterAccent),
                    startX = 0f,
                    endX = baseX.coerceAtLeast(1f)
                )
            )

            // Soft highlight line on top of liquid
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(radius * 0.5f, h * 0.22f),
                end = Offset((baseX - radius * 0.3f).coerceAtLeast(radius * 0.5f), h * 0.22f),
                strokeWidth = (h * 0.16f).coerceAtLeast(1f)
            )

            // Tiny rising bubbles inside the liquid
            if (!reduceMotion && baseX > h * 1.5f) {
                for (b in 0 until 3) {
                    val frac = ((phase / (2f * PI.toFloat())) + b * 0.33f) % 1f
                    val bx = (baseX * (0.25f + b * 0.28f)).coerceIn(h * 0.4f, baseX - h * 0.3f)
                    val by = h - frac * h
                    drawCircle(
                        color = Color.White.copy(alpha = 0.42f * (1f - frac * 0.5f)),
                        radius = (h * 0.13f).coerceAtLeast(1f),
                        center = Offset(bx, by)
                    )
                }
            }
        }
    }
}

