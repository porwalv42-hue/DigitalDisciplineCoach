package com.digitaldiscipline.coach.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProtectionStateDao {

    @Query("SELECT * FROM protection_state WHERE id = :id LIMIT 1")
    fun observeProtectionState(id: Int): Flow<ProtectionStateEntity?>

    @Query("SELECT * FROM protection_state WHERE id = :id LIMIT 1")
    suspend fun getProtectionState(id: Int): ProtectionStateEntity?

    @Upsert
    suspend fun upsert(entity: ProtectionStateEntity)

    @Query("DELETE FROM protection_state")
    suspend fun deleteAll()
}
