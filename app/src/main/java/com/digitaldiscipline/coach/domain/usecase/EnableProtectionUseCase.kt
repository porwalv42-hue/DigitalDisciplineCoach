package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.ProtectionDashboardState
import com.digitaldiscipline.coach.domain.protection.ProtectionReadinessEvaluator
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import javax.inject.Inject

/**
 * Enables protection mode locally (Room + DataStore mirror) and synchronizes
 * live Android safeguard capabilities.
 *
 * Intentional disabling is deliberately excluded from this use case and is
 * enforced exclusively by the Wednesday 10:00–16:00 3-step workflow in Prompt 07.
 */
class EnableProtectionUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val protectionSystemInspector: ProtectionSystemInspector,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(): ProtectionDashboardState {
        val nowMillis = clockProvider.currentTimeMillis()
        val permissions = protectionSystemInspector.inspectPermissions()
        protectionRepository.setProtectionEnabled(
            enabled = true,
            timestampEpochMillis = nowMillis,
        )
        val existing = protectionRepository.getProtectionStatus()
        protectionRepository.updateDeviceCapabilities(
            isDeviceAdminActive = permissions.isDeviceAdminActive,
            isAccessibilityServiceEnabled = permissions.isAccessibilityServiceEnabled,
            isVpnProtectionEnabled = existing.isVpnProtectionEnabled,
            timestampEpochMillis = nowMillis,
        )
        val updated = protectionRepository.getProtectionStatus()
        return ProtectionReadinessEvaluator.buildDashboardState(
            status = updated,
            permissions = permissions,
        )
    }
}
