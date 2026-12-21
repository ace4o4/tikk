package com.tikk.app.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

private const val GLASS_LENS_AGSL = """
    uniform shader content;
    uniform float2 uSize;
    uniform float uCornerRadius;

    half4 main(float2 fragCoord) {
        float2 center = uSize * 0.5;
        float2 norm = (fragCoord - center) / max(center, float2(1.0));
        float edgeDist = max(abs(norm.x), abs(norm.y));
        // Refraction strongest in outer ~20% of the shape, centre undistorted
        float refractAmt = smoothstep(0.65, 1.0, edgeDist) * 5.0;
        float2 samplePos = clamp(fragCoord - norm * refractAmt, float2(0.0), uSize - float2(1.0));

        // Subtle <=1px chromatic split at outermost rim
        float chroma = smoothstep(0.82, 1.0, edgeDist) * 1.1;
        half r = content.eval(clamp(samplePos + float2(chroma, 0.0), float2(0.0), uSize)).r;
        half g = content.eval(samplePos).g;
        half b = content.eval(clamp(samplePos - float2(chroma, 0.0), float2(0.0), uSize)).b;
        half a = content.eval(samplePos).a;
        return half4(r, g, b, a);
    }
"""

/**
 * True Apple Liquid Glass material:
 * - Backdrop blur (18-24 dp) via Haze + very light tint (white 18% light / #1C1C1E 35% dark)
 * - AGSL edge refraction + <=1px chromatic rim on Android 13+
 * - Top-left bright specular rim & bottom-right softer rim + bottom inner shadow
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadius: Dp = 28.dp,
    stronger: Boolean = false,
    tiltX: Float = 0f,
    tiltY: Float = 0f
): Modifier {
    val colors = LocalTikkColors.current
    val fillAlpha = when {
        colors.isDark && stronger -> 0.45f
        colors.isDark -> 0.35f
        stronger -> 0.28f
        else -> 0.18f
    }
    val fill = if (colors.isDark) Color(0xFF1C1C1E).copy(alpha = fillAlpha) else Color.White.copy(alpha = fillAlpha)
    val fallbackFill = if (colors.isDark) Color(0xD91C1C1E) else Color(0xD9FFFFFF)

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.28f else 0.85f),
            Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.22f),
            if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
        ),
        start = Offset(tiltX * 16f, tiltY * 16f),
        end = Offset(400f + tiltX * 16f, 200f + tiltY * 16f)
    )

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(GLASS_LENS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val base = this
        .shadow(
            elevation = 12.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.10f)
        )
        .clip(shape)

    val blurred = if (hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = fill,
                tint = HazeTint(fill),
                blurRadius = 22.dp
            )
        )
    } else {
        base.background(fallbackFill)
    }

    val withLens = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null) {
        blurred.graphicsLayer {
            lensShader.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            lensShader.setFloatUniform("uCornerRadius", cornerRadius.toPx())
            renderEffect = RenderEffect.createRuntimeShaderEffect(lensShader, "content").asComposeRenderEffect()
        }
    } else {
        blurred
    }

    return withLens
        .drawBehind {
            val r = cornerRadius.toPx()
            // Top-left specular highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.55f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.28f
                ),
                cornerRadius = CornerRadius(r, r)
            )
            // Bottom inner shadow for glass thickness
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (colors.isDark) 0.22f else 0.06f)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                ),
                cornerRadius = CornerRadius(r, r)
            )
        }
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}
