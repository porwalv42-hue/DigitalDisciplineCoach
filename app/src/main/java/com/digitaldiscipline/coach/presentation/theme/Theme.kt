package com.digitaldiscipline.coach.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalCoachExtendedColors = staticCompositionLocalOf { LightCoachExtendedColors }
val LocalCoachSpacing = staticCompositionLocalOf { CoachSpacing() }

/**
 * Resolves whether dark mode should be active for a given [ThemeMode] and system flag.
 */
fun resolveDarkTheme(
    themeMode: ThemeMode,
    systemInDarkTheme: Boolean,
): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> systemInDarkTheme
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Application theme combining calm Light and Dark Material 3 palettes with
 * custom nature-inspired tokens ([CoachTheme.extendedColors] and [CoachTheme.spacing]).
 *
 * [dynamicColor] defaults to `false` so Digital Discipline Coach maintains its
 * consistent, calm Alpine Dawn / Quiet Forest visual identity unless explicitly enabled.
 */
@Composable
fun DigitalDisciplineCoachTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = resolveDarkTheme(
        themeMode = themeMode,
        systemInDarkTheme = isSystemInDarkTheme(),
    )

    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) DarkCoachExtendedColors else LightCoachExtendedColors

    CompositionLocalProvider(
        LocalCoachExtendedColors provides extendedColors,
        LocalCoachSpacing provides CoachSpacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CoachTypography,
            shapes = CoachShapes,
            content = content,
        )
    }
}

/**
 * Convenience accessor for Digital Discipline Coach extended design tokens.
 */
object CoachTheme {
    val extendedColors: CoachExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachExtendedColors.current

    val spacing: CoachSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachSpacing.current
}
