package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides the configurable [DisableWindowSchedule] and [DisableWindowEvaluator].
 *
 * Developers testing or updating allowed disable windows can swap the schedule
 * provided here without modifying workflow or presentation layers.
 */
@Module
@InstallIn(SingletonComponent::class)
object DisableWindowModule {

    @Provides
    @Singleton
    fun provideDisableWindowSchedule(): DisableWindowSchedule =
        DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW

    @Provides
    @Singleton
    fun provideDisableWindowEvaluator(
        schedule: DisableWindowSchedule,
    ): DisableWindowEvaluator = DisableWindowEvaluator(schedule = schedule)
}
