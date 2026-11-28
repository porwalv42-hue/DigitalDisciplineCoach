package com.digitaldiscipline.coach.domain.model

/**
 * Pure domain snapshot describing the running application build and Android SDK baseline.
 */
data class AppBuildInfo(
    val versionName: String,
    val versionCode: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val deviceSdk: Int,
    val isDebugBuild: Boolean,
)
