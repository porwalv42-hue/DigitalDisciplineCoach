package com.digitaldiscipline.coach.core.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SystemClockProviderTest {

    private val clockProvider = SystemClockProvider()

    @Test
    fun `zoneId reflects device local timezone`() {
        assertEquals(ZoneId.systemDefault(), clockProvider.zoneId())
    }

    @Test
    fun `now and today use device local timezone and positive epoch millis`() {
        val before = LocalDate.now(clockProvider.zoneId())
        val now = clockProvider.now()
        val today = clockProvider.today()
        val after = LocalDate.now(clockProvider.zoneId())

        assertEquals(clockProvider.zoneId(), now.zone)
        assertTrue(today == before || today == after)
        assertTrue(now.toLocalDate() == before || now.toLocalDate() == after)
        assertTrue(clockProvider.currentTimeMillis() > 0L)
    }
}
