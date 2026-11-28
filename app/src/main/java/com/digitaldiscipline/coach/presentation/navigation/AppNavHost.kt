package com.digitaldiscipline.coach.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.digitaldiscipline.coach.presentation.feature.detection.DetectionStatusRoute
import com.digitaldiscipline.coach.presentation.feature.disableflow.DisableFlowRoute
import com.digitaldiscipline.coach.presentation.feature.home.HomeRoute
import com.digitaldiscipline.coach.presentation.feature.protection.ProtectionRoute
import com.digitaldiscipline.coach.presentation.feature.settings.SettingsRoute
import com.digitaldiscipline.coach.presentation.feature.splash.SplashRoute
import com.digitaldiscipline.coach.presentation.theme.ThemeMode

private const val TRANSITION_ENTER_MS = 320
private const val TRANSITION_EXIT_MS = 220

/**
 * Root navigation shell hosting the persistent bottom bar for top-level destinations
 * and full-bleed transitions for immersive screens such as Splash.
 */
@Composable
fun CoachAppShell(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = NavigationPolicy.shouldShowBottomBar(currentRoute)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                CoachBottomNavigationBar(
                    currentRoute = currentRoute,
                    onSelectDestination = { destination ->
                        navController.navigateToTopLevel(destination.destination)
                    },
                )
            }
        },
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            themeMode = themeMode,
            onThemeModeSelected = onThemeModeSelected,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        )
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.Splash.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(TRANSITION_ENTER_MS)) },
        exitTransition = { fadeOut(animationSpec = tween(TRANSITION_EXIT_MS)) },
        popEnterTransition = { fadeIn(animationSpec = tween(TRANSITION_ENTER_MS)) },
        popExitTransition = { fadeOut(animationSpec = tween(TRANSITION_EXIT_MS)) },
    ) {
        composable(route = AppDestination.Splash.route) {
            SplashRoute(
                onSplashCompleted = {
                    navController.navigate(AppDestination.Home.route) {
                        popUpTo(AppDestination.Splash.route) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(route = AppDestination.Home.route) {
            HomeRoute(
                onNavigateToProtection = {
                    navController.navigate(AppDestination.Protection.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToSettings = {
                    navController.navigateToTopLevel(AppDestination.Settings)
                },
            )
        }

        composable(route = AppDestination.Settings.route) {
            SettingsRoute(
                themeMode = themeMode,
                onThemeModeSelected = onThemeModeSelected,
                onNavigateToProtection = {
                    navController.navigate(AppDestination.Protection.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToDetection = {
                    navController.navigate(AppDestination.Detection.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(route = AppDestination.Protection.route) {
            ProtectionRoute(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDisableFlow = {
                    navController.navigate(AppDestination.DisableFlow.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(route = AppDestination.DisableFlow.route) {
            DisableFlowRoute(
                onContinueProtection = {
                    navController.popBackStack()
                },
                onProtectionDisabled = {
                    navController.popBackStack()
                },
            )
        }

        composable(route = AppDestination.Detection.route) {
            DetectionStatusRoute(
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}

@Composable
private fun CoachBottomNavigationBar(
    currentRoute: String?,
    onSelectDestination: (TopLevelDestination) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        TopLevelDestination.entries.forEach { item ->
            val selected = currentRoute == item.destination.route
            val label = stringResource(id = item.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectDestination(item) },
                icon = {
                    Icon(
                        painter = painterResource(
                            id = if (selected) item.selectedIconRes else item.unselectedIconRes,
                        ),
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

private fun NavHostController.navigateToTopLevel(destination: AppDestination) {
    navigate(destination.route) {
        popUpTo(AppDestination.Home.route) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
