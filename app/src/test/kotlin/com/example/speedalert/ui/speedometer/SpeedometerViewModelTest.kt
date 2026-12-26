package com.example.speedalert.ui.speedometer

import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.data.SpeedSettings
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.GpsReading
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSpeedPreferencesRepository(
    var settings: SpeedSettings = SpeedSettings(),
) : SpeedPreferencesRepository {
    override fun loadSettings(): SpeedSettings = settings
    override fun saveSpeedLimitKmh(limitKmh: Int) {
        settings = settings.copy(speedLimitKmh = limitKmh)
    }

    override fun saveLimitEnabled(enabled: Boolean) {
        settings = settings.copy(isLimitEnabled = enabled)
    }

    override fun saveEarlyWarningKmh(earlyWarningKmh: Int) {
        settings = settings.copy(earlyWarningKmh = earlyWarningKmh)
    }

    override fun saveAlarmSoundMode(mode: AlarmSoundMode) {
        settings = settings.copy(alarmSoundMode = mode)
    }

    override fun saveSoundEnabled(enabled: Boolean) {
        settings = settings.copy(
            alarmSoundMode = if (enabled) AlarmSoundMode.FAST_BEEP else AlarmSoundMode.OFF
        )
    }

    override fun saveVibrationEnabled(enabled: Boolean) {
        settings = settings.copy(isVibrationEnabled = enabled)
    }

    override fun saveSpeedUnit(unit: SpeedUnit) {
        settings = settings.copy(speedUnit = unit)
    }
}

class SpeedometerViewModelTest {

    @Test
    fun snoozeAlarm_silencesCurrentExcursionAndAutoRearmsBelowLimit() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 50, earlyWarningKmh = 5))
        val vm = SpeedometerViewModel(repo)

        vm.setSimulationMode(true)
        vm.setSimulatedSpeedKmh(47f)
        assertFalse(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.isApproachingLimit)

        // Exceed limit -> overspeed active & alarm ringing
        vm.setSimulatedSpeedKmh(62f)
        assertTrue(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.shouldPlayActiveAlarm)
        assertEquals(1, vm.uiState.value.overspeedCount)
        assertEquals(12, vm.uiState.value.excessDisplaySpeed)

        // Tap "Senyapkan alarm" -> visual overspeed stays, active audible alarm stops
        vm.snoozeAlarm()
        assertTrue(vm.uiState.value.isOverspeeding)
        assertFalse(vm.uiState.value.shouldPlayActiveAlarm)

        // Drop back below limit -> records overspeed event & auto-rearms snooze
        vm.setSimulatedSpeedKmh(38f)
        assertFalse(vm.uiState.value.isOverspeeding)
        assertFalse(vm.uiState.value.isAlarmSnoozed)
        assertEquals(1, vm.uiState.value.overspeedEvents.size)
        assertEquals(62, vm.uiState.value.overspeedEvents.first().peakSpeedKmh)

        // Exceed limit a second time -> alarm automatically rings again
        vm.setSimulatedSpeedKmh(57f)
        assertTrue(vm.uiState.value.shouldPlayActiveAlarm)
        assertEquals(2, vm.uiState.value.overspeedCount)
    }

    @Test
    fun gpsReading_updatesSpeedStatusSamplesAndTripMetrics() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 50))
        val vm = SpeedometerViewModel(repo)

        val first = GpsReading(
            speedMps = 14f, // 50.4 km/j
            accuracyMeters = 4f,
            latitude = -6.200000,
            longitude = 106.816666,
            timestampMs = 1_000L,
        )
        val second = GpsReading(
            speedMps = 18f, // 64.8 km/j
            accuracyMeters = 4f,
            latitude = -6.199100,
            longitude = 106.816666,
            timestampMs = 5_000L,
        )

        vm.onGpsEvent(GpsTrackerEvent.ReadingReceived(first))
        assertEquals(GpsStatus.LOCKED, vm.uiState.value.gpsStatus)
        assertTrue(vm.uiState.value.hasReadableSpeed)

        vm.onGpsEvent(GpsTrackerEvent.ReadingReceived(second))
        assertTrue(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.tripDistanceKm > 0.08)
        assertTrue(vm.uiState.value.speedSamples.isNotEmpty())

        vm.resetTrip()
        assertEquals(0.0, vm.uiState.value.tripDistanceKm, 0.0001)
        assertEquals(0, vm.uiState.value.overspeedCount)
        assertTrue(vm.uiState.value.overspeedEvents.isEmpty())
    }

    @Test
    fun cyclingAlarmOptions_persistsToRepository() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)

        assertEquals(5, vm.uiState.value.earlyWarningKmh)
        vm.cycleEarlyWarningKmh()
        assertEquals(10, vm.uiState.value.earlyWarningKmh)
        assertEquals(10, repo.settings.earlyWarningKmh)

        assertEquals(AlarmSoundMode.FAST_BEEP, vm.uiState.value.alarmSoundMode)
        vm.cycleAlarmSoundMode()
        assertEquals(AlarmSoundMode.LOUD_SIREN, vm.uiState.value.alarmSoundMode)
        assertEquals(AlarmSoundMode.LOUD_SIREN, repo.settings.alarmSoundMode)

        vm.toggleVibration()
        assertFalse(vm.uiState.value.isVibrationEnabled)
        assertFalse(repo.settings.isVibrationEnabled)
    }
}
