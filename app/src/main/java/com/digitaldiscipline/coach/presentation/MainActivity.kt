package com.digitaldiscipline.coach.presentation

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.digitaldiscipline.coach.presentation.navigation.CoachAppShell
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import com.digitaldiscipline.coach.presentation.theme.resolveDarkTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for Jetpack Compose UI.
 *
 * Installs the Android 12+ platform splash screen to prevent cold-start flashes,
 * synchronizes edge-to-edge system bar icon contrast with the active Light/Dark
 * theme, and hosts [CoachAppShell].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
            val darkTheme = resolveDarkTheme(
                themeMode = themeMode,
                systemInDarkTheme = isSystemInDarkTheme(),
            )

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.TRANSPARENT,
                        darkScrim = Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = LIGHT_NAV_SCRIM,
                        darkScrim = DARK_NAV_SCRIM,
                    ) { darkTheme },
                )
                onDispose { }
            }

            DigitalDisciplineCoachTheme(themeMode = themeMode) {
                CoachAppShell(
                    themeMode = themeMode,
                    onThemeModeSelected = { selectedMode -> themeMode = selectedMode },
                )
            }
        }
    }

    private companion object {
        val LIGHT_NAV_SCRIM: Int = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_NAV_SCRIM: Int = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}
