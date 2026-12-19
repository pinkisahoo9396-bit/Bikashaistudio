package com.example.ceo33

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker for BIKASH AI CEO task queue processing and deadline monitoring.
 * Respects Emergency Stop, Global AI Pause, Department Pause, and Owner Approval gates.
 */
class CeoTaskOrchestratorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val engine = testEngineOverride ?: CeoOrchestrationEngine(
                database = CinemaAppDatabase.getDatabase(applicationContext)
            )
            engine.processReadyTaskQueue()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "bikash_ai_ceo_task_orchestrator_worker"

        @Volatile
        var testEngineOverride: CeoOrchestrationEngine? = null

        fun schedulePeriodicOrchestration(context: Context) {
            runCatching {
                val req = PeriodicWorkRequestBuilder<CeoTaskOrchestratorWorker>(30, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            }
        }
    }
}
