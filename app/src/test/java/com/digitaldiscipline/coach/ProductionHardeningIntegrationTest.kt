package com.digitaldiscipline.coach

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.data.local.detection.BlacklistConfigParser
import com.digitaldiscipline.coach.data.local.quotes.QuoteCatalogParser
import com.digitaldiscipline.coach.domain.detection.AiClassifierContentDetector
import com.digitaldiscipline.coach.domain.detection.BlacklistDomainDetector
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.DetectionCandidate
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistConfig
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import com.digitaldiscipline.coach.domain.detection.InterventionTrigger
import com.digitaldiscipline.coach.domain.detection.NoOpAiContentClassifier
import com.digitaldiscipline.coach.domain.detection.TriggeredIntervention
import com.digitaldiscipline.coach.domain.detection.UrlKeywordDetector
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.domain.protection.tamper.TamperGuardPolicy
import com.digitaldiscipline.coach.domain.protection.tamper.TamperWindowSnapshot
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.CompleteProtectionDisableUseCase
import com.digitaldiscipline.coach.domain.usecase.DisableProtectionOutcome
import com.digitaldiscipline.coach.domain.usecase.EnsureQuotesSeededUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDailyStreakUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDetectedContentUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.domain.usecase.PrepareInterventionContentUseCase
import com.digitaldiscipline.coach.domain.usecase.RecordStreakRelapseUseCase
import com.digitaldiscipline.coach.domain.usecase.SetStrictUninstallShieldUseCase
import com.digitaldiscipline.coach.domain.usecase.StrictShieldUpdateResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * End-to-end production hardening integration suite exercising the real bundled
 * resource catalogs (`quotes_catalog.json` and `domain_blacklist.json`) across
 * Quotes -> Streak -> Protection -> Detection -> Intervention -> Strict Uninstall Shield ->
 * Wednesday Disable Window -> 3-Step Disable Flow.
 */
class ProductionHardeningIntegrationTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `full production lifecycle enforces detection, streak rules, uninstall shield, and Wednesday disable flow`() =
        runTest {
            val quotesFile = resolveRawResource("quotes_catalog.json")
            val blacklistFile = resolveRawResource("domain_blacklist.json")

            val bundledQuotes = QuoteCatalogParser.parse(quotesFile.readText())
            val bundledBlacklist = BlacklistConfigParser.parse(blacklistFile.readText())

            // 1. Validate bundled production resource invariants
            assertEquals(100, bundledQuotes.size)
            assertEquals(5, bundledQuotes.map { it.category }.toSet().size)
            assertTrue(bundledBlacklist.normalizedBlockedDomains.size >= 1_000)
            assertTrue("adult-test.invalid" in bundledBlacklist.normalizedBlockedDomains)
            assertTrue("wikipedia.org" in bundledBlacklist.normalizedAllowlistedDomains)

            // 2. Wire end-to-end domain repositories & use cases
            val clock = MutableClock(ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, utc)) // Tuesday 12:00
            val quoteRepo = InMemoryQuoteRepository()
            val streakRepo = InMemoryStreakRepository()
            val protectionRepo = InMemoryProtectionRepository()
            val detectedRepo = InMemoryDetectedEventRepository()
            val prefsRepo = InMemoryUserPreferencesRepository()
            val triggered = mutableListOf<TriggeredIntervention>()

            val ensureSeeded = EnsureQuotesSeededUseCase(
                quoteRepository = quoteRepo,
                quoteCatalogProvider = object : QuoteCatalogProvider {
                    override suspend fun loadBundledQuotes(): List<Quote> = bundledQuotes
                },
            )
            val getRandomQuote = GetRandomQuoteUseCase(ensureSeeded, quoteRepo, clock)
            val evalStreak = EvaluateDailyStreakUseCase(streakRepo, protectionRepo, clock)
            val recordRelapse = RecordStreakRelapseUseCase(streakRepo, clock)
            val evalWindow = EvaluateDisableWindowUseCase(
                DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW),
                clock,
            )
            val completeDisable = CompleteProtectionDisableUseCase(
                evaluateDisableWindowUseCase = evalWindow,
                protectionRepository = protectionRepo,
                streakRepository = streakRepo,
                recordStreakRelapseUseCase = recordRelapse,
                clockProvider = clock,
            )
            val setStrictShield = SetStrictUninstallShieldUseCase(
                protectionRepository = protectionRepo,
                userPreferencesRepository = prefsRepo,
                evaluateDisableWindowUseCase = evalWindow,
            )

            val blacklistProvider = object : DomainBlacklistProvider {
                override fun getConfig(): DomainBlacklistConfig = bundledBlacklist
            }
            val detectionEngine = ContentDetectionEngine(
                blacklistProvider = blacklistProvider,
                detectors = listOf(
                    BlacklistDomainDetector(blacklistProvider),
                    UrlKeywordDetector(blacklistProvider),
                    AiClassifierContentDetector(NoOpAiContentClassifier()),
                ),
            )
            val evaluateContent = EvaluateDetectedContentUseCase(
                protectionRepository = protectionRepo,
                detectionEngine = detectionEngine,
                detectedEventRepository = detectedRepo,
                userPreferencesRepository = prefsRepo,
                interventionTrigger = object : InterventionTrigger {
                    override fun onContentDetected(intervention: TriggeredIntervention) {
                        triggered += intervention
                    }
                },
                clockProvider = clock,
            )
            val prepareIntervention = PrepareInterventionContentUseCase(getRandomQuote, streakRepo)

            // 3. Enable protection & build a 5-day steady streak
            protectionRepo.setProtectionEnabled(true, clock.currentTimeMillis())
            val day1 = evalStreak()
            assertEquals(1, day1.currentStreakDays)

            clock.current = ZonedDateTime.of(2026, 12, 5, 12, 0, 0, 0, utc) // Saturday (+4 days -> Day 5)
            val day5 = evalStreak()
            assertEquals(5, day5.currentStreakDays)
            assertEquals(5, day5.longestStreakDays)

            // 4. Adult content detection triggers intervention, logs sanitized host ONLY, and NEVER resets streak
            val decision = evaluateContent(
                DetectionCandidate(
                    rawUrlOrHost = "https://www.adult-test.invalid/private/watch?token=secret123",
                    source = DetectionSource.ACCESSIBILITY,
                    browserPackageName = "com.android.chrome",
                    observedAtEpochMillis = clock.currentTimeMillis(),
                ),
            )
            assertTrue(decision.shouldIntervene)
            assertEquals("adult-test.invalid", decision.sanitizedDomain)
            assertEquals(1, triggered.size)
            assertEquals("adult-test.invalid", detectedRepo.events.single().matchedDomain)
            assertEquals(5, streakRepo.getStreakData().currentStreakDays)

            // Prepare full-screen calm intervention payload
            val interventionPayload = prepareIntervention(
                sanitizedDomain = decision.sanitizedDomain,
                source = decision.source,
            )
            assertNotNull(interventionPayload.quote)
            assertEquals(5, interventionPayload.currentStreakDays)
            assertEquals(3, interventionPayload.healthySuggestions.size)
            assertEquals(InterventionReason.ADULT_CONTENT, interventionPayload.reason)

            // Allowlisted health reference remains unblocked even with explicit terms in path
            val allowDecision = evaluateContent(
                DetectionCandidate(
                    rawUrlOrHost = "https://en.wikipedia.org/wiki/Pornography_addiction",
                    source = DetectionSource.ACCESSIBILITY,
                    browserPackageName = "com.android.chrome",
                    observedAtEpochMillis = clock.currentTimeMillis() + 10_000L,
                ),
            )
            assertFalse(allowDecision.shouldIntervene)

            // 5. Outside Wednesday window (Saturday): Disable flow & Strict Shield turn-off are locked, Uninstall Shield blocks
            assertEquals(DisableProtectionOutcome.WindowClosed, completeDisable(completedMotivationalSteps = 3))
            assertTrue(setStrictShield(enabled = false) is StrictShieldUpdateResult.LockedOutsideWindow)
            val tamperBlock = TamperGuardPolicy.evaluate(
                snapshot = TamperWindowSnapshot(
                    packageName = "com.google.android.packageinstaller",
                    className = "com.android.packageinstaller.UninstallerActivity",
                    visibleTexts = listOf("Digital Discipline Coach", "Do you want to uninstall this app?"),
                ),
                isProtectionEnabled = true,
                isStrictShieldEnabled = prefsRepo.getPreferences().isStrictUninstallShieldEnabled,
                isWithinDisableWindow = evalWindow().isWithinAllowedWindow,
            )
            assertTrue(tamperBlock.shouldBlock)
            assertEquals(TamperAttemptCategory.UNINSTALL_APP, tamperBlock.category)

            // 6. Advance to Wednesday 10:30 (inside 10:00–16:00 window): Shield stands down, 3 distinct quotes load, Step 3 disables
            clock.current = ZonedDateTime.of(2026, 12, 9, 10, 30, 0, 0, utc)
            assertTrue(evalWindow().isWithinAllowedWindow)

            val tamperDuringWindow = TamperGuardPolicy.evaluate(
                snapshot = TamperWindowSnapshot(
                    packageName = "com.google.android.packageinstaller",
                    className = "com.android.packageinstaller.UninstallerActivity",
                    visibleTexts = listOf("Digital Discipline Coach", "Do you want to uninstall this app?"),
                ),
                isProtectionEnabled = true,
                isStrictShieldEnabled = true,
                isWithinDisableWindow = evalWindow().isWithinAllowedWindow,
            )
            assertFalse(tamperDuringWindow.shouldBlock)

            val threeDistinctQuotes = getRandomQuote.selectDistinct(3)
            assertEquals(3, threeDistinctQuotes.map { it.id }.toSet().size)

            // Fewer than 3 steps must not disable protection
            assertEquals(DisableProtectionOutcome.IncompleteMotivationalSteps, completeDisable(completedMotivationalSteps = 2))
            assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)

            // Completing all 3 steps disables protection, records history, resets current streak, preserves longest streak
            val disabledOutcome = completeDisable(completedMotivationalSteps = 3)
            assertTrue(disabledOutcome is DisableProtectionOutcome.Disabled)
            assertFalse(protectionRepo.getProtectionStatus().isProtectionEnabled)
            assertEquals(1, protectionRepo.getDisableHistoryCount())
            assertEquals(0, streakRepo.getStreakData().currentStreakDays)
            assertEquals(5, streakRepo.getStreakData().longestStreakDays)
            assertEquals(LocalDate.of(2026, 12, 9), streakRepo.getStreakData().lastRelapseDate)
        }

    private fun resolveRawResource(filename: String): File {
        val candidates = listOf(
            File("src/main/res/raw/$filename"),
            File("app/src/main/res/raw/$filename"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate app/src/main/res/raw/$filename")
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryQuoteRepository : QuoteRepository {
        private val flow = MutableStateFlow<List<Quote>>(emptyList())
        override fun observeAllQuotes(): Flow<List<Quote>> = flow
        override fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>> =
            MutableStateFlow(flow.value.filter { it.category == category })
        override suspend fun getQuotes(category: QuoteCategory?): List<Quote> =
            if (category == null) flow.value else flow.value.filter { it.category == category }
        override suspend fun getQuoteCount(): Int = flow.value.size
        override suspend fun getRandomQuote(category: QuoteCategory?): Quote? = getQuotes(category).firstOrNull()
        override suspend fun seedQuotesIfAbsent(quotes: List<Quote>) {
            if (flow.value.isEmpty()) upsertQuotes(quotes)
        }
        override suspend fun upsertQuotes(quotes: List<Quote>) {
            flow.value = quotes.mapIndexed { idx, q ->
                if (q.id == 0L) q.copy(id = (idx + 1).toLong()) else q
            }
        }
        override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {
            flow.value = flow.value.map {
                if (it.id == quoteId) it.copy(lastShownAtEpochMillis = shownAtEpochMillis) else it
            }
        }
        override suspend fun deleteCustomQuotes() {}
        override suspend fun clearAllQuotes() { flow.value = emptyList() }
    }

    private class InMemoryStreakRepository : StreakRepository {
        private val flow = MutableStateFlow(StreakData())
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
            val cur = flow.value
            flow.value = cur.copy(
                currentStreakDays = 0,
                longestStreakDays = maxOf(cur.longestStreakDays, cur.currentStreakDays),
                lastRelapseDate = relapseDate,
                streakStartDate = null,
                lastEvaluatedDate = relapseDate ?: cur.lastEvaluatedDate,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }

    private class InMemoryProtectionRepository : ProtectionRepository {
        private val statusFlow = MutableStateFlow(ProtectionStatus())
        private val historyFlow = MutableStateFlow<List<DisableHistoryRecord>>(emptyList())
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
        ) {}
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = historyFlow
        override suspend fun getDisableHistoryCount(): Int = historyFlow.value.size
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long {
            val id = (historyFlow.value.size + 1).toLong()
            historyFlow.value = listOf(record.copy(id = id)) + historyFlow.value
            return id
        }
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() { historyFlow.value = emptyList() }
    }

    private class InMemoryDetectedEventRepository : DetectedEventRepository {
        val events = mutableListOf<DetectedContentEvent>()
        private val flow = MutableStateFlow<List<DetectedContentEvent>>(emptyList())
        override fun observeRecentEvents(limit: Int): Flow<List<DetectedContentEvent>> = flow
        override suspend fun getEventCount(): Int = events.size
        override suspend fun recordDetectedEvent(event: DetectedContentEvent): Long {
            val id = (events.size + 1).toLong()
            val saved = event.copy(id = id)
            events += saved
            flow.value = events.reversed()
            return id
        }
        override suspend fun pruneEventsOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearAllEvents() {
            events.clear()
            flow.value = emptyList()
        }
    }

    private class InMemoryUserPreferencesRepository : UserPreferencesRepository {
        private val flow = MutableStateFlow(UserPreferences())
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
