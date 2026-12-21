package com.tikk.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.PurplePrimary
import com.tikk.app.ui.theme.SuccessGreen

@Composable
fun TikkCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    accentColor: Color = PurplePrimary
) {
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkboxScale"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "checkDraw"
    )
    val fillColor by animateColorAsState(
        targetValue = if (checked) SuccessGreen else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "checkFill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) SuccessGreen else accentColor.copy(alpha = 0.7f),
        animationSpec = tween(durationMillis = 180),
        label = "checkBorder"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox
            ) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(24.dp)
                .scale(scale)
        ) {
            val radius = size.minDimension / 2f
            if (fillColor.alpha > 0f) {
                drawCircle(color = fillColor, radius = radius)
            }
            drawCircle(
                color = borderColor,
                radius = radius - 1.dp.toPx(),
                style = Stroke(width = 2.dp.toPx())
            )

            if (checkProgress > 0.01f) {
                val fullPath = Path().apply {
                    moveTo(size.width * 0.26f, size.height * 0.52f)
                    lineTo(size.width * 0.43f, size.height * 0.69f)
                    lineTo(size.width * 0.74f, size.height * 0.34f)
                }
                val measure = PathMeasure()
                measure.setPath(fullPath, false)
                val partial = Path()
                measure.getSegment(0f, measure.length * checkProgress, partial, true)
                drawPath(
                    path = partial,
                    color = Color.White,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

