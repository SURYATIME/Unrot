package com.unrot.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.db.MonitoredTargetEntity
import com.unrot.data.repository.TargetRepository
import com.unrot.domain.model.InstalledAppInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppsUiState(
    val monitored: List<MonitoredTargetEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val searchQuery: String = "",
    val showAddDialog: Boolean = false,
    val showBucketDialog: Boolean = false,
    val selectedPackage: String? = null,
    val budgetMinutes: String = "30",
    val hardMode: Boolean = false,
    val bucketName: String = "",
    val bucketPackages: Set<String> = emptySet()
)

@HiltViewModel
class AppsViewModel @Inject constructor(
    private val targetRepository: TargetRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AppsUiState())
    val state: StateFlow<AppsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            targetRepository.observeTargets().collect { targets ->
                _state.update { it.copy(monitored = targets) }
            }
        }
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        _state.update { it.copy(installedApps = targetRepository.getInstalledApps()) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun showAddDialog(packageName: String) {
        _state.update {
            it.copy(showAddDialog = true, selectedPackage = packageName, budgetMinutes = "30", hardMode = false)
        }
    }

    fun hideAddDialog() {
        _state.update { it.copy(showAddDialog = false, selectedPackage = null) }
    }

    fun setBudgetMinutes(value: String) {
        _state.update { it.copy(budgetMinutes = value) }
    }

    fun setHardMode(value: Boolean) {
        _state.update { it.copy(hardMode = value) }
    }

    fun confirmAddApp() {
        val packageName = _state.value.selectedPackage ?: return
        val minutes = _state.value.budgetMinutes.toIntOrNull()?.coerceIn(1, 999) ?: 30
        viewModelScope.launch {
            targetRepository.addAppTarget(packageName, minutes, _state.value.hardMode)
            hideAddDialog()
        }
    }

    fun deleteTarget(id: Long) {
        viewModelScope.launch { targetRepository.deleteTarget(id) }
    }

    fun showBucketDialog() {
        _state.update { it.copy(showBucketDialog = true, bucketName = "", bucketPackages = emptySet()) }
    }

    fun hideBucketDialog() {
        _state.update { it.copy(showBucketDialog = false) }
    }

    fun setBucketName(name: String) {
        _state.update { it.copy(bucketName = name) }
    }

    fun toggleBucketPackage(packageName: String) {
        _state.update {
            val updated = it.bucketPackages.toMutableSet()
            if (packageName in updated) updated.remove(packageName) else updated.add(packageName)
            it.copy(bucketPackages = updated)
        }
    }

    fun confirmBucket() {
        val name = _state.value.bucketName.trim()
        val packages = _state.value.bucketPackages.toList()
        if (name.isEmpty() || packages.isEmpty()) return
        val minutes = _state.value.budgetMinutes.toIntOrNull()?.coerceIn(1, 999) ?: 30
        viewModelScope.launch {
            targetRepository.createBucket(name, packages, minutes, _state.value.hardMode)
            hideBucketDialog()
        }
    }

    fun filteredApps(): List<InstalledAppInfo> {
        val query = _state.value.searchQuery.trim().lowercase()
        val monitoredPackages = _state.value.monitored
            .mapNotNull { it.packageName }
            .toSet()
        return _state.value.installedApps.filter { app ->
            app.packageName !in monitoredPackages &&
                (query.isEmpty() || app.label.lowercase().contains(query))
        }
    }
}
