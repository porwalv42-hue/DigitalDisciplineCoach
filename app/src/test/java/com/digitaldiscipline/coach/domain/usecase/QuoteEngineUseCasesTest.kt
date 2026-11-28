package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class QuoteEngineUseCasesTest {

    @Test
    fun `seeding is idempotent and getRandomQuote records shown timestamp`() = runTest {
        val repo = FakeQuoteRepository()
        val catalog = QuoteCatalogProvider {
            listOf(
                Quote(text = "Quote A", category = QuoteCategory.DISCIPLINE),
                Quote(text = "Quote B", category = QuoteCategory.DISCIPLINE),
                Quote(text = "Quote C", category = QuoteCategory.RELATIONSHIPS),
                Quote(text = "Quote D", category = QuoteCategory.SELF_RESPECT),
            )
        }
        val fixedClock = FixedClockProvider(1_732_800_000_000L)

        val seeder = EnsureQuotesSeededUseCase(repo, catalog)
        assertEquals(4, seeder())
        assertEquals(4, seeder())
        assertEquals(4, repo.getQuoteCount())

        val getRandom = GetRandomQuoteUseCase(seeder, repo, fixedClock)
        val picked = getRandom(category = QuoteCategory.RELATIONSHIPS)
        assertNotNull(picked)
        assertEquals(QuoteCategory.RELATIONSHIPS, picked?.category)
        assertEquals(1_732_800_000_000L, picked?.lastShownAtEpochMillis)

        val threeDistinct = getRandom.selectDistinct(count = 3)
        assertEquals(3, threeDistinct.size)
        assertEquals(3, threeDistinct.map { it.id }.toSet().size)

        val observe = ObserveQuotesUseCase(repo)
        assertEquals(4, observe(null).first().size)
        assertEquals(2, observe(QuoteCategory.DISCIPLINE).first().size)
    }

    private class FixedClockProvider(private val millis: Long) : ClockProvider {
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
        override fun now(): ZonedDateTime = ZonedDateTime.of(2026, 11, 28, 10, 0, 0, 0, zoneId())
        override fun today(): LocalDate = now().toLocalDate()
        override fun currentTimeMillis(): Long = millis
    }

    private class FakeQuoteRepository : QuoteRepository {
        private var nextId = 1L
        private val flow = MutableStateFlow<List<Quote>>(emptyList())

        override fun observeAllQuotes(): Flow<List<Quote>> = flow
        override fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>> =
            flow.map { list -> list.filter { it.category == category } }

        override suspend fun getQuotes(category: QuoteCategory?): List<Quote> =
            if (category == null) flow.value else flow.value.filter { it.category == category }

        override suspend fun getQuoteCount(): Int = flow.value.size
        override suspend fun getRandomQuote(category: QuoteCategory?): Quote? =
            getQuotes(category).firstOrNull()

        override suspend fun seedQuotesIfAbsent(quotes: List<Quote>) {
            val texts = flow.value.mapTo(mutableSetOf()) { it.text }
            val additions = quotes.filter { it.text !in texts }.map { it.copy(id = nextId++) }
            flow.value = flow.value + additions
        }

        override suspend fun upsertQuotes(quotes: List<Quote>) = seedQuotesIfAbsent(quotes)

        override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {
            flow.value = flow.value.map {
                if (it.id == quoteId) it.copy(lastShownAtEpochMillis = shownAtEpochMillis) else it
            }
        }

        override suspend fun deleteCustomQuotes() {
            flow.value = flow.value.filterNot { it.isCustom }
        }

        override suspend fun clearAllQuotes() {
            flow.value = emptyList()
        }
    }
}
