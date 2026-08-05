package com.unrot.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoredTargetDao {
    @Query("SELECT * FROM monitored_targets WHERE enabled = 1 ORDER BY displayName")
    fun observeAll(): Flow<List<MonitoredTargetEntity>>

    @Query("SELECT * FROM monitored_targets WHERE enabled = 1")
    suspend fun getAll(): List<MonitoredTargetEntity>

    @Query("SELECT * FROM monitored_targets WHERE id = :id")
    suspend fun getById(id: Long): MonitoredTargetEntity?

    @Query("SELECT * FROM monitored_targets WHERE type = 'APP' AND packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): MonitoredTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonitoredTargetEntity): Long

    @Query("DELETE FROM monitored_targets WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AppBucketDao {
    @Query("SELECT * FROM app_buckets ORDER BY name")
    fun observeAll(): Flow<List<AppBucketEntity>>

    @Query("SELECT * FROM app_buckets")
    suspend fun getAll(): List<AppBucketEntity>

    @Query("SELECT * FROM app_buckets WHERE id = :id")
    suspend fun getById(id: Long): AppBucketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppBucketEntity): Long

    @Query("DELETE FROM app_buckets WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DailyUsageStateDao {
    @Query("SELECT * FROM daily_usage_state WHERE targetId = :targetId AND dateKey = :dateKey")
    suspend fun get(targetId: Long, dateKey: String): DailyUsageStateEntity?

    @Query("SELECT * FROM daily_usage_state WHERE dateKey = :dateKey")
    fun observeForDate(dateKey: String): Flow<List<DailyUsageStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyUsageStateEntity)

    @Query("DELETE FROM daily_usage_state WHERE dateKey = :dateKey")
    suspend fun deleteForDate(dateKey: String)

    @Query("SELECT * FROM daily_usage_state WHERE dateKey BETWEEN :start AND :end")
    suspend fun getRange(start: String, end: String): List<DailyUsageStateEntity>
}

@Dao
interface BreathingEventDao {
    @Insert
    suspend fun insert(entity: BreathingEventEntity)

    @Query("SELECT COUNT(*) FROM breathing_events WHERE timestamp >= :since AND completed = 1")
    suspend fun countCompletedSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM breathing_events WHERE timestamp >= :since AND completed = 0")
    suspend fun countAbandonedSince(since: Long): Int
}

@Dao
interface BlockEventDao {
    @Insert
    suspend fun insert(entity: BlockEventEntity)

    @Query("SELECT COUNT(*) FROM block_events WHERE timestamp >= :since")
    suspend fun countSince(since: Long): Int

    @Query(
        """
        SELECT dateKey, SUM(totalSeconds) as totalSeconds, SUM(blockCount) as blockCount FROM (
            SELECT substr(datetime(timestamp / 1000, 'unixepoch', 'localtime'), 1, 10) as dateKey,
                   0 as totalSeconds,
                   1 as blockCount
            FROM block_events
            WHERE timestamp >= :since
        ) GROUP BY dateKey ORDER BY dateKey
        """
    )
    suspend fun dailyBlockCountsSince(since: Long): List<DailyBlockAggregate>
}

data class DailyBlockAggregate(
    val dateKey: String,
    val totalSeconds: Int,
    val blockCount: Int
)

@Dao
interface ScheduleWindowDao {
    @Query("SELECT * FROM schedule_windows WHERE enabled = 1")
    fun observeEnabled(): Flow<List<ScheduleWindowEntity>>

    @Query("SELECT * FROM schedule_windows WHERE enabled = 1")
    suspend fun getEnabled(): List<ScheduleWindowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ScheduleWindowEntity): Long

    @Query("DELETE FROM schedule_windows WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 0")
    fun observe(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 0")
    suspend fun get(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserSettingsEntity)
}
