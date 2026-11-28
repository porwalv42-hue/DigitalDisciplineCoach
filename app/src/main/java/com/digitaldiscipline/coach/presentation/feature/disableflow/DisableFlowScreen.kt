package com.digitaldiscipline.coach.presentation.feature.disableflow

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowStatus
import com.digitaldiscipline.coach.presentation.components.CoachStatusPill
import com.digitaldiscipline.coach.presentation.components.MountainBackdrop
import com.digitaldiscipline.coach.presentation.components.labelRes
import com.digitaldiscipline.coach.presentation.theme.CoachQuoteTextStyle
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun DisableFlowRoute(
    onContinueProtection: () -> Unit,
    onProtectionDisabled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DisableFlowViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshWindowOnResume()
        onPauseOrDispose { }
    }

    LaunchedEffect(uiState.disableCompleted) {
        if (uiState.disableCompleted) {
            onProtectionDisabled()
        }
    }

    DisableFlowScreen(
        uiState = uiState,
        onContinueProtection = onContinueProtection,
        onDisableAnyway = viewModel::onDisableAnywayClicked,
        onFinalDisable = viewModel::onFinalDisableClicked,
        modifier = modifier,
    )
}

@Composable
fun DisableFlowScreen(
    uiState: DisableFlowUiState,
    onContinueProtection: () -> Unit,
    onDisableAnyway: () -> Unit,
    onFinalDisable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        extendedColors.heroGradientStart,
                        extendedColors.heroGradientMiddle,
                        extendedColors.heroGradientEnd,
                    ),
                ),
            ),
    ) {
        MountainBackdrop(
            modifier = Modifier.fillMaxSize(),
            showSun = true,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xl),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top step indicator
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoachStatusPill(
                        text = if (uiState.isWindowOpen) {
                            stringResource(
                                id = R.string.disable_flow_step_badge,
                                uiState.currentStep,
                                uiState.totalSteps,
                            )
                        } else {
                            stringResource(id = R.string.disable_flow_window_closed_badge)
                        },
                        iconRes = R.drawable.ic_shield_calm,
                        contentDescription = stringResource(id = R.string.cd_protection_icon),
                        containerColor = extendedColors.onHero.copy(alpha = 0.16f),
                        contentColor = extendedColors.onHero,
                    )
                }

                if (uiState.isWindowOpen) {
                    LinearProgressIndicator(
                        progress = { uiState.currentStep.toFloat() / uiState.totalSteps.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = extendedColors.sunlightAccent,
                        trackColor = extendedColors.onHero.copy(alpha = 0.22f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.xl))

            if (!uiState.isWindowOpen) {
                WindowClosedNoticeCard(
                    onContinueProtection = onContinueProtection,
                )
            } else {
                MotivationalStepContent(
                    uiState = uiState,
                    onContinueProtection = onContinueProtection,
                    onDisableAnyway = onDisableAnyway,
                    onFinalDisable = onFinalDisable,
                )
            }

            Spacer(modifier = Modifier.height(spacing.md))
        }
    }
}

