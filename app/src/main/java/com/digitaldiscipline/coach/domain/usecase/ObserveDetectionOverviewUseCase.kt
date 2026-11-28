package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.detection.AiContentClassifier
import com.digitaldiscipline.coach.domain.detection.BrowserRegistry
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.DetectionRuntimeInspector
import com.digitaldiscipline.coach.domain.detection.DetectionSystemOverview
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Observes a live, strictly local summary of the Content Detection Engine,
 * combining protection state, Accessibility/VPN runtime status, rule counts,
 * future AI classifier availability, and recent sanitized detections.
 */
class ObserveDetectionOverviewUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val detectedEventRepository: DetectedEventRepository,
    private val blacklistProvider: DomainBlacklistProvider,
    private val browserRegistry: BrowserRegistry,
    private val detectionEngine: ContentDetectionEngine,
    private val aiContentClassifier: AiContentClassifier,
    private val runtimeInspector: DetectionRuntimeInspector,
) {
    operator fun invoke(recentLimit: Int = DEFAULT_UI_RECENT_LIMIT): Flow<DetectionSystemOverview> =
        combine(
            protectionRepository.observeProtectionStatus(),
            runtimeInspector.observeAccessibilityConnected(),
            runtimeInspector.observeVpnRunning(),
            detectedEventRepository.observeRecentEvents(limit = recentLimit),
        ) { protectionStatus, isAccessibilityConnected, isVpnRunning, recentEvents ->
            val config = blacklistProvider.getConfig()
            DetectionSystemOverview(
                isProtectionEnabled = protectionStatus.isProtectionEnabled,
                isAccessibilityConnected = isAccessibilityConnected,
                isVpnActive = isVpnRunning,
                blockedDomainCount = config.normalizedBlockedDomains.size,
                allowlistedDomainCount = config.normalizedAllowlistedDomains.size,
                keywordRuleCount = config.normalizedKeywords.size,
                supportedBrowserCount = browserRegistry.allProfiles().size,
                activeDetectorIds = detectionEngine.registeredDetectorIds,
                aiClassifierModelId = aiContentClassifier.modelId,
                isAiClassifierAvailable = aiContentClassifier.isAvailable,
                recentEvents = recentEvents,
            )
        }

    companion object {
        const val DEFAULT_UI_RECENT_LIMIT: Int = 10
    }
}
