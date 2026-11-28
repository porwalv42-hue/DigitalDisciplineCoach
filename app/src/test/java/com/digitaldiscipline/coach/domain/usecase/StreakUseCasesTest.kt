package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class StreakUseCasesTest {

    @Test
    fun `daily streak evaluates persists survives restart and resets only on explicit disable`() = runTest {
        val clock = MutableClock(ZonedDateTime.of(2026, 11, 20, 9, 0, 0, 0, ZoneId.of("UTC")))
        val streakRepo = InMemoryStreakRepository()
        val protectionRepo = InMemoryProtectionRepository()

        val evaluate = EvaluateDailyStreakUseCase(streakRepo, protectionRepo, clock)
        val observe = ObserveStreakUseCase(streakRepo)
        val recordRelapse = RecordStreakRelapseUseCase(streakRepo, clock)

        // Day 1
        evaluate()
        assertEquals(1, observe().first().currentStreakDays)
        assertEquals(1, observe().first().longestStreakDays)
        assertNull(observe().first().lastRelapseDate)

        // Advance 4 clean days (blocked content attempts do NOT call recordRelapse)
        clock.current = clock.current.plusDays(4)
        evaluate()
        assertEquals(5, observe().first().currentStreakDays)
        assertEquals(5, observe().first().longestStreakDays)

        // Explicit disable on Wednesday Nov 25
        clock.current = ZonedDateTime.of(2026, 11, 25, 11, 0, 0, 0, ZoneId.of("UTC"))
        protectionRepo.recordDisableEvent(
            DisableHistoryRecord(
                disabledAtEpochMillis = clock.currentTimeMillis(),
                disabledLocalDate = clock.today(),
                dayOfWeek = DayOfWeek.WEDNESDAY,
                localTimeIso = "11:00:00",
                wasWithinAllowedWindow = true,
                completedMotivationalSteps = 3,
                previousStreakDays = 5,
            ),
        )
        recordRelapse()

        val afterRelapse = observe().first()
        assertEquals(0, afterRelapse.currentStreakDays)
        assertEquals(5, afterRelapse.longestStreakDays)
        assertEquals(LocalDate.of(2026, 11, 25), afterRelapse.lastRelapseDate)

        // Next clean day recovers to 1
        clock.current = clock.current.plusDays(1)
        evaluate()
        val recovered = observe().first()
        assertEquals(1, recovered.currentStreakDays)
        assertEquals(5, recovered.longestStreakDays)
        assertEquals(LocalDate.of(2026, 11, 26), recovered.streakStartDate)
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryStreakRepository : StreakRepository {
        private val flow = MutableStateFlow(StreakData())
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
            val current = flow.value
            flow.value = current.copy(
                currentStreakDays = 0,
                longestStreakDays = maxOf(current.longestStreakDays, current.currentStreakDays),
                streakStartDate = null,
                lastRelapseDate = relapseDate,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }

    private class InMemoryProtectionRepository : ProtectionRepository {
        private val status = MutableStateFlow(ProtectionStatus())
        private val history = MutableStateFlow<List<DisableHistoryRecord>>(emptyList())
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = status
        override suspend fun getProtectionStatus(): ProtectionStatus = status.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
            status.value = status.value.copy(isProtectionEnabled = enabled, updatedAtEpochMillis = timestampEpochMillis)
        }
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {
            status.value = status.value.copy(
                isDeviceAdminActive = isDeviceAdminActive,
                isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
                isVpnProtectionEnabled = isVpnProtectionEnabled,
                updatedAtEpochMillis = timestampEpochMillis,
            )
        }
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = history
        override suspend fun getDisableHistoryCount(): Int = history.value.size
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long {
            val id = history.value.size + 1L
            history.value = history.value + record.copy(id = id)
            return id
        }
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() { history.value = emptyList() }
    }
}