@Composable
private fun MotivationalStepContent(
    uiState: DisableFlowUiState,
    onContinueProtection: () -> Unit,
    onDisableAnyway: () -> Unit,
    onFinalDisable: () -> Unit,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing

    val stepHeading = when (uiState.currentStep) {
        1 -> stringResource(id = R.string.disable_flow_step_1_title)
        2 -> stringResource(id = R.string.disable_flow_step_2_title)
        else -> stringResource(id = R.string.disable_flow_step_3_title)
    }

    val quoteText = uiState.activeQuote?.text
        ?: stringResource(id = R.string.home_reflection_placeholder_quote)
    val categoryLabel = uiState.activeQuote?.category?.let { stringResource(id = it.labelRes()) }
        ?: stringResource(id = R.string.quote_category_self_respect)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xl)) {
        Text(
            text = stepHeading,
            style = MaterialTheme.typography.headlineMedium,
            color = extendedColors.onHero,
        )

        AnimatedContent(
            targetState = uiState.currentStep to quoteText,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith
                    fadeOut(animationSpec = tween(200))
            },
            label = "disable_flow_step_quote",
        ) { (_, displayedQuote) ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(extendedColors.sunlightContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_quote_mark),
                                contentDescription = stringResource(id = R.string.cd_quote_icon),
                                tint = extendedColors.onSunlightContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = displayedQuote,
                        style = CoachQuoteTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (uiState.isFinalStep) {
                        Text(
                            text = stringResource(
                                id = R.string.disable_flow_final_streak_note,
                                uiState.currentStreakDays,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Actions: prominent Continue Protection, deliberate secondary Disable action
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Button(
                onClick = onContinueProtection,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(
                    text = stringResource(id = R.string.disable_flow_action_continue_protection),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            OutlinedButton(
                onClick = if (uiState.isFinalStep) onFinalDisable else onDisableAnyway,
                enabled = !uiState.isSubmittingDisable,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extendedColors.onHero.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = extendedColors.onHero,
                ),
            ) {
                Text(
                    text = if (uiState.isFinalStep) {
                        stringResource(id = R.string.disable_flow_action_final_disable)
                    } else {
                        stringResource(id = R.string.disable_flow_action_disable_anyway)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun WindowClosedNoticeCard(
    onContinueProtection: () -> Unit,
) {
    val spacing = CoachTheme.spacing

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
    ) {
        Column(
            modifier = Modifier.padding(spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.disable_flow_window_closed_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(id = R.string.disable_flow_window_closed_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onContinueProtection,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = stringResource(id = R.string.disable_flow_action_continue_protection),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Preview(name = "Disable Flow Step 1 Light", showBackground = true)
@Composable
private fun DisableFlowStep1Preview() {
    val wednesday = ZonedDateTime.of(2026, 12, 2, 11, 30, 0, 0, ZoneId.of("UTC"))
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        DisableFlowScreen(
            uiState = DisableFlowUiState(
                currentStep = 1,
                quotes = listOf(
                    Quote(
                        id = 1L,
                        text = "Pause for ten calm breaths, and you reclaim authorship over your next decision.",
                        category = QuoteCategory.DISCIPLINE,
                    ),
                ),
                currentStreakDays = 14,
                windowStatus = DisableWindowStatus(
                    isWithinAllowedWindow = true,
                    evaluatedAt = wednesday,
                    schedule = DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW,
                    nextWindowStart = wednesday.plusWeeks(1),
                    currentWindowEnd = wednesday.withHour(16).withMinute(0),
                ),
                isLoading = false,
            ),
            onContinueProtection = {},
            onDisableAnyway = {},
            onFinalDisable = {},
        )
    }
}

@Preview(
    name = "Disable Flow Step 3 Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DisableFlowStep3DarkPreview() {
    val wednesday = ZonedDateTime.of(2026, 12, 2, 14, 0, 0, 0, ZoneId.of("UTC"))
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        DisableFlowScreen(
            uiState = DisableFlowUiState(
                currentStep = 3,
                quotes = listOf(
                    Quote(id = 1L, text = "Quote 1", category = QuoteCategory.DISCIPLINE),
                    Quote(id = 2L, text = "Quote 2", category = QuoteCategory.HEALTH),
                    Quote(
                        id = 3L,
                        text = "Self-respect grows quietly every time you keep a promise you made to yourself.",
                        category = QuoteCategory.SELF_RESPECT,
                    ),
                ),
                currentStreakDays = 14,
                windowStatus = DisableWindowStatus(
                    isWithinAllowedWindow = true,
                    evaluatedAt = wednesday,
                    schedule = DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW,
                    nextWindowStart = wednesday.plusWeeks(1),
                    currentWindowEnd = wednesday.withHour(16).withMinute(0),
                ),
                isLoading = false,
            ),
            onContinueProtection = {},
            onDisableAnyway = {},
            onFinalDisable = {},
        )
    }
}
