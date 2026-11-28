package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.data.local.db.DatabaseConfig
import com.digitaldiscipline.coach.data.local.db.DatabaseName
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Room dependency injection module foundation.
 *
 * Prompt 03 will register the singleton RoomDatabase instance and individual DAOs
 * in this module while preserving the [DatabaseName] binding.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @DatabaseName
    fun provideDatabaseName(): String = DatabaseConfig.DATABASE_NAME
}
