package com.digitaldiscipline.coach.presentation.feature.detection

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.detection.DetectionSystemOverview
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.presentation.components.CoachInfoRow
import com.digitaldiscipline.coach.presentation.components.CoachSectionHeader
import com.digitaldiscipline.coach.presentation.components.CoachStatusPill
import com.digitaldiscipline.coach.presentation.components.MountainBackdrop
import com.digitaldiscipline.coach.presentation.feature.intervention.InterventionActivity
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import com.digitaldiscipline.coach.protection.detection.CoachVpnService
import com.digitaldiscipline.coach.protection.permission.ProtectionSystemIntents
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun DetectionStatusRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetectionStatusViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            runCatching {
                context.startService(CoachVpnService.createStartIntent(context))
            }
        }
    }

    DetectionStatusScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onOpenAccessibilitySettings = {
            ProtectionSystemIntents.openAccessibilitySettings(context)
        },
        onToggleLocalVpn = {
            if (uiState.overview.isVpnActive) {
                runCatching {
                    context.startService(CoachVpnService.createStopIntent(context))
                }
            } else {
                val consentIntent = CoachVpnService.prepareConsentIntent(context)
                if (consentIntent != null) {
                    vpnConsentLauncher.launch(consentIntent)
                } else {
                    runCatching {
                        context.startService(CoachVpnService.createStartIntent(context))
                    }
                }
            }
        },
        onClearLocalEvents = viewModel::onClearLocalEventsClicked,
        onPreviewIntervention = {
            runCatching {
                context.startActivity(
                    InterventionActivity.createIntent(
                        context = context,
                        isPreviewMode = true,
                    ),
                )
            }
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectionStatusScreen(
    uiState: DetectionStatusUiState,
    onNavigateBack: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleLocalVpn: () -> Unit,
    onClearLocalEvents: () -> Unit,
    onPreviewIntervention: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CoachTheme.spacing
    val extendedColors = CoachTheme.extendedColors
    val overview = uiState.overview

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.detection_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = stringResource(id = R.string.cd_navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            DetectionHeroCard(overview = overview)

            // Calm Intervention Experience Preview
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.detection_section_intervention))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(bottom = spacing.lg)) {
                        CoachInfoRow(
                            title = stringResource(id = R.string.detection_intervention_preview_title),
                            subtitle = stringResource(id = R.string.detection_intervention_preview_subtitle),
                            iconRes = R.drawable.ic_sun_streak,
                            iconContentDescription = stringResource(id = R.string.cd_streak_icon),
                            iconContainerColor = extendedColors.sunlightContainer,
                            iconTint = extendedColors.onSunlightContainer,
                        )
                        OutlinedButton(
                            onClick = onPreviewIntervention,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text(
                                text = stringResource(id = R.string.detection_action_preview_intervention),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Modular Detection Pipeline Section
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.detection_section_pipeline))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        DetectionLayerRow(
                            title = stringResource(id = R.string.detection_layer_accessibility_title),
                            subtitle = stringResource(
                                id = R.string.detection_layer_accessibility_subtitle,
                                overview.supportedBrowserCount,
                            ),
                            badgeText = if (overview.isAccessibilityConnected) {
                                stringResource(id = R.string.protection_badge_active)
                            } else {
                                stringResource(id = R.string.protection_badge_setup)
                            },
                            isHighlighted = overview.isAccessibilityConnected,
                            onClick = onOpenAccessibilitySettings,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        DetectionLayerRow(
                            title = stringResource(id = R.string.detection_layer_blacklist_title),
                            subtitle = stringResource(
                                id = R.string.detection_layer_blacklist_subtitle,
                                overview.blockedDomainCount,
                                overview.keywordRuleCount,
                                overview.allowlistedDomainCount,
                            ),
                            badgeText = stringResource(id = R.string.detection_badge_loaded),
                            isHighlighted = overview.blockedDomainCount > 0,
                            onClick = null,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        DetectionLayerRow(
                            title = stringResource(id = R.string.detection_layer_vpn_title),
                            subtitle = stringResource(id = R.string.detection_layer_vpn_subtitle),
                            badgeText = if (overview.isVpnActive) {
                                stringResource(id = R.string.protection_badge_active)
                            } else {
                                stringResource(id = R.string.detection_badge_ready)
                            },
                            isHighlighted = overview.isVpnActive,
                            onClick = onToggleLocalVpn,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        DetectionLayerRow(
                            title = stringResource(id = R.string.detection_layer_ai_title),
                            subtitle = stringResource(id = R.string.detection_layer_ai_subtitle),
                            badgeText = if (overview.isAiClassifierAvailable) {
                                stringResource(id = R.string.protection_badge_active)
                            } else {
                                stringResource(id = R.string.detection_badge_extensible)
                            },
                            isHighlighted = overview.isAiClassifierAvailable,
                            onClick = null,
                        )
                    }
                }
            }

            // Recent On-Device Sanitized Detections
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.detection_section_recent))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Text(
                            text = stringResource(id = R.string.detection_recent_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (overview.recentEvents.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.detection_recent_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                            overview.recentEvents.forEachIndexed { index, event ->
                                if (index > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = event.matchedDomain,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(
                                                id = R.string.detection_event_meta,
                                                event.source.label(),
                                                event.detectedLocalDate.format(dateFormatter),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = extendedColors.calmSuccessContainer,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.detection_event_badge_local),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extendedColors.onCalmSuccessContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onClearLocalEvents,
                                enabled = !uiState.isClearingHistory,
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.detection_action_clear_history),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))
        }
    }
}

