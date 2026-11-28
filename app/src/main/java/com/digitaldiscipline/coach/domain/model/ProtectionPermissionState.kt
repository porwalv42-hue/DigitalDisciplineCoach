package com.digitaldiscipline.coach.domain.model

/**
 * Overall safeguard posture computed from persisted protection enablement
 * and live Android permission/service checks.
 */
enum class SafeguardReadiness {
    INACTIVE,
    SETUP_REQUIRED,
    PARTIALLY_ACTIVE,
    FULLY_PROTECTED,
}

/**
 * Snapshot of live Android safeguard permissions and services inspected on-device.
 */
data class ProtectionPermissionState(
    val isDeviceAdminActive: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = false,
    val isBatteryOptimizationIgnored: Boolean = false,
) {
    val coreSafeguardsReady: Boolean
        get() = isDeviceAdminActive && isAccessibilityServiceEnabled

    val grantedCount: Int
        get() = listOf(
            isDeviceAdminActive,
            isAccessibilityServiceEnabled,
            isOverlayPermissionGranted,
            isNotificationPermissionGranted,
            isBatteryOptimizationIgnored,
        ).count { it }

    val totalCount: Int
        get() = TOTAL_SAFEGUARD_CHECKS

    companion object {
        const val TOTAL_SAFEGUARD_CHECKS: Int = 5
    }
}
