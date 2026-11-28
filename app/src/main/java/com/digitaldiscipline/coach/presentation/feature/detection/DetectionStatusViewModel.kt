package com.digitaldiscipline.coach.presentation.feature.detection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.detection.DetectionSystemOverview
import com.digitaldiscipline.coach.domain.usecase.ClearDetectedEventsUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveDetectionOverviewUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetectionStatusUiState(
    val overview: DetectionSystemOverview = DetectionSystemOverview(),
    val isLoading: Boolean = true,
    val isClearingHistory: Boolean = false,
) : UiState

/**
 * ViewModel exposing live, strictly on-device status of the modular Adult Content
 * Detection Layer (Accessibility browser monitor, URL/blacklist analyzer, local VPN
 * foundation, future AI classifier slot, and recent sanitized detections).
 */
@HiltViewModel
class DetectionStatusViewModel @Inject constructor(
    private val observeDetectionOverviewUseCase: ObserveDetectionOverviewUseCase,
    private val clearDetectedEventsUseCase: ClearDetectedEventsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetectionStatusUiState())
    val uiState: StateFlow<DetectionStatusUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeDetectionOverviewUseCase().collect { overview ->
                _uiState.update {
                    it.copy(
                        overview = overview,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onClearLocalEventsClicked() {
        if (_uiState.value.isClearingHistory) return
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingHistory = true) }
            clearDetectedEventsUseCase()
            _uiState.update { it.copy(isClearingHistory = false) }
        }
    }
}
