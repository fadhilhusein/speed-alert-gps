package com.example.speedalert.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LocationFixPolicyTest {
    private fun assist(
        hasSpeed: Boolean = true,
        accuracy: Float? = 10f,
        speedAccuracy: Float? = 1f,
        sinceGps: Long? = null,
    ) = LocationFixPolicy.classify(false, hasSpeed, accuracy, speedAccuracy, sinceGps)

    @Test
    fun gpsFixAlwaysDrivesSpeed() {
        assertEquals(LocationFixUse.SPEED, LocationFixPolicy.classify(true, false, 80f, null, 100L))
    }

    @Test
    fun weakAssistFixMovesMapOnly() {
        assertEquals(LocationFixUse.MAP_ONLY, assist(hasSpeed = false))
        assertEquals(LocationFixUse.MAP_ONLY, assist(accuracy = 60f))
        assertEquals(LocationFixUse.MAP_ONLY, assist(accuracy = null))
        assertEquals(LocationFixUse.MAP_ONLY, assist(speedAccuracy = null))
        assertEquals(LocationFixUse.MAP_ONLY, assist(speedAccuracy = 8f))
    }

    @Test
    fun preciseAssistFixDrivesSpeedOnlyWithoutRecentGpsFix() {
        assertEquals(LocationFixUse.SPEED, assist())
        assertEquals(LocationFixUse.IGNORE, assist(sinceGps = 1_000L))
        assertEquals(LocationFixUse.SPEED, assist(sinceGps = 3_000L))
    }
}
