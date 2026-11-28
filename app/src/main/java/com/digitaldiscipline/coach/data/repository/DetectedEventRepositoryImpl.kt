package com.digitaldiscipline.coach.data.repository

import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.data.local.db.dao.DetectedContentEventDao
import com.digitaldiscipline.coach.data.local.privacy.DomainSanitizer
import com.digitaldiscipline.coach.data.mapper.toDomain
import com.digitaldiscipline.coach.data.mapper.toEntity
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Strictly on-device repository for blocked/detected content events.
 *
 * Defensively sanitizes [DetectedContentEvent.matchedDomain] via [DomainSanitizer]
 * so full browsing URLs, paths, and query parameters are never written to SQLite.
 */
class DetectedEventRepositoryImpl @Inject constructor(
    private val detectedContentEventDao: DetectedContentEventDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DetectedEventRepository {

    override fun observeRecentEvents(limit: Int): Flow<List<DetectedContentEvent>> =
        detectedContentEventDao
            .observeRecent(limit.coerceAtLeast(1))
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun getEventCount(): Int = withContext(ioDispatcher) {
        detectedContentEventDao.getCount()
    }

    override suspend fun recordDetectedEvent(event: DetectedContentEvent): Long =
        withContext(ioDispatcher) {
            val sanitizedHost = DomainSanitizer.extractHostOnly(event.matchedDomain)
            detectedContentEventDao.insert(event.toEntity(sanitizedDomain = sanitizedHost))
        }

    override suspend fun pruneEventsOlderThan(cutoffEpochMillis: Long): Int =
        withContext(ioDispatcher) {
            detectedContentEventDao.deleteOlderThan(cutoffEpochMillis)
        }

    override suspend fun clearAllEvents() {
        withContext(ioDispatcher) {
            detectedContentEventDao.deleteAll()
        }
    }
}
