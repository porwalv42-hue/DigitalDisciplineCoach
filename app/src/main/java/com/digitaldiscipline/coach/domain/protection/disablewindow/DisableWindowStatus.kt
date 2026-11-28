package com.digitaldiscipline.coach.domain.protection.disablewindow

import java.time.ZonedDateTime

/**
 * Result of evaluating whether protection may currently be disabled according to
 * the active [DisableWindowSchedule] and local device clock.
 */
data class DisableWindowStatus(
    val isWithinAllowedWindow: Boolean,
    val evaluatedAt: ZonedDateTime,
    val schedule: DisableWindowSchedule,
    val nextWindowStart: ZonedDateTime,
    val currentWindowEnd: ZonedDateTime?,
)
