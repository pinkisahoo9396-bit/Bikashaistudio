package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 35: Supreme Mayavi Cinema Intelligence — 46 Specialized Cinema AI Agents across Divisions A–F.
 */
@Entity(tableName = "phase35_cinema_agents")
data class MayaviCinemaAgentEntity(
    @PrimaryKey val agentId: String,
    val divisionCode: String, // A, B, C, D, E, F
    val divisionName: String,
    val agentName: String,
    val responsibilitySummary: String,
    val linkedEngineNumber: Int?,
    val status: String, // READY, RUNNING, NEEDS_REVISION, PAUSED
    val readinessTier: String, // LOCAL_ENGINE_ACTIVE, HYBRID_GEMINI_READY, REQUIRES_EXTERNAL_API, REQUIRES_PAID_GPU
    val tasksCompletedCount: Int = 0,
    val revisionsRequestedCount: Int = 0,
    val conflictsDetectedCount: Int = 0,
    val lastOutputSummary: String = "",
    val updatedAt: Long
)

/**
 * Phase 35: Unified 18-Stage One-Click Full Movie Production Session.
 */
@Entity(tableName = "phase35_production_sessions")
data class MayaviProductionSessionEntity(
    @PrimaryKey val sessionId: String,
    val title: String,
    val userIdeaPrompt: String,
    val productionType: String, // HOLLYWOOD_FILM, BOLLYWOOD_FILM, SHORT_FILM, FEATURE_FILM, MUSIC_VIDEO, SONG, ANIMATED_FILM, TRAILER, COMMERCIAL_VIDEO, DOCUMENTARY
    val languageCode: String, // hi, en, or, etc.
    val languageDisplayName: String,
    val operatingMode: String, // MANUAL, SUPERVISED, AUTONOMOUS
    val currentStageIndex: Int,
    val currentStageCode: String,
    val completedStagesCount: Int,
    val totalStagesCount: Int = 18,
    val characterDnaSummaryJson: String,
    val characterConsistencyHonestyNote: String,
    val qcScorePercent: Int,
    val qcChecksSummaryJson: String,
    val exportStatus: String, // PLAN_READY, LOCAL_ASSEMBLY_READY, REQUIRES_GPU_RENDER, BLOCKED_AWAITING_OWNER
    val requiresOwnerApproval: Boolean = false,
    val ownerApprovalId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 35: Per-stage machine-readable agent output, dependency tracking, revisions, and conflict flags.
 */
@Entity(tableName = "phase35_stage_runs")
data class MayaviAgentStageRunEntity(
    @PrimaryKey val stageRunId: String,
    val sessionId: String,
    val stageIndex: Int,
    val stageCode: String,
    val stageDisplayName: String,
    val assignedAgentId: String,
    val assignedAgentName: String,
    val dependsOnStageCode: String?,
    val status: String, // PENDING, COMPLETED_LOCAL, REQUIRES_EXTERNAL_COMPUTE, NEEDS_REVISION, FAILED
    val executionProvenance: String, // REAL_LOCAL_ORCHESTRATION, SIMULATED_MEDIA_PLACEHOLDER, REQUIRES_PAID_GPU
    val retryCount: Int = 0,
    val conflictDetected: Boolean = false,
    val revisionRequestNote: String? = null,
    val structuredOutputJson: String,
    val updatedAt: Long
)

/**
 * Phase 35: Independent Video Software Modules (SW-01..SW-09) & BIKASH VISION VIDEO MODEL (BVM-01..BVM-04) Roadmap.
 */
@Entity(tableName = "phase35_video_software_modules")
data class MayaviVideoSoftwareModuleEntity(
    @PrimaryKey val moduleId: String,
    val moduleCode: String,
    val displayName: String,
    val category: String, // INDEPENDENT_SOFTWARE, BVM_ROADMAP
    val architectureSummary: String,
    val implementationStatus: String,
    val objectiveMetricLabel: String,
    val requiresCommercialApi: Boolean = false,
    val isProprietaryModelTrained: Boolean = false,
    val isProprietaryModelDeployed: Boolean = false,
    val updatedAt: Long
)
