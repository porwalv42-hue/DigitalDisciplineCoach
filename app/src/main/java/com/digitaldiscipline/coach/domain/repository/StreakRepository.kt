package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.StreakData
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Local persistence contract for daily streak statistics.
 */
interface StreakRepository {
    fun observeStreakData(): Flow<StreakData>
    suspend fun getStreakData(): StreakData
    suspend fun saveStreakData(streakData: StreakData)
    suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long)
    suspend fun clearStreakData()
}
