package com.example.speedalert.ui.speedometer

import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.data.SpeedSettings
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.domain.UiDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSpeedPreferencesRepository(
    var settings: SpeedSettings = SpeedSettings(),
) : SpeedPreferencesRepository {
    override fun loadSettings(): SpeedSettings = settings
    override fun saveUiDesignStyle(style: UiDesignStyle) {
        settings = settings.copy(uiDesignStyle = style)
    }

    override fun saveSpeedLimitKmh(limitKmh: Int) {
        settings = settings.copy(speedLimitKmh = limitKmh)
    }

    override fun saveLimitEnabled(enabled: Boolean) {
        settings = settings.copy(isLimitEnabled = enabled)
    }

    override fun saveEarlyWarningKmh(earlyWarningKmh: Int) {
        settings = settings.copy(earlyWarningKmh = earlyWarningKmh)
    }

    override fun saveSpeedBufferKmh(bufferKmh: Int) {
        settings = settings.copy(speedBufferKmh = bufferKmh)
    }

    override fun saveGpsValidationDelaySec(delaySec: Int) {
        settings = settings.copy(gpsValidationDelaySec = delaySec)
    }

    override fun saveAlarmSoundMode(mode: AlarmSoundMode) {
        settings = settings.copy(alarmSoundMode = mode)
    }

    override fun saveAlarmPattern(pattern: AlarmPattern) {
        settings = settings.copy(alarmPattern = pattern)
    }

    override fun saveAlarmPauseSec(pauseSec: Int) {
        settings = settings.copy(alarmPauseSec = pauseSec)
    }

    override fun saveSoundEnabled(enabled: Boolean) {
        settings = settings.copy(
            alarmSoundMode = if (enabled) AlarmSoundMode.LOUD_SIREN else AlarmSoundMode.OFF
        )
    }

    override fun saveVibrationEnabled(enabled: Boolean) {
        settings = settings.copy(isVibrationEnabled = enabled)
    }

    override fun saveTtsEnabled(enabled: Boolean) {
        settings = settings.copy(isTtsEnabled = enabled)
    }

    override fun saveSpeedUnit(unit: SpeedUnit) {
        settings = settings.copy(speedUnit = unit)
    }
}

class SpeedometerViewModelTest {

