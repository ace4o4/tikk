package com.tikk.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.ThemeMode
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Top-right round glass button that toggles Light <-> Dark with a 280ms morphing sun <-> moon icon.
 * Long-press opens a menu for Light / Dark / System.
 */
@Composable
fun SunMoonThemeButton(
    currentMode: ThemeMode,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    var showMenu by remember { mutableStateOf(false) }

    val morph by animateFloatAsState(
        targetValue = if (colors.isDark) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "sunMoonMorph"
    )

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    cornerRadius = 21.dp
                )
                .semantics {
                    contentDescription = if (colors.isDark) "Switch to light theme" else "Switch to dark theme"
                }
                .pointerInput(colors.isDark) {
                    detectTapGestures(
                        onTap = {
                            onSelectMode(if (colors.isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                        },
                        onLongPress = {
                            showMenu = true
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val rayAlpha = (1f - morph).coerceIn(0f, 1f)
                val bodyRadius = size.minDimension * (0.23f + 0.14f * morph)

                // Sun rays retract as morph -> 1
                if (rayAlpha > 0.02f) {
                    val innerR = size.minDimension * (0.33f - 0.08f * morph)
                    val outerR = size.minDimension * (0.45f - 0.15f * morph)
                    for (i in 0 until 8) {
                        val angle = (i * 45f) * (PI.toFloat() / 180f)
                        drawLine(
                            color = colors.textPrimary.copy(alpha = rayAlpha),
                            start = Offset(cx + cos(angle) * innerR, cy + sin(angle) * innerR),
                            end = Offset(cx + cos(angle) * outerR, cy + sin(angle) * outerR),
                            strokeWidth = 1.75.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Main circle
                drawCircle(
                    color = colors.textPrimary,
                    radius = bodyRadius,
                    center = Offset(cx, cy)
                )

                // Crescent cutout when morphing to Moon
                if (morph > 0.05f) {
                    val cutOffset = bodyRadius * (1.25f - 0.65f * morph)
                    drawCircle(
                        color = androidx.compose.ui.graphics.Color.Black,
                        radius = bodyRadius * 0.85f,
                        center = Offset(cx + cutOffset, cy - cutOffset * 0.6f),
                        blendMode = BlendMode.Clear
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (mode) {
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                                ThemeMode.SYSTEM -> "System"
                            } + if (currentMode == mode) " ✓" else ""
                        )
                    },
                    onClick = {
                        showMenu = false
                        onSelectMode(mode)
                    }
                )
            }
        }
    }
}

