package com.digitaldiscipline.coach.presentation.feature.protection

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.EnableProtectionUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.domain.usecase.SetStrictUninstallShieldUseCase
import com.digitaldiscipline.coach.domain.usecase.SyncProtectionCapabilitiesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ProtectionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val utc = ZoneId.of("UTC")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dashboard hides disable option outside window and reveals it on resume inside window`() =
        runTest(testDispatcher) {
            val repo = InMemoryProtectionRepository()
            val inspector = MutableInspector(
                ProtectionPermissionState(
                    isDeviceAdminActive = true,
                    isAccessibilityServiceEnabled = true,
                    isOverlayPermissionGranted = true,
                    isNotificationPermissionGranted = true,
                    isBatteryOptimizationIgnored = false,
                ),
            )
            // Tuesday 12:00 (outside Wednesday window)
            val clock = MutableClock(ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, utc))
            val evalWindow = EvaluateDisableWindowUseCase(
                DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW),
                clock,
            )
            val prefsRepo = InMemoryUserPreferencesRepository()

            val viewModel = ProtectionViewModel(
                observeProtectionStatusUseCase = ObserveProtectionStatusUseCase(repo),
                enableProtectionUseCase = EnableProtectionUseCase(repo, inspector, clock),
                syncProtectionCapabilitiesUseCase = SyncProtectionCapabilitiesUseCase(repo, inspector, clock),
                evaluateDisableWindowUseCase = evalWindow,
                userPreferencesRepository = prefsRepo,
                setStrictUninstallShieldUseCase = SetStrictUninstallShieldUseCase(repo, prefsRepo, evalWindow),
            )
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isProtectionEnabled)
            assertFalse(viewModel.uiState.value.shouldShowDisableOption)
            assertTrue(viewModel.uiState.value.isStrictUninstallShieldEnabled)
            assertFalse(viewModel.uiState.value.isStrictShieldLockedOn)
            assertEquals(SafeguardReadiness.INACTIVE, viewModel.uiState.value.readiness)
            assertEquals(4, viewModel.uiState.value.grantedSafeguardsCount)

            // Enable protection while outside window -> Disable option stays hidden & Strict Shield locks ON
            viewModel.onEnableProtectionClicked()
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isProtectionEnabled)
            assertEquals(SafeguardReadiness.FULLY_PROTECTED, viewModel.uiState.value.readiness)
            assertFalse(viewModel.uiState.value.shouldShowDisableOption)
            assertTrue(viewModel.uiState.value.isStrictShieldLockedOn)

            // Attempting to turn Strict Shield off outside window is rejected
            viewModel.onStrictUninstallShieldToggled(false)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isStrictUninstallShieldEnabled)

            // Advance clock to Wednesday 10:00 + grant battery optimization -> resume unlocks disable & shield toggle!
            clock.current = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, utc)
            inspector.current = inspector.current.copy(isBatteryOptimizationIgnored = true)
            viewModel.refreshCapabilities()
            advanceUntilIdle()

            assertEquals(5, viewModel.uiState.value.grantedSafeguardsCount)
            assertTrue(viewModel.uiState.value.shouldShowDisableOption)
            assertFalse(viewModel.uiState.value.isStrictShieldLockedOn)

            // Inside Wednesday window, Strict Shield can be toggled off cleanly
            viewModel.onStrictUninstallShieldToggled(false)
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isStrictUninstallShieldEnabled)

            // Advance clock to Wednesday 16:00 (exclusive) -> resume hides Disable option again
            clock.current = ZonedDateTime.of(2026, 12, 2, 16, 0, 0, 0, utc)
            viewModel.refreshCapabilities()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.shouldShowDisableOption)
        }

    private class MutableInspector(var current: ProtectionPermissionState) : ProtectionSystemInspector {
        override fun inspectPermissions(): ProtectionPermissionState = current
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryProtectionRepository : ProtectionRepository {
        private val statusFlow = MutableStateFlow(ProtectionStatus())
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = statusFlow
        override suspend fun getProtectionStatus(): ProtectionStatus = statusFlow.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
            statusFlow.value = statusFlow.value.copy(
                isProtectionEnabled = enabled,
                updatedAtEpochMillis = timestampEpochMillis,
            )
        }
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {
            statusFlow.value = statusFlow.value.copy(
                isDeviceAdminActive = isDeviceAdminActive,
                isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
                isVpnProtectionEnabled = isVpnProtectionEnabled,
                updatedAtEpochMillis = timestampEpochMillis,
            )
        }
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = MutableStateFlow(emptyList())
        override suspend fun getDisableHistoryCount(): Int = 0
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long = 1L
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() {}
    }

    private class InMemoryUserPreferencesRepository : UserPreferencesRepository {
        private val flow = MutableStateFlow(UserPreferences())
        override fun observePreferences(): Flow<UserPreferences> = flow
        override suspend fun getPreferences(): UserPreferences = flow.value
        override suspend fun setThemePreference(themePreference: AppThemePreference) {
            flow.value = flow.value.copy(themePreference = themePreference)
        }
        override suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {
            flow.value = flow.value.copy(isProtectionEnabled = enabled)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(onboardingCompleted = completed)
        }
        override suspend fun setDetectionEventRetentionDays(retentionDays: Int) {
            flow.value = flow.value.copy(detectionEventRetentionDays = retentionDays)
        }
        override suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(isStrictUninstallShieldEnabled = enabled)
        }
        override suspend fun clearAllPreferences() {
            flow.value = UserPreferences()
        }
    }
}
