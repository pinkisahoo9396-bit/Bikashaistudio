package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point enabling Hilt dependency injection across BIKASH AI STUDIO,
 * including singleton orchestration of the 20 cinematic engines.
 *
 * Security Notes:
 * - Firebase App Check is configured strictly in [MainActivity.onCreate] with the launch Intent
 *   (never in Application.onCreate) so debug attestation tokens are preserved.
 * - Zero third-party API secrets are loaded at app startup or embedded in the APK.
 */
@HiltAndroidApp
class CinemaStudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.example.util.AppRuntimeConfig.firestoreDatabaseId =
            runCatching { getString(R.string.firestore_database_id) }.getOrDefault("")
        com.example.util.AppRuntimeConfig.isDebugBuild = BuildConfig.DEBUG
        com.example.util.AppRuntimeConfig.applicationId = BuildConfig.APPLICATION_ID
        com.example.util.AppRuntimeConfig.versionName = BuildConfig.VERSION_NAME
        if (!com.example.util.CinemaFirebaseInitializer.isRobolectricRuntime()) {
            com.example.util.CinemaFirebaseInitializer.ensureFirebaseAppInitialized(this)
            bootstrapAutonomousZeroCostWorkers()
        }
    }

    /**
     * Safely and idempotently registers existing zero-cost (₹0.00) WorkManager background loops
     * using ExistingPeriodicWorkPolicy.KEEP so paused/stopped studio checks resume automatically
     * while honoring Owner emergency stops, battery constraints, and saved trigger preferences.
     */
    private fun bootstrapAutonomousZeroCostWorkers() {
        runCatching {
            com.example.supremeceo42.AllInOneAutonomousOrchestratorWorker.schedule(this)
        }
        runCatching {
            com.example.tier3.selfdev.AutonomousImprovementCycleWorker.schedulePeriodicSelfImprovement(this)
        }
        runCatching {
            com.example.ceo33.CeoTaskOrchestratorWorker.schedulePeriodicOrchestration(this)
        }
        runCatching {
            com.example.zerocost52.Phase52ZeroCostOptimizerWorker.schedule(this)
        }
        runCatching {
            val qaStore = com.example.qa55.Phase55HistoryAndSchedulerStore(this)
            qaStore.syncWorkManagerSchedules(qaStore.loadState().schedulerTriggers)
        }
    }
}
