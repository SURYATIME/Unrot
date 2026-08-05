package com.unrot.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        MonitoredTargetEntity::class,
        AppBucketEntity::class,
        DailyUsageStateEntity::class,
        BreathingEventEntity::class,
        BlockEventEntity::class,
        ScheduleWindowEntity::class,
        UserSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UnrotDatabase : RoomDatabase() {
    abstract fun monitoredTargetDao(): MonitoredTargetDao
    abstract fun appBucketDao(): AppBucketDao
    abstract fun dailyUsageStateDao(): DailyUsageStateDao
    abstract fun breathingEventDao(): BreathingEventDao
    abstract fun blockEventDao(): BlockEventDao
    abstract fun scheduleWindowDao(): ScheduleWindowDao
    abstract fun userSettingsDao(): UserSettingsDao
}
