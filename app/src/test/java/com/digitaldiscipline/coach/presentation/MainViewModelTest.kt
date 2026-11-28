package com.digitaldiscipline.coach.presentation

import com.digitaldiscipline.coach.domain.model.AppThemePreference
import com.digitaldiscipline.coach.domain.model.UserPreferences
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `theme preference loads eagerly and persists updates`() = runTest(testDispatcher) {
        val fakeRepo = FakeUserPreferencesRepository(
            UserPreferences(themePreference = AppThemePreference.LIGHT),
        )
        val viewModel = MainViewModel(fakeRepo)

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isLoaded)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)

        viewModel.onThemeModeSelected(ThemeMode.DARK)
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertEquals(AppThemePreference.DARK, fakeRepo.getPreferences().themePreference)
    }

    private class FakeUserPreferencesRepository(
        initial: UserPreferences,
    ) : UserPreferencesRepository {
        private val flow = MutableStateFlow(initial)
        override fun observePreferences(): Flow<UserPreferences> = flow
        override suspend fun getPreferences(): UserPreferences = flow.value
        override suspend fun setThemePreference(themePreference: AppThemePreference) {
            flow.value = flow.value.copy(themePreference = themePreference)
        }
        override suspend fun setProtectionEnabledFlag(enabled: Boolean, timestampEpochMillis: Long) {
            flow.value = flow.value.copy(isProtectionEnabled = enabled)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(onboardingCompleted = completed)
        }
        override suspend fun setDetectionEventRetentionDays(retentionDays: Int) {
            flow.value = flow.value.copy(detectionEventRetentionDays = retentionDays)
        }
        override suspend fun setStrictUninstallShieldEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(isStrictUninstallShieldEnabled = enabled)
        }
        override suspend fun clearAllPreferences() {
            flow.value = UserPreferences()
        }
    }
}
