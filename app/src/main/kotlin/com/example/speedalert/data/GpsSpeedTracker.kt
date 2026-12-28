package com.example.speedalert.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface GpsTrackerEvent {
    data class StatusChanged(val status: GpsStatus) : GpsTrackerEvent
    data class ReadingReceived(val reading: GpsReading) : GpsTrackerEvent
    data class SatellitesChanged(val usedInFix: Int, val visible: Int) : GpsTrackerEvent
}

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
        val mainHandler = Handler(Looper.getMainLooper())
        val gpsEnabled = isGpsProviderEnabled()
        trySend(
            GpsTrackerEvent.StatusChanged(
                if (gpsEnabled) GpsStatus.SEARCHING else GpsStatus.GPS_DISABLED
            )
        )

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val reading = GpsReading(
                    speedMps = if (location.hasSpeed()) location.speed else null,
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timestampMs = if (location.time > 0L) location.time else System.currentTimeMillis(),
                    altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                    bearingDegrees = if (location.hasBearing()) location.bearing else null,
                )
                trySend(GpsTrackerEvent.ReadingReceived(reading))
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

            @Deprecated("Deprecated in Android API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        val gnssCallback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var used = 0
                val total = status.satelliteCount
                for (i in 0 until total) {
                    if (status.usedInFix(i)) used++
                }
                trySend(GpsTrackerEvent.SatellitesChanged(usedInFix = used, visible = total))
            }
        }

        try {
            if (locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    GPS_UPDATE_INTERVAL_MS,
                    GPS_MIN_DISTANCE_METERS,
                    listener,
                    Looper.getMainLooper(),
                )
                runCatching {
                    @Suppress("DEPRECATION")
                    locationManager.registerGnssStatusCallback(gnssCallback, mainHandler)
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
            runCatching { locationManager.removeUpdates(listener) }
            runCatching { locationManager.unregisterGnssStatusCallback(gnssCallback) }
        }
    }

    companion object {
        private const val GPS_UPDATE_INTERVAL_MS = 500L
        private const val GPS_MIN_DISTANCE_METERS = 0f
    }
}
