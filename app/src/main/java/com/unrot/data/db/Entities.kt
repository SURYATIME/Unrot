package com.unrot.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monitored_targets")
data class MonitoredTargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val packageName: String? = null,
    val bucketId: Long? = null,
    val displayName: String,
    val dailyBudgetMinutes: Int,
    val hardMode: Boolean = false,
    val enabled: Boolean = true
)

@Entity(tableName = "app_buckets")
data class AppBucketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val packageNames: String
)

@Entity(
    tableName = "daily_usage_state",
    primaryKeys = ["targetId", "dateKey"]
)
data class DailyUsageStateEntity(
    val targetId: Long,
    val dateKey: String,
    val secondsUsed: Int = 0,
    val secondsToppedUp: Int = 0,
    val topUpCount: Int = 0,
    val escalationTier: Int = 0
)

@Entity(tableName = "breathing_events")
data class BreathingEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetId: Long,
    val timestamp: Long,
    val durationRequiredSeconds: Int,
    val completed: Boolean,
    val topUpGrantedMinutes: Int
)

@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetId: Long,
    val timestamp: Long,
    val triggerReason: String
)

@Entity(tableName = "schedule_windows")
data class ScheduleWindowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val daysOfWeek: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val targetIds: String,
    val allowBypass: Boolean = false,
    val enabled: Boolean = true
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 0,
    val dailyResetHour: Int = 0,
    val defaultTopUpMinutes: Int = 5,
    val notificationsEnabled: Boolean = true,
    val onboardingComplete: Boolean = false,
    val noScrollInstagram: Boolean = false,
    val noScrollYoutube: Boolean = false
)
