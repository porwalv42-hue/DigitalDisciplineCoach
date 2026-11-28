package com.digitaldiscipline.coach.domain.streak

import com.digitaldiscipline.coach.domain.model.StreakData
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure, deterministic daily streak calculation engine.
 *
 * Product rules:
 * - A streak day is a calendar day (in device-local time) without disabling protection.
 * - Detected or blocked adult-content attempts NEVER reset the streak and NEVER
 *   record a relapse unless the user also disables protection.
 * - Repeated evaluations on the same day are strictly idempotent.
 * - Backward device clock shifts (e.g., timezone travel) never decrement or corrupt
 *   the user's recorded streak.
 */
object StreakCalculator {

    fun evaluateDaily(
        existing: StreakData,
        today: LocalDate,
        nowEpochMillis: Long,
        disableDates: Set<LocalDate> = emptySet(),
    ): StreakData {
        val latestDisableOnOrBeforeToday = disableDates
            .asSequence()
            .filterNot { it.isAfter(today) }
            .maxOrNull()

        val latestRelapse = maxOfDate(existing.lastRelapseDate, latestDisableOnOrBeforeToday)
        val hasNewerRelapse = latestRelapse != null &&
            (existing.lastRelapseDate == null || latestRelapse.isAfter(existing.lastRelapseDate))

        // Protect against backward clock shifts when no newer disable event occurred.
        if (!hasNewerRelapse && existing.lastEvaluatedDate != null && today.isBefore(existing.lastEvaluatedDate)) {
            return existing
        }

        // If protection was disabled on `today`, current streak is 0 while longest is preserved.
        if (latestRelapse == today) {
            val preservedLongest = maxOf(existing.longestStreakDays, existing.currentStreakDays, 0)
            return existing.copy(
                currentStreakDays = 0,
                longestStreakDays = preservedLongest,
                streakStartDate = null,
                lastEvaluatedDate = today,
                lastRelapseDate = today,
                updatedAtEpochMillis = nowEpochMillis,
            )
        }

        // Determine the first clean calendar day of the active streak.
        val effectiveStartDate: LocalDate = when {
            existing.streakStartDate != null &&
                !existing.streakStartDate.isAfter(today) &&
                (latestRelapse == null || existing.streakStartDate.isAfter(latestRelapse)) ->
                existing.streakStartDate

            latestRelapse != null ->
                latestRelapse.plusDays(1)

            else ->
                today
        }

        val calculatedCurrentDays = (ChronoUnit.DAYS.between(effectiveStartDate, today).toInt() + 1)
            .coerceAtLeast(1)
        val updatedLongestDays = maxOf(
            existing.longestStreakDays,
            existing.currentStreakDays,
            calculatedCurrentDays,
        )

        val noMeaningfulChange = existing.lastEvaluatedDate == today &&
            existing.currentStreakDays == calculatedCurrentDays &&
            existing.longestStreakDays == updatedLongestDays &&
            existing.streakStartDate == effectiveStartDate &&
            existing.lastRelapseDate == latestRelapse

        if (noMeaningfulChange) {
            return existing
        }

        return StreakData(
            currentStreakDays = calculatedCurrentDays,
            longestStreakDays = updatedLongestDays,
            streakStartDate = effectiveStartDate,
            lastEvaluatedDate = today,
            lastRelapseDate = latestRelapse,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    /**
     * Records a relapse when the user completes the disable-protection workflow.
     * Preserves [StreakData.longestStreakDays] monotonically.
     */
    fun recordProtectionDisabled(
        existing: StreakData,
        relapseDate: LocalDate,
        nowEpochMillis: Long,
    ): StreakData {
        val preservedLongest = maxOf(existing.longestStreakDays, existing.currentStreakDays, 0)
        return existing.copy(
            currentStreakDays = 0,
            longestStreakDays = preservedLongest,
            streakStartDate = null,
            lastEvaluatedDate = maxOfDate(existing.lastEvaluatedDate, relapseDate),
            lastRelapseDate = maxOfDate(existing.lastRelapseDate, relapseDate),
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    private fun maxOfDate(a: LocalDate?, b: LocalDate?): LocalDate? = when {
        a == null -> b
        b == null -> a
        a.isAfter(b) -> a
        else -> b
    }
}
