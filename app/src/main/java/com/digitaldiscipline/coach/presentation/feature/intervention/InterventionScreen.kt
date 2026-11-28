package com.digitaldiscipline.coach.presentation.feature.intervention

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.intervention.HealthyActionType
import com.digitaldiscipline.coach.domain.intervention.InterventionContent
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.presentation.components.CoachStatusPill
import com.digitaldiscipline.coach.presentation.components.NatureInterventionBackdrop
import com.digitaldiscipline.coach.presentation.components.labelRes
import com.digitaldiscipline.coach.presentation.theme.CoachQuoteTextStyle
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode

/**
 * Calm, nature-inspired full-screen blocking intervention UI shared seamlessly by
 * both the Android system overlay (`TYPE_APPLICATION_OVERLAY`) and [InterventionActivity].
 *
 * Tone guarantee: zero shame, zero guilt, zero fear-based language — focuses solely
 * on breathing, self-respect, streak reassurance, and positive healthy redirection.
 */
@Composable
fun InterventionScreen(
    content: InterventionContent,
    isRefreshingQuote: Boolean,
    onAnotherReflection: () -> Unit,
    onReturnToHome: () -> Unit,
    onOpenCoachHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing

    val displayedQuote = content.quote?.text
        ?: stringResource(id = R.string.home_reflection_placeholder_quote)
    val categoryLabel = content.quote?.category?.let { stringResource(id = it.labelRes()) }
        ?: stringResource(id = R.string.quote_category_mental_peace)

    Box(modifier = modifier.fillMaxSize()) {
        NatureInterventionBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xl),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top calm header & nature grounding message
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                val isShieldBlock = content.reason == InterventionReason.UNINSTALL_SHIELD
                val badgeText = when {
                    content.isPreviewMode -> stringResource(id = R.string.intervention_badge_preview)
                    isShieldBlock -> stringResource(id = R.string.intervention_badge_shield)
                    else -> stringResource(id = R.string.intervention_badge_active)
                }
                val headlineText = if (isShieldBlock) {
                    stringResource(id = R.string.intervention_shield_headline)
                } else {
                    stringResource(id = R.string.intervention_headline)
                }
                val subtitleText = when {
                    isShieldBlock && !content.nextDisableWindowLabel.isNullOrBlank() ->
                        stringResource(
                            id = R.string.intervention_shield_subtitle_with_window,
                            content.nextDisableWindowLabel,
                        )
                    isShieldBlock ->
                        stringResource(id = R.string.intervention_shield_subtitle_default)
                    else ->
                        stringResource(id = R.string.intervention_subtitle)
                }

                CoachStatusPill(
                    text = badgeText,
                    iconRes = R.drawable.ic_shield_calm,
                    contentDescription = stringResource(id = R.string.cd_protection_icon),
                    containerColor = extendedColors.onHero.copy(alpha = 0.18f),
                    contentColor = extendedColors.onHero,
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = headlineText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = extendedColors.onHero,
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.onHeroMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.lg))

            // Main frosted motivational quote & positive reinforcement card
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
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

                        AnimatedContent(
                            targetState = displayedQuote,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(280)) togetherWith
                                    fadeOut(animationSpec = tween(180))
                            },
                            label = "intervention_quote_transition",
                        ) { quoteText ->
                            Text(
                                text = quoteText,
                                style = CoachQuoteTextStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_sun_streak),
                                    contentDescription = stringResource(id = R.string.cd_streak_icon),
                                    tint = extendedColors.onSunlightContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (content.currentStreakDays > 0) {
                                        stringResource(
                                            id = R.string.intervention_streak_protected,
                                            content.currentStreakDays,
                                        )
                                    } else {
                                        stringResource(id = R.string.intervention_streak_fresh)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            TextButton(
                                onClick = onAnotherReflection,
                                enabled = !isRefreshingQuote,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_refresh),
                                    contentDescription = stringResource(id = R.string.cd_refresh_quote),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(id = R.string.intervention_action_another_quote),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                // Healthy redirection ideas card
                if (content.healthySuggestions.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Text(
                                text = stringResource(id = R.string.intervention_healthy_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            content.healthySuggestions.forEach { action ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                    Text(
                                        text = action.label(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.lg))

            // Primary exit actions: interrupt browsing session & return safely to Home
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Button(
                    onClick = onReturnToHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.intervention_action_return_home),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }

                OutlinedButton(
                    onClick = onOpenCoachHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, extendedColors.onHero.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extendedColors.onHero,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.intervention_action_open_coach),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthyActionType.label(): String = when (this) {
    HealthyActionType.DEEP_BREATHING -> stringResource(id = R.string.intervention_habit_breathe)
    HealthyActionType.SHORT_WALK -> stringResource(id = R.string.intervention_habit_walk)
    HealthyActionType.DRINK_WATER -> stringResource(id = R.string.intervention_habit_water)
    HealthyActionType.STRETCH_BODY -> stringResource(id = R.string.intervention_habit_stretch)
    HealthyActionType.CONNECT_LOVED_ONE -> stringResource(id = R.string.intervention_habit_connect)
    HealthyActionType.READ_OR_JOURNAL -> stringResource(id = R.string.intervention_habit_read)
}

@Preview(name = "Intervention Light", showBackground = true)
@Composable
private fun InterventionScreenLightPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        InterventionScreen(
            content = InterventionContent(
                quote = Quote(
                    id = 1L,
                    text = "Every moment you step back from impulse is a quiet victory for your peace of mind.",
                    category = QuoteCategory.MENTAL_PEACE,
                ),
                currentStreakDays = 14,
                longestStreakDays = 21,
                sanitizedDomain = "adult-test.invalid",
                source = DetectionSource.ACCESSIBILITY,
                healthySuggestions = listOf(
                    HealthyActionType.DEEP_BREATHING,
                    HealthyActionType.SHORT_WALK,
                    HealthyActionType.DRINK_WATER,
                ),
                isPreviewMode = false,
            ),
            isRefreshingQuote = false,
            onAnotherReflection = {},
            onReturnToHome = {},
            onOpenCoachHome = {},
        )
    }
}

@Preview(
    name = "Intervention Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun InterventionScreenDarkPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        InterventionScreen(
            content = InterventionContent(
                quote = Quote(
                    id = 2L,
                    text = "Self-respect grows quietly each time you honor the promise you made to yourself.",
                    category = QuoteCategory.SELF_RESPECT,
                ),
                currentStreakDays = 0,
                healthySuggestions = listOf(
                    HealthyActionType.DEEP_BREATHING,
                    HealthyActionType.STRETCH_BODY,
                    HealthyActionType.CONNECT_LOVED_ONE,
                ),
                isPreviewMode = true,
            ),
            isRefreshingQuote = false,
            onAnotherReflection = {},
            onReturnToHome = {},
            onOpenCoachHome = {},
        )
    }
}
