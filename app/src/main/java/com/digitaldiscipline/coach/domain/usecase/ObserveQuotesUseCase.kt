package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Reactive quote catalog reader supporting all quotes or a single [QuoteCategory].
 */
class ObserveQuotesUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository,
) {
    operator fun invoke(category: QuoteCategory? = null): Flow<List<Quote>> =
        if (category == null) {
            quoteRepository.observeAllQuotes()
        } else {
            quoteRepository.observeQuotesByCategory(category)
        }
}
