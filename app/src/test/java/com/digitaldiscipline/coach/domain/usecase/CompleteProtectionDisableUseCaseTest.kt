package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.StreakData
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowSchedule
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class CompleteProtectionDisableUseCaseTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `disable is rejected if fewer than 3 motivational steps completed`() = runTest {
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 2, 12, 0, 0, 0, utc)) // Wed 12:00
        val protectionRepo = InMemoryProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val streakRepo = InMemoryStreakRepository(StreakData(currentStreakDays = 9, longestStreakDays = 14))
        val useCase = buildUseCase(clock, protectionRepo, streakRepo)

        val outcome = useCase(completedMotivationalSteps = 2)

        assertEquals(DisableProtectionOutcome.IncompleteMotivationalSteps, outcome)
        assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)
        assertEquals(0, protectionRepo.getDisableHistoryCount())
        assertEquals(9, streakRepo.getStreakData().currentStreakDays)
    }

    @Test
    fun `disable is rejected outside allowed Wednesday window`() = runTest {
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 2, 16, 0, 0, 0, utc)) // Wed 16:00 exclusive
        val protectionRepo = InMemoryProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val streakRepo = InMemoryStreakRepository(StreakData(currentStreakDays = 9, longestStreakDays = 14))
        val useCase = buildUseCase(clock, protectionRepo, streakRepo)

        val outcome = useCase(completedMotivationalSteps = 3)

        assertEquals(DisableProtectionOutcome.WindowClosed, outcome)
        assertTrue(protectionRepo.getProtectionStatus().isProtectionEnabled)
        assertEquals(0, protectionRepo.getDisableHistoryCount())
        assertEquals(9, streakRepo.getStreakData().currentStreakDays)
    }

    @Test
    fun `disable succeeds inside window after 3 steps recording history and resetting current streak`() = runTest {
        val clock = MutableClock(ZonedDateTime.of(2026, 12, 2, 11, 45, 0, 0, utc)) // Wed 11:45
        val protectionRepo = InMemoryProtectionRepository(ProtectionStatus(isProtectionEnabled = true))
        val streakRepo = InMemoryStreakRepository(StreakData(currentStreakDays = 12, longestStreakDays = 12))
        val useCase = buildUseCase(clock, protectionRepo, streakRepo)

        val outcome = useCase(completedMotivationalSteps = 3)

        assertTrue(outcome is DisableProtectionOutcome.Disabled)
        val disabled = outcome as DisableProtectionOutcome.Disabled
        assertFalse(protectionRepo.getProtectionStatus().isProtectionEnabled)
        assertEquals(1, protectionRepo.getDisableHistoryCount())
        assertEquals(DayOfWeek.WEDNESDAY, disabled.record.dayOfWeek)
        assertEquals(12, disabled.record.previousStreakDays)
        assertEquals(3, disabled.record.completedMotivationalSteps)
        assertEquals(0, disabled.updatedStreak.currentStreakDays)
        assertEquals(12, disabled.updatedStreak.longestStreakDays)
        assertEquals(LocalDate.of(2026, 12, 2), disabled.updatedStreak.lastRelapseDate)
    }

    private fun buildUseCase(
        clock: ClockProvider,
        protectionRepo: ProtectionRepository,
        streakRepo: StreakRepository,
    ): CompleteProtectionDisableUseCase {
        val evaluator = DisableWindowEvaluator(DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW)
        val evalWindow = EvaluateDisableWindowUseCase(evaluator, clock)
        val recordRelapse = RecordStreakRelapseUseCase(streakRepo, clock)
        return CompleteProtectionDisableUseCase(
            evaluateDisableWindowUseCase = evalWindow,
            protectionRepository = protectionRepo,
            streakRepository = streakRepo,
            recordStreakRelapseUseCase = recordRelapse,
            clockProvider = clock,
        )
    }

    private class MutableClock(var current: ZonedDateTime) : ClockProvider {
        override fun zoneId(): ZoneId = current.zone
        override fun now(): ZonedDateTime = current
        override fun today(): LocalDate = current.toLocalDate()
        override fun currentTimeMillis(): Long = current.toInstant().toEpochMilli()
    }

    private class InMemoryProtectionRepository(initial: ProtectionStatus) : ProtectionRepository {
        private val status = MutableStateFlow(initial)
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
        ) {}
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

    private class InMemoryStreakRepository(initial: StreakData) : StreakRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeStreakData(): Flow<StreakData> = flow
        override suspend fun getStreakData(): StreakData = flow.value
        override suspend fun saveStreakData(streakData: StreakData) { flow.value = streakData }
        override suspend fun resetCurrentStreak(relapseDate: LocalDate?, updatedAtEpochMillis: Long) {
            val existing = flow.value
            flow.value = existing.copy(
                currentStreakDays = 0,
                longestStreakDays = maxOf(existing.longestStreakDays, existing.currentStreakDays),
                lastRelapseDate = relapseDate,
            )
        }
        override suspend fun clearStreakData() { flow.value = StreakData() }
    }
}
