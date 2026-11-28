package com.digitaldiscipline.coach.data.repository

import com.digitaldiscipline.coach.data.local.preferences.UserPreferencesDataSource
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UserPreferencesRepositoryImpl @Inject constructor(
    private val dataSource: UserPreferencesDataSource,
) : UserPreferencesRepository {

    override fun observePreferences(): Flow<UserPreferences> = dataSource.preferencesFlow

    override suspend fun getPreferences(): UserPreferences = dataSource.getPreferences()

    override suspend fun setThemePreference(themePreference: AppThemePreference) {
        dataSource.setThemePreference(themePreference)
    }

    override suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {
        dataSource.setProtectionEnabledFlag(enabled, timestampEpochMillis)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataSource.setOnboardingCompleted(completed)
    }

    override suspend fun setDetectionEventRetentionDays(retentionDays: Int) {
        dataSource.setDetectionEventRetentionDays(retentionDays)
    }

    override suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
        dataSource.setStrictUninstallShieldEnabled(enabled)
    }

    override suspend fun clearAllPreferences() {
        dataSource.clearAll()
    }
}
