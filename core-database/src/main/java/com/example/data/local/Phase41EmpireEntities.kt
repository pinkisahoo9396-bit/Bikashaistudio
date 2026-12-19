package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * PHASE 41: BIKASH AI STUDIO – GLOBAL AUTONOMOUS ENTERTAINMENT EMPIRE OPERATING SYSTEM
 * 6 durable Room tables unifying Movie Production, PaAbXstreem OTT, Global Distribution,
 * Marketing, Monetization, Technology Research, Quality Control, and Owner Final Authority.
 */

@Entity(tableName = "phase41_empire_executive_ceos")
data class Phase41EmpireSubCeoEntity(
    @PrimaryKey val subCeoCode: String,
    val displayTitle: String,
    val domainMandate: String,
    val linkedStudioRoute: String,
    val operationalStatus: String, // ACTIVE_SUPERVISED, PAUSED_BY_OWNER, AWAITING_EXTERNAL_INFRA
    val delegatedTasksCount: Int,
    val lastDirectiveSummary: String,
    val requiresExternalBackendForLive: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "phase41_empire_daily_cycles")
data class Phase41EmpireDailyCycleEntity(
    @PrimaryKey val cycleId: String,
    val cycleTitle: String,
    val contentFormatCode: String,
    val primaryLanguageCode: String,
    val linkedOttContentId: String?,
    val linkedCampaignId: String?,
    val linkedResearchProposalId: String?,
    val stepsCompletedLocal: Int,
    val stepsBlockedOwnerOrExternal: Int,
    val overallStatus: String, // COMPLETED_LOCAL_WITH_GATES, BLOCKED_BY_EMERGENCY_STOP, PAUSED
    val executiveSummary: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase41_empire_daily_steps")
data class Phase41EmpireDailyStepEntity(
    @PrimaryKey val stepRecordId: String,
    val cycleId: String,
    val stepNumber: Int, // 1..10
    val stepTitle: String,
    val assignedSubCeoCode: String,
    val executionStatus: String, // COMPLETED_LOCAL, BLOCKED_OWNER_APPROVAL, EXTERNAL_INFRA_REQUIRED, BLOCKED_QUALITY_GATE
    val outputSummary: String,
    val honestyNote: String,
    val updatedAt: Long
)

@Entity(tableName = "phase41_empire_infra_readiness")
data class Phase41EmpireInfraReadinessEntity(
    @PrimaryKey val pillarCode: String,
    val displayName: String,
    val category: String, // BACKEND, GPU, STORAGE, CDN, API, PAYMENT, ADVERTISING
    val currentStatus: String, // ACTIVE_FIREBASE_METADATA, LOCAL_SOFTWARE_ONLY, NOT_CONNECTED, PENDING_OWNER_APPROVAL
    val isLiveExternalOperational: Boolean,
    val requirementSummary: String,
    val ownerActionNeeded: String,
    val updatedAt: Long
)

@Entity(tableName = "phase41_empire_governance_state")
data class Phase41EmpireGovernanceEntity(
    @PrimaryKey val configId: String = "empire41_primary_governance",
    val ownerName: String = "Bikash Kumar Naik",
    val empireMode: String = "SUPERVISED_EMPIRE", // MANUAL_OWNER_ONLY, SUPERVISED_EMPIRE, APPROVED_AUTONOMOUS_LOCAL
    val empireEmergencyStop: Boolean = false,
    val autonomousLoopPaused: Boolean = false,
    val externalActionsLocked: Boolean = true,
    val financialSpendingLocked: Boolean = true,
    val dailyAutoBudgetCapUsd: Double = 0.0,
    val totalCyclesExecuted: Int = 0,
    val lastUnifiedBusinessReport: String = "Tap 'Generate Unified Empire Report' to compile an honest cross-department operational and financial snapshot (Verified Actual Revenue: INR 0.00).",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase41_empire_owner_gates")
data class Phase41EmpireOwnerGateEntity(
    @PrimaryKey val gateId: String,
    val authorityDomain: String, // LARGE_SPENDING, LEGAL_AGREEMENTS, COPYRIGHT_CLEARANCE, REAL_PAYMENTS, EXTERNAL_ACTIVITIES
    val requestedBySubCeoCode: String,
    val title: String,
    val justification: String,
    val estimatedFinancialImpactUsd: Double,
    val status: String, // PENDING_OWNER_APPROVAL, APPROVED_BY_OWNER, REJECTED_BY_OWNER
    val ownerDecisionNote: String?,
    val createdAt: Long,
    val resolvedAt: Long?
)
