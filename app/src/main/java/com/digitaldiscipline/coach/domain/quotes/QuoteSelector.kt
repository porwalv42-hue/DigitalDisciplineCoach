package com.digitaldiscipline.coach.domain.quotes

import com.digitaldiscipline.coach.domain.model.Quote
import kotlin.random.Random

/**
 * Pure domain selection engine for motivational quotes.
 *
 * Balances true randomness with freshness:
 * - Excludes recently displayed quote IDs when alternatives exist.
 * - Prefers unseen quotes first, then the least-recently-shown half of the pool,
 *   so daily reflections rotate gracefully without repeating back-to-back.
 */
object QuoteSelector {

    fun pickNextQuote(
        pool: List<Quote>,
        excludeIds: Set<Long> = emptySet(),
        random: Random = Random.Default,
    ): Quote? {
        if (pool.isEmpty()) return null

        val eligible = pool.filterNot { it.id in excludeIds }.ifEmpty { pool }
        val unseen = eligible.filter { it.lastShownAtEpochMillis == null }
        val candidates = if (unseen.isNotEmpty()) {
            unseen
        } else {
            val sortedByRecency = eligible.sortedBy { it.lastShownAtEpochMillis ?: Long.MIN_VALUE }
            val freshWindowSize = ((sortedByRecency.size + 1) / 2).coerceAtLeast(1)
            sortedByRecency.take(freshWindowSize)
        }

        return candidates[random.nextInt(candidates.size)]
    }

    /**
     * Selects up to [count] distinct quotes (ready for multi-step flows such as
     * the 3-screen motivational disable journey in Prompt 07).
     */
    fun pickDistinctQuotes(
        pool: List<Quote>,
        count: Int,
        random: Random = Random.Default,
    ): List<Quote> {
        if (pool.isEmpty() || count <= 0) return emptyList()

        val selected = mutableListOf<Quote>()
        val usedIds = mutableSetOf<Long>()
        val targetCount = count.coerceAtMost(pool.size)

        while (selected.size < targetCount) {
            val next = pickNextQuote(
                pool = pool,
                excludeIds = usedIds,
                random = random,
            ) ?: break
            selected += next
            usedIds += next.id
        }

        return selected
    }
}
