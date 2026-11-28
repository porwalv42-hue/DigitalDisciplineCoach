package com.digitaldiscipline.coach.protection.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Local-only Accessibility Service foundation for foreground browser and window monitoring.
 *
 * Strictly on-device: never logs or transmits browsing content off the device.
 * Downstream detection pipelines (Prompt 08) attach via [registerListener].
 */
class CoachAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isServiceConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || listeners.isEmpty()) return

        val eventType = event.eventType
        if (
            eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            return
        }

        val packageName = event.packageName?.toString()
        val className = event.className?.toString()
        val rootProvider = { runCatching { rootInActiveWindow }.getOrNull() }

        listeners.forEach { listener ->
            runCatching {
                listener.onWindowOrContentChanged(
                    packageName = packageName,
                    className = className,
                    rootNodeProvider = rootProvider,
                )
            }
        }
    }

    override fun onInterrupt() {
        // No audio/haptic feedback stream to cancel in foundation mode.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isServiceConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isServiceConnected.value = false
        super.onDestroy()
    }

    companion object {
        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        private val listeners = CopyOnWriteArraySet<AccessibilityEventListener>()

        fun registerListener(listener: AccessibilityEventListener) {
            listeners.add(listener)
        }

        fun unregisterListener(listener: AccessibilityEventListener) {
            listeners.remove(listener)
        }

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, CoachAccessibilityService::class.java)
    }
}
