package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phase 50 (Sections 2 & 8): Autonomous Infrastructure Discovery & Global Resource Intelligence Database.
 * Evaluates free cloud storage, object storage, GPU credits, startup grants, transcoding, CDN, streaming,
 * database, backup, monitoring, developer programs, AI grants & startup partnerships.
 * STRICT HONESTY RULE: Never describe a limited free trial as permanent free infrastructure.
 */
@Entity(
    tableName = "phase50_resource_intel",
    indices = [Index(value = ["providerCode"], unique = true)]
)
data class Phase50ResourceIntelEntity(
    @PrimaryKey val resourceId: String,
    val providerCode: String,
    val categoryCode: String, // FREE_CLOUD_STORAGE, OBJECT_STORAGE, GPU_CREDITS, STARTUP_GRANT, TRANSCODING, CDN, STREAMING_INFRA, DATABASE, BACKUP, MONITORING, DEV_PROGRAM, AI_TECH_GRANT, STARTUP_PARTNERSHIP
    val providerName: String,
    val programTitle: String,
    val officialSourceUrl: String,
    val actualFreeQuota: String,
    val eligibilityNote: String,
    val durationLabel: String, // e.g. "Always Free Tier (Limits Apply)" vs "Limited 12-Month Trial (NOT Permanent Free)"
    val isLimitedTrial: Boolean,
    val usageLimitsNote: String,
    val geoAvailability: String,
    val commercialUsePermitted: Boolean,
    val termsComplianceNote: String,
    val securityRatingNote: String,
    val scalabilityAndFuturePricing: String,
    val exitMigrationPlan: String,
    val applicationPrepared: Boolean,
    val applicationStatus: String, // DISCOVERED, ELIGIBILITY_VERIFIED, GRANT_APPLICATION_PREPARED, AWAITING_OWNER_APPROVAL, SUBMITTED_AUTHORIZED, APPROVED, EXPIRED
    val accountConnectionStatus: String, // NOT_CONNECTED, SANDBOX_CONFIGURED, CONNECTED_VERIFIED
    val honestStatus: String, // IMPLEMENTED_AND_TESTED, LOCAL_OR_SIMULATED, FREE_TIER_AVAILABLE, GRANT_APPLICATION_PREPARED, OWNER_APPROVAL_REQUIRED, CONFIGURATION_REQUIRED, LIVE_AND_VERIFIED, FAILED
    val expiryReminderDays: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 3): Autonomous Cloud Storage Engine — provider-independent storage adapters.
 * Manages movie masters, trailers, subtitles/audio, episode libraries, metadata, duplicate detection & DR.
 * STRICT RULE: Never upload copyrighted/confidential content to third-party services without authorization.
 */
@Entity(
    tableName = "phase50_storage_adapters",
    indices = [Index(value = ["adapterCode"], unique = true)]
)
data class Phase50StorageAdapterEntity(
    @PrimaryKey val adapterId: String,
    val adapterCode: String, // LOCAL_ENCRYPTED_VAULT, CLOUDFLARE_R2_S3, GCS_STANDARD, BACKBLAZE_B2_S3, AWS_S3_STANDARD
    val providerName: String,
    val protocolStandard: String, // S3-Compatible Open API, GCS JSON API, Local App-Private Vault
    val freeQuotaSummary: String,
    val estimatedMonthlyCostInr: Double,
    val accountConnected: Boolean,
    val copyrightUploadAuthorized: Boolean,
    val managedBucketsSummary: String, // Masters, Trailers, Subtitles/Audio, Episodes, Metadata
    val duplicateFilesDetectedCount: Int,
    val integrityStatus: String, // VERIFIED_LOCAL, PENDING_CLOUD_LINK, CHECKSUM_OK
    val backupDrPlanSummary: String,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 4): Global CDN & Video Delivery Engine — provider-independent CDN adapters.
 */
@Entity(
    tableName = "phase50_cdn_adapters",
    indices = [Index(value = ["cdnCode"], unique = true)]
)
data class Phase50CdnAdapterEntity(
    @PrimaryKey val cdnId: String,
    val cdnCode: String, // CLOUDFLARE_CDN, AWS_CLOUDFRONT, GOOGLE_CLOUD_CDN, BUNNY_STREAM_CDN
    val providerName: String,
    val freeTierSummary: String,
    val usageLimitNote: String,
    val estimatedMonthlyCostInr: Double,
    val accountConnected: Boolean,
    val originProtectionReady: Boolean,
    val cachePolicySummary: String,
    val geoDeliveryStrategy: String,
    val termsCompliant: Boolean,
    val recommendedPrimary: Boolean,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 5): BIKASH VISION TRANSCODING ENGINE — automated transcoding queue & codec/ABR pipeline.
 * STRICT RULE: Never claim 4K or HDR output unless source, processing pipeline, and playback ALL support it.
 */
