package com.example.speedalert.ui.speedometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SharedPrefsSpeedRepository
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class SpeedometerUiState(
    val currentSpeedKmh: Float = 0f,
    val speedLimitKmh: Int = SharedPrefsSpeedRepository.DEFAULT_SPEED_LIMIT_KMH,
    val isLimitEnabled: Boolean = true,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val gpsStatus: GpsStatus = GpsStatus.NO_PERMISSION,
    val gpsAccuracyMeters: Float? = null,
    val maxSpeedKmh: Float = 0f,
    val averageSpeedKmh: Float = 0f,
    val tripDistanceKm: Double = 0.0,
    val overspeedCount: Int = 0,
    val isSimulationMode: Boolean = false,
    val simulatedSpeedKmh: Float = 0f,
) {
    val activeSpeedKmh: Float
        get() = if (isSimulationMode) simulatedSpeedKmh else currentSpeedKmh

    val displaySpeed: Int
        get() = SpeedCalculator.convertFromKmh(activeSpeedKmh, speedUnit).roundToInt()

    val displaySpeedLimit: Int
        get() = SpeedCalculator.convertFromKmh(speedLimitKmh.toFloat(), speedUnit).roundToInt()

    val displayMaxSpeed: Int
        get() = SpeedCalculator.convertFromKmh(maxSpeedKmh, speedUnit).roundToInt()

    val displayAverageSpeed: Int
        get() = SpeedCalculator.convertFromKmh(averageSpeedKmh, speedUnit).roundToInt()

    val displayTripDistance: Double
        get() = SpeedCalculator.convertDistanceFromKm(tripDistanceKm, speedUnit)

    val isOverspeeding: Boolean
        get() = SpeedCalculator.isOverspeeding(
            currentSpeedKmh = activeSpeedKmh,
            speedLimitKmh = speedLimitKmh,
            isLimitEnabled = isLimitEnabled,
        )

    val isApproachingLimit: Boolean
        get() = isLimitEnabled &&
            !isOverspeeding &&
            speedLimitKmh > 0 &&
            activeSpeedKmh >= speedLimitKmh * 0.85f

    val excessDisplaySpeed: Int
        get() = (displaySpeed - displaySpeedLimit).coerceAtLeast(0)
}

