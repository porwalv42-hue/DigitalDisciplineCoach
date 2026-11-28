package com.digitaldiscipline.coach.data.local.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.UserPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class UserPreferencesDataSourceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `preferences persist across reads clamp retention days and reset on clearAll`() = runTest {
        val preferencesFile = File(tempFolder.newFolder(), "ddc_test.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { preferencesFile },
        )
        val dataSource = UserPreferencesDataSource(dataStore)

        // Default values
        val initial = dataSource.getPreferences()
        assertEquals(AppThemePreference.SYSTEM, initial.themePreference)
        assertFalse(initial.isProtectionEnabled)
        assertNull(initial.protectionEnabledAtEpochMillis)
        assertFalse(initial.onboardingCompleted)
        assertEquals(UserPreferences.DEFAULT_DETECTION_RETENTION_DAYS, initial.detectionEventRetentionDays)
        assertTrue(initial.isStrictUninstallShieldEnabled)

        // Write updates
        dataSource.setThemePreference(AppThemePreference.DARK)
        dataSource.setProtectionEnabledFlag(enabled = true, timestampEpochMillis = 1_000L)
        dataSource.setOnboardingCompleted(true)
        dataSource.setDetectionEventRetentionDays(365) // should clamp to MAX (90)
        dataSource.setStrictUninstallShieldEnabled(false)

        val updated = dataSource.getPreferences()
        assertEquals(AppThemePreference.DARK, updated.themePreference)
        assertTrue(updated.isProtectionEnabled)
        assertEquals(1_000L, updated.protectionEnabledAtEpochMillis)
        assertTrue(updated.onboardingCompleted)
        assertEquals(UserPreferences.MAX_DETECTION_RETENTION_DAYS, updated.detectionEventRetentionDays)
        assertFalse(updated.isStrictUninstallShieldEnabled)

        // Disable preserves enabledAt and sets lastDisabledAt
        dataSource.setProtectionEnabledFlag(enabled = false, timestampEpochMillis = 2_000L)
        dataSource.setDetectionEventRetentionDays(0) // should clamp to MIN (1)
        val disabled = dataSource.getPreferences()
        assertFalse(disabled.isProtectionEnabled)
        assertEquals(1_000L, disabled.protectionEnabledAtEpochMillis)
        assertEquals(2_000L, disabled.lastDisabledAtEpochMillis)
        assertEquals(UserPreferences.MIN_DETECTION_RETENTION_DAYS, disabled.detectionEventRetentionDays)

        // Clear restores clean defaults
        dataSource.clearAll()
        val cleared = dataSource.getPreferences()
        assertEquals(UserPreferences(), cleared)
    }
}
