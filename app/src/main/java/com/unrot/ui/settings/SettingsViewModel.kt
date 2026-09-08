package com.unrot.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.db.UserSettingsEntity
import com.unrot.data.repository.PermissionRepository
import com.unrot.data.repository.SettingsRepository
import com.unrot.receiver.DailyResetScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val tamperCooldownSeconds: Int = 0,
    val isAccessibilityEnabled: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val permissionRepository: PermissionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update {
                    it.copy(
                        settings = settings,
                        isAccessibilityEnabled = permissionRepository.isAccessibilityServiceEnabled()
                    )
                }
            }
        }
    }

    fun checkPermissions() {
        val accessibilityEnabled = permissionRepository.isAccessibilityServiceEnabled()
        _state.update { it.copy(isAccessibilityEnabled = accessibilityEnabled) }
    }

    fun toggleNoScrollInstagram(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.saveSettings(current.copy(noScrollInstagram = enabled))
        }
    }

    fun toggleNoScrollYoutube(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.saveSettings(current.copy(noScrollYoutube = enabled))
        }
    }

    fun setDefaultTopUp(minutes: Int) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.saveSettings(
                current.copy(defaultTopUpMinutes = minutes.coerceIn(2, 15))
            )
        }
    }

    fun setResetHour(hour: Int) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updated = current.copy(dailyResetHour = hour.coerceIn(0, 23))
            settingsRepository.saveSettings(updated)
            DailyResetScheduler.schedule(context, updated.dailyResetHour)
        }
    }

    fun requestPermissionChange(onReady: () -> Unit) {
        if (_state.value.tamperCooldownSeconds > 0) return
        _state.update { it.copy(tamperCooldownSeconds = 30) }
        viewModelScope.launch {
            var remaining = 30
            while (remaining > 0) {
                kotlinx.coroutines.delay(1000)
                remaining--
                _state.update { it.copy(tamperCooldownSeconds = remaining) }
            }
            onReady()
        }
    }

    fun usageIntent() = permissionRepository.usageAccessIntent()
    fun overlayIntent() = permissionRepository.overlayIntent()
    fun accessibilityIntent() = permissionRepository.accessibilityIntent()
}
