package com.digitaldiscipline.coach.domain.quotes

import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuoteSelectorTest {

    @Test
    fun `pickNextQuote returns null on empty pool`() {
        assertNull(QuoteSelector.pickNextQuote(emptyList()))
    }

    @Test
    fun `pickNextQuote excludes active quote id and prefers unseen entries`() {
        val pool = listOf(
            Quote(id = 1L, text = "Seen quote", category = QuoteCategory.DISCIPLINE, lastShownAtEpochMillis = 500L),
            Quote(id = 2L, text = "Excluded unseen", category = QuoteCategory.DISCIPLINE, lastShownAtEpochMillis = null),
            Quote(id = 3L, text = "Eligible unseen", category = QuoteCategory.DISCIPLINE, lastShownAtEpochMillis = null),
        )

        val picked = QuoteSelector.pickNextQuote(
            pool = pool,
            excludeIds = setOf(2L),
            random = Random(42),
        )
        assertEquals(3L, picked?.id)
    }

    @Test
    fun `pickNextQuote favors least recently shown quotes once all have been displayed`() {
        val pool = listOf(
            Quote(id = 1L, text = "Oldest", category = QuoteCategory.HEALTH, lastShownAtEpochMillis = 100L),
            Quote(id = 2L, text = "Second", category = QuoteCategory.HEALTH, lastShownAtEpochMillis = 200L),
            Quote(id = 3L, text = "Recent", category = QuoteCategory.HEALTH, lastShownAtEpochMillis = 900L),
            Quote(id = 4L, text = "Most Recent", category = QuoteCategory.HEALTH, lastShownAtEpochMillis = 1000L),
        )

        repeat(20) { seed ->
            val picked = QuoteSelector.pickNextQuote(
                pool = pool,
                excludeIds = setOf(4L),
                random = Random(seed),
            )
            assertTrue("Expected least-recently-shown candidate, got ${picked?.id}", picked?.id in setOf(1L, 2L))
            assertNotEquals(4L, picked?.id)
        }
    }

    @Test
    fun `pickNextQuote falls back safely when sole quote is excluded`() {
        val onlyQuote = Quote(id = 9L, text = "Only one", category = QuoteCategory.SELF_RESPECT)
        val picked = QuoteSelector.pickNextQuote(pool = listOf(onlyQuote), excludeIds = setOf(9L))
        assertEquals(9L, picked?.id)
    }

    @Test
    fun `pickDistinctQuotes returns requested count of unique quotes`() {
        val pool = (1L..10L).map { id ->
            Quote(id = id, text = "Quote #$id", category = QuoteCategory.MENTAL_PEACE)
        }

        val picked = QuoteSelector.pickDistinctQuotes(pool = pool, count = 3, random = Random(7))
        assertEquals(3, picked.size)
        assertEquals(3, picked.map { it.id }.toSet().size)
    }
}
