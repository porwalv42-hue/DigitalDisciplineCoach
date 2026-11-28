package com.digitaldiscipline.coach.presentation

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaldiscipline.coach.presentation.navigation.CoachAppShell
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.resolveDarkTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for Jetpack Compose UI.
 *
 * Installs the Android 12+ platform splash screen until initial DataStore theme
 * preferences load (preventing cold-start Light/Dark flicker), synchronizes
 * edge-to-edge system bar icon contrast with the active theme, and hosts [CoachAppShell].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !mainViewModel.uiState.value.isLoaded }
        enableEdgeToEdge()

        setContent {
            val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = mainUiState.themeMode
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
                    onThemeModeSelected = mainViewModel::onThemeModeSelected,
                )
            }
        }
    }

    private companion object {
        val LIGHT_NAV_SCRIM: Int = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_NAV_SCRIM: Int = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}
