package com.example.speedalert.ui.speedometer

import com.example.speedalert.data.GpsTrackerEvent
import com.example.speedalert.data.SpeedPreferencesRepository
import com.example.speedalert.data.SpeedSettings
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

    override fun saveSoundEnabled(enabled: Boolean) {
        settings = settings.copy(isSoundEnabled = enabled)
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
    fun speedLimitChange_persistsAndTriggersOverspeedInSimulationMode() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 60))
        val vm = SpeedometerViewModel(repo)

        vm.setSimulationMode(true)
        vm.setSimulatedSpeedKmh(55f)
        assertFalse(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.isApproachingLimit)
        assertEquals(0, vm.uiState.value.overspeedCount)

        vm.setSimulatedSpeedKmh(65f)
        assertTrue(vm.uiState.value.isOverspeeding)
        assertEquals(1, vm.uiState.value.overspeedCount)
        assertEquals(5, vm.uiState.value.excessDisplaySpeed)

        // Raising speed limit above current speed immediately clears overspeed
        vm.setSpeedLimitKmh(80)
        assertEquals(80, repo.settings.speedLimitKmh)
        assertFalse(vm.uiState.value.isOverspeeding)
    }

    @Test
    fun gpsReading_updatesSpeedStatusAndTripMetrics() {
        val repo = FakeSpeedPreferencesRepository(SpeedSettings(speedLimitKmh = 60))
        val vm = SpeedometerViewModel(repo)

        val first = GpsReading(
            speedMps = 20f, // 72 km/h
            accuracyMeters = 4f,
            latitude = -6.200000,
            longitude = 106.816666,
            timestampMs = 1_000L,
        )
        val second = GpsReading(
            speedMps = 25f, // 90 km/h
            accuracyMeters = 4f,
            latitude = -6.199100, // ~100m away
            longitude = 106.816666,
            timestampMs = 5_000L,
        )

        vm.onGpsEvent(GpsTrackerEvent.ReadingReceived(first))
        assertEquals(GpsStatus.LOCKED, vm.uiState.value.gpsStatus)
        assertTrue(vm.uiState.value.currentSpeedKmh > 40f)

        vm.onGpsEvent(GpsTrackerEvent.ReadingReceived(second))
        assertTrue(vm.uiState.value.isOverspeeding)
        assertTrue(vm.uiState.value.tripDistanceKm > 0.08)
        assertTrue(vm.uiState.value.maxSpeedKmh >= vm.uiState.value.currentSpeedKmh)

        vm.resetTrip()
        assertEquals(0.0, vm.uiState.value.tripDistanceKm, 0.0001)
        assertEquals(0, vm.uiState.value.overspeedCount)
    }

    @Test
    fun togglingUnitSoundAndVibration_persistsToRepository() {
        val repo = FakeSpeedPreferencesRepository()
        val vm = SpeedometerViewModel(repo)

        vm.toggleSound()
        assertFalse(vm.uiState.value.isSoundEnabled)
        assertFalse(repo.settings.isSoundEnabled)

        vm.toggleVibration()
        assertFalse(vm.uiState.value.isVibrationEnabled)
        assertFalse(repo.settings.isVibrationEnabled)

        vm.toggleSpeedUnit()
        assertEquals(SpeedUnit.MPH, vm.uiState.value.speedUnit)
        assertEquals(SpeedUnit.MPH, repo.settings.speedUnit)
    }
}
