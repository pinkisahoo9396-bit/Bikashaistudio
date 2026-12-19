package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phase 45: Legitimate Free GPU, Cloud Startup Credit, Research Grant & Technology Partnership opportunity.
 */
@Entity(
    tableName = "phase45_gpu_opportunities",
    indices = [Index(value = ["programCode"], unique = true)]
)
data class Phase45GpuOpportunityEntity(
    @PrimaryKey val opportunityId: String,
    val programCode: String,
    val providerName: String,
    val programTitle: String,
    val categoryCode: String, // COLAB_FREE, GCP_STARTUP, GOOGLE_FOR_STARTUPS, AWS_ACTIVATE, MICROSOFT_FOUNDERS, GPU_GRANT, ACADEMIC_RESEARCH, OPEN_SOURCE_INFRA, TECH_PARTNERSHIP
    val zeroCostTier: Int, // 1=Free, 2=Grant, 3=StartupCredit, 4=ResearchCompute, 5=Paid(OwnerApproval)
    val officialSourceUrl: String,
    val gpuHardwareSummary: String,
    val estimatedCreditValueUsd: Double,
    val verifiedApprovedCreditUsd: Double,
    val creditExpirationNote: String,
    val regionEligibilityNote: String,
    val companyRequirementsNote: String,
    val mvpWebsiteEmailCheckSummary: String,
    val eligibilityScorePercent: Int,
    val isEligibilityVerified: Boolean,
    val honestStatus: String, // FOUND, ELIGIBLE, APPLICATION_PREPARED, APPLICATION_SUBMITTED, APPROVED, CREDITS_RECEIVED, GPU_CONNECTED, LIVE_AND_VERIFIED, REJECTED, EXPIRED
    val restrictionsSummary: String,
    val renewalReminderDays: Int,
    val submittedAtEpochMs: Long?,
    val expiresAtEpochMs: Long?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 45: Prepared truthful application documents & outreach drafts using partnership.bikashaistudio@gmail.com.
 */
@Entity(tableName = "phase45_application_drafts")
data class Phase45ApplicationDraftEntity(
    @PrimaryKey val draftId: String,
    val opportunityId: String,
    val programTitle: String,
    val documentType: String, // COMPANY_PROFILE, TECH_DESCRIPTION, BUSINESS_PLAN, OTT_INFRA_PROPOSAL, GPU_REQUIREMENTS, CREDIT_APPLICATION, PARTNERSHIP_EMAIL
    val officialContactEmail: String,
    val subjectLine: String,
    val bodyContent: String,
    val containsFabricatedClaims: Boolean,
    val status: String, // APPLICATION_PREPARED, APPLICATION_SUBMITTED, OWNER_REVIEW_REQUIRED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 45: Compute job scheduler respecting Zero-Cost First Policy and forbidding temporary notebooks as 24/7 streaming servers.
 */
@Entity(tableName = "phase45_gpu_compute_jobs")
data class Phase45GpuComputeJobEntity(
    @PrimaryKey val jobId: String,
    val workloadType: String, // AI_SERIAL_PRODUCTION, MICRO_DRAMA_GENERATION, FILM_RENDERING, VOICE_DUBBING, VIDEO_EDITING, QUALITY_CONTROL, STREAMING_24X7_SERVER
    val title: String,
    val targetOpportunityId: String,
    val targetTier: Int,
    val estimatedGpuHours: Double,
    val estimatedCostInr: Double,
    val autoShutdownEnabled: Boolean,
    val isTemporaryNotebookTarget: Boolean,
    val status: String, // QUEUED_ZERO_COST, COMPATIBILITY_VERIFIED, BLOCKED_PAID_REQUIRES_OWNER, BLOCKED_POLICY_NO_24X7_NOTEBOOK, RECOVERED_RETRY, PAUSED_BY_OWNER
    val compatibilityNote: String,
    val retryCount: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 45: Singleton Zero-Cost Governance & Owner Control record.
 */
@Entity(tableName = "phase45_zero_cost_control")
data class Phase45ZeroCostControlEntity(
    @PrimaryKey val configId: String = "gpu_cost_45_primary",
    val companyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val officialContactEmail: String = "partnership.bikashaistudio@gmail.com",
    val zeroCostFirstEnforced: Boolean = true,
    val paidGpuActivationLocked: Boolean = true,
    val emergencyStopActive: Boolean = false,
    val verifiedFreeGpuConnectedCount: Int = 0,
    val verifiedApprovedCreditsUsd: Double = 0.0,
    val verifiedMonthlyInfraCostInr: Double = 0.0,
    val lastDiscoverySweepAt: Long = 0L,
    val lastHonestReportSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 45: Immutable audit log for discovery, eligibility checks, draft generation, and paid-spend blocks.
 */
@Entity(tableName = "phase45_audit_logs")
data class Phase45AuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val category: String, // DISCOVERY, ELIGIBILITY, APPLICATION, SCHEDULER, POLICY_GUARD, OWNER_CONTROL
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
