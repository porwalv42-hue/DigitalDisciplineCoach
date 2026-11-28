package com.digitaldiscipline.coach.di

import android.content.Context
import androidx.work.WorkManager
import com.digitaldiscipline.coach.worker.DefaultWorkScheduler
import com.digitaldiscipline.coach.worker.WorkScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WorkManagerModule {

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideWorkScheduler(
        workManager: WorkManager,
    ): WorkScheduler = DefaultWorkScheduler(workManager)
}