    @Test
    fun alarmPauseDefaultsToTenSecondsAndStaysInRange() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)
        assertEquals(10, vm.uiState.value.alarmPauseSec)

        vm.setAlarmPauseSec(15)
        assertEquals(15, SpeedometerViewModel(repo).uiState.value.alarmPauseSec)

        vm.setAlarmPauseSec(0)
        assertEquals(5, vm.uiState.value.alarmPauseSec)
        vm.setAlarmPauseSec(65)
        assertEquals(60, vm.uiState.value.alarmPauseSec)
    }

    @Test
    fun tripleAlarmPatternIsDefaultAndChangeIsSaved() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)
        assertEquals(AlarmPattern.TRIPLE, vm.uiState.value.alarmPattern)

        vm.cycleAlarmPattern()
        assertEquals(AlarmPattern.CONTINUOUS, vm.uiState.value.alarmPattern)
        assertEquals(AlarmPattern.CONTINUOUS, SpeedometerViewModel(repo).uiState.value.alarmPattern)

        vm.cycleAlarmPattern()
        assertEquals(AlarmPattern.TRIPLE, repo.settings.alarmPattern)
    }

    @Test
    fun approximateLocationMovesMapWithoutSpeedLock() {
        val vm = SpeedometerViewModel(FakeSpeedPreferencesRepository())
        vm.onLocationPermissionChanged(granted = true, isGpsProviderEnabled = true)
        vm.onGpsEvent(GpsTrackerEvent.ApproximateLocation(-7.01, 110.42))
        assertEquals(GpsStatus.SEARCHING, vm.uiState.value.gpsStatus)
        assertEquals(-7.01, vm.uiState.value.lastLatitude!!, 0.0)
        assertFalse(vm.uiState.value.hasReadableSpeed)
    }

    @Test
    fun lostSignalClearsSpeedAfterTimeoutButRestartKeepsFreshFix() {
        val vm = SpeedometerViewModel(FakeSpeedPreferencesRepository())
        vm.onLocationPermissionChanged(granted = true, isGpsProviderEnabled = true)
        vm.onGpsEvent(
            GpsTrackerEvent.ReadingReceived(GpsReading(30f, 4f, -7.01, 110.42, System.currentTimeMillis()))
        )
        assertTrue(vm.uiState.value.isOverspeeding)

        vm.onGpsEvent(GpsTrackerEvent.StatusChanged(GpsStatus.SEARCHING))
        assertEquals(GpsStatus.LOCKED, vm.uiState.value.gpsStatus)

        vm.checkGpsTimeout(System.currentTimeMillis() + 1_000L)
        assertEquals(GpsStatus.LOCKED, vm.uiState.value.gpsStatus)

        vm.checkGpsTimeout(System.currentTimeMillis() + 10_000L)
        assertEquals(GpsStatus.SEARCHING, vm.uiState.value.gpsStatus)
        assertFalse(vm.uiState.value.isOverspeeding)
    }

    @Test
    fun savedThemeNamesFromOlderVersionsStillWork() {
        assertEquals(UiDesignStyle.MARKA, UiDesignStyle.fromStoredName("CLAUDE_RAMBU"))
        assertEquals(UiDesignStyle.VELOX_DARK, UiDesignStyle.fromStoredName("VELOX_DARK"))
        assertEquals(UiDesignStyle.MARKA, UiDesignStyle.fromStoredName(null))
    }

    @Test
    fun markaIsDefaultAndCanSwitchToVelox() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)

        assertEquals(UiDesignStyle.MARKA, vm.uiState.value.uiDesignStyle)
        assertFalse(vm.uiState.value.isMapDarkTheme)

        vm.toggleUiDesignStyle()
        assertEquals(UiDesignStyle.VELOX_DARK, vm.uiState.value.uiDesignStyle)
        assertTrue(vm.uiState.value.isMapDarkTheme)
        vm.selectTab(AppTab.HUD)
        assertEquals(AppTab.HUD, vm.uiState.value.selectedTab)

        vm.toggleUiDesignStyle()
        assertEquals(UiDesignStyle.MARKA, vm.uiState.value.uiDesignStyle)
        assertEquals(AppTab.KECEPATAN, vm.uiState.value.selectedTab)
    }

    @Test
    fun snooze30s_expiresAndLogsManualSnoozeInOverspeedEvent() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 80))
        val vm = SpeedometerViewModel(repo)

        vm.setSimulationMode(true)
        vm.setSimulatedSpeedKmh(94f)
        assertTrue(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.shouldPlayActiveAlarm)

        vm.snoozeAlarm(durationMs = 30_000L)
        assertFalse(vm.uiState.value.shouldPlayActiveAlarm)

        // Expiry after 30s re-enables active alarm if still overspeeding
        val expiryTime = vm.uiState.value.snoozeUntilTimestampMs + 100L
        vm.checkSnoozeExpiry(expiryTime)
        assertTrue(vm.uiState.value.shouldPlayActiveAlarm)

        // Slowing down records event with wasSnoozedManually = true
        vm.setSimulatedSpeedKmh(64f)
        assertFalse(vm.uiState.value.isOverspeeding)
        assertEquals(1, vm.uiState.value.overspeedEvents.size)
        assertTrue(vm.uiState.value.overspeedEvents.first().wasSnoozedManually)
        assertEquals(94, vm.uiState.value.overspeedEvents.first().peakSpeedKmh)
    }

    @Test
    fun raiseLimitToNextTierAndGpxExport_workCorrectly() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 80))
        val vm = SpeedometerViewModel(repo)

        vm.onGpsEvent(GpsTrackerEvent.SatellitesChanged(usedInFix = 14, visible = 22))
        assertEquals(14, vm.uiState.value.satellitesUsed)

        val reading = GpsReading(
            speedMps = 25f, // 90 km/j
            accuracyMeters = 1.8f,
            latitude = -6.5950,
            longitude = 106.8166,
            timestampMs = 10_000L,
            altitudeMeters = 142.0,
            bearingDegrees = 164f,
        )
        vm.onGpsEvent(GpsTrackerEvent.ReadingReceived(reading))
        assertEquals(GpsStatus.LOCKED, vm.uiState.value.gpsStatus)
        assertTrue(vm.uiState.value.isOverspeeding)

        // Tap "Naikkan Batas -> 100 km/j"
        vm.raiseSpeedLimitToNextTier()
        assertEquals(100, vm.uiState.value.speedLimitKmh)
        assertFalse(vm.uiState.value.isOverspeeding)

        val gpx = vm.buildGpxExportXml()
        assertTrue(gpx.contains("<gpx"))
        assertTrue(gpx.contains("-6.595"))
    }

    @Test
    fun landscapeCollapseAndSimulationMapMovement_workCorrectly() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)

        // Default landscape state: menu collapsed + integrated live map + day map theme
        assertTrue(vm.uiState.value.isLandscapeMenuCollapsed)
        assertEquals(LandscapeRightMode.INTEGRATED_MAP, vm.uiState.value.landscapeRightMode)
        assertFalse(vm.uiState.value.isMapDarkTheme)

        vm.toggleLandscapeMenuCollapsed()
        assertFalse(vm.uiState.value.isLandscapeMenuCollapsed)

        vm.setLandscapeRightMode(LandscapeRightMode.GMAPS_DOCK)
        assertEquals(LandscapeRightMode.GMAPS_DOCK, vm.uiState.value.landscapeRightMode)

        vm.toggleMapDarkTheme()
        assertTrue(vm.uiState.value.isMapDarkTheme)

        // Simulation mode advances vehicle coordinates along route trail
        vm.setSimulationMode(true)
        vm.setSimulatedSpeedKmh(72f)
        val initialLat = vm.uiState.value.lastLatitude
        vm.advanceSimulationTick(nowMs = 10_000L)
        vm.advanceSimulationTick(nowMs = 11_000L)

        assertTrue(vm.uiState.value.lastLatitude != null)
        assertTrue(vm.uiState.value.lastLatitude != initialLat)
        assertTrue(vm.uiState.value.tripDistanceKm > 0.0)
    }
}
