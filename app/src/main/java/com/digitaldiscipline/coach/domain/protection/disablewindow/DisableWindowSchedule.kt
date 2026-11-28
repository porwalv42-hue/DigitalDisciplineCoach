package com.digitaldiscipline.coach.domain.protection.disablewindow

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Declarative schedule defining when protection is allowed to be disabled.
 *
 * Isolated in its own file so developers can easily inspect, update, or override
 * allowed days and time boundaries without modifying UI or workflow code.
 */
data class DisableWindowSchedule(
    val allowedDays: Set<DayOfWeek>,
    val startTimeInclusive: LocalTime,
    val endTimeExclusive: LocalTime,
) {
    init {
        require(allowedDays.isNotEmpty()) { "allowedDays must not be empty" }
        require(startTimeInclusive.isBefore(endTimeExclusive)) {
            "startTimeInclusive ($startTimeInclusive) must be strictly before endTimeExclusive ($endTimeExclusive)"
        }
    }

    companion object {
        /**
         * Product specification default:
         * Wednesday, 10:00 inclusive through 16:00 exclusive in the device's local time zone.
         */
        val DEFAULT_WEDNESDAY_WINDOW: DisableWindowSchedule = DisableWindowSchedule(
            allowedDays = setOf(DayOfWeek.WEDNESDAY),
            startTimeInclusive = LocalTime.of(10, 0),
            endTimeExclusive = LocalTime.of(16, 0),
        )
    }
}
