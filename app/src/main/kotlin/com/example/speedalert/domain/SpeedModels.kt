package com.example.speedalert.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class UiDesignStyle(val label: String) {
    VELOX_DARK("Velox Dark"),
    MARKA("Marka"),
    ;

    companion object {
        /** Reads a saved name. Unknown names, also the old name of Marka, give the default theme. */
        fun fromStoredName(name: String?): UiDesignStyle = entries.firstOrNull { it.name == name } ?: MARKA
    }
}

enum class SpeedUnit(val label: String, val longLabel: String, val distanceLabel: String, val kmhFactor: Float) {
    KMH(label = "km/j", longLabel = "km/jam", distanceLabel = "km", kmhFactor = 1f),
    MPH(label = "mph", longLabel = "mph", distanceLabel = "mi", kmhFactor = 0.621371f),
}

enum class AlarmSoundMode(val label: String) {
    FAST_BEEP("Bip cepat"),
    LOUD_SIREN("Sirene tegas"),
    OFF("Mati"),
}

enum class GpsStatus {
    NO_PERMISSION,
    GPS_DISABLED,
    SEARCHING,
    LOCKED,
}

data class GpsReading(
    val speedMps: Float?,
    val accuracyMeters: Float?,
    val latitude: Double,
    val longitude: Double,
    val timestampMs: Long,
    val altitudeMeters: Double? = null,
    val bearingDegrees: Float? = null,
)

data class SpeedSample(
    val timestampMs: Long,
    val speedKmh: Float?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
)

data class OverspeedEvent(
    val peakSpeedKmh: Int,
    val limitKmh: Int,
    val durationSeconds: Int,
    val startTimestampMs: Long,
    val wasSnoozedManually: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val excessKmh: Int
        get() = (peakSpeedKmh - limitKmh).coerceAtLeast(0)
}

object SpeedCalculator {
    const val MPS_TO_KMH = 3.6f
    const val MIN_MOVING_SPEED_KMH = 1.5f
    const val MAX_REASONABLE_SPEED_KMH = 350f
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    private val CARDINAL_DIRECTIONS_ID = arrayOf(
        "UTARA",
        "TIMUR LAUT",
        "TIMUR",
        "TENGGARA",
        "SELATAN",
        "BARAT DAYA",
        "BARAT",
        "BARAT LAUT",
    )

    fun mpsToKmh(speedMps: Float): Float {
        if (!speedMps.isFinite() || speedMps <= 0f) return 0f
        return (speedMps * MPS_TO_KMH).coerceIn(0f, MAX_REASONABLE_SPEED_KMH)
    }

    fun convertFromKmh(kmh: Float, unit: SpeedUnit): Float {
        if (!kmh.isFinite() || kmh <= 0f) return 0f
        return kmh * unit.kmhFactor
    }

    fun convertDistanceFromKm(km: Double, unit: SpeedUnit): Double {
        if (!km.isFinite() || km <= 0.0) return 0.0
        return km * unit.kmhFactor
    }

    fun computeSpeedKmh(reading: GpsReading, previousReading: GpsReading?): Float {
        val rawKmh = when {
            reading.speedMps != null && reading.speedMps.isFinite() && reading.speedMps >= 0f -> {
                reading.speedMps * MPS_TO_KMH
            }
            previousReading != null -> {
                val deltaMs = reading.timestampMs - previousReading.timestampMs
                if (deltaMs in 200L..15_000L) {
                    val distanceMeters = haversineMeters(
                        lat1 = previousReading.latitude,
                        lon1 = previousReading.longitude,
                        lat2 = reading.latitude,
                        lon2 = reading.longitude,
                    )
                    val deltaSec = deltaMs / 1000.0
                    ((distanceMeters / deltaSec) * MPS_TO_KMH).toFloat()
                } else {
                    0f
                }
            }
            else -> 0f
        }

        if (!rawKmh.isFinite() || rawKmh < MIN_MOVING_SPEED_KMH) {
            return 0f
        }
        return rawKmh.coerceIn(0f, MAX_REASONABLE_SPEED_KMH)
    }

    fun computeDistanceDeltaKm(previousReading: GpsReading?, currentReading: GpsReading): Double {
        if (previousReading == null) return 0.0
        val deltaMs = currentReading.timestampMs - previousReading.timestampMs
        if (deltaMs <= 0L || deltaMs > 30_000L) return 0.0

        val distanceMeters = haversineMeters(
            lat1 = previousReading.latitude,
            lon1 = previousReading.longitude,
            lat2 = currentReading.latitude,
            lon2 = currentReading.longitude,
        )
        val minDriftThreshold = ((currentReading.accuracyMeters ?: 5f).coerceAtLeast(3f) * 0.5).coerceAtMost(8.0)
        if (distanceMeters < minDriftThreshold) return 0.0
        val impliedKmh = (distanceMeters / (deltaMs / 1000.0)) * MPS_TO_KMH
        if (impliedKmh > MAX_REASONABLE_SPEED_KMH) return 0.0
        return distanceMeters / 1000.0
    }

    fun smoothSpeed(previousKmh: Float, measuredKmh: Float, alpha: Float = 0.6f): Float {
        if (measuredKmh <= 0f && previousKmh < 3f) return 0f
        val smoothed = previousKmh + alpha * (measuredKmh - previousKmh)
        return if (smoothed < 0.5f) 0f else smoothed
    }

    fun isOverspeeding(
        currentSpeedKmh: Float,
        speedLimitKmh: Int,
        isLimitEnabled: Boolean,
        speedBufferKmh: Int = 0,
    ): Boolean {
        val triggerKmh = speedLimitKmh + speedBufferKmh.coerceAtLeast(0)
        return isLimitEnabled && speedLimitKmh > 0 && currentSpeedKmh >= triggerKmh.toFloat()
    }

    fun isApproachingLimit(
        currentSpeedKmh: Float,
        speedLimitKmh: Int,
        earlyWarningKmh: Int,
        isLimitEnabled: Boolean,
        speedBufferKmh: Int = 0,
    ): Boolean {
        if (!isLimitEnabled || speedLimitKmh <= 0 || earlyWarningKmh <= 0) return false
        if (isOverspeeding(currentSpeedKmh, speedLimitKmh, isLimitEnabled, speedBufferKmh)) return false
        val threshold = (speedLimitKmh - earlyWarningKmh).coerceAtLeast(1).toFloat()
        return currentSpeedKmh >= threshold
    }

    fun formatHeadingIndonesian(bearingDegrees: Float?): String {
        if (bearingDegrees == null || !bearingDegrees.isFinite()) return "ARAH --° MENUNGGU ARAH"
        val normalized = ((bearingDegrees % 360f) + 360f) % 360f
        val index = (((normalized + 22.5f) / 45f).toInt()) % 8
        return "ARAH ${normalized.roundToInt()}° ${CARDINAL_DIRECTIONS_ID[index]}"
    }

    fun roadPresetName(speedLimitKmh: Int): String = when {
        speedLimitKmh <= 35 -> "Sekolah"
        speedLimitKmh <= 60 -> "Kota"
        speedLimitKmh <= 90 -> "Arteri"
        else -> "Tol"
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }
}
