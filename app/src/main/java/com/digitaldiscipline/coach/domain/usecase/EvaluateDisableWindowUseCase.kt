package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowEvaluator
import com.digitaldiscipline.coach.domain.protection.disablewindow.DisableWindowStatus
import javax.inject.Inject

/**
 * Evaluates the current allowed disable window against the live device-local clock.
 *
 * Must be invoked on UI resume as well as initial launch so the disable option
 * appears and disappears strictly on schedule.
 */
class EvaluateDisableWindowUseCase @Inject constructor(
    private val disableWindowEvaluator: DisableWindowEvaluator,
    private val clockProvider: ClockProvider,
) {
    operator fun invoke(): DisableWindowStatus =
        disableWindowEvaluator.evaluate(clockProvider.now())
}
