package com.tikk.app.ui.mascot

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object BloopColors {
    val bodyHighlight = Color(0xFFEAF2FF)
    val bodyMid = Color(0xFF9CC3FF)
    val bodyShadow = Color(0xFF6F8CFF)
    val rimLight = Color(0x66C9B8FF) // 40% opacity
    val eye = Color(0xFF151826)
    val eyeHighlight = Color(0xFFFFFFFF)
    val smile = Color(0xFF151826)
    val blush = Color(0x80FFB3C7) // 50% opacity
    val contactShadow = Color(0x1F000000) // 12% black

    // Accessories
    val nightcapBlue = Color(0xFF5A74D8)
    val nightcapTrim = Color(0xFFEAF2FF)
    val moonYellow = Color(0xFFFFE599)
    val pencilYellow = Color(0xFFFFD166)
    val pencilTip = Color(0xFF3A3D52)
    val pencilEraser = Color(0xFFFF9EB5)
    val sweatBlue = Color(0xFF8FD3FF)

    // Night variant (15% darker)
    val nightHighlight = darken(bodyHighlight, 0.15f)
    val nightMid = darken(bodyMid, 0.15f)
    val nightShadow = darken(bodyShadow, 0.15f)
    val nightOuterGlow = Color(0x557AA8FF)

    // Particle palette
    val sparkleColor = Color(0xFFFFF3B0)
    val heartColor = Color(0xFFFF9EB5)
    val zzzColor = Color(0xFFB8C9FF)
    val confettiPalette = listOf(
        Color(0xFF9CC3FF), // pastel blue
        Color(0xFFC9B8FF), // lavender
        Color(0xFFFFB3C7), // pink
        Color(0xFFA8F0D1)  // mint
    )

    fun darken(color: Color, factor: Float): Color {
        val keep = (1f - factor).coerceIn(0f, 1f)
        return Color(
            red = color.red * keep,
            green = color.green * keep,
            blue = color.blue * keep,
            alpha = color.alpha
        )
    }

    fun highlightFor(nightTint: Float): Color = lerp(bodyHighlight, nightHighlight, nightTint.coerceIn(0f, 1f))
    fun midFor(nightTint: Float): Color = lerp(bodyMid, nightMid, nightTint.coerceIn(0f, 1f))
    fun shadowFor(nightTint: Float): Color = lerp(bodyShadow, nightShadow, nightTint.coerceIn(0f, 1f))
}

