package com.example.speedalert.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedCalculatorTest {

    @Test
    fun mpsToKmh_convertsCorrectlyAndClampsInvalid() {
        assertEquals(72f, SpeedCalculator.mpsToKmh(20f), 0.01f)
        assertEquals(0f, SpeedCalculator.mpsToKmh(-5f), 0.01f)
        assertEquals(0f, SpeedCalculator.mpsToKmh(Float.NaN), 0.01f)
        assertEquals(SpeedCalculator.MAX_REASONABLE_SPEED_KMH, SpeedCalculator.mpsToKmh(200f), 0.01f)
    }

    @Test
    fun computeSpeedKmh_filtersLowSpeedGpsJitter() {
        val reading = GpsReading(
            speedMps = 0.3f, // 1.08 km/j, below stationary noise floor
            accuracyMeters = 5f,
            latitude = -6.200000,
            longitude = 106.816666,
            timestampMs = 1_000L,
        )
        assertEquals(0f, SpeedCalculator.computeSpeedKmh(reading, null), 0.01f)
    }

    @Test
    fun computeSpeedKmh_fallsBackToCoordinatesWhenSpeedMissing() {
        val prev = GpsReading(
            speedMps = null,
            accuracyMeters = 4f,
            latitude = -6.200000,
            longitude = 106.816666,
            timestampMs = 1_000L,
        )
        val curr = GpsReading(
            speedMps = null,
            accuracyMeters = 4f,
            latitude = -6.199000,
            longitude = 106.816666,
            timestampMs = 6_000L,
        )
        val kmh = SpeedCalculator.computeSpeedKmh(curr, prev)
        assertTrue("Expected ~80 km/j, got $kmh", kmh in 78f..82f)
    }

    @Test
    fun isOverspeedingAndApproaching_respectEarlyWarningThreshold() {
        // Limit 50 km/j, early warning 5 km/j -> yellow at 45..49.9, red at >=50
        assertFalse(SpeedCalculator.isApproachingLimit(44.5f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isApproachingLimit(45.0f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isApproachingLimit(47.0f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))
        assertFalse(SpeedCalculator.isApproachingLimit(50.0f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))

        assertFalse(SpeedCalculator.isOverspeeding(49.9f, speedLimitKmh = 50, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isOverspeeding(50.0f, speedLimitKmh = 50, isLimitEnabled = true))
        assertFalse(SpeedCalculator.isOverspeeding(62.0f, speedLimitKmh = 50, isLimitEnabled = false))
    }

    @Test
    fun speedUnit_usesIndonesianKmPerJamLabel() {
        assertEquals("km/j", SpeedUnit.KMH.label)
        assertEquals(62.1371f, SpeedCalculator.convertFromKmh(100f, SpeedUnit.MPH), 0.05f)
    }
}
