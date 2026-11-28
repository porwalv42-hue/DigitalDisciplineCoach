package com.digitaldiscipline.coach.protection.permission

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
import com.digitaldiscipline.coach.protection.admin.CoachDeviceAdminReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android 12–16 (API 31–36) safeguard permission inspector and system settings intent factory.
 *
 * Uses only official, non-root Android APIs for Device Admin, Accessibility Service,
 * Overlay permission, Notifications (API 33+), and Battery optimization settings.
 */
@Singleton
class AndroidProtectionPermissionManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : ProtectionSystemInspector {

    override fun inspectPermissions(): ProtectionPermissionState = ProtectionPermissionState(
        isDeviceAdminActive = isDeviceAdminActive(),
        isAccessibilityServiceEnabled = isAccessibilityServiceEnabled(),
        isOverlayPermissionGranted = isOverlayPermissionGranted(),
        isNotificationPermissionGranted = isNotificationPermissionGranted(),
        isBatteryOptimizationIgnored = isBatteryOptimizationIgnored(),
    )

    fun isDeviceAdminActive(): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return runCatching {
            dpm.isAdminActive(CoachDeviceAdminReceiver.componentName(context))
        }.getOrDefault(false)
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (CoachAccessibilityService.isServiceConnected.value) return true

        val component = CoachAccessibilityService.componentName(context)
        val fullName = component.flattenToString()
        val shortName = component.flattenToShortString()
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        }.getOrNull().orEmpty()

        return isAccessibilityComponentListed(
            enabledServicesSetting = enabledServices,
            fullComponentName = fullName,
            shortComponentName = shortName,
        )
    }

    fun isOverlayPermissionGranted(): Boolean = runCatching {
        Settings.canDrawOverlays(context)
    }.getOrDefault(false)

    fun isNotificationPermissionGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isBatteryOptimizationIgnored(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return runCatching {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
    }

    fun createDeviceAdminActivationIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                CoachDeviceAdminReceiver.componentName(context),
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_activation_explanation),
            )
        }

    fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun createOverlayPermissionIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )

    fun createBatteryOptimizationSettingsIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun createAppNotificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    companion object {
        fun isAccessibilityComponentListed(
            enabledServicesSetting: String,
            fullComponentName: String,
            shortComponentName: String,
        ): Boolean {
            if (enabledServicesSetting.isBlank()) return false
            return enabledServicesSetting
                .split(':')
                .any { entry ->
                    entry.equals(fullComponentName, ignoreCase = true) ||
                        entry.equals(shortComponentName, ignoreCase = true)
                }
        }
    }
}
