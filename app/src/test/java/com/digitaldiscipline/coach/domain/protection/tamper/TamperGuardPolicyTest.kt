package com.digitaldiscipline.coach.domain.protection.tamper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TamperGuardPolicyTest {

    @Test
    fun `blocks Package Installer uninstall dialog targeting Digital Discipline Coach`() {
        val snapshot = TamperWindowSnapshot(
            packageName = "com.google.android.packageinstaller",
            className = "com.android.packageinstaller.UninstallerActivity",
            visibleTexts = listOf(
                "Digital Discipline Coach",
                "Do you want to uninstall this app?",
                "Cancel",
                "OK",
            ),
        )

        val decision = TamperGuardPolicy.evaluate(
            snapshot = snapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )

        assertTrue(decision.shouldBlock)
        assertEquals(TamperAttemptCategory.UNINSTALL_APP, decision.category)
    }

    @Test
    fun `allows uninstalling unrelated third-party apps`() {
        val snapshot = TamperWindowSnapshot(
            packageName = "com.google.android.packageinstaller",
            className = "com.android.packageinstaller.UninstallerActivity",
            visibleTexts = listOf(
                "Some Other Game",
                "Do you want to uninstall this app?",
                "Cancel",
                "OK",
            ),
        )

        val decision = TamperGuardPolicy.evaluate(
            snapshot = snapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )

        assertFalse(decision.shouldBlock)
    }

    @Test
    fun `blocks Device Admin deactivation when active but allows initial activation`() {
        val activationSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.applications.specialaccess.deviceadmin.DeviceAdminAdd",
            visibleTexts = listOf(
                "Digital Discipline Coach",
                "Activate this device admin app",
                "Cancel",
            ),
            isDeviceAdminActive = false,
        )

        val activationDecision = TamperGuardPolicy.evaluate(
            snapshot = activationSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertFalse(activationDecision.shouldBlock)

        val deactivationSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.applications.specialaccess.deviceadmin.DeviceAdminAdd",
            visibleTexts = listOf(
                "Digital Discipline Coach",
                "Deactivate this device admin app",
                "Cancel",
            ),
            isDeviceAdminActive = true,
        )

        val deactivationDecision = TamperGuardPolicy.evaluate(
            snapshot = deactivationSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertTrue(deactivationDecision.shouldBlock)
        assertEquals(TamperAttemptCategory.DEVICE_ADMIN_DEACTIVATION, deactivationDecision.category)
    }

    @Test
    fun `blocks App Info force-stop and uninstall while allowing Overlay and Battery setup`() {
        val appInfoSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.applications.InstalledAppDetails",
            visibleTexts = listOf(
                "App info",
                "Digital Discipline Coach",
                "Open",
                "Uninstall",
                "Force stop",
                "Notifications",
                "Battery",
            ),
        )

        val appInfoDecision = TamperGuardPolicy.evaluate(
            snapshot = appInfoSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertTrue(appInfoDecision.shouldBlock)
        assertEquals(TamperAttemptCategory.APP_INFO_MODIFICATION, appInfoDecision.category)

        val overlaySetupSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.SubSettings",
            visibleTexts = listOf(
                "Display over other apps",
                "Digital Discipline Coach",
                "Allow display over other apps",
            ),
        )
        val overlayDecision = TamperGuardPolicy.evaluate(
            snapshot = overlaySetupSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertFalse(overlayDecision.shouldBlock)

        val batterySetupSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.fuelgauge.AdvancedPowerUsageDetail",
            visibleTexts = listOf(
                "App battery usage",
                "Digital Discipline Coach",
                "Unrestricted",
                "Optimized",
            ),
        )
        val batteryDecision = TamperGuardPolicy.evaluate(
            snapshot = batterySetupSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertFalse(batteryDecision.shouldBlock)
    }

    @Test
    fun `blocks Accessibility toggle-off screen for Digital Discipline Coach`() {
        val detailSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.SubSettings",
            visibleTexts = listOf(
                "Digital Discipline Coach",
                "Use Digital Discipline Coach",
                "Digital Discipline Coach shortcut",
            ),
            isAccessibilityServiceEnabled = true,
        )

        val decision = TamperGuardPolicy.evaluate(
            snapshot = detailSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertTrue(decision.shouldBlock)
        assertEquals(TamperAttemptCategory.ACCESSIBILITY_DISABLE, decision.category)
    }

    @Test
    fun `blocks System Date and Time settings outside Wednesday window`() {
        val dateTimeSnapshot = TamperWindowSnapshot(
            packageName = "com.android.settings",
            className = "com.android.settings.SubSettings",
            visibleTexts = listOf(
                "Date & time",
                "Set time automatically",
                "Set date",
                "Set time",
                "Time zone",
            ),
        )

        val decision = TamperGuardPolicy.evaluate(
            snapshot = dateTimeSnapshot,
            isProtectionEnabled = true,
            isStrictShieldEnabled = true,
            isWithinDisableWindow = false,
        )
        assertTrue(decision.shouldBlock)
        assertEquals(TamperAttemptCategory.DATE_TIME_SETTINGS, decision.category)
    }

    @Test
    fun `stands down completely during Wednesday disable window or when Protection or Shield is off`() {
        val uninstallSnapshot = TamperWindowSnapshot(
            packageName = "com.miui.packageinstaller",
            className = "com.android.packageinstaller.UninstallerActivity",
            visibleTexts = listOf("Digital Discipline Coach", "Uninstall"),
        )

        assertFalse(
            TamperGuardPolicy.evaluate(
                snapshot = uninstallSnapshot,
                isProtectionEnabled = true,
                isStrictShieldEnabled = true,
                isWithinDisableWindow = true,
            ).shouldBlock,
        )
        assertFalse(
            TamperGuardPolicy.evaluate(
                snapshot = uninstallSnapshot,
                isProtectionEnabled = false,
                isStrictShieldEnabled = true,
                isWithinDisableWindow = false,
            ).shouldBlock,
        )
        assertFalse(
            TamperGuardPolicy.evaluate(
                snapshot = uninstallSnapshot,
                isProtectionEnabled = true,
                isStrictShieldEnabled = false,
                isWithinDisableWindow = false,
            ).shouldBlock,
        )
    }

    @Test
    fun `recognizes major OEM Settings and Package Installer packages while ignoring browsers`() {
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.android.settings"))
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.samsung.android.lool"))
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.miui.securitycenter"))
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.oplus.safecenter"))
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.iqoo.secure"))
        assertTrue(TamperGuardPolicy.isMonitoredPackage("com.custom.oem.packageinstaller"))
        assertFalse(TamperGuardPolicy.isMonitoredPackage("com.android.chrome"))
        assertFalse(TamperGuardPolicy.isMonitoredPackage("com.digitaldiscipline.coach"))
    }
}
