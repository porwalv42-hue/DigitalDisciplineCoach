package com.digitaldiscipline.coach

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point for Digital Discipline Coach.
 *
 * Configures Hilt dependency injection and provides an on-demand WorkManager
 * configuration backed by [HiltWorkerFactory] so background workers can receive
 * constructor-injected repositories and use cases.
 */
@HiltAndroidApp
class DigitalDisciplineApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
            .build()
}
