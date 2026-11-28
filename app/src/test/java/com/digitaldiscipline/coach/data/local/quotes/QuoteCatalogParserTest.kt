package com.digitaldiscipline.coach.data.local.quotes

import com.digitaldiscipline.coach.domain.model.QuoteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuoteCatalogParserTest {

    @Test
    fun `parser decodes valid JSON entries including escapes and optional author`() {
        val sample = """
            [
              { "category": "DISCIPLINE", "text": "Calm \"steady\" choices\nbuild strength.", "author": null },
              { "category": "SELF_RESPECT", "text": "Honor your word.", "author": "Coach" }
            ]
        """.trimIndent()

        val parsed = QuoteCatalogParser.parse(sample)
        assertEquals(2, parsed.size)
        assertEquals(QuoteCategory.DISCIPLINE, parsed[0].category)
        assertEquals("Calm \"steady\" choices\nbuild strength.", parsed[0].text)
        assertNull(parsed[0].author)
        assertFalse(parsed[0].isCustom)

        assertEquals(QuoteCategory.SELF_RESPECT, parsed[1].category)
        assertEquals("Honor your word.", parsed[1].text)
        assertEquals("Coach", parsed[1].author)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects unknown quote category`() {
        QuoteCatalogParser.parse("""[{"category":"UNKNOWN","text":"Test"}]""")
    }

    @Test
    fun `bundled quotes_catalog resource contains 100 unique calm reflections across all 5 categories`() {
        val resourceFile = listOf(
            File("src/main/res/raw/quotes_catalog.json"),
            File("app/src/main/res/raw/quotes_catalog.json"),
        ).firstOrNull(File::exists)

        assertTrue("Expected res/raw/quotes_catalog.json to exist", resourceFile != null)

        val quotes = QuoteCatalogParser.parse(resourceFile!!.readText(Charsets.UTF_8))

        // Exactly 100 quotes: 20 per category across all 5 required categories
        assertEquals(100, quotes.size)
        QuoteCategory.entries.forEach { category ->
            val count = quotes.count { it.category == category }
            assertEquals("Expected 20 quotes for $category", 20, count)
        }

        // All quote texts are non-blank and unique
        val uniqueTexts = quotes.map { it.text }.toSet()
        assertEquals(quotes.size, uniqueTexts.size)
        assertTrue(quotes.all { it.text.length >= 25 })

        // Guardrail: avoid shame, guilt, or fear-based language per product vision
        val discouragedTerms = listOf("shame", "guilt", "pathetic", "disgusting", "worthless", "failure", "loser", "punish")
        quotes.forEach { quote ->
            val lowered = quote.text.lowercase()
            discouragedTerms.forEach { term ->
                assertFalse(
                    "Quote should avoid shame/guilt term '$term': ${quote.text}",
                    Regex("\\b$term\\b").containsMatchIn(lowered),
                )
            }
        }
    }
}
