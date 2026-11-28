package com.digitaldiscipline.coach.domain.intervention

import kotlin.random.Random

/**
 * Pure-Kotlin catalog selecting calm, healthy replacement suggestions for the
 * full-screen intervention experience.
 */
object HealthyActionCatalog {

    const val DEFAULT_SUGGESTION_COUNT: Int = 3

    fun selectSuggestions(
        count: Int = DEFAULT_SUGGESTION_COUNT,
        random: Random = Random.Default,
    ): List<HealthyActionType> {
        if (count <= 0) return emptyList()
        val all = HealthyActionType.entries.toList()
        if (count >= all.size) return all.shuffled(random)

        // Always prioritize grounding breathwork first, paired with two varied healthy habits
        val rest = all.filter { it != HealthyActionType.DEEP_BREATHING }.shuffled(random)
        return buildList(count) {
            add(HealthyActionType.DEEP_BREATHING)
            addAll(rest.take(count - 1))
        }
    }
}
