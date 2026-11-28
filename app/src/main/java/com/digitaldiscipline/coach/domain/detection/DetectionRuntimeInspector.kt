package com.digitaldiscipline.coach.domain.detection

import kotlinx.coroutines.flow.Flow

/**
 * Pure domain contract exposing live Android monitoring service connectivity
 * (Accessibility Service & local VPN foundation) without leaking Android types
 * into the domain layer.
 */
interface DetectionRuntimeInspector {
    fun observeAccessibilityConnected(): Flow<Boolean>
    fun observeVpnRunning(): Flow<Boolean>
}