@Composable
private fun DetectionHeroCard(
    overview: DetectionSystemOverview,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                showSun = false,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                CoachStatusPill(
                    text = if (overview.isProtectionEnabled) {
                        stringResource(id = R.string.detection_hero_pill_active)
                    } else {
                        stringResource(id = R.string.detection_hero_pill_standby)
                    },
                    iconRes = R.drawable.ic_shield_calm,
                    contentDescription = stringResource(id = R.string.cd_protection_icon),
                    containerColor = extendedColors.onHero.copy(alpha = 0.18f),
                    contentColor = extendedColors.onHero,
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = stringResource(id = R.string.detection_hero_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = extendedColors.onHero,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.detection_hero_subtitle,
                            overview.activeDetectorIds.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.onHeroMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetectionLayerRow(
    title: String,
    subtitle: String,
    badgeText: String,
    isHighlighted: Boolean,
    onClick: (() -> Unit)?,
) {
    val extendedColors = CoachTheme.extendedColors
    val rowModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    CoachInfoRow(
        title = title,
        subtitle = subtitle,
        iconRes = if (isHighlighted) R.drawable.ic_check_circle else R.drawable.ic_shield_calm,
        iconContentDescription = stringResource(id = R.string.cd_protection_icon),
        modifier = rowModifier,
        iconContainerColor = if (isHighlighted) {
            extendedColors.calmSuccessContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        iconTint = if (isHighlighted) {
            extendedColors.onCalmSuccessContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isHighlighted) {
                        extendedColors.calmSuccessContainer
                    } else {
                        extendedColors.sunlightContainer
                    },
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHighlighted) {
                            extendedColors.onCalmSuccessContainer
                        } else {
                            extendedColors.onSunlightContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (onClick != null) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = stringResource(id = R.string.cd_navigate_forward),
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun DetectionSource.label(): String = when (this) {
    DetectionSource.ACCESSIBILITY -> stringResource(id = R.string.detection_source_accessibility)
    DetectionSource.VPN -> stringResource(id = R.string.detection_source_vpn)
    DetectionSource.BROWSER_MONITOR -> stringResource(id = R.string.detection_source_browser)
    DetectionSource.AI_CLASSIFIER -> stringResource(id = R.string.detection_source_ai)
}

@Preview(name = "Detection Status Light", showBackground = true)
@Composable
private fun DetectionStatusLightPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        DetectionStatusScreen(
            uiState = DetectionStatusUiState(
                overview = DetectionSystemOverview(
                    isProtectionEnabled = true,
                    isAccessibilityConnected = true,
                    isVpnActive = false,
                    blockedDomainCount = 40,
                    allowlistedDomainCount = 10,
                    keywordRuleCount = 17,
                    supportedBrowserCount = 15,
                    activeDetectorIds = listOf("domain_blacklist", "url_keyword_analyzer", "on_device_ai_classifier"),
                    recentEvents = listOf(
                        DetectedContentEvent(
                            id = 1L,
                            detectedAtEpochMillis = 1_764_300_000_000L,
                            detectedLocalDate = LocalDate.of(2026, 11, 28),
                            matchedDomain = "adult-test.invalid",
                            source = DetectionSource.ACCESSIBILITY,
                            interventionShown = true,
                        ),
                    ),
                ),
                isLoading = false,
            ),
            onNavigateBack = {},
            onOpenAccessibilitySettings = {},
            onToggleLocalVpn = {},
            onClearLocalEvents = {},
            onPreviewIntervention = {},
        )
    }
}

@Preview(
    name = "Detection Status Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DetectionStatusDarkPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        DetectionStatusScreen(
            uiState = DetectionStatusUiState(
                overview = DetectionSystemOverview(
                    isProtectionEnabled = false,
                    blockedDomainCount = 40,
                    allowlistedDomainCount = 10,
                    keywordRuleCount = 17,
                    supportedBrowserCount = 15,
                    activeDetectorIds = listOf("domain_blacklist", "url_keyword_analyzer", "on_device_ai_classifier"),
                ),
                isLoading = false,
            ),
            onNavigateBack = {},
            onOpenAccessibilitySettings = {},
            onToggleLocalVpn = {},
            onClearLocalEvents = {},
            onPreviewIntervention = {},
        )
    }
}
