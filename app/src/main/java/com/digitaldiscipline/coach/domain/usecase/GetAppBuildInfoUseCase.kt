package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import javax.inject.Inject

/**
 * Retrieves current application build and SDK metadata for diagnostics and foundation views.
 */
class GetAppBuildInfoUseCase @Inject constructor(
    private val appInfoRepository: AppInfoRepository,
) {
    operator fun invoke(): AppBuildInfo = appInfoRepository.getAppBuildInfo()
}
