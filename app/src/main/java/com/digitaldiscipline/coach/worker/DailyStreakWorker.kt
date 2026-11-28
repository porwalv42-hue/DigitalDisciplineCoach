package com.digitaldiscipline.coach.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.digitaldiscipline.coach.domain.usecase.EvaluateDailyStreakUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodic local WorkManager worker that evaluates the user's daily consistency streak
 * even on days the user does not explicitly open the application.
 */
@HiltWorker
class DailyStreakWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val evaluateDailyStreakUseCase: EvaluateDailyStreakUseCase,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = runCatching {
        evaluateDailyStreakUseCase()
    }.fold(
        onSuccess = { Result.success() },
        onFailure = { Result.retry() },
    )
}
