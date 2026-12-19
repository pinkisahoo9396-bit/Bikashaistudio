package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * TIER 3.1 — SHARED COMPANY MEMORY (Room SQLite + Firestore-aligned).
 * Stores versioned, ACL-protected knowledge across all 11 company memory domains.
 */
@Entity(
    tableName = "tier31_company_memory",
    indices = [
        Index(value = ["projectId", "memoryCategory", "memoryKey"], unique = true),
        Index(value = ["projectId"])
    ]
)
data class Tier31CompanyMemoryEntity(
    @PrimaryKey val memoryId: String,
    val projectId: String, // "COMPANY_GLOBAL" for company-wide knowledge or projectId
    val memoryCategory: String, // 11 CompanyMemoryCategory codes
    val memoryKey: String,
    val ownerDepartment: String,
    val allowedDepartmentsCsv: String, // "*" or comma-separated BrainDepartmentId codes
    val title: String,
    val contentJson: String,
    val version: Int = 1,
    val previousVersionHash: String? = null,
    val contentSha256: String,
    val approvedByOwner: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * TIER 3.1 — AUTONOMOUS TASK ORCHESTRATOR ENTITY.
 * Contains all 12 mandatory task fields + unique (projectId, dedupKey) duplicate prevention.
 */
@Entity(
    tableName = "tier31_orchestrated_tasks",
    indices = [
        Index(value = ["projectId", "dedupKey"], unique = true),
        Index(value = ["projectId", "status"])
    ]
)
data class Tier31OrchestratedTaskEntity(
    @PrimaryKey val taskId: String,
    val dedupKey: String,
    val projectId: String,
    val title: String,
    val responsibleDepartment: String,
    val assignedAgent: String,
    val inputReferencesJson: String,
    val dependenciesCsv: String, // comma-separated taskIds
    val priority: Int, // 1 = CRITICAL .. 5 = LOW
    val status: String, // PENDING|ASSIGNED|RUNNING|REVIEW|COMPLETED|FAILED|BLOCKED|CANCELLED|NEEDS_OWNER_APPROVAL
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val retryBackoffMs: Long = 1000L,
    val outputReferencesJson: String = "[]", // preserved on subsequent failures
    val lastErrorMessage: String? = null,
    val errorRootCause: String? = null,
    val requiresOwnerApproval: Boolean = false,
    val ownerApprovalStatus: String = "NOT_REQUIRED", // NOT_REQUIRED|PENDING|APPROVED|REJECTED
    val estimatedCostInr: Double = 0.0,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * TIER 3.1 — STRUCTURED DEPARTMENT-TO-DEPARTMENT COMMUNICATION MESSAGE.
 */
@Entity(
    tableName = "tier31_department_messages",
    indices = [Index(value = ["projectId", "createdAt"])]
)
data class Tier31DepartmentMessageEntity(
    @PrimaryKey val messageId: String,
    val projectId: String,
    val fromDepartment: String,
    val toDepartment: String,
    val taskId: String?,
    val messageType: String, // HANDOFF|REVIEW_REQUEST|APPROVAL_ESCALATION|QC_FEEDBACK|COMPLETION_REPORT
    val approvedInputRefsJson: String,
    val structuredOutputPayloadJson: String,
    val acknowledged: Boolean = false,
    val createdAt: Long
)

/**
 * TIER 3.1 — PRODUCTION KNOWLEDGE GRAPH NODE.
 * Connects Projects -> Stories -> Characters -> Scenes -> Shots -> Assets -> Tasks -> Render Jobs -> Quality Reports -> Final Movies.
 */
@Entity(
    tableName = "tier31_knowledge_graph_nodes",
    indices = [
        Index(value = ["projectId", "nodeType", "refId"], unique = true),
        Index(value = ["projectId"])
    ]
)
data class Tier31KnowledgeGraphNodeEntity(
    @PrimaryKey val nodeId: String,
    val projectId: String,
    val nodeType: String, // PROJECT|STORY|CHARACTER|SCENE|SHOT|ASSET|TASK|RENDER_JOB|QUALITY_REPORT|FINAL_MOVIE
    val refId: String,
    val label: String,
    val ownerDepartment: String,
    val status: String,
    val lockedFromDeletion: Boolean = true,
    val metadataJson: String = "{}",
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * TIER 3.1 — PRODUCTION KNOWLEDGE GRAPH DIRECTED EDGE.
 */
@Entity(
    tableName = "tier31_knowledge_graph_edges",
    indices = [
        Index(value = ["projectId", "fromNodeId", "toNodeId", "relationType"], unique = true),
        Index(value = ["toNodeId"])
    ]
)
data class Tier31KnowledgeGraphEdgeEntity(
    @PrimaryKey val edgeId: String,
    val projectId: String,
    val fromNodeId: String,
    val toNodeId: String,
    val relationType: String, // HAS_STORY|HAS_CHARACTER|HAS_SCENE|HAS_SHOT|PRODUCES_ASSET|EXECUTED_BY_TASK|RENDERS_TO|AUDITED_BY|DELIVERS_MOVIE
    val createdAt: Long
)

/**
 * TIER 3.1 — AUTONOMOUS ERROR RECOVERY HISTORY RECORD.
 */
@Entity(
    tableName = "tier31_error_recovery_history",
    indices = [Index(value = ["taskId", "createdAt"])]
)
data class Tier31ErrorRecoveryEntity(
    @PrimaryKey val recoveryId: String,
    val projectId: String,
    val taskId: String,
    val department: String,
    val capturedError: String,
    val identifiedCause: String,
    val actionTaken: String, // SAFE_RETRY_SCHEDULED|ESCALATED_MAX_RETRIES|ESCALATED_OWNER_APPROVAL|ESCALATED_NON_RETRYABLE
    val attemptNumber: Int,
    val preservedOutputsJson: String,
    val createdAt: Long
)
