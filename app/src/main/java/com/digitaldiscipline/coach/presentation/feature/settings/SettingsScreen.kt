package com.digitaldiscipline.coach.presentation.feature.settings

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.presentation.components.CoachInfoRow
import com.digitaldiscipline.coach.presentation.components.CoachSectionHeader
import com.digitaldiscipline.coach.presentation.theme.CoachTheme
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode

@Composable
fun SettingsRoute(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onNavigateToProtection: () -> Unit,
    onNavigateToDetection: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshOnResume()
        onPauseOrDispose { }
    }

    SettingsScreen(
        uiState = uiState,
        themeMode = themeMode,
        onThemeModeSelected = onThemeModeSelected,
        onNavigateToProtection = onNavigateToProtection,
        onNavigateToDetection = onNavigateToDetection,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onNavigateToProtection: () -> Unit,
    onNavigateToDetection: () -> Unit,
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
                        text = stringResource(id = R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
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
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Text(
                text = stringResource(id = R.string.settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Appearance Section (Live Light / Dark / System theme switcher)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.settings_section_appearance))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(bottom = spacing.lg)) {
                        CoachInfoRow(
                            title = stringResource(id = R.string.settings_theme_title),
                            subtitle = stringResource(id = R.string.settings_theme_subtitle),
                            iconRes = R.drawable.ic_palette,
                            iconContentDescription = stringResource(id = R.string.cd_appearance_icon),
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        ThemeModeSelectorRow(
                            selectedThemeMode = themeMode,
                            onThemeModeSelected = onThemeModeSelected,
                            modifier = Modifier.padding(horizontal = spacing.lg),
                        )
                    }
                }
            }

            // Protection & Guardrails Skeleton Section (Prompts 06–08)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.settings_section_protection))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        CoachInfoRow(
                            title = stringResource(id = R.string.settings_protection_status_title),
                            subtitle = if (uiState.isProtectionEnabled) {
                                stringResource(id = R.string.settings_protection_status_active_subtitle)
                            } else {
                                stringResource(id = R.string.settings_protection_status_subtitle)
                            },
                            iconRes = if (uiState.isProtectionEnabled) {
                                R.drawable.ic_check_circle
                            } else {
                                R.drawable.ic_shield_calm
                            },
                            iconContentDescription = stringResource(id = R.string.cd_protection_icon),
                            modifier = Modifier.clickable(onClick = onNavigateToProtection),
                            iconContainerColor = extendedColors.calmSuccessContainer,
                            iconTint = extendedColors.onCalmSuccessContainer,
                            trailingContent = { UpcomingDisclosureIcon() },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        CoachInfoRow(
                            title = stringResource(id = R.string.settings_disable_window_title),
                            subtitle = if (uiState.isDisableWindowOpen) {
                                stringResource(id = R.string.settings_disable_window_open_subtitle)
                            } else {
                                stringResource(id = R.string.settings_disable_window_subtitle)
                            },
                            iconRes = R.drawable.ic_sun_streak,
                            iconContentDescription = stringResource(id = R.string.cd_streak_icon),
                            modifier = Modifier.clickable(onClick = onNavigateToProtection),
                            iconContainerColor = extendedColors.sunlightContainer,
                            iconTint = extendedColors.onSunlightContainer,
                            trailingContent = { UpcomingDisclosureIcon() },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        CoachInfoRow(
                            title = stringResource(id = R.string.settings_detection_title),
                            subtitle = stringResource(id = R.string.settings_detection_subtitle),
                            iconRes = R.drawable.ic_shield_calm,
                            iconContentDescription = stringResource(id = R.string.cd_protection_icon),
                            modifier = Modifier.clickable(onClick = onNavigateToDetection),
                            trailingContent = { UpcomingDisclosureIcon() },
                        )
                    }
                }
            }

            // Privacy & Local Storage Section
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.settings_section_privacy))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    CoachInfoRow(
                        title = stringResource(id = R.string.settings_privacy_local_title),
                        subtitle = stringResource(id = R.string.settings_privacy_local_subtitle),
                        iconRes = R.drawable.ic_lock_local,
                        iconContentDescription = stringResource(id = R.string.cd_privacy_icon),
                    )
                }
            }

            // About Section (wired to Prompt 01 GetAppBuildInfoUseCase)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                CoachSectionHeader(title = stringResource(id = R.string.settings_section_about))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        AboutMetadataRow(
                            label = stringResource(id = R.string.settings_about_version_title),
                            value = stringResource(
                                id = R.string.settings_about_version_value,
                                uiState.buildInfo.versionName,
                                uiState.buildInfo.versionCode,
                            ),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AboutMetadataRow(
                            label = stringResource(id = R.string.settings_about_sdk_title),
                            value = stringResource(
                                id = R.string.settings_about_sdk_value,
                                uiState.buildInfo.minSdk,
                                uiState.buildInfo.targetSdk,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun ThemeModeSelectorRow(
    selectedThemeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        ThemeMode.SYSTEM to R.string.settings_theme_system,
        ThemeMode.LIGHT to R.string.settings_theme_light,
        ThemeMode.DARK to R.string.settings_theme_dark,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (mode, labelRes) ->
            val selected = mode == selectedThemeMode
            FilterChip(
                selected = selected,
                onClick = { onThemeModeSelected(mode) },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small,
                label = {
                    Text(
                        text = stringResource(id = labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun AboutMetadataRow(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun UpcomingDisclosureIcon() {
    Icon(
        painter = painterResource(id = R.drawable.ic_chevron_right),
        contentDescription = stringResource(id = R.string.cd_navigate_forward),
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(20.dp),
    )
}

@Preview(name = "Settings Light", showBackground = true)
@Composable
private fun SettingsScreenLightPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.LIGHT) {
        SettingsScreen(
            uiState = SettingsUiState(
                buildInfo = AppBuildInfo(
                    versionName = "0.1.0",
                    versionCode = 1,
                    minSdk = 31,
                    targetSdk = 36,
                    deviceSdk = 36,
                    isDebugBuild = true,
                ),
            ),
            themeMode = ThemeMode.LIGHT,
            onThemeModeSelected = {},
            onNavigateToProtection = {},
            onNavigateToDetection = {},
        )
    }
}

@Preview(
    name = "Settings Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SettingsScreenDarkPreview() {
    DigitalDisciplineCoachTheme(themeMode = ThemeMode.DARK) {
        SettingsScreen(
            uiState = SettingsUiState(
                buildInfo = AppBuildInfo(
                    versionName = "0.1.0",
                    versionCode = 1,
                    minSdk = 31,
                    targetSdk = 36,
                    deviceSdk = 36,
                    isDebugBuild = true,
                ),
                isProtectionEnabled = true,
            ),
            themeMode = ThemeMode.DARK,
            onThemeModeSelected = {},
            onNavigateToProtection = {},
            onNavigateToDetection = {},
        )
    }
}
