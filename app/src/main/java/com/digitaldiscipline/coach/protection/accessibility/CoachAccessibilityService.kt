package com.digitaldiscipline.coach.protection.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Local-only Accessibility Service foundation for foreground browser and window monitoring
 * plus safe session interruption when a calm full-screen intervention is triggered.
 *
 * Strictly on-device: never logs or transmits browsing content off the device.
 */
class CoachAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeServiceRef = WeakReference(this)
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
        val rootProvider = { runCatching { rootInActiveWindow ?: event.source }.getOrNull() }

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
        activeServiceRef = null
        _isServiceConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        activeServiceRef = null
        _isServiceConnected.value = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeServiceRef: WeakReference<CoachAccessibilityService>? = null

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        private val listeners = CopyOnWriteArraySet<AccessibilityEventListener>()

        fun registerListener(listener: AccessibilityEventListener) {
            listeners.add(listener)
        }

        fun unregisterListener(listener: AccessibilityEventListener) {
            listeners.remove(listener)
        }

        /**
         * Interrupts an active browser session by navigating away from the current page
         * and returning to the device Home launcher using official Accessibility global actions.
         */
        fun interruptBrowsingSession(): Boolean {
            val service = activeServiceRef?.get() ?: return false
            val backSent = runCatching { service.performGlobalAction(GLOBAL_ACTION_BACK) }
                .getOrDefault(false)
            val homeSent = runCatching { service.performGlobalAction(GLOBAL_ACTION_HOME) }
                .getOrDefault(false)
            return homeSent || backSent
        }

        fun performHomeAction(): Boolean {
            val service = activeServiceRef?.get() ?: return false
            return runCatching { service.performGlobalAction(GLOBAL_ACTION_HOME) }
                .getOrDefault(false)
        }

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, CoachAccessibilityService::class.java)
    }
}
