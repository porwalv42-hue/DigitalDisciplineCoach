package com.digitaldiscipline.coach.presentation.feature.protection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.model.ProtectionDashboardState
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.domain.protection.ProtectionReadinessEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowStatus
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.EnableProtectionUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.domain.usecase.SetStrictUninstallShieldUseCase
import com.digitaldiscipline.coach.domain.usecase.StrictShieldUpdateResult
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
    val isStrictUninstallShieldEnabled: Boolean = true,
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

    /**
     * Strict Uninstall Shield can always be enabled; disabling it is locked outside
     * the Wednesday disable window whenever Protection Mode is active.
     */
    val isStrictShieldLockedOn: Boolean
        get() = isStrictUninstallShieldEnabled && isProtectionEnabled && !isDisableWindowOpen
}

/**
 * ViewModel for the Protection Status Dashboard.
 *
 * Observes persisted local [ProtectionStatus] and [UserPreferencesRepository],
 * refreshes live Android safeguard permissions, manages Strict Uninstall Shield,
 * and re-evaluates the allowed disable window on launch and every UI resume.
 */
@HiltViewModel
class ProtectionViewModel @Inject constructor(
    private val observeProtectionStatusUseCase: ObserveProtectionStatusUseCase,
    private val enableProtectionUseCase: EnableProtectionUseCase,
    private val syncProtectionCapabilitiesUseCase: SyncProtectionCapabilitiesUseCase,
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val setStrictUninstallShieldUseCase: SetStrictUninstallShieldUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProtectionUiState(
            disableWindowStatus = evaluateDisableWindowUseCase(),
        ),
    )
    val uiState: StateFlow<ProtectionUiState> = _uiState.asStateFlow()

    init {
        observeProtectionStatus()
        observePreferences()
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

    fun onStrictUninstallShieldToggled(enabled: Boolean) {
        viewModelScope.launch {
            val result = setStrictUninstallShieldUseCase(enabled)
            val refreshedWindow = evaluateDisableWindowUseCase()
            when (result) {
                is StrictShieldUpdateResult.Updated -> {
                    _uiState.update {
                        it.copy(
                            isStrictUninstallShieldEnabled = result.enabled,
                            disableWindowStatus = refreshedWindow,
                        )
                    }
                }
                is StrictShieldUpdateResult.LockedOutsideWindow -> {
                    _uiState.update {
                        it.copy(
                            isStrictUninstallShieldEnabled = true,
                            disableWindowStatus = refreshedWindow,
                        )
                    }
                }
            }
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

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferencesRepository.observePreferences().collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        isStrictUninstallShieldEnabled = prefs.isStrictUninstallShieldEnabled,
                    )
                }
            }
        }
    }

    private fun applyDashboard(
        dashboard: ProtectionDashboardState,
        windowStatus: DisableWindowStatus,
    ) {
        _uiState.update { current ->
            current.copy(
                status = dashboard.status,
                permissions = dashboard.permissions,
                readiness = dashboard.readiness,
                disableWindowStatus = windowStatus,
                isRefreshing = false,
            )
        }
    }
}
