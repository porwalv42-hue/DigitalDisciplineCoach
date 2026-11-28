package com.digitaldiscipline.coach.domain.protection.tamper

/**
 * Specific system tamper attempt categories guarded by the Strict Uninstall Shield
 * while Protection Mode is active outside the Wednesday disable window.
 */
enum class TamperAttemptCategory {
    /** System Package Installer or launcher uninstall confirmation targeting this app. */
    UNINSTALL_APP,

    /** Android Device Admin deactivation screen targeting Digital Discipline Coach. */
    DEVICE_ADMIN_DEACTIVATION,

    /** System App Info / Force Stop / Clear Data / Uninstall screen targeting this app. */
    APP_INFO_MODIFICATION,

    /** Accessibility Settings detail/confirmation screen attempting to disable the service. */
    ACCESSIBILITY_DISABLE,

    /** System Date & Time settings screen attempting to bypass the Wednesday disable window. */
    DATE_TIME_SETTINGS,
}

/**
 * Pure-domain snapshot of the active foreground system window inspected locally on-device.
 * Contains only sanitized package/class metadata and visible UI labels — never stored or transmitted.
 */
data class TamperWindowSnapshot(
    val packageName: String,
    val className: String? = null,
    val visibleTexts: List<String> = emptyList(),
    val appDisplayName: String = DEFAULT_APP_DISPLAY_NAME,
    val appPackageName: String = DEFAULT_APP_PACKAGE_NAME,
    val isDeviceAdminActive: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_APP_DISPLAY_NAME: String = "Digital Discipline Coach"
        const val DEFAULT_APP_PACKAGE_NAME: String = "com.digitaldiscipline.coach"
    }
}

/**
 * Deterministic policy decision emitted by [TamperGuardPolicy].
 */
data class TamperGuardDecision(
    val shouldBlock: Boolean,
    val category: TamperAttemptCategory? = null,
    val reason: String = "",
) {
    companion object {
        val Allow = TamperGuardDecision(shouldBlock = false)
    }
}
