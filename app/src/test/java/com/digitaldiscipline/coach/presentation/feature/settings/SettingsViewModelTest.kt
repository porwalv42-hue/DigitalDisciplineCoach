package com.digitaldiscipline.coach.presentation.feature.settings

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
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
class SettingsViewModelTest {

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
    fun `uiState exposes build metadata protection state and live resume disable window`() = runTest(testDispatcher) {
        val expected = AppBuildInfo(
            versionName = "0.1.0",
            versionCode = 1,
            minSdk = 31,
            targetSdk = 36,
            deviceSdk = 36,
            isDebugBuild = false,
        )
        val appInfoRepo = object : AppInfoRepository {
            override fun getAppBuildInfo(): AppBuildInfo = expected
        }
        val statusFlow = MutableStateFlow(ProtectionStatus(isProtectionEnabled = false))
        val protectionRepo = FakeProtectionRepository(statusFlow)
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, utc)) // Tuesday
        val evalWindow = EvaluateDisableWindowUseCase(
            DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW),
            clock,
        )

        val viewModel = SettingsViewModel(
            getAppBuildInfoUseCase = GetAppBuildInfoUseCase(appInfoRepo),
            observeProtectionStatusUseCase = ObserveProtectionStatusUseCase(protectionRepo),
            evaluateDisableWindowUseCase = evalWindow,
        )
        advanceUntilIdle()

        assertEquals(
            SettingsUiState(buildInfo = expected, isProtectionEnabled = false, isDisableWindowOpen = false),
            viewModel.uiState.value,
        )

        statusFlow.value = ProtectionStatus(isProtectionEnabled = true)
        clock.current = ZonedDateTime.of(2026, 12, 2, 11, 0, 0, 0, utc) // Wednesday 11:00
        viewModel.refreshOnResume()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isProtectionEnabled)
        assertTrue(viewModel.uiState.value.isDisableWindowOpen)

        clock.current = ZonedDateTime.of(2026, 12, 2, 16, 0, 0, 0, utc) // Wednesday 16:00
        viewModel.refreshOnResume()
        assertFalse(viewModel.uiState.value.isDisableWindowOpen)
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class FakeProtectionRepository(
        private val statusFlow: MutableStateFlow<ProtectionStatus>,
    ) : ProtectionRepository {
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = statusFlow
        override suspend fun getProtectionStatus(): ProtectionStatus = statusFlow.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {}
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
}
