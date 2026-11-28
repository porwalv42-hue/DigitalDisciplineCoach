package com.digitaldiscipline.coach.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Local audit log of completed protection-disable events.
 */
@Entity(
    tableName = "disable_history",
    indices = [
        Index(value = ["disabled_at_epoch_millis"]),
        Index(value = ["disabled_local_date"]),
    ],
)
data class DisableHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "disabled_at_epoch_millis")
    val disabledAtEpochMillis: Long,
    @ColumnInfo(name = "disabled_local_date")
    val disabledLocalDate: LocalDate,
    @ColumnInfo(name = "day_of_week")
    val dayOfWeek: DayOfWeek,
    @ColumnInfo(name = "local_time_iso")
    val localTimeIso: String,
    @ColumnInfo(name = "was_within_allowed_window")
    val wasWithinAllowedWindow: Boolean,
    @ColumnInfo(name = "completed_motivational_steps")
    val completedMotivationalSteps: Int,
    @ColumnInfo(name = "previous_streak_days")
    val previousStreakDays: Int,
)
