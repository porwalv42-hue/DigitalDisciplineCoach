package com.digitaldiscipline.coach.data.repository

import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.data.local.db.dao.QuoteDao
import com.digitaldiscipline.coach.data.mapper.toDomain
import com.digitaldiscipline.coach.data.mapper.toEntity
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class QuoteRepositoryImpl @Inject constructor(
    private val quoteDao: QuoteDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QuoteRepository {

    override fun observeAllQuotes(): Flow<List<Quote>> =
        quoteDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeQuotesByCategory(category: QuoteCategory): Flow<List<Quote>> =
        quoteDao.observeByCategory(category).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getQuotes(category: QuoteCategory?): List<Quote> = withContext(ioDispatcher) {
        val entities = if (category == null) {
            quoteDao.getAll()
        } else {
            quoteDao.getByCategory(category)
        }
        entities.map { it.toDomain() }
    }

    override suspend fun getQuoteCount(): Int = withContext(ioDispatcher) {
        quoteDao.getCount()
    }

    override suspend fun getRandomQuote(category: QuoteCategory?): Quote? = withContext(ioDispatcher) {
        val entity = if (category == null) {
            quoteDao.getRandomQuote()
        } else {
            quoteDao.getRandomQuoteByCategory(category)
        }
        entity?.toDomain()
    }

    override suspend fun seedQuotesIfAbsent(quotes: List<Quote>) {
        withContext(ioDispatcher) {
            quoteDao.insertAllIgnoreConflicts(quotes.map { it.toEntity() })
        }
    }

    override suspend fun upsertQuotes(quotes: List<Quote>) {
        withContext(ioDispatcher) {
            quoteDao.upsertAll(quotes.map { it.toEntity() })
        }
    }

    override suspend fun markQuoteShown(quoteId: Long, shownAtEpochMillis: Long) {
        withContext(ioDispatcher) {
            quoteDao.markShown(quoteId = quoteId, shownAtEpochMillis = shownAtEpochMillis)
        }
    }

    override suspend fun deleteCustomQuotes() {
        withContext(ioDispatcher) {
            quoteDao.deleteCustomQuotes()
        }
    }

    override suspend fun clearAllQuotes() {
        withContext(ioDispatcher) {
            quoteDao.deleteAll()
        }
    }
}
