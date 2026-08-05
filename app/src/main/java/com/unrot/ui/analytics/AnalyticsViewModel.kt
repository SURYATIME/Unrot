package com.unrot.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unrot.data.repository.AnalyticsRepository
import com.unrot.domain.model.AnalyticsSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyticsUiState(
    val days: Int = 7,
    val summary: AnalyticsSummary? = null
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AnalyticsUiState())
    val state: StateFlow<AnalyticsUiState> = _state.asStateFlow()

    init {
        load(7)
    }

    fun load(days: Int) {
        viewModelScope.launch {
            val summary = analyticsRepository.getAnalytics(days)
            _state.update { it.copy(days = days, summary = summary) }
        }
    }
}
