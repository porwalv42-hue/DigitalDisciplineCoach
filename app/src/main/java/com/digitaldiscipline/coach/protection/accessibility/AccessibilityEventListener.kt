package com.digitaldiscipline.coach.protection.accessibility

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Modular extension point for on-device foreground window and browser content observers.
 *
 * Prompt 08 (Adult Content Detection Layer) registers URL/browser detectors through this
 * contract without coupling detection logic to Android [CoachAccessibilityService] plumbing.
 */
fun interface AccessibilityEventListener {
    fun onWindowOrContentChanged(
        packageName: String?,
        className: String?,
        rootNodeProvider: () -> AccessibilityNodeInfo?,
    )
}
