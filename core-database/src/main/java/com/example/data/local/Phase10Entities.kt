package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phase10_production_plans")
data class ProductionPlanEntity(
    @PrimaryKey val projectId: String,
    val movieTitle: String,
    val concept: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val visualStyle: String,
    val preferredProviderId: String,
    val outputQuality: String,
    val logline: String,
    val synopsis: String,
    val totalScenes: Int,
    val planJson: String,
    val status: String, // DRAFT, PENDING_APPROVAL, APPROVED, LOCKED, REJECTED
    val isLocked: Boolean = false,
    val estimatedCostUsd: Double = 0.0,
    val pricingDisclosed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase10_production_tasks")
data class ProductionTaskEntity(
    @PrimaryKey val taskId: String,
    val projectId: String,
    val stageOrder: Int,
    val sceneNumber: Int? = null,
    val taskType: String,
    val title: String,
    val dependsOnTaskIds: String = "", // Comma-separated parent taskIds
    val priority: Int = 50,
    val status: String = "PENDING", // PENDING, BLOCKED, READY, RUNNING, WAITING_APPROVAL, COMPLETED, FAILED, PAUSED, CANCELLED
    val retryCount: Int = 0,
    val maxRetries: Int = 2,
    val providerId: String? = null,
    val payloadHash: String = "",
    val checkpointRequired: Boolean = false,
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val errorMessage: String? = null,
    val outputSummary: String? = null,
    val outputArtifactId: String? = null,
    val estimatedCostUsd: Double = 0.0,
    val rateLimitResetAtMs: Long = 0L,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase10_scene_operations",
    primaryKeys = ["projectId", "sceneNumber", "operationIndex"]
)
data class SceneOperationStateEntity(
    val projectId: String,
    val sceneNumber: Int,
    val operationIndex: Int, // 1..13
    val operationName: String,
    val status: String = "PENDING", // PENDING, RUNNING, WAITING_APPROVAL, COMPLETED, FAILED, LOCKED, SKIPPED
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val providerId: String? = null,
    val outputSummary: String = "",
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase10_shot_selections",
    primaryKeys = ["projectId", "sceneNumber", "shotNumber"]
)
data class SceneShotSelectionEntity(
    val projectId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val shotType: String, // ESTABLISHING, WIDE, MEDIUM, CLOSE_UP, EXTREME_CLOSE_UP, OVER_THE_SHOULDER, TRACKING, POV, REACTION, INSERT
    val lensSpec: String,
    val cameraMovement: String,
    val lightingNotes: String,
    val dramaticJustification: String,
    val pacingSeconds: Int,
    val emotionalBeat: String,
    val visualContinuityNote: String,
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase10_creative_approvals",
    primaryKeys = ["projectId", "assetCategory", "assetKey"]
)
data class CreativeAssetApprovalEntity(
    val projectId: String,
    val assetCategory: String, // SCREENPLAY, CHARACTER_APPEARANCE, SCENE_VISUAL, DIALOGUE, MUSIC, VIDEO_CLIP, FINAL_EDIT, MOVIE_EXPORT
    val assetKey: String,
    val approvalStatus: String, // DRAFT, APPROVED, REJECTED, LOCKED
    val isLocked: Boolean = false,
    val revisionNumber: Int = 1,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase10_production_reports")
data class ProductionReportEntity(
    @PrimaryKey val projectId: String,
    val reportJson: String,
    val overallQcStatus: String, // READY, WARNING, BLOCKED
    val generatedAt: Long = System.currentTimeMillis()
)
