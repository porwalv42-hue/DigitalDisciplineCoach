package com.digitaldiscipline.coach.domain.protection.tamper

import java.util.Locale

/**
 * Pure-Kotlin, zero-Android-dependency policy evaluating whether a foreground system
 * Settings or Package Installer screen represents an unauthorized uninstall, force-stop,
 * safeguard-revocation, or clock-tampering attempt against Digital Discipline Coach.
 *
 * Safety invariants:
 * - Never blocks when Protection Mode is OFF.
 * - Never blocks when Strict Uninstall Shield is OFF.
 * - Automatically stands down during the allowed disable window (Wednesday 10:00–16:00).
 * - Never blocks benign initial setup screens (activating Device Admin for the first time,
 *   granting Display Over Other Apps, Notifications, or Unrestricted Battery).
 */
object TamperGuardPolicy {

    /**
     * System Settings, Package Installer, OEM Security Center, and launcher packages
     * capable of hosting uninstall, force-stop, Device Admin, Accessibility, or Date/Time UI.
     */
    val MONITORED_SYSTEM_PACKAGES: Set<String> = setOf(
        // AOSP / Google Pixel / Stock Android
        "com.android.settings",
        "com.google.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.systemui",
        // Samsung One UI
        "com.samsung.android.settings",
        "com.samsung.android.packageinstaller",
        "com.samsung.android.lool",
        "com.samsung.android.sm",
        "com.samsung.android.sm_cn",
        "com.sec.android.app.launcher",
        // Xiaomi MIUI / HyperOS
        "com.miui.securitycenter",
        "com.miui.packageinstaller",
        "com.miui.home",
        "com.xiaomi.misettings",
        // OPPO / OnePlus / Realme (ColorOS / OxygenOS)
        "com.oplus.safecenter",
        "com.coloros.safecenter",
        "com.oplus.packageinstaller",
        "com.coloros.packageinstaller",
        "com.oplus.appdetail",
        "com.oneplus.security",
        // Vivo / iQOO (FuntouchOS / OriginOS)
        "com.iqoo.secure",
        "com.vivo.permissionmanager",
        "com.bbk.launcher2",
        // Huawei / Honor
        "com.huawei.systemmanager",
        "com.huawei.android.packageinstaller",
        "com.hihonor.systemmanager",
        // Common Android Launchers (uninstall confirmation dialogs)
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher3",
        "com.motorola.launcher3",
        "com.microsoft.launcher",
        "com.teslacoilsw.launcher",
    )

    private val PACKAGE_INSTALLER_HINTS = listOf(
        "packageinstaller",
        "uninstaller",
    )

    private val BENIGN_SETUP_CLASS_HINTS = listOf(
        "overlay",
        "drawoverlay",
        "notification",
        "battery",
        "powerusage",
        "highpower",
    )

    private val BENIGN_SETUP_TEXT_HINTS = listOf(
        "display over other apps",
        "appear on top",
        "draw over other apps",
        "allow display over other apps",
        "battery optimization",
        "battery usage",
        "allow background usage",
        "unrestricted",
        "app notifications",
        "all digital discipline coach notifications",
        "allow notifications",
        "show notifications",
    )

    private val DATE_TIME_CLASS_HINTS = listOf(
        "datetimesettings",
        "datetimepreference",
        "dateandtimesettings",
        "zonepicker",
        "timepicker",
        "datepicker",
    )

    private val DATE_TIME_TEXT_SIGNALS = listOf(
        "set time automatically",
        "automatic date & time",
        "automatic date and time",
        "use network-provided time",
        "set time zone automatically",
        "automatic time zone",
        "set date",
        "set time",
        "select time zone",
        "date & time",
        "date and time",
    )

    private val UNINSTALL_TEXT_SIGNALS = listOf(
        "do you want to uninstall",
        "uninstall this app",
        "uninstall app",
        "uninstall",
        "remove app",
    )

    private val DEVICE_ADMIN_CLASS_HINTS = listOf(
        "deviceadminadd",
        "deviceadminsettings",
    )

    private val DEVICE_ADMIN_TEXT_SIGNALS = listOf(
        "device admin",
        "device administrator",
        "deactivate this device admin",
        "deactivate and uninstall",
        "deactivate",
    )

    private val ACCESSIBILITY_CLASS_HINTS = listOf(
        "toggleaccessibility",
        "accessibilityservice",
        "installedaccessibility",
    )

    private val ACCESSIBILITY_DETAIL_TEXT_SIGNALS = listOf(
        "use digital discipline coach",
        "stop digital discipline coach",
        "turn off digital discipline coach",
        "digital discipline coach shortcut",
        "allow digital discipline coach to have full control",
        "stop service",
        "stop",
        "turn off",
    )

