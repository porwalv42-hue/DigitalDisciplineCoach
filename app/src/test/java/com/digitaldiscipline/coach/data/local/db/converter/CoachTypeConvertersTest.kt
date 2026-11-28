package com.digitaldiscipline.coach.data.local.db.converter

import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CoachTypeConvertersTest {

    private val converters = CoachTypeConverters()

    @Test
    fun `localDate round trips ISO strings and nulls`() {
        val date = LocalDate.of(2026, 11, 28)
        val encoded = converters.fromLocalDate(date)
        assertEquals("2026-11-28", encoded)
        assertEquals(date, converters.toLocalDate(encoded))
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun `enum converters round trip all domain enums`() {
        DayOfWeek.entries.forEach { day ->
            assertEquals(day, converters.toDayOfWeek(converters.fromDayOfWeek(day)))
        }
        QuoteCategory.entries.forEach { category ->
            assertEquals(category, converters.toQuoteCategory(converters.fromQuoteCategory(category)))
        }
        DetectionSource.entries.forEach { source ->
            assertEquals(source, converters.toDetectionSource(converters.fromDetectionSource(source)))
        }
    }
}
