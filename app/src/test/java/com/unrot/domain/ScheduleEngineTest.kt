package com.unrot.domain

import com.unrot.data.db.ScheduleWindowEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ScheduleEngineTest {

    private val engine = ScheduleEngine()

    @Test
    fun activeBlock_matchesWeekdayWindow() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = ScheduleWindowEntity(
            id = 1,
            name = "Work",
            daysOfWeek = Calendar.MONDAY.toString(),
            startMinutes = 9 * 60,
            endMinutes = 17 * 60,
            targetIds = "1,2",
            allowBypass = false
        )
        val active = engine.activeBlock(listOf(schedule), calendar.timeInMillis)
        assertNotNull(active)
        assertEquals(setOf(1L, 2L), active!!.targetIds)
    }

    @Test
    fun activeBlock_outsideWindowReturnsNull() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = ScheduleWindowEntity(
            id = 1,
            name = "Work",
            daysOfWeek = Calendar.MONDAY.toString(),
            startMinutes = 9 * 60,
            endMinutes = 17 * 60,
            targetIds = "1",
            allowBypass = false
        )
        assertNull(engine.activeBlock(listOf(schedule), calendar.timeInMillis))
    }
}
