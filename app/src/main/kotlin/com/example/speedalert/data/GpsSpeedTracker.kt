package com.example.speedalert.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.location.GnssStatusCompat
import androidx.core.location.LocationCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.LocationFixPolicy
import com.example.speedalert.domain.LocationFixUse
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface GpsTrackerEvent {
    data class StatusChanged(val status: GpsStatus) : GpsTrackerEvent
    data class ReadingReceived(val reading: GpsReading) : GpsTrackerEvent
    data class SatellitesChanged(val usedInFix: Int, val visible: Int) : GpsTrackerEvent

    /** Position that is good enough for the map, but not for the speed or the alarm. */
    data class ApproximateLocation(val latitude: Double, val longitude: Double) : GpsTrackerEvent
}

/**
 * Listens to the GPS chip and to Android's fused provider at the same time. The fused provider
 * also uses Wi-Fi and cell data, so it gives a position before the GPS chip has a fix.
 * [LocationFixPolicy] decides which fixes may drive the speed and the alarm.
 */
class GpsSpeedTracker(context: Context) {
    private val locationManager =
        context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun isGpsProviderEnabled(): Boolean {
        return runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun observeGpsUpdates(): Flow<GpsTrackerEvent> = callbackFlow {
        val mainLooper = Looper.getMainLooper()
        var lastGpsFixMs: Long? = null
        trySend(
            GpsTrackerEvent.StatusChanged(
                if (isGpsProviderEnabled()) GpsStatus.SEARCHING else GpsStatus.GPS_DISABLED
            )
        )

        fun createListener(source: String) = object : LocationListenerCompat {
            override fun onLocationChanged(location: Location) {
                val nowMs = SystemClock.elapsedRealtime()
                val isGps = source == LocationManager.GPS_PROVIDER
                val use = LocationFixPolicy.classify(
                    isGpsProvider = isGps,
                    hasSpeed = location.hasSpeed(),
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    speedAccuracyMps = if (LocationCompat.hasSpeedAccuracy(location)) {
                        LocationCompat.getSpeedAccuracyMetersPerSecond(location)
                    } else {
                        null
                    },
                    msSinceGpsFix = lastGpsFixMs?.let { nowMs - it },
                )
                if (isGps) lastGpsFixMs = nowMs

                when (use) {
                    LocationFixUse.SPEED -> trySend(GpsTrackerEvent.ReadingReceived(location.toReading()))
                    LocationFixUse.MAP_ONLY -> trySend(
                        GpsTrackerEvent.ApproximateLocation(location.latitude, location.longitude)
                    )
                    LocationFixUse.IGNORE -> Unit
                }
            }

            override fun onProviderEnabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) {
                    trySend(GpsTrackerEvent.StatusChanged(GpsStatus.SEARCHING))
                }
            }

            override fun onProviderDisabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) {
                    trySend(GpsTrackerEvent.StatusChanged(GpsStatus.GPS_DISABLED))
                }
            }
        }

        val gnssCallback = object : GnssStatusCompat.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatusCompat) {
                val total = status.satelliteCount
                val used = (0 until total).count { status.usedInFix(it) }
                trySend(GpsTrackerEvent.SatellitesChanged(usedInFix = used, visible = total))
            }
        }

        val request = LocationRequestCompat.Builder(GPS_UPDATE_INTERVAL_MS)
            .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
            .setMinUpdateIntervalMillis(GPS_UPDATE_INTERVAL_MS)
            .build()
        val listeners = mutableListOf<LocationListenerCompat>()

        val providers = locationManager.allProviders
        // Android lists the fused provider from version 12. Older versions use the network provider.
        val assistProvider = listOf(FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { it in providers }

        if (assistProvider != null) {
            // The GPS chip still works if the assist provider fails
            runCatching {
                recentLastKnownLocation(assistProvider)?.let {
                    trySend(GpsTrackerEvent.ApproximateLocation(it.latitude, it.longitude))
                }
                val listener = createListener(assistProvider)
                LocationManagerCompat.requestLocationUpdates(
                    locationManager, assistProvider, request, listener, mainLooper,
                )
                listeners += listener
            }
        }

        try {
            if (LocationManager.GPS_PROVIDER in providers) {
                val listener = createListener(LocationManager.GPS_PROVIDER)
                LocationManagerCompat.requestLocationUpdates(
                    locationManager, LocationManager.GPS_PROVIDER, request, listener, mainLooper,
                )
                listeners += listener
                runCatching {
                    LocationManagerCompat.registerGnssStatusCallback(
                        locationManager, gnssCallback, Handler(mainLooper),
                    )
                }
            } else {
                trySend(GpsTrackerEvent.StatusChanged(GpsStatus.GPS_DISABLED))
            }
        } catch (_: SecurityException) {
            trySend(GpsTrackerEvent.StatusChanged(GpsStatus.NO_PERMISSION))
        } catch (_: IllegalArgumentException) {
            trySend(GpsTrackerEvent.StatusChanged(GpsStatus.GPS_DISABLED))
        }

        awaitClose {
            listeners.forEach { listener ->
                runCatching { LocationManagerCompat.removeUpdates(locationManager, listener) }
            }
            runCatching {
                LocationManagerCompat.unregisterGnssStatusCallback(locationManager, gnssCallback)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun recentLastKnownLocation(provider: String): Location? {
        val location = locationManager.getLastKnownLocation(provider) ?: return null
        val ageMs = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
        return location.takeIf { ageMs in 0L..LAST_KNOWN_MAX_AGE_MS }
    }

    private fun Location.toReading() = GpsReading(
        speedMps = if (hasSpeed()) speed else null,
        accuracyMeters = if (hasAccuracy()) accuracy else null,
        latitude = latitude,
        longitude = longitude,
        timestampMs = if (time > 0L) time else System.currentTimeMillis(),
        altitudeMeters = if (hasAltitude()) altitude else null,
        bearingDegrees = if (hasBearing()) bearing else null,
    )

    companion object {
        private const val GPS_UPDATE_INTERVAL_MS = 500L
        private const val LAST_KNOWN_MAX_AGE_MS = 10 * 60_000L

        // Same value as LocationManager.FUSED_PROVIDER, which needs API 31
        private const val FUSED_PROVIDER = "fused"
    }
}
