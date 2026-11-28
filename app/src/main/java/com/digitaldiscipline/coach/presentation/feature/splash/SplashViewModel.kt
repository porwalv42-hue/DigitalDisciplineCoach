package com.digitaldiscipline.coach.presentation.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SplashUiState(
    val isReady: Boolean = false,
) : UiState

/**
 * Coordinates the calm introductory pause on the Splash screen before entering Home.
 *
 * Future prompts can await local database warm-up or protection state hydration
 * inside [startInitialization] before setting [SplashUiState.isReady] to `true`.
 */
@HiltViewModel
class SplashViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        startInitialization()
    }

    private fun startInitialization() {
        viewModelScope.launch {
            delay(DEFAULT_SPLASH_DURATION_MS)
            _uiState.update { it.copy(isReady = true) }
        }
    }

    companion object {
        const val DEFAULT_SPLASH_DURATION_MS: Long = 1_300L
    }
}
