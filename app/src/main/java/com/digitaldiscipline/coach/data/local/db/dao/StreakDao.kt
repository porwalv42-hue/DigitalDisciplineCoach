package com.digitaldiscipline.coach.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StreakDao {

    @Query("SELECT * FROM streak_state WHERE id = :id LIMIT 1")
    fun observeStreak(id: Int): Flow<StreakEntity?>

    @Query("SELECT * FROM streak_state WHERE id = :id LIMIT 1")
    suspend fun getStreak(id: Int): StreakEntity?

    @Upsert
    suspend fun upsert(entity: StreakEntity)

    @Query("DELETE FROM streak_state")
    suspend fun deleteAll()
}
