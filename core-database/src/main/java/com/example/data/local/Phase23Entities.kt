package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 23 ENTITIES: Real AI Video Generation Engine, Persistent Job Queue,
// Video Asset Vault, Character-to-Clip Reference Mappings, and Backend Config
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * Persistent video generation job record.
 * - [queuePosition] and [progressPercent] remain NULL unless explicitly returned by the provider.
 * - [status] strictly uses the 7 honest VideoJobStatus states:
 *   QUEUED, SUBMITTED, PROCESSING, COMPLETED, FAILED, CANCELLED, UNKNOWN.
 */
@Entity(tableName = "phase23_video_jobs")
data class VideoGenerationJobEntity(
    @PrimaryKey val jobId: String,
    val projectId: String,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val providerId: String,
    val modelId: String,
    val generationKind: String, // TEXT_TO_VIDEO, IMAGE_TO_VIDEO, SCENE_TO_VIDEO
    val providerJobId: String? = null,
    val idempotencyKey: String,
    val promptVersion: Int = 1,
    val sceneDescription: String = "",
    val detailedPrompt: String,
    val compiledPrompt: String,
    val visualStyle: String = "Cinematic 35mm Film",
    val aspectRatio: String = "16:9",
    val durationSeconds: Int = 5,
    val resolution: String = "720p",
    val frameRate: Int? = null,
    val negativePrompt: String? = null,
    val lighting: String = "",
    val motionIntensity: String = "MEDIUM",
    val cameraControlsJson: String = "[]",
    val startingImageUri: String? = null,
    val sceneImageUri: String? = null,
    val motionPrompt: String = "",
    val subjectMovement: String = "",
    val environmentalMovement: String = "",
    val characterIdsJson: String = "[]",
    val characterReferencesJson: String = "[]",
    val userApprovedPaidGeneration: Boolean = false,
    val estimatedCostUsd: Double? = null,
    val status: String = "QUEUED",
    val queuePosition: Int? = null,
    val progressPercent: Int? = null,
    val retryCount: Int = 0,
    val outputVideoAssetId: String? = null,
    val remoteVideoUrl: String? = null,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Verified local video clip stored in the Asset Vault.
 * Only created after real provider output is downloaded and verified as a genuine ISO-BMFF MP4 file.
 */
@Entity(tableName = "phase23_video_assets")
data class VideoAssetVaultEntity(
    @PrimaryKey val assetId: String,
    val projectId: String,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val jobId: String,
    val title: String,
    val filePath: String,
    val thumbnailPath: String? = null,
    val remoteSourceUrl: String? = null,
    val providerId: String,
    val modelId: String,
    val generationKind: String,
    val durationSeconds: Int,
    val resolution: String,
    val aspectRatio: String,
    val fileSizeBytes: Long,
    val promptVersion: Int = 1,
    val compiledPrompt: String,
    val characterIdsJson: String = "[]",
    val characterReferenceMappingJson: String = "[]",
    val approvalStatus: String = "PENDING_REVIEW", // PENDING_REVIEW, APPROVED, REJECTED
    val isAddedToTimeline: Boolean = false,
    val versionNumber: Int = 1,
    val parentAssetId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Explicit Character DNA -> Generated Video Clip mapping for scene continuity audit and traceability.
 */
@Entity(tableName = "phase23_character_clip_mappings")
data class CharacterClipMappingEntity(
    @PrimaryKey val mappingId: String,
    val projectId: String,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val jobId: String,
    val videoAssetId: String? = null,
    val characterId: String,
    val characterName: String,
    val approvedReferenceImageUri: String? = null,
    val appearanceSnapshot: String = "",
    val costumeSnapshot: String = "",
    val sceneAppearanceSnapshot: String = "",
    val providerId: String,
    val modelId: String,
    val passedAsImageReference: Boolean = false,
    val consistencyDisclosure: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Trusted HTTPS video backend configuration persisted locally.
 * Zero third-party API secrets are ever stored here or in the Android client.
 */
@Entity(tableName = "phase23_backend_config")
data class VideoBackendConfigEntity(
    @PrimaryKey val configId: String = "DEFAULT",
    val backendBaseUrl: String = "",
    val requireFirebaseAuth: Boolean = true,
    val requireAppCheck: Boolean = true,
    val rateLimitPerMinute: Int = 10,
    val updatedAt: Long = System.currentTimeMillis()
)
