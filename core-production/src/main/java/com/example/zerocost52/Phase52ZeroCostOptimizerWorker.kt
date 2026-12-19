package com.example.zerocost52

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager background optimizer for Phase 52: Zero-Cost Supreme Genius.
 * Audits free quotas, enforces auto-pause guards, and halts cleanly when Emergency Shutdown is active.
 */
class Phase52ZeroCostOptimizerWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = CinemaAppDatabase.getDatabase(applicationContext)
            val engine = Phase52ZeroCostGeniusEngine(db, applicationContext)
            val ctrl = engine.ensureInitialized()
            if (ctrl.emergencyShutdownActive) {
                return Result.success()
            }
            // Audit Level 1 & Level 2 free quota ceilings without triggering unauthorized spend
            val levels = db.phase52InfraLevelPlanDao().getAll()
            levels.filter { it.levelNumber <= 2 }.forEach { plan ->
                engine.updateInfraLevelUsageAndAutoPause(plan.levelNumber, plan.currentUsagePercent)
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "phase52_zerocost_genius_optimizer"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<Phase52ZeroCostOptimizerWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
