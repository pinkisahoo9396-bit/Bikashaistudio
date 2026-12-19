package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * MISS U TOO X — Strictly Isolated 18+ Mature Entertainment OTT Business Division Entities.
 *
 * Security Boundary Guarantee:
 * Every table is prefixed `missutoox_` and carries `divisionBoundaryId = "MISS_U_TOO_X_18PLUS_DIVISION"`.
 * Zero tables, records, subscribers, or financial ledgers are shared with PaAbXstreem (`phase40_ott_*`).
 */

@Entity(tableName = "missutoox_division_control")
data class MissUTooXDivisionControlEntity(
    @PrimaryKey val controlId: String = "MISS_U_TOO_X_MAIN",
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val divisionDisplayName: String = "MISS U TOO X",
    val parentCompanyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val autonomyMode: String = "SUPERVISED_AI", // MANUAL, SUPERVISED_AI, APPROVED_AUTONOMOUS
    val ageGateMinimumYears: Int = 18,
    val explicitPornographyHardBlocked: Boolean = true,
    val ownerApprovalRequiredForPublish: Boolean = true,
    val ownerApprovalRequiredForFinance: Boolean = true,
    val monthlyBudgetCapInr: Double = 0.0,
    val verifiedActualExpensesInr: Double = 0.0,
    val verifiedActualRevenueInr: Double = 0.0,
    val emergencyStopActive: Boolean = false,
    val streamingCdnStatus: String = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
    val billingGatewayStatus: String = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
    val totalCyclesRun: Int = 0,
    val lastBriefingHindi: String = "MISS U TOO X स्वतंत्र 18+ OTT डिवीज़न सक्रिय है। सभी 13 विभाग Supreme AI CEO से जुड़े हैं।",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_content_library",
    indices = [
        Index(value = ["divisionBoundaryId"]),
        Index(value = ["sourceStudioProjectId"])
    ]
)
data class MissUTooXContentItemEntity(
    @PrimaryKey val contentId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val sourceStudioProjectId: String,
    val title: String,
    val synopsis: String,
    val formatCode: String, // FEATURE_FILM, WEB_SERIES, MICRO_DRAMA, SHORT_FILM
    val genre: String,
    val maturityRating: String = "18+ / A / TV-MA (Non-Explicit Mature Cinema)",
    val primaryLanguageCode: String = "hi",
    val multilingualMetadataJson: String = "{}",
    val subtitleLanguagesCsv: String = "hi,en,es,fr,de,ja,ko,pt,ar,or",
    val authorizedDubbingLanguagesCsv: String = "hi,en,es,fr",
    val verifiedMp4Path: String? = null,
    val mp4Sha256: String? = null,
    val streamingManifestStatus: String = "HLS_DASH_CONTRACT_READY_CDN_UNCONFIGURED",
    val qcPassed: Boolean = false,
    val qcScorePercent: Double = 0.0,
    val ageVerificationPassed: Boolean = false,
    val informedConsentPassed: Boolean = false,
    val copyrightVerified: Boolean = false,
    val moderationPassed: Boolean = false,
    val regionalLegalCompliant: Boolean = false,
    val allowedRegionsCsv: String = "IN,US,GB,CA,AU,DE,JP",
    val blockedRegionsCsv: String = "",
    val ownerApprovedForPublish: Boolean = false,
    val releaseStatus: String = "TRANSFERRED_PENDING_COMPLIANCE_AND_OWNER",
    val scheduledPremiereUtcIso: String? = null,
    val publishedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_compliance_records",
    indices = [Index(value = ["contentId"])]
)
data class MissUTooXComplianceRecordEntity(
    @PrimaryKey val complianceId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val contentId: String,
    val performerName: String,
    val performerAgeYears: Int,
    val idVerificationReference: String,
    val informedConsentSigned: Boolean,
    val consentDocumentSha256: String,
    val copyrightClearanceRef: String,
    val copyrightVerified: Boolean,
    val moderationVerdict: String, // APPROVED_MATURE_NON_EXPLICIT, REJECTED_EXPLICIT_OR_MINOR
    val moderationNotes: String,
    val regionalComplianceSummary: String,
    val allGatesPassed: Boolean,
    val verifiedByActor: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_user_subscriptions",
    indices = [Index(value = ["divisionBoundaryId"])]
)
data class MissUTooXSubscriberAccountEntity(
    @PrimaryKey val accountId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val displayName: String,
    val verifiedAgeYears: Int,
    val ageGateVerified18Plus: Boolean,
    val planCode: String, // FREE_MATURE_PREVIEW, MONTHLY_18PLUS_SVOD, ANNUAL_18PLUS_VIP, PPV_PREMIERE
    val subscriptionStatus: String, // ACTIVE_FREE_TIER, PENDING_BILLING_GATEWAY_SETUP, SUSPENDED
    val billingProviderStatus: String = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
    val regionCode: String = "IN",
    val preferredLanguageCode: String = "hi",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_release_schedule",
    indices = [Index(value = ["contentId"])]
)
data class MissUTooXReleaseScheduleEntity(
    @PrimaryKey val scheduleId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val contentId: String,
    val premiereTitle: String,
    val scheduledUtcIso: String,
    val targetRegionsCsv: String,
    val multilingualSubtitlesCsv: String,
    val authorizedDubsCsv: String,
    val ownerApproved: Boolean,
    val schedulerStatus: String, // LOCKED_PENDING_OWNER_APPROVAL, SCHEDULED_AUTOMATED, BLOCKED_MISSING_VERIFIED_MP4, PUBLISHED_LOCAL_VERIFIED
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_analytics_revenue",
    indices = [Index(value = ["contentId"])]
)
data class MissUTooXAnalyticsRevenueEntity(
    @PrimaryKey val recordId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val contentId: String,
    val verifiedViews: Long = 0L,
    val completionRatePercent: Double = 0.0,
    val activeSubscribers: Int = 0,
    val verifiedRevenueInr: Double = 0.0,
    val estimatedCostInr: Double = 0.0,
    val actualCostInr: Double = 0.0,
    val paymentGatewayStatus: String = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
    val campaignChannel: String = "GLOBAL_MATURE_CINEMA_ORGANIC",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_department_audit",
    indices = [Index(value = ["divisionBoundaryId", "createdAt"])]
)
data class MissUTooXDepartmentAuditEntity(
    @PrimaryKey val auditId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val departmentCode: String,
    val actor: String,
    val actionType: String,
    val targetId: String?,
    val summary: String,
    val severity: String = "INFO", // INFO, WARN, BLOCKED, SECURITY_DENIED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "missutoox_takedown_reports",
    indices = [
        Index(value = ["divisionBoundaryId"]),
        Index(value = ["contentId"])
    ]
)
data class MissUTooXTakedownReportEntity(
    @PrimaryKey val reportId: String,
    val divisionBoundaryId: String = "MISS_U_TOO_X_18PLUS_DIVISION",
    val contentId: String,
    val reporterIdentifier: String,
    val reasonCategory: String, // NON_CONSENSUAL_LIKENESS, MINOR_SAFETY_RISK, COPYRIGHT_DMCA, EXPLICIT_VIOLATION, PRIVACY_REQUEST
    val details: String,
    val status: String = "OPEN_CONTENT_QUARANTINED", // OPEN_CONTENT_QUARANTINED, TAKEDOWN_EXECUTED, DISMISSED_VERIFIED_SAFE
    val resolutionNote: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)
