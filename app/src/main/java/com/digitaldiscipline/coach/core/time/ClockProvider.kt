package com.digitaldiscipline.coach.core.time

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Abstracts access to the current device-local clock.
 *
 * All time-sensitive product rules (such as the Wednesday 10:00-16:00 disable window
 * and daily streak rollover checks) MUST read time through this interface rather than
 * calling static system time APIs directly, guaranteeing deterministic unit tests and
 * consistent device-local timezone evaluation.
 */
interface ClockProvider {
    fun zoneId(): ZoneId
    fun now(): ZonedDateTime
    fun today(): LocalDate
    fun currentTimeMillis(): Long
}

class SystemClockProvider @Inject constructor() : ClockProvider {
    override fun zoneId(): ZoneId = ZoneId.systemDefault()

    override fun now(): ZonedDateTime = ZonedDateTime.now(zoneId())

    override fun today(): LocalDate = now().toLocalDate()

    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
