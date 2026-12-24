package com.tikk.app.util

import com.tikk.app.data.preferences.EffectsQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCapabilitiesTest {

    @Test
    fun tierRules_matchSpecification() {
        assertEquals(DeviceTier.LOW, DeviceCapabilities.computeDeviceTier(26, false, 6f))
        assertEquals(DeviceTier.LOW, DeviceCapabilities.computeDeviceTier(29, false, 4f))
        assertEquals(DeviceTier.LOW, DeviceCapabilities.computeDeviceTier(30, false, 4f))
        assertEquals(DeviceTier.LOW, DeviceCapabilities.computeDeviceTier(34, true, 8f))
        assertEquals(DeviceTier.MEDIUM, DeviceCapabilities.computeDeviceTier(31, false, 6f))
        assertEquals(DeviceTier.MEDIUM, DeviceCapabilities.computeDeviceTier(32, false, 8f))
        assertEquals(DeviceTier.MEDIUM, DeviceCapabilities.computeDeviceTier(34, false, 4f))
        assertEquals(DeviceTier.HIGH, DeviceCapabilities.computeDeviceTier(33, false, 6f))
        assertEquals(DeviceTier.HIGH, DeviceCapabilities.computeDeviceTier(35, false, 8f))
    }

    @Test
    fun effectsProfile_neverEnablesUnsupportedApisEvenOnHighOverride() {
        val api29 = DeviceCapabilities(
            sdkInt = 29,
            isLowRamDevice = false,
            totalRamGb = 4f,
            maxRefreshRate = 60f,
            hasGravitySensor = true,
            hasAccelerometer = true
        )
        val profile = EffectsProfile.resolve(api29, userQuality = EffectsQuality.HIGH)
        assertFalse(profile.realBlurEnabled)
        assertFalse(profile.agslShaderEnabled)
        assertTrue(profile.useBlurMaskFilter)
    }

    @Test
    fun safeMode_forcesLowTier() {
        val api35 = DeviceCapabilities(
            sdkInt = 35,
            isLowRamDevice = false,
            totalRamGb = 12f,
            maxRefreshRate = 120f,
            hasGravitySensor = true,
            hasAccelerometer = true
        )
        val profile = EffectsProfile.resolve(api35, userQuality = EffectsQuality.HIGH, safeMode = true)
        assertEquals(DeviceTier.LOW, profile.tier)
        assertFalse(profile.realBlurEnabled)
        assertFalse(profile.agslShaderEnabled)
        assertEquals(30, profile.maxSnowFlakes)
        assertFalse(profile.snowTiltEnabled)
        assertEquals(40, profile.maxConfettiParticles)
        assertFalse(profile.useBlurMaskFilter)
    }
}

