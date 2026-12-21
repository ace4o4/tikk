package com.tikk.app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadius: Dp = 28.dp,
    stronger: Boolean = false
): Modifier {
    val colors = LocalTikkColors.current
    val fillAlpha = if (stronger) 0.72f else 0.55f
    val fill = colors.glassFill.copy(alpha = fillAlpha)
    val fallbackFill = colors.glassFillFallback
    val borderBrush = Brush.linearGradient(
        colors = listOf(colors.glassBorderTopLeft, colors.glassBorderBottomRight)
    )

    val base = this
        .shadow(
            elevation = 14.dp,
            shape = shape,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow
        )
        .clip(shape)

    val blurred = if (hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = fill,
                tint = HazeTint(fill),
                blurRadius = 28.dp
            )
        )
    } else {
        base.background(fallbackFill)
    }

    return blurred
        .drawBehind {
            // Subtle top inner highlight
            val r = cornerRadius.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.45f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.25f
                ),
                cornerRadius = CornerRadius(r, r)
            )
        }
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

