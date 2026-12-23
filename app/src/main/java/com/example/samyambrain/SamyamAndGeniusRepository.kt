package com.example.samyambrain

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Thread-safe app-private JSON store for Supreme Samyam Brain & Genius Super Brain.
 * Strictly preserves Room DB v40 (no schema change, no database reset) and enforces:
 * - Emergency Stop / Pause / Resume
 * - Cross-project isolation & idempotent task queue (no duplicate jobs)
 * - Verified-payment-only revenue ledger (zero fake customers, orders, or profits)
 * - Full Samyam audit log
 */
class SamyamAndGeniusRepository(
    private val baseDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, SamyamConstants.STORE_DIR_NAME))

    private val lock = Any()
    private val controlFile get() = File(baseDir, "control.json")
    private val projectsFile get() = File(baseDir, "projects.json")
    private val tasksFile get() = File(baseDir, "tasks.json")
    private val researchFile get() = File(baseDir, "national_research.json")
    private val futureTechFile get() = File(baseDir, "future_tech.json")
    private val ledgerFile get() = File(baseDir, "business_ledger.json")
    private val knowledgeFile get() = File(baseDir, "knowledge.json")
    private val auditFile get() = File(baseDir, "audit_log.json")

    private fun ensureDir() {
        if (!baseDir.exists()) baseDir.mkdirs()
    }

    // ---- Control State (Emergency Stop / Pause / Resume) ----

    fun loadControlState(): SamyamControlState = synchronized(lock) {
        if (!controlFile.exists()) return SamyamControlState()
        return runCatching {
            val o = JSONObject(controlFile.readText())
            SamyamControlState(
                emergencyStopActive = o.optBoolean("emergencyStopActive", false),
                paused = o.optBoolean("paused", false),
                lastStageCompleted = runCatching { ExecutionStage.valueOf(o.optString("lastStageCompleted")) }
                    .getOrDefault(ExecutionStage.OBSERVE),
                totalCyclesRun = o.optInt("totalCyclesRun", 0),
                actualCostInr = o.optDouble("actualCostInr", 0.0),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            )
        }.getOrDefault(SamyamControlState())
    }

    fun setEmergencyStop(active: Boolean, actor: String = "OWNER"): SamyamControlState = synchronized(lock) {
        val next = loadControlState().copy(
            emergencyStopActive = active,
            paused = if (active) true else loadControlState().paused,
            updatedAtMs = System.currentTimeMillis()
        )
        saveControlState(next)
        appendAudit(actor, "EMERGENCY_STOP_${if (active) "ENGAGED" else "RELEASED"}", "ALLOW", "Owner authority updated emergency stop.")
        next
    }

    fun setPaused(paused: Boolean, actor: String = "OWNER"): SamyamControlState = synchronized(lock) {
        val next = loadControlState().copy(paused = paused, updatedAtMs = System.currentTimeMillis())
        saveControlState(next)
        appendAudit(actor, if (paused) "PAUSED" else "RESUMED", "ALLOW", "Execution loop pause state updated.")
        next
    }

    fun advanceExecutionCycle(): Result<SamyamControlState> = synchronized(lock) {
        val cur = loadControlState()
        if (cur.emergencyStopActive) {
            appendAudit("SUPREME_SAMYAM_BRAIN", "CYCLE_BLOCKED", "STOP_WITH_REASON", "Emergency Stop active.")
            return Result.failure(IllegalStateException("Emergency Stop is active. Release it before running a cycle."))
        }
        if (cur.paused) {
            appendAudit("SUPREME_SAMYAM_BRAIN", "CYCLE_PAUSED", "PAUSE_FOR_OWNER_APPROVAL", "System paused by Owner.")
            return Result.failure(IllegalStateException("System is paused. Resume to continue autonomous execution."))
        }
        val stages = ExecutionStage.entries
        val nextIdx = (stages.indexOf(cur.lastStageCompleted) + 1) % stages.size
        val nextStage = stages[nextIdx]
        val next = cur.copy(
            lastStageCompleted = nextStage,
            totalCyclesRun = cur.totalCyclesRun + 1,
            actualCostInr = SamyamConstants.ZERO_COST_CAP_INR,
            updatedAtMs = System.currentTimeMillis()
        )
        saveControlState(next)
        appendAudit("SUPREME_SAMYAM_BRAIN", "STAGE_${nextStage.name}", "ALLOW", "Completed stage ${nextStage.order}/12 within ₹0.00 cap.")
        Result.success(next)
    }

    private fun saveControlState(state: SamyamControlState) {
        ensureDir()
        controlFile.writeText(JSONObject().apply {
            put("emergencyStopActive", state.emergencyStopActive)
            put("paused", state.paused)
            put("lastStageCompleted", state.lastStageCompleted.name)
            put("totalCyclesRun", state.totalCyclesRun)
            put("actualCostInr", state.actualCostInr)
            put("updatedAtMs", state.updatedAtMs)
        }.toString(2))
    }

    // ---- Isolated Multi-Project Manager ----

    fun loadProjects(): List<ManagedProjectScope> = synchronized(lock) {
        if (!projectsFile.exists()) {
            val defaults = listOf(
                ManagedProjectScope("proj_cinema_core", "Bikash Cinema Engine (M1–M74)", listOf("CODE", "TEST", "MEDIA")),
                ManagedProjectScope("proj_paabxstreem", "PaAbXstreem Main OTT", listOf("OTT", "TEST")),
                ManagedProjectScope("proj_missutoox", "MISS U TOO X & M75 (Isolated 18+)", listOf("ISOLATED_18PLUS", "MODERATION")),
                ManagedProjectScope("proj_research_natdev", "National & Future Tech Research", listOf("RESEARCH", "DOCUMENT"))
            )
            saveProjects(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(projectsFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val perms = o.optJSONArray("allowedPermissions") ?: JSONArray()
                ManagedProjectScope(
                    projectId = o.optString("projectId"),
                    name = o.optString("name"),
                    allowedPermissions = (0 until perms.length()).mapNotNull { perms.optString(it).takeIf(String::isNotBlank) },
                    costLimitInr = o.optDouble("costLimitInr", 0.0),
                    status = runCatching { BrainExecutionStatus.valueOf(o.optString("status")) }
                        .getOrDefault(BrainExecutionStatus.CONFIGURED)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveProjects(projects: List<ManagedProjectScope>) {
        ensureDir()
        val arr = JSONArray()
        projects.forEach { p ->
            arr.put(JSONObject().apply {
                put("projectId", p.projectId)
                put("name", p.name)
                put("allowedPermissions", JSONArray(p.allowedPermissions))
                put("costLimitInr", p.costLimitInr)
                put("status", p.status.name)
            })
        }
        projectsFile.writeText(arr.toString(2))
    }

    // ---- Deduplicated Task Queue & Safe Recovery ----

    fun loadTasks(): List<ProjectTaskItem> = synchronized(lock) {
        if (!tasksFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(tasksFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ProjectTaskItem(
                    taskId = o.optString("taskId"),
                    projectId = o.optString("projectId"),
                    idempotencyKey = o.optString("idempotencyKey"),
                    title = o.optString("title"),
                    assignedAgentCode = o.optString("assignedAgentCode"),
                    stage = runCatching { ExecutionStage.valueOf(o.optString("stage")) }.getOrDefault(ExecutionStage.PLAN),
                    status = runCatching { BrainExecutionStatus.valueOf(o.optString("status")) }.getOrDefault(BrainExecutionStatus.NOT_STARTED),
                    retryCount = o.optInt("retryCount", 0),
                    maxRetries = o.optInt("maxRetries", 2),
                    requiresOwnerApproval = o.optBoolean("requiresOwnerApproval", false),
                    detail = o.optString("detail"),
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun enqueueTask(
        projectId: String,
        title: String,
        assignedAgentCode: String,
        estimatedCostInr: Double = 0.0,
        approvalCategory: OwnerApprovalCategory = OwnerApprovalCategory.NONE
    ): Result<ProjectTaskItem> = synchronized(lock) {
        if (loadProjects().none { it.projectId == projectId }) {
            return Result.failure(SecurityException("Cross-project leakage blocked: unknown projectId '$projectId'."))
        }
        val decision = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(
                actionSummary = title,
                estimatedCostInr = estimatedCostInr,
                approvalCategory = approvalCategory
            )
        )
        if (decision.verdict == SamyamDecisionVerdict.STOP_WITH_REASON) {
            appendAudit(assignedAgentCode, "TASK_STOPPED:$title", decision.verdict.name, decision.reason)
            return Result.failure(IllegalArgumentException(decision.reason))
        }
        val idemKey = "${projectId}:${title.trim().lowercase()}"
        val current = loadTasks()
        if (current.any { it.idempotencyKey == idemKey }) {
            return Result.failure(IllegalStateException("Duplicate task prevented (idempotencyKey='$idemKey')."))
        }
        val task = ProjectTaskItem(
            taskId = "tsk_${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            idempotencyKey = idemKey,
            title = title.trim(),
            assignedAgentCode = assignedAgentCode,
            stage = ExecutionStage.PLAN,
            status = if (decision.verdict == SamyamDecisionVerdict.PAUSE_FOR_OWNER_APPROVAL) {
                BrainExecutionStatus.OWNER_SETUP_REQUIRED
            } else {
                BrainExecutionStatus.CONFIGURED
            },
            requiresOwnerApproval = decision.verdict == SamyamDecisionVerdict.PAUSE_FOR_OWNER_APPROVAL,
            detail = decision.reason,
            updatedAtMs = System.currentTimeMillis()
        )
        saveTasks(current + task)
        appendAudit(assignedAgentCode, "TASK_ENQUEUED:${task.taskId}", decision.verdict.name, task.title)
        Result.success(task)
    }

    fun retryFailedTask(taskId: String): Result<ProjectTaskItem> = synchronized(lock) {
        val current = loadTasks()
        val target = current.firstOrNull { it.taskId == taskId }
            ?: return Result.failure(IllegalArgumentException("Task not found: $taskId"))
        if (target.retryCount >= target.maxRetries) {
            return Result.failure(IllegalStateException("Max retries (${target.maxRetries}) reached for $taskId."))
        }
        val updated = target.copy(
            retryCount = target.retryCount + 1,
            status = BrainExecutionStatus.CONFIGURED,
            updatedAtMs = System.currentTimeMillis()
        )
        saveTasks(current.map { if (it.taskId == taskId) updated else it })
        appendAudit("AG_20_RECOVERY", "TASK_RETRY:${updated.taskId}", "ALLOW", "Retry ${updated.retryCount}/${updated.maxRetries}")
        Result.success(updated)
    }

    private fun saveTasks(tasks: List<ProjectTaskItem>) {
        ensureDir()
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(JSONObject().apply {
                put("taskId", t.taskId)
                put("projectId", t.projectId)
                put("idempotencyKey", t.idempotencyKey)
                put("title", t.title)
                put("assignedAgentCode", t.assignedAgentCode)
                put("stage", t.stage.name)
                put("status", t.status.name)
                put("retryCount", t.retryCount)
                put("maxRetries", t.maxRetries)
                put("requiresOwnerApproval", t.requiresOwnerApproval)
                put("detail", t.detail)
                put("updatedAtMs", t.updatedAtMs)
            })
        }
        tasksFile.writeText(arr.toString(2))
    }

    // ---- National & Societal Research + Future Tech ----

    fun loadNationalResearch(): List<NationalDevResearchItem> = synchronized(lock) {
        if (!researchFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(researchFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                NationalDevResearchItem(
                    id = o.optString("id"),
                    domain = o.optString("domain"),
                    title = o.optString("title"),
                    summary = o.optString("summary"),
                    classification = runCatching { ResearchConfidence.valueOf(o.optString("classification")) }
                        .getOrDefault(ResearchConfidence.ESTIMATE),
                    sourceDate = o.optString("sourceDate"),
                    sourceNote = o.optString("sourceNote")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addNationalResearch(item: NationalDevResearchItem): Result<NationalDevResearchItem> = synchronized(lock) {
        val decision = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(actionSummary = "${item.title} ${item.summary}")
        )
        if (decision.verdict == SamyamDecisionVerdict.STOP_WITH_REASON) {
            return Result.failure(IllegalArgumentException(decision.reason))
        }
        val stored = item.copy(id = item.id.ifBlank { "nat_${UUID.randomUUID().toString().take(8)}" })
        val updated = loadNationalResearch() + stored
        ensureDir()
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("domain", r.domain)
                put("title", r.title)
                put("summary", r.summary)
                put("classification", r.classification.name)
                put("sourceDate", r.sourceDate)
                put("sourceNote", r.sourceNote)
            })
        }
        researchFile.writeText(arr.toString(2))
        appendAudit("AG_14_NATDEV", "RESEARCH_LOGGED", "ALLOW", "${stored.domain}: ${stored.title} (${stored.classification.name})")
        Result.success(stored)
    }

    fun loadFutureTechItems(): List<FutureTechResearchItem> = synchronized(lock) {
        if (!futureTechFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(futureTechFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                FutureTechResearchItem(
                    id = o.optString("id"),
                    field = o.optString("field"),
                    topic = o.optString("topic"),
                    feasibility = o.optString("feasibility"),
                    estimatedCostNote = o.optString("estimatedCostNote"),
                    roadmapSummary = o.optString("roadmapSummary"),
                    evidenceLevel = runCatching { ResearchConfidence.valueOf(o.optString("evidenceLevel")) }
                        .getOrDefault(ResearchConfidence.ESTIMATE)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun updateTaskStatus(taskId: String, newStatus: BrainExecutionStatus, detail: String = ""): Result<ProjectTaskItem> =
        synchronized(lock) {
            val current = loadTasks()
            val target = current.firstOrNull { it.taskId == taskId }
                ?: return Result.failure(IllegalArgumentException("Task not found: $taskId"))
            if (newStatus == BrainExecutionStatus.LIVE_VERIFIED && detail.isBlank()) {
                return Result.failure(IllegalArgumentException("LIVE_VERIFIED requires explicit execution evidence."))
            }
            val updated = target.copy(
                status = newStatus,
                detail = detail.ifBlank { target.detail },
                updatedAtMs = System.currentTimeMillis()
            )
            saveTasks(current.map { if (it.taskId == taskId) updated else it })
            appendAudit(target.assignedAgentCode, "TASK_STATUS_${newStatus.name}", "ALLOW", updated.title)
            Result.success(updated)
        }

    fun addFutureTechItem(item: FutureTechResearchItem): Result<FutureTechResearchItem> = synchronized(lock) {
        val decision = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(actionSummary = "${item.field} ${item.topic} ${item.roadmapSummary}")
        )
        if (decision.verdict == SamyamDecisionVerdict.STOP_WITH_REASON) {
            return Result.failure(IllegalArgumentException(decision.reason))
        }
        val stored = item.copy(id = item.id.ifBlank { "ft_${UUID.randomUUID().toString().take(8)}" })
        val updated = loadFutureTechItems() + stored
        ensureDir()
        val arr = JSONArray()
        updated.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("field", f.field)
                put("topic", f.topic)
                put("feasibility", f.feasibility)
                put("estimatedCostNote", f.estimatedCostNote)
                put("roadmapSummary", f.roadmapSummary)
                put("evidenceLevel", f.evidenceLevel.name)
            })
        }
        futureTechFile.writeText(arr.toString(2))
        appendAudit("AG_06_RESEARCH", "FUTURE_TECH_LOGGED", "ALLOW", "${stored.field}: ${stored.topic} (${stored.evidenceLevel.name})")
        Result.success(stored)
    }

    // ---- Verified-Payment-Only Business Ledger (Zero Fake Revenue) ----

    fun loadRevenueLedger(): List<BusinessRevenueEntry> = synchronized(lock) {
        if (!ledgerFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(ledgerFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                BusinessRevenueEntry(
                    entryId = o.optString("entryId"),
                    projectId = o.optString("projectId"),
                    description = o.optString("description"),
                    amountInr = o.optDouble("amountInr", 0.0),
                    paymentVerified = o.optBoolean("paymentVerified", false),
                    verificationRef = o.optString("verificationRef"),
                    recordedAtMs = o.optLong("recordedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordRevenueEntry(entry: BusinessRevenueEntry): Result<BusinessRevenueEntry> = synchronized(lock) {
        if (entry.amountInr <= 0.0) return Result.failure(IllegalArgumentException("Amount must be positive."))
        if (entry.paymentVerified && entry.verificationRef.isBlank()) {
            return Result.failure(IllegalArgumentException("Verified revenue requires an actual payment verification reference."))
        }
        val stored = entry.copy(
            entryId = entry.entryId.ifBlank { "rev_${UUID.randomUUID().toString().take(8)}" },
            recordedAtMs = System.currentTimeMillis()
        )
        val updated = loadRevenueLedger() + stored
        ensureDir()
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(JSONObject().apply {
                put("entryId", e.entryId)
                put("projectId", e.projectId)
                put("description", e.description)
                put("amountInr", e.amountInr)
                put("paymentVerified", e.paymentVerified)
                put("verificationRef", e.verificationRef)
                put("recordedAtMs", e.recordedAtMs)
            })
        }
        ledgerFile.writeText(arr.toString(2))
        appendAudit("AG_12_FIN", "REVENUE_RECORDED", "ALLOW", "₹${stored.amountInr} (verified=${stored.paymentVerified})")
        Result.success(stored)
    }

    fun verifiedRevenueTotalInr(): Double = loadRevenueLedger()
        .filter { it.paymentVerified && it.verificationRef.isNotBlank() }
        .sumOf { it.amountInr }

    // ---- Knowledge System (Never claims model weights retrained) ----

    fun loadKnowledgeEntries(): List<KnowledgeEntry> = synchronized(lock) {
        if (!knowledgeFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(knowledgeFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                KnowledgeEntry(
                    entryId = o.optString("entryId"),
                    topic = o.optString("topic"),
                    takeaway = o.optString("takeaway"),
                    sourceDate = o.optString("sourceDate"),
                    confidence = runCatching { ResearchConfidence.valueOf(o.optString("confidence")) }
                        .getOrDefault(ResearchConfidence.ESTIMATE),
                    outcome = o.optString("outcome", "REFERENCE"),
                    modelWeightsRetrained = false
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addKnowledgeEntry(topic: String, takeaway: String, sourceDate: String, confidence: ResearchConfidence, outcome: String): KnowledgeEntry =
        synchronized(lock) {
            val entry = KnowledgeEntry(
                entryId = "kn_${UUID.randomUUID().toString().take(8)}",
                topic = topic.trim(),
                takeaway = takeaway.trim(),
                sourceDate = sourceDate.trim(),
                confidence = confidence,
                outcome = outcome.trim().ifBlank { "REFERENCE" },
                modelWeightsRetrained = false
            )
            val updated = loadKnowledgeEntries() + entry
            ensureDir()
            val arr = JSONArray()
            updated.forEach { k ->
                arr.put(JSONObject().apply {
                    put("entryId", k.entryId)
                    put("topic", k.topic)
                    put("takeaway", k.takeaway)
                    put("sourceDate", k.sourceDate)
                    put("confidence", k.confidence.name)
                    put("outcome", k.outcome)
                    put("modelWeightsRetrained", false)
                })
            }
            knowledgeFile.writeText(arr.toString(2))
            entry
        }

    // ---- Audit Log ----

    fun loadAuditLogs(): List<SamyamAuditLogEntry> = synchronized(lock) {
        if (!auditFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(auditFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                SamyamAuditLogEntry(
                    logId = o.optString("logId"),
                    actor = o.optString("actor"),
                    action = o.optString("action"),
                    verdict = o.optString("verdict"),
                    detail = o.optString("detail"),
                    timestampMs = o.optLong("timestampMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendAudit(actor: String, action: String, verdict: String, detail: String): Unit = synchronized(lock) {
        ensureDir()
        val next = (listOf(
            SamyamAuditLogEntry(
                logId = "aud_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                action = action,
                verdict = verdict,
                detail = detail,
                timestampMs = System.currentTimeMillis()
            )
        ) + loadAuditLogs()).take(100)
        val arr = JSONArray()
        next.forEach { a ->
            arr.put(JSONObject().apply {
                put("logId", a.logId)
                put("actor", a.actor)
                put("action", a.action)
                put("verdict", a.verdict)
                put("detail", a.detail)
                put("timestampMs", a.timestampMs)
            })
        }
        auditFile.writeText(arr.toString(2))
    }

    fun exportStatusReports(automatedTestStatus: String = "CONFIGURED"): Pair<File, File> = synchronized(lock) {
        val control = loadControlState()
        val projects = loadProjects()
        val tasks = loadTasks()
        val verifiedRev = verifiedRevenueTotalInr()
        val failedCount = tasks.count { it.status == BrainExecutionStatus.FAILED || it.status == BrainExecutionStatus.BLOCKED }
        val pendingApprovalCount = tasks.count { it.requiresOwnerApproval || it.status == BrainExecutionStatus.OWNER_SETUP_REQUIRED }
        val totalRecoveryAttempts = tasks.sumOf { it.retryCount }
        val files = SamyamStatusReporter.writeStatusReports(
            targetDir = File(baseDir, "reports"),
            control = control,
            projectCount = projects.size,
            taskCount = tasks.size,
            verifiedRevenueInr = verifiedRev,
            failedTaskCount = failedCount,
            pendingApprovalCount = pendingApprovalCount,
            recoveryAttempts = totalRecoveryAttempts,
            automatedTestStatus = automatedTestStatus
        )
        appendAudit(
            actor = "SUPREME_SAMYAM_BRAIN",
            action = "STATUS_REPORTS_EXPORTED",
            verdict = "ALLOW",
            detail = "Exported ${files.first.name} and ${files.second.name} (retries=$totalRecoveryAttempts)"
        )
        files
    }
}
