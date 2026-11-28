package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.core.time.SystemClockProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TimeModule {

    @Binds
    @Singleton
    abstract fun bindClockProvider(
        systemClockProvider: SystemClockProvider,
    ): ClockProvider
}
