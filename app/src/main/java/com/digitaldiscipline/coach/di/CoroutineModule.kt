package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.core.common.ApplicationScope
import com.digitaldiscipline.coach.core.common.DefaultDispatcher
import com.digitaldiscipline.coach.core.common.DefaultDispatcherProvider
import com.digitaldiscipline.coach.core.common.DispatcherProvider
import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.core.common.MainDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoroutineModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(dispatcherProvider: DispatcherProvider): CoroutineDispatcher =
        dispatcherProvider.io

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(dispatcherProvider: DispatcherProvider): CoroutineDispatcher =
        dispatcherProvider.default

    @Provides
    @MainDispatcher
    fun provideMainDispatcher(dispatcherProvider: DispatcherProvider): CoroutineDispatcher =
        dispatcherProvider.main

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + defaultDispatcher)
}
