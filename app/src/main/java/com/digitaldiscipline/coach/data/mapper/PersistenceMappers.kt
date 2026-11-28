package com.digitaldiscipline.coach.data.mapper

import com.digitaldiscipline.coach.data.local.db.entity.DetectedContentEventEntity
import com.digitaldiscipline.coach.data.local.db.entity.DisableHistoryEntity
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import com.digitaldiscipline.coach.data.local.db.entity.QuoteEntity
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.StreakData

fun QuoteEntity.toDomain(): Quote = Quote(
    id = id,
    text = text,
    author = author,
    category = category,
    isCustom = isCustom,
    lastShownAtEpochMillis = lastShownAtEpochMillis,
)

fun Quote.toEntity(): QuoteEntity = QuoteEntity(
    id = id,
    text = text,
    author = author,
    category = category,
    isCustom = isCustom,
    lastShownAtEpochMillis = lastShownAtEpochMillis,
)

fun StreakEntity.toDomain(): StreakData = StreakData(
    currentStreakDays = currentStreakDays,
    longestStreakDays = longestStreakDays,
    streakStartDate = streakStartDate,
    lastEvaluatedDate = lastEvaluatedDate,
    lastRelapseDate = lastRelapseDate,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun StreakData.toEntity(): StreakEntity = StreakEntity(
    id = StreakEntity.SINGLETON_ID,
    currentStreakDays = currentStreakDays,
    longestStreakDays = longestStreakDays,
    streakStartDate = streakStartDate,
    lastEvaluatedDate = lastEvaluatedDate,
    lastRelapseDate = lastRelapseDate,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun ProtectionStateEntity.toDomain(): ProtectionStatus = ProtectionStatus(
    isProtectionEnabled = isProtectionEnabled,
    enabledAtEpochMillis = enabledAtEpochMillis,
    lastDisabledAtEpochMillis = lastDisabledAtEpochMillis,
    isDeviceAdminActive = isDeviceAdminActive,
    isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
    isVpnProtectionEnabled = isVpnProtectionEnabled,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun ProtectionStatus.toEntity(): ProtectionStateEntity = ProtectionStateEntity(
    id = ProtectionStateEntity.SINGLETON_ID,
    isProtectionEnabled = isProtectionEnabled,
    enabledAtEpochMillis = enabledAtEpochMillis,
    lastDisabledAtEpochMillis = lastDisabledAtEpochMillis,
    isDeviceAdminActive = isDeviceAdminActive,
    isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
    isVpnProtectionEnabled = isVpnProtectionEnabled,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun DisableHistoryEntity.toDomain(): DisableHistoryRecord = DisableHistoryRecord(
    id = id,
    disabledAtEpochMillis = disabledAtEpochMillis,
    disabledLocalDate = disabledLocalDate,
    dayOfWeek = dayOfWeek,
    localTimeIso = localTimeIso,
    wasWithinAllowedWindow = wasWithinAllowedWindow,
    completedMotivationalSteps = completedMotivationalSteps,
    previousStreakDays = previousStreakDays,
)

fun DisableHistoryRecord.toEntity(): DisableHistoryEntity = DisableHistoryEntity(
    id = id,
    disabledAtEpochMillis = disabledAtEpochMillis,
    disabledLocalDate = disabledLocalDate,
    dayOfWeek = dayOfWeek,
    localTimeIso = localTimeIso,
    wasWithinAllowedWindow = wasWithinAllowedWindow,
    completedMotivationalSteps = completedMotivationalSteps,
    previousStreakDays = previousStreakDays,
)

fun DetectedContentEventEntity.toDomain(): DetectedContentEvent = DetectedContentEvent(
    id = id,
    detectedAtEpochMillis = detectedAtEpochMillis,
    detectedLocalDate = detectedLocalDate,
    matchedDomain = matchedDomain,
    source = source,
    interventionShown = interventionShown,
)

fun DetectedContentEvent.toEntity(sanitizedDomain: String = matchedDomain): DetectedContentEventEntity =
    DetectedContentEventEntity(
        id = id,
        detectedAtEpochMillis = detectedAtEpochMillis,
        detectedLocalDate = detectedLocalDate,
        matchedDomain = sanitizedDomain,
        source = source,
        interventionShown = interventionShown,
    )
