package com.example.speedalert.ui.speedometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SharedPrefsSpeedRepository
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.OverspeedEvent
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedSample
import com.example.speedalert.domain.SpeedUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class RambuTab {
    KECEPATAN,
    ALARM,
    PERJALANAN,
}

data class SpeedometerUiState(
    val selectedTab: RambuTab = RambuTab.KECEPATAN,
    val hasLocationPermission: Boolean = false,
    val hasDismissedPermissionScreen: Boolean = false,
    val currentSpeedKmh: Float = 0f,
    val speedLimitKmh: Int = SharedPrefsSpeedRepository.DEFAULT_SPEED_LIMIT_KMH,
    val isLimitEnabled: Boolean = true,
    val earlyWarningKmh: Int = SharedPrefsSpeedRepository.DEFAULT_EARLY_WARNING_KMH,
    val alarmSoundMode: AlarmSoundMode = AlarmSoundMode.FAST_BEEP,
    val isVibrationEnabled: Boolean = true,
    val isAlarmSnoozed: Boolean = false,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val gpsStatus: GpsStatus = GpsStatus.NO_PERMISSION,
    val gpsAccuracyMeters: Float? = null,
    val maxSpeedKmh: Float = 0f,
    val averageSpeedKmh: Float = 0f,
    val tripDistanceKm: Double = 0.0,
    val tripStartTimestampMs: Long = System.currentTimeMillis(),
    val lastSampleTimestampMs: Long = System.currentTimeMillis(),
    val overspeedCount: Int = 0,
    val totalOverspeedSeconds: Int = 0,
    val overspeedEvents: List<OverspeedEvent> = emptyList(),
    val speedSamples: List<SpeedSample> = emptyList(),
    val isSimulationMode: Boolean = false,
    val simulatedSpeedKmh: Float = 0f,
) {
    val isSoundEnabled: Boolean
        get() = alarmSoundMode != AlarmSoundMode.OFF

    val hasReadableSpeed: Boolean
        get() = isSimulationMode || gpsStatus == GpsStatus.LOCKED

    val activeSpeedKmh: Float
        get() = when {
            isSimulationMode -> simulatedSpeedKmh
            gpsStatus == GpsStatus.LOCKED -> currentSpeedKmh
            else -> 0f
        }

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
        get() = hasReadableSpeed && SpeedCalculator.isOverspeeding(
            currentSpeedKmh = activeSpeedKmh,
            speedLimitKmh = speedLimitKmh,
            isLimitEnabled = isLimitEnabled,
        )

    val shouldPlayActiveAlarm: Boolean
        get() = isOverspeeding && !isAlarmSnoozed

    val isApproachingLimit: Boolean
        get() = hasReadableSpeed && SpeedCalculator.isApproachingLimit(
            currentSpeedKmh = activeSpeedKmh,
            speedLimitKmh = speedLimitKmh,
            earlyWarningKmh = earlyWarningKmh,
            isLimitEnabled = isLimitEnabled,
        )

    val excessDisplaySpeed: Int
        get() = (displaySpeed - displaySpeedLimit).coerceAtLeast(0)

    val remainingToLimitDisplaySpeed: Int
        get() = (displaySpeedLimit - displaySpeed).coerceAtLeast(0)

    val showPermissionOnboarding: Boolean
        get() = !hasLocationPermission && !hasDismissedPermissionScreen && !isSimulationMode

    val tripDurationMinutes: Int
        get() = (((lastSampleTimestampMs - tripStartTimestampMs).coerceAtLeast(0L)) / 60_000L).toInt()
}

