package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Streams persisted local [ProtectionStatus] updates from Room.
 */
class ObserveProtectionStatusUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
) {
    operator fun invoke(): Flow<ProtectionStatus> = protectionRepository.observeProtectionStatus()
}
