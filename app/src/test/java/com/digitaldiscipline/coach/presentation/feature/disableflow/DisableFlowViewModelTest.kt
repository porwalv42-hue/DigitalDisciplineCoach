package com.digitaldiscipline.coach.presentation.feature.disableflow

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.usecase.CompleteProtectionDisableUseCase
import com.digitaldiscipline.coach.domain.usecase.EnsureQuotesSeededUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.domain.usecase.RecordStreakRelapseUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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
class DisableFlowViewModelTest {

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
    fun `user must progress through all 3 screens before protection is disabled`() = runTest(testDispatcher) {
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 2, 13, 0, 0, 0, utc)) // Wed 13:00
        val protectionRepo = InMemoryProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val streakRepo = InMemoryStreakRepository(StreakData(currentStreakDays = 7, longestStreakDays = 10))
        val viewModel = createViewModel(clock, protectionRepo, streakRepo)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.currentStep)
        assertEquals(3, viewModel.uiState.value.quotes.size)
        assertEquals(3, viewModel.uiState.value.quotes.map { it.id }.toSet().size)
        assertTrue(viewModel.uiState.value.isWindowOpen)

        // Screen 1 -> Screen 2 (protection remains enabled)
        viewModel.onDisableAnywayClicked()
        assertEquals(2, viewModel.uiState.value.currentStep)
        assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)

        // Screen 2 -> Screen 3 (protection still enabled)
        viewModel.onDisableAnywayClicked()
        assertEquals(3, viewModel.uiState.value.currentStep)
        assertTrue(viewModel.uiState.value.isFinalStep)
        assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)

        // Screen 3 Final Disable -> executes disable
        viewModel.onFinalDisableClicked()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.disableCompleted)
        assertFalse(protectionRepo.getProtectionStatus().isProtectionEnabled)
        assertEquals(0, streakRepo.getStreakData().currentStreakDays)
        assertEquals(10, streakRepo.getStreakData().longestStreakDays)
    }

    @Test
    fun `window closing mid flow blocks disable on resume and keeps protection enabled`() = runTest(testDispatcher) {
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 2, 15, 59, 0, 0, utc)) // Wed 15:59
        val protectionRepo = InMemoryProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val streakRepo = InMemoryStreakRepository(StreakData(currentStreakDays = 5, longestStreakDays = 5))
        val viewModel = createViewModel(clock, protectionRepo, streakRepo)
        advanceUntilIdle()

        viewModel.onDisableAnywayClicked() // Step 2
        viewModel.onDisableAnywayClicked() // Step 3
        assertEquals(3, viewModel.uiState.value.currentStep)

        // Clock ticks to 16:00 before Final Disable
        clock.current = ZonedDateTime.of(2026, 12, 2, 16, 0, 0, 0, utc)
        viewModel.refreshWindowOnResume()
        assertFalse(viewModel.uiState.value.isWindowOpen)

        viewModel.onFinalDisableClicked()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.disableCompleted)
        assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)
    }

    private fun createViewModel(
        clock: ClockProvider,
        protectionRepo: ProtectionRepository,
        streakRepo: StreakRepository,
    ): DisableFlowViewModel {
        val evaluator = DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW)
        val evalWindow = EvaluateDisableWindowUseCase(evaluator, clock)
        val quoteRepo = InMemoryQuoteRepository()
        val catalog = QuoteCatalogProvider {
            listOf(
                Quote(text = "Calm step one.", category = QuoteCategory.DISCIPLINE),
                Quote(text = "Calm step two.", category = QuoteCategory.MENTAL_PEACE),
                Quote(text = "Calm step three.", category = QuoteCategory.SELF_RESPECT),
            )
        }
        val seeder = EnsureQuotesSeededUseCase(quoteRepo, catalog)
        val getRandom = GetRandomQuoteUseCase(seeder, quoteRepo, clock)
        val recordRelapse = RecordStreakRelapseUseCase(streakRepo, clock)
        val completeDisable = CompleteProtectionDisableUseCase(
            evaluateDisableWindowUseCase = evalWindow,
            protectionRepository = protectionRepo,
            streakRepository = streakRepo,
            recordStreakRelapseUseCase = recordRelapse,
            clockProvider = clock,
        )
        return DisableFlowViewModel(
            evaluateDisableWindowUseCase = evalWindow,
            getRandomQuoteUseCase = getRandom,
            completeProtectionDisableUseCase = completeDisable,
            streakRepository = streakRepo,
        )
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryQuoteRepository : QuoteRepository {
        private var nextId = 1L
        private val flow = MutableStateFlow<List<Quote>>(emptyList())
        override fun observeAllQuotes(): Flow<List<Quote>> = flow
        override fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>> =
            flow.map { it.filter { q -> q.category == category } }
        override suspend fun getQuotes(category: QuoteCategory?): List<Quote> =
            if (category == null) flow.value else flow.value.filter { it.category == category }
        override suspend fun getQuoteCount(): Int = flow.value.size
        override suspend fun getRandomQuote(category: QuoteCategory?): Quote? = getQuotes(category).firstOrNull()
        override suspend fun seedQuotesIfAbsent(quotes: List<Quote>) {
            val existing = flow.value.mapTo(mutableSetOf()) { it.text }
            flow.value = flow.value + quotes.filter { it.text !in existing }.map { it.copy(id = nextId++) }
        }
        override suspend fun upsertQuotes(quotes: List<Quote>) = seedQuotesIfAbsent(quotes)
        override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {}
        override suspend fun deleteCustomQuotes() {}
        override suspend fun clearAllQuotes() { flow.value = emptyList() }
    }

    private class InMemoryProtectionRepository(initial: ProtectionStatus) : ProtectionRepository {
        private val status = MutableStateFlow(initial)
        private val history = MutableStateFlow<List<DisableHistoryRecord>>(emptyList())
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = status
        override suspend fun getProtectionStatus(): ProtectionStatus = status.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
            status.value = status.value.copy(isProtectionEnabled = enabled, updatedAtEpochMillis = timestampEpochMillis)
        }
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {}
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = history
        override suspend fun getDisableHistoryCount(): Int = history.value.size
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long {
            val id = history.value.size + 1L
            history.value = history.value + record.copy(id = id)
            return id
        }
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() { history.value = emptyList() }
    }

    private class InMemoryStreakRepository(initial: StreakData) : StreakRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
            flow.value = flow.value.copy(currentStreakDays = 0, lastRelapseDate = relapseDate)
        }
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }
}
