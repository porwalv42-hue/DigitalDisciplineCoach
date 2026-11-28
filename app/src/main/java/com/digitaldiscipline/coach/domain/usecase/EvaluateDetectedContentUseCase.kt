package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.DetectionCandidate
import com.digitaldiscipline.coach.domain.detection.DetectionDecision
import com.digitaldiscipline.coach.domain.detection.InterventionTrigger
import com.digitaldiscipline.coach.domain.detection.TriggeredIntervention
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * End-to-end on-device coordinator invoked whenever any detection source
 * (Accessibility browser monitor, local VPN DNS inspector, or future AI classifier)
 * observes a candidate URL or hostname.
 *
 * Guarantees:
 * - No-op when protection mode is currently paused.
 * - Persists ONLY sanitized hostnames locally in Room (raw URLs are never stored).
 * - Automatically prunes local events beyond the configured retention window.
 * - NEVER resets the user's streak (per product rules, detected attempts do not cause relapse).
 * - Dispatches confirmed matches to [InterventionTrigger] for Prompt 09's calm overlay.
 */
class EvaluateDetectedContentUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val detectionEngine: ContentDetectionEngine,
    private val detectedEventRepository: DetectedEventRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val interventionTrigger: InterventionTrigger,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(candidate: DetectionCandidate): DetectionDecision {
        val status = protectionRepository.getProtectionStatus()
        if (!status.isProtectionEnabled) {
            return DetectionDecision(
                shouldIntervene = false,
                sanitizedDomain = "",
                source = candidate.source,
                browserPackageName = candidate.browserPackageName,
                decidedAtEpochMillis = candidate.observedAtEpochMillis,
            )
        }

        val decision = detectionEngine.evaluate(candidate)
        if (!decision.shouldIntervene) {
            return decision
        }

        val detectedAtMillis = decision.decidedAtEpochMillis
        val localDate = Instant
            .ofEpochMilli(detectedAtMillis)
            .atZone(clockProvider.zoneId())
            .toLocalDate()

        val event = DetectedContentEvent(
            detectedAtEpochMillis = detectedAtMillis,
            detectedLocalDate = localDate,
            matchedDomain = decision.sanitizedDomain,
            source = decision.source,
            interventionShown = true,
        )
        val eventId = detectedEventRepository.recordDetectedEvent(event)

        // Enforce local retention window without touching streak state
        val retentionDays = userPreferencesRepository.getPreferences().detectionEventRetentionDays
        val cutoffMillis = detectedAtMillis - TimeUnit.DAYS.toMillis(retentionDays.toLong())
        detectedEventRepository.pruneEventsOlderThan(cutoffMillis)

        interventionTrigger.onContentDetected(
            TriggeredIntervention(
                eventId = eventId,
                decision = decision,
            ),
        )
        return decision
    }
}
