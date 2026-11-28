package com.digitaldiscipline.coach.presentation.feature.home

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.usecase.EnsureQuotesSeededUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDailyStreakUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveQuotesUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveStreakUseCase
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `resolveGreetingPeriod maps local hours across morning afternoon and evening`() {
        assertEquals(GreetingPeriod.MORNING, HomeViewModel.resolveGreetingPeriod(0))
        assertEquals(GreetingPeriod.MORNING, HomeViewModel.resolveGreetingPeriod(11))
        assertEquals(GreetingPeriod.AFTERNOON, HomeViewModel.resolveGreetingPeriod(12))
        assertEquals(GreetingPeriod.AFTERNOON, HomeViewModel.resolveGreetingPeriod(16))
        assertEquals(GreetingPeriod.EVENING, HomeViewModel.resolveGreetingPeriod(17))
        assertEquals(GreetingPeriod.EVENING, HomeViewModel.resolveGreetingPeriod(23))
    }

    @Test
    fun `refreshOnResume updates greeting and advances daily streak when midnight passes`() =
        runTest(testDispatcher) {
            val fakeClock = MutableFakeClockProvider(
                ZonedDateTime.of(2026, 11, 28, 8, 30, 0, 0, ZoneId.of("UTC")),
            )
            val viewModel = createViewModel(fakeClock)
            advanceUntilIdle()

            assertEquals(GreetingPeriod.MORNING, viewModel.uiState.value.greetingPeriod)
            assertEquals(1, viewModel.uiState.value.currentStreakDays)
            assertEquals(1, viewModel.uiState.value.longestStreakDays)
            assertEquals(LocalDate.of(2026, 11, 28), viewModel.uiState.value.streakStartDate)
            assertNull(viewModel.uiState.value.lastRelapseDate)

            // Same-day evening refresh updates greeting without double-counting streak
            fakeClock.current = ZonedDateTime.of(2026, 11, 28, 19, 15, 0, 0, ZoneId.of("UTC"))
            viewModel.refreshGreeting()
            assertEquals(GreetingPeriod.EVENING, viewModel.uiState.value.greetingPeriod)

            // Next morning resume advances streak to 2
            fakeClock.current = ZonedDateTime.of(2026, 11, 29, 7, 45, 0, 0, ZoneId.of("UTC"))
            viewModel.refreshOnResume()
            advanceUntilIdle()

            assertEquals(GreetingPeriod.MORNING, viewModel.uiState.value.greetingPeriod)
            assertEquals(2, viewModel.uiState.value.currentStreakDays)
            assertEquals(2, viewModel.uiState.value.longestStreakDays)
        }

    @Test
    fun `home loads seeded quotes filters by category draws non repeating next quote and allows library pick`() =
        runTest(testDispatcher) {
            val fakeClock = MutableFakeClockProvider(
                ZonedDateTime.of(2026, 11, 28, 9, 0, 0, 0, ZoneId.of("UTC")),
            )
            val viewModel = createViewModel(fakeClock)
            advanceUntilIdle()

            val loaded = viewModel.uiState.value
            assertFalse(loaded.isLoadingQuote)
            assertNotNull(loaded.activeQuote)
            assertEquals(4, loaded.totalQuoteCount)
            assertEquals(4, loaded.libraryQuotes.size)

            // Filter to DISCIPLINE (2 quotes)
            viewModel.onCategorySelected(QuoteCategory.DISCIPLINE)
            advanceUntilIdle()
            val disciplineState = viewModel.uiState.value
            assertEquals(QuoteCategory.DISCIPLINE, disciplineState.selectedCategory)
            assertEquals(QuoteCategory.DISCIPLINE, disciplineState.activeQuote?.category)
            assertEquals(2, disciplineState.libraryQuotes.size)
            assertEquals(4, disciplineState.totalQuoteCount)

            // Next reflection should pick the other DISCIPLINE quote
            val firstId = disciplineState.activeQuote!!.id
            viewModel.onNextQuoteClicked()
            advanceUntilIdle()
            val nextQuote = viewModel.uiState.value.activeQuote!!
            assertEquals(QuoteCategory.DISCIPLINE, nextQuote.category)
            assertNotEquals(firstId, nextQuote.id)

            // Picking directly from library updates active quote
            val picked = viewModel.uiState.value.libraryQuotes.first { it.id == firstId }
            viewModel.onQuoteSelectedFromLibrary(picked)
            advanceUntilIdle()
            assertEquals(firstId, viewModel.uiState.value.activeQuote?.id)
        }

    private fun createViewModel(clock: ClockProvider): HomeViewModel {
        val quoteRepo = InMemoryQuoteRepository()
        val streakRepo = InMemoryStreakRepository()
        val protectionRepo = InMemoryProtectionRepository()
        val catalog = QuoteCatalogProvider {
            listOf(
                Quote(text = "Steady steps build lasting strength.", category = QuoteCategory.DISCIPLINE),
                Quote(text = "Consistency outlasts sudden bursts.", category = QuoteCategory.DISCIPLINE),
                Quote(text = "Sunlight and movement restore clarity.", category = QuoteCategory.HEALTH),
                Quote(text = "Calm breathing protects your peace.", category = QuoteCategory.MENTAL_PEACE),
            )
        }
        val seeder = EnsureQuotesSeededUseCase(quoteRepo, catalog)
        val getRandom = GetRandomQuoteUseCase(seeder, quoteRepo, clock)
        val observeQuotes = ObserveQuotesUseCase(quoteRepo)
        val evaluateStreak = EvaluateDailyStreakUseCase(streakRepo, protectionRepo, clock)
        val observeStreak = ObserveStreakUseCase(streakRepo)
        val observeProtection = ObserveProtectionStatusUseCase(protectionRepo)

        return HomeViewModel(
            clockProvider = clock,
            ensureQuotesSeededUseCase = seeder,
            getRandomQuoteUseCase = getRandom,
            observeQuotesUseCase = observeQuotes,
            quoteRepository = quoteRepo,
            evaluateDailyStreakUseCase = evaluateStreak,
            observeStreakUseCase = observeStreak,
            observeProtectionStatusUseCase = observeProtection,
        )
    }

    private class MutableFakeClockProvider(
        var current: ZonedDateTime,
    ) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryQuoteRepository : QuoteRepository {
        private var nextId = 1L
        private val quotes = MutableStateFlow<List<Quote>>(emptyList())

        override fun observeAllQuotes(): Flow<List<Quote>> = quotes
        override fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>> =
            quotes.map { list -> list.filter { it.category == category } }

        override suspend fun getQuotes(category: QuoteCategory?): List<Quote> =
            if (category == null) quotes.value else quotes.value.filter { it.category == category }

        override suspend fun getQuoteCount(): Int = quotes.value.size
        override suspend fun getRandomQuote(category: QuoteCategory?): Quote? =
            getQuotes(category).firstOrNull()

        override suspend fun seedQuotesIfAbsent(quotes: List<Quote>) {
            val existingTexts = this.quotes.value.mapTo(mutableSetOf()) { it.text }
            val additions = quotes.filter { it.text !in existingTexts }.map { it.copy(id = nextId++) }
            this.quotes.value = this.quotes.value + additions
        }

        override suspend fun upsertQuotes(quotes: List<Quote>) = seedQuotesIfAbsent(quotes)

        override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {
            quotes.value = quotes.value.map {
                if (it.id == quoteId) it.copy(lastShownAtEpochMillis = shownAtEpochMillis) else it
            }
        }

        override suspend fun deleteCustomQuotes() {
            quotes.value = quotes.value.filterNot { it.isCustom }
        }

        override suspend fun clearAllQuotes() {
            quotes.value = emptyList()
        }
    }

    private class InMemoryStreakRepository : StreakRepository {
        private val flow = MutableStateFlow(StreakData())
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
            flow.value = flow.value.copy(currentStreakDays = 0, lastRelapseDate = relapseDate)
        }
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }

    private class InMemoryProtectionRepository : ProtectionRepository {
        private val status = MutableStateFlow(ProtectionStatus())
        private val history = MutableStateFlow<List<DisableHistoryRecord>>(emptyList())
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = status
        override suspend fun getProtectionStatus(): ProtectionStatus = status.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {}
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {}
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = history
        override suspend fun getDisableHistoryCount(): Int = history.value.size
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long = 1L
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() { history.value = emptyList() }
    }
}
