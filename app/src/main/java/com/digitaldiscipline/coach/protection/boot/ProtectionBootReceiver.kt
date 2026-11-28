package com.digitaldiscipline.coach.protection.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.digitaldiscipline.coach.worker.WorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import javax.inject.Provider

/**
 * Re-verifies scheduled local background tasks after device reboot so daily streak
 * calculation and future protection health checks resume reliably without cloud hooks.
 */
@AndroidEntryPoint
class ProtectionBootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var workSchedulerProvider: Provider<WorkScheduler>

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            workSchedulerProvider.get().scheduleDailyStreakEvaluation()
        }
    }
}
