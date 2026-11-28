package com.digitaldiscipline.coach.data.repository

import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.data.local.db.dao.DisableHistoryDao
import com.digitaldiscipline.coach.data.local.db.dao.ProtectionStateDao
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import com.digitaldiscipline.coach.data.local.preferences.UserPreferencesDataSource
import com.digitaldiscipline.coach.data.mapper.toDomain
import com.digitaldiscipline.coach.data.mapper.toEntity
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Coordinates local persistence of protection state (Room + fast-read DataStore mirror)
 * and disable audit history (Room).
 */
class ProtectionRepositoryImpl @Inject constructor(
    private val protectionStateDao: ProtectionStateDao,
    private val disableHistoryDao: DisableHistoryDao,
    private val userPreferencesDataSource: UserPreferencesDataSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ProtectionRepository {

    override fun observeProtectionStatus(): Flow<ProtectionStatus> =
        protectionStateDao.observeProtectionState(ProtectionStateEntity.SINGLETON_ID)
            .map { entity -> entity?.toDomain() ?: ProtectionStatus() }

    override suspend fun getProtectionStatus(): ProtectionStatus = withContext(ioDispatcher) {
        protectionStateDao.getProtectionState(ProtectionStateEntity.SINGLETON_ID)?.toDomain()
            ?: ProtectionStatus()
    }

    override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
        withContext(ioDispatcher) {
            val existing = protectionStateDao
                .getProtectionState(ProtectionStateEntity.SINGLETON_ID)
                ?.toDomain()
                ?: ProtectionStatus()

            val updated = existing.copy(
                isProtectionEnabled = enabled,
                enabledAtEpochMillis = if (enabled) timestampEpochMillis else existing.enabledAtEpochMillis,
                lastDisabledAtEpochMillis = if (!enabled) timestampEpochMillis else existing.lastDisabledAtEpochMillis,
                updatedAtEpochMillis = timestampEpochMillis,
            )
            protectionStateDao.upsert(updated.toEntity())
            userPreferencesDataSource.setProtectionEnabledFlag(
                enabled = enabled,
                timestampEpochMillis = timestampEpochMillis,
            )
        }
    }

    override suspend fun updateDeviceCapabilities(
        isDeviceAdminActive: Boolean,
        isAccessibilityServiceEnabled: Boolean,
        isVpnProtectionEnabled: Boolean,
        timestampEpochMillis: Long,
    ) {
        withContext(ioDispatcher) {
            val existing = protectionStateDao
                .getProtectionState(ProtectionStateEntity.SINGLETON_ID)
                ?.toDomain()
                ?: ProtectionStatus()

            val updated = existing.copy(
                isDeviceAdminActive = isDeviceAdminActive,
                isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
                isVpnProtectionEnabled = isVpnProtectionEnabled,
                updatedAtEpochMillis = timestampEpochMillis,
            )
            protectionStateDao.upsert(updated.toEntity())
        }
    }

    override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> =
        disableHistoryDao.observeAllDescending().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDisableHistoryCount(): Int = withContext(ioDispatcher) {
        disableHistoryDao.getCount()
    }

    override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long = withContext(ioDispatcher) {
        disableHistoryDao.insert(record.toEntity())
    }

    override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int =
        withContext(ioDispatcher) {
            disableHistoryDao.deleteOlderThan(cutoffEpochMillis)
        }

    override suspend fun clearDisableHistory() {
        withContext(ioDispatcher) {
            disableHistoryDao.deleteAll()
        }
    }
}
