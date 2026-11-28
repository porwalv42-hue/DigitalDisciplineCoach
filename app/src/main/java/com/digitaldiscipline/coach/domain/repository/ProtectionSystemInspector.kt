package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState

/**
 * Pure domain contract for inspecting live OS protection capabilities
 * (Device Admin, Accessibility Service, Overlay, Notifications, Battery Optimization)
 * without leaking Android framework types into the domain layer.
 */
interface ProtectionSystemInspector {
    fun inspectPermissions(): ProtectionPermissionState
}
