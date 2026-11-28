package com.digitaldiscipline.coach.domain.model

import java.time.LocalDate

/**
 * On-device detection mechanisms capable of raising a local intervention event.
 */
enum class DetectionSource {
    ACCESSIBILITY,
    VPN,
    BROWSER_MONITOR,
    AI_CLASSIFIER,
}

/**
 * Privacy-minimized, strictly on-device record of a blocked/detected content attempt.
 *
 * Only a sanitized hostname ([matchedDomain]) is retained locally — raw URL paths,
 * query strings, and credentials are never stored and never leave the device.
 * Per product rules, detected events never reset the user's streak.
 */
data class DetectedContentEvent(
    val id: Long = 0L,
    val detectedAtEpochMillis: Long,
    val detectedLocalDate: LocalDate,
    val matchedDomain: String,
    val source: DetectionSource,
    val interventionShown: Boolean,
)
