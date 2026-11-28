package com.digitaldiscipline.coach.data.local.db

import javax.inject.Qualifier

/**
 * Central configuration constants for the local-only Room database.
 *
 * Entities, DAOs, type converters, and the RoomDatabase definition are introduced
 * in Prompt 03 (Data Layer and Persistence) while schema export is pre-configured
 * in `app/build.gradle.kts` (`app/schemas/`).
 */
object DatabaseConfig {
    const val DATABASE_NAME: String = "digital_discipline_coach.db"
    const val INITIAL_SCHEMA_VERSION: Int = 1
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DatabaseName
