package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.UserPreferencesRepository
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Outcome of attempting to toggle the Strict Uninstall Shield preference.
 */
sealed interface StrictShieldUpdateResult {
    data class Updated(val enabled: Boolean) : StrictShieldUpdateResult
    data class LockedOutsideWindow(val nextWindowStart: ZonedDateTime) : StrictShieldUpdateResult
}

/**
 * Updates the Strict Uninstall Shield preference while respecting accountability rules:
 * - Enabling the shield is always permitted.
 * - Disabling the shield is permitted when Protection Mode is OFF or while the
 *   live device clock is inside the allowed Wednesday disable window.
 */
class SetStrictUninstallShieldUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val evaluateDisableWindowUseCase: EvaluateDisableWindowUseCase,
) {
    suspend operator fun invoke(enabled: Boolean): StrictShieldUpdateResult {
        if (enabled) {
            userPreferencesRepository.setStrictUninstallShieldEnabled(true)
            return StrictShieldUpdateResult.Updated(enabled = true)
        }

        val protectionStatus = protectionRepository.getProtectionStatus()
        val windowStatus = evaluateDisableWindowUseCase()

        if (protectionStatus.isProtectionEnabled && !windowStatus.isWithinAllowedWindow) {
            return StrictShieldUpdateResult.LockedOutsideWindow(
                nextWindowStart = windowStatus.nextWindowStart,
            )
        }

        userPreferencesRepository.setStrictUninstallShieldEnabled(false)
        return StrictShieldUpdateResult.Updated(enabled = false)
    }
}
