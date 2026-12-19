package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room v34 — MAYAVI SUPREME INTELLIGENCE Unified Ecosystem Entities.
 * Upgrades the existing BIKASH AI CEO / Phase 48 Company Brain without creating any duplicate AI CEO or Dashboard.
 */

@Entity(
    tableName = "mayavi_supercrew_departments",
    indices = [Index(value = ["departmentCode"], unique = true)]
)
data class MayaviSuperCrewDepartmentEntity(
    @PrimaryKey val departmentCode: String,
    val crewNumber: Int,
    val displayName: String,
    val clusterName: String, // EXECUTIVE_CREATIVE, PRODUCTION_VISUAL, AUDIO_POST, DISTRIBUTION_GROWTH
    val mappedExistingRoute: String,
    val mappedExistingEngine: String,
    val mandateSummary: String,
    val activeTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val revisionRequestsCount: Int = 0,
    val honestCapabilityStatus: String, // IMPLEMENTED_AND_VERIFIED, CONNECTED_EXTERNAL_API, LOCAL_OPEN_SOURCE, MOCK_PROTOTYPE, PENDING_INTEGRATION
    val lastDeliverableSummary: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mayavi_supercrew_tasks")
data class MayaviSuperCrewTaskEntity(
    @PrimaryKey val taskId: String,
    val projectId: String,
    val commandCode: String,
    val departmentCode: String,
    val dependsOnTaskId: String? = null,
    val parallelGroup: String,
    val title: String,
    val instruction: String,
    val sharedMemoryKey: String,
    val status: String, // PENDING, WAITING_DEPENDENCY, RUNNING, REVISION_REQUESTED, AWAITING_OWNER_APPROVAL, COMPLETED, FAILED, BLOCKED_EMERGENCY_STOP
    val revisionCount: Int = 0,
    val revisionRequestedByDept: String? = null,
    val revisionNote: String? = null,
    val requiresOwnerApproval: Boolean = false,
    val honestOutputStatus: String, // IMPLEMENTED_AND_VERIFIED, LOCAL_OPEN_SOURCE, PENDING_INTEGRATION, MOCK_PROTOTYPE
    val outputArtifactNote: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mayavi_shared_memory",
    indices = [Index(value = ["memoryKey"], unique = true)]
)
data class MayaviSharedMemoryEntity(
    @PrimaryKey val memoryId: String,
    val scopeType: String, // COMPANY_MEMORY, MOVIE_PRODUCTION, WEB_SERIES, PARTNERSHIP, SECURITY_AUDIT
    val projectOrCompanyId: String,
    val memoryKey: String,
    val authorDepartmentCode: String,
    val title: String,
    val contentSummary: String,
    val honestStatus: String,
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mayavi_legacy_cinema_projects",
    indices = [Index(value = ["projectCode"], unique = true)]
)
data class MayaviLegacyCinemaProjectEntity(
    @PrimaryKey val legacyProjectId: String,
    val projectCode: String,
    val title: String,
    val cinemaMode: String, // PERSONAL_CINEMA, FAMILY_CINEMA, LICENSED_MOVIE_COVER, INDEPENDENT_ORIGINAL
    val captureSourceMode: String, // GALLERY_PHOTO_PICKER, LIVE_CAMERA_FULL_BODY, HYBRID
    val participantsCsv: String,
    val allParticipantsConsented: Boolean,
    val copyrightRightsVerified: Boolean,
    val originalCreatorCredits: String,
    val originalActorCredits: String,
    val originalMusicCredits: String,
    val creditsOnlyRightsDisclaimerAccepted: Boolean,
    val aiDisclosureApplied: Boolean = true,
    val linkedCharacterCodesCsv: String,
    val mediaArtifactVerified: Boolean = false,
    val honestRenderStatus: String, // BLUEPRINT_VERIFIED_PENDING_GPU_RENDER, LOCAL_PREVIEW_ONLY, BLOCKED_MISSING_CONSENT, BLOCKED_MISSING_RIGHTS
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mayavi_gpu_orchestration_jobs",
    indices = [Index(value = ["jobCode"], unique = true)]
)
data class MayaviGpuOrchestrationJobEntity(
    @PrimaryKey val jobId: String,
    val jobCode: String,
    val projectId: String,
    val workloadType: String, // STORYBOARD_IMAGE, SCENE_VIDEO_GEN, FULL_BODY_RECON, VOICE_LIPSYNC, VFX_COMPOSITE, MASTER_TRANSCODE
    val providerAdapterCode: String, // GOOGLE_COLAB_FREE, KAGGLE_FREE_GPU, HUGGINGFACE_SPACES_FREE, ORACLE_CLOUD_FREE, CLOUD_CREDITS_PENDING, PAID_GPU_LOCKED
    val queueStatus: String, // PENDING, RUNNING, COMPLETED, FAILED, PAUSED
    val priorityRank: Int = 1,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val isPaidProvider: Boolean = false,
    val estimatedCostInr: Double = 0.0,
    val ownerPaidApprovalGranted: Boolean = false,
    val firebaseOrchestrationNote: String = "Firebase provides Auth, Firestore state & job queue orchestration — external GPU adapter executes compute.",
    val outputArtifactVerified: Boolean = false,
    val honestStatus: String, // QUEUED_ZERO_COST, PENDING_EXTERNAL_GPU_ADAPTER, PAUSED_ZERO_COST_GUARD, RECOVERED_RETRY_QUEUED, COMPLETED_LOCAL_METADATA_ONLY, BLOCKED_PAID_GPU_LOCK
    val lastErrorNote: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mayavi_digital_agreements",
    indices = [Index(value = ["agreementCode"], unique = true)]
)
data class MayaviDigitalAgreementEntity(
    @PrimaryKey val agreementId: String,
    val agreementCode: String,
    val partnerName: String,
    val partnerEmail: String,
    val agreementType: String, // NDA, TECH_PARTNERSHIP, AI_MODEL_ACCESS, GPU_CLOUD, API_USAGE, DEV_COLLABORATION, REVENUE_SHARE, SOFTWARE_LICENSE, RESEARCH, STRATEGIC_BUSINESS
    val officialSenderEmail: String = "partnership.bikashaistudio@gmail.com",
    val gmailOAuthStatus: String = "PENDING_OAUTH_CONNECTION", // PENDING_OAUTH_CONNECTION, OAUTH_CONNECTED
    val emailDeliveryStatus: String = "DRAFT_NOT_SENT", // DRAFT_NOT_SENT, PENDING_GMAIL_OAUTH_DELIVERY, VERIFIED_SENT_VIA_GMAIL_API
    val eSignatureProviderStatus: String = "PENDING_ESIGNATURE_PROVIDER", // PENDING_ESIGNATURE_PROVIDER, PROVIDER_CONNECTED
    val eSignatureWorkflowStatus: String = "DRAFT", // DRAFT, READY_FOR_OWNER_REVIEW, OWNER_APPROVED_AWAITING_PROVIDER, EXECUTED_VERIFIED
    val pdfDraftPath: String? = null,
    val includesEquityProposal: Boolean = false,
    val proposedEquityPercent: Double = 0.0, // Max 5.0%, strictly requires Owner written approval + Legal/CA review
    val legalAndCaReviewCompleted: Boolean = false,
    val ownerWrittenApprovalGranted: Boolean = false,
    val claimsUnlimitedFreeAccess: Boolean = false,
    val honestStatus: String = "DRAFT_PENDING_OWNER_AND_LEGAL_REVIEW",
    val termsSummary: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mayavi_supreme_control")
data class MayaviSupremeControlEntity(
    @PrimaryKey val configId: String = "mayavi_supreme_primary",
    val ownerName: String = "Bikash Kumar Naik",
    val companyName: String = "BIKASH AI STUDIO",
    val ottPlatformName: String = "PaAbXstreem",
    val officialPartnershipEmail: String = "partnership.bikashaistudio@gmail.com",
    val autonomyMode: String = "SUPERVISED_AI", // MANUAL, SUPERVISED_AI, OWNER_APPROVED_AUTONOMOUS
    val defaultMonthlyBudgetCapInr: Double = 0.0,
    val paidGpuHardLocked: Boolean = true,
    val autoEquityTransferBlocked: Boolean = true,
    val emergencyStopActive: Boolean = false,
    val totalUnifiedCommandsRun: Int = 0,
    val lastCommandCode: String = "NONE",
    val lastUnifiedReport: String = "MAYAVI SUPREME INTELLIGENCE Ready • 20 Super Crew Departments mapped to existing BIKASH AI STUDIO engines • Default Budget: ₹0.",
    val updatedAt: Long = System.currentTimeMillis()
)
