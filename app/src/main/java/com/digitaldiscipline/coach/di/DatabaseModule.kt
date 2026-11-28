package com.digitaldiscipline.coach.di

import android.content.Context
import androidx.room.Room
import com.digitaldiscipline.coach.data.local.db.DatabaseConfig
import com.digitaldiscipline.coach.data.local.db.DatabaseName
import com.digitaldiscipline.coach.data.local.db.DigitalDisciplineDatabase
import com.digitaldiscipline.coach.data.local.db.dao.DetectedContentEventDao
import com.digitaldiscipline.coach.data.local.db.dao.DisableHistoryDao
import com.digitaldiscipline.coach.data.local.db.dao.ProtectionStateDao
import com.digitaldiscipline.coach.data.local.db.dao.QuoteDao
import com.digitaldiscipline.coach.data.local.db.dao.StreakDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides the local-only singleton [DigitalDisciplineDatabase] and its DAOs.
 *
 * Destructive fallback migrations are intentionally omitted so streak data,
 * protection status, and disable history are never silently wiped on schema updates.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @DatabaseName
    fun provideDatabaseName(): String = DatabaseConfig.DATABASE_NAME

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        @DatabaseName databaseName: String,
    ): DigitalDisciplineDatabase = Room.databaseBuilder(
        context,
        DigitalDisciplineDatabase::class.java,
        databaseName,
    ).build()

    @Provides
    fun provideQuoteDao(database: DigitalDisciplineDatabase): QuoteDao =
        database.quoteDao()

    @Provides
    fun provideStreakDao(database: DigitalDisciplineDatabase): StreakDao =
        database.streakDao()

    @Provides
    fun provideProtectionStateDao(database: DigitalDisciplineDatabase): ProtectionStateDao =
        database.protectionStateDao()

    @Provides
    fun provideDisableHistoryDao(database: DigitalDisciplineDatabase): DisableHistoryDao =
        database.disableHistoryDao()

    @Provides
    fun provideDetectedContentEventDao(database: DigitalDisciplineDatabase): DetectedContentEventDao =
        database.detectedContentEventDao()
}
