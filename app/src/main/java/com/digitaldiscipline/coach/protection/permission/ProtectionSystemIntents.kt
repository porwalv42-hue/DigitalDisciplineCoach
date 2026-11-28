package com.digitaldiscipline.coach.protection.permission

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.protection.admin.CoachDeviceAdminReceiver

/**
 * Stateless Android system settings intent helpers used by the Protection Dashboard UI.
 */
object ProtectionSystemIntents {

    fun openDeviceAdminActivation(context: Context): Boolean = launchSafely(
        context = context,
        intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                CoachDeviceAdminReceiver.componentName(context),
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_activation_explanation),
            )
        },
    )

    fun openAccessibilitySettings(context: Context): Boolean = launchSafely(
        context = context,
        intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
    )

    fun openOverlayPermissionSettings(context: Context): Boolean = launchSafely(
        context = context,
        intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ),
    )

    fun openNotificationSettings(context: Context): Boolean = launchSafely(
        context = context,
        intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        },
    )

    fun openBatteryOptimizationSettings(context: Context): Boolean = launchSafely(
        context = context,
        intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
    )

    private fun launchSafely(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
