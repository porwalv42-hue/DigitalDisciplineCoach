package com.digitaldiscipline.coach.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HealthyActionCatalogTest {

    @Test
    fun `selectSuggestions prioritizes grounding deep breathing and returns distinct positive actions`() {
        val suggestions = HealthyActionCatalog.selectSuggestions(count = 3, random = Random(42))

        assertEquals(3, suggestions.size)
        assertEquals(HealthyActionType.DEEP_BREATHING, suggestions.first())
        assertEquals(3, suggestions.toSet().size)
    }

    @Test
    fun `selectSuggestions handles zero and oversized counts safely`() {
        assertTrue(HealthyActionCatalog.selectSuggestions(count = 0).isEmpty())
        val all = HealthyActionCatalog.selectSuggestions(count = 20, random = Random(7))
        assertEquals(HealthyActionType.entries.size, all.size)
        assertEquals(HealthyActionType.entries.toSet(), all.toSet())
    }
}
