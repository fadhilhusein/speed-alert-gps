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
            speedMps = 0.3f, // 1.08 km/h, below stationary noise floor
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
        // Roughly 111.19 meters north in 5 seconds -> ~80 km/h
        val curr = GpsReading(
            speedMps = null,
            accuracyMeters = 4f,
            latitude = -6.199000,
            longitude = 106.816666,
            timestampMs = 6_000L,
        )
        val kmh = SpeedCalculator.computeSpeedKmh(curr, prev)
        assertTrue("Expected ~80 km/h, got $kmh", kmh in 78f..82f)
    }

    @Test
    fun isOverspeeding_triggersAtAndAboveLimitWhenEnabled() {
        assertFalse(SpeedCalculator.isOverspeeding(79.9f, speedLimitKmh = 80, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isOverspeeding(80.0f, speedLimitKmh = 80, isLimitEnabled = true))
        assertTrue(SpeedCalculator.isOverspeeding(95.0f, speedLimitKmh = 80, isLimitEnabled = true))
        assertFalse(SpeedCalculator.isOverspeeding(120.0f, speedLimitKmh = 80, isLimitEnabled = false))
    }

    @Test
    fun convertFromKmh_supportsMphConversion() {
        assertEquals(62.1371f, SpeedCalculator.convertFromKmh(100f, SpeedUnit.MPH), 0.05f)
        assertEquals(100f, SpeedCalculator.convertFromKmh(100f, SpeedUnit.KMH), 0.01f)
    }
}