    private val APP_INFO_CLASS_HINTS = listOf(
        "installedappdetails",
        "appinfodashboard",
        "applicationdetails",
        "applicationsdetails",
        "appmanage",
        "appdetail",
        "manageapplications",
    )

    private val APP_INFO_TAMPER_ACTIONS = listOf(
        "uninstall",
        "force stop",
        "clear storage",
        "clear data",
        "clear all data",
        "disable",
        "app info",
        "storage & cache",
        "storage usage",
    )

    /**
     * Fast O(1) pre-filter allowing the Accessibility Service to ignore non-system apps
     * (browsers, messaging, games, etc.) before walking the UI node hierarchy.
     */
    fun isMonitoredPackage(packageName: String?): Boolean {
        val normalized = packageName?.trim()?.lowercase(Locale.US) ?: return false
        if (normalized.isEmpty()) return false
        if (normalized in MONITORED_SYSTEM_PACKAGES) return true
        return normalized.contains("packageinstaller") ||
            normalized.endsWith(".settings") ||
            normalized.contains(".settings.")
    }

    fun evaluate(
        snapshot: TamperWindowSnapshot,
        isProtectionEnabled: Boolean,
        isStrictShieldEnabled: Boolean,
        isWithinDisableWindow: Boolean,
    ): TamperGuardDecision {
        if (!isProtectionEnabled || !isStrictShieldEnabled || isWithinDisableWindow) {
            return TamperGuardDecision.Allow
        }

        val pkg = snapshot.packageName.trim().lowercase(Locale.US)
        if (!isMonitoredPackage(pkg)) {
            return TamperGuardDecision.Allow
        }

        val cls = snapshot.className?.trim()?.lowercase(Locale.US).orEmpty()
        val normalizedTexts = snapshot.visibleTexts
            .asSequence()
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .toList()
        val joinedText = normalizedTexts.joinToString(separator = "\n")

        // 1. Guard System Date & Time settings to prevent clock-jump bypass of Wednesday window
        if (isDateTimeTamperScreen(pkg, cls, normalizedTexts, joinedText)) {
            return TamperGuardDecision(
                shouldBlock = true,
                category = TamperAttemptCategory.DATE_TIME_SETTINGS,
                reason = "System Date & Time settings guarded outside disable window",
            )
        }

        // All remaining rules apply ONLY when the foreground window targets Digital Discipline Coach
        val appName = snapshot.appDisplayName.trim().lowercase(Locale.US)
        val appPkg = snapshot.appPackageName.trim().lowercase(Locale.US)
        val targetsCoachApp = (appName.isNotEmpty() && joinedText.contains(appName)) ||
            (appPkg.isNotEmpty() && joinedText.contains(appPkg))
        if (!targetsCoachApp) {
            return TamperGuardDecision.Allow
        }

        // 2. Package Installer or Launcher uninstall confirmation dialog
        if (isUninstallDialog(pkg, cls, joinedText)) {
            return TamperGuardDecision(
                shouldBlock = true,
                category = TamperAttemptCategory.UNINSTALL_APP,
                reason = "App uninstall confirmation guarded outside disable window",
            )
        }

        // 3. Device Admin deactivation screen (never blocks initial activation!)
        if (isDeviceAdminDeactivation(cls, joinedText, snapshot.isDeviceAdminActive)) {
            return TamperGuardDecision(
                shouldBlock = true,
                category = TamperAttemptCategory.DEVICE_ADMIN_DEACTIVATION,
                reason = "Device Admin deactivation guarded outside disable window",
            )
        }

        // 4. Allow benign safeguard-setup sub-screens (Overlay, Battery, Notifications)
        if (isBenignSafeguardSetupScreen(cls, joinedText)) {
            return TamperGuardDecision.Allow
        }

        // 5. Accessibility Service toggle-off / stop confirmation screen
        if (isAccessibilityDisableScreen(cls, normalizedTexts, joinedText, snapshot.isAccessibilityServiceEnabled)) {
            return TamperGuardDecision(
                shouldBlock = true,
                category = TamperAttemptCategory.ACCESSIBILITY_DISABLE,
                reason = "Accessibility safeguard toggle guarded outside disable window",
            )
        }

        // 6. System App Info / Force Stop / Clear Data / Uninstall screen
        if (isAppInfoTamperScreen(cls, joinedText)) {
            return TamperGuardDecision(
                shouldBlock = true,
                category = TamperAttemptCategory.APP_INFO_MODIFICATION,
                reason = "App Info modification screen guarded outside disable window",
            )
        }

        return TamperGuardDecision.Allow
    }

