package com.example.tier3.brain

import com.example.data.local.Tier31CompanyMemoryEntity
import com.example.data.local.Tier31DepartmentMessageEntity
import com.example.data.local.Tier31ErrorRecoveryEntity
import com.example.data.local.Tier31KnowledgeGraphEdgeEntity
import com.example.data.local.Tier31KnowledgeGraphNodeEntity
import com.example.data.local.Tier31OrchestratedTaskEntity

/**
 * TIER 3.1 SECTION 1 — ALL 14 CENTRAL AI COMPANY BRAIN DEPARTMENTS
 * Enforces least-privilege department permissions: no department may self-approve paid spend
 * or public external releases (strictly reserved for Owner Bikash Kumar Naik).
 */
enum class BrainDepartmentId(
    val code: String,
    val displayName: String,
    val defaultAgentName: String,
    val writableCategories: Set<CompanyMemoryCategory>
) {
    AI_CEO(
        "AI_CEO",
        "AI CEO",
        "Supreme AI CEO Decision Agent",
        CompanyMemoryCategory.entries.toSet()
    ),
    FILM_PRODUCTION(
        "FILM_PRODUCTION",
        "Film Production",
        "Autonomous Production Director Agent",
        setOf(CompanyMemoryCategory.PROJECT_INFO, CompanyMemoryCategory.PRODUCTION_DECISION, CompanyMemoryCategory.DEPARTMENT_INSTRUCTION, CompanyMemoryCategory.TASK_HISTORY)
    ),
    STORY_SCREENPLAY(
        "STORY_SCREENPLAY",
        "Story and Screenplay",
        "Story & Screenplay Architect Agent",
        setOf(CompanyMemoryCategory.STORY_SCREENPLAY, CompanyMemoryCategory.SCENE_CONTINUITY)
    ),
    CHARACTER_DNA(
        "CHARACTER_DNA",
        "Character DNA",
        "Character Identity & Continuity Agent",
        setOf(CompanyMemoryCategory.CHARACTER_IDENTITY, CompanyMemoryCategory.SCENE_CONTINUITY)
    ),
    ACTING_DIALOGUE(
        "ACTING_DIALOGUE",
        "Acting and Dialogue",
        "Acting & Multilingual Dialogue Agent",
        setOf(CompanyMemoryCategory.STORY_SCREENPLAY, CompanyMemoryCategory.CHARACTER_IDENTITY)
    ),
    CINEMATOGRAPHY(
        "CINEMATOGRAPHY",
        "Cinematography",
        "DOP & Camera Lighting Agent",
        setOf(CompanyMemoryCategory.SCENE_CONTINUITY, CompanyMemoryCategory.PRODUCTION_DECISION)
    ),
    VFX_CGI(
        "VFX_CGI",
        "VFX and CGI",
        "VFX & Compositing Supervisor Agent",
        setOf(CompanyMemoryCategory.SCENE_CONTINUITY, CompanyMemoryCategory.PRODUCTION_DECISION)
    ),
    MUSIC_SOUND(
        "MUSIC_SOUND",
        "Music and Sound",
        "Score, Foley & Voice Mix Agent",
        setOf(CompanyMemoryCategory.PRODUCTION_DECISION, CompanyMemoryCategory.TASK_HISTORY)
    ),
    EDITING_RENDERING(
        "EDITING_RENDERING",
        "Editing and Rendering",
        "Media3 Editor & Mastering Agent",
        setOf(CompanyMemoryCategory.PRODUCTION_DECISION, CompanyMemoryCategory.TASK_HISTORY)
    ),
    QUALITY_ASSURANCE(
        "QUALITY_ASSURANCE",
        "Quality Assurance",
        "Supreme Cinema QC & Verification Agent",
        setOf(CompanyMemoryCategory.QUALITY_REPORT, CompanyMemoryCategory.ERROR_SOLUTION)
    ),
    PAABXSTREEM_OTT(
        "PAABXSTREEM_OTT",
        "PaAbXstreem OTT",
        "PaAbXstreem Catalog & Rights Agent",
        setOf(CompanyMemoryCategory.PROJECT_INFO, CompanyMemoryCategory.PRODUCTION_DECISION)
    ),
    GLOBAL_DISTRIBUTION(
        "GLOBAL_DISTRIBUTION",
        "Global Distribution",
        "Global Territory & Compliance Agent",
        setOf(CompanyMemoryCategory.COMPANY_KNOWLEDGE, CompanyMemoryCategory.PRODUCTION_DECISION)
    ),
    TECHNOLOGY_RESEARCH(
        "TECHNOLOGY_RESEARCH",
        "Technology Research",
        "Zero-Cost Open AI Research Agent",
        setOf(CompanyMemoryCategory.COMPANY_KNOWLEDGE, CompanyMemoryCategory.ERROR_SOLUTION)
    ),
    FINANCE_RESOURCE(
        "FINANCE_RESOURCE",
        "Finance and Resource Management",
        "₹0.00 Budget & Resource Controller Agent",
        setOf(CompanyMemoryCategory.COMPANY_KNOWLEDGE, CompanyMemoryCategory.PRODUCTION_DECISION, CompanyMemoryCategory.OWNER_APPROVAL)
    );

    companion object {
        fun fromCode(code: String): BrainDepartmentId? = entries.firstOrNull { it.code == code }
    }
}

