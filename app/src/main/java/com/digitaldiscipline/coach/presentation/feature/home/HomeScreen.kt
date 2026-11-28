package com.digitaldiscipline.coach.presentation.feature.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.presentation.components.CoachInfoRow
import com.digitaldiscipline.coach.presentation.components.CoachSectionHeader
import com.digitaldiscipline.coach.presentation.components.CoachStatusPill
import com.digitaldiscipline.coach.presentation.components.MountainBackdrop
import com.digitaldiscipline.coach.presentation.theme.CoachQuoteTextStyle
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode

@Composable
fun HomeRoute(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshGreeting()
        onPauseOrDispose { }
    }

    HomeScreen(
        uiState = uiState,
        onNavigateToSettings = onNavigateToSettings,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CoachTheme.spacing
    val extendedColors = CoachTheme.extendedColors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        HomeHeroBanner(greetingPeriod = uiState.greetingPeriod)

        // Daily Reflection skeleton (populated with ~100 curated quotes in Prompt 04)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            CoachSectionHeader(title = stringResource(id = R.string.home_section_reflection))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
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
                    Text(
                        text = stringResource(id = R.string.home_reflection_placeholder_quote),
                        style = CoachQuoteTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(id = R.string.home_reflection_placeholder_category),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Streak skeleton cards (connected to persistence & rollover engine in Prompt 05)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            CoachSectionHeader(title = stringResource(id = R.string.home_section_consistency))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                StreakMetricSkeletonCard(
                    label = stringResource(id = R.string.home_streak_current_label),
                    days = uiState.currentStreakDays,
                    modifier = Modifier.weight(1f),
                )
                StreakMetricSkeletonCard(
                    label = stringResource(id = R.string.home_streak_longest_label),
                    days = uiState.longestStreakDays,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(id = R.string.home_streak_helper_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        // Overview & Settings navigation entry point
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            CoachSectionHeader(title = stringResource(id = R.string.home_section_overview))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    CoachInfoRow(
                        title = stringResource(id = R.string.home_card_protection_title),
                        subtitle = stringResource(id = R.string.home_card_protection_subtitle),
                        iconRes = R.drawable.ic_shield_calm,
                        iconContentDescription = stringResource(id = R.string.cd_protection_icon),
                        iconContainerColor = extendedColors.calmSuccessContainer,
                        iconTint = extendedColors.onCalmSuccessContainer,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = spacing.lg),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    CoachInfoRow(
                        title = stringResource(id = R.string.home_card_privacy_title),
                        subtitle = stringResource(id = R.string.home_card_privacy_subtitle),
                        iconRes = R.drawable.ic_lock_local,
                        iconContentDescription = stringResource(id = R.string.cd_privacy_icon),
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.xs))

            FilledTonalButton(
                onClick = onNavigateToSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = stringResource(id = R.string.home_action_open_settings),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.sm))
    }
}

@Composable
private fun HomeHeroBanner(
    greetingPeriod: GreetingPeriod,
    modifier: Modifier = Modifier,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing
    val greetingText = when (greetingPeriod) {
        GreetingPeriod.MORNING -> stringResource(id = R.string.home_greeting_morning)
        GreetingPeriod.AFTERNOON -> stringResource(id = R.string.home_greeting_afternoon)
        GreetingPeriod.EVENING -> stringResource(id = R.string.home_greeting_evening)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = extendedColors.heroGradientStart),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                modifier = Modifier.matchParentSize(),
                showSun = true,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.sunlightAccent,
                )
                Text(
                    text = stringResource(id = R.string.home_hero_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = extendedColors.onHero,
                )
                Text(
                    text = stringResource(id = R.string.home_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.onHeroMuted,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                CoachStatusPill(
                    text = stringResource(id = R.string.home_protection_pill_ready),
                    iconRes = R.drawable.ic_shield_calm,
                    contentDescription = stringResource(id = R.string.cd_protection_icon),
                    containerColor = extendedColors.onHero.copy(alpha = 0.16f),
                    contentColor = extendedColors.onHero,
                )
            }
        }
    }
}

@Composable
private fun StreakMetricSkeletonCard(
    label: String,
    days: Int?,
    modifier: Modifier = Modifier,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing
    val displayValue = days?.toString() ?: stringResource(id = R.string.home_streak_placeholder_value)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(extendedColors.sunlightContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_sun_streak),
                    contentDescription = stringResource(id = R.string.cd_streak_icon),
                    tint = extendedColors.onSunlightContainer,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = displayValue,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.home_streak_days_unit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Home Light", showBackground = true)
@Composable
private fun HomeScreenLightPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        HomeScreen(
            uiState = HomeUiState(greetingPeriod = GreetingPeriod.MORNING),
            onNavigateToSettings = {},
        )
    }
}

@Preview(
    name = "Home Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenDarkPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        HomeScreen(
            uiState = HomeUiState(greetingPeriod = GreetingPeriod.EVENING),
            onNavigateToSettings = {},
        )
    }
}
