package com.example.speedalert.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPatternTest {
    @Test
    fun tripleFlashesThreeTimesThenPauses() {
        val cycleMs = AlarmPattern.tripleCycleMs(15)
        assertEquals(16_000L, cycleMs)
        val levels = (0L until cycleMs).map { AlarmPattern.TRIPLE.flashLevel(it, 15) }
        val starts = levels.indices.count { levels[it] == 1f && (it == 0 || levels[it - 1] == 0f) }
        assertEquals(3, starts)
        assertTrue(levels.drop(AlarmPattern.BURST_MS.toInt()).all { it == 0f })
        assertEquals(1f, AlarmPattern.TRIPLE.flashLevel(cycleMs, 15), 0f)
    }

    @Test
    fun burstsStayOnTheSameSchedule() {
        assertEquals(0L, AlarmPattern.msUntilNextBurst(0L))
        assertEquals(0L, AlarmPattern.msUntilNextBurst(40L))
        assertEquals(9_980L, AlarmPattern.msUntilNextBurst(AlarmPattern.BURST_MS + 20L))
        assertEquals(0L, AlarmPattern.msUntilNextBurst(AlarmPattern.tripleCycleMs(30) * 5, 30))
    }

    @Test
    fun continuousFlashNeverPauses() {
        val level = { ms: Long -> AlarmPattern.CONTINUOUS.flashLevel(ms) }
        assertEquals(0f, level(0L), 0.001f)
        assertEquals(1f, level(360L), 0.001f)
        assertEquals(0f, level(720L), 0.001f)
        assertEquals(1f, level(10_440L), 0.001f)
    }
}
