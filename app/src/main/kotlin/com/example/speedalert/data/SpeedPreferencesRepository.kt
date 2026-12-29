package com.example.speedalert.data

import android.content.Context
import android.content.SharedPreferences
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.domain.UiDesignStyle

data class SpeedSettings(
    val uiDesignStyle: UiDesignStyle = UiDesignStyle.CLAUDE_RAMBU,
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
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
) {
    val isSoundEnabled: Boolean
        get() = alarmSoundMode != AlarmSoundMode.OFF
}

interface SpeedPreferencesRepository {
    fun loadSettings(): SpeedSettings
    fun saveUiDesignStyle(style: UiDesignStyle)
    fun saveSpeedLimitKmh(limitKmh: Int)
    fun saveLimitEnabled(enabled: Boolean)
    fun saveEarlyWarningKmh(earlyWarningKmh: Int)
    fun saveSpeedBufferKmh(bufferKmh: Int)
    fun saveGpsValidationDelaySec(delaySec: Int)
    fun saveAlarmSoundMode(mode: AlarmSoundMode)
    fun saveAlarmPattern(pattern: AlarmPattern)
    fun saveAlarmPauseSec(pauseSec: Int)
    fun saveSoundEnabled(enabled: Boolean)
    fun saveVibrationEnabled(enabled: Boolean)
    fun saveTtsEnabled(enabled: Boolean)
    fun saveSpeedUnit(unit: SpeedUnit)
}

class SharedPrefsSpeedRepository(context: Context) : SpeedPreferencesRepository {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSettings(): SpeedSettings {
        val styleName = prefs.getString(KEY_UI_DESIGN_STYLE, UiDesignStyle.CLAUDE_RAMBU.name)
        val style = UiDesignStyle.entries.firstOrNull { it.name == styleName } ?: UiDesignStyle.CLAUDE_RAMBU

        val unitName = prefs.getString(KEY_SPEED_UNIT, SpeedUnit.KMH.name)
        val unit = SpeedUnit.entries.firstOrNull { it.name == unitName } ?: SpeedUnit.KMH

        val savedModeName = prefs.getString(KEY_ALARM_SOUND_MODE, null)
        val soundMode = if (savedModeName != null) {
            AlarmSoundMode.entries.firstOrNull { it.name == savedModeName } ?: AlarmSoundMode.LOUD_SIREN
        } else {
            val legacySound = prefs.getBoolean(KEY_SOUND_ENABLED, true)
            if (legacySound) AlarmSoundMode.LOUD_SIREN else AlarmSoundMode.OFF
        }

        val patternName = prefs.getString(KEY_ALARM_PATTERN, null)
        val pattern = AlarmPattern.entries.firstOrNull { it.name == patternName } ?: AlarmPattern.TRIPLE

        return SpeedSettings(
            uiDesignStyle = style,
            speedLimitKmh = prefs.getInt(KEY_SPEED_LIMIT_KMH, DEFAULT_SPEED_LIMIT_KMH)
                .coerceIn(MIN_SPEED_LIMIT_KMH, MAX_SPEED_LIMIT_KMH),
            isLimitEnabled = prefs.getBoolean(KEY_LIMIT_ENABLED, true),
            earlyWarningKmh = prefs.getInt(KEY_EARLY_WARNING_KMH, DEFAULT_EARLY_WARNING_KMH)
                .coerceIn(0, 20),
            speedBufferKmh = prefs.getInt(KEY_SPEED_BUFFER_KMH, 0).coerceIn(0, 10),
            gpsValidationDelaySec = prefs.getInt(KEY_GPS_VALIDATION_DELAY_SEC, 0).coerceIn(0, 5),
            alarmSoundMode = soundMode,
            alarmPattern = pattern,
            alarmPauseSec = prefs.getInt(KEY_ALARM_PAUSE_SEC, AlarmPattern.DEFAULT_PAUSE_SEC)
                .coerceIn(AlarmPattern.MIN_PAUSE_SEC, AlarmPattern.MAX_PAUSE_SEC),
            isVibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            isTtsEnabled = prefs.getBoolean(KEY_TTS_ENABLED, false),
            speedUnit = unit,
        )
    }

    override fun saveUiDesignStyle(style: UiDesignStyle) {
        prefs.edit().putString(KEY_UI_DESIGN_STYLE, style.name).apply()
    }

    override fun saveSpeedLimitKmh(limitKmh: Int) {
        prefs.edit()
            .putInt(KEY_SPEED_LIMIT_KMH, limitKmh.coerceIn(MIN_SPEED_LIMIT_KMH, MAX_SPEED_LIMIT_KMH))
            .apply()
    }

    override fun saveLimitEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIMIT_ENABLED, enabled).apply()
    }

    override fun saveEarlyWarningKmh(earlyWarningKmh: Int) {
        prefs.edit().putInt(KEY_EARLY_WARNING_KMH, earlyWarningKmh.coerceIn(0, 20)).apply()
    }

    override fun saveSpeedBufferKmh(bufferKmh: Int) {
        prefs.edit().putInt(KEY_SPEED_BUFFER_KMH, bufferKmh.coerceIn(0, 10)).apply()
    }

    override fun saveGpsValidationDelaySec(delaySec: Int) {
        prefs.edit().putInt(KEY_GPS_VALIDATION_DELAY_SEC, delaySec.coerceIn(0, 5)).apply()
    }

    override fun saveAlarmSoundMode(mode: AlarmSoundMode) {
        prefs.edit()
            .putString(KEY_ALARM_SOUND_MODE, mode.name)
            .putBoolean(KEY_SOUND_ENABLED, mode != AlarmSoundMode.OFF)
            .apply()
    }

    override fun saveAlarmPattern(pattern: AlarmPattern) {
        prefs.edit().putString(KEY_ALARM_PATTERN, pattern.name).apply()
    }

    override fun saveAlarmPauseSec(pauseSec: Int) {
        prefs.edit().putInt(KEY_ALARM_PAUSE_SEC, pauseSec).apply()
    }

    override fun saveSoundEnabled(enabled: Boolean) {
        saveAlarmSoundMode(if (enabled) AlarmSoundMode.LOUD_SIREN else AlarmSoundMode.OFF)
    }

    override fun saveVibrationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()
    }

    override fun saveTtsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()
    }

    override fun saveSpeedUnit(unit: SpeedUnit) {
        prefs.edit().putString(KEY_SPEED_UNIT, unit.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "speed_alert_prefs"
        private const val KEY_UI_DESIGN_STYLE = "ui_design_style_v3"
        private const val KEY_SPEED_LIMIT_KMH = "speed_limit_kmh"
        private const val KEY_LIMIT_ENABLED = "limit_enabled"
        private const val KEY_EARLY_WARNING_KMH = "early_warning_kmh"
        private const val KEY_SPEED_BUFFER_KMH = "speed_buffer_kmh"
        private const val KEY_GPS_VALIDATION_DELAY_SEC = "gps_validation_delay_sec"
        private const val KEY_ALARM_SOUND_MODE = "alarm_sound_mode"
        private const val KEY_ALARM_PATTERN = "alarm_pattern"
        private const val KEY_ALARM_PAUSE_SEC = "alarm_pause_sec"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_TTS_ENABLED = "tts_enabled"
        private const val KEY_SPEED_UNIT = "speed_unit"

        const val DEFAULT_SPEED_LIMIT_KMH = 80
        const val DEFAULT_EARLY_WARNING_KMH = 5
        const val MIN_SPEED_LIMIT_KMH = 10
        const val MAX_SPEED_LIMIT_KMH = 180
    }
}
