package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.ProtectionDashboardState
import com.digitaldiscipline.coach.domain.protection.ProtectionReadinessEvaluator
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import javax.inject.Inject

/**
 * Inspects live Android safeguard capabilities (Device Admin, Accessibility Service,
 * Overlay, Notifications, Battery Optimization), persists capability flags locally,
 * and returns a fresh [ProtectionDashboardState].
 */
class SyncProtectionCapabilitiesUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val protectionSystemInspector: ProtectionSystemInspector,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(): ProtectionDashboardState {
        val permissions = protectionSystemInspector.inspectPermissions()
        val existing = protectionRepository.getProtectionStatus()
        val capabilitiesChanged = existing.isDeviceAdminActive != permissions.isDeviceAdminActive ||
            existing.isAccessibilityServiceEnabled != permissions.isAccessibilityServiceEnabled

        if (capabilitiesChanged) {
            protectionRepository.updateDeviceCapabilities(
                isDeviceAdminActive = permissions.isDeviceAdminActive,
                isAccessibilityServiceEnabled = permissions.isAccessibilityServiceEnabled,
                isVpnProtectionEnabled = existing.isVpnProtectionEnabled,
                timestampEpochMillis = clockProvider.currentTimeMillis(),
            )
        }

        val currentStatus = protectionRepository.getProtectionStatus()
        return ProtectionReadinessEvaluator.buildDashboardState(
            status = currentStatus,
            permissions = permissions,
        )
    }
}
