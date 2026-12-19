package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * MODULES 17–30 — GLOBAL AUTONOMOUS ENTERTAINMENT INDUSTRY ROOM ENTITIES (DB v37).
 * Connects directly to the existing Supreme AI CEO, Shared Company Brain, PaAbXstreem OTT,
 * Serial TV Network, Finance Guard, and MISS U TOO X isolated 18+ division.
 */

@Entity(
    tableName = "ent_production_orders",
    indices = [
        Index(value = ["contentCategoryCode"]),
        Index(value = ["targetDivision"]),
        Index(value = ["updatedAt"])
    ]
)
data class Ent17To30ProductionOrderEntity(
    @PrimaryKey val orderId: String,
    val linkedStudioProjectId: String?,
    val linkedOttContentId: String?,
    val title: String,
    val storyConcept: String,
    val directionNotes: String = "",
    val contentCategoryCode: String, // 22 categories from M17
    val genre: String,
    val primaryLanguageCode: String = "hi",
    val targetDivision: String = "PAABXSTREEM_MAIN_OTT_DIVISION", // or MISS_U_TOO_X_18PLUS_DIVISION
    val characterPhotoUrisCsv: String = "", // M18 Owner reference photo URIs via Photo Picker
    val characterNamesCsv: String = "",
    val photoConsentSha256: String = "",
    val likenessRightsVerified: Boolean = false,
    val current28StepNumber: Int = 0, // M18 1..28
    val completed28StepsCsv: String = "",
    val targetDurationMinutes: Int = 90,
    val cadenceType: String = "FEATURE_3_DAY", // FEATURE_3_DAY, DAILY_SERIAL, MICRO_DRAMA, ON_DEMAND
    val targetPremiereEpochMs: Long,
    val adjustedPremiereEpochMs: Long,
    val rescheduleReason: String? = null,
    val qc14PassedCount: Int = 0,
    val qc14ScorePercent: Double = 0.0,
    val finalReleaseLabelUnlocked: Boolean = false,
    val releaseStatus: String = "IN_PRODUCTION", // IN_PRODUCTION, QC_REWORK_REQUIRED, DEFERRED_CAPACITY, READY_FOR_OWNER_APPROVAL, FINAL_RELEASE_UNLOCKED
    val actualCostInr: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_promo_campaigns",
    indices = [
        Index(value = ["productionOrderId"]),
        Index(value = ["platformCode"]),
        Index(value = ["deliverableCode"])
    ]
)
data class Ent17To30PromoCampaignEntity(
    @PrimaryKey val campaignId: String,
    val productionOrderId: String,
    val movieOrShowTitle: String,
    val deliverableCode: String, // 14 promo deliverables from M21
    val deliverableTitle: String,
    val platformCode: String, // YOUTUBE, INSTAGRAM, FACEBOOK, X_TWITTER, OFFICIAL_OTT_WEB, PARTNER_CHANNELS
    val languageCode: String = "hi",
    val localizedCaption: String,
    val hashtagsCsv: String,
    val isPaidAd: Boolean = false,
    val budgetInr: Double = 0.0,
    val ownerBudgetApproved: Boolean = false,
    val copyrightChecked: Boolean = false,
    val privacyChecked: Boolean = false,
    val ageGateChecked: Boolean = false,
    val adDisclosureChecked: Boolean = false,
    val regionalAdLawChecked: Boolean = false,
    val officialApiConnected: Boolean = false,
    val apiPostConfirmed: Boolean = false,
    val honestDispatchStatus: String = "BLUEPRINT_READY_API_UNCONNECTED", // BLUEPRINT_READY_API_UNCONNECTED, BLOCKED_COMPLIANCE, OWNER_BUDGET_REQUIRED, PUBLISHED_API_VERIFIED
    val scheduledPublishEpochMs: Long,
    val verifiedImpressions: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_release_calendar",
    indices = [
        Index(value = ["productionOrderId"]),
        Index(value = ["milestoneCode"]),
        Index(value = ["adjustedEpochMs"])
    ]
)
data class Ent17To30ReleaseCalendarEntity(
    @PrimaryKey val entryId: String,
    val productionOrderId: String,
    val title: String,
    val cadenceSlotLabel: String, // e.g., "06:00 AM Daily Serial A", "3-Day Feature Premiere"
    val milestoneCode: String, // 10 milestones from M27
    val milestoneLabel: String,
    val plannedEpochMs: Long,
    val adjustedEpochMs: Long,
    val timezoneId: String = "Asia/Kolkata",
    val blockedByQcOrCapacity: Boolean = false,
    val shiftReason: String? = null,
    val milestoneStatus: String = "SCHEDULED", // SCHEDULED, SHIFTED_QC_OR_CAPACITY, COMPLETED_VERIFIED, OWNER_APPROVAL_REQUIRED
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_revenue_intelligence",
    indices = [Index(value = ["channelCode"], unique = true)]
)
data class Ent17To30RevenueIntelligenceEntity(
    @PrimaryKey val recordId: String,
    val channelCode: String, // 10 channels from M26
    val channelName: String,
    val isActivated: Boolean = false,
    val verifiedActualRevenueInr: Double = 0.0,
    val trackedProductionCostInr: Double = 0.0,
    val trackedCampaignCostInr: Double = 0.0,
    val forecastScenarioNote: String,
    val paymentProviderAdapterStatus: String = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
    val roiStatus: String = "NO_VERIFIED_REVENUE_YET", // NO_VERIFIED_REVENUE_YET, VERIFIED_PROFITABLE, VERIFIED_COST_RECOVERY
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_resource_allocations",
    indices = [
        Index(value = ["productionOrderId"]),
        Index(value = ["capacityVerdict"])
    ]
)
data class Ent17To30ResourceAllocationEntity(
    @PrimaryKey val allocationId: String,
    val productionOrderId: String,
    val workloadTitle: String,
    val gpuRequired: Boolean = true,
    val gpuAvailable: Boolean = false,
    val requiredVramMb: Int = 12288,
    val availableVramMb: Int = 0,
    val storageRequiredMb: Int = 512,
    val availableStorageMb: Int = 1024,
    val estimatedRenderMinutes: Int = 15,
    val queueDepth: Int = 0,
    val budgetCapInr: Double = 0.0,
    val estimatedCostInr: Double = 0.0,
    val activeProviderId: String = "tier2_hf_zerogpu_free",
    val fallbackProviderId: String = "android_local_media3_cpu",
    val capacityVerdict: String = "DEFERRED_LOW_CAPACITY", // READY, FALLBACK_ASSIGNED, DEFERRED_LOW_CAPACITY, BLOCKED_ZERO_COST_CAP
    val explanation: String,
    val evaluatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_qc14_audits",
    indices = [
        Index(value = ["productionOrderId"]),
        Index(value = ["finalReleasePermitted"])
    ]
)
data class Ent17To30Qc14AuditEntity(
    @PrimaryKey val auditId: String,
    val productionOrderId: String,
    val title: String,
    val passedChecksCount: Int,
    val totalChecksCount: Int = 14,
    val qcScorePercent: Double,
    val failedChecksCsv: String,
    val reworkDepartmentCodesCsv: String,
    val finalReleasePermitted: Boolean = false,
    val honestVerdict: String, // FINAL_RELEASE_UNLOCKED, QC_REWORK_REQUIRED
    val remediationSummary: String,
    val auditedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ent_dept22_dispatches",
    indices = [
        Index(value = ["productionOrderId"]),
        Index(value = ["departmentCode"])
    ]
)
data class Ent17To30DepartmentDispatchEntity(
    @PrimaryKey val dispatchId: String,
    val productionOrderId: String,
    val departmentNumber: Int, // 1..22
    val departmentCode: String,
    val departmentTitle: String,
    val assignedEngineRoute: String,
    val dependencyDeptCodesCsv: String,
    val brainMemoryKey: String,
    val status: String, // COMPLETED, IN_PROGRESS, BLOCKED_DEPENDENCY, REWORK_REQUESTED, OWNER_APPROVAL_REQUIRED
    val outputSummary: String,
    val verificationEvidence: String,
    val updatedAt: Long = System.currentTimeMillis()
)
