package com.digitaldiscipline.coach.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.digitaldiscipline.coach.data.local.db.entity.DisableHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DisableHistoryDao {

    @Query("SELECT * FROM disable_history ORDER BY disabled_at_epoch_millis DESC")
    fun observeAllDescending(): Flow<List<DisableHistoryEntity>>

    @Query("SELECT COUNT(*) FROM disable_history")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: DisableHistoryEntity): Long

    @Query("DELETE FROM disable_history WHERE disabled_at_epoch_millis < :cutoffEpochMillis")
    suspend fun deleteOlderThan(cutoffEpochMillis: Long): Int

    @Query("DELETE FROM disable_history")
    suspend fun deleteAll()
}
