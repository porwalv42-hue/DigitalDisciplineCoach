package com.digitaldiscipline.coach.presentation.feature.intervention

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.EnsureQuotesSeededUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.domain.usecase.PrepareInterventionContentUseCase
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class InterventionViewModelTest {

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
    fun `initializes intervention with quote theme preference and refreshes without repeating`() =
        runTest(testDispatcher) {
            val quoteRepo = FakeQuoteRepository()
            val streakRepo = FakeStreakRepository(StreakData(currentStreakDays = 8, longestStreakDays = 15))
            val prefsRepo = FakeUserPreferencesRepository(
                UserPreferences(themePreference = AppThemePreference.DARK),
            )
            val clock = FixedClock()
            val catalog = QuoteCatalogProvider {
                listOf(
                    Quote(text = "First calm reflection.", category = QuoteCategory.MENTAL_PEACE),
                    Quote(text = "Second calm reflection.", category = QuoteCategory.HEALTH),
                )
            }
            val getRandom = GetRandomQuoteUseCase(
                EnsureQuotesSeededUseCase(quoteRepo, catalog),
                quoteRepo,
                clock,
            )
            val prepareUseCase = PrepareInterventionContentUseCase(getRandom, streakRepo)

            val viewModel = InterventionViewModel(
                prepareInterventionContentUseCase = prepareUseCase,
                userPreferencesRepository = prefsRepo,
            )

            viewModel.initialize(
                sanitizedDomain = "blocked-demo.invalid",
                source = DetectionSource.ACCESSIBILITY,
                isPreviewMode = true,
            )
            advanceUntilIdle()

            val initial = viewModel.uiState.value
            assertFalse(initial.isLoading)
            assertEquals(ThemeMode.DARK, initial.themeMode)
            assertTrue(initial.content.isPreviewMode)
            assertEquals(8, initial.content.currentStreakDays)
            val firstQuoteId = initial.content.quote?.id
            assertNotNull(firstQuoteId)

            viewModel.onAnotherReflectionClicked()
            advanceUntilIdle()

            val updated = viewModel.uiState.value
            assertFalse(updated.isRefreshingQuote)
            assertNotNull(updated.content.quote)
            assertNotEquals(firstQuoteId, updated.content.quote?.id)
        }

    private class FixedClock : ClockProvider {
        private val nowTime = ZonedDateTime.of(2026, 11, 28, 15, 0, 0, 0, ZoneId.of("UTC"))
        override fun zoneId(): ZoneId = nowTime.zone
        override fun now(): ZonedDateTime = nowTime
        override fun today(): LocalDate = nowTime.toLocalDate()
        override fun currentTimeMillis(): Long = nowTime.toInstant().toEpochMilli()
    }

    private class FakeQuoteRepository : QuoteRepository {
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

    private class FakeStreakRepository(initial: StreakData) : StreakRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {}
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }

    private class FakeUserPreferencesRepository(initial: UserPreferences) : UserPreferencesRepository {
        private val flow = MutableStateFlow(initial)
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
