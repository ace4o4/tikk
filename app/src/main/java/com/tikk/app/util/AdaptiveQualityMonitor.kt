package com.tikk.app.util

import android.app.Activity
import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.compositionLocalOf
import androidx.metrics.performance.JankStats
import com.tikk.app.data.preferences.EffectsQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger

enum class AdaptiveQualityTier {
    HIGH,
    LOW
}

val LocalAdaptiveQuality = compositionLocalOf { AdaptiveQualityTier.HIGH }

/**
 * Monitors frame times using JankStats and automatically lowers visual effect quality
 * when repeated jank is detected, battery saver is active, or the user selects Low quality.
 */
class AdaptiveQualityMonitor(
    private val context: Context
) {
    private var jankStats: JankStats? = null
    private val consecutiveSlowFrames = AtomicInteger(0)
    private val autoDowngraded = MutableStateFlow(false)
    private val userPreference = MutableStateFlow(EffectsQuality.AUTO)

    private val _effectiveTier = MutableStateFlow(AdaptiveQualityTier.HIGH)
    val effectiveTier: StateFlow<AdaptiveQualityTier> = _effectiveTier.asStateFlow()

    fun attach(activity: Activity) {
        detach()
        val window = activity.window ?: return
        runCatching {
            jankStats = JankStats.createAndTrack(window) { frameData ->
                if (userPreference.value != EffectsQuality.AUTO) return@createAndTrack
                val durationMs = frameData.frameDurationUiNanos / 1_000_000.0
                if (frameData.isJank && durationMs > 24.0) {
                    val count = consecutiveSlowFrames.incrementAndGet()
                    if (count >= 12 && !autoDowngraded.value) {
                        autoDowngraded.value = true
                        recompute()
                    }
                } else if (!frameData.isJank) {
                    consecutiveSlowFrames.set(0)
                }
            }
        }
        recompute()
    }

    fun detach() {
        runCatching { jankStats?.isTrackingEnabled = false }
        jankStats = null
    }

    fun setUserPreference(quality: EffectsQuality) {
        userPreference.value = quality
        if (quality == EffectsQuality.HIGH) {
            autoDowngraded.value = false
            consecutiveSlowFrames.set(0)
        }
        recompute()
    }

    fun recompute() {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = pm?.isPowerSaveMode == true
        val tier = when (userPreference.value) {
            EffectsQuality.LOW -> AdaptiveQualityTier.LOW
            EffectsQuality.HIGH -> AdaptiveQualityTier.HIGH
            EffectsQuality.AUTO -> {
                if (batterySaver || autoDowngraded.value) {
                    AdaptiveQualityTier.LOW
                } else {
                    AdaptiveQualityTier.HIGH
                }
            }
        }
        _effectiveTier.value = tier
    }
}

