package com.tikk.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.theme.PurplePrimary
import com.tikk.app.ui.theme.PurpleSecondary
import com.tikk.app.ui.theme.SuccessGreen
import kotlin.math.roundToInt

@Composable
fun ProgressRing(
    progress: ProgressResult,
    modifier: Modifier = Modifier,
    ringSize: Dp = 180.dp,
    strokeWidth: Dp = 16.dp
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "ringFraction"
    )
    val animatedPercent by animateIntAsState(
        targetValue = progress.percentage.coerceIn(0, 100),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "ringPercent"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val isComplete = progress.totalCount > 0 && progress.percentage == 100

    val accessibilityLabel = if (progress.totalCount == 0) {
        "0 percent complete, add a task to start"
    } else {
        "$animatedPercent percent complete, ${progress.doneCount} of ${progress.totalCount} done"
    }

    val motivationalLine = when {
        progress.totalCount == 0 -> "Add a task to start"
        progress.percentage == 0 -> "Let's start!"
        progress.percentage < 50 -> "Keep going ✨"
        progress.percentage < 80 -> "Halfway there 💪"
        progress.percentage < 100 -> "Almost there 🔥"
        else -> "All done! 🎉"
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityLabel
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val strokePx = strokeWidth.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = 360f * animatedFraction
                if (sweep > 0.5f) {
                    val brush = if (isComplete) {
                        Brush.sweepGradient(listOf(SuccessGreen, SuccessGreen))
                    } else {
                        Brush.linearGradient(listOf(PurplePrimary, PurpleSecondary))
                    }
                    drawArc(
                        brush = brush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${(animatedFraction * 100f).roundToInt().coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isComplete) SuccessGreen else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (progress.totalCount > 0) {
            Text(
                text = "${progress.doneCount} of ${progress.totalCount} done",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = motivationalLine,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isComplete) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