class SpeedometerViewModel(
    private val preferencesRepository: SpeedPreferencesRepository,
) : ViewModel() {

    private val initialSettings = preferencesRepository.loadSettings()
    private val initialNow = System.currentTimeMillis()

    private val _uiState = MutableStateFlow(
        SpeedometerUiState(
            speedLimitKmh = initialSettings.speedLimitKmh,
            isLimitEnabled = initialSettings.isLimitEnabled,
            earlyWarningKmh = initialSettings.earlyWarningKmh,
            alarmSoundMode = initialSettings.alarmSoundMode,
            isVibrationEnabled = initialSettings.isVibrationEnabled,
            speedUnit = initialSettings.speedUnit,
            tripStartTimestampMs = initialNow,
            lastSampleTimestampMs = initialNow,
        )
    )
    val uiState: StateFlow<SpeedometerUiState> = _uiState.asStateFlow()

    private var lastGpsReading: GpsReading? = null
    private var movingSpeedSumKmh: Double = 0.0
    private var movingSampleCount: Int = 0
    private var wasOverspeeding: Boolean = false
    private var activeOverspeedStartMs: Long = 0L
    private var activeOverspeedPeakKmh: Float = 0f

    fun selectTab(tab: RambuTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun dismissPermissionOnboarding() {
        _uiState.update { it.copy(hasDismissedPermissionScreen = true) }
    }

    fun showPermissionOnboardingAgain() {
        _uiState.update { it.copy(hasDismissedPermissionScreen = false) }
    }

    fun snoozeAlarm() {
        if (_uiState.value.isOverspeeding) {
            _uiState.update { it.copy(isAlarmSnoozed = true) }
        }
    }

    fun unsnoozeAlarm() {
        _uiState.update { it.copy(isAlarmSnoozed = false) }
    }

    fun onLocationPermissionChanged(granted: Boolean, isGpsProviderEnabled: Boolean) {
        val nextStatus = when {
            !granted -> GpsStatus.NO_PERMISSION
            !isGpsProviderEnabled -> GpsStatus.GPS_DISABLED
            _uiState.value.gpsStatus == GpsStatus.LOCKED -> GpsStatus.LOCKED
            else -> GpsStatus.SEARCHING
        }
        _uiState.update { state ->
            state.copy(
                hasLocationPermission = granted,
                gpsStatus = nextStatus,
                currentSpeedKmh = if (granted && isGpsProviderEnabled) state.currentSpeedKmh else 0f,
                gpsAccuracyMeters = if (granted && isGpsProviderEnabled) state.gpsAccuracyMeters else null,
            )
        }
        if (!granted || !isGpsProviderEnabled) {
            lastGpsReading = null
            if (!_uiState.value.isSimulationMode) {
                recordSample(timestampMs = System.currentTimeMillis(), speedKmh = null)
            }
            syncOverspeedTransition(System.currentTimeMillis())
        }
    }

    fun onGpsEvent(event: GpsTrackerEvent) {
        val now = System.currentTimeMillis()
        when (event) {
            is GpsTrackerEvent.StatusChanged -> {
                _uiState.update { state ->
                    state.copy(
                        gpsStatus = event.status,
                        currentSpeedKmh = if (event.status != GpsStatus.LOCKED) 0f else state.currentSpeedKmh,
                        gpsAccuracyMeters = if (event.status == GpsStatus.LOCKED) state.gpsAccuracyMeters else null,
                    )
                }
                if (event.status != GpsStatus.LOCKED) {
                    lastGpsReading = null
                    if (!_uiState.value.isSimulationMode) {
                        recordSample(timestampMs = now, speedKmh = null)
                    }
                }
                syncOverspeedTransition(now)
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
                        lastSampleTimestampMs = reading.timestampMs,
                    )
                }

                if (!_uiState.value.isSimulationMode) {
                    recordSample(timestampMs = reading.timestampMs, speedKmh = _uiState.value.currentSpeedKmh)
                }
                syncOverspeedTransition(reading.timestampMs)
            }
        }
    }

    fun setSpeedLimitKmh(limitKmh: Int) {
        val clamped = limitKmh.coerceIn(
            SharedPrefsSpeedRepository.MIN_SPEED_LIMIT_KMH,
            SharedPrefsSpeedRepository.MAX_SPEED_LIMIT_KMH,
        )
        preferencesRepository.saveSpeedLimitKmh(clamped)
        _uiState.update { it.copy(speedLimitKmh = clamped) }
        syncOverspeedTransition(System.currentTimeMillis())
    }

    fun adjustSpeedLimitKmh(delta: Int) {
        setSpeedLimitKmh(_uiState.value.speedLimitKmh + delta)
    }

    fun setLimitEnabled(enabled: Boolean) {
        preferencesRepository.saveLimitEnabled(enabled)
        _uiState.update { it.copy(isLimitEnabled = enabled) }
        syncOverspeedTransition(System.currentTimeMillis())
    }

    fun cycleEarlyWarningKmh() {
        val options = listOf(5, 10, 3, 0)
        val currentIdx = options.indexOf(_uiState.value.earlyWarningKmh)
        val next = options[(currentIdx + 1) % options.size]
        preferencesRepository.saveEarlyWarningKmh(next)
        _uiState.update { it.copy(earlyWarningKmh = next) }
    }

    fun cycleAlarmSoundMode() {
        val modes = AlarmSoundMode.entries
        val next = modes[(_uiState.value.alarmSoundMode.ordinal + 1) % modes.size]
        preferencesRepository.saveAlarmSoundMode(next)
        _uiState.update { it.copy(alarmSoundMode = next) }
    }

    fun toggleSound() {
        val next = if (_uiState.value.isSoundEnabled) AlarmSoundMode.OFF else AlarmSoundMode.FAST_BEEP
        preferencesRepository.saveAlarmSoundMode(next)
        _uiState.update { it.copy(alarmSoundMode = next) }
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
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                isSimulationMode = enabled,
                simulatedSpeedKmh = if (enabled) state.simulatedSpeedKmh else 0f,
                lastSampleTimestampMs = now,
            )
        }
        if (enabled) {
            recordSample(now, _uiState.value.simulatedSpeedKmh)
        }
        syncOverspeedTransition(now)
    }

    fun setSimulatedSpeedKmh(speedKmh: Float) {
        val now = System.currentTimeMillis()
        val clamped = speedKmh.coerceIn(0f, 160f)
        _uiState.update { state ->
            val updatedMax = if (state.isSimulationMode) {
                maxOf(state.maxSpeedKmh, clamped)
            } else {
                state.maxSpeedKmh
            }
            val updatedAvg = if (state.isSimulationMode && clamped >= SpeedCalculator.MIN_MOVING_SPEED_KMH) {
                movingSpeedSumKmh += clamped
                movingSampleCount += 1
                (movingSpeedSumKmh / movingSampleCount).toFloat()
            } else {
                state.averageSpeedKmh
            }
            state.copy(
                simulatedSpeedKmh = clamped,
                maxSpeedKmh = updatedMax,
                averageSpeedKmh = updatedAvg,
                lastSampleTimestampMs = now,
            )
        }
        if (_uiState.value.isSimulationMode) {
            recordSample(now, clamped)
        }
        syncOverspeedTransition(now)
    }

    fun resetTrip() {
        val now = System.currentTimeMillis()
        lastGpsReading = null
        movingSpeedSumKmh = 0.0
        movingSampleCount = 0
        wasOverspeeding = _uiState.value.isOverspeeding
        activeOverspeedStartMs = if (wasOverspeeding) now else 0L
        activeOverspeedPeakKmh = if (wasOverspeeding) _uiState.value.activeSpeedKmh else 0f
        _uiState.update { state ->
            state.copy(
                maxSpeedKmh = state.activeSpeedKmh,
                averageSpeedKmh = 0f,
                tripDistanceKm = 0.0,
                tripStartTimestampMs = now,
                lastSampleTimestampMs = now,
                overspeedCount = 0,
                totalOverspeedSeconds = 0,
                overspeedEvents = emptyList(),
                speedSamples = emptyList(),
            )
        }
    }

    private fun recordSample(timestampMs: Long, speedKmh: Float?) {
        _uiState.update { state ->
            val existing = state.speedSamples
            val last = existing.lastOrNull()
            // Avoid flooding duplicate points faster than 600ms unless signal state changed
            if (last != null &&
                (last.speedKmh == null) == (speedKmh == null) &&
                timestampMs - last.timestampMs < 600L &&
                kotlin.math.abs((last.speedKmh ?: 0f) - (speedKmh ?: 0f)) < 2f
            ) {
                return@update state
            }
            val appended = existing + SpeedSample(timestampMs = timestampMs, speedKmh = speedKmh)
            val trimmed = if (appended.size > MAX_CHART_SAMPLES) {
                appended.filterIndexed { index, _ -> index % 2 == 0 || index == appended.lastIndex }
            } else {
                appended
            }
            state.copy(speedSamples = trimmed)
        }
    }

    private fun syncOverspeedTransition(timestampMs: Long) {
        val state = _uiState.value
        val isNowOverspeeding = state.isOverspeeding

        if (isNowOverspeeding) {
            if (!wasOverspeeding) {
                activeOverspeedStartMs = timestampMs
                activeOverspeedPeakKmh = state.activeSpeedKmh
                _uiState.update { it.copy(overspeedCount = it.overspeedCount + 1) }
            } else {
                activeOverspeedPeakKmh = maxOf(activeOverspeedPeakKmh, state.activeSpeedKmh)
            }
        } else if (wasOverspeeding) {
            val durationSec = (((timestampMs - activeOverspeedStartMs).coerceAtLeast(1_000L)) / 1_000L).toInt()
            val event = OverspeedEvent(
                peakSpeedKmh = activeOverspeedPeakKmh.roundToInt().coerceAtLeast(state.speedLimitKmh),
                limitKmh = state.speedLimitKmh,
                durationSeconds = durationSec,
                startTimestampMs = activeOverspeedStartMs,
            )
            _uiState.update { current ->
                current.copy(
                    isAlarmSnoozed = false, // Auto-rearm once back below limit!
                    totalOverspeedSeconds = current.totalOverspeedSeconds + durationSec,
                    overspeedEvents = (listOf(event) + current.overspeedEvents).take(20),
                )
            }
            activeOverspeedStartMs = 0L
            activeOverspeedPeakKmh = 0f
        } else if (state.isAlarmSnoozed) {
            _uiState.update { it.copy(isAlarmSnoozed = false) }
        }

        wasOverspeeding = isNowOverspeeding
    }

    companion object {
        private const val MAX_CHART_SAMPLES = 180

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
