package com.tikk.app.util

import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.tikk.app.data.preferences.EffectsQuality

enum class DeviceTier {
    HIGH,
    MEDIUM,
    LOW
}

@Immutable
data class DeviceCapabilities(
    val sdkInt: Int,
    val isLowRamDevice: Boolean,
    val totalRamGb: Float,
    val maxRefreshRate: Float,
    val hasGravitySensor: Boolean,
    val hasAccelerometer: Boolean
) {
    val tier: DeviceTier
        get() = computeDeviceTier(sdkInt, isLowRamDevice, totalRamGb)

    companion object {
        fun computeDeviceTier(sdkInt: Int, isLowRamDevice: Boolean, totalRamGb: Float): DeviceTier = when {
            sdkInt <= Build.VERSION_CODES.R || isLowRamDevice -> DeviceTier.LOW
            sdkInt >= Build.VERSION_CODES.TIRAMISU && totalRamGb > 4.0f -> DeviceTier.HIGH
            else -> DeviceTier.MEDIUM
        }

        fun detect(context: Context): DeviceCapabilities {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            runCatching { am?.getMemoryInfo(memInfo) }
            val totalRamGb = (memInfo.totalMem / (1024f * 1024f * 1024f)).coerceAtLeast(1f)
            val isLowRam = runCatching { am?.isLowRamDevice == true }.getOrDefault(false)

            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val hasGravity = runCatching { sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) != null }.getOrDefault(false)
            val hasAccel = runCatching { sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null }.getOrDefault(false)

            val maxRefresh = runCatching {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                @Suppress("DEPRECATION")
                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display
                } else {
                    wm?.defaultDisplay
                }
                display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 60f
            }.getOrDefault(60f)

            return DeviceCapabilities(
                sdkInt = Build.VERSION.SDK_INT,
                isLowRamDevice = isLowRam,
                totalRamGb = totalRamGb,
                maxRefreshRate = maxRefresh,
                hasGravitySensor = hasGravity,
                hasAccelerometer = hasAccel
            )
        }
    }
}

@Immutable
data class EffectsProfile(
    val tier: DeviceTier,
    val realBlurEnabled: Boolean,
    val agslShaderEnabled: Boolean,
    val maxSnowFlakes: Int,
    val snowTiltEnabled: Boolean,
    val maxConfettiParticles: Int,
    val useBlurMaskFilter: Boolean
) {
    companion object {
        val DefaultHigh = EffectsProfile(
            tier = DeviceTier.HIGH,
            realBlurEnabled = true,
            agslShaderEnabled = true,
            maxSnowFlakes = 70,
            snowTiltEnabled = true,
            maxConfettiParticles = 90,
            useBlurMaskFilter = true
        )

        fun resolve(
            capabilities: DeviceCapabilities,
            userQuality: EffectsQuality = EffectsQuality.AUTO,
            safeMode: Boolean = false
        ): EffectsProfile {
            val effectiveTier = if (safeMode) {
                DeviceTier.LOW
            } else when (userQuality) {
                EffectsQuality.AUTO -> capabilities.tier
                EffectsQuality.HIGH -> DeviceTier.HIGH
                EffectsQuality.LOW -> DeviceTier.LOW
            }
            val sdk = capabilities.sdkInt
            val hasAnyMotionSensor = capabilities.hasGravitySensor || capabilities.hasAccelerometer
            return when (effectiveTier) {
                DeviceTier.HIGH -> EffectsProfile(
                    tier = DeviceTier.HIGH,
                    realBlurEnabled = sdk >= Build.VERSION_CODES.S,
                    agslShaderEnabled = sdk >= Build.VERSION_CODES.TIRAMISU,
                    maxSnowFlakes = 70,
                    snowTiltEnabled = hasAnyMotionSensor,
                    maxConfettiParticles = 90,
                    useBlurMaskFilter = sdk >= Build.VERSION_CODES.P
                )
                DeviceTier.MEDIUM -> EffectsProfile(
                    tier = DeviceTier.MEDIUM,
                    realBlurEnabled = sdk >= Build.VERSION_CODES.S,
                    agslShaderEnabled = false,
                    maxSnowFlakes = 50,
                    snowTiltEnabled = hasAnyMotionSensor,
                    maxConfettiParticles = 60,
                    useBlurMaskFilter = sdk >= Build.VERSION_CODES.P
                )
                DeviceTier.LOW -> EffectsProfile(
                    tier = DeviceTier.LOW,
                    realBlurEnabled = false,
                    agslShaderEnabled = false,
                    maxSnowFlakes = 30,
                    snowTiltEnabled = false,
                    maxConfettiParticles = 40,
                    useBlurMaskFilter = false
                )
            }
        }
    }
}

val LocalEffects = staticCompositionLocalOf { EffectsProfile.DefaultHigh }

