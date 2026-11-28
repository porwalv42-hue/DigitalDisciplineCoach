package com.digitaldiscipline.coach.protection.intervention

import android.content.Context
import com.digitaldiscipline.coach.core.common.ApplicationScope
import com.digitaldiscipline.coach.domain.detection.TriggeredIntervention
import com.digitaldiscipline.coach.domain.intervention.InterventionContent
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.PrepareInterventionContentUseCase
import com.digitaldiscipline.coach.presentation.feature.intervention.InterventionActivity
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import com.digitaldiscipline.coach.protection.detection.InterventionListener
import com.digitaldiscipline.coach.protection.detection.LocalInterventionBus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Connects Prompt 08's [LocalInterventionBus] to Prompt 09's full-screen calm
 * intervention experience.
 *
 * Delivery strategy (Android 12–16 compliant):
 * 1. Immediately interrupts the active browsing session via [SessionInterruptionController].
 * 2. Prepares a random motivational quote, streak reassurance, and healthy reset suggestions.
 * 3. Renders a full-screen `TYPE_APPLICATION_OVERLAY` Compose window via
 *    [InterventionOverlayManager] when overlay permission is granted; gracefully falls back
 *    to [InterventionActivity] otherwise.
 */
@Singleton
class InterventionCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prepareInterventionContentUseCase: PrepareInterventionContentUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val overlayManager: InterventionOverlayManager,
    private val sessionInterruptionController: SessionInterruptionController,
    private val localInterventionBus: LocalInterventionBus,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : InterventionListener {

    @Volatile
    private var currentOverlayContent: InterventionContent? = null

    override fun onInterventionTriggered(intervention: TriggeredIntervention) {
        // Step 1: Interrupt active browser session immediately
        sessionInterruptionController.interruptBrowsingSession()

        applicationScope.launch {
            val content = prepareInterventionContentUseCase(
                sanitizedDomain = intervention.decision.sanitizedDomain,
                source = intervention.decision.source,
                isPreviewMode = false,
            )
            currentOverlayContent = content

            val themeMode = userPreferencesRepository
                .getPreferences()
                .themePreference
                .toThemeMode()

            // Step 2: Prefer real full-screen system overlay when permitted
            val displayedAsOverlay = overlayManager.showOverlay(
                initialContent = content,
                themeMode = themeMode,
                onAnotherReflection = ::refreshOverlayQuote,
                onReturnToHome = ::dismissOverlayToDeviceHome,
                onOpenCoachHome = ::dismissOverlayToCoachHome,
            )

            // Step 3: Graceful full-screen Activity fallback if overlay permission isn't granted
            if (!displayedAsOverlay) {
                launchActivityFallback(intervention)
            }
        }
    }

    /**
     * Triggered by [AccessibilityTamperGuard] when an unauthorized uninstall, force-stop,
     * safeguard-revocation, or clock-change attempt is blocked outside the Wednesday window.
     */
    fun onTamperAttemptBlocked(
        category: TamperAttemptCategory,
        nextWindowStart: ZonedDateTime,
    ) {
        sessionInterruptionController.interruptBrowsingSession()

        val nextWindowLabel = nextWindowStart.format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT),
        )

        applicationScope.launch {
            val content = prepareInterventionContentUseCase(
                isPreviewMode = false,
                reason = InterventionReason.UNINSTALL_SHIELD,
                tamperCategory = category,
                nextDisableWindowLabel = nextWindowLabel,
            )
            currentOverlayContent = content

            val themeMode = userPreferencesRepository
                .getPreferences()
                .themePreference
                .toThemeMode()

            val displayedAsOverlay = overlayManager.showOverlay(
                initialContent = content,
                themeMode = themeMode,
                onAnotherReflection = ::refreshOverlayQuote,
                onReturnToHome = ::dismissOverlayToDeviceHome,
                onOpenCoachHome = ::dismissOverlayToCoachHome,
            )

            if (!displayedAsOverlay) {
                val intent = InterventionActivity.createIntent(
                    context = context,
                    isPreviewMode = false,
                    reason = InterventionReason.UNINSTALL_SHIELD,
                    tamperCategory = category,
                    nextDisableWindowLabel = nextWindowLabel,
                )
                runCatching { context.startActivity(intent) }
            }
        }
    }

    fun launchPreview(callerContext: Context) {
        val intent = InterventionActivity.createIntent(
            context = callerContext,
            isPreviewMode = true,
        )
        runCatching { callerContext.startActivity(intent) }
    }

    private fun refreshOverlayQuote() {
        val snapshot = currentOverlayContent ?: return
        applicationScope.launch {
            overlayManager.setRefreshingQuote(true)
            val nextQuote = prepareInterventionContentUseCase.refreshQuote(
                excludeQuoteId = snapshot.quote?.id,
            )
            val updated = if (nextQuote != null) snapshot.copy(quote = nextQuote) else snapshot
            currentOverlayContent = updated
            overlayManager.updateContent(content = updated, isRefreshing = false)
        }
    }

    private fun dismissOverlayToDeviceHome() {
        applicationScope.launch {
            localInterventionBus.clearLatestIntervention()
            currentOverlayContent = null
            overlayManager.dismissOverlay()
            sessionInterruptionController.returnToDeviceHome(context)
        }
    }

    private fun dismissOverlayToCoachHome() {
        applicationScope.launch {
            localInterventionBus.clearLatestIntervention()
            currentOverlayContent = null
            overlayManager.dismissOverlay()
            sessionInterruptionController.openCoachHome(context)
        }
    }

    private fun launchActivityFallback(intervention: TriggeredIntervention) {
        val intent = InterventionActivity.createIntent(
            context = context,
            sanitizedDomain = intervention.decision.sanitizedDomain,
            source = intervention.decision.source,
            isPreviewMode = false,
        )
        runCatching { context.startActivity(intent) }
    }

    private fun AppThemePreference.toThemeMode(): ThemeMode = when (this) {
        AppThemePreference.SYSTEM -> ThemeMode.SYSTEM
        AppThemePreference.LIGHT -> ThemeMode.LIGHT
        AppThemePreference.DARK -> ThemeMode.DARK
    }
}
