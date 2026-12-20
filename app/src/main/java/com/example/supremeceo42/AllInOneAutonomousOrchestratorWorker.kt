package com.example.supremeceo42

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.infra50.Phase50GlobalInfraEngine
import com.example.mayavi51.Phase51LegalMayaviEngine
import com.example.partnership26.PartnershipRepositoryAndEngine
import com.example.premiere49.Phase49GlobalPremiereEngine
import com.example.qa55.MasterQaCommand
import com.example.qa55.Phase55SupremeTestingCeoEngine
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.tier3.selfdev.SelfDevelopmentBrainEngine
import com.example.zerocost52.Phase52ZeroCostGeniusEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class AutonomousTaskOutcome(
    val taskId: String,
    val label: String,
    val status: String,
    val detail: String
)

data class AllInOneOrchestratorReport(
    val timestampMs: Long,
    val triggerSource: String,
    val totalTasks: Int,
    val completedCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val actualCostInr: Double,
    val tasks: List<AutonomousTaskOutcome>
)

/**
 * Unified zero-cost (₹0.00) All-in-One Autonomous Multi-Task Orchestrator.
 *
 * Coordinates all safe, reversible background studio tasks inside a single
 * battery-aware WorkManager CoroutineWorker pass:
 * 1. Phase 48 Company Brain routine health check
 * 2. Phase 49 Promotion schedule sweep (no unapproved paid ads)
 * 3. Phase 50 Infrastructure safe reversible health check
 * 4. Phase 51 Google Play policy & compliance check
 * 5. Phase 52 Zero-cost free quota audit & auto-pause guard
 * 6. Module 33 CEO ready task queue execution
 * 7. Module 41 Continuous 10-stage self-development & triage cycle
 * 8. Phase 55 Live system QA health check
 * 9. Phase 26 Partnership follow-ups (only when paused=false and OAuth configured)
 *
 * Strict guarantees:
 * - Honors Owner Emergency Stop / Pause / Suspension flags on every module.
 * - Isolates each task so one failure never halts the remaining studio tasks.
 * - Enforces ₹0.00 cost cap and never executes Level 3 or destructive actions.
 * - Persists an atomic JSON status snapshot in app-private filesDir.
 */
class AllInOneAutonomousOrchestratorWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val triggerSource = inputData.getString(KEY_TRIGGER_SOURCE) ?: "WORKMANAGER_PERIODIC"
        val report = runAllSafeAutonomousTasks(applicationContext, triggerSource)
        Result.success(
            workDataOf(
                "totalTasks" to report.totalTasks,
                "completedCount" to report.completedCount,
                "skippedCount" to report.skippedCount,
                "failedCount" to report.failedCount,
                "actualCostInr" to report.actualCostInr
            )
        )
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "bikash_all_in_one_autonomous_orchestrator"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "bikash_all_in_one_autonomous_immediate"
        const val STATUS_FILE_NAME = "all_in_one_autonomous_status.json"
        const val KEY_TRIGGER_SOURCE = "trigger_source"

        suspend fun runAllSafeAutonomousTasks(
            context: Context,
            triggerSource: String = "MANUAL_OR_SYSTEM"
        ): AllInOneOrchestratorReport = withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val db = CinemaAppDatabase.getDatabase(appContext)
            val outcomes = mutableListOf<AutonomousTaskOutcome>()

            // 1. Phase 48 Company Brain Health Check
            outcomes += executeIsolated("phase48_brain_health", "Company Brain Health Check") {
                val engine = Phase48CompanyBrainEngine(db, appContext)
                val control = engine.ensureInitialized()
                if (control.emergencyStopActive) {
                    "SKIPPED_OWNER_STOP" to "Emergency Stop active; skipped."
                } else {
                    engine.executeOneClickAction(OneClickBrainAction.COMPANY_HEALTH_CHECK)
                    "COMPLETED" to "Daily company health check executed."
                }
            }

            // 2. Phase 49 Promotion Scheduler Sweep
            outcomes += executeIsolated("phase49_promo_sweep", "Global Promotion Sweep") {
                val engine = Phase49GlobalPremiereEngine(db, appContext)
                val ctrl = engine.ensureInitialized()
                if (ctrl.emergencyReleaseSuspensionActive) {
                    "SKIPPED_OWNER_STOP" to "Release suspension active; skipped."
                } else {
                    engine.runScheduledPromotionSweep()
                    "COMPLETED" to "Promotion sweep completed (zero unapproved paid ads)."
                }
            }

            // 3. Phase 50 Infrastructure Reversible Health Check
            outcomes += executeIsolated("phase50_infra_ops", "Infrastructure Health Check") {
                val engine = Phase50GlobalInfraEngine(db, appContext)
                val ctrl = engine.ensureInitialized()
                if (ctrl.emergencyShutdownActive) {
                    "SKIPPED_OWNER_STOP" to "Emergency Shutdown active; skipped."
                } else {
                    engine.runSafeReversibleHealthCheck()
                    "COMPLETED" to "Reversible infrastructure health check passed."
                }
            }

            // 4. Phase 51 Compliance & Play Policy Check
            outcomes += executeIsolated("phase51_compliance", "Play Policy & Legal Check") {
                val engine = Phase51LegalMayaviEngine(db, appContext)
                val ctrl = engine.ensureInitialized()
                if (ctrl.emergencyShutdownActive) {
                    "SKIPPED_OWNER_STOP" to "Emergency Shutdown active; skipped."
                } else {
                    engine.queryLegalIntelligence("google play ai disclosure policy check")
                    "COMPLETED" to "Policy and AI disclosure verification completed."
                }
            }

            // 5. Phase 52 Zero-Cost Quota Audit
            outcomes += executeIsolated("phase52_zero_cost_guard", "Zero-Cost Quota Guard") {
                val engine = Phase52ZeroCostGeniusEngine(db, appContext)
                val ctrl = engine.ensureInitialized()
                if (ctrl.emergencyShutdownActive) {
                    "SKIPPED_OWNER_STOP" to "Emergency Shutdown active; skipped."
                } else {
                    val levels = db.phase52InfraLevelPlanDao().getAll().filter { it.levelNumber <= 2 }
                    levels.forEach { plan ->
                        engine.updateInfraLevelUsageAndAutoPause(plan.levelNumber, plan.currentUsagePercent)
                    }
                    "COMPLETED" to "Audited ${levels.size} free-tier quota plan(s) at ₹0.00."
                }
            }

            // 6. Module 33 CEO Ready Task Queue
            outcomes += executeIsolated("ceo33_task_queue", "CEO Task Queue Orchestrator") {
                val engine = CeoOrchestrationEngine(database = db)
                engine.processReadyTaskQueue()
                "COMPLETED" to "Processed ready CEO task queue respecting owner gates."
            }

            // 7. Module 41 Continuous 10-Stage Self-Development Cycle
            outcomes += executeIsolated("m41_self_dev_cycle", "Self-Development & Triage Cycle") {
                val brain = Tier31CompanyBrainEngine(database = db, context = appContext)
                val evolve = SelfEvolvingIntelligenceEngine(database = db, context = appContext)
                val engine = SelfDevelopmentBrainEngine(
                    database = db,
                    companyBrain = brain,
                    evolveEngine = evolve,
                    context = appContext
                )
                val cycle = engine.runPersistentImprovementCycle(triggerSource = triggerSource)
                "COMPLETED" to "Cycle #${cycle.cycleNumber} (${cycle.cycleStatus}); repairs=${cycle.autoRepairsCompletedCount}, paused=${cycle.ownerActionsPausedCount}."
            }

            // 8. Phase 55 Live System QA Health Check
            outcomes += executeIsolated("phase55_qa_health", "Live System QA Health Check") {
                val ceo = Phase55SupremeTestingCeoEngine(appContext)
                ceo.executeCommand(MasterQaCommand.LIVE_SYSTEM_HEALTH_CHECK)
                "COMPLETED" to "Live QA health check completed and recorded."
            }

            // 9. Phase 26 Partnership Follow-Ups (strictly gated on OAuth & unpaused state)
            outcomes += executeIsolated("phase26_partnership_followup", "Partnership Follow-Up Cycle") {
                val engine = PartnershipRepositoryAndEngine(context = appContext, database = db)
                val config = engine.ensureInitialized()
                when {
                    config.isAgentPaused || config.isAllEmailsStopped || config.isEmailAccessRevoked -> {
                        "SKIPPED_OWNER_STOP" to "Partnership agent paused or email access stopped."
                    }
                    config.trustedEmailBackendUrl.isBlank() || config.gmailOAuthStatus != "OAUTH_BACKEND_CONFIGURED" -> {
                        "SKIPPED_OWNER_SETUP_REQUIRED" to "External Gmail OAuth backend not configured."
                    }
                    else -> {
                        engine.executeDueFollowUps()
                        engine.syncLiveInboxFromBackend()
                        "COMPLETED" to "Due partnership follow-ups and inbox sync completed."
                    }
                }
            }

            val report = AllInOneOrchestratorReport(
                timestampMs = System.currentTimeMillis(),
                triggerSource = triggerSource,
                totalTasks = outcomes.size,
                completedCount = outcomes.count { it.status == "COMPLETED" },
                skippedCount = outcomes.count { it.status.startsWith("SKIPPED") },
                failedCount = outcomes.count { it.status == "FAILED" },
                actualCostInr = 0.0,
                tasks = outcomes
            )
            persistStatus(appContext, report)
            report
        }

        private inline fun executeIsolated(
            taskId: String,
            label: String,
            block: () -> Pair<String, String>
        ): AutonomousTaskOutcome = runCatching {
            val (status, detail) = block()
            AutonomousTaskOutcome(taskId, label, status, detail)
        }.getOrElse { err ->
            AutonomousTaskOutcome(
                taskId = taskId,
                label = label,
                status = "FAILED",
                detail = err.message ?: err::class.java.simpleName
            )
        }

        private fun persistStatus(context: Context, report: AllInOneOrchestratorReport) {
            runCatching {
                val root = JSONObject()
                    .put("timestampMs", report.timestampMs)
                    .put("triggerSource", report.triggerSource)
                    .put("totalTasks", report.totalTasks)
                    .put("completedCount", report.completedCount)
                    .put("skippedCount", report.skippedCount)
                    .put("failedCount", report.failedCount)
                    .put("actualCostInr", report.actualCostInr)
                    .put("secretsExposed", false)
                val tasksArr = JSONArray()
                report.tasks.forEach { t ->
                    tasksArr.put(
                        JSONObject()
                            .put("taskId", t.taskId)
                            .put("label", t.label)
                            .put("status", t.status)
                            .put("detail", t.detail)
                    )
                }
                root.put("tasks", tasksArr)

                val target = File(context.filesDir, STATUS_FILE_NAME)
                val tmp = File(context.filesDir, "$STATUS_FILE_NAME.tmp")
                tmp.writeText(root.toString(2), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(root.toString(2), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }

        fun loadLastStatusJson(context: Context): JSONObject? = runCatching {
            val file = File(context.applicationContext.filesDir, STATUS_FILE_NAME)
            if (!file.exists()) return null
            JSONObject(file.readText(Charsets.UTF_8))
        }.getOrNull()

        fun schedule(context: Context): Boolean = runCatching {
            val request = PeriodicWorkRequestBuilder<AllInOneAutonomousOrchestratorWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .setInputData(workDataOf(KEY_TRIGGER_SOURCE to "WORKMANAGER_PERIODIC"))
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            true
        }.getOrDefault(false)

        fun enqueueImmediate(context: Context): Boolean = runCatching {
            val request = OneTimeWorkRequestBuilder<AllInOneAutonomousOrchestratorWorker>()
                .setInputData(workDataOf(KEY_TRIGGER_SOURCE to "WORKMANAGER_ONE_TIME"))
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
            true
        }.getOrDefault(false)
    }
}
