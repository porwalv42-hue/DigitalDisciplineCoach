package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.streak.StreakCalculator
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Evaluates and persists the user's daily consistency streak against the local device clock
 * and recorded disable-protection history.
 *
 * Safe to invoke repeatedly (on app startup, UI resume, and daily WorkManager runs).
 */
class EvaluateDailyStreakUseCase @Inject constructor(
    private val streakRepository: StreakRepository,
    private val protectionRepository: ProtectionRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(): StreakData {
        val existing = streakRepository.getStreakData()
        val disableDates = protectionRepository
            .observeDisableHistory()
            .first()
            .mapTo(mutableSetOf()) { it.disabledLocalDate }

        val evaluated = StreakCalculator.evaluateDaily(
            existing = existing,
            today = clockProvider.today(),
            nowEpochMillis = clockProvider.currentTimeMillis(),
            disableDates = disableDates,
        )

        if (evaluated != existing || existing.lastEvaluatedDate == null) {
            streakRepository.saveStreakData(evaluated)
        }
        return evaluated
    }
}
