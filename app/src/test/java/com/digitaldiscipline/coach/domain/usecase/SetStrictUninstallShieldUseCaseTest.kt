package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SetStrictUninstallShieldUseCaseTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `locks disabling outside Wednesday window when protection is active and permits otherwise`() = runTest {
        val protectionRepo = FakeProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val prefsRepo = FakeUserPreferencesRepository(UserPreferences(isStrictUninstallShieldEnabled = true))
        // Tuesday 14:00 (outside Wednesday 10:00–16:00 window)
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 1, 14, 0, 0, 0, utc))
        val evalWindow = EvaluateDisableWindowUseCase(
            DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW),
            clock,
        )
        val useCase = SetStrictUninstallShieldUseCase(protectionRepo, prefsRepo, evalWindow)

        // Turning OFF outside window while Protection is ON -> LockedOutsideWindow
        val lockedResult = useCase(enabled = false)
        assertTrue(lockedResult is StrictShieldUpdateResult.LockedOutsideWindow)
        assertTrue(prefsRepo.getPreferences().isStrictUninstallShieldEnabled)

        // Advance to Wednesday 11:00 -> turning OFF succeeds
        clock.current = ZonedDateTime.of(2026, 12, 2, 11, 0, 0, 0, utc)
        val allowedInsideWindow = useCase(enabled = false)
        assertTrue(allowedInsideWindow is StrictShieldUpdateResult.Updated)
        assertFalse(prefsRepo.getPreferences().isStrictUninstallShieldEnabled)

        // Re-enabling outside window ALWAYS succeeds
        clock.current = ZonedDateTime.of(2026, 12, 3, 9, 0, 0, 0, utc)
        val reEnabled = useCase(enabled = true)
        assertTrue(reEnabled is StrictShieldUpdateResult.Updated)
        assertTrue(prefsRepo.getPreferences().isStrictUninstallShieldEnabled)

        // Turning OFF when Protection is paused succeeds even outside Wednesday window
        protectionRepo.setProtectionEnabled(false, clock.currentTimeMillis())
        val allowedWhenPaused = useCase(enabled = false)
        assertTrue(allowedWhenPaused is StrictShieldUpdateResult.Updated)
        assertFalse(prefsRepo.getPreferences().isStrictUninstallShieldEnabled)
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class FakeProtectionRepository(initial: ProtectionStatus) : ProtectionRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = flow
        override suspend fun getProtectionStatus(): ProtectionStatus = flow.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
            flow.value = flow.value.copy(isProtectionEnabled = enabled, updatedAtEpochMillis = timestampEpochMillis)
        }
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {}
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = MutableStateFlow(emptyList())
        override suspend fun getDisableHistoryCount(): Int = 0
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long = 1L
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() {}
    }

    private class FakeUserPreferencesRepository(initial: UserPreferences) : UserPreferencesRepository {
        private val flow = MutableStateFlow(initial)
        override fun observePreferences(): Flow<UserPreferences> = flow
        override suspend fun getPreferences(): UserPreferences = flow.value
        override suspend fun setThemePreference(themePreference: AppThemePreference) {}
        override suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {}
        override suspend fun setOnboardingCompleted(completed: Boolean) {}
        override suspend fun setDetectionEventRetentionDays(retentionDays: Int) {}
        override suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(isStrictUninstallShieldEnabled = enabled)
        }
        override suspend fun clearAllPreferences() { flow.value = UserPreferences() }
    }
}