/**
 * TIER 3.1 SECTION 2 — ALL 11 SHARED COMPANY MEMORY CATEGORIES.
 */
enum class CompanyMemoryCategory(val code: String, val label: String) {
    COMPANY_KNOWLEDGE("COMPANY_KNOWLEDGE", "Company Knowledge"),
    PROJECT_INFO("PROJECT_INFO", "Project Information"),
    STORY_SCREENPLAY("STORY_SCREENPLAY", "Story & Screenplay"),
    CHARACTER_IDENTITY("CHARACTER_IDENTITY", "Character Identities"),
    SCENE_CONTINUITY("SCENE_CONTINUITY", "Scene Continuity"),
    PRODUCTION_DECISION("PRODUCTION_DECISION", "Production Decisions"),
    DEPARTMENT_INSTRUCTION("DEPARTMENT_INSTRUCTION", "Department Instructions"),
    TASK_HISTORY("TASK_HISTORY", "Task History"),
    QUALITY_REPORT("QUALITY_REPORT", "Quality Reports"),
    OWNER_APPROVAL("OWNER_APPROVAL", "Owner Approvals"),
    ERROR_SOLUTION("ERROR_SOLUTION", "Errors & Solutions")
}

/**
 * TIER 3.1 SECTION 3 — STRICT AUTONOMOUS TASK STATE MACHINE.
 * Supports: PENDING -> ASSIGNED -> RUNNING -> REVIEW -> COMPLETED
 * plus FAILED, BLOCKED, CANCELLED, and NEEDS_OWNER_APPROVAL.
 */
