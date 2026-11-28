package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import kotlinx.coroutines.flow.Flow

/**
 * Local persistence contract for motivational quotes.
 */
interface QuoteRepository {
    fun observeAllQuotes(): Flow<List<Quote>>
    fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>>
    suspend fun getQuotes(category: QuoteCategory? = null): List<Quote>
    suspend fun getQuoteCount(): Int
    suspend fun getRandomQuote(category: QuoteCategory? = null): Quote?
    suspend fun seedQuotesIfAbsent(quotes: List<Quote>)
    suspend fun upsertQuotes(quotes: List<Quote>)
    suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long)
    suspend fun deleteCustomQuotes()
    suspend fun clearAllQuotes()
}
