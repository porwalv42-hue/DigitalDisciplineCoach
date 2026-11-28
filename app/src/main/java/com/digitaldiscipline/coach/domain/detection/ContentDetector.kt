package com.digitaldiscipline.coach.domain.detection

/**
 * Pluggable detection strategy evaluated by [ContentDetectionEngine].
 *
 * Extension point: add custom heuristics, local DNS category lists, or on-device ML
 * classifiers by implementing [ContentDetector] and registering them in DI.
 */
interface ContentDetector {
    val id: String
    val priority: Int
    suspend fun evaluate(
        candidate: DetectionCandidate,
        analysis: UrlAnalysisResult,
    ): DetectionSignal
}

/**
 * Privacy-safe, strictly on-device input payload for future AI/ML classification models.
 */
data class AiClassificationRequest(
    val sanitizedDomain: String,
    val registeredDomain: String,
    val contentTokens: Set<String>,
    val pageTitleHint: String? = null,
    val browserPackageName: String? = null,
)

/**
 * Classification result produced by an on-device [AiContentClassifier].
 */
data class AiClassificationResult(
    val isAdultContent: Boolean,
    val confidence: Float,
    val label: String,
    val modelId: String,
) {
    init {
        require(confidence in 0f..1f) { "confidence must be in [0f, 1f], was $confidence" }
    }
}

/**
 * Future AI extension contract for on-device classification (e.g., LiteRT / TensorFlow Lite /
 * ONNX Runtime running strictly offline without uploading browsing data).
 */
interface AiContentClassifier {
    val modelId: String
    val isAvailable: Boolean
    suspend fun classify(request: AiClassificationRequest): AiClassificationResult
}

/**
 * Default placeholder implementation when no local ML model is bundled yet.
 */
class NoOpAiContentClassifier : AiContentClassifier {
    override val modelId: String = "none-on-device-ready"
    override val isAvailable: Boolean = false

    override suspend fun classify(request: AiClassificationRequest): AiClassificationResult =
        AiClassificationResult(
            isAdultContent = false,
            confidence = 0f,
            label = "unavailable",
            modelId = modelId,
        )
}

/**
 * High-priority deterministic detector matching normalized hosts & subdomains against
 * the local configurable [DomainBlacklistProvider].
 */
class BlacklistDomainDetector(
    private val blacklistProvider: DomainBlacklistProvider,
) : ContentDetector {
    override val id: String = DETECTOR_ID
    override val priority: Int = 100

    override suspend fun evaluate(
        candidate: DetectionCandidate,
        analysis: UrlAnalysisResult,
    ): DetectionSignal {
        if (!analysis.isValidCandidate) {
            return DetectionSignal.noMatch(id, "Invalid web host candidate")
        }

        val config = blacklistProvider.getConfig()
        return when (val match = DomainBlacklistMatcher.matchDomain(analysis.normalizedHost, config)) {
            is BlacklistMatchResult.BlockedByDomain -> DetectionSignal(
                detectorId = id,
                matched = true,
                confidence = 1.0f,
                reason = "Matched local domain blacklist",
                matchedRule = match.matchedRule,
                matchedDomain = analysis.normalizedHost,
            )
            is BlacklistMatchResult.Allowlisted -> DetectionSignal.noMatch(
                detectorId = id,
                reason = "Explicitly allowlisted (${match.matchedRule})",
            )
            else -> DetectionSignal.noMatch(id)
        }
    }

    companion object {
        const val DETECTOR_ID: String = "domain_blacklist"
    }
}

/**
 * Secondary URL analysis detector inspecting tokenized subdomain, URL path, query,
 * and optional page-title tokens against word-boundary adult keywords.
 */
class UrlKeywordDetector(
    private val blacklistProvider: DomainBlacklistProvider,
) : ContentDetector {
    override val id: String = DETECTOR_ID
    override val priority: Int = 60

    override suspend fun evaluate(
        candidate: DetectionCandidate,
        analysis: UrlAnalysisResult,
    ): DetectionSignal {
        if (!analysis.isValidCandidate) {
            return DetectionSignal.noMatch(id, "Invalid URL candidate")
        }

        val config = blacklistProvider.getConfig()
        return when (
            val match = DomainBlacklistMatcher.matchUrlKeywords(
                analysis = analysis,
                pageTitleHint = candidate.pageTitleHint,
                config = config,
                pageUrl = candidate.rawUrlOrHost,
            )
        ) {
            is BlacklistMatchResult.BlockedByKeyword -> DetectionSignal(
                detectorId = id,
                matched = true,
                confidence = if (match.matchedKeywords.size >= 2) 0.90f else 0.80f,
                reason = "Matched explicit URL keyword token(s)",
                matchedRule = match.matchedKeywords.sorted().joinToString(","),
                matchedDomain = analysis.normalizedHost,
            )
            is BlacklistMatchResult.Allowlisted -> DetectionSignal.noMatch(
                detectorId = id,
                reason = "Explicitly allowlisted (${match.matchedRule})",
            )
            else -> DetectionSignal.noMatch(id)
        }
    }

    companion object {
        const val DETECTOR_ID: String = "url_keyword_analyzer"
    }
}

/**
 * Adapter plugging an on-device [AiContentClassifier] seamlessly into [ContentDetectionEngine].
 */
class AiClassifierContentDetector(
    private val classifier: AiContentClassifier,
) : ContentDetector {
    override val id: String = DETECTOR_ID
    override val priority: Int = 40

    override suspend fun evaluate(
        candidate: DetectionCandidate,
        analysis: UrlAnalysisResult,
    ): DetectionSignal {
        if (!classifier.isAvailable || !analysis.isValidCandidate) {
            return DetectionSignal.noMatch(id, "On-device AI classifier not active")
        }

        val result = classifier.classify(
            AiClassificationRequest(
                sanitizedDomain = analysis.normalizedHost,
                registeredDomain = analysis.registeredDomain,
                contentTokens = analysis.allContentTokens,
                pageTitleHint = candidate.pageTitleHint,
                browserPackageName = candidate.browserPackageName,
            ),
        )

        return if (result.isAdultContent) {
            DetectionSignal(
                detectorId = id,
                matched = true,
                confidence = result.confidence,
                reason = "On-device AI classifier (${result.modelId}): ${result.label}",
                matchedRule = result.label,
                matchedDomain = analysis.normalizedHost,
            )
        } else {
            DetectionSignal.noMatch(id, "Classified safe by ${result.modelId}")
        }
    }

    companion object {
        const val DETECTOR_ID: String = "on_device_ai_classifier"
    }
}
