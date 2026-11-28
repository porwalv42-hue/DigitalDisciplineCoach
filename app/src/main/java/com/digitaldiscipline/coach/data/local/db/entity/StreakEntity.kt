package com.digitaldiscipline.coach.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Singleton-row Room table persisting local streak statistics across app restarts.
 */
@Entity(tableName = "streak_state")
data class StreakEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "current_streak_days")
    val currentStreakDays: Int = 0,
    @ColumnInfo(name = "longest_streak_days")
    val longestStreakDays: Int = 0,
    @ColumnInfo(name = "streak_start_date")
    val streakStartDate: LocalDate? = null,
    @ColumnInfo(name = "last_evaluated_date")
    val lastEvaluatedDate: LocalDate? = null,
    @ColumnInfo(name = "last_relapse_date")
    val lastRelapseDate: LocalDate? = null,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long = 0L,
) {
    companion object {
        const val SINGLETON_ID: Int = 1
    }
}
