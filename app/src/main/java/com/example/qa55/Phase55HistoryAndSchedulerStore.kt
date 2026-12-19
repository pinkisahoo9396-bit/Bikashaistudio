package com.example.qa55

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class Phase55PersistedState(
    val runHistory: List<PermanentTestRunRecord> = emptyList(),
    val knowledgeBase: List<VerifiedFixKnowledgeEntry> = emptyList(),
    val ownerGates: List<OwnerApprovalGateItem> = defaultOwnerApprovalGates(),
    val auditLogs: List<OwnerAuditLogEntry> = emptyList(),
    val schedulerTriggers: List<SchedulerTriggerConfig> = defaultSchedulerTriggers()
)

fun defaultOwnerApprovalGates(): List<OwnerApprovalGateItem> =
    OwnerApprovalCategory.entries.map { category ->
        OwnerApprovalGateItem(
            category = category,
            status = "LOCKED_AWAITING_OWNER",
            detail = "Strictly requires explicit approval from Owner (Bikash Kumar Naik) before execution."
        )
    }

fun defaultSchedulerTriggers(): List<SchedulerTriggerConfig> = listOf(
    SchedulerTriggerConfig("trigger_health_interval", "Scheduled Health Checks", "Every 60 mins (WorkManager)", true, "Android WorkManager (₹0)"),
    SchedulerTriggerConfig("trigger_code_mod", "After Every Code Modification / Push", "On Git push & PR", true, "GitHub Actions CI (₹0)"),
    SchedulerTriggerConfig("trigger_daily_regression", "Daily Complete Regression", "Daily 02:00 UTC", true, "GitHub Actions Cron + WorkManager (₹0)"),
    SchedulerTriggerConfig("trigger_weekly_sec_perf", "Weekly Security & Performance Audit", "Sundays 04:00 UTC", true, "GitHub Actions Cron (₹0)"),
    SchedulerTriggerConfig("trigger_pre_release", "Pre-Release Full Verification", "Before APK / AAB release", true, "CI + Owner Gate (₹0)"),
    SchedulerTriggerConfig("trigger_post_deploy", "Post-Deployment Smoke Test", "After release install", true, "Live Testing Engineer (₹0)")
)

/**
 * Durable on-device store for Permanent Test History, Verified Fix Knowledge Base,
 * Owner Approval Safety Gates, Audit Logs, and Scheduler Policies.
 *
 * Uses atomic JSON file writes inside app-private filesDir so Room v34 stays untouched
 * with zero destructive database migration risk.
 */
