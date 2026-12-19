package com.example.infra50

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase

/**
 * Phase 50 (Sections 12 & 15): Autonomous Background Infrastructure Operations Worker.
 * Runs safe reversible health checks only; strictly respects Emergency Shutdown and never
 * triggers destructive migrations or unapproved paid resource purchases.
 */
class Phase50InfraOpsWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = CinemaAppDatabase.getDatabase(applicationContext)
            val engine = Phase50GlobalInfraEngine(db, applicationContext)
            val ctrl = engine.ensureInitialized()
            if (ctrl.emergencyShutdownActive) {
                return Result.success()
            }
            engine.runSafeReversibleHealthCheck()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
