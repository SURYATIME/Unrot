package com.unrot.domain

import com.unrot.data.db.ScheduleWindowEntity
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveScheduleBlock(
    val schedule: ScheduleWindowEntity,
    val targetIds: Set<Long>,
    val allowBypass: Boolean
)

@Singleton
class ScheduleEngine @Inject constructor() {

    fun activeBlock(
        schedules: List<ScheduleWindowEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ActiveScheduleBlock? {
        val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val minutesOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        for (schedule in schedules) {
            if (!schedule.enabled) continue
            val days = schedule.daysOfWeek.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            if (dayOfWeek !in days) continue
            if (!isWithinWindow(minutesOfDay, schedule.startMinutes, schedule.endMinutes)) continue
            val targetIds = schedule.targetIds.split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toSet()
            return ActiveScheduleBlock(schedule, targetIds, schedule.allowBypass)
        }
        return null
    }

    private fun isWithinWindow(current: Int, start: Int, end: Int): Boolean {
        return if (start <= end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }
}
