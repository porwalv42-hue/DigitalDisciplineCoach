package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.intervention.HealthyActionCatalog
import com.digitaldiscipline.coach.domain.intervention.InterventionContent
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import javax.inject.Inject

/**
 * Prepares the complete local content payload for the full-screen calm intervention:
 * - A fresh, non-repeating random motivational quote from the bundled 100-quote library.
 * - Live streak encouragement (reminding the user that blocked attempts never reset streaks).
 * - Curated healthy habit redirection suggestions.
 */
class PrepareInterventionContentUseCase @Inject constructor(
    private val getRandomQuoteUseCase: GetRandomQuoteUseCase,
    private val streakRepository: StreakRepository,
) {
    suspend operator fun invoke(
        sanitizedDomain: String? = null,
        source: DetectionSource? = null,
        isPreviewMode: Boolean = false,
        reason: InterventionReason = InterventionReason.ADULT_CONTENT,
        tamperCategory: TamperAttemptCategory? = null,
        nextDisableWindowLabel: String? = null,
    ): InterventionContent {
        val quote = getRandomQuoteUseCase()
        val streak = streakRepository.getStreakData()
        val suggestions = HealthyActionCatalog.selectSuggestions()

        return InterventionContent(
            quote = quote,
            currentStreakDays = streak.currentStreakDays,
            longestStreakDays = streak.longestStreakDays,
            sanitizedDomain = sanitizedDomain?.takeIf { it.isNotBlank() },
            source = source,
            healthySuggestions = suggestions,
            isPreviewMode = isPreviewMode,
            reason = reason,
            tamperCategory = tamperCategory,
            nextDisableWindowLabel = nextDisableWindowLabel?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun refreshQuote(excludeQuoteId: Long?): Quote? {
        val excluded = if (excludeQuoteId != null && excludeQuoteId > 0L) {
            setOf(excludeQuoteId)
        } else {
            emptySet()
        }
        return getRandomQuoteUseCase(excludeIds = excluded)
    }
}
