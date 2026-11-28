package com.digitaldiscipline.coach.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.digitaldiscipline.coach.data.local.db.entity.QuoteEntity
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface QuoteDao {

    @Query("SELECT * FROM quotes ORDER BY id ASC")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY id ASC")
    fun observeByCategory(category: QuoteCategory): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY id ASC")
    suspend fun getAll(): List<QuoteEntity>

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY id ASC")
    suspend fun getByCategory(category: QuoteCategory): List<QuoteEntity>

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun getCount(): Int

    @Query("SELECT * FROM quotes ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomQuote(): QuoteEntity?

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomQuoteByCategory(category: QuoteCategory): QuoteEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoreConflicts(quotes: List<QuoteEntity>)

    @Upsert
    suspend fun upsertAll(quotes: List<QuoteEntity>)

    @Query("UPDATE quotes SET last_shown_at_epoch_millis = :shownAtEpochMillis WHERE id = :quoteId")
    suspend fun markShown(quoteId: Long, shownAtEpochMillis: Long)

    @Query("DELETE FROM quotes WHERE is_custom = 1")
    suspend fun deleteCustomQuotes()

    @Query("DELETE FROM quotes")
    suspend fun deleteAll()
}
