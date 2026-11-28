package com.digitaldiscipline.coach.presentation.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val buildInfo: AppBuildInfo,
    val isProtectionEnabled: Boolean = false,
    val isDisableWindowOpen: Boolean = false,
) : UiState

/**
 * ViewModel for the Settings screen.
 *
 * Exposes verified build/SDK metadata via [GetAppBuildInfoUseCase], observes live
 * local protection status via [ObserveProtectionStatusUseCase], and re-evaluates
 * the allowed disable window on UI resume via [EvaluateDisableWindowUseCase].
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    getAppBuildInfoUseCase: GetAppBuildInfoUseCase,
    private val observeProtectionStatusUseCase: ObserveProtectionStatusUseCase,
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            buildInfo = getAppBuildInfoUseCase(),
            isDisableWindowOpen = evaluateDisableWindowUseCase().isWithinAllowedWindow,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeProtectionStatusUseCase().collect { status ->
                _uiState.update { it.copy(isProtectionEnabled = status.isProtectionEnabled) }
            }
        }
    }

    fun refreshOnResume() {
        val isOpen = evaluateDisableWindowUseCase().isWithinAllowedWindow
        _uiState.update { it.copy(isDisableWindowOpen = isOpen) }
    }
}
