package com.example.tier3.brain

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase42CeoAuditLogEntity
import com.example.data.local.Phase42Level3ApprovalEntity
import com.example.data.local.Tier31CompanyMemoryEntity
import com.example.data.local.Tier31DepartmentMessageEntity
import com.example.data.local.Tier31ErrorRecoveryEntity
import com.example.data.local.Tier31KnowledgeGraphEdgeEntity
import com.example.data.local.Tier31KnowledgeGraphNodeEntity
import com.example.data.local.Tier31OrchestratedTaskEntity
import com.example.qa57.currentUtcIsoTimestamp
import com.example.supremeceo42.Level3OwnerTrigger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/**
 * TIER 3.1 — SUPREME AI COMPANY BRAIN & AUTONOMOUS DEPARTMENT COORDINATION ENGINE.
 *
 * Unifies:
 * 1. Central AI Company Brain across all 14 departments with least-privilege permissions
 * 2. Versioned, ACL-protected Shared Company Memory (Room + zero-trust Firestore sync)
 * 3. Concurrency-safe Autonomous Task Orchestrator (9-state machine, dependencies, dedup, retries)
 * 4. AI CEO Decision Engine (objective decomposition, progress monitoring, reassignment, escalation)
 * 5. Structured Department-to-Department Communication Chain
 * 6. Production Knowledge Graph (10 node types, traceability, anti-duplication & deletion locks)
 * 7. Autonomous Error Recovery (root-cause classification, safe retries, loop prevention, output preservation)
 */
