package com.digitaldiscipline.coach.protection.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.digitaldiscipline.coach.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android Device Admin receiver providing intentional uninstall friction without
 * requiring root access or intrusive wipe/password policies.
 */
class CoachDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        _lastKnownAdminActive.value = true
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return context.getString(R.string.device_admin_disable_warning)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        _lastKnownAdminActive.value = false
    }

    companion object {
        private val _lastKnownAdminActive = MutableStateFlow(false)
        val lastKnownAdminActive: StateFlow<Boolean> = _lastKnownAdminActive.asStateFlow()

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, CoachDeviceAdminReceiver::class.java)
    }
}
