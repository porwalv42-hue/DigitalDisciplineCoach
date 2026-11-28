package com.digitaldiscipline.coach.domain.detection

import com.digitaldiscipline.coach.domain.model.DetectedContentEvent

/**
 * Payload forwarded to the intervention layer whenever [ContentDetectionEngine]
 * confirms an adult-content attempt while protection is enabled.
 */
data class TriggeredIntervention(
    val eventId: Long,
    val decision: DetectionDecision,
)

/**
 * Clean extension point connecting Prompt 08's detection engine to Prompt 09's
 * full-screen calm intervention overlay without coupling domain logic to Android UI.
 */
interface InterventionTrigger {
    fun onContentDetected(intervention: TriggeredIntervention)
}

/**
 * Local-only runtime status snapshot for the Detection Engine UI overview.
 */
data class DetectionSystemOverview(
    val isProtectionEnabled: Boolean = false,
    val isAccessibilityConnected: Boolean = false,
    val isVpnActive: Boolean = false,
    val blockedDomainCount: Int = 0,
    val allowlistedDomainCount: Int = 0,
    val keywordRuleCount: Int = 0,
    val supportedBrowserCount: Int = 0,
    val activeDetectorIds: List<String> = emptyList(),
    val aiClassifierModelId: String = "",
    val isAiClassifierAvailable: Boolean = false,
    val recentEvents: List<DetectedContentEvent> = emptyList(),
)
