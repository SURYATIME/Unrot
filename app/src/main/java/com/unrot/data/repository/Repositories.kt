package com.unrot.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import com.unrot.data.db.AppBucketEntity
import com.unrot.data.db.BlockEventEntity
import com.unrot.data.db.BreathingEventEntity
import com.unrot.data.db.DailyUsageStateEntity
import com.unrot.data.db.MonitoredTargetEntity
import com.unrot.data.db.ScheduleWindowEntity
import com.unrot.data.db.UserSettingsEntity
import com.unrot.data.db.UnrotDatabase
import com.unrot.domain.model.AnalyticsDayPoint
import com.unrot.domain.model.AnalyticsSummary
import com.unrot.domain.model.DailyTargetSummary
import com.unrot.domain.model.InstalledAppInfo
import com.unrot.domain.model.TargetType
import com.unrot.util.DateKeys
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TargetRepository @Inject constructor(
    private val database: UnrotDatabase,
    @ApplicationContext private val context: Context
) {
    fun observeTargets(): Flow<List<MonitoredTargetEntity>> =
        database.monitoredTargetDao().observeAll()

    suspend fun getTargets(): List<MonitoredTargetEntity> =
        database.monitoredTargetDao().getAll()

    suspend fun getById(id: Long): MonitoredTargetEntity? =
        database.monitoredTargetDao().getById(id)

    suspend fun getByPackage(packageName: String): MonitoredTargetEntity? =
        database.monitoredTargetDao().getByPackage(packageName)

    suspend fun upsertTarget(entity: MonitoredTargetEntity): Long =
        database.monitoredTargetDao().upsert(entity)

    suspend fun deleteTarget(id: Long) =
        database.monitoredTargetDao().delete(id)

    fun observeBuckets(): Flow<List<AppBucketEntity>> =
        database.appBucketDao().observeAll()

    suspend fun getBuckets(): List<AppBucketEntity> =
        database.appBucketDao().getAll()

    suspend fun upsertBucket(entity: AppBucketEntity): Long =
        database.appBucketDao().upsert(entity)

    suspend fun deleteBucket(id: Long) =
        database.appBucketDao().delete(id)

    fun observeSchedules(): Flow<List<ScheduleWindowEntity>> =
        database.scheduleWindowDao().observeEnabled()

    suspend fun getSchedules(): List<ScheduleWindowEntity> =
        database.scheduleWindowDao().getEnabled()

    suspend fun upsertSchedule(entity: ScheduleWindowEntity): Long =
        database.scheduleWindowDao().upsert(entity)

    suspend fun deleteSchedule(id: Long) =
        database.scheduleWindowDao().delete(id)

    fun getInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { resolveInfo ->
                val appInfo = resolveInfo.activityInfo.applicationInfo
                if (appInfo.packageName == context.packageName) return@mapNotNull null
                InstalledAppInfo(
                    packageName = appInfo.packageName,
                    label = pm.getApplicationLabel(appInfo).toString()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getAppLabel(packageName: String): String {
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    suspend fun addAppTarget(packageName: String, budgetMinutes: Int, hardMode: Boolean = false) {
        val label = getAppLabel(packageName)
        upsertTarget(
            MonitoredTargetEntity(
                type = TargetType.APP.name,
                packageName = packageName,
                displayName = label,
                dailyBudgetMinutes = budgetMinutes.coerceIn(1, 999),
                hardMode = hardMode
            )
        )
    }

    suspend fun createBucket(name: String, packageNames: List<String>, budgetMinutes: Int, hardMode: Boolean = false) {
        val bucketId = upsertBucket(
            AppBucketEntity(
                name = name,
                packageNames = packageNames.joinToString(",")
            )
        )
        upsertTarget(
            MonitoredTargetEntity(
                type = TargetType.BUCKET.name,
                bucketId = bucketId,
                displayName = name,
                dailyBudgetMinutes = budgetMinutes.coerceIn(1, 999),
                hardMode = hardMode
            )
        )
    }
}

@Singleton
class UsageRepository @Inject constructor(
    private val database: UnrotDatabase
) {
    suspend fun getOrCreateState(targetId: Long, dateKey: String): DailyUsageStateEntity {
        return database.dailyUsageStateDao().get(targetId, dateKey)
            ?: DailyUsageStateEntity(targetId = targetId, dateKey = dateKey).also {
                database.dailyUsageStateDao().upsert(it)
            }
    }

    suspend fun saveState(state: DailyUsageStateEntity) {
        database.dailyUsageStateDao().upsert(state)
    }

    fun observeTodayUsage(dateKey: String): Flow<List<DailyUsageStateEntity>> =
        database.dailyUsageStateDao().observeForDate(dateKey)

    suspend fun resetDay(dateKey: String) {
        database.dailyUsageStateDao().deleteForDate(dateKey)
    }

    suspend fun recordBlock(targetId: Long, trigger: String) {
        database.blockEventDao().insert(
            BlockEventEntity(
                targetId = targetId,
                timestamp = System.currentTimeMillis(),
                triggerReason = trigger
            )
        )
    }

    suspend fun recordBreathing(
        targetId: Long,
        durationRequired: Int,
        completed: Boolean,
        topUpMinutes: Int
    ) {
        database.breathingEventDao().insert(
            BreathingEventEntity(
                targetId = targetId,
                timestamp = System.currentTimeMillis(),
                durationRequiredSeconds = durationRequired,
                completed = completed,
                topUpGrantedMinutes = if (completed) topUpMinutes else 0
            )
        )
    }
}

@Singleton
class SettingsRepository @Inject constructor(
    private val database: UnrotDatabase
) {
    fun observeSettings(): Flow<UserSettingsEntity> =
        database.userSettingsDao().observe().map { it ?: UserSettingsEntity() }

    suspend fun getSettings(): UserSettingsEntity =
        database.userSettingsDao().get() ?: UserSettingsEntity().also {
            database.userSettingsDao().upsert(it)
        }

    suspend fun saveSettings(settings: UserSettingsEntity) {
        database.userSettingsDao().upsert(settings)
    }

    suspend fun markOnboardingComplete() {
        val current = getSettings()
        saveSettings(current.copy(onboardingComplete = true))
    }
}

@Singleton
class AnalyticsRepository @Inject constructor(
    private val database: UnrotDatabase,
    private val targetRepository: TargetRepository,
    private val settingsRepository: SettingsRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTodaySummaries(): Flow<List<DailyTargetSummary>> {
        return settingsRepository.observeSettings().flatMapLatest { settings ->
            val dateKey = DateKeys.today(settings.dailyResetHour)
            combine(
                targetRepository.observeTargets(),
                database.dailyUsageStateDao().observeForDate(dateKey)
            ) { targets, states ->
                val statesMap = states.associateBy { it.targetId }
                targets.map { target ->
                    val state = statesMap[target.id] ?: DailyUsageStateEntity(target.id, dateKey)
                    DailyTargetSummary(
                        targetId = target.id,
                        name = target.displayName,
                        secondsUsed = state.secondsUsed,
                        budgetSeconds = target.dailyBudgetMinutes * 60,
                        topUpCount = state.topUpCount,
                        topUpSeconds = state.secondsToppedUp,
                        hardMode = target.hardMode
                    )
                }
            }
        }
    }

    suspend fun getTodaySummaries(): List<DailyTargetSummary> {
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val targets = targetRepository.getTargets()
        val states = database.dailyUsageStateDao().getRange(dateKey, dateKey)
            .associateBy { it.targetId }
        return targets.map { target ->
            val state = states[target.id] ?: DailyUsageStateEntity(target.id, dateKey)
            DailyTargetSummary(
                targetId = target.id,
                name = target.displayName,
                secondsUsed = state.secondsUsed,
                budgetSeconds = target.dailyBudgetMinutes * 60,
                topUpCount = state.topUpCount,
                topUpSeconds = state.secondsToppedUp,
                hardMode = target.hardMode
            )
        }
    }

    suspend fun getAnalytics(days: Int): AnalyticsSummary {
        val settings = settingsRepository.getSettings()
        val end = DateKeys.today(settings.dailyResetHour)
        val start = DateKeys.daysAgo(days - 1, settings.dailyResetHour)
        val usageRows = database.dailyUsageStateDao().getRange(start, end)
        val grouped = usageRows.groupBy { it.dateKey }
        
        val dayPoints = (0 until days).map { offset ->
            val dateKey = DateKeys.daysAgo(days - 1 - offset, settings.dailyResetHour)
            val rows = grouped[dateKey] ?: emptyList()
            AnalyticsDayPoint(
                dateKey = dateKey,
                secondsUsed = rows.sumOf { it.secondsUsed },
                blockCount = 0
            )
        }

        val since = DateKeys.startOfDayMillis(start)
        val blocksToday = database.blockEventDao().countSince(
            DateKeys.startOfDayMillis(end)
        )
        val breathingCompleted = database.breathingEventDao().countCompletedSince(since)
        val breathingAbandoned = database.breathingEventDao().countAbandonedSince(since)
        val streak = computeStreak(settings.dailyResetHour)
        return AnalyticsSummary(
            days = dayPoints,
            streakDays = streak,
            blocksToday = blocksToday,
            breathingCompleted = breathingCompleted,
            breathingAbandoned = breathingAbandoned
        )
    }

    private suspend fun computeStreak(resetHour: Int): Int {
        val targets = targetRepository.getTargets()
        if (targets.isEmpty()) return 0
        var streak = 0
        var dayOffset = 0
        while (dayOffset < 365) {
            val dateKey = DateKeys.daysAgo(dayOffset, resetHour)
            val states = database.dailyUsageStateDao().getRange(dateKey, dateKey)
                .associateBy { it.targetId }
            val underBudget = targets.all { target ->
                val state = states[target.id] ?: return@all true
                state.secondsUsed <= target.dailyBudgetMinutes * 60 + state.secondsToppedUp
            }
            if (!underBudget) break
            streak++
            dayOffset++
        }
        return streak
    }
}

@Singleton
class PermissionRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(context)

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBatteryOptimizationIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val expectedService = "${context.packageName}/com.unrot.service.NoScrollAccessibilityService"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedService, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun usageAccessIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun overlayIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )

    fun batteryIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    fun accessibilityIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}
