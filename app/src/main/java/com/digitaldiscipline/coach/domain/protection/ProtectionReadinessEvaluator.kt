package com.digitaldiscipline.coach.domain.protection

import com.digitaldiscipline.coach.domain.model.ProtectionDashboardState
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness

/**
 * Pure domain evaluator deriving the user's [SafeguardReadiness] from persisted
 * protection mode status and live Android permission checks.
 */
object ProtectionReadinessEvaluator {

    fun evaluate(
        status: ProtectionStatus,
        permissions: ProtectionPermissionState,
    ): SafeguardReadiness = when {
        !status.isProtectionEnabled -> SafeguardReadiness.INACTIVE
        !permissions.isAccessibilityServiceEnabled -> SafeguardReadiness.SETUP_REQUIRED
        permissions.isDeviceAdminActive &&
            permissions.isAccessibilityServiceEnabled &&
            permissions.isOverlayPermissionGranted &&
            permissions.isNotificationPermissionGranted -> SafeguardReadiness.FULLY_PROTECTED
        else -> SafeguardReadiness.PARTIALLY_ACTIVE
    }

    fun buildDashboardState(
        status: ProtectionStatus,
        permissions: ProtectionPermissionState,
    ): ProtectionDashboardState = ProtectionDashboardState(
        status = status,
        permissions = permissions,
        readiness = evaluate(status = status, permissions = permissions),
    )
}
