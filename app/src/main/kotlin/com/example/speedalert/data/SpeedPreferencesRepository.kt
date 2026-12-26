package com.example.speedalert.data

import android.content.Context
import android.content.SharedPreferences
import com.example.speedalert.domain.SpeedUnit

data class SpeedSettings(
    val speedLimitKmh: Int = 80,
    val isLimitEnabled: Boolean = true,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
)

interface SpeedPreferencesRepository {
    fun loadSettings(): SpeedSettings
    fun saveSpeedLimitKmh(limitKmh: Int)
    fun saveLimitEnabled(enabled: Boolean)
    fun saveSoundEnabled(enabled: Boolean)
    fun saveVibrationEnabled(enabled: Boolean)
    fun saveSpeedUnit(unit: SpeedUnit)
}

class SharedPrefsSpeedRepository(context: Context) : SpeedPreferencesRepository {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSettings(): SpeedSettings {
        val unitName = prefs.getString(KEY_SPEED_UNIT, SpeedUnit.KMH.name)
        val unit = SpeedUnit.entries.firstOrNull { it.name == unitName } ?: SpeedUnit.KMH
        return SpeedSettings(
            speedLimitKmh = prefs.getInt(KEY_SPEED_LIMIT_KMH, DEFAULT_SPEED_LIMIT_KMH)
                .coerceIn(MIN_SPEED_LIMIT_KMH, MAX_SPEED_LIMIT_KMH),
            isLimitEnabled = prefs.getBoolean(KEY_LIMIT_ENABLED, true),
            isSoundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            isVibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            speedUnit = unit,
        )
    }

    override fun saveSpeedLimitKmh(limitKmh: Int) {
        prefs.edit()
            .putInt(KEY_SPEED_LIMIT_KMH, limitKmh.coerceIn(MIN_SPEED_LIMIT_KMH, MAX_SPEED_LIMIT_KMH))
            .apply()
    }

    override fun saveLimitEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIMIT_ENABLED, enabled).apply()
    }

    override fun saveSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    override fun saveVibrationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()
    }

    override fun saveSpeedUnit(unit: SpeedUnit) {
        prefs.edit().putString(KEY_SPEED_UNIT, unit.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "speed_alert_prefs"
        private const val KEY_SPEED_LIMIT_KMH = "speed_limit_kmh"
        private const val KEY_LIMIT_ENABLED = "limit_enabled"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_SPEED_UNIT = "speed_unit"

        const val DEFAULT_SPEED_LIMIT_KMH = 80
        const val MIN_SPEED_LIMIT_KMH = 10
        const val MAX_SPEED_LIMIT_KMH = 200
    }
}
