package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrepareInterventionContentUseCaseTest {

    @Test
    fun `prepares random quote intact streak reassurance and healthy actions without resetting streak`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val streakRepo = FakeStreakRepository(
            StreakData(
                currentStreakDays = 11,
                longestStreakDays = 19,
            ),
        )
        val clock = FixedClock()
        val catalog = QuoteCatalogProvider {
            listOf(
                Quote(text = "Calm breath one.", category = QuoteCategory.MENTAL_PEACE),
                Quote(text = "Calm clarity two.", category = QuoteCategory.SELF_RESPECT),
                Quote(text = "Calm strength three.", category = QuoteCategory.DISCIPLINE),
            )
        }
        val seeder = EnsureQuotesSeededUseCase(quoteRepo, catalog)
        val getRandom = GetRandomQuoteUseCase(seeder, quoteRepo, clock)
        val useCase = PrepareInterventionContentUseCase(getRandom, streakRepo)

        val content = useCase(
            sanitizedDomain = "adult-test.invalid",
            source = DetectionSource.ACCESSIBILITY,
            isPreviewMode = false,
        )

        assertNotNull(content.quote)
        assertEquals(11, content.currentStreakDays)
        assertEquals(19, content.longestStreakDays)
        assertEquals("adult-test.invalid", content.sanitizedDomain)
        assertEquals(DetectionSource.ACCESSIBILITY, content.source)
        assertEquals(3, content.healthySuggestions.size)
        // Streak must remain strictly untouched by intervention preparation
        assertEquals(11, streakRepo.getStreakData().currentStreakDays)

        val refreshed = useCase.refreshQuote(excludeQuoteId = content.quote?.id)
        assertNotNull(refreshed)
        assertNotEquals(content.quote?.id, refreshed?.id)
        assertTrue(refreshed!!.text.isNotBlank())
    }

    private class FixedClock : ClockProvider {
        private val nowTime = ZonedDateTime.of(2026, 11, 28, 14, 0, 0, 0, ZoneId.of("UTC"))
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
        override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {
            flow.value = flow.value.map {
                if (it.id == quoteId) it.copy(lastShownAtEpochMillis = shownAtEpochMillis) else it
            }
        }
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
}
