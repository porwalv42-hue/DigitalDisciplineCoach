package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.AppBuildInfo

/**
 * Domain-layer contract exposing build and runtime environment metadata without
 * leaking Android framework APIs into domain or presentation layers.
 */
interface AppInfoRepository {
    fun getAppBuildInfo(): AppBuildInfo
}
