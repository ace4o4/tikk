package com.tikk.app.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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

enum class AppThemePalette(val label: String, val previewBgHex: Long, val previewAccentHex: Long) {
    DEFAULT("Default", 0xFFF5F5F7, 0xFF5B7CFF),
    MIDNIGHT("Midnight", 0xFF0A1024, 0xFF7C96FF),
    SAKURA("Sakura", 0xFFFFF3F6, 0xFFE86A92),
    MINT("Mint", 0xFFF0FAF5, 0xFF2EB886),
    SUNSET("Sunset", 0xFFFFF6EE, 0xFFFF7A45),
    MONO("Mono", 0xFFF4F4F5, 0xFF18181B),
    WINTER("Winter", 0xFFEEF5FF, 0xFF4A90FF)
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

fun paletteColorsFor(palette: AppThemePalette, darkTheme: Boolean): TikkExtendedColors {
    val baseExtended = if (darkTheme) DarkExtended else LightExtended
    return when (palette) {
        AppThemePalette.DEFAULT -> baseExtended
        AppThemePalette.MIDNIGHT -> if (darkTheme) {
            DarkExtended.copy(
                background = Color(0xFF0A1024),
                surfaceFlat = Color(0xFF121A36),
                glassFill = Color(0x8C162044),
                accent = Color(0xFF7C96FF),
                doneStrike = Color(0xFF7C96FF).copy(alpha = 0.70f)
            )
        } else {
            LightExtended.copy(
                background = Color(0xFFEDF1FC),
                surfaceFlat = Color(0xFFF9FAFF),
                accent = Color(0xFF3E5CE6),
                doneStrike = Color(0xFF3E5CE6).copy(alpha = 0.70f)
            )
        }
        AppThemePalette.SAKURA -> if (darkTheme) {
            DarkExtended.copy(background = Color(0xFF1A1016), surfaceFlat = Color(0xFF251720), accent = Color(0xFFFF85AD), doneStrike = Color(0xFFFF85AD).copy(alpha = 0.70f))
        } else {
            LightExtended.copy(background = Color(0xFFFFF3F6), accent = Color(0xFFE86A92), doneStrike = Color(0xFFE86A92).copy(alpha = 0.70f))
        }
        AppThemePalette.MINT -> if (darkTheme) {
            DarkExtended.copy(background = Color(0xFF0D1A15), surfaceFlat = Color(0xFF14261E), accent = Color(0xFF4CE0A8), doneStrike = Color(0xFF4CE0A8).copy(alpha = 0.70f))
        } else {
            LightExtended.copy(background = Color(0xFFF0FAF5), accent = Color(0xFF2EB886), doneStrike = Color(0xFF2EB886).copy(alpha = 0.70f))
        }
        AppThemePalette.SUNSET -> if (darkTheme) {
            DarkExtended.copy(background = Color(0xFF1C120D), surfaceFlat = Color(0xFF291A12), accent = Color(0xFFFF9364), doneStrike = Color(0xFFFF9364).copy(alpha = 0.70f))
        } else {
            LightExtended.copy(background = Color(0xFFFFF6EE), accent = Color(0xFFFF7A45), doneStrike = Color(0xFFFF7A45).copy(alpha = 0.70f))
        }
        AppThemePalette.MONO -> if (darkTheme) {
            DarkExtended.copy(background = Color(0xFF09090B), surfaceFlat = Color(0xFF18181B), accent = Color(0xFFE4E4E7), doneStrike = Color(0xFFE4E4E7).copy(alpha = 0.70f))
        } else {
            LightExtended.copy(background = Color(0xFFF4F4F5), accent = Color(0xFF18181B), doneStrike = Color(0xFF18181B).copy(alpha = 0.70f))
        }
        AppThemePalette.WINTER -> if (darkTheme) {
            DarkExtended.copy(background = Color(0xFF0D1526), surfaceFlat = Color(0xFF142038), accent = Color(0xFF6FB1FF), doneStrike = Color(0xFF6FB1FF).copy(alpha = 0.70f))
        } else {
            LightExtended.copy(background = Color(0xFFEEF5FF), accent = Color(0xFF4A90FF), doneStrike = Color(0xFF4A90FF).copy(alpha = 0.70f))
        }
    }
}

@Composable
fun TikkTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    palette: AppThemePalette = AppThemePalette.DEFAULT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val target = paletteColorsFor(palette, darkTheme)
    val animSpec = tween<Color>(durationMillis = 300)
    val extended = target.copy(
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        surfaceFlat = animateColorAsState(target.surfaceFlat, animSpec, label = "surf").value,
        glassFill = animateColorAsState(target.glassFill, animSpec, label = "glass").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "tp").value,
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "ts").value,
        divider = animateColorAsState(target.divider, animSpec, label = "div").value,
        accent = animateColorAsState(target.accent, animSpec, label = "acc").value,
        doneStrike = animateColorAsState(target.doneStrike, animSpec, label = "ds").value
    )
    val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = baseScheme.copy(
        primary = extended.accent,
        secondary = extended.accent,
        background = extended.background,
        surface = extended.surfaceFlat,
        outline = extended.divider
    )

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
