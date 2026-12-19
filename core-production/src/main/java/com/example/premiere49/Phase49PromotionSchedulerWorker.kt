package com.example.premiere49

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase

/**
 * Phase 49 (Section 10): Autonomous AI Promotion Scheduler Worker (default timezone Asia/Kolkata).
 * Strictly respects Emergency Release Suspension and never triggers unapproved paid ads or unauthorized posts.
 */
class Phase49PromotionSchedulerWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = CinemaAppDatabase.getDatabase(applicationContext)
            val engine = Phase49GlobalPremiereEngine(db, applicationContext)
            val ctrl = engine.ensureInitialized()
            if (ctrl.emergencyReleaseSuspensionActive) {
                return Result.success()
            }
            engine.runScheduledPromotionSweep()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
