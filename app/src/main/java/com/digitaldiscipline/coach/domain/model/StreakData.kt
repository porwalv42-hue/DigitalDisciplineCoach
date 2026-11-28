package com.digitaldiscipline.coach.domain.model

import java.time.LocalDate

/**
 * Domain snapshot of the user's consistency streak.
 *
 * Product rule: a streak day is a calendar day without disabling protection.
 * Detected or blocked adult-content attempts do not reset this streak unless
 * protection is also disabled.
 */
data class StreakData(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val streakStartDate: LocalDate? = null,
    val lastEvaluatedDate: LocalDate? = null,
    val lastRelapseDate: LocalDate? = null,
    val updatedAtEpochMillis: Long = 0L,
)
