package com.digitaldiscipline.coach.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.digitaldiscipline.coach.data.local.db.converter.CoachTypeConverters
import com.digitaldiscipline.coach.data.local.db.dao.DetectedContentEventDao
import com.digitaldiscipline.coach.data.local.db.dao.DisableHistoryDao
import com.digitaldiscipline.coach.data.local.db.dao.ProtectionStateDao
import com.digitaldiscipline.coach.data.local.db.dao.QuoteDao
import com.digitaldiscipline.coach.data.local.db.dao.StreakDao
import com.digitaldiscipline.coach.data.local.db.entity.DetectedContentEventEntity
import com.digitaldiscipline.coach.data.local.db.entity.DisableHistoryEntity
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import com.digitaldiscipline.coach.data.local.db.entity.QuoteEntity
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity

/**
 * Local-only SQLite database managed by Room.
 *
 * All tables remain strictly on-device with Android cloud backup and device transfer
 * disabled in `AndroidManifest.xml`. Schema JSON files are exported to `app/schemas/`
 * via the Room Gradle plugin to support verified, non-destructive future migrations.
 */
@Database(
    entities = [
        QuoteEntity::class,
        StreakEntity::class,
        ProtectionStateEntity::class,
        DisableHistoryEntity::class,
        DetectedContentEventEntity::class,
    ],
    version = DatabaseConfig.INITIAL_SCHEMA_VERSION,
    exportSchema = true,
)
@TypeConverters(CoachTypeConverters::class)
abstract class DigitalDisciplineDatabase : RoomDatabase() {
    abstract fun quoteDao(): QuoteDao
    abstract fun streakDao(): StreakDao
    abstract fun protectionStateDao(): ProtectionStateDao
    abstract fun disableHistoryDao(): DisableHistoryDao
    abstract fun detectedContentEventDao(): DetectedContentEventDao
}
