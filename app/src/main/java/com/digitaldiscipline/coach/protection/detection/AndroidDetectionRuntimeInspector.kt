package com.digitaldiscipline.coach.protection.detection

import com.digitaldiscipline.coach.domain.detection.DetectionRuntimeInspector
import com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges Android-layer Accessibility and VPN service connectivity flows to the
 * pure-Kotlin domain contract [DetectionRuntimeInspector].
 */
@Singleton
class AndroidDetectionRuntimeInspector @Inject constructor() : DetectionRuntimeInspector {

    override fun observeAccessibilityConnected(): Flow<Boolean> =
        CoachAccessibilityService.isServiceConnected

    override fun observeVpnRunning(): Flow<Boolean> =
        CoachVpnService.isVpnRunning
}
