package com.digitaldiscipline.coach.presentation.feature.protection

import android.Manifest
import android.content.res.Configuration
import android.os.Build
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
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.presentation.components.CoachInfoRow
import com.digitaldiscipline.coach.presentation.components.CoachSectionHeader
import com.digitaldiscipline.coach.presentation.components.CoachStatusPill
import com.digitaldiscipline.coach.presentation.components.MountainBackdrop
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import com.digitaldiscipline.coach.protection.permission.ProtectionSystemIntents
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun ProtectionRoute(
    onNavigateBack: () -> Unit,
    onNavigateToDisableFlow: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProtectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            ProtectionSystemIntents.openNotificationSettings(context)
        }
        viewModel.refreshCapabilities()
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshCapabilities()
        onPauseOrDispose { }
    }

    ProtectionScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onEnableProtection = viewModel::onEnableProtectionClicked,
        onStartDisableFlow = onNavigateToDisableFlow,
        onStrictUninstallShieldToggled = viewModel::onStrictUninstallShieldToggled,
        onConfigureDeviceAdmin = {
            ProtectionSystemIntents.openDeviceAdminActivation(context)
        },
        onConfigureAccessibility = {
            ProtectionSystemIntents.openAccessibilitySettings(context)
        },
        onConfigureOverlay = {
            ProtectionSystemIntents.openOverlayPermissionSettings(context)
        },
        onConfigureNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                ProtectionSystemIntents.openNotificationSettings(context)
            }
        },
        onConfigureBattery = {
            ProtectionSystemIntents.openBatteryOptimizationSettings(context)
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectionScreen(
    uiState: ProtectionUiState,
    onNavigateBack: () -> Unit,
    onEnableProtection: () -> Unit,
    onStartDisableFlow: () -> Unit,
    onStrictUninstallShieldToggled: (Boolean) -> Unit,
    onConfigureDeviceAdmin: () -> Unit,
    onConfigureAccessibility: () -> Unit,
    onConfigureOverlay: () -> Unit,
    onConfigureNotifications: () -> Unit,
    onConfigureBattery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CoachTheme.spacing
    val extendedColors = CoachTheme.extendedColors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.protection_screen_title),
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
            ProtectionReadinessHeroCard(
                uiState = uiState,
                onEnableProtection = onEnableProtection,
            )

            // Safeguards & Android Permissions Checklist
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.protection_section_safeguards))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        SafeguardChecklistRow(
                            title = stringResource(id = R.string.protection_item_device_admin_title),
                            subtitle = stringResource(id = R.string.protection_item_device_admin_subtitle),
                            isGranted = uiState.permissions.isDeviceAdminActive,
                            onClick = onConfigureDeviceAdmin,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SafeguardChecklistRow(
                            title = stringResource(id = R.string.protection_item_accessibility_title),
                            subtitle = stringResource(id = R.string.protection_item_accessibility_subtitle),
                            isGranted = uiState.permissions.isAccessibilityServiceEnabled,
                            onClick = onConfigureAccessibility,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SafeguardChecklistRow(
                            title = stringResource(id = R.string.protection_item_overlay_title),
                            subtitle = stringResource(id = R.string.protection_item_overlay_subtitle),
                            isGranted = uiState.permissions.isOverlayPermissionGranted,
                            onClick = onConfigureOverlay,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SafeguardChecklistRow(
                            title = stringResource(id = R.string.protection_item_notifications_title),
                            subtitle = stringResource(id = R.string.protection_item_notifications_subtitle),
                            isGranted = uiState.permissions.isNotificationPermissionGranted,
                            onClick = onConfigureNotifications,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SafeguardChecklistRow(
                            title = stringResource(id = R.string.protection_item_battery_title),
                            subtitle = stringResource(id = R.string.protection_item_battery_subtitle),
                            isGranted = uiState.permissions.isBatteryOptimizationIgnored,
                            onClick = onConfigureBattery,
                        )
                    }
                }
            }

            // Strict Uninstall & Settings Tamper Shield Section
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.protection_section_uninstall_shield))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    val nextWindowFormatter = DateTimeFormatter.ofLocalizedDateTime(
                        FormatStyle.MEDIUM,
                        FormatStyle.SHORT,
                    )
                    val shieldNote = when {
                        !uiState.permissions.isAccessibilityServiceEnabled ->
                            stringResource(id = R.string.protection_shield_needs_accessibility_note)
                        uiState.isStrictShieldLockedOn && uiState.disableWindowStatus != null ->
                            stringResource(
                                id = R.string.protection_shield_locked_note,
                                uiState.disableWindowStatus.nextWindowStart.format(nextWindowFormatter),
                            )
                        else ->
                            stringResource(id = R.string.protection_shield_standby_note)
                    }

                    Column(modifier = Modifier.padding(bottom = spacing.md)) {
                        CoachInfoRow(
                            title = stringResource(id = R.string.protection_shield_title),
                            subtitle = stringResource(id = R.string.protection_shield_subtitle),
                            iconRes = if (uiState.isStrictUninstallShieldEnabled) {
                                R.drawable.ic_check_circle
                            } else {
                                R.drawable.ic_shield_calm
                            },
                            iconContentDescription = stringResource(id = R.string.cd_protection_icon),
                            iconContainerColor = if (uiState.isStrictUninstallShieldEnabled) {
                                extendedColors.calmSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            iconTint = if (uiState.isStrictUninstallShieldEnabled) {
                                extendedColors.onCalmSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            trailingContent = {
                                Switch(
                                    checked = uiState.isStrictUninstallShieldEnabled,
                                    onCheckedChange = onStrictUninstallShieldToggled,
                                    enabled = !uiState.isStrictShieldLockedOn,
                                )
                            },
                        )

                        Text(
                            text = shieldNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = spacing.lg),
                        )
                    }
                }
            }

            // Disable Window Accountability Section (Disable button strictly hidden outside allowed window)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.protection_section_accountability))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
                    val nextWindowFormatter = DateTimeFormatter.ofLocalizedDateTime(
                        FormatStyle.MEDIUM,
                        FormatStyle.SHORT,
                    )
                    val windowStatus = uiState.disableWindowStatus
                    val windowSubtitle = when {
                        windowStatus == null ->
                            stringResource(id = R.string.protection_window_card_subtitle)
                        windowStatus.isWithinAllowedWindow ->
                            stringResource(
                                id = R.string.protection_window_open_subtitle,
                                windowStatus.schedule.endTimeExclusive.format(timeFormatter),
                            )
                        else ->
                            stringResource(
                                id = R.string.protection_window_closed_next_subtitle,
                                windowStatus.nextWindowStart.format(nextWindowFormatter),
                            )
                    }

                    Column(modifier = Modifier.padding(bottom = if (uiState.shouldShowDisableOption) spacing.lg else 0.dp)) {
                        CoachInfoRow(
                            title = stringResource(id = R.string.protection_window_card_title),
                            subtitle = windowSubtitle,
                            iconRes = R.drawable.ic_sun_streak,
                            iconContentDescription = stringResource(id = R.string.cd_streak_icon),
                            iconContainerColor = extendedColors.sunlightContainer,
                            iconTint = extendedColors.onSunlightContainer,
                        )

                        // Strictly hidden outside Wednesday 10:00–16:00 local time window
                        if (uiState.shouldShowDisableOption) {
                            OutlinedButton(
                                onClick = onStartDisableFlow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.lg),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.protection_action_disable),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Transparent Android Platform Boundaries Card
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.protection_section_platform_notes))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    CoachInfoRow(
                        title = stringResource(id = R.string.protection_limitations_title),
                        subtitle = stringResource(id = R.string.protection_limitations_subtitle),
                        iconRes = R.drawable.ic_lock_local,
                        iconContentDescription = stringResource(id = R.string.cd_privacy_icon),
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))
        }
    }
}

