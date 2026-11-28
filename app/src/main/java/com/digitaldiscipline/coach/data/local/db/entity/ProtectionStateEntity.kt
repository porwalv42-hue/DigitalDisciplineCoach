package com.digitaldiscipline.coach.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Singleton-row Room table storing local protection mode state and device safeguard flags.
 */
@Entity(tableName = "protection_state")
data class ProtectionStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "is_protection_enabled")
    val isProtectionEnabled: Boolean = false,
    @ColumnInfo(name = "enabled_at_epoch_millis")
    val enabledAtEpochMillis: Long? = null,
    @ColumnInfo(name = "last_disabled_at_epoch_millis")
    val lastDisabledAtEpochMillis: Long? = null,
    @ColumnInfo(name = "is_device_admin_active")
    val isDeviceAdminActive: Boolean = false,
    @ColumnInfo(name = "is_accessibility_service_enabled")
    val isAccessibilityServiceEnabled: Boolean = false,
    @ColumnInfo(name = "is_vpn_protection_enabled")
    val isVpnProtectionEnabled: Boolean = false,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long = 0L,
) {
    companion object {
        const val SINGLETON_ID: Int = 1
    }
}
