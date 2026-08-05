package com.unrot.domain

import com.unrot.data.db.DailyUsageStateEntity
import com.unrot.domain.model.TopUpResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EscalationEngine @Inject constructor() {

    fun breathingSeconds(tier: Int): Int = when (tier) {
        1 -> 5
        2 -> 10
        3 -> 20
        else -> 30
    }

    fun topUpMinutes(tier: Int, defaultTopUp: Int = 5): Int = when (tier) {
        1 -> defaultTopUp.coerceIn(2, 15)
        2 -> (defaultTopUp - 1).coerceAtLeast(2)
        3 -> (defaultTopUp - 2).coerceAtLeast(2)
        else -> 2
    }

    fun grantTopUp(state: DailyUsageStateEntity, defaultTopUp: Int = 5): TopUpResult {
        val tier = state.topUpCount + 1
        return TopUpResult(
            breathingSeconds = breathingSeconds(tier),
            topUpMinutes = topUpMinutes(tier, defaultTopUp),
            newTopUpCount = tier
        )
    }

    fun previewTopUp(state: DailyUsageStateEntity, defaultTopUp: Int = 5): TopUpResult {
        return grantTopUp(state, defaultTopUp)
    }
}
