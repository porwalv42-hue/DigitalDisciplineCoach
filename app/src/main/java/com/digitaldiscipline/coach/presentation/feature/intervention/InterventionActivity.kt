package com.digitaldiscipline.coach.presentation.feature.intervention

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.protection.detection.LocalInterventionBus
import com.digitaldiscipline.coach.protection.intervention.SessionInterruptionController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Full-screen calm intervention Activity used both as an on-demand preview and as a
 * graceful fallback whenever Android's `SYSTEM_ALERT_WINDOW` permission is not granted.
 *
 * Configured with `excludeFromRecents="true"` and `launchMode="singleTask"` so closing
 * the intervention interrupts browsing and returns cleanly to the Home screen without
 * leaving an orphan browser session behind.
 */
@AndroidEntryPoint
class InterventionActivity : ComponentActivity() {

    private val viewModel: InterventionViewModel by viewModels()

    @Inject
    lateinit var sessionInterruptionController: SessionInterruptionController

    @Inject
    lateinit var localInterventionBus: LocalInterventionBus

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        loadFromIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Intercept Back so users never fall straight back into a blocked browser tab
            BackHandler(enabled = true) {
                handleReturnToHome(isPreviewMode = uiState.content.isPreviewMode)
            }

            DigitalDisciplineCoachTheme(themeMode = uiState.themeMode) {
                InterventionScreen(
                    content = uiState.content,
                    isRefreshingQuote = uiState.isRefreshingQuote,
                    onAnotherReflection = viewModel::onAnotherReflectionClicked,
                    onReturnToHome = {
                        handleReturnToHome(isPreviewMode = uiState.content.isPreviewMode)
                    },
                    onOpenCoachHome = {
                        handleOpenCoachHome(isPreviewMode = uiState.content.isPreviewMode)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadFromIntent(intent)
    }

    private fun loadFromIntent(sourceIntent: Intent?) {
        val domain = sourceIntent?.getStringExtra(EXTRA_SANITIZED_DOMAIN)
        val sourceName = sourceIntent?.getStringExtra(EXTRA_DETECTION_SOURCE)
        val detectionSource = sourceName?.let { name ->
            runCatching { DetectionSource.valueOf(name) }.getOrNull()
        }
        val isPreview = sourceIntent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false
        val reasonName = sourceIntent?.getStringExtra(EXTRA_INTERVENTION_REASON)
        val reason = reasonName?.let { name ->
            runCatching { InterventionReason.valueOf(name) }.getOrNull()
        } ?: InterventionReason.ADULT_CONTENT
        val tamperName = sourceIntent?.getStringExtra(EXTRA_TAMPER_CATEGORY)
        val tamperCategory = tamperName?.let { name ->
            runCatching { TamperAttemptCategory.valueOf(name) }.getOrNull()
        }
        val nextWindowLabel = sourceIntent?.getStringExtra(EXTRA_NEXT_WINDOW_LABEL)

        viewModel.initialize(
            sanitizedDomain = domain,
            source = detectionSource,
            isPreviewMode = isPreview,
            reason = reason,
            tamperCategory = tamperCategory,
            nextDisableWindowLabel = nextWindowLabel,
        )
    }

    private fun handleReturnToHome(isPreviewMode: Boolean) {
        localInterventionBus.clearLatestIntervention()
        if (!isPreviewMode) {
            sessionInterruptionController.returnToDeviceHome(this)
        }
        finishAndRemoveTask()
    }

    private fun handleOpenCoachHome(isPreviewMode: Boolean) {
        localInterventionBus.clearLatestIntervention()
        if (!isPreviewMode) {
            sessionInterruptionController.openCoachHome(this)
        }
        finishAndRemoveTask()
    }

    companion object {
        private const val EXTRA_SANITIZED_DOMAIN = "extra_sanitized_domain"
        private const val EXTRA_DETECTION_SOURCE = "extra_detection_source"
        private const val EXTRA_IS_PREVIEW = "extra_is_preview"
        private const val EXTRA_INTERVENTION_REASON = "extra_intervention_reason"
        private const val EXTRA_TAMPER_CATEGORY = "extra_tamper_category"
        private const val EXTRA_NEXT_WINDOW_LABEL = "extra_next_window_label"

        fun createIntent(
            context: Context,
            sanitizedDomain: String? = null,
            source: DetectionSource? = null,
            isPreviewMode: Boolean = false,
            reason: InterventionReason = InterventionReason.ADULT_CONTENT,
            tamperCategory: TamperAttemptCategory? = null,
            nextDisableWindowLabel: String? = null,
        ): Intent = Intent(context.applicationContext, InterventionActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
            putExtra(EXTRA_SANITIZED_DOMAIN, sanitizedDomain)
            putExtra(EXTRA_DETECTION_SOURCE, source?.name)
            putExtra(EXTRA_IS_PREVIEW, isPreviewMode)
            putExtra(EXTRA_INTERVENTION_REASON, reason.name)
            putExtra(EXTRA_TAMPER_CATEGORY, tamperCategory?.name)
            putExtra(EXTRA_NEXT_WINDOW_LABEL, nextDisableWindowLabel)
        }
    }
}
