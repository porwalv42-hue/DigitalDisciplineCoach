package com.digitaldiscipline.coach.presentation.feature.settings

import androidx.lifecycle.ViewModel
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class SettingsUiState(
    val buildInfo: AppBuildInfo,
) : UiState

/**
 * Skeleton ViewModel for the Settings screen.
 *
 * Exposes verified build and SDK compatibility details from [GetAppBuildInfoUseCase]
 * and will expand in Prompts 03, 06, 07, and 08 to manage persisted preferences,
 * protection permissions, and local detection settings.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    getAppBuildInfoUseCase: GetAppBuildInfoUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(buildInfo = getAppBuildInfoUseCase()),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
}
