package com.digitaldiscipline.coach.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.presentation.common.UiState
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val isLoaded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) : UiState

/**
 * Activity-scoped ViewModel connecting persisted [UserPreferencesRepository] theme
 * preferences to [MainActivity] so Light/Dark theme selection survives app restarts.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = userPreferencesRepository.observePreferences()
        .map { prefs ->
            MainUiState(
                isLoaded = true,
                themeMode = prefs.themePreference.toThemeMode(),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = MainUiState(),
        )

    fun onThemeModeSelected(themeMode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemePreference(themeMode.toDomainPreference())
        }
    }
}

fun AppThemePreference.toThemeMode(): ThemeMode = when (this) {
    AppThemePreference.SYSTEM -> ThemeMode.SYSTEM
    AppThemePreference.LIGHT -> ThemeMode.LIGHT
    AppThemePreference.DARK -> ThemeMode.DARK
}

fun ThemeMode.toDomainPreference(): AppThemePreference = when (this) {
    ThemeMode.SYSTEM -> AppThemePreference.SYSTEM
    ThemeMode.LIGHT -> AppThemePreference.LIGHT
    ThemeMode.DARK -> AppThemePreference.DARK
}
