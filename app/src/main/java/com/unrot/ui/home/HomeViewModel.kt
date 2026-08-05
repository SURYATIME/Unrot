package com.unrot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.repository.AnalyticsRepository
import com.unrot.data.repository.PermissionRepository
import com.unrot.data.repository.SettingsRepository
import com.unrot.data.usage.UsageStatsReader
import com.unrot.domain.model.DailyTargetSummary
import com.unrot.service.UsageMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Represents the UI state for the Home screen.
 *
 * @property summaries A list of [DailyTargetSummary] representing the current status and progress of usage goals.
 * @property permissionsOk Indicates whether the necessary system permissions (Usage Access and Overlay) are granted.
 * @property streakDays The number of consecutive days the user has successfully met their targets.
 */
data class HomeUiState(
    val summaries: List<DailyTargetSummary> = emptyList(),
    val permissionsOk: Boolean = true,
    val streakDays: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyticsRepository: AnalyticsRepository,
    private val permissionRepository: PermissionRepository,
    private val usageStatsReader: UsageStatsReader,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            analyticsRepository.observeTodaySummaries().collect { summaries ->
                _state.update { it.copy(summaries = summaries) }
            }
        }
        viewModelScope.launch {
            refresh()
        }
    }

    suspend fun refresh() {
        val summaries = analyticsRepository.getTodaySummaries()
        val analytics = analyticsRepository.getAnalytics(7)
        val permissionsOk = usageStatsReader.hasUsageAccess() &&
                permissionRepository.hasOverlayPermission()
        if (settingsRepository.getSettings().onboardingComplete && permissionsOk) {
            UsageMonitorService.start(context)
        }
        _state.update {
            it.copy(
                summaries = summaries,
                permissionsOk = permissionsOk,
                streakDays = analytics.streakDays
            )
        }
    }
}
