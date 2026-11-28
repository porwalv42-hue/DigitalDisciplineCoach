package com.digitaldiscipline.coach.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local-only DataStore preferences wrapper with safe IO recovery and bounded value validation.
 */
@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map(::mapPreferences)

    suspend fun getPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun setThemePreference(themePreference: AppThemePreference) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = themePreference.name
        }
    }

    suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.PROTECTION_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.PROTECTION_ENABLED_AT_MILLIS] = timestampEpochMillis
            } else {
                prefs[Keys.LAST_DISABLED_AT_MILLIS] = timestampEpochMillis
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setDetectionEventRetentionDays(retentionDays: Int) {
        val bounded = retentionDays.coerceIn(
            UserPreferences.MIN_DETECTION_RETENTION_DAYS,
            UserPreferences.MAX_DETECTION_RETENTION_DAYS,
        )
        dataStore.edit { prefs ->
            prefs[Keys.DETECTION_RETENTION_DAYS] = bounded
        }
    }

    suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.STRICT_UNINSTALL_SHIELD_ENABLED] = enabled
        }
    }

    suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences {
        val rawTheme = prefs[Keys.THEME_PREFERENCE]
        val theme = AppThemePreference.entries.firstOrNull { it.name == rawTheme }
            ?: AppThemePreference.SYSTEM

        val rawRetention = prefs[Keys.DETECTION_RETENTION_DAYS]
            ?: UserPreferences.DEFAULT_DETECTION_RETENTION_DAYS
        val retentionDays = rawRetention.coerceIn(
            UserPreferences.MIN_DETECTION_RETENTION_DAYS,
            UserPreferences.MAX_DETECTION_RETENTION_DAYS,
        )

        return UserPreferences(
            themePreference = theme,
            isProtectionEnabled = prefs[Keys.PROTECTION_ENABLED] ?: false,
            protectionEnabledAtEpochMillis = prefs[Keys.PROTECTION_ENABLED_AT_MILLIS],
            lastDisabledAtEpochMillis = prefs[Keys.LAST_DISABLED_AT_MILLIS],
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            detectionEventRetentionDays = retentionDays,
            isStrictUninstallShieldEnabled = prefs[Keys.STRICT_UNINSTALL_SHIELD_ENABLED] ?: true,
        )
    }

    private object Keys {
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val PROTECTION_ENABLED_AT_MILLIS = longPreferencesKey("protection_enabled_at_millis")
        val LAST_DISABLED_AT_MILLIS = longPreferencesKey("last_disabled_at_millis")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DETECTION_RETENTION_DAYS = intPreferencesKey("detection_retention_days")
        val STRICT_UNINSTALL_SHIELD_ENABLED = booleanPreferencesKey("strict_uninstall_shield_enabled")
    }
}
