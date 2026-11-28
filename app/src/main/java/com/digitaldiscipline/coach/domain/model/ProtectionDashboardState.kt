package com.digitaldiscipline.coach.domain.model

/**
 * Aggregated state presented on the Protection Status Dashboard.
 */
data class ProtectionDashboardState(
    val status: ProtectionStatus = ProtectionStatus(),
    val permissions: ProtectionPermissionState = ProtectionPermissionState(),
    val readiness: SafeguardReadiness = SafeguardReadiness.INACTIVE,
)
