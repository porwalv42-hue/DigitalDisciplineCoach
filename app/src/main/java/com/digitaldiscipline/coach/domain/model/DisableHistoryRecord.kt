package com.digitaldiscipline.coach.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Immutable local audit entry created whenever the user completes the disable workflow.
 */
data class DisableHistoryRecord(
    val id: Long = 0L,
    val disabledAtEpochMillis: Long,
    val disabledLocalDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val localTimeIso: String,
    val wasWithinAllowedWindow: Boolean,
    val completedMotivationalSteps: Int,
    val previousStreakDays: Int,
)
