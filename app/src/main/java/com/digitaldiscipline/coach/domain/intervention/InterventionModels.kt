package com.digitaldiscipline.coach.domain.intervention

import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory

/**
 * Positive, healthy replacement habits offered on the calm intervention screen
 * to help redirect attention toward clarity, movement, or connection.
 */
enum class HealthyActionType {
    DEEP_BREATHING,
    SHORT_WALK,
    DRINK_WATER,
    STRETCH_BODY,
    CONNECT_LOVED_ONE,
    READ_OR_JOURNAL,
}

/**
 * Exit destination chosen when closing the full-screen intervention experience.
 */
enum class InterventionExitAction {
    RETURN_TO_DEVICE_HOME,
    OPEN_COACH_HOME,
}

/**
 * High-level trigger context explaining why the calm intervention experience is shown.
 */
enum class InterventionReason {
    /** Adult content was detected in a monitored browser or local DNS lookup. */
    ADULT_CONTENT,

    /** Strict Uninstall Shield intercepted a tamper/uninstall attempt outside the disable window. */
    UNINSTALL_SHIELD,
}

/**
 * Pure-domain snapshot rendered by both the full-screen system overlay and
 * [InterventionActivity]. Contains only sanitized domain metadata (never raw URLs).
 */
data class InterventionContent(
    val quote: Quote?,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val sanitizedDomain: String? = null,
    val source: DetectionSource? = null,
    val healthySuggestions: List<HealthyActionType> = emptyList(),
    val isPreviewMode: Boolean = false,
    val reason: InterventionReason = InterventionReason.ADULT_CONTENT,
    val tamperCategory: TamperAttemptCategory? = null,
    val nextDisableWindowLabel: String? = null,
)
