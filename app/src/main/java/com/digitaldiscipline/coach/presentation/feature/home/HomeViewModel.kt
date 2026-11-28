package com.digitaldiscipline.coach.presentation.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.usecase.EnsureQuotesSeededUseCase
import com.digitaldiscipline.coach.domain.usecase.EvaluateDailyStreakUseCase
import com.digitaldiscipline.coach.domain.usecase.GetRandomQuoteUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveProtectionStatusUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveQuotesUseCase
import com.digitaldiscipline.coach.domain.usecase.ObserveStreakUseCase
import com.digitaldiscipline.coach.presentation.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class GreetingPeriod {
    MORNING,
    AFTERNOON,
    EVENING,
}

data class HomeUiState(
    val greetingPeriod: GreetingPeriod,
    val selectedCategory: QuoteCategory? = null,
    val activeQuote: Quote? = null,
    val libraryQuotes: List<Quote> = emptyList(),
    val totalQuoteCount: Int = 0,
    val isLoadingQuote: Boolean = true,
    val currentStreakDays: Int? = null,
    val longestStreakDays: Int? = null,
    val streakStartDate: LocalDate? = null,
    val lastRelapseDate: LocalDate? = null,
    val isProtectionEnabled: Boolean = false,
) : UiState

/**
 * ViewModel for the Home dashboard.
 *
 * Coordinates local-clock greetings, the local motivational quotes engine
 * (~100 categorized reflections), and persisted daily streak evaluation
 * (current streak, longest streak, streak start date, and last relapse date).
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val clockProvider: ClockProvider,
    private val ensureQuotesSeededUseCase: EnsureQuotesSeededUseCase,
    private val getRandomQuoteUseCase: GetRandomQuoteUseCase,
    private val observeQuotesUseCase: ObserveQuotesUseCase,
    private val quoteRepository: QuoteRepository,
    private val evaluateDailyStreakUseCase: EvaluateDailyStreakUseCase,
    private val observeStreakUseCase: ObserveStreakUseCase,
    private val observeProtectionStatusUseCase: ObserveProtectionStatusUseCase,
) : ViewModel() {

    private var allQuotesCache: List<Quote> = emptyList()

    private val _uiState = MutableStateFlow(
        HomeUiState(
            greetingPeriod = resolveGreetingPeriod(clockProvider.now().hour),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeCatalog()
        observeStreak()
        observeProtectionStatus()
        initializeQuotes()
        evaluateStreak()
    }

    fun refreshGreeting() {
        val period = resolveGreetingPeriod(clockProvider.now().hour)
        _uiState.update { it.copy(greetingPeriod = period) }
    }

    /**
     * Re-evaluates device-local greeting and daily streak whenever the Home UI resumes,
     * ensuring midnight rollovers appear immediately without waiting for background work.
     */
    fun refreshOnResume() {
        refreshGreeting()
        evaluateStreak()
    }

    fun onCategorySelected(category: QuoteCategory?) {
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                libraryQuotes = filterQuotes(allQuotesCache, category),
            )
        }
        loadNextQuote(category = category, excludeCurrent = false)
    }

    fun onNextQuoteClicked() {
        loadNextQuote(
            category = _uiState.value.selectedCategory,
            excludeCurrent = true,
        )
    }

    fun onQuoteSelectedFromLibrary(quote: Quote) {
        viewModelScope.launch {
            val nowMillis = clockProvider.currentTimeMillis()
            if (quote.id != 0L) {
                quoteRepository.markQuoteShown(quoteId = quote.id, shownAtEpochMillis = nowMillis)
            }
            _uiState.update { state ->
                state.copy(
                    activeQuote = quote.copy(lastShownAtEpochMillis = nowMillis),
                    isLoadingQuote = false,
                )
            }
        }
    }

    private fun observeCatalog() {
        viewModelScope.launch {
            observeQuotesUseCase(category = null).collect { quotes ->
                allQuotesCache = quotes
                _uiState.update { state ->
                    state.copy(
                        libraryQuotes = filterQuotes(quotes, state.selectedCategory),
                        totalQuoteCount = quotes.size,
                    )
                }
            }
        }
    }

    private fun observeStreak() {
        viewModelScope.launch {
            observeStreakUseCase().collect { streak ->
                _uiState.update { state ->
                    state.copy(
                        currentStreakDays = streak.currentStreakDays,
                        longestStreakDays = streak.longestStreakDays,
                        streakStartDate = streak.streakStartDate,
                        lastRelapseDate = streak.lastRelapseDate,
                    )
                }
            }
        }
    }

    private fun observeProtectionStatus() {
        viewModelScope.launch {
            observeProtectionStatusUseCase().collect { protection ->
                _uiState.update { state ->
                    state.copy(isProtectionEnabled = protection.isProtectionEnabled)
                }
            }
        }
    }

    private fun evaluateStreak() {
        viewModelScope.launch {
            val evaluated = evaluateDailyStreakUseCase()
            _uiState.update { state ->
                state.copy(
                    currentStreakDays = evaluated.currentStreakDays,
                    longestStreakDays = evaluated.longestStreakDays,
                    streakStartDate = evaluated.streakStartDate,
                    lastRelapseDate = evaluated.lastRelapseDate,
                )
            }
        }
    }

    private fun initializeQuotes() {
        viewModelScope.launch {
            ensureQuotesSeededUseCase()
            val quote = getRandomQuoteUseCase(category = _uiState.value.selectedCategory)
            _uiState.update { state ->
                state.copy(
                    activeQuote = quote,
                    isLoadingQuote = false,
                )
            }
        }
    }

    private fun loadNextQuote(
        category: QuoteCategory?,
        excludeCurrent: Boolean,
    ) {
        viewModelScope.launch {
            val excludeIds = if (excludeCurrent) {
                _uiState.value.activeQuote?.id?.takeIf { it != 0L }?.let(::setOf).orEmpty()
            } else {
                emptySet()
            }
            val next = getRandomQuoteUseCase(category = category, excludeIds = excludeIds)
            _uiState.update { state ->
                state.copy(
                    activeQuote = next ?: state.activeQuote,
                    isLoadingQuote = false,
                )
            }
        }
    }

    private fun filterQuotes(quotes: List<Quote>, category: QuoteCategory?): List<Quote> =
        if (category == null) quotes else quotes.filter { it.category == category }

    companion object {
        fun resolveGreetingPeriod(hourOfDay: Int): GreetingPeriod = when (hourOfDay) {
            in 0..11 -> GreetingPeriod.MORNING
            in 12..16 -> GreetingPeriod.AFTERNOON
            else -> GreetingPeriod.EVENING
        }
    }
}
