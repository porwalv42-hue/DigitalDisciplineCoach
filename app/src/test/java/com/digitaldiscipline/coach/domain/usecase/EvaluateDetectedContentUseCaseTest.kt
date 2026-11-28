package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.detection.BlacklistDomainDetector
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.DetectionCandidate
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistConfig
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import com.digitaldiscipline.coach.domain.detection.InterventionTrigger
import com.digitaldiscipline.coach.domain.detection.TriggeredIntervention
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class EvaluateDetectedContentUseCaseTest {

    private val utc = ZoneId.of("UTC")
    private val fixedNow = ZonedDateTime.of(2026, 11, 28, 12, 0, 0, 0, utc)

    @Test
    fun `skips evaluation and logging when protection mode is paused`() = runTest {
        val protectionRepo = FakeProtectionRepository(ProtectionStatus(isProtectionEnabled = false))
        val eventRepo = FakeDetectedEventRepository()
        val triggered = mutableListOf<TriggeredIntervention>()
        val useCase = createUseCase(protectionRepo, eventRepo, triggered)

        val decision = useCase(
            DetectionCandidate(
                rawUrlOrHost = "https://adult-test.invalid/secret?token=123",
                source = DetectionSource.ACCESSIBILITY,
                observedAtEpochMillis = fixedNow.toInstant().toEpochMilli(),
            ),
        )

        assertFalse(decision.shouldIntervene)
        assertEquals(0, eventRepo.getEventCount())
        assertTrue(triggered.isEmpty())
    }

    @Test
    fun `records sanitized host only prunes old records and triggers intervention when protection is enabled`() =
        runTest {
            val protectionRepo = FakeProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
            val eventRepo = FakeDetectedEventRepository()
            val triggered = mutableListOf<TriggeredIntervention>()
            val useCase = createUseCase(protectionRepo, eventRepo, triggered)

            val decision = useCase(
                DetectionCandidate(
                    rawUrlOrHost = "https://user:pass@www.adult-test.invalid/private/path?q=secret#frag",
                    source = DetectionSource.ACCESSIBILITY,
                    browserPackageName = "com.android.chrome",
                    observedAtEpochMillis = fixedNow.toInstant().toEpochMilli(),
                ),
            )

            assertTrue(decision.shouldIntervene)
            assertEquals("adult-test.invalid", decision.sanitizedDomain)
            assertEquals(1, eventRepo.recorded.size)
            assertEquals("adult-test.invalid", eventRepo.recorded.first().matchedDomain)
            assertTrue(eventRepo.lastPruneCutoffMillis != null)
            assertEquals(1, triggered.size)
            assertEquals(1L, triggered.first().eventId)
        }

    private fun createUseCase(
        protectionRepo: ProtectionRepository,
        eventRepo: FakeDetectedEventRepository,
        triggered: MutableList<TriggeredIntervention>,
    ): EvaluateDetectedContentUseCase {
        val blacklistProvider = object : DomainBlacklistProvider {
            override fun getConfig(): DomainBlacklistConfig = DomainBlacklistConfig(
                blockedDomains = setOf("adult-test.invalid"),
            )
        }
        val engine = ContentDetectionEngine(
            blacklistProvider = blacklistProvider,
            detectors = listOf(BlacklistDomainDetector(blacklistProvider)),
        )
        val clock = object : ClockProvider {
            override fun zoneId(): ZoneId = utc
            override fun now(): ZonedDateTime = fixedNow
            override fun today(): LocalDate = fixedNow.toLocalDate()
            override fun currentTimeMillis(): Long = fixedNow.toInstant().toEpochMilli()
        }
        return EvaluateDetectedContentUseCase(
            protectionRepository = protectionRepo,
            detectionEngine = engine,
            detectedEventRepository = eventRepo,
            userPreferencesRepository = FakeUserPreferencesRepository(),
            interventionTrigger = object : InterventionTrigger {
                override fun onContentDetected(intervention: TriggeredIntervention) {
                    triggered += intervention
                }
            },
            clockProvider = clock,
        )
    }

    private class FakeProtectionRepository(initial: ProtectionStatus) : ProtectionRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = flow
        override suspend fun getProtectionStatus(): ProtectionStatus = flow.value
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

    private class FakeDetectedEventRepository : DetectedEventRepository {
        val recorded = mutableListOf<DetectedContentEvent>()
        var lastPruneCutoffMillis: Long? = null
        override fun observeRecentEvents(limit: Int): Flow<List<DetectedContentEvent>> =
            MutableStateFlow(recorded.toList())
        override suspend fun getEventCount(): Int = recorded.size
        override suspend fun recordDetectedEvent(event: DetectedContentEvent): Long {
            val id = recorded.size + 1L
            recorded += event.copy(id = id)
            return id
        }
        override suspend fun pruneEventsOlderThan(cutoffEpochMillis: Long): Int {
            lastPruneCutoffMillis = cutoffEpochMillis
            return 0
        }
        override suspend fun clearAllEvents() { recorded.clear() }
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val flow = MutableStateFlow(UserPreferences())
        override fun observePreferences(): Flow<UserPreferences> = flow
        override suspend fun getPreferences(): UserPreferences = flow.value
        override suspend fun setThemePreference(themePreference: AppThemePreference) {}
        override suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {}
        override suspend fun setOnboardingCompleted(completed: Boolean) {}
        override suspend fun setDetectionEventRetentionDays(days: Int) {}
        override suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(isStrictUninstallShieldEnabled = enabled)
        }
        override suspend fun clearAllPreferences() {}
    }
}
