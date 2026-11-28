package com.digitaldiscipline.coach.presentation.feature.foundation

import androidx.lifecycle.ViewModel
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class FoundationUiState(
    val buildInfo: AppBuildInfo,
) : UiState

/**
 * Minimal foundation ViewModel verifying the Hilt -> Domain UseCase -> Presentation StateFlow
 * pipeline before Prompt 02 introduces the full theme and navigation architecture.
 */
@HiltViewModel
class FoundationViewModel @Inject constructor(
    getAppBuildInfoUseCase: GetAppBuildInfoUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FoundationUiState(buildInfo = getAppBuildInfoUseCase()),
    )
    val uiState: StateFlow<FoundationUiState> = _uiState.asStateFlow()
}
