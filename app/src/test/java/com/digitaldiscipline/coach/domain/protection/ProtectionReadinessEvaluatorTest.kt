package com.digitaldiscipline.coach.domain.protection

import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.protection.permission.AndroidProtectionPermissionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionReadinessEvaluatorTest {

    @Test
    fun `readiness resolves across inactive setup required partially active and fully protected`() {
        assertEquals(
            SafeguardReadiness.INACTIVE,
            ProtectionReadinessEvaluator.evaluate(
                status = ProtectionStatus(isProtectionEnabled = false),
                permissions = ProtectionPermissionState(
                    isDeviceAdminActive = true,
                    isAccessibilityServiceEnabled = true,
                    isOverlayPermissionGranted = true,
                    isNotificationPermissionGranted = true,
                ),
            ),
        )

        assertEquals(
            SafeguardReadiness.SETUP_REQUIRED,
            ProtectionReadinessEvaluator.evaluate(
                status = ProtectionStatus(isProtectionEnabled = true),
                permissions = ProtectionPermissionState(
                    isDeviceAdminActive = true,
                    isAccessibilityServiceEnabled = false,
                ),
            ),
        )

        assertEquals(
            SafeguardReadiness.PARTIALLY_ACTIVE,
            ProtectionReadinessEvaluator.evaluate(
                status = ProtectionStatus(isProtectionEnabled = true),
                permissions = ProtectionPermissionState(
                    isDeviceAdminActive = false,
                    isAccessibilityServiceEnabled = true,
                    isOverlayPermissionGranted = true,
                    isNotificationPermissionGranted = true,
                ),
            ),
        )

        val fullPermissions = ProtectionPermissionState(
            isDeviceAdminActive = true,
            isAccessibilityServiceEnabled = true,
            isOverlayPermissionGranted = true,
            isNotificationPermissionGranted = true,
            isBatteryOptimizationIgnored = true,
        )
        assertEquals(5, fullPermissions.grantedCount)
        assertTrue(fullPermissions.coreSafeguardsReady)
        assertEquals(
            SafeguardReadiness.FULLY_PROTECTED,
            ProtectionReadinessEvaluator.evaluate(
                status = ProtectionStatus(isProtectionEnabled = true),
                permissions = fullPermissions,
            ),
        )
    }

    @Test
    fun `accessibility setting parser matches both full and short component strings`() {
        val full = "com.digitaldiscipline.coach/com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService"
        val short = "com.digitaldiscipline.coach/.protection.accessibility.CoachAccessibilityService"

        assertTrue(
            AndroidProtectionPermissionManager.isAccessibilityComponentListed(
                enabledServicesSetting = "com.other/.Service:$full",
                fullComponentName = full,
                shortComponentName = short,
            ),
        )
        assertTrue(
            AndroidProtectionPermissionManager.isAccessibilityComponentListed(
                enabledServicesSetting = short,
                fullComponentName = full,
                shortComponentName = short,
            ),
        )
        assertFalse(
            AndroidProtectionPermissionManager.isAccessibilityComponentListed(
                enabledServicesSetting = "com.other/.Service",
                fullComponentName = full,
                shortComponentName = short,
            ),
        )
        assertFalse(
            AndroidProtectionPermissionManager.isAccessibilityComponentListed(
                enabledServicesSetting = "",
                fullComponentName = full,
                shortComponentName = short,
            ),
        )
    }
}
