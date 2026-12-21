package com.tikk.app.util

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.view.Display
import android.view.View
import androidx.compose.runtime.compositionLocalOf
import com.tikk.app.data.preferences.RefreshRateMode
import kotlin.math.roundToInt

data class DisplayRefreshCapability(
    val maxRefreshRateHz: Int,
    val bestModeId: Int,
    val bestRefreshRate: Float
)

/**
 * Callback provided via CompositionLocal so scrolling lists, Status Island,
 * Bloop reactions, and touch events can request a 2s high-refresh boost in Auto mode.
 */
val LocalRefreshRateBoost = compositionLocalOf<() -> Unit> { {} }

object RefreshRateController {

    fun detectCapability(activity: Activity): DisplayRefreshCapability {
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { activity.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        }
        val currentMode = display?.mode
        if (display == null || currentMode == null) {
            return DisplayRefreshCapability(60, 0, 60f)
        }
        val sameResModes = display.supportedModes.filter {
            it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
        }
        val best = sameResModes.maxByOrNull { it.refreshRate } ?: currentMode
        return DisplayRefreshCapability(
            maxRefreshRateHz = best.refreshRate.roundToInt().coerceAtLeast(60),
            bestModeId = best.modeId,
            bestRefreshRate = best.refreshRate
        )
    }

    fun isBatteryOrThermalConstrained(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        if (pm.isPowerSaveMode) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE) return true
        }
        return false
    }

    fun applyRefreshRate(
        activity: Activity,
        mode: RefreshRateMode,
        capability: DisplayRefreshCapability,
        isActiveMotion: Boolean
    ) {
        val window = activity.window ?: return
        val constrained = isBatteryOrThermalConstrained(activity)
        val lp = window.attributes

        val wantHigh = when {
            constrained || mode == RefreshRateMode.BATTERY_SAVER -> false
            capability.maxRefreshRateHz <= 60 -> false
            mode == RefreshRateMode.SMOOTH -> true
            mode == RefreshRateMode.AUTO -> isActiveMotion
            else -> false
        }

        if (constrained || mode == RefreshRateMode.BATTERY_SAVER) {
            lp.preferredDisplayModeId = 0
            lp.preferredRefreshRate = 60f
        } else if (wantHigh) {
            if (capability.bestModeId != 0) {
                lp.preferredDisplayModeId = capability.bestModeId
            }
            lp.preferredRefreshRate = capability.bestRefreshRate
        } else {
            // Release request in Auto idle so LTPO/adaptive displays can drop refresh rate
            lp.preferredDisplayModeId = 0
            lp.preferredRefreshRate = 0f
        }
        window.attributes = lp

        // Android 15+ View.setRequestedFrameRate (reflective for compileSdk compatibility)
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching {
                val method = View::class.java.getMethod("setRequestedFrameRate", Float::class.javaPrimitiveType)
                val cat = if (wantHigh) -4f /* REQUESTED_FRAME_RATE_CATEGORY_HIGH */ else -1f /* DEFAULT */
                method.invoke(window.decorView, cat)
            }
        }
    }
}

