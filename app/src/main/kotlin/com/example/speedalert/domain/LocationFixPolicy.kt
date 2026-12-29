package com.example.speedalert.domain

enum class LocationFixUse {
    /** Shows the speed and can start the alarm. */
    SPEED,

    /** Moves the map marker only. */
    MAP_ONLY,

    IGNORE,
}

/**
 * Selects how the app uses a location fix. A Wi-Fi or cell fix can report a wrong speed, and the
 * driver would then see "Aman" while driving too fast. Such a fix must not drive the alarm.
 */
object LocationFixPolicy {
    const val GPS_PRIORITY_WINDOW_MS = 3_000L
    const val MAX_ASSIST_ACCURACY_METERS = 25f
    const val MAX_ASSIST_SPEED_ACCURACY_MPS = 3f

    fun classify(
        isGpsProvider: Boolean,
        hasSpeed: Boolean,
        accuracyMeters: Float?,
        speedAccuracyMps: Float?,
        msSinceGpsFix: Long?,
    ): LocationFixUse = when {
        isGpsProvider -> LocationFixUse.SPEED
        msSinceGpsFix != null && msSinceGpsFix < GPS_PRIORITY_WINDOW_MS -> LocationFixUse.IGNORE
        hasSpeed &&
            accuracyMeters != null && accuracyMeters <= MAX_ASSIST_ACCURACY_METERS &&
            speedAccuracyMps != null && speedAccuracyMps <= MAX_ASSIST_SPEED_ACCURACY_MPS -> LocationFixUse.SPEED
        else -> LocationFixUse.MAP_ONLY
    }
}
