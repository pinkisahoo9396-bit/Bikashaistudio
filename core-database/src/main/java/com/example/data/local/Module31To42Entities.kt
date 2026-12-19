package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * MODULES 31–42 — AUTONOMOUS SELF-DEVELOPING COMPANY & SUPREME REALITY DASHBOARD ENTITIES (DB v38).
 * Strictly additive: preserves all existing Modules 1–30, Room v5–v37 migrations, and MISS U TOO X isolation.
 */

@Entity(
    tableName = "m31_self_dev_tasks",
    indices = [
        Index(value = ["dedupKey"], unique = true),
        Index(value = ["status"]),
        Index(value = ["priorityScore"])
    ]
)
data class M31SelfDevTaskEntity(
    @PrimaryKey val taskId: String,
    val dedupKey: String,
    val discoveryCategory: String,
    val title: String,
    val description: String,
    val affectedModule: String,
    val priorityScore: Int,
    val feasibilityScore: Int,
    val estimatedCostInr: Double,
    val riskLevel: String,
    val ownerActionRequired: Boolean,
    val ownerActionReasonHindi: String,
    val status: String,
    val retryCount: Int,
    val maxRetries: Int,
    val assignedSweAgentCode: String,
    val branchProposalName: String,
    val rollbackTag: String,
    val lastError: String?,
    val verificationEvidence: String,
    val discoveredAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "m32_problem_solving_runs",
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["verdictStatus"])
    ]
)
data class M32ProblemSolvingRunEntity(
    @PrimaryKey val runId: String,
    val taskId: String,
    val title: String,
    val currentStep: String,
    val completedStepsCsv: String,
    val rootCauseSummary: String,
    val researchFindings: String,
    val isolatedBranchName: String,
    val beforeMetricLabel: String,
    val beforeMetricValue: Double,
    val afterMetricLabel: String,
    val afterMetricValue: Double,
    val regressionTestsPassed: Boolean,
    val rolledBackOnFailure: Boolean,
    val retryAttempt: Int,
    val maxRetries: Int,
    val retryExhausted: Boolean,
    val verdictStatus: String,
    val executionEvidence: String,
    val startedAt: Long,
    val completedAt: Long
)

@Entity(
    tableName = "m33_improvement_records",
    indices = [
        Index(value = ["domainCode"]),
        Index(value = ["recordedAt"])
    ]
)
data class M33ImprovementRecordEntity(
    @PrimaryKey val recordId: String,
    val domainCode: String,
    val domainTitle: String,
    val improvementLayer: String,
    val claimsModelWeightLearning: Boolean,
    val targetSystem: String,
    val kpiName: String,
    val beforeKpiValue: Double,
    val afterKpiValue: Double,
    val kpiDelta: Double,
    val verificationStatus: String,
    val evidenceDetail: String,
    val recordedAt: Long
)

@Entity(
    tableName = "m34_tech_discoveries",
    indices = [
        Index(value = ["techKey"], unique = true),
        Index(value = ["category"])
    ]
)
data class M34TechDiscoveryEntity(
    @PrimaryKey val discoveryId: String,
    val techKey: String,
    val category: String,
    val name: String,
    val sourceOrLicense: String,
    val commercialRightsSummary: String,
    val minVramMb: Int,
    val estimatedCostInr: Double,
    val compatibilityScore: Int,
    val securityCleared: Boolean,
    val adoptionDecision: String,
    val realityStatus: String,
    val evidenceNotes: String,
    val evaluatedAt: Long
)

@Entity(
    tableName = "m35_resource_snapshots",
    indices = [Index(value = ["capturedAt"])]
)
data class M35ResourceSnapshotEntity(
    @PrimaryKey val snapshotId: String,
    val environmentLabel: String,
    val cpuCoresAvailable: Int,
    val jvmHeapUsedMb: Long,
    val jvmHeapMaxMb: Long,
    val internalStorageFreeMb: Long,
    val networkOnline: Boolean,
    val gpuWorkerConfigured: Boolean,
    val gpuHardwareDetected: Boolean,
    val gpuVramFreeMb: Int,
    val workerHealthStatus: String,
    val actualSpentInr: Double,
    val budgetCapInr: Double,
    val fallbackRecommendation: String,
    val capturedAt: Long
)

@Entity(
    tableName = "m36_software_eng_agents",
    indices = [Index(value = ["agentNumber"], unique = true)]
)
data class M36SoftwareEngAgentEntity(
    @PrimaryKey val agentCode: String,
    val agentNumber: Int,
    val agentTitle: String,
    val domainFocus: String,
    val linkedBrainDepartment: String,
    val lockedScopeModule: String?,
    val currentTaskId: String?,
    val status: String,
    val tasksCompletedCount: Int,
    val sharedMemoryKey: String,
    val lastActionSummary: String,
    val updatedAt: Long
)

@Entity(
    tableName = "m41_continuous_cycles",
    indices = [Index(value = ["cycleNumber"]), Index(value = ["startedAt"])]
)
data class M41ContinuousCycleRunEntity(
    @PrimaryKey val cycleId: String,
    val cycleNumber: Int,
    val triggerSource: String,
    val currentStage: String,
    val completedStagesCsv: String,
    val problemsDiscoveredCount: Int,
    val autoRepairsCompletedCount: Int,
    val autoRepairsRolledBackCount: Int,
    val ownerActionsPausedCount: Int,
    val cycleStatus: String,
    val actualCostInr: Double,
    val summaryHindi: String,
    val startedAt: Long,
    val finishedAt: Long
)
