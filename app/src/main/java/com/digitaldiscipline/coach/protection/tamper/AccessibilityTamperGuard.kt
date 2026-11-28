package com.digitaldiscipline.coach.protection.tamper

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.core.common.ApplicationScope
import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.domain.protection.tamper.TamperGuardPolicy
import com.digitaldiscipline.coach.domain.protection.tamper.TamperWindowSnapshot
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.EvaluateDisableWindowUseCase
import com.digitaldiscipline.coach.protection.accessibility.AccessibilityEventListener
import com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
import com.digitaldiscipline.coach.protection.intervention.InterventionCoordinator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device Accessibility Settings & Uninstall Shield ("Strict Uninstall Shield").
 *
 * Registered alongside [AccessibilityBrowserMonitor] on [CoachAccessibilityService].
 * When Protection Mode and Strict Uninstall Shield are enabled and the live device clock
 * is outside the allowed Wednesday 10:00–16:00 disable window, intercepts attempts to:
 * - Uninstall Digital Discipline Coach via Package Installer or launcher dialogs
 * - Deactivate Device Admin for Digital Discipline Coach
 * - Open App Info / Force Stop / Clear Data for Digital Discipline Coach
 * - Disable Digital Discipline Coach inside Accessibility Settings
 * - Alter System Date & Time to bypass the Wednesday disable window
 *
 * Strictly on-device: never logs Settings content, never transmits data, never resets streaks,
 * and stands down automatically during the Wednesday 10:00–16:00 disable window.
 */
@Singleton
class AccessibilityTamperGuard @Inject constructor(
    @ApplicationContext private val context: Context,
    private val protectionRepository: ProtectionRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val protectionSystemInspector: ProtectionSystemInspector,
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
    private val interventionCoordinator: InterventionCoordinator,
    private val clockProvider: ClockProvider,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : AccessibilityEventListener {

    @Volatile
    private var isProtectionEnabled: Boolean = false

    @Volatile
    private var isStrictShieldEnabled: Boolean = true

    private val lastInspectionAtMillis = AtomicLong(0L)
    private val lastBlockedAtMillis = AtomicLong(0L)

    init {
        applicationScope.launch {
            protectionRepository.observeProtectionStatus().collect { status ->
                isProtectionEnabled = status.isProtectionEnabled
            }
        }
        applicationScope.launch {
            userPreferencesRepository.observePreferences().collect { prefs ->
                isStrictShieldEnabled = prefs.isStrictUninstallShieldEnabled
            }
        }
    }

    override fun onWindowOrContentChanged(
        packageName: String?,
        className: String?,
        rootNodeProvider: () -> AccessibilityNodeInfo?,
    ) {
        if (!isProtectionEnabled || !isStrictShieldEnabled) return
        if (!TamperGuardPolicy.isMonitoredPackage(packageName)) return

        val nowMillis = clockProvider.currentTimeMillis()
        val prevInspect = lastInspectionAtMillis.get()
        if (nowMillis - prevInspect < MIN_INSPECTION_INTERVAL_MILLIS) return
        if (!lastInspectionAtMillis.compareAndSet(prevInspect, nowMillis)) return

        val windowStatus = evaluateDisableWindowUseCase()
        if (windowStatus.isWithinAllowedWindow) return

        val rootNode = rootNodeProvider() ?: return
        val visibleTexts = extractBoundedWindowTexts(rootNode)
        if (visibleTexts.isEmpty()) return

        val livePermissions = runCatching { protectionSystemInspector.inspectPermissions() }.getOrNull()
        val snapshot = TamperWindowSnapshot(
            packageName = packageName.orEmpty(),
            className = className,
            visibleTexts = visibleTexts,
            appDisplayName = context.getString(R.string.app_name),
            appPackageName = context.packageName,
            isDeviceAdminActive = livePermissions?.isDeviceAdminActive ?: false,
            isAccessibilityServiceEnabled = livePermissions?.isAccessibilityServiceEnabled ?: true,
        )

        val decision = TamperGuardPolicy.evaluate(
            snapshot = snapshot,
            isProtectionEnabled = isProtectionEnabled,
            isStrictShieldEnabled = isStrictShieldEnabled,
            isWithinDisableWindow = windowStatus.isWithinAllowedWindow,
        )

        if (!decision.shouldBlock) return

        // Always navigate away immediately from the guarded Settings / Uninstall dialog
        CoachAccessibilityService.interruptBrowsingSession()

        // Cooldown prevents spamming duplicate overlays during rapid Settings transition events
        val prevBlock = lastBlockedAtMillis.get()
        if (nowMillis - prevBlock < INTERVENTION_COOLDOWN_MILLIS) return
        if (!lastBlockedAtMillis.compareAndSet(prevBlock, nowMillis)) return

        val category = decision.category ?: TamperAttemptCategory.UNINSTALL_APP
        interventionCoordinator.onTamperAttemptBlocked(
            category = category,
            nextWindowStart = windowStatus.nextWindowStart,
        )
    }

    private fun extractBoundedWindowTexts(root: AccessibilityNodeInfo): List<String> {
        val collected = ArrayList<String>(32)
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)
        var visited = 0

        while (stack.isNotEmpty() && visited < MAX_INSPECTED_NODES) {
            val (node, depth) = stack.removeLast()
            visited++

            val text = runCatching { node.text?.toString()?.trim() }.getOrNull()
            if (!text.isNullOrEmpty()) {
                collected.add(text.take(MAX_TEXT_LENGTH))
            }
            val desc = runCatching { node.contentDescription?.toString()?.trim() }.getOrNull()
            if (!desc.isNullOrEmpty() && desc != text) {
                collected.add(desc.take(MAX_TEXT_LENGTH))
            }

            if (depth < MAX_TREE_DEPTH) {
                val childCount = runCatching { node.childCount }.getOrDefault(0)
                for (index in (childCount - 1) downTo 0) {
                    val child = runCatching { node.getChild(index) }.getOrNull() ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return collected
    }

    companion object {
        const val MIN_INSPECTION_INTERVAL_MILLIS: Long = 150L
        const val INTERVENTION_COOLDOWN_MILLIS: Long = 1_200L
        private const val MAX_INSPECTED_NODES: Int = 120
        private const val MAX_TREE_DEPTH: Int = 10
        private const val MAX_TEXT_LENGTH: Int = 120
    }
}
