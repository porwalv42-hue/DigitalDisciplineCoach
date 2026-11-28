package com.digitaldiscipline.coach.domain.detection

import java.util.concurrent.ConcurrentHashMap

/**
 * Modular, extensible on-device adult-content detection orchestrator.
 *
 * Pipeline stages:
 * 1. Analyze & normalize raw URL/host via [UrlAnalyzer] (rejecting non-web URIs).
 * 2. Check allowlist-first rules via [DomainBlacklistProvider] to avoid false positives.
 * 3. Run all registered [ContentDetector] plugins ordered by descending priority
 *    (Domain Blacklist -> URL Keywords -> On-Device AI Classifier -> custom plugins).
 * 4. Apply confidence threshold ([interventionThreshold]) and per-domain cooldown
 *    deduplication so high-frequency Accessibility/DNS bursts trigger cleanly once.
 */
class ContentDetectionEngine(
    private val blacklistProvider: DomainBlacklistProvider,
    detectors: List<ContentDetector>,
    private val interventionThreshold: Float = DEFAULT_INTERVENTION_THRESHOLD,
    private val cooldownWindowMillis: Long = DEFAULT_COOLDOWN_WINDOW_MILLIS,
) {
    private val orderedDetectors: List<ContentDetector> = detectors.sortedByDescending { it.priority }
    private val lastTriggeredByDomain = ConcurrentHashMap<String, Long>()

    val registeredDetectorIds: List<String>
        get() = orderedDetectors.map { it.id }

    suspend fun evaluate(candidate: DetectionCandidate): DetectionDecision {
        val analysis = UrlAnalyzer.analyze(candidate.rawUrlOrHost)
        if (!analysis.isValidCandidate) {
            return DetectionDecision(
                shouldIntervene = false,
                sanitizedDomain = "",
                source = candidate.source,
                browserPackageName = candidate.browserPackageName,
                decidedAtEpochMillis = candidate.observedAtEpochMillis,
            )
        }

        // Allowlist takes immediate precedence across all detectors
        val blacklistConfig = blacklistProvider.getConfig()
        val domainMatch = DomainBlacklistMatcher.matchDomain(analysis.normalizedHost, blacklistConfig)
        if (domainMatch is BlacklistMatchResult.Allowlisted) {
            return DetectionDecision(
                shouldIntervene = false,
                sanitizedDomain = analysis.normalizedHost,
                source = candidate.source,
                browserPackageName = candidate.browserPackageName,
                signals = listOf(
                    DetectionSignal.noMatch(
                        detectorId = "allowlist_guard",
                        reason = "Explicitly allowlisted (${domainMatch.matchedRule})",
                    ),
                ),
                decidedAtEpochMillis = candidate.observedAtEpochMillis,
            )
        }

        val signals = mutableListOf<DetectionSignal>()
        for (detector in orderedDetectors) {
            val signal = detector.evaluate(candidate = candidate, analysis = analysis)
            signals += signal
            // Short-circuit when a definitive match (confidence >= 1.0f) fires
            if (signal.matched && signal.confidence >= 1.0f) {
                break
            }
        }

        val highestConfidence = signals
            .filter { it.matched }
            .maxOfOrNull { it.confidence }
            ?: 0f

        val rawMatch = highestConfidence >= interventionThreshold
        if (!rawMatch) {
            return DetectionDecision(
                shouldIntervene = false,
                sanitizedDomain = analysis.normalizedHost,
                source = candidate.source,
                browserPackageName = candidate.browserPackageName,
                highestConfidence = highestConfidence,
                signals = signals,
                decidedAtEpochMillis = candidate.observedAtEpochMillis,
            )
        }

        val suppressed = isWithinCooldown(
            domain = analysis.normalizedHost,
            nowMillis = candidate.observedAtEpochMillis,
        )
        if (!suppressed) {
            lastTriggeredByDomain[analysis.normalizedHost] = candidate.observedAtEpochMillis
        }

        return DetectionDecision(
            shouldIntervene = !suppressed,
            sanitizedDomain = analysis.normalizedHost,
            source = candidate.source,
            browserPackageName = candidate.browserPackageName,
            highestConfidence = highestConfidence,
            signals = signals,
            suppressedByCooldown = suppressed,
            decidedAtEpochMillis = candidate.observedAtEpochMillis,
        )
    }

    fun resetCooldowns() {
        lastTriggeredByDomain.clear()
    }

    private fun isWithinCooldown(domain: String, nowMillis: Long): Boolean {
        if (cooldownWindowMillis <= 0L) return false
        val previous = lastTriggeredByDomain[domain] ?: return false
        val delta = nowMillis - previous
        return delta in 0L until cooldownWindowMillis
    }

    companion object {
        const val DEFAULT_INTERVENTION_THRESHOLD: Float = 0.75f
        const val DEFAULT_COOLDOWN_WINDOW_MILLIS: Long = 5_000L
    }
}
