package com.unrot.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateKeys {
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun today(resetHour: Int = 0, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val now = LocalDateTime.now(zoneId)
        val effectiveDate = if (now.hour < resetHour) {
            LocalDate.now(zoneId).minusDays(1)
        } else {
            LocalDate.now(zoneId)
        }
        return effectiveDate.format(formatter)
    }

    fun daysAgo(days: Int, resetHour: Int = 0, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val today = LocalDate.parse(today(resetHour, zoneId), formatter)
        return today.minusDays(days.toLong()).format(formatter)
    }

    fun startOfDayMillis(dateKey: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val date = LocalDate.parse(dateKey, formatter)
        return date.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun formatDuration(seconds: Int): String {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%d:%02d".format(mins, secs)
        }
    }

    fun formatMinutes(seconds: Int): String {
        val mins = (seconds + 59) / 60
        return "${mins}m"
    }

    fun millisToDateKey(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate().format(formatter)
    }
}
