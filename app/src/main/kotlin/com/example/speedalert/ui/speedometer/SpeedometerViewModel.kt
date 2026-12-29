package com.example.speedalert.ui.speedometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SharedPrefsSpeedRepository
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.OverspeedEvent
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedSample
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.domain.UiDesignStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

enum class RambuTab {
    KECEPATAN,
    ALARM,
    PERJALANAN,
    HUD,
}

enum class LandscapeRightMode(val shortLabel: String) {
    INTEGRATED_MAP("Peta Live"),
    GMAPS_DOCK("Slot GMaps"),
    CONTROLS_PANEL("Kontrol"),
}

data class SpeedometerUiState(
    val uiDesignStyle: UiDesignStyle = UiDesignStyle.CLAUDE_RAMBU,
    val selectedTab: RambuTab = RambuTab.KECEPATAN,
    val isLandscapeMenuCollapsed: Boolean = true,
    val landscapeRightMode: LandscapeRightMode = LandscapeRightMode.INTEGRATED_MAP,
    val isMapDarkTheme: Boolean = false,
    val isHudMirrored: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasDismissedPermissionScreen: Boolean = false,
    val currentSpeedKmh: Float = 0f,
    val speedLimitKmh: Int = SharedPrefsSpeedRepository.DEFAULT_SPEED_LIMIT_KMH,
    val isLimitEnabled: Boolean = true,
    val earlyWarningKmh: Int = SharedPrefsSpeedRepository.DEFAULT_EARLY_WARNING_KMH,
    val speedBufferKmh: Int = 0,
    val gpsValidationDelaySec: Int = 0,
    val alarmSoundMode: AlarmSoundMode = AlarmSoundMode.LOUD_SIREN,
    val alarmPattern: AlarmPattern = AlarmPattern.TRIPLE,
    val alarmPauseSec: Int = AlarmPattern.DEFAULT_PAUSE_SEC,
    val isVibrationEnabled: Boolean = true,
    val isTtsEnabled: Boolean = false,
    val isAlarmSnoozed: Boolean = false,
    val snoozeUntilTimestampMs: Long = 0L,
    val activeOverspeedStartedMs: Long = 0L,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val gpsStatus: GpsStatus = GpsStatus.NO_PERMISSION,
    val gpsAccuracyMeters: Float? = null,
    val satellitesUsed: Int = 0,
    val satellitesVisible: Int = 0,
    val hasLockedOnce: Boolean = false,
    val altitudeMeters: Double? = null,
    val bearingDegrees: Float? = null,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val isTripPaused: Boolean = false,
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

    val displayTriggerSpeed: Int
        get() = SpeedCalculator.convertFromKmh((speedLimitKmh + speedBufferKmh).toFloat(), speedUnit).roundToInt()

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
            speedBufferKmh = speedBufferKmh,
        )

    val shouldPlayActiveAlarm: Boolean
        get() = isOverspeeding && !isAlarmSnoozed

    val isApproachingLimit: Boolean
        get() = hasReadableSpeed && SpeedCalculator.isApproachingLimit(
            currentSpeedKmh = activeSpeedKmh,
            speedLimitKmh = speedLimitKmh,
            earlyWarningKmh = earlyWarningKmh,
            isLimitEnabled = isLimitEnabled,
            speedBufferKmh = speedBufferKmh,
        )

    val excessDisplaySpeed: Int
        get() = (displaySpeed - displaySpeedLimit).coerceAtLeast(0)

    val remainingToLimitDisplaySpeed: Int
        get() = (displaySpeedLimit - displaySpeed).coerceAtLeast(0)

    val showPermissionOnboarding: Boolean
        get() = uiDesignStyle == UiDesignStyle.CLAUDE_RAMBU &&
            !hasLocationPermission &&
            !hasDismissedPermissionScreen &&
            !isSimulationMode

    val tripElapsedSeconds: Int
        get() = (((lastSampleTimestampMs - tripStartTimestampMs).coerceAtLeast(0L)) / 1_000L).toInt()

    val tripDurationMinutes: Int
        get() = (tripElapsedSeconds / 60)

    val compliancePercent: Int
        get() {
            val totalSec = tripElapsedSeconds.coerceAtLeast(1)
            if (overspeedCount == 0 && totalOverspeedSeconds == 0) return 100
            val overSec = totalOverspeedSeconds.coerceAtMost(totalSec)
            return (((totalSec - overSec).toDouble() / totalSec.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        }
}

class SpeedometerViewModel(
    private val preferencesRepository: SpeedPreferencesRepository,
) : ViewModel() {

    private val initialSettings = preferencesRepository.loadSettings()
    private val initialNow = System.currentTimeMillis()

    private val _uiState = MutableStateFlow(
        SpeedometerUiState(
            uiDesignStyle = initialSettings.uiDesignStyle,
            isMapDarkTheme = initialSettings.uiDesignStyle == UiDesignStyle.VELOX_DARK,
            speedLimitKmh = initialSettings.speedLimitKmh,
            isLimitEnabled = initialSettings.isLimitEnabled,
            earlyWarningKmh = initialSettings.earlyWarningKmh,
            speedBufferKmh = initialSettings.speedBufferKmh,
            gpsValidationDelaySec = initialSettings.gpsValidationDelaySec,
            alarmSoundMode = initialSettings.alarmSoundMode,
            alarmPattern = initialSettings.alarmPattern,
            alarmPauseSec = initialSettings.alarmPauseSec,
            isVibrationEnabled = initialSettings.isVibrationEnabled,
            isTtsEnabled = initialSettings.isTtsEnabled,
            speedUnit = initialSettings.speedUnit,
            tripStartTimestampMs = initialNow,
            lastSampleTimestampMs = initialNow,
        )
    )
    val uiState: StateFlow<SpeedometerUiState> = _uiState.asStateFlow()

    private var lastGpsReading: GpsReading? = null
    private var lastFixReceivedAtMs = 0L
    private var movingSpeedSumKmh: Double = 0.0
    private var movingSampleCount: Int = 0
    private var wasOverspeeding: Boolean = false
    private var activeOverspeedStartMs: Long = 0L
    private var activeOverspeedPeakKmh: Float = 0f
    private var activeOverspeedSnoozedManually: Boolean = false

    fun setUiDesignStyle(style: UiDesignStyle) {
        preferencesRepository.saveUiDesignStyle(style)
        _uiState.update { state ->
            val safeTab = if (style == UiDesignStyle.CLAUDE_RAMBU && state.selectedTab == RambuTab.HUD) {
                RambuTab.KECEPATAN
            } else {
                state.selectedTab
            }
            state.copy(
                uiDesignStyle = style,
                selectedTab = safeTab,
                // Each style starts with the map theme that matches its own colors
                isMapDarkTheme = style == UiDesignStyle.VELOX_DARK,
            )
        }
    }

    fun toggleUiDesignStyle() {
        val next = when (_uiState.value.uiDesignStyle) {
            UiDesignStyle.VELOX_DARK -> UiDesignStyle.CLAUDE_RAMBU
            UiDesignStyle.CLAUDE_RAMBU -> UiDesignStyle.VELOX_DARK
        }
        setUiDesignStyle(next)
    }

    fun selectTab(tab: RambuTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleLandscapeMenuCollapsed() {
        _uiState.update { it.copy(isLandscapeMenuCollapsed = !it.isLandscapeMenuCollapsed) }
    }

    fun setLandscapeRightMode(mode: LandscapeRightMode) {
        _uiState.update { state ->
            val autoCollapse = if (mode != LandscapeRightMode.CONTROLS_PANEL) true else state.isLandscapeMenuCollapsed
            state.copy(
                landscapeRightMode = mode,
                isLandscapeMenuCollapsed = autoCollapse,
            )
        }
    }

    fun toggleMapDarkTheme() {
        _uiState.update { it.copy(isMapDarkTheme = !it.isMapDarkTheme) }
    }

    fun advanceSimulationTick(nowMs: Long = System.currentTimeMillis()) {
        val state = _uiState.value
        if (!state.isSimulationMode || state.isTripPaused || state.simulatedSpeedKmh <= 0.5f) return

        val baseLat = state.lastLatitude ?: -6.2088
        val baseLon = state.lastLongitude ?: 106.8456
        val currentHeading = ((state.bearingDegrees ?: 145f) + 2.5f) % 360f
        val metersPerSec = state.simulatedSpeedKmh / 3.6
        val rad = Math.toRadians(currentHeading.toDouble())
        val dLat = (metersPerSec * kotlin.math.cos(rad)) / 111_320.0
        val dLon = (metersPerSec * kotlin.math.sin(rad)) / (111_320.0 * kotlin.math.cos(Math.toRadians(baseLat)))
        val nextLat = baseLat + dLat
        val nextLon = baseLon + dLon

        _uiState.update {
            it.copy(
                lastLatitude = nextLat,
                lastLongitude = nextLon,
                bearingDegrees = currentHeading,
                tripDistanceKm = it.tripDistanceKm + (metersPerSec / 1000.0),
                lastSampleTimestampMs = nowMs,
            )
        }
        recordSample(
            timestampMs = nowMs,
            speedKmh = state.simulatedSpeedKmh,
            latitude = nextLat,
            longitude = nextLon,
            altitudeMeters = state.altitudeMeters ?: 45.0,
        )
    }

    fun toggleHudMirror() {
        _uiState.update { it.copy(isHudMirrored = !it.isHudMirrored) }
    }

    fun toggleTripPause() {
        _uiState.update { it.copy(isTripPaused = !it.isTripPaused) }
    }

    fun dismissPermissionOnboarding() {
        _uiState.update { it.copy(hasDismissedPermissionScreen = true) }
    }

    fun snoozeAlarm(durationMs: Long = 30_000L) {
        if (_uiState.value.isOverspeeding) {
            activeOverspeedSnoozedManually = true
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isAlarmSnoozed = true,
                    snoozeUntilTimestampMs = now + durationMs,
                )
            }
        }
    }

    fun unsnoozeAlarm() {
        _uiState.update { it.copy(isAlarmSnoozed = false, snoozeUntilTimestampMs = 0L) }
    }

    fun checkSnoozeExpiry(nowMs: Long = System.currentTimeMillis()) {
        val state = _uiState.value
        if (state.isAlarmSnoozed && state.snoozeUntilTimestampMs in 1L..nowMs) {
            _uiState.update { it.copy(isAlarmSnoozed = false, snoozeUntilTimestampMs = 0L) }
        }
    }

    /** Removes the last speed when the signal stops, for example in a tunnel. */
    fun checkGpsTimeout(nowMs: Long = System.currentTimeMillis()) {
        if (_uiState.value.gpsStatus == GpsStatus.LOCKED &&
            nowMs - lastFixReceivedAtMs >= GPS_FIX_TIMEOUT_MS
        ) {
            lastFixReceivedAtMs = 0L
            onGpsEvent(GpsTrackerEvent.StatusChanged(GpsStatus.SEARCHING))
        }
    }

    fun raiseSpeedLimitToNextTier() {
        val current = _uiState.value.speedLimitKmh
        val nextTier = when {
            current < 50 -> 50
            current < 80 -> 80
            current < 100 -> 100
            current < 120 -> 120
            else -> (current + 20).coerceAtMost(SharedPrefsSpeedRepository.MAX_SPEED_LIMIT_KMH)
        }
        setSpeedLimitKmh(nextTier)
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
            if (!_uiState.value.isSimulationMode && !_uiState.value.isTripPaused) {
                recordSample(timestampMs = System.currentTimeMillis(), speedKmh = null)
            }
            syncOverspeedTransition(System.currentTimeMillis())
        }
    }

    fun onGpsEvent(event: GpsTrackerEvent) {
        val now = System.currentTimeMillis()
        when (event) {
            is GpsTrackerEvent.SatellitesChanged -> {
                _uiState.update {
                    it.copy(
                        satellitesUsed = event.usedInFix,
                        satellitesVisible = event.visible,
                    )
                }
            }

            is GpsTrackerEvent.ApproximateLocation -> {
                _uiState.update { state ->
                    if (state.isSimulationMode || state.gpsStatus == GpsStatus.LOCKED) {
                        state
                    } else {
                        state.copy(lastLatitude = event.latitude, lastLongitude = event.longitude)
                    }
                }
            }

            is GpsTrackerEvent.StatusChanged -> {
                // The tracker restarts after each pause. Keep a fix that is still fresh.
                if (event.status == GpsStatus.SEARCHING &&
                    _uiState.value.gpsStatus == GpsStatus.LOCKED &&
                    now - lastFixReceivedAtMs < GPS_FIX_TIMEOUT_MS
                ) {
                    return
                }
                _uiState.update { state ->
                    state.copy(
                        gpsStatus = event.status,
                        currentSpeedKmh = if (event.status != GpsStatus.LOCKED) 0f else state.currentSpeedKmh,
                        gpsAccuracyMeters = if (event.status == GpsStatus.LOCKED) state.gpsAccuracyMeters else null,
                    )
                }
                if (event.status != GpsStatus.LOCKED) {
                    lastGpsReading = null
                    if (!_uiState.value.isSimulationMode && !_uiState.value.isTripPaused) {
                        recordSample(timestampMs = now, speedKmh = null)
                    }
                }
                syncOverspeedTransition(now)
            }

            is GpsTrackerEvent.ReadingReceived -> {
                val reading = event.reading
                lastFixReceivedAtMs = now
                val hadPreviousReading = lastGpsReading != null
                val measuredKmh = SpeedCalculator.computeSpeedKmh(reading, lastGpsReading)
                val deltaDistanceKm = if (_uiState.value.isTripPaused) {
                    0.0
                } else {
                    SpeedCalculator.computeDistanceDeltaKm(lastGpsReading, reading)
                }
                lastGpsReading = reading

                _uiState.update { state ->
                    val alpha = if (state.gpsValidationDelaySec >= 2) 0.42f else 0.6f
                    val smoothedKmh = if (hadPreviousReading) {
                        SpeedCalculator.smoothSpeed(state.currentSpeedKmh, measuredKmh, alpha)
                    } else {
                        measuredKmh
                    }
                    val updatedMax = if (!state.isSimulationMode && !state.isTripPaused) {
                        maxOf(state.maxSpeedKmh, smoothedKmh)
                    } else {
                        state.maxSpeedKmh
                    }
                    val updatedDistance = if (!state.isSimulationMode && !state.isTripPaused) {
                        state.tripDistanceKm + deltaDistanceKm
                    } else {
                        state.tripDistanceKm
                    }
                    val updatedAverage = if (!state.isSimulationMode &&
                        !state.isTripPaused &&
                        smoothedKmh >= SpeedCalculator.MIN_MOVING_SPEED_KMH
                    ) {
                        movingSpeedSumKmh += smoothedKmh
                        movingSampleCount += 1
                        (movingSpeedSumKmh / movingSampleCount).toFloat()
                    } else {
                        state.averageSpeedKmh
                    }

                    state.copy(
                        currentSpeedKmh = smoothedKmh,
                        gpsStatus = GpsStatus.LOCKED,
                        hasLockedOnce = true,
                        gpsAccuracyMeters = reading.accuracyMeters,
                        altitudeMeters = reading.altitudeMeters ?: state.altitudeMeters,
                        bearingDegrees = reading.bearingDegrees ?: state.bearingDegrees,
                        lastLatitude = reading.latitude,
                        lastLongitude = reading.longitude,
                        maxSpeedKmh = updatedMax,
                        averageSpeedKmh = updatedAverage,
                        tripDistanceKm = updatedDistance,
                        lastSampleTimestampMs = if (state.isTripPaused) state.lastSampleTimestampMs else reading.timestampMs,
                    )
                }

                if (!_uiState.value.isSimulationMode && !_uiState.value.isTripPaused) {
                    recordSample(
                        timestampMs = reading.timestampMs,
                        speedKmh = _uiState.value.currentSpeedKmh,
                        latitude = reading.latitude,
                        longitude = reading.longitude,
                        altitudeMeters = reading.altitudeMeters,
                    )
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

    fun cycleSpeedBufferKmh() {
        val options = listOf(0, 3, 5)
        val currentIdx = options.indexOf(_uiState.value.speedBufferKmh)
        val next = options[(currentIdx + 1) % options.size]
        preferencesRepository.saveSpeedBufferKmh(next)
        _uiState.update { it.copy(speedBufferKmh = next) }
        syncOverspeedTransition(System.currentTimeMillis())
    }

    fun cycleGpsValidationDelaySec() {
        val options = listOf(0, 1, 2)
        val currentIdx = options.indexOf(_uiState.value.gpsValidationDelaySec)
        val next = options[(currentIdx + 1) % options.size]
        preferencesRepository.saveGpsValidationDelaySec(next)
        _uiState.update { it.copy(gpsValidationDelaySec = next) }
    }

    fun cycleAlarmSoundMode() {
        val modes = AlarmSoundMode.entries
        val next = modes[(_uiState.value.alarmSoundMode.ordinal + 1) % modes.size]
        preferencesRepository.saveAlarmSoundMode(next)
        _uiState.update { it.copy(alarmSoundMode = next) }
    }

    fun cycleAlarmPattern() {
        val patterns = AlarmPattern.entries
        val next = patterns[(_uiState.value.alarmPattern.ordinal + 1) % patterns.size]
        preferencesRepository.saveAlarmPattern(next)
        _uiState.update { it.copy(alarmPattern = next) }
    }

    fun setAlarmPauseSec(pauseSec: Int) {
        val clamped = pauseSec.coerceIn(AlarmPattern.MIN_PAUSE_SEC, AlarmPattern.MAX_PAUSE_SEC)
        preferencesRepository.saveAlarmPauseSec(clamped)
        _uiState.update { it.copy(alarmPauseSec = clamped) }
    }

    fun toggleSound() {
        val next = if (_uiState.value.isSoundEnabled) AlarmSoundMode.OFF else AlarmSoundMode.LOUD_SIREN
        preferencesRepository.saveAlarmSoundMode(next)
        _uiState.update { it.copy(alarmSoundMode = next) }
    }

    fun toggleVibration() {
        val next = !_uiState.value.isVibrationEnabled
        preferencesRepository.saveVibrationEnabled(next)
        _uiState.update { it.copy(isVibrationEnabled = next) }
    }

    fun toggleTts() {
        val next = !_uiState.value.isTtsEnabled
        preferencesRepository.saveTtsEnabled(next)
        _uiState.update { it.copy(isTtsEnabled = next) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        preferencesRepository.saveSpeedUnit(unit)
        _uiState.update { it.copy(speedUnit = unit) }
    }

    fun toggleSpeedUnit() {
        val next = when (_uiState.value.speedUnit) {
            SpeedUnit.KMH -> SpeedUnit.MPH
            SpeedUnit.MPH -> SpeedUnit.KMH
        }
        setSpeedUnit(next)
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
        val clamped = speedKmh.coerceIn(0f, 180f)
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
        activeOverspeedSnoozedManually = false
        _uiState.update { state ->
            state.copy(
                isTripPaused = false,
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

    fun buildGpxExportXml(): String {
        val state = _uiState.value
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="VELOX GPS SpeedAlert" xmlns="http://www.topografix.com/GPX/1/1">""")
        sb.appendLine("""  <metadata>""")
        sb.appendLine("""    <name>Perjalanan VELOX GPS</name>""")
        sb.appendLine("""    <time>${iso.format(Date(state.tripStartTimestampMs))}</time>""")
        sb.appendLine("""  </metadata>""")
        sb.appendLine("""  <trk>""")
        sb.appendLine("""    <name>Jarak ${String.format(Locale.US, "%.2f", state.tripDistanceKm)} km • Batas ${state.speedLimitKmh} km/j</name>""")
        sb.appendLine("""    <trkseg>""")
        state.speedSamples.forEach { sample ->
            val lat = sample.latitude ?: state.lastLatitude ?: -6.200000
            val lon = sample.longitude ?: state.lastLongitude ?: 106.816666
            sb.appendLine("""      <trkpt lat="$lat" lon="$lon">""")
            sample.altitudeMeters?.let { sb.appendLine("""        <ele>${String.format(Locale.US, "%.1f", it)}</ele>""") }
            sb.appendLine("""        <time>${iso.format(Date(sample.timestampMs))}</time>""")
            sample.speedKmh?.let {
                sb.appendLine("""        <extensions><speed_kmh>${String.format(Locale.US, "%.1f", it)}</speed_kmh></extensions>""")
            }
            sb.appendLine("""      </trkpt>""")
        }
        sb.appendLine("""    </trkseg>""")
        sb.appendLine("""  </trk>""")
        sb.appendLine("""</gpx>""")
        return sb.toString()
    }

    private fun recordSample(
        timestampMs: Long,
        speedKmh: Float?,
        latitude: Double? = null,
        longitude: Double? = null,
        altitudeMeters: Double? = null,
    ) {
        _uiState.update { state ->
            val existing = state.speedSamples
            val last = existing.lastOrNull()
            if (last != null &&
                (last.speedKmh == null) == (speedKmh == null) &&
                timestampMs - last.timestampMs < 600L &&
                kotlin.math.abs((last.speedKmh ?: 0f) - (speedKmh ?: 0f)) < 2f
            ) {
                return@update state
            }
            val appended = existing + SpeedSample(
                timestampMs = timestampMs,
                speedKmh = speedKmh,
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
            )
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
                activeOverspeedSnoozedManually = false
                _uiState.update {
                    it.copy(
                        overspeedCount = it.overspeedCount + 1,
                        activeOverspeedStartedMs = timestampMs,
                    )
                }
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
                wasSnoozedManually = activeOverspeedSnoozedManually,
                latitude = state.lastLatitude,
                longitude = state.lastLongitude,
            )
            _uiState.update { current ->
                current.copy(
                    isAlarmSnoozed = false,
                    snoozeUntilTimestampMs = 0L,
                    activeOverspeedStartedMs = 0L,
                    totalOverspeedSeconds = current.totalOverspeedSeconds + durationSec,
                    overspeedEvents = (listOf(event) + current.overspeedEvents).take(25),
                )
            }
            activeOverspeedStartMs = 0L
            activeOverspeedPeakKmh = 0f
            activeOverspeedSnoozedManually = false
        } else if (state.isAlarmSnoozed) {
            _uiState.update {
                it.copy(
                    isAlarmSnoozed = false,
                    snoozeUntilTimestampMs = 0L,
                    activeOverspeedStartedMs = 0L,
                )
            }
        }

        wasOverspeeding = isNowOverspeeding
    }

    companion object {
        private const val MAX_CHART_SAMPLES = 180
        private const val GPS_FIX_TIMEOUT_MS = 6_000L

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
