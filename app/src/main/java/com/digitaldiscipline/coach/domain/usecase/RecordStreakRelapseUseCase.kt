package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.streak.StreakCalculator
import javax.inject.Inject

/**
 * Resets the current streak and updates [StreakData.lastRelapseDate] when the user
 * explicitly disables protection (called by the final step of Prompt 07's disable flow).
 *
 * Detected/blocked content attempts must NEVER invoke this use case.
 */
class RecordStreakRelapseUseCase @Inject constructor(
    private val streakRepository: StreakRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(): StreakData {
        val existing = streakRepository.getStreakData()
        val updated = StreakCalculator.recordProtectionDisabled(
            existing = existing,
            relapseDate = clockProvider.today(),
            nowEpochMillis = clockProvider.currentTimeMillis(),
        )
        streakRepository.saveStreakData(updated)
        return updated
    }
}
