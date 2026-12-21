package com.tikk.app.ui.theme

import androidx.compose.ui.graphics.Color

// Light (default)
val LightBackground = Color(0xFFF5F5F7)
val LightSurfaceFlat = Color(0xFFFFFFFF)
val LightGlassFill = Color(0x8CFFFFFF) // 55% white
val LightGlassFillFallback = Color(0xD9FFFFFF) // 85% white (API 26-30)
val LightGlassBorderTopLeft = Color(0xB3FFFFFF) // 70% white
val LightGlassBorderBottomRight = Color(0x0F000000) // 6% black
val LightTextPrimary = Color(0xFF111113)
val LightTextSecondary = Color(0xFF8E8E93)
val LightDivider = Color(0xFFE5E5EA)
val LightPillBlack = Color(0xFF111113)
val LightPillText = Color(0xFFFFFFFF)
val LightAccent = Color(0xFF5B7CFF)
val LightGlassShadow = Color(0x14000000) // 8% black

// Dark
val DarkBackground = Color(0xFF0B0B0D)
val DarkSurfaceFlat = Color(0xFF161618)
val DarkGlassFill = Color(0x8C1C1C1E) // 55%
val DarkGlassFillFallback = Color(0xD91C1C1E) // 85%
val DarkGlassBorderTopLeft = Color(0x1FFFFFFF) // 12% white
val DarkGlassBorderBottomRight = Color(0x0AFFFFFF) // 4% white
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFF8E8E93)
val DarkDivider = Color(0xFF2C2C2E)
val DarkPillBlack = Color(0xFFF5F5F7)
val DarkPillText = Color(0xFF111113)
val DarkAccent = Color(0xFF7C96FF)
val DarkGlassShadow = Color(0x66000000) // 40% black

// Shared semantic tokens
val FlameStart = Color(0xFFFFB340)
val FlameEnd = Color(0xFFFF6A3D)
val LavenderBlob = Color(0xFFC9B8FF)
val PeachTint = Color(0xFFFFB340)
val DangerRed = Color(0xFFE5484D)

// Priority dots (subtle, minimal)
val PriorityHighColor = Color(0xFFE5484D)
val PriorityMediumColor = Color(0xFFFFB340)
val PriorityLowColor = Color(0xFF5B7CFF)

// Legacy aliases kept for any component references
val PurplePrimary = LightAccent
val PurpleSecondary = DarkAccent
val SuccessGreen = LightAccent
