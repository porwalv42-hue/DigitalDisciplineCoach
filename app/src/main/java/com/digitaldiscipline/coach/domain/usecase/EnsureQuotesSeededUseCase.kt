package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Idempotently seeds the bundled motivational quotes catalog into local Room storage.
 *
 * Protected by a [Mutex] so concurrent startup callers never race or duplicate work.
 */
@Singleton
class EnsureQuotesSeededUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val quoteCatalogProvider: QuoteCatalogProvider,
) {
    private val seedMutex = Mutex()
    @Volatile
    private var verifiedInProcess: Boolean = false

    suspend operator fun invoke(): Int {
        if (verifiedInProcess) {
            val existing = quoteRepository.getQuoteCount()
            if (existing > 0) return existing
        }

        return seedMutex.withLock {
            val bundledQuotes = quoteCatalogProvider.loadBundledQuotes()
            val currentCount = quoteRepository.getQuoteCount()
            if (currentCount < bundledQuotes.size) {
                quoteRepository.seedQuotesIfAbsent(bundledQuotes)
            }
            verifiedInProcess = true
            quoteRepository.getQuoteCount()
        }
    }
}
