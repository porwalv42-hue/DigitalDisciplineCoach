package com.digitaldiscipline.coach.domain.streak

import com.digitaldiscipline.coach.domain.model.StreakData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun `first clean day initializes streak at 1 and is idempotent on repeated evaluations`() {
        val day1 = LocalDate.of(2026, 11, 28)

        val first = StreakCalculator.evaluateDaily(
            existing = StreakData(),
            today = day1,
            nowEpochMillis = 1_000L,
        )
        assertEquals(1, first.currentStreakDays)
        assertEquals(1, first.longestStreakDays)
        assertEquals(day1, first.streakStartDate)
        assertEquals(day1, first.lastEvaluatedDate)
        assertNull(first.lastRelapseDate)

        // Repeated evaluation later the same day must be idempotent
        val second = StreakCalculator.evaluateDaily(
            existing = first,
            today = day1,
            nowEpochMillis = 2_000L,
        )
        assertEquals(first, second)
    }

    @Test
    fun `multi day clean gap increments current and longest streaks accurately`() {
        val day1 = LocalDate.of(2026, 11, 20)
        val initial = StreakCalculator.evaluateDaily(StreakData(), day1, 1_000L)

        val day6 = LocalDate.of(2026, 11, 25)
        val afterGap = StreakCalculator.evaluateDaily(initial, day6, 6_000L)

        assertEquals(6, afterGap.currentStreakDays)
        assertEquals(6, afterGap.longestStreakDays)
        assertEquals(day1, afterGap.streakStartDate)
        assertEquals(day6, afterGap.lastEvaluatedDate)
    }

    @Test
    fun `disabling protection resets current streak preserves longest and recovers on next clean day`() {
        val day1 = LocalDate.of(2026, 11, 10)
        val day10 = LocalDate.of(2026, 11, 19)
        val running = StreakCalculator.evaluateDaily(
            existing = StreakCalculator.evaluateDaily(StreakData(), day1, 1_000L),
            today = day10,
            nowEpochMillis = 2_000L,
        )
        assertEquals(10, running.currentStreakDays)
        assertEquals(10, running.longestStreakDays)

        // Disable protection on day 10
        val relapsed = StreakCalculator.recordProtectionDisabled(
            existing = running,
            relapseDate = day10,
            nowEpochMillis = 3_000L,
        )
        assertEquals(0, relapsed.currentStreakDays)
        assertEquals(10, relapsed.longestStreakDays)
        assertNull(relapsed.streakStartDate)
        assertEquals(day10, relapsed.lastRelapseDate)

        // Same day evaluation keeps streak at 0
        val sameDay = StreakCalculator.evaluateDaily(
            existing = relapsed,
            today = day10,
            nowEpochMillis = 4_000L,
            disableDates = setOf(day10),
        )
        assertEquals(0, sameDay.currentStreakDays)
        assertEquals(10, sameDay.longestStreakDays)

        // Next clean day starts fresh at 1 while retaining longest and lastRelapseDate
        val day11 = LocalDate.of(2026, 11, 20)
        val nextDay = StreakCalculator.evaluateDaily(
            existing = sameDay,
            today = day11,
            nowEpochMillis = 5_000L,
            disableDates = setOf(day10),
        )
        assertEquals(1, nextDay.currentStreakDays)
        assertEquals(10, nextDay.longestStreakDays)
        assertEquals(day11, nextDay.streakStartDate)
        assertEquals(day10, nextDay.lastRelapseDate)
    }

    @Test
    fun `disable history entry between evaluations reconciles clean days strictly after relapse`() {
        val day1 = LocalDate.of(2026, 11, 1)
        val initial = StreakCalculator.evaluateDaily(StreakData(), day1, 1_000L)

        val disableDay = LocalDate.of(2026, 11, 5)
        val evaluationDay = LocalDate.of(2026, 11, 8)
        val reconciled = StreakCalculator.evaluateDaily(
            existing = initial,
            today = evaluationDay,
            nowEpochMillis = 8_000L,
            disableDates = setOf(disableDay),
        )

        // Clean days: Nov 6, Nov 7, Nov 8 = 3 days
        assertEquals(3, reconciled.currentStreakDays)
        assertEquals(3, reconciled.longestStreakDays)
        assertEquals(LocalDate.of(2026, 11, 6), reconciled.streakStartDate)
        assertEquals(disableDay, reconciled.lastRelapseDate)
    }

    @Test
    fun `backward clock shift preserves existing streak without corrupting state`() {
        val day5 = LocalDate.of(2026, 11, 25)
        val existing = StreakData(
            currentStreakDays = 5,
            longestStreakDays = 12,
            streakStartDate = LocalDate.of(2026, 11, 21),
            lastEvaluatedDate = day5,
            lastRelapseDate = LocalDate.of(2026, 11, 20),
            updatedAtEpochMillis = 5_000L,
        )

        val backwardClockDay = LocalDate.of(2026, 11, 24)
        val result = StreakCalculator.evaluateDaily(
            existing = existing,
            today = backwardClockDay,
            nowEpochMillis = 6_000L,
        )

        assertEquals(existing, result)
    }
}
