package com.digitaldiscipline.coach.presentation.feature.home

import com.digitaldiscipline.coach.core.time.ClockProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeViewModelTest {

    @Test
    fun `resolveGreetingPeriod maps local hours across morning afternoon and evening`() {
        assertEquals(GreetingPeriod.MORNING, HomeViewModel.resolveGreetingPeriod(0))
        assertEquals(GreetingPeriod.MORNING, HomeViewModel.resolveGreetingPeriod(11))
        assertEquals(GreetingPeriod.AFTERNOON, HomeViewModel.resolveGreetingPeriod(12))
        assertEquals(GreetingPeriod.AFTERNOON, HomeViewModel.resolveGreetingPeriod(16))
        assertEquals(GreetingPeriod.EVENING, HomeViewModel.resolveGreetingPeriod(17))
        assertEquals(GreetingPeriod.EVENING, HomeViewModel.resolveGreetingPeriod(23))
    }

    @Test
    fun `refreshGreeting updates state when local device time advances`() {
        val fakeClock = MutableFakeClockProvider(
            ZonedDateTime.of(2026, 11, 28, 8, 30, 0, 0, ZoneId.of("UTC")),
        )
        val viewModel = HomeViewModel(fakeClock)

        assertEquals(GreetingPeriod.MORNING, viewModel.uiState.value.greetingPeriod)
        assertNull(viewModel.uiState.value.currentStreakDays)
        assertNull(viewModel.uiState.value.longestStreakDays)

        fakeClock.current = ZonedDateTime.of(2026, 11, 28, 19, 15, 0, 0, ZoneId.of("UTC"))
        viewModel.refreshGreeting()

        assertEquals(GreetingPeriod.EVENING, viewModel.uiState.value.greetingPeriod)
    }

    private class MutableFakeClockProvider(
        var current: ZonedDateTime,
    ) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }
}
