package com.digitaldiscipline.coach

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
import com.digitaldiscipline.coach.protection.detection.AccessibilityBrowserMonitor
import com.digitaldiscipline.coach.protection.detection.LocalInterventionBus
import com.digitaldiscipline.coach.protection.intervention.InterventionCoordinator
import com.digitaldiscipline.coach.protection.tamper.AccessibilityTamperGuard
import com.digitaldiscipline.coach.worker.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Provider

/**
 * Application entry point for Digital Discipline Coach.
 *
 * Configures Hilt dependency injection, provides an on-demand WorkManager
 * configuration backed by [HiltWorkerFactory], attaches the local on-device
 * [AccessibilityBrowserMonitor], [AccessibilityTamperGuard], and [InterventionCoordinator],
 * and schedules the periodic daily streak evaluation worker after Hilt finishes field injection.
 */
@HiltAndroidApp
class DigitalDisciplineApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /**
     * Injected lazily via [Provider] so [WorkManager.getInstance] is never invoked
     * before [workerFactory] finishes initializing during [super.onCreate].
     */
    @Inject
    lateinit var workSchedulerProvider: Provider<WorkScheduler>

    @Inject
    lateinit var accessibilityBrowserMonitorProvider: Provider<AccessibilityBrowserMonitor>

    @Inject
    lateinit var accessibilityTamperGuardProvider: Provider<AccessibilityTamperGuard>

    @Inject
    lateinit var localInterventionBusProvider: Provider<LocalInterventionBus>

    @Inject
    lateinit var interventionCoordinatorProvider: Provider<InterventionCoordinator>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        localInterventionBusProvider.get().registerListener(interventionCoordinatorProvider.get())
        CoachAccessibilityService.registerListener(accessibilityBrowserMonitorProvider.get())
        CoachAccessibilityService.registerListener(accessibilityTamperGuardProvider.get())
        workSchedulerProvider.get().scheduleDailyStreakEvaluation()
    }
}