    private fun isDateTimeTamperScreen(
        pkg: String,
        cls: String,
        normalizedTexts: List<String>,
        joinedText: String,
    ): Boolean {
        val isSettingsFamily = pkg.contains("settings") || pkg.contains("securitycenter")
        if (!isSettingsFamily) return false
        if (DATE_TIME_CLASS_HINTS.any { cls.contains(it) }) return true

        val distinctMatches = DATE_TIME_TEXT_SIGNALS.count { signal ->
            normalizedTexts.any { line -> line == signal || line.contains(signal) }
        }
        // Require >= 2 distinct date/time labels to avoid false positives on generic Settings home
        return distinctMatches >= 2 ||
            (joinedText.contains("set time") && joinedText.contains("set date"))
    }

    private fun isUninstallDialog(pkg: String, cls: String, joinedText: String): Boolean {
        val isInstaller = PACKAGE_INSTALLER_HINTS.any { pkg.contains(it) || cls.contains(it) }
        val hasUninstallPrompt = UNINSTALL_TEXT_SIGNALS.any { joinedText.contains(it) }
        if (isInstaller && hasUninstallPrompt) return true

        // Launcher or SystemUI uninstall confirmation popup
        return (joinedText.contains("do you want to uninstall") ||
            joinedText.contains("uninstall this app")) &&
            hasUninstallPrompt
    }

    private fun isDeviceAdminDeactivation(
        cls: String,
        joinedText: String,
        isDeviceAdminActive: Boolean,
    ): Boolean {
        val looksLikeDeviceAdmin = DEVICE_ADMIN_CLASS_HINTS.any { cls.contains(it) } ||
            DEVICE_ADMIN_TEXT_SIGNALS.any { joinedText.contains(it) }
        if (!looksLikeDeviceAdmin) return false

        val hasDeactivateAction = joinedText.contains("deactivate") ||
            joinedText.contains("remove active admin") ||
            joinedText.contains("uninstall")

        // If Device Admin is NOT yet active and there is no deactivate prompt, allow first-time setup!
        if (!isDeviceAdminActive && !hasDeactivateAction) return false

        // If Device Admin IS active, opening DeviceAdminAdd or seeing deactivate labels is a tamper attempt
        val isOnlyListWithoutDeactivate = cls.contains("deviceadminsettings") && !hasDeactivateAction
        return !isOnlyListWithoutDeactivate
    }

    private fun isBenignSafeguardSetupScreen(cls: String, joinedText: String): Boolean {
        // Never treat App Info / uninstall / force-stop / deactivate screens as benign setup
        if (
            joinedText.contains("do you want to uninstall") ||
            joinedText.contains("deactivate this device admin") ||
            joinedText.contains("force stop") ||
            joinedText.contains("uninstall") ||
            joinedText.contains("clear storage") ||
            joinedText.contains("clear data")
        ) {
            return false
        }
        return BENIGN_SETUP_CLASS_HINTS.any { cls.contains(it) } ||
            BENIGN_SETUP_TEXT_HINTS.any { joinedText.contains(it) }
    }

    private fun isAccessibilityDisableScreen(
        cls: String,
        normalizedTexts: List<String>,
        joinedText: String,
        isAccessibilityServiceEnabled: Boolean,
    ): Boolean {
        if (!isAccessibilityServiceEnabled) return false

        val hasDetailClass = ACCESSIBILITY_CLASS_HINTS.any { cls.contains(it) }
        val hasDetailSignal = ACCESSIBILITY_DETAIL_TEXT_SIGNALS.any { signal ->
            normalizedTexts.any { it == signal || it.contains(signal) }
        }
        if (hasDetailClass && (hasDetailSignal || joinedText.contains("accessibility"))) {
            return true
        }
        // Alert dialog confirming "Stop Digital Discipline Coach?" or detail screen toggle
        return joinedText.contains("use digital discipline coach") ||
            joinedText.contains("stop digital discipline coach") ||
            joinedText.contains("turn off digital discipline coach") ||
            (joinedText.contains("accessibility") && (normalizedTexts.contains("stop") || normalizedTexts.contains("turn off")))
    }

    private fun isAppInfoTamperScreen(cls: String, joinedText: String): Boolean {
        val hasAppInfoClass = APP_INFO_CLASS_HINTS.any { cls.contains(it) }
        val matchedActions = APP_INFO_TAMPER_ACTIONS.count { joinedText.contains(it) }
        return (hasAppInfoClass && matchedActions >= 1) || matchedActions >= 2
    }
}
