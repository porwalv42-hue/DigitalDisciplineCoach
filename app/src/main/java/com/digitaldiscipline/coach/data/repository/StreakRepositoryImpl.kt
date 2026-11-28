package com.digitaldiscipline.coach.data.repository

import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.data.local.db.dao.StreakDao
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity
import com.digitaldiscipline.coach.data.mapper.toDomain
import com.digitaldiscipline.coach.data.mapper.toEntity
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

class StreakRepositoryImpl @Inject constructor(
    private val streakDao: StreakDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : StreakRepository {

    override fun observeStreakData(): Flow<StreakData> =
        streakDao.observeStreak(StreakEntity.SINGLETON_ID)
            .map { entity -> entity?.toDomain() ?: StreakData() }

    override suspend fun getStreakData(): StreakData = withContext(ioDispatcher) {
        streakDao.getStreak(StreakEntity.SINGLETON_ID)?.toDomain() ?: StreakData()
    }

    override suspend fun saveStreakData(streakData: StreakData) {
        withContext(ioDispatcher) {
            val normalized = streakData.copy(
                currentStreakDays = streakData.currentStreakDays.coerceAtLeast(0),
                longestStreakDays = maxOf(
                    streakData.longestStreakDays.coerceAtLeast(0),
                    streakData.currentStreakDays.coerceAtLeast(0),
                ),
            )
            streakDao.upsert(normalized.toEntity())
        }
    }

    override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
        withContext(ioDispatcher) {
            val existing = streakDao.getStreak(StreakEntity.SINGLETON_ID)?.toDomain() ?: StreakData()
            val preservedLongest = maxOf(existing.longestStreakDays, existing.currentStreakDays)
            val updated = existing.copy(
                currentStreakDays = 0,
                longestStreakDays = preservedLongest,
                streakStartDate = null,
                lastEvaluatedDate = relapseDate ?: existing.lastEvaluatedDate,
                lastRelapseDate = relapseDate ?: existing.lastRelapseDate,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
            streakDao.upsert(updated.toEntity())
        }
    }

    override suspend fun clearStreakData() {
        withContext(ioDispatcher) {
            streakDao.deleteAll()
        }
    }
}
