package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import kotlinx.coroutines.flow.Flow

/**
 * Strictly on-device persistence contract for detected adult-content intervention events.
 *
 * Implementations MUST sanitize inputs so raw browsing URLs are never persisted and
 * MUST NEVER transmit records off the device.
 */
interface DetectedEventRepository {
    fun observeRecentEvents(limit: Int = DEFAULT_RECENT_LIMIT): Flow<List<DetectedContentEvent>>
    suspend fun getEventCount(): Int
    suspend fun recordDetectedEvent(event: DetectedContentEvent): Long
    suspend fun pruneEventsOlderThan(cutoffEpochMillis: Long): Int
    suspend fun clearAllEvents()

    companion object {
        const val DEFAULT_RECENT_LIMIT: Int = 50
    }
}
