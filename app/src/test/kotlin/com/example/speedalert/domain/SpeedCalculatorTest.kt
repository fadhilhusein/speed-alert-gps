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
            speedMps = 0.3f,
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
    fun isOverspeedingAndApproaching_respectEarlyWarningAndBuffer() {
        assertFalse(SpeedCalculator.isApproachingLimit(44.5f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isApproachingLimit(47.0f, speedLimitKmh = 50, earlyWarningKmh = 5, isLimitEnabled = true))

        // With +3 km/j buffer on 80 km/j limit, alarm triggers at 83 km/j
        assertFalse(SpeedCalculator.isOverspeeding(82.5f, speedLimitKmh = 80, isLimitEnabled = true, speedBufferKmh = 3))
        assertTrue(SpeedCalculator.isOverspeeding(83.0f, speedLimitKmh = 80, isLimitEnabled = true, speedBufferKmh = 3))
    }

    @Test
    fun formatHeadingIndonesian_formatsCardinalDirections() {
        assertEquals("ARAH 0° UTARA", SpeedCalculator.formatHeadingIndonesian(0f))
        assertEquals("ARAH 135° TENGGARA", SpeedCalculator.formatHeadingIndonesian(135f))
        assertEquals("ARAH 164° SELATAN", SpeedCalculator.formatHeadingIndonesian(164f))
        assertEquals("ARAH 270° BARAT", SpeedCalculator.formatHeadingIndonesian(270f))
    }
}
