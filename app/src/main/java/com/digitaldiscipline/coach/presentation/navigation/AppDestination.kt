package com.digitaldiscipline.coach.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.digitaldiscipline.coach.R

/**
 * Strongly typed navigation destinations for Digital Discipline Coach.
 *
 * Future prompts will extend this sealed hierarchy with dedicated destinations for:
 * - Protection setup & permissions (Prompt 06)
 * - 3-step motivational disable workflow (Prompt 07)
 * - Full-screen calm intervention experience (Prompt 09)
 */
sealed interface AppDestination {
    val route: String

    data object Splash : AppDestination {
        override val route: String = "splash"
    }

    data object Home : AppDestination {
        override val route: String = "home"
    }

    data object Settings : AppDestination {
        override val route: String = "settings"
    }

    data object Protection : AppDestination {
        override val route: String = "protection"
    }

    data object DisableFlow : AppDestination {
        override val route: String = "disable_flow"
    }

    data object Detection : AppDestination {
        override val route: String = "detection"
    }
}

/**
 * Primary destinations exposed in the bottom navigation bar.
 */
enum class TopLevelDestination(
    val destination: AppDestination,
    @StringRes val labelRes: Int,
    @DrawableRes val unselectedIconRes: Int,
    @DrawableRes val selectedIconRes: Int,
) {
    HOME(
        destination = AppDestination.Home,
        labelRes = R.string.nav_home,
        unselectedIconRes = R.drawable.ic_nav_home,
        selectedIconRes = R.drawable.ic_nav_home_filled,
    ),
    SETTINGS(
        destination = AppDestination.Settings,
        labelRes = R.string.nav_settings,
        unselectedIconRes = R.drawable.ic_nav_settings,
        selectedIconRes = R.drawable.ic_nav_settings_filled,
    ),
}

/**
 * Pure navigation chrome visibility rules, separated for deterministic JVM testing.
 */
object NavigationPolicy {
    val topLevelRoutes: Set<String> = TopLevelDestination.entries
        .map { it.destination.route }
        .toSet()

    fun isTopLevelRoute(route: String?): Boolean = route != null && route in topLevelRoutes

    fun shouldShowBottomBar(currentRoute: String?): Boolean = isTopLevelRoute(currentRoute)
}
