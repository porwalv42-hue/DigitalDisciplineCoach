package com.digitaldiscipline.coach.presentation.feature.settings

import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import com.digitaldiscipline.coach.domain.usecase.GetAppBuildInfoUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsViewModelTest {

    @Test
    fun `initial uiState exposes app build metadata`() {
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

        val viewModel = SettingsViewModel(GetAppBuildInfoUseCase(repository))

        assertEquals(SettingsUiState(buildInfo = expected), viewModel.uiState.value)
    }
}
