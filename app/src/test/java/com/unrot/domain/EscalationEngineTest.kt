package com.unrot.domain

import com.unrot.data.db.DailyUsageStateEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class EscalationEngineTest {

    private val engine = EscalationEngine()

    @Test
    fun breathingSeconds_escalatesAndCaps() {
        assertEquals(5, engine.breathingSeconds(1))
        assertEquals(10, engine.breathingSeconds(2))
        assertEquals(20, engine.breathingSeconds(3))
        assertEquals(30, engine.breathingSeconds(4))
        assertEquals(30, engine.breathingSeconds(10))
    }

    @Test
    fun topUpMinutes_decreasesWithTier() {
        assertEquals(5, engine.topUpMinutes(1, defaultTopUp = 5))
        assertEquals(4, engine.topUpMinutes(2, defaultTopUp = 5))
        assertEquals(3, engine.topUpMinutes(3, defaultTopUp = 5))
        assertEquals(2, engine.topUpMinutes(4, defaultTopUp = 5))
    }

    @Test
    fun grantTopUp_incrementsCount() {
        val state = DailyUsageStateEntity(targetId = 1, dateKey = "2026-07-01", topUpCount = 2)
        val result = engine.grantTopUp(state, defaultTopUp = 5)
        assertEquals(3, result.newTopUpCount)
        assertEquals(20, result.breathingSeconds)
        assertEquals(3, result.topUpMinutes)
    }
}
