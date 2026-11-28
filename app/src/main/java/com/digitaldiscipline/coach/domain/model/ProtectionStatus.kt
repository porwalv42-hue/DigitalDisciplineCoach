package com.digitaldiscipline.coach.domain.model

/**
 * Local protection state snapshot combining user protection toggle status
 * with Android device safeguard readiness flags.
 */
data class ProtectionStatus(
    val isProtectionEnabled: Boolean = false,
    val enabledAtEpochMillis: Long? = null,
    val lastDisabledAtEpochMillis: Long? = null,
    val isDeviceAdminActive: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = false,
    val isVpnProtectionEnabled: Boolean = false,
    val updatedAtEpochMillis: Long = 0L,
)
