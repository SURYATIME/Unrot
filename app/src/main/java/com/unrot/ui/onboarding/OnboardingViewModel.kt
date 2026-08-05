package com.unrot.ui.onboarding

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.repository.PermissionRepository
import com.unrot.data.repository.SettingsRepository
import com.unrot.data.usage.UsageStatsReader
import com.unrot.receiver.DailyResetScheduler
import com.unrot.service.UsageMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val step: Int = 0,
    val hasUsageAccess: Boolean = false,
    val hasOverlay: Boolean = false,
    val hasNotifications: Boolean = true,
    val hasBatteryExemption: Boolean = false,
    val isComplete: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionRepository: PermissionRepository,
    private val usageStatsReader: UsageStatsReader,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        refreshPermissions()
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update { it.copy(isComplete = settings.onboardingComplete) }
            }
        }
    }

    fun refreshPermissions() {
        _state.update {
            it.copy(
                hasUsageAccess = usageStatsReader.hasUsageAccess(),
                hasOverlay = permissionRepository.hasOverlayPermission(),
                hasNotifications = permissionRepository.hasNotificationPermission(),
                hasBatteryExemption = permissionRepository.isBatteryOptimizationIgnored()
            )
        }
    }

    fun nextStep() {
        _state.update { it.copy(step = (it.step + 1).coerceAtMost(3)) }
    }

    fun previousStep() {
        _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.markOnboardingComplete()
            val settings = settingsRepository.getSettings()
            DailyResetScheduler.schedule(context, settings.dailyResetHour)
            UsageMonitorService.start(context)
            _state.update { it.copy(isComplete = true) }
        }
    }

    fun usageIntent() = permissionRepository.usageAccessIntent()
    fun overlayIntent() = permissionRepository.overlayIntent()
    fun batteryIntent() = permissionRepository.batteryIntent()
    fun notificationPermission(): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else null
}
