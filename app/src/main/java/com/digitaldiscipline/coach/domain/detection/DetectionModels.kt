package com.digitaldiscipline.coach.domain.detection

import com.digitaldiscipline.coach.domain.model.DetectionSource

/**
 * In-memory, privacy-minimized URL analysis breakdown used transiently during
 * on-device content evaluation.
 *
 * Raw URL paths and query strings are NEVER persisted to disk or transmitted off-device.
 */
data class UrlAnalysisResult(
    val normalizedHost: String,
    val registeredDomain: String,
    val subdomainLabels: List<String>,
    val pathTokens: List<String>,
    val queryTokens: List<String>,
    val hasExplicitScheme: Boolean,
    val isValidCandidate: Boolean,
) {
    val allContentTokens: Set<String>
        get() = buildSet {
            addAll(subdomainLabels)
            addAll(pathTokens)
            addAll(queryTokens)
        }

    companion object {
        val INVALID: UrlAnalysisResult = UrlAnalysisResult(
            normalizedHost = "",
            registeredDomain = "",
            subdomainLabels = emptyList(),
            pathTokens = emptyList(),
            queryTokens = emptyList(),
            hasExplicitScheme = false,
            isValidCandidate = false,
        )
    }
}

/**
 * Raw observation produced by an on-device monitoring source (Accessibility Service,
 * Browser Monitor, local VPN DNS inspector, or future AI pipeline).
 */
data class DetectionCandidate(
    val rawUrlOrHost: String,
    val source: DetectionSource,
    val browserPackageName: String? = null,
    val pageTitleHint: String? = null,
    val observedAtEpochMillis: Long,
)

/**
 * Individual detection verdict emitted by a single [ContentDetector] plugin.
 */
data class DetectionSignal(
    val detectorId: String,
    val matched: Boolean,
    val confidence: Float,
    val reason: String,
    val matchedRule: String? = null,
    val matchedDomain: String? = null,
) {
    init {
        require(confidence in 0f..1f) { "confidence must be in [0f, 1f], was $confidence" }
    }

    companion object {
        fun noMatch(detectorId: String, reason: String = "No match"): DetectionSignal =
            DetectionSignal(
                detectorId = detectorId,
                matched = false,
                confidence = 0f,
                reason = reason,
            )
    }
}

/**
 * Aggregated result from [ContentDetectionEngine] across all registered detectors.
 */
data class DetectionDecision(
    val shouldIntervene: Boolean,
    val sanitizedDomain: String,
    val source: DetectionSource,
    val browserPackageName: String? = null,
    val highestConfidence: Float = 0f,
    val signals: List<DetectionSignal> = emptyList(),
    val suppressedByCooldown: Boolean = false,
    val decidedAtEpochMillis: Long,
) {
    val winningSignal: DetectionSignal?
        get() = signals
            .filter { it.matched }
            .maxByOrNull { it.confidence }
}

/**
 * Declarative browser fingerprint used by on-device Accessibility monitoring to
 * recognize supported Android browsers and locate their URL address bar nodes.
 */
data class BrowserProfile(
    val packageName: String,
    val displayName: String,
    val urlBarViewIds: List<String>,
)
