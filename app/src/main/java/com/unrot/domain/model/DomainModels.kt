package com.unrot.domain.model

enum class TargetType {
    APP,
    BUCKET
}

enum class BlockTrigger {
    TIMER,
    SCHEDULE
}

data class ForegroundSession(
    val packageName: String,
    val targetId: Long?,
    val targetName: String?,
    val remainingSeconds: Int,
    val isBlocked: Boolean
)

data class TopUpResult(
    val breathingSeconds: Int,
    val topUpMinutes: Int,
    val newTopUpCount: Int
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class DailyTargetSummary(
    val targetId: Long,
    val name: String,
    val secondsUsed: Int,
    val budgetSeconds: Int,
    val topUpCount: Int,
    val topUpSeconds: Int,
    val hardMode: Boolean
)

data class AnalyticsDayPoint(
    val dateKey: String,
    val secondsUsed: Int,
    val blockCount: Int
)

data class AnalyticsSummary(
    val days: List<AnalyticsDayPoint>,
    val streakDays: Int,
    val blocksToday: Int,
    val breathingCompleted: Int,
    val breathingAbandoned: Int
)