@Entity(tableName = "phase50_transcoding_jobs")
data class Phase50TranscodingJobEntity(
    @PrimaryKey val jobId: String,
    val assetTitle: String,
    val sourceResolution: String, // e.g., 1080p, 4K_UHD
    val sourceSupportsHdr: Boolean,
    val pipelineSupports4kHdr: Boolean,
    val playbackSupports4kHdr: Boolean,
    val claimed4kHdrOutput: Boolean, // MUST be false unless all 3 above are true!
    val targetCodecsCsv: String, // H.264, H.265/HEVC, AV1, AAC
    val abrLadderSummary: String, // 1080p/720p/480p/360p HLS + MPEG-DASH
    val openSourceToolingNote: String, // FFmpeg LGPL/GPL license audit
    val subtitlesAndAudioIntegrated: Boolean,
    val thumbnailsGenerated: Boolean,
    val qcValidated: Boolean,
    val computeTarget: String, // LOCAL_CPU_QUEUE, FREE_GRANT_GPU, CLOUD_TRANSCODER_UNCONFIGURED
    val queueStatus: String, // QUEUED_LOCAL, VALIDATED_BLUEPRINT, AWAITING_CLOUD_TRANSCODER, COMPLETED_LOCAL, FAILED
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 6): Smart TV Application Development Department for PaAbXstreem.
 * STRICT RULE: Never claim compatibility or publish without platform-specific testing & developer account auth.
 */
@Entity(
    tableName = "phase50_smart_tv_builds",
    indices = [Index(value = ["platformCode"], unique = true)]
)
data class Phase50SmartTvBuildEntity(
    @PrimaryKey val buildId: String,
    val platformCode: String, // ANDROID_TV, GOOGLE_TV, FIRE_TV, SAMSUNG_TIZEN, LG_WEBOS, WEB_TV
    val platformName: String,
    val featuresChecklistCsv: String, // D-Pad Nav, Dashboard, Premiere UI, Search, Multilingual Subs/Audio, Watchlist, Continue Watching, Parental Controls, Auth, Quality Settings
    val platformTestsPassed: Boolean,
    val developerAccountAuthorized: Boolean,
    val publishedToStore: Boolean, // MUST be false unless platformTestsPassed && developerAccountAuthorized
    val buildPackageStatus: String, // IN_APP_PREVIEW_READY, PACKAGE_SPEC_READY, STORE_ACCOUNT_REQUIRED, PUBLISHED_VERIFIED
    val honestStatus: String,
    val remainingRequirements: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Sections 7 & 10): Global Distribution Rights Intelligence & Autonomous Partnership/Negotiation Agent.
 * STRICT RULE: Never distribute without documented rights; never sign agreements/equity/obligations without Owner approval.
 */
@Entity(
    tableName = "phase50_rights_partners",
    indices = [Index(value = ["partnerCode"], unique = true)]
)
data class Phase50RightsPartnerEntity(
    @PrimaryKey val partnerId: String,
    val partnerCode: String,
    val partnerCategory: String, // WORLDWIDE_OTT, REGIONAL_DIST, CONTENT_LICENSING, FILM_SALES_AGENT, SMART_TV_DIST, INTL_STREAMING, INDIE_FILM_DIST, TECH_PARTNER
    val partnerName: String,
    val officialContactChannel: String, // partnership.bikashaistudio@gmail.com
    val territoryCoverage: String,
    val licensingRequirements: String,
    val revenueShareComparison: String,
    val technicalRequirements: String,
    val riskAndBenefitAnalysis: String,
    val rightsDocumented: Boolean,
    val proposalPrepared: Boolean,
    val draftEmailSummary: String,
    val partnershipStatus: String, // RESEARCHED, PROPOSAL_PREPARED, AWAITING_OWNER_APPROVAL, OUTREACH_PENDING_MANUAL, CONTRACT_LOCKED_OWNER
    val bindingAgreementSignedByOwner: Boolean,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 9): 8 Original Independent BIKASH AI STUDIO Infrastructure Engines.
 * Clean-room independent code + licensed open-source attribution; zero stolen proprietary code/weights/keys.
 */