@Composable
private fun ProtectionReadinessHeroCard(
    uiState: ProtectionUiState,
    onEnableProtection: () -> Unit,
) {
    val extendedColors = CoachTheme.extendedColors
    val spacing = CoachTheme.spacing

    val statusBadgeText = when (uiState.readiness) {
        SafeguardReadiness.FULLY_PROTECTED -> stringResource(id = R.string.protection_status_fully_active)
        SafeguardReadiness.PARTIALLY_ACTIVE -> stringResource(id = R.string.protection_status_partially_active)
        SafeguardReadiness.SETUP_REQUIRED -> stringResource(id = R.string.protection_status_setup_required)
        SafeguardReadiness.INACTIVE -> stringResource(id = R.string.protection_status_inactive)
    }

    val headlineText = if (uiState.isProtectionEnabled) {
        stringResource(id = R.string.protection_hero_active_title)
    } else {
        stringResource(id = R.string.protection_hero_inactive_title)
    }

    val subtitleText = if (uiState.isProtectionEnabled) {
        stringResource(
            id = R.string.protection_hero_active_subtitle,
            uiState.grantedSafeguardsCount,
            uiState.totalSafeguardsCount,
        )
    } else {
        stringResource(id = R.string.protection_hero_inactive_subtitle)
    }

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
                    text = statusBadgeText,
                    iconRes = if (uiState.readiness == SafeguardReadiness.FULLY_PROTECTED) {
                        R.drawable.ic_check_circle
                    } else {
                        R.drawable.ic_shield_calm
                    },
                    contentDescription = stringResource(id = R.string.cd_protection_icon),
                    containerColor = extendedColors.onHero.copy(alpha = 0.18f),
                    contentColor = extendedColors.onHero,
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = headlineText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = extendedColors.onHero,
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.onHeroMuted,
                    )
                }

                if (!uiState.isProtectionEnabled) {
                    Button(
                        onClick = onEnableProtection,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            text = stringResource(id = R.string.protection_action_enable),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeguardChecklistRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    onClick: () -> Unit,
) {
    val extendedColors = CoachTheme.extendedColors
    val badgeText = if (isGranted) {
        stringResource(id = R.string.protection_badge_active)
    } else {
        stringResource(id = R.string.protection_badge_setup)
    }

    CoachInfoRow(
        title = title,
        subtitle = subtitle,
        iconRes = if (isGranted) R.drawable.ic_check_circle else R.drawable.ic_shield_calm,
        iconContentDescription = stringResource(id = R.string.cd_protection_icon),
        modifier = Modifier.clickable(onClick = onClick),
        iconContainerColor = if (isGranted) {
            extendedColors.calmSuccessContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        iconTint = if (isGranted) {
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
                    color = if (isGranted) {
                        extendedColors.calmSuccessContainer
                    } else {
                        extendedColors.sunlightContainer
                    },
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGranted) {
                            extendedColors.onCalmSuccessContainer
                        } else {
                            extendedColors.onSunlightContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = stringResource(id = R.string.cd_navigate_forward),
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    )
}

@Preview(name = "Protection Light", showBackground = true)
@Composable
private fun ProtectionScreenLightPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        ProtectionScreen(
            uiState = ProtectionUiState(
                status = ProtectionStatus(isProtectionEnabled = true),
                permissions = ProtectionPermissionState(
                    isDeviceAdminActive = true,
                    isAccessibilityServiceEnabled = true,
                    isOverlayPermissionGranted = false,
                    isNotificationPermissionGranted = true,
                    isBatteryOptimizationIgnored = false,
                ),
                readiness = SafeguardReadiness.PARTIALLY_ACTIVE,
            ),
            onNavigateBack = {},
            onEnableProtection = {},
            onStartDisableFlow = {},
            onStrictUninstallShieldToggled = {},
            onConfigureDeviceAdmin = {},
            onConfigureAccessibility = {},
            onConfigureOverlay = {},
            onConfigureNotifications = {},
            onConfigureBattery = {},
        )
    }
}

@Preview(
    name = "Protection Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProtectionScreenDarkPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        ProtectionScreen(
            uiState = ProtectionUiState(
                status = ProtectionStatus(isProtectionEnabled = false),
                permissions = ProtectionPermissionState(),
                readiness = SafeguardReadiness.INACTIVE,
            ),
            onNavigateBack = {},
            onEnableProtection = {},
            onStartDisableFlow = {},
            onStrictUninstallShieldToggled = {},
            onConfigureDeviceAdmin = {},
            onConfigureAccessibility = {},
            onConfigureOverlay = {},
            onConfigureNotifications = {},
            onConfigureBattery = {},
        )
    }
}
