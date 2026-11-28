package com.digitaldiscipline.coach.presentation.feature.splash

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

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
    fun `splash becomes ready only after configured splash duration elapses`() = runTest(testDispatcher) {
        val viewModel = SplashViewModel()

        assertFalse(viewModel.uiState.value.isReady)

        advanceTimeBy(SplashViewModel.DEFAULT_SPLASH_DURATION_MS - 1L)
        runCurrent()
        assertFalse(viewModel.uiState.value.isReady)

        advanceTimeBy(1L)
        runCurrent()
        assertTrue(viewModel.uiState.value.isReady)
    }
}
