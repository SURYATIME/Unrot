package com.unrot.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.db.ScheduleWindowEntity
import com.unrot.data.repository.TargetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class ScheduleUiState(
    val schedules: List<ScheduleWindowEntity> = emptyList(),
    val showDialog: Boolean = false,
    val name: String = "Work hours",
    val startHour: Int = 9,
    val endHour: Int = 17,
    val allowBypass: Boolean = false
)

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val targetRepository: TargetRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ScheduleUiState())
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            targetRepository.observeSchedules().collect { schedules ->
                _state.update { it.copy(schedules = schedules) }
            }
        }
    }

    fun showDialog() {
        _state.update { it.copy(showDialog = true) }
    }

    fun hideDialog() {
        _state.update { it.copy(showDialog = false) }
    }

    fun setName(value: String) = _state.update { it.copy(name = value) }
    fun setStartHour(value: Int) = _state.update { it.copy(startHour = value) }
    fun setEndHour(value: Int) = _state.update { it.copy(endHour = value) }
    fun setAllowBypass(value: Boolean) = _state.update { it.copy(allowBypass = value) }

    fun saveSchedule() {
        viewModelScope.launch {
            val targets = targetRepository.getTargets()
            val targetIds = targets.joinToString(",") { it.id.toString() }
            val weekdays = listOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY
            ).joinToString(",")
            targetRepository.upsertSchedule(
                ScheduleWindowEntity(
                    name = _state.value.name,
                    daysOfWeek = weekdays,
                    startMinutes = _state.value.startHour * 60,
                    endMinutes = _state.value.endHour * 60,
                    targetIds = targetIds,
                    allowBypass = _state.value.allowBypass
                )
            )
            hideDialog()
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch { targetRepository.deleteSchedule(id) }
    }
}
