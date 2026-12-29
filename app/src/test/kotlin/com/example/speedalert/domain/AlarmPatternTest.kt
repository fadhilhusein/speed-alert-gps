package com.example.speedalert.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPatternTest {
    @Test
    fun tripleFlashesThreeTimesThenPauses() {
        val levels = (0L until AlarmPattern.TRIPLE_CYCLE_MS).map { AlarmPattern.TRIPLE.flashLevel(it) }
        val starts = levels.indices.count { levels[it] == 1f && (it == 0 || levels[it - 1] == 0f) }
        assertEquals(3, starts)
        assertTrue(levels.drop(AlarmPattern.BURST_MS.toInt()).all { it == 0f })
        assertEquals(1f, AlarmPattern.TRIPLE.flashLevel(AlarmPattern.TRIPLE_CYCLE_MS), 0f)
    }

    @Test
    fun burstsStayOnTheSameSchedule() {
        assertEquals(0L, AlarmPattern.msUntilNextBurst(0L))
        assertEquals(0L, AlarmPattern.msUntilNextBurst(40L))
        assertEquals(AlarmPattern.PAUSE_MS - 20L, AlarmPattern.msUntilNextBurst(AlarmPattern.BURST_MS + 20L))
        assertEquals(0L, AlarmPattern.msUntilNextBurst(AlarmPattern.TRIPLE_CYCLE_MS * 5))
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
