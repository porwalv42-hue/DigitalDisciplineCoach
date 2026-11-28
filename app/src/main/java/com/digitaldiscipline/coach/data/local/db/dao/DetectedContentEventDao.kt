package com.digitaldiscipline.coach.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.digitaldiscipline.coach.data.local.db.entity.DetectedContentEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectedContentEventDao {

    @Query("SELECT * FROM detected_content_events ORDER BY detected_at_epoch_millis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<DetectedContentEventEntity>>

    @Query("SELECT COUNT(*) FROM detected_content_events")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: DetectedContentEventEntity): Long

    @Query("DELETE FROM detected_content_events WHERE detected_at_epoch_millis < :cutoffEpochMillis")
    suspend fun deleteOlderThan(cutoffEpochMillis: Long): Int

    @Query("DELETE FROM detected_content_events")
    suspend fun deleteAll()
}
