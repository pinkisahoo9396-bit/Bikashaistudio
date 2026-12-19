package com.example.brain48

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase

/**
 * Phase 48: Scheduled background WorkManager worker for autonomous daily company health & routine checks.
 * Strictly honors Owner Emergency Stop and never performs Level 3 actions autonomously.
 */
class Phase48DailyBrainWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = CinemaAppDatabase.getDatabase(applicationContext)
            val engine = Phase48CompanyBrainEngine(db, applicationContext)
            val control = engine.ensureInitialized()
            if (control.emergencyStopActive) {
                return Result.success()
            }
            engine.executeOneClickAction(OneClickBrainAction.COMPANY_HEALTH_CHECK)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
