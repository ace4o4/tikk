package com.tikk.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

data class TikkExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceFlat: Color,
    val glassFill: Color,
    val glassFillFallback: Color,
    val glassBorderTopLeft: Color,
    val glassBorderBottomRight: Color,
    val glassShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val pillBlack: Color,
    val pillText: Color,
    val accent: Color,
    val doneStrike: Color
)

private val LightExtended = TikkExtendedColors(
    isDark = false,
    background = LightBackground,
    surfaceFlat = LightSurfaceFlat,
    glassFill = LightGlassFill,
    glassFillFallback = LightGlassFillFallback,
    glassBorderTopLeft = LightGlassBorderTopLeft,
    glassBorderBottomRight = LightGlassBorderBottomRight,
    glassShadow = LightGlassShadow,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    divider = LightDivider,
    pillBlack = LightPillBlack,
    pillText = LightPillText,
    accent = LightAccent,
    doneStrike = LightAccent.copy(alpha = 0.70f)
)

private val DarkExtended = TikkExtendedColors(
    isDark = true,
    background = DarkBackground,
    surfaceFlat = DarkSurfaceFlat,
    glassFill = DarkGlassFill,
    glassFillFallback = DarkGlassFillFallback,
    glassBorderTopLeft = DarkGlassBorderTopLeft,
    glassBorderBottomRight = DarkGlassBorderBottomRight,
    glassShadow = DarkGlassShadow,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = DarkDivider,
    pillBlack = DarkPillBlack,
    pillText = DarkPillText,
    accent = DarkAccent,
    doneStrike = DarkAccent.copy(alpha = 0.70f)
)

val LocalTikkColors = staticCompositionLocalOf { LightExtended }

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    secondary = LightAccent,
    onSecondary = Color.White,
    tertiary = FlameEnd,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurfaceFlat,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFECECF0),
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider,
    error = DangerRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF0B0B0D),
    secondary = DarkAccent,
    onSecondary = Color(0xFF0B0B0D),
    tertiary = FlameEnd,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceFlat,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF242428),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider,
    error = DangerRed,
    onError = Color.White
)

val TikkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TikkTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtended else LightExtended

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalTikkColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TikkTypography,
            shapes = TikkShapes,
            content = content
        )
    }
}
