package com.digitaldiscipline.coach.presentation.feature.foundation

import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FoundationViewModelTest {

    @Test
    fun `initial uiState exposes build info from use case`() = runTest {
        val expected = AppBuildInfo(
            versionName = "0.1.0",
            versionCode = 1,
            minSdk = 31,
            targetSdk = 36,
            deviceSdk = 36,
            isDebugBuild = false,
        )
        val repository = object : AppInfoRepository {
            override fun getAppBuildInfo(): AppBuildInfo = expected
        }
        val viewModel = FoundationViewModel(GetAppBuildInfoUseCase(repository))

        assertEquals(FoundationUiState(buildInfo = expected), viewModel.uiState.value)
    }
}
