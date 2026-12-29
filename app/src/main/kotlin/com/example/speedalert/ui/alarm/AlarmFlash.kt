package com.example.speedalert.ui.alarm

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import com.example.speedalert.ui.speedometer.SpeedometerUiState

/** Start of the active alarm in [SystemClock.elapsedRealtime] time, shared with the sound. */
val LocalAlarmStartMs = staticCompositionLocalOf { 0L }

/** Current flash brightness, 0 to 1. It is 0 when no alarm is active and during the pause. */
@Composable
fun rememberAlarmFlashLevel(uiState: SpeedometerUiState): Float {
    val startMs = LocalAlarmStartMs.current
    val isActive = uiState.shouldPlayActiveAlarm
    val pattern = uiState.alarmPattern
    val pauseSec = uiState.alarmPauseSec
    var level by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive, pattern, pauseSec, startMs) {
        level = 0f
        while (isActive) {
            withFrameMillis {
                level = pattern.flashLevel(SystemClock.elapsedRealtime() - startMs, pauseSec)
            }
        }
    }
    return level
}
