package com.digitaldiscipline.coach.domain.model

/**
 * Domain representation of the user's preferred light/dark appearance mode.
 */
enum class AppThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Strongly typed snapshot of local user preferences persisted in Preferences DataStore.
 */
data class UserPreferences(
    val themePreference: AppThemePreference = AppThemePreference.SYSTEM,
    val isProtectionEnabled: Boolean = false,
    val protectionEnabledAtEpochMillis: Long? = null,
    val lastDisabledAtEpochMillis: Long? = null,
    val onboardingCompleted: Boolean = false,
    val detectionEventRetentionDays: Int = DEFAULT_DETECTION_RETENTION_DAYS,
    val isStrictUninstallShieldEnabled: Boolean = true,
) {
    companion object {
        const val MIN_DETECTION_RETENTION_DAYS: Int = 1
        const val DEFAULT_DETECTION_RETENTION_DAYS: Int = 30
        const val MAX_DETECTION_RETENTION_DAYS: Int = 90
    }
}
