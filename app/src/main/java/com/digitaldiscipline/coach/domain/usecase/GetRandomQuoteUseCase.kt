package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.quotes.QuoteSelector
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import javax.inject.Inject

/**
 * Quote engine use case selecting a fresh, non-repeating motivational quote from
 * local Room persistence (optionally scoped to a [QuoteCategory]) and recording
 * its local display timestamp.
 */
class GetRandomQuoteUseCase @Inject constructor(
    private val ensureQuotesSeededUseCase: EnsureQuotesSeededUseCase,
    private val quoteRepository: QuoteRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(
        category: QuoteCategory? = null,
        excludeIds: Set<Long> = emptySet(),
    ): Quote? {
        ensureQuotesSeededUseCase()
        val pool = quoteRepository.getQuotes(category)
        val picked = QuoteSelector.pickNextQuote(pool = pool, excludeIds = excludeIds)
            ?: quoteRepository.getRandomQuote(category)
            ?: return null

        val nowMillis = clockProvider.currentTimeMillis()
        quoteRepository.markQuoteShown(quoteId = picked.id, shownAtEpochMillis = nowMillis)
        return picked.copy(lastShownAtEpochMillis = nowMillis)
    }

    suspend fun selectDistinct(
        count: Int,
        category: QuoteCategory? = null,
    ): List<Quote> {
        ensureQuotesSeededUseCase()
        val pool = quoteRepository.getQuotes(category)
        val picked = QuoteSelector.pickDistinctQuotes(pool = pool, count = count)
        val nowMillis = clockProvider.currentTimeMillis()
        picked.forEach { quote ->
            quoteRepository.markQuoteShown(quoteId = quote.id, shownAtEpochMillis = nowMillis)
        }
        return picked.map { it.copy(lastShownAtEpochMillis = nowMillis) }
    }
}
