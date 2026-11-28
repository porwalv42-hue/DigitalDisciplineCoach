package com.digitaldiscipline.coach.domain.protection.disablewindow

import java.time.ZonedDateTime

/**
 * Evaluates all configured [DisableTimeCondition] rules derived from [schedule]
 * against a device-local [ZonedDateTime] and computes the active window end or
 * upcoming window start time.
 */
class DisableWindowEvaluator(
    val schedule: DisableWindowSchedule = DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW,
    private val extraConditions: List<DisableTimeCondition> = emptyList(),
) {
    private val conditions: List<DisableTimeCondition> = buildList {
        add(AllowedDayOfWeekCondition(schedule.allowedDays))
        add(
            LocalTimeRangeCondition(
                startTimeInclusive = schedule.startTimeInclusive,
                endTimeExclusive = schedule.endTimeExclusive,
            ),
        )
        addAll(extraConditions)
    }

    fun isWithinAllowedWindow(now: ZonedDateTime): Boolean =
        conditions.all { condition -> condition.isSatisfied(now) }

    fun evaluate(now: ZonedDateTime): DisableWindowStatus {
        val isOpen = isWithinAllowedWindow(now)
        val currentWindowEnd = if (isOpen) {
            ZonedDateTime.of(now.toLocalDate(), schedule.endTimeExclusive, now.zone)
        } else {
            null
        }
        val nextWindowStart = findNextWindowStart(now = now, isCurrentlyOpen = isOpen)

        return DisableWindowStatus(
            isWithinAllowedWindow = isOpen,
            evaluatedAt = now,
            schedule = schedule,
            nextWindowStart = nextWindowStart,
            currentWindowEnd = currentWindowEnd,
        )
    }

    private fun findNextWindowStart(
        now: ZonedDateTime,
        isCurrentlyOpen: Boolean,
    ): ZonedDateTime {
        val startOffsetDays = if (
            !isCurrentlyOpen &&
            now.dayOfWeek in schedule.allowedDays &&
            now.toLocalTime().isBefore(schedule.startTimeInclusive)
        ) {
            0L
        } else {
            1L
        }

        for (offset in startOffsetDays..7L) {
            val candidateDate = now.toLocalDate().plusDays(offset)
            if (candidateDate.dayOfWeek in schedule.allowedDays) {
                return ZonedDateTime.of(candidateDate, schedule.startTimeInclusive, now.zone)
            }
        }

        // Guaranteed unreachable because DisableWindowSchedule enforces non-empty allowedDays.
        return ZonedDateTime.of(now.toLocalDate().plusWeeks(1), schedule.startTimeInclusive, now.zone)
    }
}
