package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 36: 12-Dimension Self-Intelligence & Software Health Audit Report.
 */
@Entity(tableName = "phase36_audit_reports")
data class SelfEvolvingAuditReportEntity(
    @PrimaryKey val auditId: String,
    val systemIntelligenceScore: Int,
    val softwareHealthScore: Int,
    val dimensionsAuditedCount: Int,
    val criticalFindingsCount: Int,
    val prioritizedFindingsJson: String,
    val testsPassedCount: Int,
    val testsFailedCount: Int,
    val honestyBoundaryNote: String,
    val createdAt: Long
)

/**
 * Phase 36: Structured Autonomous Feature Proposal & 12-Stage Controlled Upgrade Pipeline Record.
 */
@Entity(tableName = "phase36_feature_proposals")
data class SelfEvolvingFeatureProposalEntity(
    @PrimaryKey val featureId: String,
    val title: String,
    val description: String,
    val businessPurpose: String,
    val technicalDesign: String,
    val dependenciesCsv: String,
    val securityAssessment: String,
    val testPlan: String,
    val rollbackPlan: String,
    val permissionLevel: String, // LEVEL_1_AUTONOMOUS, LEVEL_2_SUPERVISED, LEVEL_3_OWNER_APPROVAL
    val pipelineStage: String, // 12-stage UpgradePipelineStage
    val isolatedBranchName: String,
    val requiresOwnerApproval: Boolean = true,
    val ownerApprovalId: String? = null,
    val featureFlagKey: String,
    val featureFlagEnabled: Boolean = false,
    val backupSnapshotRef: String? = null,
    val releaseVersionLabel: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 36: 10-Domain AI Technology Radar & Research Evaluation.
 */
@Entity(tableName = "phase36_tech_radar")
data class SelfEvolvingTechRadarEntity(
    @PrimaryKey val radarId: String,
    val domainCode: String,
    val technologyName: String,
    val officialSourceReference: String,
    val qualityScore: Int,
    val performanceScore: Int,
    val costEfficiencyScore: Int,
    val commercialLicenseStatus: String,
    val securityScore: Int,
    val androidCompatibilityScore: Int,
    val integrationDifficulty: String, // LOW, MEDIUM, HIGH
    val measurableValueRecommendation: String, // ADOPT_LOCAL, EVALUATE_SANDBOX, DEFER
    val evaluationSummary: String,
    val updatedAt: Long
)

/**
 * Phase 36: 7-Step Self-Repair & Before/After Performance Optimization Record.
 */
@Entity(tableName = "phase36_optimization_repairs")
data class SelfEvolvingOptimizationRepairEntity(
    @PrimaryKey val recordId: String,
    val recordType: String, // SELF_REPAIR, SELF_OPTIMIZATION
    val targetArea: String,
    val capturedErrorOrBottleneck: String,
    val rootCauseAnalysis: String,
    val proposedFixSummary: String,
    val beforeMetricLabel: String,
    val afterMetricLabel: String,
    val isolatedTestResult: String, // NOT_RUN, PASSED_ISOLATED, FAILED_ISOLATED
    val repairStepIndex: Int, // 1..7
    val requiresOwnerApproval: Boolean = true,
    val ownerApprovalId: String? = null,
    val status: String, // PROPOSED, AWAITING_OWNER, APPROVED, ROLLED_BACK
    val updatedAt: Long
)
