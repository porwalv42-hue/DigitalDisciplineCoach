package com.digitaldiscipline.coach.domain.protection.disablewindow

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Composable time predicate determining whether a local timestamp satisfies
 * one condition of the allowed disable window.
 */
fun interface DisableTimeCondition {
    fun isSatisfied(now: ZonedDateTime): Boolean
}

/**
 * Condition satisfied only when [now]'s device-local day of week is listed in [allowedDays].
 */
class AllowedDayOfWeekCondition(
    private val allowedDays: Set<DayOfWeek>,
) : DisableTimeCondition {
    override fun isSatisfied(now: ZonedDateTime): Boolean = now.dayOfWeek in allowedDays
}

/**
 * Condition satisfied only when [now]'s device-local wall-clock time falls in
 * `[startTimeInclusive, endTimeExclusive)`.
 */
class LocalTimeRangeCondition(
    private val startTimeInclusive: LocalTime,
    private val endTimeExclusive: LocalTime,
) : DisableTimeCondition {
    override fun isSatisfied(now: ZonedDateTime): Boolean {
        val localTime = now.toLocalTime()
        return !localTime.isBefore(startTimeInclusive) && localTime.isBefore(endTimeExclusive)
    }
}
