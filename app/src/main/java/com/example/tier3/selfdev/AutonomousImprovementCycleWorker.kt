package com.example.tier3.selfdev

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.tier3.brain.Tier31CompanyBrainEngine
import java.util.concurrent.TimeUnit

/**
 * MODULE 41 — PERSISTENT BACKGROUND CONTINUOUS IMPROVEMENT CYCLE WORKER.
 * Executes the 10-stage autonomous self-development loop via Android WorkManager & Room
 * so improvement discovery, problem triage, and reversible verification persist even when
 * no interactive UI/chat session is open.
 */
class AutonomousImprovementCycleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val triggerSource = inputData.getString(KEY_TRIGGER_SOURCE) ?: "WORKMANAGER_PERIODIC"
        return try {
            val db = CinemaAppDatabase.getDatabase(applicationContext)
            val brain = Tier31CompanyBrainEngine(database = db, context = applicationContext)
            val evolve = SelfEvolvingIntelligenceEngine(database = db, context = applicationContext)
            val engine = SelfDevelopmentBrainEngine(
                database = db,
                companyBrain = brain,
                evolveEngine = evolve,
                context = applicationContext
            )
            val cycleRun = engine.runPersistentImprovementCycle(triggerSource = triggerSource)
            Result.success(
                workDataOf(
                    "cycleId" to cycleRun.cycleId,
                    "cycleNumber" to cycleRun.cycleNumber,
                    "problemsDiscoveredCount" to cycleRun.problemsDiscoveredCount,
                    "autoRepairsCompletedCount" to cycleRun.autoRepairsCompletedCount,
                    "ownerActionsPausedCount" to cycleRun.ownerActionsPausedCount,
                    "cycleStatus" to cycleRun.cycleStatus
                )
            )
        } catch (t: Throwable) {
            if (runAttemptCount < 2) Result.retry() else Result.failure(
                workDataOf("error" to (t.message ?: t::class.java.simpleName))
            )
        }
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "bikash_m41_continuous_self_dev_periodic"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "bikash_m41_continuous_self_dev_immediate"
        const val KEY_TRIGGER_SOURCE = "trigger_source"

        fun schedulePeriodicSelfImprovement(context: Context): Boolean = runCatching {
            val request = PeriodicWorkRequestBuilder<AutonomousImprovementCycleWorker>(12, TimeUnit.HOURS)
                .setInputData(workDataOf(KEY_TRIGGER_SOURCE to "WORKMANAGER_PERIODIC"))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            true
        }.getOrDefault(false)

        fun enqueueImmediateCycle(context: Context): Boolean = runCatching {
            val request = OneTimeWorkRequestBuilder<AutonomousImprovementCycleWorker>()
                .setInputData(workDataOf(KEY_TRIGGER_SOURCE to "WORKMANAGER_ONE_TIME"))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
            true
        }.getOrDefault(false)
    }
}
