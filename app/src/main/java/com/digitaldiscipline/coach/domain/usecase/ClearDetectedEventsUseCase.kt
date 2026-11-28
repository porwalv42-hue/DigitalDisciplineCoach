package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import javax.inject.Inject

/**
 * Deletes all locally stored sanitized detected-content history records on user request.
 */
class ClearDetectedEventsUseCase @Inject constructor(
    private val detectedEventRepository: DetectedEventRepository,
) {
    suspend operator fun invoke() {
        detectedEventRepository.clearAllEvents()
    }
}
