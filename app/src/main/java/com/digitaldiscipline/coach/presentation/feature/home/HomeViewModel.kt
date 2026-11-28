package com.digitaldiscipline.coach.presentation.feature.home

import androidx.lifecycle.ViewModel
import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class GreetingPeriod {
    MORNING,
    AFTERNOON,
    EVENING,
}

data class HomeUiState(
    val greetingPeriod: GreetingPeriod,
    val currentStreakDays: Int? = null,
    val longestStreakDays: Int? = null,
) : UiState

/**
 * Skeleton ViewModel for the Home dashboard.
 *
 * Uses [ClockProvider] for device-local greeting awareness today and establishes
 * state slots for quotes (Prompt 04), streaks (Prompt 05), and protection status
 * (Prompts 06–07).
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val clockProvider: ClockProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            greetingPeriod = resolveGreetingPeriod(clockProvider.now().hour),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refreshGreeting() {
        val period = resolveGreetingPeriod(clockProvider.now().hour)
        _uiState.update { it.copy(greetingPeriod = period) }
    }

    companion object {
        fun resolveGreetingPeriod(hourOfDay: Int): GreetingPeriod = when (hourOfDay) {
            in 0..11 -> GreetingPeriod.MORNING
            in 12..16 -> GreetingPeriod.AFTERNOON
            else -> GreetingPeriod.EVENING
        }
    }
}