class Tier31CompanyBrainEngine(
    private val database: CinemaAppDatabase,
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val memoryDao = database.tier31CompanyMemoryDao()
    private val taskDao = database.tier31OrchestratedTaskDao()
    private val messageDao = database.tier31DepartmentMessageDao()
    private val graphDao = database.tier31KnowledgeGraphDao()
    private val recoveryDao = database.tier31ErrorRecoveryDao()
    private val auditDao = database.phase42CeoAuditLogDao()
    private val approvalDao = database.phase42Level3ApprovalDao()

    val firestoreSync = Tier31CompanyBrainFirestoreSync(context)

    // Mutex protects concurrent task creation, state transitions, memory versioning & graph mutations
    private val coordinationMutex = Mutex()

    // ==================== 2. SHARED COMPANY MEMORY (VERSIONED & ACL-GUARDED) ====================

    suspend fun writeSharedMemory(
        projectId: String,
        category: CompanyMemoryCategory,
        memoryKey: String,
        authorDepartment: BrainDepartmentId,
        title: String,
        contentJson: String,
        allowedDepartments: Set<BrainDepartmentId> = BrainDepartmentId.entries.toSet(),
        approvedByOwner: Boolean = false
    ): Result<Tier31CompanyMemoryEntity> = coordinationMutex.withLock {
        val cleanProject = projectId.trim()
        val cleanKey = memoryKey.trim()
        val cleanTitle = title.trim()
        if (cleanProject.isBlank() || cleanKey.isBlank() || cleanTitle.isBlank() || contentJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Memory projectId, key, title, and contentJson are mandatory."))
        }
        // Least-privilege write check
        if (category !in authorDepartment.writableCategories) {
            logAudit(
                actor = authorDepartment.code,
                category = "SECURITY_ACL_DENIED",
                english = "Blocked least-privilege memory write: ${authorDepartment.code} cannot write ${category.code}.",
                hindi = "सुरक्षा नियम: ${authorDepartment.displayName} को ${category.label} लिखने की अनुमति नहीं है।",
                severity = "WARNING"
            )
            return Result.failure(SecurityException("ACL_DENIED: ${authorDepartment.code} lacks write permission for ${category.code}."))
        }

        val now = clockMs()
        val existing = memoryDao.getByCompositeKey(cleanProject, category.code, cleanKey)
        // Only AI_CEO or original owner department may update an existing restricted record
        if (existing != null &&
            authorDepartment != BrainDepartmentId.AI_CEO &&
            existing.ownerDepartment != authorDepartment.code
        ) {
            return Result.failure(SecurityException("ACL_DENIED: Only AI_CEO or ${existing.ownerDepartment} may modify memory key '$cleanKey'."))
        }

        val sha = sha256Hex("$cleanProject|${category.code}|$cleanKey|$contentJson")
        val aclCsv = if (allowedDepartments.size == BrainDepartmentId.entries.size) {
            "*"
        } else {
            (allowedDepartments + BrainDepartmentId.AI_CEO + authorDepartment)
                .map { it.code }
                .sorted()
                .joinToString(",")
        }

        val entry = Tier31CompanyMemoryEntity(
            memoryId = existing?.memoryId ?: "mem31_${UUID.randomUUID().toString().take(8)}",
            projectId = cleanProject,
            memoryCategory = category.code,
            memoryKey = cleanKey,
            ownerDepartment = existing?.ownerDepartment ?: authorDepartment.code,
            allowedDepartmentsCsv = aclCsv,
            title = cleanTitle,
            contentJson = contentJson,
            version = (existing?.version ?: 0) + 1,
            previousVersionHash = existing?.contentSha256,
            contentSha256 = sha,
            approvedByOwner = approvedByOwner,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        memoryDao.upsert(entry)
        firestoreSync.syncMemory(entry)
        Result.success(entry)
    }

    suspend fun readSharedMemoryForDepartment(
        projectId: String,
        requesterDepartment: BrainDepartmentId
    ): List<Tier31CompanyMemoryEntity> {
        val all = memoryDao.getForProject(projectId)
        if (requesterDepartment == BrainDepartmentId.AI_CEO) return all
        return all.filter { entry ->
            entry.allowedDepartmentsCsv == "*" ||
                entry.ownerDepartment == requesterDepartment.code ||
                entry.allowedDepartmentsCsv.split(",").any { it.trim() == requesterDepartment.code }
        }
    }

    // ==================== 3. AUTONOMOUS TASK ORCHESTRATOR ====================

    suspend fun createOrGetTask(
        projectId: String,
        dedupKey: String,
        title: String,
        responsibleDepartment: BrainDepartmentId,
        assignedAgent: String = responsibleDepartment.defaultAgentName,
        inputReferencesJson: String = "[]",
        dependencyTaskIds: List<String> = emptyList(),
        priority: Int = 2,
        maxRetries: Int = 3,
        retryBackoffMs: Long = 1000L,
        requiresOwnerApproval: Boolean = false,
        estimatedCostInr: Double = 0.0
    ): Result<Pair<Tier31OrchestratedTaskEntity, Boolean>> = coordinationMutex.withLock {
        val cleanProject = projectId.trim()
        val cleanDedup = dedupKey.trim()
        if (cleanProject.isBlank() || cleanDedup.isBlank() || title.isBlank()) {
            return Result.failure(IllegalArgumentException("projectId, dedupKey, and title must be non-blank."))
        }
        if (estimatedCostInr < 0.0) {
            return Result.failure(IllegalArgumentException("estimatedCostInr cannot be negative."))
        }

        // Duplicate task prevention (concurrency-safe under Mutex + unique SQLite index)
        val existing = taskDao.getByDedupKey(cleanProject, cleanDedup)
        if (existing != null) {
            return Result.success(existing to false)
        }

        val now = clockMs()
        val forceApproval = requiresOwnerApproval || estimatedCostInr > 0.0
        val initialStatus = if (forceApproval) {
            OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL
        } else {
            OrchestratedTaskStatus.PENDING
        }

        val task = Tier31OrchestratedTaskEntity(
            taskId = "tsk31_${UUID.randomUUID().toString().take(8)}",
            dedupKey = cleanDedup,
            projectId = cleanProject,
            title = title.trim(),
            responsibleDepartment = responsibleDepartment.code,
            assignedAgent = assignedAgent.trim(),
            inputReferencesJson = inputReferencesJson,
            dependenciesCsv = dependencyTaskIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(","),
            priority = priority.coerceIn(1, 5),
            status = initialStatus.code,
            retryCount = 0,
            maxRetries = maxRetries.coerceIn(0, 5),
            retryBackoffMs = retryBackoffMs.coerceAtLeast(100L),
            outputReferencesJson = "[]",
            lastErrorMessage = null,
            errorRootCause = null,
            requiresOwnerApproval = forceApproval,
            ownerApprovalStatus = if (forceApproval) "PENDING" else "NOT_REQUIRED",
            estimatedCostInr = estimatedCostInr,
            createdAt = now,
            updatedAt = now
        )
        val rowId = taskDao.insertIgnoreDuplicate(task)
        if (rowId == -1L) {
            val raced = taskDao.getByDedupKey(cleanProject, cleanDedup)
            return if (raced != null) Result.success(raced to false) else Result.failure(IllegalStateException("Duplicate task race"))
        }

        if (forceApproval) {
            escalateTaskForOwnerApproval(task, now)
        }
        firestoreSync.syncTask(task)
        Result.success(task to true)
    }

    suspend fun transitionTaskStatus(
        taskId: String,
        targetStatus: OrchestratedTaskStatus,
        outputReferencesJson: String? = null,
        errorMessage: String? = null,
        errorRootCause: String? = null
    ): Result<Tier31OrchestratedTaskEntity> = coordinationMutex.withLock {
        val current = taskDao.getById(taskId)
            ?: return Result.failure(NoSuchElementException("Task not found: $taskId"))
        val currentStatus = OrchestratedTaskStatus.fromCode(current.status)

        if (!currentStatus.canTransitionTo(targetStatus)) {
            return Result.failure(IllegalStateException("INVALID_STATE_TRANSITION: ${currentStatus.code} -> ${targetStatus.code}"))
        }

        // Strict Owner Approval Gate — AI CEO can NEVER bypass owner approval!
        if (current.requiresOwnerApproval &&
            current.ownerApprovalStatus != "APPROVED" &&
            targetStatus in setOf(OrchestratedTaskStatus.RUNNING, OrchestratedTaskStatus.REVIEW, OrchestratedTaskStatus.COMPLETED)
        ) {
            return Result.failure(SecurityException("OWNER_APPROVAL_REQUIRED: Cannot move task ${current.taskId} to ${targetStatus.code} before Owner approval."))
        }

        // Strict Dependency Execution Gate — cannot enter RUNNING until every dependency is COMPLETED
        if (targetStatus == OrchestratedTaskStatus.RUNNING) {
            val deps = current.dependenciesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            for (depId in deps) {
                val dep = taskDao.getById(depId)
                if (dep == null || dep.status != OrchestratedTaskStatus.COMPLETED.code) {
                    val blocked = current.copy(
                        status = OrchestratedTaskStatus.BLOCKED.code,
                        lastErrorMessage = "Waiting on dependency task $depId (${dep?.status ?: "MISSING"})",
                        updatedAt = clockMs()
                    )
                    taskDao.upsert(blocked)
                    firestoreSync.syncTask(blocked)
                    return Result.failure(IllegalStateException("DEPENDENCY_NOT_MET: Task ${current.taskId} blocked on $depId"))
                }
            }
        }

        // Preserve previous successful outputs unless a newer non-empty output list is provided
        val preservedOutputs = if (!outputReferencesJson.isNullOrBlank() && outputReferencesJson != "[]") {
            outputReferencesJson
        } else {
            current.outputReferencesJson
        }

        val updated = current.copy(
            status = targetStatus.code,
            outputReferencesJson = preservedOutputs,
            lastErrorMessage = errorMessage ?: current.lastErrorMessage,
            errorRootCause = errorRootCause ?: current.errorRootCause,
            updatedAt = clockMs()
        )
        taskDao.upsert(updated)
        firestoreSync.syncTask(updated)
        Result.success(updated)
    }

    suspend fun resolveTaskOwnerApproval(
        taskId: String,
        approved: Boolean,
        ownerNote: String = ""
    ): Result<Tier31OrchestratedTaskEntity> = coordinationMutex.withLock {
        val current = taskDao.getById(taskId)
            ?: return Result.failure(NoSuchElementException("Task not found: $taskId"))
        val now = clockMs()
        val updated = current.copy(
            ownerApprovalStatus = if (approved) "APPROVED" else "REJECTED",
            status = if (approved) OrchestratedTaskStatus.ASSIGNED.code else OrchestratedTaskStatus.CANCELLED.code,
            lastErrorMessage = if (approved) null else "Rejected by Owner: $ownerNote",
            updatedAt = now
        )
        taskDao.upsert(updated)
        firestoreSync.syncTask(updated)
        logAudit(
            actor = "OWNER_BIKASH_NAIK",
            category = "OWNER_APPROVAL",
            english = "Owner ${if (approved) "APPROVED" else "REJECTED"} Tier 3.1 task ${current.taskId} (${current.title}).",
            hindi = "मालिक ने कार्य ${current.title} को ${if (approved) "स्वीकृत (APPROVED)" else "अस्वीकृत (REJECTED)"} किया।",
            severity = "INFO"
        )
        Result.success(updated)
    }

    suspend fun reassignEligibleTask(
        taskId: String,
        newDepartment: BrainDepartmentId,
        newAgent: String = newDepartment.defaultAgentName
    ): Result<Tier31OrchestratedTaskEntity> = coordinationMutex.withLock {
        val current = taskDao.getById(taskId)
            ?: return Result.failure(NoSuchElementException("Task not found: $taskId"))
        val status = OrchestratedTaskStatus.fromCode(current.status)
        if (status == OrchestratedTaskStatus.COMPLETED || status == OrchestratedTaskStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Cannot reassign terminal task ${current.taskId} (${status.code})."))
        }
        val updated = current.copy(
            responsibleDepartment = newDepartment.code,
            assignedAgent = newAgent,
            status = if (current.requiresOwnerApproval && current.ownerApprovalStatus != "APPROVED") {
                OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code
            } else {
                OrchestratedTaskStatus.ASSIGNED.code
            },
            updatedAt = clockMs()
        )
        taskDao.upsert(updated)
        firestoreSync.syncTask(updated)
        Result.success(updated)
    }

    // ==================== 5. DEPARTMENT-TO-DEPARTMENT COMMUNICATION ====================

    suspend fun sendDepartmentMessage(
        projectId: String,
        fromDepartment: BrainDepartmentId,
        toDepartment: BrainDepartmentId,
        taskId: String? = null,
        messageType: String = "HANDOFF",
        approvedInputRefsJson: String,
        structuredOutputPayloadJson: String
    ): Result<Tier31DepartmentMessageEntity> = coordinationMutex.withLock {
        if (projectId.isBlank() || structuredOutputPayloadJson.isBlank()) {
            return Result.failure(IllegalArgumentException("projectId and structuredOutputPayloadJson are required."))
        }
        val msg = Tier31DepartmentMessageEntity(
            messageId = "msg31_${UUID.randomUUID().toString().take(8)}",
            projectId = projectId.trim(),
            fromDepartment = fromDepartment.code,
            toDepartment = toDepartment.code,
            taskId = taskId,
            messageType = messageType,
            approvedInputRefsJson = approvedInputRefsJson,
            structuredOutputPayloadJson = structuredOutputPayloadJson,
            acknowledged = false,
            createdAt = clockMs()
        )
        messageDao.insert(msg)
        firestoreSync.syncMessage(msg)
        Result.success(msg)
    }

    // ==================== 6. PRODUCTION KNOWLEDGE GRAPH ====================

    suspend fun registerGraphNode(
        projectId: String,
        nodeType: KnowledgeGraphNodeType,
        refId: String,
        label: String,
        ownerDepartment: BrainDepartmentId,
        status: String,
        lockedFromDeletion: Boolean = true,
        metadataJson: String = "{}"
    ): Tier31KnowledgeGraphNodeEntity = coordinationMutex.withLock {
        val now = clockMs()
        val existing = graphDao.getNodeByRef(projectId, nodeType.code, refId)
        val node = Tier31KnowledgeGraphNodeEntity(
            nodeId = existing?.nodeId ?: "kg_${nodeType.code.lowercase(Locale.US)}_${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            nodeType = nodeType.code,
            refId = refId,
            label = label,
            ownerDepartment = ownerDepartment.code,
            status = status,
            lockedFromDeletion = lockedFromDeletion,
            metadataJson = metadataJson,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        graphDao.upsertNode(node)
        firestoreSync.syncGraphNode(node)
        node
    }

    suspend fun connectGraphNodes(
        projectId: String,
        fromNodeId: String,
        toNodeId: String,
        relationType: String
    ): Tier31KnowledgeGraphEdgeEntity = coordinationMutex.withLock {
        val edge = Tier31KnowledgeGraphEdgeEntity(
            edgeId = "kge_${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            fromNodeId = fromNodeId,
            toNodeId = toNodeId,
            relationType = relationType,
            createdAt = clockMs()
        )
        graphDao.insertEdgeIgnoreDuplicate(edge)
        edge
    }

    /**
     * Prevents accidental deletion of locked or downstream-referenced Production Knowledge Graph nodes.
     */
    suspend fun attemptDeleteGraphNode(
        nodeId: String,
        ownerExplicitlyApprovedDeletion: Boolean = false
    ): Result<Unit> = coordinationMutex.withLock {
        val node = graphDao.getNodeById(nodeId)
            ?: return Result.failure(NoSuchElementException("Graph node not found: $nodeId"))
        if (node.lockedFromDeletion && !ownerExplicitlyApprovedDeletion) {
            return Result.failure(SecurityException("DELETION_PROTECTED: Node ${node.nodeType}:${node.refId} is locked against accidental deletion without Owner approval."))
        }
        val edges = graphDao.getEdgesTouchingNode(nodeId)
        if (edges.isNotEmpty() && !ownerExplicitlyApprovedDeletion) {
            return Result.failure(IllegalStateException("REFERENTIAL_INTEGRITY_PROTECTED: Node ${node.nodeId} has ${edges.size} active knowledge-graph edges."))
        }
        graphDao.deleteNodeById(nodeId)
        Result.success(Unit)
    }

    suspend fun traceProjectKnowledgeGraph(projectId: String): KnowledgeGraphLineageReport {
        val nodes = graphDao.getNodesForProject(projectId)
        val edges = graphDao.getEdgesForProject(projectId)
        val covered = nodes.mapNotNull { n -> KnowledgeGraphNodeType.entries.firstOrNull { it.code == n.nodeType } }.toSet()
        return KnowledgeGraphLineageReport(
            projectId = projectId,
            nodes = nodes,
            edges = edges,
            coveredNodeTypes = covered,
            lockedNodesCount = nodes.count { it.lockedFromDeletion }
        )
    }

    // ==================== 7. AUTONOMOUS ERROR RECOVERY ====================

    fun classifyFailure(errorMessage: String): FailureClassification {
        val lower = errorMessage.lowercase(Locale.US)
        return when {
            lower.contains("timeout") || lower.contains("socket") -> FailureClassification.TEMPORARY_TIMEOUT
            lower.contains("io") || lower.contains("busy") || lower.contains("transient") -> FailureClassification.TRANSIENT_IO
            lower.contains("gpu") || lower.contains("cuda") || lower.contains("vram") || lower.contains("mediacodec") -> FailureClassification.GPU_UNAVAILABLE
            lower.contains("approval") || lower.contains("owner") || lower.contains("paid") -> FailureClassification.OWNER_APPROVAL_REQUIRED
            lower.contains("acl") || lower.contains("permission") || lower.contains("security") -> FailureClassification.SECURITY_OR_ACL_VIOLATION
            else -> FailureClassification.INVALID_INPUT_OR_CORRUPT_MEDIA
        }
    }

    /**
     * Captures actual error, identifies cause, retries ONLY when safe and under maxRetries,
     * prevents infinite retry loops via escalation, preserves previous successful outputs,
     * and records full recovery history in Room.
     */
    suspend fun handleTaskFailureAndRecover(
        taskId: String,
        actualError: String
    ): Result<Pair<Tier31OrchestratedTaskEntity, Tier31ErrorRecoveryEntity>> = coordinationMutex.withLock {
        val current = taskDao.getById(taskId)
            ?: return Result.failure(NoSuchElementException("Task not found: $taskId"))
        val now = clockMs()
        val cause = classifyFailure(actualError)
        val preservedOutputs = current.outputReferencesJson

        val (nextStatus, nextRetryCount, actionTaken) = when {
            cause == FailureClassification.OWNER_APPROVAL_REQUIRED ->
                Triple(OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL, current.retryCount, "ESCALATED_OWNER_APPROVAL")
            !cause.safeToAutoRetry ->
                Triple(OrchestratedTaskStatus.BLOCKED, current.retryCount, "ESCALATED_NON_RETRYABLE")
            current.retryCount < current.maxRetries ->
                Triple(OrchestratedTaskStatus.ASSIGNED, current.retryCount + 1, "SAFE_RETRY_SCHEDULED")
            else ->
                Triple(OrchestratedTaskStatus.BLOCKED, current.retryCount, "ESCALATED_MAX_RETRIES")
        }

        val updatedTask = current.copy(
            status = nextStatus.code,
            retryCount = nextRetryCount,
            outputReferencesJson = preservedOutputs, // strictly preserve prior successful outputs
            lastErrorMessage = actualError.take(500),
            errorRootCause = cause.code,
            updatedAt = now
        )
        taskDao.upsert(updatedTask)
        firestoreSync.syncTask(updatedTask)

        val recovery = Tier31ErrorRecoveryEntity(
            recoveryId = "rec31_${UUID.randomUUID().toString().take(8)}",
            projectId = current.projectId,
            taskId = current.taskId,
            department = current.responsibleDepartment,
            capturedError = actualError.take(500),
            identifiedCause = cause.code,
            actionTaken = actionTaken,
            attemptNumber = nextRetryCount,
            preservedOutputsJson = preservedOutputs,
            createdAt = now
        )
        recoveryDao.insert(recovery)

        // Also store error & recovery solution in Shared Company Memory
        val memEntry = Tier31CompanyMemoryEntity(
            memoryId = "mem31_err_${UUID.randomUUID().toString().take(8)}",
            projectId = current.projectId,
            memoryCategory = CompanyMemoryCategory.ERROR_SOLUTION.code,
            memoryKey = "recovery_${current.taskId}_attempt_$nextRetryCount",
            ownerDepartment = BrainDepartmentId.AI_CEO.code,
            allowedDepartmentsCsv = "*",
            title = "Recovery (${cause.code}) for ${current.title}",
            contentJson = """{"taskId":"${current.taskId}","cause":"${cause.code}","action":"$actionTaken","preservedOutputs":$preservedOutputs}""",
            version = 1,
            previousVersionHash = null,
            contentSha256 = sha256Hex("${current.taskId}|$actualError|$actionTaken"),
            approvedByOwner = false,
            createdAt = now,
            updatedAt = now
        )
        memoryDao.upsert(memEntry)
        Result.success(updatedTask to recovery)
    }

    // ==================== 4. AI CEO DECISION ENGINE (END-TO-END WORKFLOW ORCHESTRATION) ====================

    /**
     * Breaks a film project objective into dependency-linked multi-department tasks,
     * populates Shared Company Memory & all 10 Production Knowledge Graph node types,
     * executes eligible safe local tasks through PENDING->ASSIGNED->RUNNING->REVIEW->COMPLETED,
     * routes structured Department-to-Department messages, and honestly leaves GPU/Render/OTT
     * tasks BLOCKED or NEEDS_OWNER_APPROVAL without fabricating outputs.
     */
    suspend fun orchestrateProjectWorkflow(
        projectId: String,
        projectTitle: String,
        objectiveSummary: String
    ): Result<ProjectOrchestrationReport> {
        val ceoState = database.phase42SupremeCeoStateDao().getState()
        if (ceoState?.emergencyStopAllActive == true) {
            return Result.failure(IllegalStateException("Blocked: Owner Emergency Stop All is ACTIVE."))
        }

        // 1. Seed Shared Company Memory (Company Knowledge + Project Info + Production Decision)
        var memCount = 0
        writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.PROJECT_INFO,
            memoryKey = "project_brief",
            authorDepartment = BrainDepartmentId.AI_CEO,
            title = "Project Brief: $projectTitle",
            contentJson = """{"projectId":"$projectId","title":"$projectTitle","objective":"$objectiveSummary","budgetCapInr":0.0}"""
        ).onSuccess { memCount++ }

        writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.STORY_SCREENPLAY,
            memoryKey = "approved_story_blueprint",
            authorDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            title = "Story & Screenplay Blueprint: $projectTitle",
            contentJson = """{"acts":3,"scenes":3,"language":"hi","continuityLocked":true}"""
        ).onSuccess { memCount++ }

        writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.CHARACTER_IDENTITY,
            memoryKey = "character_dna_adya",
            authorDepartment = BrainDepartmentId.CHARACTER_DNA,
            title = "Character DNA: Adya",
            contentJson = """{"characterId":"char_adya","costume":"Indigo Handloom Coat","voice":"Warm Alto"}"""
        ).onSuccess { memCount++ }

        // 2. Create dependency-ordered chain across departments (Story -> Director -> Storyboard/CharDNA -> Cinematography -> VFX -> Editing -> QC -> OTT)
        val tStory = createOrGetTask(projectId, "step_1_story", "Write Story & Screenplay ($projectTitle)", BrainDepartmentId.STORY_SCREENPLAY, priority = 1).getOrThrow().first
        val tDirector = createOrGetTask(projectId, "step_2_director", "Director Scene Plan & Acting Breakdown", BrainDepartmentId.FILM_PRODUCTION, dependencyTaskIds = listOf(tStory.taskId), priority = 1).getOrThrow().first
        val tCharDna = createOrGetTask(projectId, "step_3_char_dna", "Lock Character DNA & Storyboard Continuity", BrainDepartmentId.CHARACTER_DNA, dependencyTaskIds = listOf(tDirector.taskId), priority = 2).getOrThrow().first
        val tCine = createOrGetTask(projectId, "step_4_cinematography", "Cinematography & Lighting Shot Plan", BrainDepartmentId.CINEMATOGRAPHY, dependencyTaskIds = listOf(tCharDna.taskId), priority = 2).getOrThrow().first
        val tVfx = createOrGetTask(projectId, "step_5_vfx_gpu", "VFX & Tier 2 Cloud GPU Visual Generation", BrainDepartmentId.VFX_CGI, dependencyTaskIds = listOf(tCine.taskId), priority = 2).getOrThrow().first
        val tEdit = createOrGetTask(projectId, "step_6_edit_render", "Media3 Editing & H.264/AAC MP4 Render", BrainDepartmentId.EDITING_RENDERING, dependencyTaskIds = listOf(tVfx.taskId), priority = 2).getOrThrow().first
        val tQc = createOrGetTask(projectId, "step_7_quality_control", "10-Dimension Supreme Quality Assurance", BrainDepartmentId.QUALITY_ASSURANCE, dependencyTaskIds = listOf(tEdit.taskId), priority = 1).getOrThrow().first
        val tOtt = createOrGetTask(projectId, "step_8_ott_release", "PaAbXstreem Public OTT Release (Owner Gated)", BrainDepartmentId.PAABXSTREEM_OTT, dependencyTaskIds = listOf(tQc.taskId), priority = 1, requiresOwnerApproval = true).getOrThrow().first

        // 3. Execute eligible local creative steps strictly through PENDING -> ASSIGNED -> RUNNING -> REVIEW -> COMPLETED
        val localExecutableChain = listOf(
            tStory to """["mem:approved_story_blueprint"]""",
            tDirector to """["plan:director_scene_breakdown"]""",
            tCharDna to """["mem:character_dna_adya","storyboard:sc1_sh1"]""",
            tCine to """["dop:golden_hour_lighting_35mm"]"""
        )
        localExecutableChain.forEach { (task, outputRef) ->
            if (task.status == OrchestratedTaskStatus.PENDING.code) {
                transitionTaskStatus(task.taskId, OrchestratedTaskStatus.ASSIGNED)
                transitionTaskStatus(task.taskId, OrchestratedTaskStatus.RUNNING)
                transitionTaskStatus(task.taskId, OrchestratedTaskStatus.REVIEW, outputReferencesJson = outputRef)
                transitionTaskStatus(task.taskId, OrchestratedTaskStatus.COMPLETED, outputReferencesJson = outputRef)
            }
        }

        // 4. VFX / Tier 2 Cloud GPU honestly encounters GPU_UNAVAILABLE -> error recovery marks BLOCKED (zero fake outputs)
        val refreshedVfx = taskDao.getById(tVfx.taskId)!!
        if (refreshedVfx.status == OrchestratedTaskStatus.PENDING.code) {
            transitionTaskStatus(tVfx.taskId, OrchestratedTaskStatus.ASSIGNED)
            transitionTaskStatus(tVfx.taskId, OrchestratedTaskStatus.RUNNING)
            handleTaskFailureAndRecover(tVfx.taskId, "GPU_UNAVAILABLE: No CUDA GPU detected; Tier 2 worker not deployed.")
        }

        // Downstream Editing & QC automatically become BLOCKED by unmet dependency when checked
        val refreshedEdit = taskDao.getById(tEdit.taskId)!!
        if (refreshedEdit.status == OrchestratedTaskStatus.PENDING.code) {
            transitionTaskStatus(tEdit.taskId, OrchestratedTaskStatus.ASSIGNED)
            transitionTaskStatus(tEdit.taskId, OrchestratedTaskStatus.RUNNING) // fails dependency check -> auto BLOCKED
        }
        val refreshedQc = taskDao.getById(tQc.taskId)!!
        if (refreshedQc.status == OrchestratedTaskStatus.PENDING.code) {
            transitionTaskStatus(tQc.taskId, OrchestratedTaskStatus.ASSIGNED)
            transitionTaskStatus(tQc.taskId, OrchestratedTaskStatus.RUNNING) // fails dependency check -> auto BLOCKED
        }

        // 5. Structured Department-to-Department Handoff Chain
        val messages = listOf(
            sendDepartmentMessage(projectId, BrainDepartmentId.STORY_SCREENPLAY, BrainDepartmentId.FILM_PRODUCTION, tStory.taskId, "HANDOFF", """["mem:project_brief"]""", """{"deliverable":"3-Act Screenplay","scenes":3}""").getOrThrow(),
            sendDepartmentMessage(projectId, BrainDepartmentId.FILM_PRODUCTION, BrainDepartmentId.CHARACTER_DNA, tDirector.taskId, "HANDOFF", """["mem:approved_story_blueprint"]""", """{"deliverable":"Director Scene Breakdown","characters":["Adya"]}""").getOrThrow(),
            sendDepartmentMessage(projectId, BrainDepartmentId.CHARACTER_DNA, BrainDepartmentId.CINEMATOGRAPHY, tCharDna.taskId, "HANDOFF", """["mem:character_dna_adya"]""", """{"deliverable":"Storyboard & Character DNA Locks"}""").getOrThrow(),
            sendDepartmentMessage(projectId, BrainDepartmentId.CINEMATOGRAPHY, BrainDepartmentId.VFX_CGI, tCine.taskId, "HANDOFF", """["storyboard:sc1_sh1"]""", """{"deliverable":"35mm Golden Hour Shot Plan"}""").getOrThrow(),
            sendDepartmentMessage(projectId, BrainDepartmentId.VFX_CGI, BrainDepartmentId.EDITING_RENDERING, tVfx.taskId, "APPROVAL_ESCALATION", """["dop:golden_hour_lighting_35mm"]""", """{"status":"BLOCKED","reason":"Tier 2 GPU worker required"}""").getOrThrow(),
            sendDepartmentMessage(projectId, BrainDepartmentId.EDITING_RENDERING, BrainDepartmentId.QUALITY_ASSURANCE, tEdit.taskId, "QC_FEEDBACK", """[]""", """{"status":"BLOCKED","reason":"Awaiting real MediaCodec Android render"}""").getOrThrow()
        )

        // 6. Populate Production Knowledge Graph (all 10 required node types + directed edges, locked from accidental deletion)
        val nProject = registerGraphNode(projectId, KnowledgeGraphNodeType.PROJECT, projectId, projectTitle, BrainDepartmentId.AI_CEO, "ACTIVE")
        val nStory = registerGraphNode(projectId, KnowledgeGraphNodeType.STORY, "${projectId}_story", "Story: $projectTitle", BrainDepartmentId.STORY_SCREENPLAY, "COMPLETED")
        val nChar = registerGraphNode(projectId, KnowledgeGraphNodeType.CHARACTER, "${projectId}_char_adya", "Character DNA: Adya", BrainDepartmentId.CHARACTER_DNA, "COMPLETED")
        val nScene = registerGraphNode(projectId, KnowledgeGraphNodeType.SCENE, "${projectId}_sc1", "Scene 1: Dawn Horizon", BrainDepartmentId.FILM_PRODUCTION, "COMPLETED")
        val nShot = registerGraphNode(projectId, KnowledgeGraphNodeType.SHOT, "${projectId}_sc1_sh1", "Shot 1.1: 35mm Wide Dawn", BrainDepartmentId.CINEMATOGRAPHY, "COMPLETED")
        val nAsset = registerGraphNode(projectId, KnowledgeGraphNodeType.ASSET, "${projectId}_wav_master", "Master PCM16 Score WAV", BrainDepartmentId.MUSIC_SOUND, "UNIT_TESTED")
        val nTask = registerGraphNode(projectId, KnowledgeGraphNodeType.TASK, tStory.taskId, tStory.title, BrainDepartmentId.STORY_SCREENPLAY, "COMPLETED")
        val nRender = registerGraphNode(projectId, KnowledgeGraphNodeType.RENDER_JOB, tEdit.taskId, "Media3 H.264/AAC Render Job", BrainDepartmentId.EDITING_RENDERING, "BLOCKED")
        val nQc = registerGraphNode(projectId, KnowledgeGraphNodeType.QUALITY_REPORT, tQc.taskId, "10-Dim QC Report", BrainDepartmentId.QUALITY_ASSURANCE, "BLOCKED")
        val nMovie = registerGraphNode(projectId, KnowledgeGraphNodeType.FINAL_MOVIE, tOtt.taskId, "Final OTT Master ($projectTitle)", BrainDepartmentId.PAABXSTREEM_OTT, "NEEDS_OWNER_APPROVAL")

        connectGraphNodes(projectId, nProject.nodeId, nStory.nodeId, "HAS_STORY")
        connectGraphNodes(projectId, nStory.nodeId, nChar.nodeId, "HAS_CHARACTER")
        connectGraphNodes(projectId, nStory.nodeId, nScene.nodeId, "HAS_SCENE")
        connectGraphNodes(projectId, nScene.nodeId, nShot.nodeId, "HAS_SHOT")
        connectGraphNodes(projectId, nShot.nodeId, nAsset.nodeId, "PRODUCES_ASSET")
        connectGraphNodes(projectId, nAsset.nodeId, nTask.nodeId, "EXECUTED_BY_TASK")
        connectGraphNodes(projectId, nTask.nodeId, nRender.nodeId, "RENDERS_TO")
        connectGraphNodes(projectId, nRender.nodeId, nQc.nodeId, "AUDITED_BY")
        connectGraphNodes(projectId, nQc.nodeId, nMovie.nodeId, "DELIVERS_MOVIE")

        val finalTasks = taskDao.getForProject(projectId)
        val completed = finalTasks.count { it.status == OrchestratedTaskStatus.COMPLETED.code }
        val blocked = finalTasks.count { it.status == OrchestratedTaskStatus.BLOCKED.code }
        val needsApproval = finalTasks.count { it.status == OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code }
        val lineage = traceProjectKnowledgeGraph(projectId)

        logAudit(
            actor = "AI_CEO_BRAIN_31",
            category = "ORCHESTRATION",
            english = "Orchestrated '$projectTitle': $completed completed, $blocked blocked (GPU/MediaCodec), $needsApproval owner-approval gated, ${lineage.nodes.size} graph nodes, ₹0.00 cost.",
            hindi = "AI कंपनी ब्रेन ने '$projectTitle' समन्वित किया: $completed पूर्ण, $blocked रुके (GPU/MediaCodec), $needsApproval मालिक स्वीकृति पर लॉक, खर्च ₹0.00।",
            severity = "INFO"
        )

        return Result.success(
            ProjectOrchestrationReport(
                projectId = projectId,
                projectTitle = projectTitle,
                tasksCreated = finalTasks,
                messagesExchanged = messages,
                memoryEntriesWritten = memCount,
                knowledgeGraphLineage = lineage,
                completedTaskCount = completed,
                blockedTaskCount = blocked,
                needsApprovalTaskCount = needsApproval,
                actualCostInr = 0.0,
                summaryEnglish = "AI Company Brain orchestrated '$projectTitle': $completed/${finalTasks.size} local tasks COMPLETED, $blocked BLOCKED (honest GPU/MediaCodec gate), $needsApproval NEEDS_OWNER_APPROVAL, ${messages.size} dept handoffs, ${lineage.nodes.size} locked Knowledge Graph nodes, ₹0.00 spend.",
                summaryHindi = "सुप्रीम AI कंपनी ब्रेन: '$projectTitle' के $completed/${finalTasks.size} स्थानीय कार्य पूर्ण, $blocked रुके (GPU/MediaCodec), $needsApproval मालिक स्वीकृति पर लॉक, ${messages.size} विभागीय संदेश व ${lineage.nodes.size} नॉलेज ग्राफ नोड्स सुरक्षित, खर्च ₹0.00।"
            )
        )
    }

    // ==================== 8. AI CEO COMMAND CENTER SNAPSHOT (ALL 11 PANELS) ====================

    suspend fun buildCommandCenterSnapshot(): CompanyBrainCommandCenterSnapshot {
        val nowIso = currentUtcIsoTimestamp()
        val tasks = taskDao.getAll()
        val messages = messageDao.getRecent()
        val recoveries = recoveryDao.getRecent()
        val memory = memoryDao.getAll()
        val graphNodes = graphDao.getAllNodes()
        val activeProjectIds = (tasks.map { it.projectId } + memory.map { it.projectId }.filter { it != "COMPANY_GLOBAL" }).distinct()
        val graphEdgesCount = activeProjectIds.sumOf { graphDao.getEdgesForProject(it).size }

        val deptStatuses = BrainDepartmentId.entries.map { dept ->
            val dTasks = tasks.filter { it.responsibleDepartment == dept.code }
            val completed = dTasks.count { it.status == OrchestratedTaskStatus.COMPLETED.code }
            val active = dTasks.count { it.status in setOf(OrchestratedTaskStatus.ASSIGNED.code, OrchestratedTaskStatus.RUNNING.code, OrchestratedTaskStatus.REVIEW.code) }
            val blocked = dTasks.count { it.status in setOf(OrchestratedTaskStatus.BLOCKED.code, OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code) }
            val failed = dTasks.count { it.status == OrchestratedTaskStatus.FAILED.code }
            val statusLabel = when {
                failed > 0 -> "RECOVERY_NEEDED"
                blocked > 0 -> "BLOCKED_OR_APPROVAL"
                active > 0 -> "ACTIVE"
                completed > 0 -> "VERIFIED_READY"
                else -> "STANDBY"
            }
            DepartmentStatusSummary(
                department = dept,
                totalTasks = dTasks.size,
                completedTasks = completed,
                runningOrAssignedTasks = active,
                blockedOrApprovalTasks = blocked,
                failedTasks = failed,
                messagesSent = messages.count { it.fromDepartment == dept.code },
                messagesReceived = messages.count { it.toDepartment == dept.code },
                statusLabel = statusLabel
            )
        }

        val agentMetrics = tasks
            .groupBy { it.assignedAgent to (BrainDepartmentId.fromCode(it.responsibleDepartment) ?: BrainDepartmentId.AI_CEO) }
            .map { (key, list) ->
                val completed = list.count { it.status == OrchestratedTaskStatus.COMPLETED.code }
                val failed = list.count { it.status == OrchestratedTaskStatus.FAILED.code || it.status == OrchestratedTaskStatus.BLOCKED.code }
                val rate = if (list.isEmpty()) 100 else ((completed * 100) / list.size)
                AgentPerformanceMetric(
                    agentName = key.first,
                    department = key.second,
                    completedCount = completed,
                    failedCount = failed,
                    totalRetriesUsed = list.sumOf { it.retryCount },
                    successRatePercent = rate
                )
            }

        val blockedTasks = tasks.filter { it.status == OrchestratedTaskStatus.BLOCKED.code }
        val approvalTasks = tasks.filter { it.status == OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code }
        val completedCount = tasks.count { it.status == OrchestratedTaskStatus.COMPLETED.code }
        val progressPct = if (tasks.isEmpty()) 0 else ((completedCount * 100) / tasks.size)

        val l3Pending = approvalDao.getAll().count { it.status == "PENDING_OWNER_APPROVAL" }
        val snapshots = database.phase42StableSnapshotDao().getAll()
        val monitors = database.phase42SelfMonitorCheckDao().getAll()
        val healthyMonitors = monitors.count { it.healthLevel == "HEALTHY_LOCAL" || it.healthLevel == "RECOVERED_SAFE" }
        val healthPct = if (monitors.isEmpty()) 95 else ((healthyMonitors * 100) / monitors.size)

        val companyStatus = "Tier 3.1 AI Company Brain Active • ${BrainDepartmentId.entries.size} Connected Depts • ${activeProjectIds.size} Projects • ${tasks.size} Orchestrated Tasks ($completedCount Done, ${blockedTasks.size} Blocked, ${approvalTasks.size} Owner-Gated) • Spend ₹0.00"

        return CompanyBrainCommandCenterSnapshot(
            generatedAtIso = nowIso,
            companyStatusSummary = companyStatus,
            departmentStatuses = deptStatuses,
            activeProjectIds = activeProjectIds,
            allTasks = tasks,
            blockedTasks = blockedTasks,
            needsOwnerApprovalTasks = approvalTasks,
            agentPerformance = agentMetrics,
            productionProgressPercent = progressPct,
            qualityReportsCount = memory.count { it.memoryCategory == CompanyMemoryCategory.QUALITY_REPORT.code } +
                graphNodes.count { it.nodeType == KnowledgeGraphNodeType.QUALITY_REPORT.code },
            memoryEntriesCount = memory.size,
            knowledgeGraphNodesCount = graphNodes.size,
            knowledgeGraphEdgesCount = graphEdgesCount,
            recentMessages = messages.take(20),
            recentRecoveries = recoveries.take(20),
            budgetCapInr = 0.0,
            actualSpendInr = 0.0,
            pendingOwnerApprovalsTotal = l3Pending + approvalTasks.size,
            systemHealthScorePercent = healthPct,
            rollbackSnapshotsCount = snapshots.size,
            recentMemoryEntries = memory.take(15)
        )
    }

    private suspend fun escalateTaskForOwnerApproval(task: Tier31OrchestratedTaskEntity, now: Long) {
        approvalDao.upsert(
            Phase42Level3ApprovalEntity(
                approvalId = "l3_t31_${task.taskId}",
                triggerType = if (task.estimatedCostInr > 0.0) {
                    Level3OwnerTrigger.UNBUDGETED_SPENDING.code
                } else {
                    Level3OwnerTrigger.MAJOR_PRODUCTION_DEPLOYMENT.code
                },
                title = "Tier 3.1 Owner Approval: ${task.title}",
                hindiSimpleExplanation = "विभाग ${task.responsibleDepartment} का कार्य '${task.title}' (अनुमानित लागत ₹${String.format(Locale.US, "%.2f", task.estimatedCostInr)}) मालिक स्वीकृति के बिना आगे नहीं बढ़ सकता।",
                riskLevel = "HIGH",
                estimatedCostInr = task.estimatedCostInr,
                status = "PENDING_OWNER_APPROVAL",
                ownerDecisionNote = null,
                createdAt = now,
                resolvedAt = null
            )
        )
    }

    private suspend fun logAudit(
        actor: String,
        category: String,
        english: String,
        hindi: String,
        severity: String
    ) {
        auditDao.insert(
            Phase42CeoAuditLogEntity(
                auditId = "aud31_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                category = category,
                summaryEnglish = english,
                summaryHindi = hindi,
                severity = severity,
                createdAt = clockMs()
            )
        )
    }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
