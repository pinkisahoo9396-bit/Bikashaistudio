package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 32 & 33: Specialized AI Company Department (12 departments A-L).
 */
@Entity(tableName = "phase33_departments")
data class AiCompanyDepartmentEntity(
    @PrimaryKey val departmentId: String,
    val code: String, // A..L
    val departmentName: String,
    val assignedAgentName: String,
    val missionSummary: String,
    val status: String, // ACTIVE, PAUSED, DEGRADED, STOPPED
    val permissionBoundary: String, // ROUTINE_OPERATIONS_ONLY (agents cannot self-escalate)
    val implementationMaturity: String, // IMPLEMENTED_LOCAL, HYBRID_CLOUD_READY, REQUIRES_EXTERNAL_CREDENTIALS, REQUIRES_PAID_INFRASTRUCTURE
    val activeTasksCount: Int,
    val completedTasksCount: Int,
    val failedTasksCount: Int,
    val healthScorePercent: Int,
    val lastErrorSummary: String?,
    val updatedAt: Long
)

/**
 * Phase 32 & 33: Central AI CEO Orchestration Task with deduplication, dependency, retry & deadline tracking.
 */
@Entity(tableName = "phase33_tasks")
data class AiCeoTaskEntity(
    @PrimaryKey val taskId: String,
    val dedupKey: String,
    val departmentId: String,
    val title: String,
    val instruction: String,
    val priority: String, // CRITICAL, HIGH, NORMAL, LOW
    val dependsOnTaskId: String?,
    val status: String, // QUEUED, RUNNING, WAITING_DEPENDENCY, AWAITING_OWNER_APPROVAL, COMPLETED, FAILED, RETRYING, CANCELLED
    val retryCount: Int,
    val maxRetries: Int,
    val requiresOwnerApproval: Boolean,
    val approvalId: String?,
    val resultSummary: String?,
    val errorMessage: String?,
    val sourceCommand: String?,
    val deadlineAtMs: Long,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 32 & 33: Dedicated Owner Approval Center record for all financially/legally/deploy-sensitive actions.
 */
@Entity(tableName = "phase33_approvals")
data class AiOwnerApprovalEntity(
    @PrimaryKey val approvalId: String,
    val category: String, // FINANCIAL_TRANSACTION, AD_SPEND_ABOVE_LIMIT, SHARE_ISSUANCE, LEGAL_AGREEMENT, CONTRACT_ACCEPTANCE, PRODUCTION_DEPLOYMENT, OWNERSHIP_CHANGE, SENSITIVE_PERMISSION
    val requestedByDepartmentId: String,
    val requestedByAgentName: String,
    val title: String,
    val details: String,
    val riskLevel: String, // LOW, MEDIUM, HIGH, CRITICAL
    val riskAssessment: String,
    val estimatedFinancialImpactUsd: Double,
    val status: String, // PENDING, APPROVED, REJECTED
    val ownerDecisionNote: String?,
    val decidedBy: String?,
    val decidedAtMs: Long?,
    val createdAt: Long
)

/**
 * Phase 33: Secure internal AI agent communication bus.
 */
@Entity(tableName = "phase33_agent_messages")
data class AiAgentMessageEntity(
    @PrimaryKey val messageId: String,
    val fromDepartmentId: String,
    val toDepartmentId: String,
    val messageType: String, // TASK_DISPATCH, RESULT_REPORT, PERMISSION_REQUEST, FAILURE_ESCALATION, COMPLETION_NOTICE, PRIVILEGE_DENIED
    val subject: String,
    val payloadSummary: String,
    val relatedTaskId: String?,
    val createdAt: Long
)

/**
 * Phase 32: Controlled Software Self-Improvement proposal & isolated branch lifecycle.
 * Always requires explicit owner approval before production deployment.
 */
@Entity(tableName = "phase33_software_improvements")
data class AiSoftwareImprovementEntity(
    @PrimaryKey val proposalId: String,
    val targetModule: String,
    val detectedIssueSummary: String,
    val proposedFixSummary: String,
    val isolatedBranchName: String,
    val automatedTestStatus: String, // NOT_RUN, PASSED_LOCAL, FAILED
    val implementationReport: String,
    val approvalId: String?,
    val ownerApprovedForProduction: Boolean,
    val status: String, // ANALYZED, BRANCH_PROPOSED, TESTED_PENDING_OWNER_APPROVAL, APPROVED_READY_TO_DEPLOY, REJECTED
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 32 & 33: Central AI CEO Company Operating System configuration.
 */
@Entity(tableName = "phase33_company_config")
data class AiCeoCompanyConfigEntity(
    @PrimaryKey val configId: String = "bikash_ai_ceo_config_singleton",
    val founderOwnerName: String = "Bikash Kumar Naik",
    val companyName: String = "BIKASH AI STUDIO",
    val platformName: String = "ADYA SUPREME CINEMA ENGINE",
    val visionStatement: String = "Build Independent AI Technology for the World.",
    val missionStatement: String = "Create powerful AI systems that can develop, produce, manage and grow through intelligent automation.",
    val slogan: String = "DREAM BIG. BUILD OUR OWN AI. LEAD THE FUTURE.",
    val operatingMode: String = "SUPERVISED", // MANUAL, SUPERVISED, AUTONOMOUS
    val isGlobalAiPaused: Boolean = false,
    val isEmergencyStopped: Boolean = false,
    val maxTasksPerHour: Int = 30,
    val maxTasksPerDay: Int = 200,
    val tasksExecutedToday: Int = 0,
    val lastResetEpochDay: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 32 & 33: Immutable AI CEO audit log & generated daily/monthly executive report archive.
 */
@Entity(tableName = "phase33_audit_logs")
data class AiCeoAuditLogEntity(
    @PrimaryKey val logId: String,
    val actor: String,
    val departmentId: String?,
    val actionType: String, // COMMAND_INTERPRETED, TASK_ASSIGNED, TASK_COMPLETED, TASK_FAILED, TASK_RETRIED, APPROVAL_REQUESTED, APPROVAL_DECIDED, PRIVILEGE_ESCALATION_BLOCKED, EMERGENCY_STOP, REPORT_GENERATED, SECURITY_EVENT
    val summary: String,
    val details: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long
)
