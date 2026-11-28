package com.digitaldiscipline.coach.data.repository

import android.content.Context
import android.os.Build
import com.digitaldiscipline.coach.BuildConfig
import com.digitaldiscipline.coach.domain.model.AppBuildInfo
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Android-backed implementation of [AppInfoRepository] reading build and SDK metadata
 * from generated [BuildConfig] and runtime [Context.getApplicationInfo].
 */
class AppInfoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AppInfoRepository {

    override fun getAppBuildInfo(): AppBuildInfo {
        val appInfo = context.applicationInfo
        return AppBuildInfo(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            minSdk = appInfo.minSdkVersion,
            targetSdk = appInfo.targetSdkVersion,
            deviceSdk = Build.VERSION.SDK_INT,
            isDebugBuild = BuildConfig.DEBUG,
        )
    }
}
