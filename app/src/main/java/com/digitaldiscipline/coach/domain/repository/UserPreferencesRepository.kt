package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Local persistence contract for lightweight key-value user preferences stored in DataStore.
 */
interface UserPreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun getPreferences(): UserPreferences
    suspend fun setThemePreference(themePreference: AppThemePreference)
    suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setDetectionEventRetentionDays(retentionDays: Int)
    suspend fun setStrictUninstallShieldEnabled(enabled: Boolean)
    suspend fun clearAllPreferences()
}
