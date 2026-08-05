package com.unrot.domain

import com.unrot.data.db.DailyUsageStateEntity
import com.unrot.data.db.MonitoredTargetEntity
import com.unrot.data.repository.SettingsRepository
import com.unrot.data.repository.TargetRepository
import com.unrot.data.repository.UsageRepository
import com.unrot.domain.model.BlockTrigger
import com.unrot.domain.model.TargetType
import com.unrot.util.DateKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class TimerSnapshot(
    val targetId: Long,
    val targetName: String,
    val packageName: String,
    val remainingSeconds: Int,
    val secondsUsed: Int,
    val budgetSeconds: Int,
    val hardMode: Boolean,
    val topUpCount: Int,
    val topUpSeconds: Int
)

@Singleton
class TimerEngine @Inject constructor(
    private val targetRepository: TargetRepository,
    private val usageRepository: UsageRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduleEngine: ScheduleEngine
) {
    private val _snapshot = MutableStateFlow< TimerSnapshot?>(null)
    val snapshot: StateFlow<TimerSnapshot?> = _snapshot.asStateFlow()

    private var activeTargetId: Long? = null
    private var activePackage: String? = null
    private var lastPersistAt: Long = 0
    private var currentSessionSeconds: Int = 0

    suspend fun resolveTarget(packageName: String): MonitoredTargetEntity? {
        val target = targetRepository.getByPackage(packageName)?.takeIf { it.enabled }
        if (target != null) return target

        val buckets = targetRepository.getBuckets()
        for (bucket in buckets) {
            val packages = bucket.packageNames.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (packageName in packages) {
                val bucketTarget = targetRepository.getTargets().find {
                    it.type == TargetType.BUCKET.name &&
                        it.bucketId == bucket.id &&
                        it.enabled
                }
                if (bucketTarget != null) return bucketTarget
            }
        }
        return null
    }

    suspend fun onForegroundChanged(packageName: String?) {
        if (packageName == activePackage) return
        persistActiveUsage()
        
        if (packageName == null) return

        activePackage = packageName
        val target = resolveTarget(packageName)
        activeTargetId = target?.id
        currentSessionSeconds = 0
        refreshSnapshot(target, packageName)
    }

    suspend fun tick(packageName: String?, seconds: Int = 1) {
        val targetId = activeTargetId ?: return
        if (packageName != activePackage) return

        currentSessionSeconds += seconds
        
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val target = targetRepository.getById(targetId) ?: return
        val state = usageRepository.getOrCreateState(targetId, dateKey)
        
        val budgetSeconds = target.dailyBudgetMinutes * 60
        val allowedSeconds = budgetSeconds + state.secondsToppedUp
        val effectiveUsed = (state.secondsUsed + currentSessionSeconds).coerceAtMost(allowedSeconds)
        
        val remaining = (allowedSeconds - effectiveUsed).coerceAtLeast(0)
        _snapshot.value = buildSnapshot(target, packageName ?: "", state.copy(secondsUsed = effectiveUsed), remaining)

        val now = System.currentTimeMillis()
        if (now - lastPersistAt > 5000) {
            lastPersistAt = now
            val updated = state.copy(secondsUsed = effectiveUsed)
            usageRepository.saveState(updated)
            currentSessionSeconds = 0
        }
    }

    suspend fun refreshSnapshot(
        target: MonitoredTargetEntity?,
        packageName: String
    ) {
        if (target == null) {
            _snapshot.value = null
            return
        }
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val state = usageRepository.getOrCreateState(target.id, dateKey)
        val effectiveUsed = state.secondsUsed + currentSessionSeconds
        val budgetSeconds = target.dailyBudgetMinutes * 60
        val remaining = (budgetSeconds + state.secondsToppedUp - effectiveUsed).coerceAtLeast(0)
        _snapshot.value = buildSnapshot(target, packageName, state.copy(secondsUsed = effectiveUsed), remaining)
    }

    suspend fun shouldBlock(targetId: Long, hardMode: Boolean) :Pair<Boolean, BlockTrigger?> {
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val state = usageRepository.getOrCreateState(targetId, dateKey)
        val target = targetRepository.getById(targetId) ?: return false to null
        
        val effectiveUsed = state.secondsUsed + currentSessionSeconds
        val budgetSeconds = target.dailyBudgetMinutes * 60
        val remaining = budgetSeconds + state.secondsToppedUp - effectiveUsed

        val schedules = targetRepository.getSchedules()
        val activeSchedule = scheduleEngine.activeBlock(schedules)
        if (activeSchedule != null && targetId in activeSchedule.targetIds) {
            if (!activeSchedule.allowBypass) {
                return true to BlockTrigger.SCHEDULE
            }
        }

        if (hardMode || target.hardMode) return ( remaining <= 0) to BlockTrigger.TIMER
        return (remaining <= 0) to BlockTrigger.TIMER
    }

    suspend fun applyTopUp(targetId: Long, minutes: Int) {
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val state = usageRepository.getOrCreateState(targetId, dateKey)
        val updated = state.copy(
            secondsToppedUp = state.secondsToppedUp + minutes * 60,
            topUpCount = state.topUpCount + 1,
            escalationTier = state.topUpCount + 1
        )
        usageRepository.saveState(updated)
        val target = targetRepository.getById(targetId)
        if (target != null && activePackage != null) {
            refreshSnapshot(target, activePackage!!)
        }
    }

    suspend fun persistActiveUsage() {
        val tid = activeTargetId
        if (tid != null && currentSessionSeconds > 0) {
            val settings = settingsRepository.getSettings()
            val dateKey = DateKeys.today(settings.dailyResetHour)
            val state = usageRepository.getOrCreateState(tid, dateKey)
            usageRepository.saveState(state.copy(secondsUsed = state.secondsUsed + currentSessionSeconds))
        }
        activeTargetId = null
        activePackage = null
        currentSessionSeconds = 0
        _snapshot.value = null
    }

    private fun buildSnapshot(
        target: MonitoredTargetEntity,
        packageName: String,
        state: DailyUsageStateEntity,
        remaining: Int
    ): TimerSnapshot {
        return TimerSnapshot(
            targetId = target.id,
            targetName = target.displayName,
            packageName = packageName,
            remainingSeconds = remaining,
            secondsUsed = state.secondsUsed,
            budgetSeconds = target.dailyBudgetMinutes * 60,
            hardMode = target.hardMode,
            topUpCount = state.topUpCount,
            topUpSeconds = state.secondsToppedUp
        )
    }
}
