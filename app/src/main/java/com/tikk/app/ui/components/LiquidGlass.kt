package com.tikk.app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

/**
 * Clean frosted Apple-style glass (v5):
 * - Blur 20 dp via Haze on Android 12+, 85% solid fallback on Android 8-11
 * - Tint: white 55% (light) / #1A1D2B 55% (dark)
 * - Crisp 1 dp gradient border (white 70% top -> 20% bottom light; white 14% -> 4% dark)
 * - Soft shadow (y 8 dp, 8% opacity), keeping text & icons 100% crisp and readable.
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadius: Dp = 28.dp,
    stronger: Boolean = false
): Modifier {
    val colors = LocalTikkColors.current
    val fillAlpha = if (stronger) 0.68f else 0.55f
    val fill = if (colors.isDark) Color(0xFF1A1D2B).copy(alpha = fillAlpha) else Color.White.copy(alpha = fillAlpha)
    val fallbackFill = if (colors.isDark) Color(0xD91A1D2B) else Color(0xD9FFFFFF)

    val borderBrush = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
        } else {
            listOf(Color.White.copy(alpha = 0.70f), Color.White.copy(alpha = 0.20f))
        }
    )

    val base = this
        .shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.08f),
            spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.08f)
        )
        .clip(shape)

    val effects = com.tikk.app.util.LocalEffects.current
    val blurred = if (hazeState != null && effects.realBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = fill,
                tint = HazeTint(fill),
                blurRadius = 20.dp
            )
        )
    } else {
        base.background(fallbackFill)
    }

    return blurred.border(width = 1.dp, brush = borderBrush, shape = shape)
}
