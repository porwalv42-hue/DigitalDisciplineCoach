package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class GetAppBuildInfoUseCaseTest {

    @Test
    fun `invoke returns build info supplied by repository`() {
        val expected = AppBuildInfo(
            versionName = "0.1.0",
            versionCode = 1,
            minSdk = 31,
            targetSdk = 36,
            deviceSdk = 36,
            isDebugBuild = true,
        )
        val repository = object : AppInfoRepository {
            override fun getAppBuildInfo(): AppBuildInfo = expected
        }

        val useCase = GetAppBuildInfoUseCase(repository)

        assertEquals(expected, useCase())
    }
}
