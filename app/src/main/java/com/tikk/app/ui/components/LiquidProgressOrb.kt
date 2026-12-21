package com.tikk.app.ui.components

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.theme.LocalTikkColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact 72dp (default) liquid orb for the Streak Hero card:
 * 2-layer slow sine waves in accent gradient + percentage centred inside.
 */
@Composable
fun CompactLiquidOrb(
    progress: ProgressResult,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 72.dp
) {
    val colors = LocalTikkColors.current
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "compactOrbFraction"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "compactWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "compactWavePhase"
    )

    val effectivePhase = if (reduceMotion) 0f else wavePhase
    val wavePath1 = remember { Path() }
    val wavePath2 = remember { Path() }
    val pct = (animatedFraction * 100f).roundToInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "$pct percent complete today, ${progress.doneCount} of ${progress.totalCount} done"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterTop = h * (1f - animatedFraction.coerceIn(0.06f, 0.96f))

            drawCircle(color = colors.accent.copy(alpha = 0.10f))

            // Back wave layer
            val amp = if (reduceMotion) 0f else h * 0.045f
            val step = (w / 20f).coerceAtLeast(3f)
            wavePath2.reset()
            wavePath2.moveTo(0f, h)
            var x = 0f
            while (x <= w + step) {
                val y = waterTop + amp * sin((x / w) * 2f * PI.toFloat() + effectivePhase + 1.4f)
                wavePath2.lineTo(x, y)
                x += step
            }
            wavePath2.lineTo(w, h)
            wavePath2.close()
            drawPath(
                path = wavePath2,
                color = colors.accent.copy(alpha = 0.25f)
            )

            // Front wave layer
            wavePath1.reset()
            wavePath1.moveTo(0f, h)
            x = 0f
            while (x <= w + step) {
                val y = waterTop + amp * sin((x / w) * 2f * PI.toFloat() - effectivePhase)
                wavePath1.lineTo(x, y)
                x += step
            }
            wavePath1.lineTo(w, h)
            wavePath1.close()
            drawPath(
                path = wavePath1,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.45f), colors.accent.copy(alpha = 0.78f)),
                    startY = waterTop,
                    endY = h
                )
            )

            // Thin glass ring
            val strokePx = 2.5.dp.toPx()
            drawArc(
                color = colors.divider,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(w - strokePx, h - strokePx),
                style = Stroke(width = strokePx)
            )
            val sweep = 360f * animatedFraction
            if (sweep > 0.5f) {
                drawArc(
                    color = colors.accent,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(w - strokePx, h - strokePx),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Text(
            text = "$pct%",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            ),
            color = if (animatedFraction > 0.52f) Color.White else colors.textPrimary
        )
    }
}
