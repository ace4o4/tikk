package com.tikk.app.ui.mascot

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

interface BloopShaderRenderer {
    fun brush(
        width: Float,
        height: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        timeSec: Float,
        tiltX: Float,
        tiltY: Float,
        slosh: Float,
        nightTint: Float,
        highlight: Color,
        mid: Color,
        shadow: Color,
        rim: Color
    ): Brush
}

object BloopShaderFactory {
    /** null on Android 8–12 or if the shader fails to compile. */
    fun createOrNull(): BloopShaderRenderer? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { createAgsl() }.getOrNull()
        } else {
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createAgsl(): BloopShaderRenderer = AgslBloopRenderer()
}
