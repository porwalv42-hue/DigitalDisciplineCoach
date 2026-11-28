package com.digitaldiscipline.coach.presentation.feature.protection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.model.ProtectionDashboardState
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.domain.protection.ProtectionReadinessEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowStatus
import com.digitaldiscipline.coach.domain.usecase.EnableProtectionUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.domain.usecase.SyncProtectionCapabilitiesUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProtectionUiState(
    val status: ProtectionStatus = ProtectionStatus(),
    val permissions: ProtectionPermissionState = ProtectionPermissionState(),
    val readiness: SafeguardReadiness = SafeguardReadiness.INACTIVE,
    val disableWindowStatus: DisableWindowStatus? = null,
    val isRefreshing: Boolean = false,
) : UiState {
    val isProtectionEnabled: Boolean get() = status.isProtectionEnabled
    val grantedSafeguardsCount: Int get() = permissions.grantedCount
    val totalSafeguardsCount: Int get() = permissions.totalCount
    val isDisableWindowOpen: Boolean get() = disableWindowStatus?.isWithinAllowedWindow == true

    /**
     * Enforces the product rule: the disable entry button is visible ONLY when
     * protection is currently enabled AND the live device-local clock is inside
     * the allowed disable window (Wednesday 10:00 inclusive – 16:00 exclusive).
     */
    val shouldShowDisableOption: Boolean get() = isProtectionEnabled && isDisableWindowOpen
}

/**
 * ViewModel for the Protection Status Dashboard.
 *
 * Observes persisted local [ProtectionStatus], refreshes live Android safeguard
 * permissions and re-evaluates the allowed disable window on launch and every UI resume.
 */
@HiltViewModel
class ProtectionViewModel @Inject constructor(
    private val observeProtectionStatusUseCase: ObserveProtectionStatusUseCase,
    private val enableProtectionUseCase: EnableProtectionUseCase,
    private val syncProtectionCapabilitiesUseCase: SyncProtectionCapabilitiesUseCase,
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProtectionUiState(
            disableWindowStatus = evaluateDisableWindowUseCase(),
        ),
    )
    val uiState: StateFlow<ProtectionUiState> = _uiState.asStateFlow()

    init {
        observeProtectionStatus()
        refreshCapabilities()
    }

    fun refreshCapabilities() {
        val windowStatus = evaluateDisableWindowUseCase()
        _uiState.update { it.copy(disableWindowStatus = windowStatus, isRefreshing = true) }
        viewModelScope.launch {
            val dashboard = syncProtectionCapabilitiesUseCase()
            applyDashboard(dashboard, evaluateDisableWindowUseCase())
        }
    }

    fun onEnableProtectionClicked() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val dashboard = enableProtectionUseCase()
            applyDashboard(dashboard, evaluateDisableWindowUseCase())
        }
    }

    private fun observeProtectionStatus() {
        viewModelScope.launch {
            observeProtectionStatusUseCase().collect { status ->
                _uiState.update { current ->
                    current.copy(
                        status = status,
                        readiness = ProtectionReadinessEvaluator.evaluate(
                            status = status,
                            permissions = current.permissions,
                        ),
                    )
                }
            }
        }
    }

    private fun applyDashboard(
        dashboard: ProtectionDashboardState,
        windowStatus: DisableWindowStatus,
    ) {
        _uiState.update {
            ProtectionUiState(
                status = dashboard.status,
                permissions = dashboard.permissions,
                readiness = dashboard.readiness,
                disableWindowStatus = windowStatus,
                isRefreshing = false,
            )
        }
    }
}
