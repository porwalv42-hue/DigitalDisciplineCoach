package com.digitaldiscipline.coach.protection.detection

import android.view.accessibility.AccessibilityNodeInfo
import com.digitaldiscipline.coach.core.common.ApplicationScope
import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.detection.BrowserRegistry
import com.digitaldiscipline.coach.domain.detection.DetectionCandidate
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.usecase.EvaluateDetectedContentUseCase
import com.digitaldiscipline.coach.protection.accessibility.AccessibilityEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device Accessibility browser monitor registered with [CoachAccessibilityService].
 *
 * Immediately ignores non-browser packages, throttles rapid UI content-changed bursts,
 * extracts the active address bar URL strictly on-device, and dispatches evaluation to
 * [EvaluateDetectedContentUseCase] on the background [applicationScope].
 */
@Singleton
class AccessibilityBrowserMonitor @Inject constructor(
    private val browserRegistry: BrowserRegistry,
    private val evaluateDetectedContentUseCase: EvaluateDetectedContentUseCase,
    private val clockProvider: ClockProvider,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : AccessibilityEventListener {

    private val lastInspectionAtMillis = AtomicLong(0L)

    override fun onWindowOrContentChanged(
        packageName: String?,
        className: String?,
        rootNodeProvider: () -> AccessibilityNodeInfo?,
    ) {
        val browserProfile = browserRegistry.findProfile(packageName) ?: return

        val nowMillis = clockProvider.currentTimeMillis()
        val previous = lastInspectionAtMillis.get()
        if (nowMillis - previous < MIN_INSPECTION_INTERVAL_MILLIS) return
        if (!lastInspectionAtMillis.compareAndSet(previous, nowMillis)) return

        val extracted = AccessibilityUrlExtractor.extract(
            rootNode = rootNodeProvider(),
            browserProfile = browserProfile,
        ) ?: return

        val candidate = DetectionCandidate(
            rawUrlOrHost = extracted.urlText,
            source = DetectionSource.ACCESSIBILITY,
            browserPackageName = browserProfile.packageName,
            pageTitleHint = extracted.titleHint,
            observedAtEpochMillis = nowMillis,
        )

        applicationScope.launch {
            runCatching {
                evaluateDetectedContentUseCase(candidate)
            }
        }
    }

    companion object {
        const val MIN_INSPECTION_INTERVAL_MILLIS: Long = 350L
    }
}