@Entity(
    tableName = "phase50_tech_modules",
    indices = [Index(value = ["moduleCode"], unique = true)]
)
data class Phase50TechModuleEntity(
    @PrimaryKey val moduleId: String,
    val moduleCode: String, // BIKASH_CLOUD_MANAGER, BIKASH_STORAGE_ENGINE, BIKASH_GLOBAL_DELIVERY_ENGINE, BIKASH_VISION_TRANSCODING_ENGINE, BIKASH_SUPREME_STREAMING_ENGINE, BIKASH_SMART_TV_ENGINE, BIKASH_GLOBAL_DISTRIBUTION_ENGINE, BIKASH_RESOURCE_DISCOVERY_ENGINE
    val displayName: String,
    val capabilitySummary: String,
    val openSourceLicensesAndAttribution: String,
    val dependencySecurityStatus: String,
    val cleanRoomOriginal: Boolean,
    val unitTested: Boolean,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 11): Zero-Cost-First 4-Level Infrastructure Cost Controller (8 Cost Categories).
 * Priority: LEVEL 1 Free/Existing -> LEVEL 2 Grants/Credits -> LEVEL 3 Low-Cost Open-Source -> LEVEL 4 Owner-Approved Paid.
 */
@Entity(
    tableName = "phase50_cost_controls",
    indices = [Index(value = ["costLayerCode"], unique = true)]
)
data class Phase50CostControlEntity(
    @PrimaryKey val costId: String,
    val costLayerCode: String, // STORAGE, CDN_BANDWIDTH, GPU_COMPUTE, CPU_COMPUTE, TRANSCODING, DATABASE, BACKUP, STREAMING
    val displayName: String,
    val currentPriorityLevel: Int, // 1..4
    val ownerMonthlyLimitInr: Double,
    val verifiedActualSpendInr: Double,
    val nonEssentialWorkloadPaused: Boolean,
    val paidPurchaseOwnerApproved: Boolean,
    val providerRecommendation: String,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Sections 12, 13 & 14): Explicit Owner Approval Gates (Paid Infra, Destructive Migrations, Contracts, Store Publish, Uploads).
 */
@Entity(tableName = "phase50_infra_approval_gates")
data class Phase50InfraApprovalGateEntity(
    @PrimaryKey val gateId: String,
    val category: String, // PAID_INFRA_PURCHASE, DESTRUCTIVE_MIGRATION, BINDING_CONTRACT_OR_EQUITY, SMART_TV_STORE_PUBLISH, COPYRIGHTED_CLOUD_UPLOAD, AUTHORIZED_GRANT_SUBMISSION
    val title: String,
    val hindiExplanation: String,
    val estimatedCostInr: Double,
    val requestedBy: String,
    val status: String, // OWNER_APPROVAL_REQUIRED, APPROVED_BY_OWNER, REJECTED_BY_OWNER
    val ownerDecisionNote: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/**
 * Phase 50 (Sections 12, 13 & 14): Singleton Global Infrastructure Control, 14-Step Task Memory, Backup/Rollback & Emergency Shutdown.
 */
@Entity(tableName = "phase50_infra_control")
data class Phase50InfraControlEntity(
    @PrimaryKey val configId: String = "global_infra_50_primary",
    val companyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val ottPlatformName: String = "PaAbXstreem",
    val officialContactEmail: String = "partnership.bikashaistudio@gmail.com",
    val zeroCostFirstEnforced: Boolean = true,
    val globalMonthlyInfraLimitInr: Double = 0.0,
    val verifiedActualInfraSpendInr: Double = 0.0,
    val emergencyShutdownActive: Boolean = false,
    val nonEssentialWorkloadsPaused: Boolean = false,
    val lastRollbackSnapshotTag: String = "infra50-clean-baseline-v1",
    val completed14StepCodesCsv: String = "", // Remembers completed tasks so AI avoids repeating unnecessary work!
    val totalOneClickInfraRuns: Int = 0,
    val safeAutoRecoveriesCount: Int = 0,
    val last14StepInfraReport: String = "",
    val lastOpsHealthSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 50 (Section 14): Immutable Global Infrastructure & Security Audit Log.
 */
@Entity(tableName = "phase50_infra_audit_logs")
data class Phase50InfraAuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val category: String, // DISCOVERY, STORAGE_GUARD, CDN_ADAPTER, TRANSCODING_GUARD, SMART_TV_GUARD, RIGHTS_PARTNER, COST_CONTROLLER, SAFE_RECOVERY, OWNER_APPROVAL, EMERGENCY_SHUTDOWN
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