class Phase55HistoryAndSchedulerStore(
    private val context: Context
) {
    private val storeFile: File
        get() = File(context.filesDir, "phase55_mayavi_qa_store.json")

    @Synchronized
    fun loadState(): Phase55PersistedState {
        val file = storeFile
        if (!file.exists()) return Phase55PersistedState()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))

            val historyList = mutableListOf<PermanentTestRunRecord>()
            val historyArr = root.optJSONArray("runHistory") ?: JSONArray()
            for (i in 0 until historyArr.length()) {
                val obj = historyArr.getJSONObject(i)
                historyList += PermanentTestRunRecord(
                    runId = obj.optString("runId"),
                    timestampMs = obj.optLong("timestampMs"),
                    commandCode = obj.optString("commandCode"),
                    commandLabel = obj.optString("commandLabel"),
                    totalExecuted = obj.optInt("totalExecuted"),
                    passedCount = obj.optInt("passedCount"),
                    liveVerifiedCount = obj.optInt("liveVerifiedCount"),
                    failedCount = obj.optInt("failedCount"),
                    blockedCount = obj.optInt("blockedCount"),
                    pendingCount = obj.optInt("pendingCount"),
                    skippedCount = obj.optInt("skippedCount"),
                    simulatedCount = obj.optInt("simulatedCount"),
                    notSupportedCount = obj.optInt("notSupportedCount"),
                    overallHealthScore = obj.optInt("overallHealthScore"),
                    actualCostInr = obj.optDouble("actualCostInr", 0.0)
                )
            }

            val kbList = mutableListOf<VerifiedFixKnowledgeEntry>()
            val kbArr = root.optJSONArray("knowledgeBase") ?: JSONArray()
            for (i in 0 until kbArr.length()) {
                val obj = kbArr.getJSONObject(i)
                kbList += VerifiedFixKnowledgeEntry(
                    id = obj.optString("id"),
                    defectSignature = obj.optString("defectSignature"),
                    affectedModule = obj.optString("affectedModule"),
                    verifiedFixPattern = obj.optString("verifiedFixPattern"),
                    occurrencesObserved = obj.optInt("occurrencesObserved", 1),
                    lastSeenMs = obj.optLong("lastSeenMs")
                )
            }

            val savedGateMap = mutableMapOf<String, OwnerApprovalGateItem>()
            val gateArr = root.optJSONArray("ownerGates") ?: JSONArray()
            for (i in 0 until gateArr.length()) {
                val obj = gateArr.getJSONObject(i)
                val cat = runCatching { OwnerApprovalCategory.valueOf(obj.optString("category")) }.getOrNull()
                    ?: continue
                savedGateMap[cat.name] = OwnerApprovalGateItem(
                    category = cat,
                    status = obj.optString("status", "LOCKED_AWAITING_OWNER"),
                    detail = obj.optString("detail"),
                    lastUpdatedMs = obj.optLong("lastUpdatedMs")
                )
            }
            val mergedGates = defaultOwnerApprovalGates().map { defaultGate ->
                savedGateMap[defaultGate.category.name] ?: defaultGate
            }

            val auditList = mutableListOf<OwnerAuditLogEntry>()
            val auditArr = root.optJSONArray("auditLogs") ?: JSONArray()
            for (i in 0 until auditArr.length()) {
                val obj = auditArr.getJSONObject(i)
                auditList += OwnerAuditLogEntry(
                    timestampMs = obj.optLong("timestampMs"),
                    actor = obj.optString("actor"),
                    action = obj.optString("action"),
                    detail = obj.optString("detail")
                )
            }

            val savedTriggerMap = mutableMapOf<String, Boolean>()
            val trigArr = root.optJSONArray("schedulerTriggers") ?: JSONArray()
            for (i in 0 until trigArr.length()) {
                val obj = trigArr.getJSONObject(i)
                savedTriggerMap[obj.optString("id")] = obj.optBoolean("enabled", true)
            }
            val mergedTriggers = defaultSchedulerTriggers().map { t ->
                t.copy(enabled = savedTriggerMap[t.id] ?: t.enabled)
            }

            Phase55PersistedState(
                runHistory = historyList,
                knowledgeBase = kbList,
                ownerGates = mergedGates,
                auditLogs = auditList,
                schedulerTriggers = mergedTriggers
            )
        }.getOrElse { Phase55PersistedState() }
    }

    @Synchronized
    fun saveState(state: Phase55PersistedState) {
        runCatching {
            val root = JSONObject()

            val historyArr = JSONArray()
            state.runHistory.take(50).forEach { r ->
                historyArr.put(
                    JSONObject().apply {
                        put("runId", r.runId)
                        put("timestampMs", r.timestampMs)
                        put("commandCode", r.commandCode)
                        put("commandLabel", r.commandLabel)
                        put("totalExecuted", r.totalExecuted)
                        put("passedCount", r.passedCount)
                        put("liveVerifiedCount", r.liveVerifiedCount)
                        put("failedCount", r.failedCount)
                        put("blockedCount", r.blockedCount)
                        put("pendingCount", r.pendingCount)
                        put("skippedCount", r.skippedCount)
                        put("simulatedCount", r.simulatedCount)
                        put("notSupportedCount", r.notSupportedCount)
                        put("overallHealthScore", r.overallHealthScore)
                        put("actualCostInr", r.actualCostInr)
                    }
                )
            }
            root.put("runHistory", historyArr)

            val kbArr = JSONArray()
            state.knowledgeBase.take(50).forEach { kb ->
                kbArr.put(
                    JSONObject().apply {
                        put("id", kb.id)
                        put("defectSignature", kb.defectSignature)
                        put("affectedModule", kb.affectedModule)
                        put("verifiedFixPattern", kb.verifiedFixPattern)
                        put("occurrencesObserved", kb.occurrencesObserved)
                        put("lastSeenMs", kb.lastSeenMs)
                    }
                )
            }
            root.put("knowledgeBase", kbArr)

            val gateArr = JSONArray()
            state.ownerGates.forEach { g ->
                gateArr.put(
                    JSONObject().apply {
                        put("category", g.category.name)
                        put("status", g.status)
                        put("detail", g.detail)
                        put("lastUpdatedMs", g.lastUpdatedMs)
                    }
                )
            }
            root.put("ownerGates", gateArr)

            val auditArr = JSONArray()
            state.auditLogs.take(100).forEach { a ->
                auditArr.put(
                    JSONObject().apply {
                        put("timestampMs", a.timestampMs)
                        put("actor", a.actor)
                        put("action", a.action)
                        put("detail", a.detail)
                    }
                )
            }
            root.put("auditLogs", auditArr)

            val trigArr = JSONArray()
            state.schedulerTriggers.forEach { t ->
                trigArr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("enabled", t.enabled)
                    }
                )
            }
            root.put("schedulerTriggers", trigArr)

            val tmp = File(context.filesDir, "phase55_mayavi_qa_store.tmp")
            tmp.writeText(root.toString(2), Charsets.UTF_8)
            if (!tmp.renameTo(storeFile)) {
                storeFile.writeText(root.toString(2), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun recordRunAndKnowledge(
        report: MayaviMasterTestReport,
        command: MasterQaCommand
    ): Phase55PersistedState {
        val current = loadState()
        val newRecord = PermanentTestRunRecord(
            runId = report.runId,
            timestampMs = report.generatedAtMs,
            commandCode = command.code,
            commandLabel = command.buttonLabel,
            totalExecuted = report.totalExecuted,
            passedCount = report.passedCount,
            liveVerifiedCount = report.liveVerifiedCount,
            failedCount = report.failedCount,
            blockedCount = report.blockedCount,
            pendingCount = report.pendingCount,
            skippedCount = report.skippedCount,
            simulatedCount = report.simulatedCount,
            notSupportedCount = report.notSupportedCount,
            overallHealthScore = report.overallHealthScore,
            actualCostInr = report.actualCostInr
        )

        val kbById = current.knowledgeBase.associateBy { it.id }.toMutableMap()
        report.bugRepairs.forEach { repair ->
            val existing = kbById[repair.id]
            kbById[repair.id] = VerifiedFixKnowledgeEntry(
                id = repair.id,
                defectSignature = repair.exactError,
                affectedModule = repair.affectedModule,
                verifiedFixPattern = repair.proposedSafeRepair,
                occurrencesObserved = (existing?.occurrencesObserved ?: 0) + 1,
                lastSeenMs = report.generatedAtMs
            )
        }

        val auditEntry = OwnerAuditLogEntry(
            timestampMs = report.generatedAtMs,
            actor = "SUPREME_AI_TESTING_CEO",
            action = "EXECUTED_${command.name}",
            detail = "Executed ${command.buttonLabel}: PASS=${report.passedCount}, LIVE=${report.liveVerifiedCount}, FAIL=${report.failedCount}, BLOCKED=${report.blockedCount}, Cost=₹${"%.2f".format(report.actualCostInr)}"
        )

        val updated = current.copy(
            runHistory = listOf(newRecord) + current.runHistory.take(49),
            knowledgeBase = kbById.values.sortedByDescending { it.lastSeenMs },
            auditLogs = listOf(auditEntry) + current.auditLogs.take(99)
        )
        saveState(updated)
        return updated
    }

    fun recordOwnerGateDecision(
        category: OwnerApprovalCategory,
        approved: Boolean,
        note: String
    ): Phase55PersistedState {
        val now = System.currentTimeMillis()
        val current = loadState()
        val nextStatus = if (approved) "OWNER_APPROVED" else "LOCKED_AWAITING_OWNER"
        val updatedGates = current.ownerGates.map { gate ->
            if (gate.category == category) {
                gate.copy(status = nextStatus, detail = note, lastUpdatedMs = now)
            } else gate
        }
        val audit = OwnerAuditLogEntry(
            timestampMs = now,
            actor = "OWNER_BIKASH_KUMAR_NAIK",
            action = if (approved) "APPROVED_${category.name}" else "LOCKED_${category.name}",
            detail = note
        )
        val updated = current.copy(
            ownerGates = updatedGates,
            auditLogs = listOf(audit) + current.auditLogs.take(99)
        )
        saveState(updated)
        return updated
    }

    fun updateSchedulerTrigger(triggerId: String, enabled: Boolean): Phase55PersistedState {
        val now = System.currentTimeMillis()
        val current = loadState()
        val updatedTriggers = current.schedulerTriggers.map { t ->
            if (t.id == triggerId) t.copy(enabled = enabled) else t
        }
        val audit = OwnerAuditLogEntry(
            timestampMs = now,
            actor = "SUPREME_AI_TESTING_CEO",
            action = "SCHEDULER_POLICY_UPDATED",
            detail = "Trigger $triggerId set to ${if (enabled) "ENABLED" else "PAUSED"}."
        )
        val updated = current.copy(
            schedulerTriggers = updatedTriggers,
            auditLogs = listOf(audit) + current.auditLogs.take(99)
        )
        saveState(updated)
        syncWorkManagerSchedules(updatedTriggers)
        return updated
    }

    fun syncWorkManagerSchedules(triggers: List<SchedulerTriggerConfig>) {
        runCatching {
            val wm = WorkManager.getInstance(context)
            val healthEnabled = triggers.firstOrNull { it.id == "trigger_health_interval" }?.enabled == true
            val dailyEnabled = triggers.firstOrNull { it.id == "trigger_daily_regression" }?.enabled == true

            if (healthEnabled) {
                val healthWork = PeriodicWorkRequestBuilder<Phase55ScheduledQaWorker>(60, TimeUnit.MINUTES)
                    .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                    .build()
                wm.enqueueUniquePeriodicWork(
                    WORK_HEALTH_CHECK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    healthWork
                )
            } else {
                wm.cancelUniqueWork(WORK_HEALTH_CHECK)
            }

            if (dailyEnabled) {
                val dailyWork = PeriodicWorkRequestBuilder<Phase55ScheduledQaWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                    .build()
                wm.enqueueUniquePeriodicWork(
                    WORK_DAILY_REGRESSION,
                    ExistingPeriodicWorkPolicy.KEEP,
                    dailyWork
                )
            } else {
                wm.cancelUniqueWork(WORK_DAILY_REGRESSION)
            }
        }
    }

    companion object {
        const val WORK_HEALTH_CHECK = "phase55_mayavi_health_check_periodic"
        const val WORK_DAILY_REGRESSION = "phase55_mayavi_daily_regression_periodic"
    }
}

/**
 * Real WorkManager CoroutineWorker that runs periodic zero-cost health checks
 * and records permanent run history without mutating any production user data.
 */
class Phase55ScheduledQaWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            val ceo = Phase55SupremeTestingCeoEngine(applicationContext)
            ceo.executeCommand(MasterQaCommand.LIVE_SYSTEM_HEALTH_CHECK)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
