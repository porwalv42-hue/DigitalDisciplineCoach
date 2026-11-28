package com.digitaldiscipline.coach.presentation.feature.disableflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowStatus
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.usecase.CompleteProtectionDisableUseCase
import com.digitaldiscipline.coach.domain.usecase.DisableProtectionOutcome
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DisableFlowUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = CompleteProtectionDisableUseCase.REQUIRED_MOTIVATIONAL_STEPS,
    val quotes: List<Quote> = emptyList(),
    val currentStreakDays: Int = 0,
    val windowStatus: DisableWindowStatus? = null,
    val isLoading: Boolean = true,
    val isSubmittingDisable: Boolean = false,
    val disableCompleted: Boolean = false,
) : UiState {
    val isWindowOpen: Boolean get() = windowStatus?.isWithinAllowedWindow == true
    val activeQuote: Quote? get() = quotes.getOrNull(currentStep - 1) ?: quotes.lastOrNull()
    val isFinalStep: Boolean get() = currentStep >= totalSteps
}

/**
 * ViewModel driving the 3-screen motivational disable journey.
 *
 * Re-evaluates the allowed Wednesday 10:00–16:00 local window on startup, on every
 * UI resume, and before advancing or executing the final disable step. Protection
 * is disabled ONLY after all 3 steps complete inside the allowed window.
 */
@HiltViewModel
class DisableFlowViewModel @Inject constructor(
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
    private val getRandomQuoteUseCase: GetRandomQuoteUseCase,
    private val completeProtectionDisableUseCase: CompleteProtectionDisableUseCase,
    private val streakRepository: StreakRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DisableFlowUiState(
            windowStatus = evaluateDisableWindowUseCase(),
        ),
    )
    val uiState: StateFlow<DisableFlowUiState> = _uiState.asStateFlow()

    init {
        loadInitialFlowData()
    }

    fun refreshWindowOnResume() {
        val status = evaluateDisableWindowUseCase()
        _uiState.update { it.copy(windowStatus = status) }
    }

    /**
     * Advances from Screen 1 -> Screen 2 -> Screen 3 when inside the allowed window.
     * Never disables protection before Screen 3's explicit final confirmation.
     */
    fun onDisableAnywayClicked() {
        val status = evaluateDisableWindowUseCase()
        if (!status.isWithinAllowedWindow) {
            _uiState.update { it.copy(windowStatus = status) }
            return
        }

        _uiState.update { current ->
            val nextStep = (current.currentStep + 1).coerceAtMost(current.totalSteps)
            current.copy(
                currentStep = nextStep,
                windowStatus = status,
            )
        }
    }

    /**
     * Executes the actual disable action on Screen 3 after confirming all 3 steps
     * completed and the device-local clock is still inside the allowed window.
     */
    fun onFinalDisableClicked() {
        val snapshot = _uiState.value
        if (!snapshot.isFinalStep || snapshot.isSubmittingDisable || snapshot.disableCompleted) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingDisable = true) }
            val outcome = completeProtectionDisableUseCase(
                completedMotivationalSteps = snapshot.currentStep,
            )
            when (outcome) {
                is DisableProtectionOutcome.Disabled -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingDisable = false,
                            disableCompleted = true,
                        )
                    }
                }
                DisableProtectionOutcome.WindowClosed -> {
                    _uiState.update {
                        it.copy(
                            windowStatus = evaluateDisableWindowUseCase(),
                            isSubmittingDisable = false,
                        )
                    }
                }
                DisableProtectionOutcome.IncompleteMotivationalSteps -> {
                    _uiState.update { it.copy(isSubmittingDisable = false) }
                }
            }
        }
    }

    private fun loadInitialFlowData() {
        viewModelScope.launch {
            val status = evaluateDisableWindowUseCase()
            val quotes = getRandomQuoteUseCase.selectDistinct(
                count = CompleteProtectionDisableUseCase.REQUIRED_MOTIVATIONAL_STEPS,
            )
            val streak = streakRepository.getStreakData()

            _uiState.update {
                it.copy(
                    quotes = quotes,
                    currentStreakDays = streak.currentStreakDays,
                    windowStatus = status,
                    isLoading = false,
                )
            }
        }
    }
}
