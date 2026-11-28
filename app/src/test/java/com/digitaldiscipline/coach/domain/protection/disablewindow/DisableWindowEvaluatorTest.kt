package com.digitaldiscipline.coach.domain.protection.disablewindow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DisableWindowEvaluatorTest {

    private val evaluator = DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW)
    private val utc = ZoneId.of("UTC")

    // 2026-12-02 is a Wednesday
    private val wednesday = LocalDate.of(2026, 12, 2)

    @Test
    fun `wednesday boundaries enforce 10_00 inclusive through 16_00 exclusive`() {
        val beforeOpen = ZonedDateTime.of(wednesday, LocalTime.of(9, 59, 59, 999_000_000), utc)
        val atOpen = ZonedDateTime.of(wednesday, LocalTime.of(10, 0, 0), utc)
        val midday = ZonedDateTime.of(wednesday, LocalTime.of(13, 15, 0), utc)
        val beforeClose = ZonedDateTime.of(wednesday, LocalTime.of(15, 59, 59, 999_000_000), utc)
        val atClose = ZonedDateTime.of(wednesday, LocalTime.of(16, 0, 0), utc)

        val beforeStatus = evaluator.evaluate(beforeOpen)
        assertFalse(beforeStatus.isWithinAllowedWindow)
        assertNull(beforeStatus.currentWindowEnd)
        assertEquals(atOpen, beforeStatus.nextWindowStart)

        val openStatus = evaluator.evaluate(atOpen)
        assertTrue(openStatus.isWithinAllowedWindow)
        assertEquals(atClose, openStatus.currentWindowEnd)
        assertEquals(atOpen.plusWeeks(1), openStatus.nextWindowStart)

        assertTrue(evaluator.isWithinAllowedWindow(midday))
        assertTrue(evaluator.isWithinAllowedWindow(beforeClose))

        val closedStatus = evaluator.evaluate(atClose)
        assertFalse(closedStatus.isWithinAllowedWindow)
        assertNull(closedStatus.currentWindowEnd)
        assertEquals(atOpen.plusWeeks(1), closedStatus.nextWindowStart)
    }

    @Test
    fun `all non-wednesday days remain closed even between 10_00 and 16_00`() {
        // 2026-11-30 (Mon) through 2026-12-06 (Sun)
        for (offset in 0L..6L) {
            val date = LocalDate.of(2026, 11, 30).plusDays(offset)
            val noon = ZonedDateTime.of(date, LocalTime.of(12, 0), utc)
            val isOpen = evaluator.isWithinAllowedWindow(noon)
            assertEquals(date.dayOfWeek == DayOfWeek.WEDNESDAY, isOpen)
        }
    }

    @Test
    fun `same UTC instant evaluates according to device-local time zone`() {
        // 2026-12-02 06:00 UTC -> 11:30 Asia/Kolkata (OPEN) vs 01:00 America/New_York (CLOSED)
        val instant = Instant.parse("2026-12-02T06:00:00Z")
        val kolkataTime = instant.atZone(ZoneId.of("Asia/Kolkata"))
        val newYorkTime = instant.atZone(ZoneId.of("America/New_York"))

        assertTrue(evaluator.isWithinAllowedWindow(kolkataTime))
        assertFalse(evaluator.isWithinAllowedWindow(newYorkTime))
    }

    @Test
    fun `custom schedules and extra DisableTimeCondition rules compose cleanly for developers`() {
        val weekendSchedule = DisableWindowSchedule(
            allowedDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            startTimeInclusive = LocalTime.of(8, 0),
            endTimeExclusive = LocalTime.of(12, 0),
        )
        val evenHourOnly = DisableTimeCondition { now -> now.hour % 2 == 0 }
        val customEvaluator = DisableWindowEvaluator(
            schedule = weekendSchedule,
            extraConditions = listOf(evenHourOnly),
        )

        val sat10 = ZonedDateTime.of(LocalDate.of(2026, 12, 5), LocalTime.of(10, 0), utc)
        val sat11 = ZonedDateTime.of(LocalDate.of(2026, 12, 5), LocalTime.of(11, 0), utc)

        val open = customEvaluator.evaluate(sat10)
        assertTrue(open.isWithinAllowedWindow)
        assertNotNull(open.currentWindowEnd)
        assertFalse(customEvaluator.isWithinAllowedWindow(sat11))
    }
}
