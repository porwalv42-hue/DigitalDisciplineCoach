package com.digitaldiscipline.coach.worker

import androidx.work.WorkManager
import javax.inject.Inject

/**
 * Stable unique work identifiers reserved for local background tasks across prompts.
 */
object WorkNames {
    const val DAILY_STREAK_EVALUATION: String = "ddc_daily_streak_evaluation"
    const val PROTECTION_HEALTH_CHECK: String = "ddc_protection_health_check"
}

/**
 * Abstraction over [WorkManager] so domain and feature layers can schedule or cancel
 * persistent local background work without coupling directly to WorkManager internals.
 */
interface WorkScheduler {
    fun cancelWorkByName(uniqueWorkName: String)
    fun cancelAllWork()
}

class DefaultWorkScheduler @Inject constructor(
    private val workManager: WorkManager,
) : WorkScheduler {

    override fun cancelWorkByName(uniqueWorkName: String) {
        workManager.cancelUniqueWork(uniqueWorkName)
    }

    override fun cancelAllWork() {
        workManager.cancelAllWork()
    }
}
