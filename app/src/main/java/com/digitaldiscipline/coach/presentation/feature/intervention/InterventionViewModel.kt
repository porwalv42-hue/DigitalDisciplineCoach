package com.digitaldiscipline.coach.presentation.feature.intervention

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.domain.intervention.InterventionContent
import com.digitaldiscipline.coach.domain.intervention.InterventionReason
import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.protection.tamper.TamperAttemptCategory
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.domain.usecase.PrepareInterventionContentUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InterventionUiState(
    val content: InterventionContent = InterventionContent(quote = null),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isLoading: Boolean = true,
    val isRefreshingQuote: Boolean = false,
) : UiState

/**
 * ViewModel driving [InterventionActivity].
 *
 * Loads a fresh random motivational quote, live streak reassurance, curated healthy
 * replacement suggestions, and the user's persisted Light/Dark/System theme mode.
 */
@HiltViewModel
class InterventionViewModel @Inject constructor(
    private val prepareInterventionContentUseCase: PrepareInterventionContentUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterventionUiState())
    val uiState: StateFlow<InterventionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userPreferencesRepository.observePreferences().collect { prefs ->
                _uiState.update { it.copy(themeMode = prefs.themePreference.toThemeMode()) }
            }
        }
    }

    fun initialize(
        sanitizedDomain: String? = null,
        source: DetectionSource? = null,
        isPreviewMode: Boolean = false,
        reason: InterventionReason = InterventionReason.ADULT_CONTENT,
        tamperCategory: TamperAttemptCategory? = null,
        nextDisableWindowLabel: String? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val content = prepareInterventionContentUseCase(
                sanitizedDomain = sanitizedDomain,
                source = source,
                isPreviewMode = isPreviewMode,
                reason = reason,
                tamperCategory = tamperCategory,
                nextDisableWindowLabel = nextDisableWindowLabel,
            )
            _uiState.update {
                it.copy(
                    content = content,
                    isLoading = false,
                )
            }
        }
    }

    fun onAnotherReflectionClicked() {
        if (_uiState.value.isRefreshingQuote) return
        val currentQuoteId = _uiState.value.content.quote?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingQuote = true) }
            val nextQuote = prepareInterventionContentUseCase.refreshQuote(excludeQuoteId = currentQuoteId)
            _uiState.update { state ->
                state.copy(
                    content = if (nextQuote != null) {
                        state.content.copy(quote = nextQuote)
                    } else {
                        state.content
                    },
                    isRefreshingQuote = false,
                )
            }
        }
    }

    private fun AppThemePreference.toThemeMode(): ThemeMode = when (this) {
        AppThemePreference.SYSTEM -> ThemeMode.SYSTEM
        AppThemePreference.LIGHT -> ThemeMode.LIGHT
        AppThemePreference.DARK -> ThemeMode.DARK
    }
}
