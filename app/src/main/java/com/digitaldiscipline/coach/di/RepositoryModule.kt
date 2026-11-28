package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.data.local.quotes.ResourceQuoteCatalogDataSource
import com.digitaldiscipline.coach.data.repository.AppInfoRepositoryImpl
import com.digitaldiscipline.coach.data.repository.DetectedEventRepositoryImpl
import com.digitaldiscipline.coach.data.repository.ProtectionRepositoryImpl
import com.digitaldiscipline.coach.data.repository.QuoteRepositoryImpl
import com.digitaldiscipline.coach.data.repository.StreakRepositoryImpl
import com.digitaldiscipline.coach.data.repository.UserPreferencesRepositoryImpl
import com.digitaldiscipline.coach.domain.repository.AppInfoRepository
import com.digitaldiscipline.coach.domain.repository.DetectedEventRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import com.digitaldiscipline.coach.domain.repository.QuoteRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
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

    @Binds
    @Singleton
    abstract fun bindQuoteRepository(
        quoteRepositoryImpl: QuoteRepositoryImpl,
    ): QuoteRepository

    @Binds
    @Singleton
    abstract fun bindQuoteCatalogProvider(
        resourceQuoteCatalogDataSource: ResourceQuoteCatalogDataSource,
    ): QuoteCatalogProvider

    @Binds
    @Singleton
    abstract fun bindStreakRepository(
        streakRepositoryImpl: StreakRepositoryImpl,
    ): StreakRepository

    @Binds
    @Singleton
    abstract fun bindProtectionRepository(
        protectionRepositoryImpl: ProtectionRepositoryImpl,
    ): ProtectionRepository

    @Binds
    @Singleton
    abstract fun bindDetectedEventRepository(
        detectedEventRepositoryImpl: DetectedEventRepositoryImpl,
    ): DetectedEventRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        userPreferencesRepositoryImpl: UserPreferencesRepositoryImpl,
    ): UserPreferencesRepository
}