class SpeedometerViewModel(
    private val preferencesRepository: SpeedPreferencesRepository,
) : ViewModel() {

    private val initialSettings = preferencesRepository.loadSettings()

    private val _uiState = MutableStateFlow(
        SpeedometerUiState(
            speedLimitKmh = initialSettings.speedLimitKmh,
            isLimitEnabled = initialSettings.isLimitEnabled,
            isSoundEnabled = initialSettings.isSoundEnabled,
            isVibrationEnabled = initialSettings.isVibrationEnabled,
            speedUnit = initialSettings.speedUnit,
        )
    )
    val uiState: StateFlow<SpeedometerUiState> = _uiState.asStateFlow()

    private var lastGpsReading: GpsReading? = null
    private var movingSpeedSumKmh: Double = 0.0
    private var movingSampleCount: Int = 0
    private var wasOverspeeding: Boolean = false

    fun onLocationPermissionChanged(granted: Boolean, isGpsProviderEnabled: Boolean) {
        val nextStatus = when {
            !granted -> GpsStatus.NO_PERMISSION
            !isGpsProviderEnabled -> GpsStatus.GPS_DISABLED
            _uiState.value.gpsStatus == GpsStatus.LOCKED -> GpsStatus.LOCKED
            else -> GpsStatus.SEARCHING
        }
        _uiState.update { state ->
            state.copy(
                gpsStatus = nextStatus,
                currentSpeedKmh = if (granted && isGpsProviderEnabled) state.currentSpeedKmh else 0f,
                gpsAccuracyMeters = if (granted && isGpsProviderEnabled) state.gpsAccuracyMeters else null,
            )
        }
        if (!granted || !isGpsProviderEnabled) {
            lastGpsReading = null
            syncOverspeedTransition()
        }
    }

    fun onGpsEvent(event: GpsTrackerEvent) {
        when (event) {
            is GpsTrackerEvent.StatusChanged -> {
                _uiState.update { state ->
                    state.copy(
                        gpsStatus = event.status,
                        currentSpeedKmh = if (event.status == GpsStatus.GPS_DISABLED || event.status == GpsStatus.NO_PERMISSION) {
                            0f
                        } else {
                            state.currentSpeedKmh
                        },
                        gpsAccuracyMeters = if (event.status == GpsStatus.LOCKED) state.gpsAccuracyMeters else null,
                    )
                }
                if (event.status == GpsStatus.GPS_DISABLED || event.status == GpsStatus.NO_PERMISSION) {
                    lastGpsReading = null
                }
            }

            is GpsTrackerEvent.ReadingReceived -> {
                val reading = event.reading
                val measuredKmh = SpeedCalculator.computeSpeedKmh(reading, lastGpsReading)
                val deltaDistanceKm = SpeedCalculator.computeDistanceDeltaKm(lastGpsReading, reading)
                lastGpsReading = reading

                _uiState.update { state ->
                    val smoothedKmh = SpeedCalculator.smoothSpeed(state.currentSpeedKmh, measuredKmh)
                    val updatedMax = if (!state.isSimulationMode) {
                        maxOf(state.maxSpeedKmh, smoothedKmh)
                    } else {
                        state.maxSpeedKmh
                    }
                    val updatedDistance = if (!state.isSimulationMode) {
                        state.tripDistanceKm + deltaDistanceKm
                    } else {
                        state.tripDistanceKm
                    }
                    val updatedAverage = if (!state.isSimulationMode && smoothedKmh >= SpeedCalculator.MIN_MOVING_SPEED_KMH) {
                        movingSpeedSumKmh += smoothedKmh
                        movingSampleCount += 1
                        (movingSpeedSumKmh / movingSampleCount).toFloat()
                    } else {
                        state.averageSpeedKmh
                    }

                    state.copy(
                        currentSpeedKmh = smoothedKmh,
                        gpsStatus = GpsStatus.LOCKED,
                        gpsAccuracyMeters = reading.accuracyMeters,
                        maxSpeedKmh = updatedMax,
                        averageSpeedKmh = updatedAverage,
                        tripDistanceKm = updatedDistance,
                    )
                }
            }
        }
        syncOverspeedTransition()
    }

    fun setSpeedLimitKmh(limitKmh: Int) {
        val clamped = limitKmh.coerceIn(
            SharedPrefsSpeedRepository.MIN_SPEED_LIMIT_KMH,
            SharedPrefsSpeedRepository.MAX_SPEED_LIMIT_KMH,
        )
        preferencesRepository.saveSpeedLimitKmh(clamped)
        _uiState.update { it.copy(speedLimitKmh = clamped) }
        syncOverspeedTransition()
    }

    fun adjustSpeedLimitKmh(delta: Int) {
        setSpeedLimitKmh(_uiState.value.speedLimitKmh + delta)
    }

    fun setLimitEnabled(enabled: Boolean) {
        preferencesRepository.saveLimitEnabled(enabled)
        _uiState.update { it.copy(isLimitEnabled = enabled) }
        syncOverspeedTransition()
    }

    fun toggleSound() {
        val next = !_uiState.value.isSoundEnabled
        preferencesRepository.saveSoundEnabled(next)
        _uiState.update { it.copy(isSoundEnabled = next) }
    }

    fun toggleVibration() {
        val next = !_uiState.value.isVibrationEnabled
        preferencesRepository.saveVibrationEnabled(next)
        _uiState.update { it.copy(isVibrationEnabled = next) }
    }

    fun toggleSpeedUnit() {
        val next = when (_uiState.value.speedUnit) {
            SpeedUnit.KMH -> SpeedUnit.MPH
            SpeedUnit.MPH -> SpeedUnit.KMH
        }
        preferencesRepository.saveSpeedUnit(next)
        _uiState.update { it.copy(speedUnit = next) }
    }

    fun setSimulationMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isSimulationMode = enabled,
                simulatedSpeedKmh = if (enabled) state.simulatedSpeedKmh else 0f,
            )
        }
        syncOverspeedTransition()
    }

    fun setSimulatedSpeedKmh(speedKmh: Float) {
        val clamped = speedKmh.coerceIn(0f, 200f)
        _uiState.update { state ->
            val updatedMax = if (state.isSimulationMode) {
                maxOf(state.maxSpeedKmh, clamped)
            } else {
                state.maxSpeedKmh
            }
            state.copy(
                simulatedSpeedKmh = clamped,
                maxSpeedKmh = updatedMax,
            )
        }
        syncOverspeedTransition()
    }

    fun resetTrip() {
        lastGpsReading = null
        movingSpeedSumKmh = 0.0
        movingSampleCount = 0
        wasOverspeeding = _uiState.value.isOverspeeding
        _uiState.update { state ->
            state.copy(
                maxSpeedKmh = state.activeSpeedKmh,
                averageSpeedKmh = 0f,
                tripDistanceKm = 0.0,
                overspeedCount = 0,
            )
        }
    }

    private fun syncOverspeedTransition() {
        val isNowOverspeeding = _uiState.value.isOverspeeding
        if (isNowOverspeeding && !wasOverspeeding) {
            _uiState.update { it.copy(overspeedCount = it.overspeedCount + 1) }
        }
        wasOverspeeding = isNowOverspeeding
    }

    companion object {
        fun factory(preferencesRepository: SpeedPreferencesRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SpeedometerViewModel(preferencesRepository) as T
                }
            }
        }
    }
}
