package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Streams persisted local [StreakData] updates to presentation ViewModels.
 */
class ObserveStreakUseCase @Inject constructor(
    private val streakRepository: StreakRepository,
) {
    operator fun invoke(): Flow<StreakData> = streakRepository.observeStreakData()
}
