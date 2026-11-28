package com.digitaldiscipline.coach.presentation.theme

/**
 * User-selectable appearance modes supported across the application.
 *
 * In Prompt 02 this mode drives immediate Light/Dark switching in-memory;
 * Prompt 03 will persist the selected value in Preferences DataStore.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}
