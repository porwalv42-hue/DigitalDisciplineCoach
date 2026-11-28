package com.digitaldiscipline.coach.presentation.feature.detection

import com.digitaldiscipline.coach.domain.detection.BlacklistDomainDetector
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.DetectionRuntimeInspector
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistConfig
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import com.digitaldiscipline.coach.domain.detection.KnownBrowserRegistry
import com.digitaldiscipline.coach.domain.detection.NoOpAiContentClassifier
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.usecase.ClearDetectedEventsUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveDetectionOverviewUseCase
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

@OptIn(ExperimentalCoroutinesApi::class)
class DetectionStatusViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exposes live detection layer telemetry and clears local detection log`() = runTest(testDispatcher) {
        val eventFlow = MutableStateFlow(
            listOf(
                DetectedContentEvent(
                    id = 1L,
                    detectedAtEpochMillis = 1_764_300_000_000L,
                    detectedLocalDate = LocalDate.of(2026, 11, 28),
                    matchedDomain = "adult-test.invalid",
                    source = DetectionSource.ACCESSIBILITY,
                    interventionShown = true,
                ),
            ),
        )
        val eventRepo = object : DetectedEventRepository {
            override fun observeRecentEvents(limit: Int): Flow<List<DetectedContentEvent>> = eventFlow
            override suspend fun getEventCount(): Int = eventFlow.value.size
            override suspend fun recordDetectedEvent(event: DetectedContentEvent): Long = 1L
            override suspend fun pruneEventsOlderThan(cutoffEpochMillis: Long): Int = 0
            override suspend fun clearAllEvents() { eventFlow.value = emptyList() }
        }
        val protectionRepo = object : ProtectionRepository {
            private val status = MutableStateFlow(ProtectionStatus(isProtectionEnabled = true))
            override fun observeProtectionStatus(): Flow<ProtectionStatus> = status
            override suspend fun getProtectionStatus(): ProtectionStatus = status.value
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
        val blacklistProvider = object : DomainBlacklistProvider {
            override fun getConfig(): DomainBlacklistConfig = DomainBlacklistConfig(
                blockedDomains = setOf("adult-test.invalid", "blocked-demo.invalid"),
                allowlistedDomains = setOf("nih.gov"),
                blockedUrlKeywords = setOf("porn", "xxx"),
            )
        }
        val runtimeInspector = object : DetectionRuntimeInspector {
            override fun observeAccessibilityConnected(): Flow<Boolean> = MutableStateFlow(true)
            override fun observeVpnRunning(): Flow<Boolean> = MutableStateFlow(false)
        }

        val observeOverview = ObserveDetectionOverviewUseCase(
            protectionRepository = protectionRepo,
            detectedEventRepository = eventRepo,
            blacklistProvider = blacklistProvider,
            browserRegistry = KnownBrowserRegistry(),
            detectionEngine = ContentDetectionEngine(
                blacklistProvider = blacklistProvider,
                detectors = listOf(BlacklistDomainDetector(blacklistProvider)),
            ),
            aiContentClassifier = NoOpAiContentClassifier(),
            runtimeInspector = runtimeInspector,
        )
        val viewModel = DetectionStatusViewModel(
            observeDetectionOverviewUseCase = observeOverview,
            clearDetectedEventsUseCase = ClearDetectedEventsUseCase(eventRepo),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.overview.isProtectionEnabled)
        assertTrue(state.overview.isAccessibilityConnected)
        assertFalse(state.overview.isVpnActive)
        assertEquals(2, state.overview.blockedDomainCount)
        assertEquals(1, state.overview.allowlistedDomainCount)
        assertEquals(2, state.overview.keywordRuleCount)
        assertEquals(1, state.overview.recentEvents.size)

        viewModel.onClearLocalEventsClicked()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.overview.recentEvents.isEmpty())
    }
}
