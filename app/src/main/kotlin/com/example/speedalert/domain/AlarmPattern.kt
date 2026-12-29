package com.example.speedalert.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Rhythm of the overspeed alarm. The sound, the vibration and the screen flash use the same
 * start time, so they stay together.
 */
enum class AlarmPattern(val label: String) {
    /** Three short pulses, then a pause. This is less tiring for the driver. */
    TRIPLE("3x, lalu jeda"),

    CONTINUOUS("Terus-menerus"),
    ;

    /**
     * Brightness of the screen flash from 0 (steady red) to 1, [elapsedMs] after the alarm start.
     * [pauseSec] is the pause between two groups of [TRIPLE].
     */
    fun flashLevel(elapsedMs: Long, pauseSec: Int = DEFAULT_PAUSE_SEC): Float {
        val elapsed = elapsedMs.coerceAtLeast(0L)
        return when (this) {
            TRIPLE -> {
                val inCycle = elapsed % tripleCycleMs(pauseSec)
                if (inCycle < BURST_MS && inCycle % PULSE_PERIOD_MS < PULSE_ON_MS) 1f else 0f
            }
            CONTINUOUS -> {
                val inWave = (elapsed % (2 * CONTINUOUS_FADE_MS)).toFloat() / CONTINUOUS_FADE_MS
                val ramp = 1f - abs(inWave - 1f)
                (0.5f - 0.5f * cos(ramp * PI.toFloat()))
            }
        }
    }

    companion object {
        const val PULSE_COUNT = 3
        const val PULSE_ON_MS = 200L

        // 2.5 flashes per second. More than 3 per second can be harmful to some people.
        const val PULSE_PERIOD_MS = 400L
        const val BURST_MS = PULSE_COUNT * PULSE_PERIOD_MS - (PULSE_PERIOD_MS - PULSE_ON_MS)

        const val DEFAULT_PAUSE_SEC = 10
        const val MIN_PAUSE_SEC = 5
        const val MAX_PAUSE_SEC = 60
        const val PAUSE_STEP_SEC = 5

        private const val CONTINUOUS_FADE_MS = 360L
        private const val LATE_START_TOLERANCE_MS = 150L

        /** Time until the next group of three pulses. A group that has just started is not skipped. */
        fun msUntilNextBurst(elapsedMs: Long, pauseSec: Int = DEFAULT_PAUSE_SEC): Long {
            val cycleMs = tripleCycleMs(pauseSec)
            val inCycle = elapsedMs.coerceAtLeast(0L) % cycleMs
            return if (inCycle <= LATE_START_TOLERANCE_MS) 0L else cycleMs - inCycle
        }

        fun tripleCycleMs(pauseSec: Int): Long =
            BURST_MS + pauseSec.coerceIn(MIN_PAUSE_SEC, MAX_PAUSE_SEC) * 1_000L
    }
}