enum class OrchestratedTaskStatus(val code: String) {
    PENDING("PENDING"),
    ASSIGNED("ASSIGNED"),
    RUNNING("RUNNING"),
    REVIEW("REVIEW"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    BLOCKED("BLOCKED"),
    CANCELLED("CANCELLED"),
    NEEDS_OWNER_APPROVAL("NEEDS_OWNER_APPROVAL");

    fun canTransitionTo(next: OrchestratedTaskStatus): Boolean = when (this) {
        PENDING -> next in setOf(ASSIGNED, BLOCKED, NEEDS_OWNER_APPROVAL, CANCELLED)
        ASSIGNED -> next in setOf(RUNNING, BLOCKED, NEEDS_OWNER_APPROVAL, CANCELLED)
        RUNNING -> next in setOf(REVIEW, FAILED, BLOCKED, NEEDS_OWNER_APPROVAL, CANCELLED)
        REVIEW -> next in setOf(COMPLETED, FAILED, ASSIGNED, NEEDS_OWNER_APPROVAL, CANCELLED)
        FAILED -> next in setOf(ASSIGNED, BLOCKED, NEEDS_OWNER_APPROVAL, CANCELLED)
        BLOCKED -> next in setOf(PENDING, ASSIGNED, NEEDS_OWNER_APPROVAL, CANCELLED)
        NEEDS_OWNER_APPROVAL -> next in setOf(ASSIGNED, CANCELLED, BLOCKED)
        COMPLETED -> false
        CANCELLED -> false
    }

    companion object {
        fun fromCode(code: String): OrchestratedTaskStatus =
            entries.firstOrNull { it.code == code } ?: PENDING
    }
}

/**
 * TIER 3.1 SECTION 6 — ALL 10 PRODUCTION KNOWLEDGE GRAPH NODE TYPES.
 */
enum class KnowledgeGraphNodeType(val code: String, val stageOrder: Int) {
    PROJECT("PROJECT", 1),
    STORY("STORY", 2),
    CHARACTER("CHARACTER", 3),
    SCENE("SCENE", 4),
    SHOT("SHOT", 5),
    ASSET("ASSET", 6),
    TASK("TASK", 7),
    RENDER_JOB("RENDER_JOB", 8),
    QUALITY_REPORT("QUALITY_REPORT", 9),
    FINAL_MOVIE("FINAL_MOVIE", 10)
}

enum class FailureClassification(val code: String, val safeToAutoRetry: Boolean) {
    TRANSIENT_IO("TRANSIENT_IO", true),
    TEMPORARY_TIMEOUT("TEMPORARY_TIMEOUT", true),
    GPU_UNAVAILABLE("GPU_UNAVAILABLE", false),
    OWNER_APPROVAL_REQUIRED("OWNER_APPROVAL_REQUIRED", false),
    SECURITY_OR_ACL_VIOLATION("SECURITY_OR_ACL_VIOLATION", false),
    INVALID_INPUT_OR_CORRUPT_MEDIA("INVALID_INPUT_OR_CORRUPT_MEDIA", false)
}

data class DepartmentStatusSummary(
    val department: BrainDepartmentId,
    val totalTasks: Int,
    val completedTasks: Int,
    val runningOrAssignedTasks: Int,
    val blockedOrApprovalTasks: Int,
    val failedTasks: Int,
    val messagesSent: Int,
    val messagesReceived: Int,
    val statusLabel: String
)

data class AgentPerformanceMetric(
    val agentName: String,
    val department: BrainDepartmentId,
    val completedCount: Int,
    val failedCount: Int,
    val totalRetriesUsed: Int,
    val successRatePercent: Int
)

data class KnowledgeGraphLineageReport(
    val projectId: String,
    val nodes: List<Tier31KnowledgeGraphNodeEntity>,
    val edges: List<Tier31KnowledgeGraphEdgeEntity>,
    val coveredNodeTypes: Set<KnowledgeGraphNodeType>,
    val lockedNodesCount: Int
)

data class ProjectOrchestrationReport(
    val projectId: String,
    val projectTitle: String,
    val tasksCreated: List<Tier31OrchestratedTaskEntity>,
    val messagesExchanged: List<Tier31DepartmentMessageEntity>,
    val memoryEntriesWritten: Int,
    val knowledgeGraphLineage: KnowledgeGraphLineageReport,
    val completedTaskCount: Int,
    val blockedTaskCount: Int,
    val needsApprovalTaskCount: Int,
    val actualCostInr: Double,
    val summaryEnglish: String,
    val summaryHindi: String
)

/**
 * TIER 3.1 SECTION 8 — UNIFIED AI CEO COMMAND CENTER SNAPSHOT (All 11 Required Panels).
 */
data class CompanyBrainCommandCenterSnapshot(
    val generatedAtIso: String,
    val companyStatusSummary: String,
    val departmentStatuses: List<DepartmentStatusSummary>,
    val activeProjectIds: List<String>,
    val allTasks: List<Tier31OrchestratedTaskEntity>,
    val blockedTasks: List<Tier31OrchestratedTaskEntity>,
    val needsOwnerApprovalTasks: List<Tier31OrchestratedTaskEntity>,
    val agentPerformance: List<AgentPerformanceMetric>,
    val productionProgressPercent: Int,
    val qualityReportsCount: Int,
    val memoryEntriesCount: Int,
    val knowledgeGraphNodesCount: Int,
    val knowledgeGraphEdgesCount: Int,
    val recentMessages: List<Tier31DepartmentMessageEntity>,
    val recentRecoveries: List<Tier31ErrorRecoveryEntity>,
    val budgetCapInr: Double,
    val actualSpendInr: Double,
    val pendingOwnerApprovalsTotal: Int,
    val systemHealthScorePercent: Int,
    val rollbackSnapshotsCount: Int,
    val recentMemoryEntries: List<Tier31CompanyMemoryEntity>
)
