package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Outcome of attempting the final step of the 3-screen protection disable flow.
 */
sealed interface DisableProtectionOutcome {
    data class Disabled(
        val record: DisableHistoryRecord,
        val updatedStreak: StreakData,
    ) : DisableProtectionOutcome

    data object WindowClosed : DisableProtectionOutcome

    data object IncompleteMotivationalSteps : DisableProtectionOutcome
}

/**
 * Executes the actual protection-disable action ONLY when:
 * 1. All 3 motivational reflection steps have been completed, AND
 * 2. The live device-local clock is still inside the allowed disable window.
 *
 * Records a local [DisableHistoryRecord], disables protection across Room + DataStore,
 * and resets the current streak (preserving longest streak) via [RecordStreakRelapseUseCase].
 */
class CompleteProtectionDisableUseCase @Inject constructor(
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
    private val protectionRepository: ProtectionRepository,
    private val streakRepository: StreakRepository,
    private val recordStreakRelapseUseCase: RecordStreakRelapseUseCase,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(completedMotivationalSteps: Int): DisableProtectionOutcome {
        if (completedMotivationalSteps < REQUIRED_MOTIVATIONAL_STEPS) {
            return DisableProtectionOutcome.IncompleteMotivationalSteps
        }

        val windowStatus = evaluateDisableWindowUseCase()
        if (!windowStatus.isWithinAllowedWindow) {
            return DisableProtectionOutcome.WindowClosed
        }

        val now = clockProvider.now()
        val nowMillis = now.toInstant().toEpochMilli()
        val previousStreakDays = streakRepository.getStreakData().currentStreakDays

        val record = DisableHistoryRecord(
            disabledAtEpochMillis = nowMillis,
            disabledLocalDate = now.toLocalDate(),
            dayOfWeek = now.dayOfWeek,
            localTimeIso = now.toLocalTime().format(DateTimeFormatter.ISO_LOCAL_TIME),
            wasWithinAllowedWindow = true,
            completedMotivationalSteps = completedMotivationalSteps,
            previousStreakDays = previousStreakDays,
        )
        val recordId = protectionRepository.recordDisableEvent(record)
        protectionRepository.setProtectionEnabled(
            enabled = false,
            timestampEpochMillis = nowMillis,
        )
        val updatedStreak = recordStreakRelapseUseCase()

        return DisableProtectionOutcome.Disabled(
            record = record.copy(id = recordId),
            updatedStreak = updatedStreak,
        )
    }

    companion object {
        const val REQUIRED_MOTIVATIONAL_STEPS: Int = 3
    }
}
