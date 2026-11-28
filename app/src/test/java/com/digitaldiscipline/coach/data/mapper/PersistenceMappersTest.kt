package com.digitaldiscipline.coach.data.mapper

import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PersistenceMappersTest {

    @Test
    fun `all persistence mappers round trip domain models losslessly`() {
        val quote = Quote(
            id = 7L,
            text = "Consistency compounds quietly.",
            author = "Coach",
            category = QuoteCategory.DISCIPLINE,
            isCustom = false,
            lastShownAtEpochMillis = 1_700_000_000_000L,
        )
        assertEquals(quote, quote.toEntity().toDomain())

        val streak = StreakData(
            currentStreakDays = 14,
            longestStreakDays = 30,
            streakStartDate = LocalDate.of(2026, 11, 14),
            lastEvaluatedDate = LocalDate.of(2026, 11, 28),
            lastRelapseDate = LocalDate.of(2026, 11, 13),
            updatedAtEpochMillis = 1_700_000_500_000L,
        )
        assertEquals(streak, streak.toEntity().toDomain())

        val protection = ProtectionStatus(
            isProtectionEnabled = true,
            enabledAtEpochMillis = 1_700_000_100_000L,
            lastDisabledAtEpochMillis = 1_699_000_000_000L,
            isDeviceAdminActive = true,
            isAccessibilityServiceEnabled = true,
            isVpnProtectionEnabled = false,
            updatedAtEpochMillis = 1_700_000_200_000L,
        )
        assertEquals(protection, protection.toEntity().toDomain())

        val disableRecord = DisableHistoryRecord(
            id = 3L,
            disabledAtEpochMillis = 1_700_001_000_000L,
            disabledLocalDate = LocalDate.of(2026, 11, 25),
            dayOfWeek = DayOfWeek.WEDNESDAY,
            localTimeIso = "11:30:00",
            wasWithinAllowedWindow = true,
            completedMotivationalSteps = 3,
            previousStreakDays = 12,
        )
        assertEquals(disableRecord, disableRecord.toEntity().toDomain())

        val detected = DetectedContentEvent(
            id = 9L,
            detectedAtEpochMillis = 1_700_002_000_000L,
            detectedLocalDate = LocalDate.of(2026, 11, 28),
            matchedDomain = "blocked.example",
            source = DetectionSource.ACCESSIBILITY,
            interventionShown = true,
        )
        assertEquals(detected, detected.toEntity().toDomain())
    }
}
