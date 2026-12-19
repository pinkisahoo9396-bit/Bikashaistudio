package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 25: Master One-Click Full Movie Production Orchestrator job entity.
 * Persists user blueprint, hero/heroine/villain profiles, workflow execution state,
 * pause/resume flags, idempotency fingerprint, and verified budget/cost tracking.
 */
@Entity(tableName = "phase25_production_jobs")
data class Phase25ProductionJobEntity(
    @PrimaryKey val jobId: String,
    val projectId: String,
    val idempotencyKey: String,
    val movieTitle: String,
    val genre: String,
    val language: String, // Hindi, English, Odia
    val targetDurationMinutes: Int,
    val storyConcept: String,
    val visualStyle: String,
    val cinematicQuality: String,
    val aspectRatio: String,
    val targetFps: Int,
    val heroProfileJson: String,
    val heroineProfileJson: String,
    val villainProfileJson: String,
    val characterRefUrisJson: String,
    val overallStatus: String, // OrchestratorStepStatus name
    val isPaused: Boolean,
    val isCancelled: Boolean,
    val currentStepNumber: Int,
    val approvedBudgetUsd: Double?,
    val verifiedEstimatedCostUsd: Double?,
    val actualRecordedCostUsd: Double?,
    val paidServicesApproved: Boolean,
    val activeWorkRequestId: String?,
    val lastError: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 25: Individual status & persistence for each of the 20 Master Production Workflow steps.
 */
@Entity(tableName = "phase25_step_states")
data class Phase25StepStateEntity(
    @PrimaryKey val stepRecordId: String, // "${jobId}_step_${stepNumber}"
    val jobId: String,
    val projectId: String,
    val stepNumber: Int, // 1..20
    val stepKey: String,
    val title: String,
    val engineNumber: Int,
    val dependenciesCsv: String,
    val providerId: String,
    val capabilityDomain: String,
    val status: String, // NOT_STARTED, READY, RUNNING, COMPLETED, FAILED, BLOCKED, API_NOT_CONFIGURED, WAITING_FOR_APPROVAL
    val progressPercent: Int,
    val retryCount: Int,
    val maxRetries: Int,
    val isRetryable: Boolean,
    val requiresApproval: Boolean,
    val isApproved: Boolean,
    val approvalAssetCategory: String?,
    val outputSummary: String,
    val outputAssetIdsJson: String,
    val errorMessage: String?,
    val startedAt: Long?,
    val completedAt: Long?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 25: Scene-by-Scene Production Manager tracking per-scene asset & engine readiness.
 */
@Entity(tableName = "phase25_scene_matrix")
data class Phase25SceneMatrixEntity(
    @PrimaryKey val sceneMatrixId: String, // "${jobId}_scene_${sceneNumber}"
    val jobId: String,
    val projectId: String,
    val sceneNumber: Int,
    val sceneTitle: String,
    val sceneDescription: String,
    val characterListCsv: String,
    val dialogueSummary: String,
    val cameraDirection: String,
    val imageStatus: String,
    val videoStatus: String,
    val voiceStatus: String,
    val musicStatus: String,
    val vfxStatus: String,
    val finalSceneStatus: String,
    val isApproved: Boolean,
    val linkedVideoAssetId: String?,
    val linkedAudioClipIdsCsv: String,
    val lastError: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 25: Persistent task history & diagnostic timeline for every transition and recovery event.
 */
@Entity(tableName = "phase25_task_history")
data class Phase25TaskHistoryEntity(
    @PrimaryKey val eventId: String,
    val jobId: String,
    val projectId: String,
    val stepNumber: Int?,
    val sceneNumber: Int?,
    val eventType: String, // CREATED, STARTED, COMPLETED, FAILED, PAUSED, RESUMED, CANCELLED, RETRIED, APPROVED, RECOVERED, BLOCKED, API_UNCONFIGURED
    val previousStatus: String?,
    val newStatus: String,
    val providerId: String?,
    val message: String,
    val errorDetail: String?,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 25: Explicit user cost approval & budget ledger for paid AI services.
 */
@Entity(tableName = "phase25_cost_approvals")
data class Phase25CostApprovalEntity(
    @PrimaryKey val approvalId: String,
    val jobId: String,
    val projectId: String,
    val stepNumber: Int?,
    val providerId: String,
    val operationName: String,
    val isPricingVerified: Boolean,
    val verifiedEstimatedCostUsd: Double?,
    val pricingDisclosure: String,
    val approvedBudgetUsd: Double?,
    val actualChargeUsd: Double?,
    val decision: String, // PENDING, APPROVED, CANCELLED
    val approvedAt: Long?,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 25: Editable AI Film Director suggestions per scene with explicit user approval gate.
 */
@Entity(tableName = "phase25_director_suggestions")
data class Phase25DirectorSuggestionEntity(
    @PrimaryKey val suggestionId: String, // "${jobId}_dir_scene_${sceneNumber}"
    val jobId: String,
    val projectId: String,
    val sceneNumber: Int,
    val sceneObjective: String,
    val cameraAngles: String,
    val shotDurationSeconds: Int,
    val visualStyleRecommendation: String,
    val characterContinuityNotes: String,
    val transitionSuggestion: String,
    val productionInstructions: String,
    val approvalStatus: String, // PENDING_REVIEW, EDITED_DRAFT, APPROVED, REJECTED
    val replacesApprovedAsset: Boolean,
    val aiSource: String,
    val updatedAt: Long = System.currentTimeMillis()
)
