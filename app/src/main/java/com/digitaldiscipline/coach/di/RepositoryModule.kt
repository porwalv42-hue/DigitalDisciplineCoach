package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.data.repository.AppInfoRepositoryImpl
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds data-layer repository implementations to their domain-layer interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAppInfoRepository(
        appInfoRepositoryImpl: AppInfoRepositoryImpl,
    ): AppInfoRepository
}
