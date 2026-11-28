package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import kotlinx.coroutines.flow.Flow

/**
 * Local persistence contract for protection status and disable history records.
 */
interface ProtectionRepository {
    fun observeProtectionStatus(): Flow<ProtectionStatus>
    suspend fun getProtectionStatus(): ProtectionStatus
    suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long)
    suspend fun updateDeviceCapabilities(
        isDeviceAdminActive: Boolean,
        isAccessibilityServiceEnabled: Boolean,
        isVpnProtectionEnabled: Boolean,
        timestampEpochMillis: Long,
    )
    fun observeDisableHistory(): Flow<List<DisableHistoryRecord>>
    suspend fun getDisableHistoryCount(): Int
    suspend fun recordDisableEvent(record: DisableHistoryRecord): Long
    suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int
    suspend fun clearDisableHistory()
}
