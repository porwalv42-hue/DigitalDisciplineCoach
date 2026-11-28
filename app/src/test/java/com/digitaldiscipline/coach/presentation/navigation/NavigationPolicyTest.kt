package com.digitaldiscipline.coach.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationPolicyTest {

    @Test
    fun `bottom bar is hidden on splash and unknown routes`() {
        assertFalse(NavigationPolicy.shouldShowBottomBar(AppDestination.Splash.route))
        assertFalse(NavigationPolicy.shouldShowBottomBar(null))
        assertFalse(NavigationPolicy.shouldShowBottomBar("disable_flow/step_1"))
        assertFalse(NavigationPolicy.shouldShowBottomBar("intervention"))
    }

    @Test
    fun `bottom bar is shown on home and settings top-level routes`() {
        assertTrue(NavigationPolicy.shouldShowBottomBar(AppDestination.Home.route))
        assertTrue(NavigationPolicy.shouldShowBottomBar(AppDestination.Settings.route))
    }

    @Test
    fun `all core destinations define unique non-blank route strings`() {
        val routes = listOf(
            AppDestination.Splash.route,
            AppDestination.Home.route,
            AppDestination.Settings.route,
        )
        assertTrue(routes.all { it.isNotBlank() })
        assertEquals(routes.size, routes.toSet().size)
    }
}
