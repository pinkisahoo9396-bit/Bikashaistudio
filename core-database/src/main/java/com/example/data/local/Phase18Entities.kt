package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Phase 18 Room Entities — Supreme VFX, CGI, Special Effects & Cinematic Visual Effects Engine.
 * Schema Version: 12 (MIGRATION_11_12).
 */

@Entity(tableName = "phase18_vfx_assets")
data class VfxAssetEntity(
    @PrimaryKey val assetId: String = "vfx-asset-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int? = null,
    val libraryCategory: String, // FIRE, SMOKE, EXPLOSION, WEATHER, ENERGY, MAGIC, SCI_FI, CGI_3D, CUSTOM_USER
    val presetCode: String,
    val title: String,
    val description: String,
    val assetKind: String, // SPECIAL_FX_OVERLAY, CGI_3D_PREP, COMPOSITING_RENDER, CUSTOM_USER_ASSET
    val filePath: String = "",
    val previewThumbnailPath: String = "",
    val format: String = "PNG_RGBA",
    val width: Int = 1280,
    val height: Int = 720,
    val durationMs: Long = 3000L,
    val isFavorite: Boolean = false,
    val isApproved: Boolean = false,
    val isOriginalPreserved: Boolean = true,
    val providerId: String = "local-android-compositor",
    val licenseNotes: String = "Locally synthesized on-device overlay or user-imported asset.",
    val versionNumber: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_cgi_assets")
data class Cgi3dAssetEntity(
    @PrimaryKey val cgiId: String = "cgi-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val assetType: String, // CHARACTER_3D, ENVIRONMENT_3D, VEHICLE, BUILDING, CREATURE, WEAPON_PROP, ANIMATION_3D, LIGHTING_SHADOW
    val title: String,
    val description: String,
    val supportedImportFormat: String = "PNG_RGBA_TURNTABLE", // Only local raster/normal card vs unconfigured GLB/OBJ/FBX/BLEND
    val previewRasterPath: String = "",
    val externalSourceUri: String = "",
    val lightingRigNote: String = "3-point cinematic key/rim matching scene warmth",
    val polyBudgetNote: String = "Local 2.5D card preview active; mesh export requires Blender/Cloud 3D worker",
    val colorPaletteHex: String = "#FFD700,#00E5FF,#1A1A22",
    val pipelineSupportStatus: String = "LOCAL_PREVIEW_READY", // LOCAL_PREVIEW_READY, REQUIRES_BLENDER_BACKEND
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_layers")
data class VfxCompositeLayerEntity(
    @PrimaryKey val layerId: String = "layer-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val layerName: String,
    val layerRole: String, // ORIGINAL_VIDEO, BACKGROUND, VFX_OVERLAY, FOREGROUND, CGI_PASS
    val assetId: String? = null,
    val sourcePath: String = "",
    val zOrder: Int = 0,
    val opacity: Float = 0.85f,
    val offsetXNorm: Float = 0.0f, // -1.0 to 1.0 normalized shift
    val offsetYNorm: Float = 0.0f, // -1.0 to 1.0 normalized shift
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0.0f,
    val blendMode: String = "ALPHA", // NORMAL, ADD_SCREEN, MULTIPLY, ALPHA
    val maskShape: String = "NONE", // NONE, RADIAL_VIGNETTE, RECT_MASK
    val maskFeather: Float = 0.25f,
    val chromaKeyEnabled: Boolean = false,
    val chromaKeyColorHex: String = "#00FF00",
    val chromaKeyTolerance: Float = 0.28f,
    val exposureAdjust: Float = 0.0f, // -1.0 to +1.0
    val contrastAdjust: Float = 1.0f, // 0.5 to 2.0
    val saturationAdjust: Float = 1.0f, // 0.0 to 2.0
    val tempAdjust: Float = 0.0f, // -1.0 to +1.0
    val motionTrackingEnabled: Boolean = false, // Strictly gated unless external tracker configured
    val rotoscopingEnabled: Boolean = false, // Strictly gated unless external roto backend configured
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_timeline_items")
data class VfxTimelineItemEntity(
    @PrimaryKey val itemId: String = "vfxtl-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val layerIndex: Int = 0,
    val effectCode: String,
    val effectTitle: String,
    val category: String,
    val assetId: String? = null,
    val filePath: String = "",
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 3000L,
    val durationMs: Long = 3000L,
    val keyframesJson: String = "",
    val effectDirection: String = "LEFT_TO_RIGHT",
    val colorPaletteTag: String = "#FFD700",
    val isApproved: Boolean = false,
    val versionNumber: Int = 1,
    val undoSnapshotJson: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_versions")
data class VfxTimelineVersionEntity(
    @PrimaryKey val versionId: String = "vfxver-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val versionNumber: Int = 1,
    val actionType: String, // ADD, EDIT, DUPLICATE, REPLACE, KEYFRAME, DIRECTOR_APPLY
    val snapshotLabel: String,
    val timelineSnapshotJson: String,
    val isUndone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_scene_vfx_recommendations")
data class SceneVfxRecommendationEntity(
    @PrimaryKey val recId: String = "vfxrec-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val recommendedEffectCode: String,
    val recommendedEffectName: String,
    val category: String,
    val rationale: String,
    val continuityNotes: String,
    val effectDirection: String = "CENTER_OUTWARD",
    val matchingPaletteHex: String = "#FFA726",
    val suggestedStartMs: Long = 0L,
    val suggestedDurationMs: Long = 3000L,
    val status: String = "PENDING", // PENDING, APPROVED, MODIFIED, REJECTED
    val modifiedNotes: String = "",
    val connectedEnginesSummary: String = "Storyboard+CharacterDNA+Continuity+Audio",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_render_jobs")
data class VfxRenderJobEntity(
    @PrimaryKey val jobId: String = "vfxjob-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val jobTitle: String,
    val providerId: String = "local-android-compositor",
    val targetResolution: String = "1280x720",
    val targetFps: Int = 24,
    val executionMode: String = "LOCAL_ANDROID_COMPOSITOR", // LOCAL_ANDROID_COMPOSITOR, CLOUD_RENDER_UNCONFIGURED
    val progressPercent: Int = 0,
    val status: String = "QUEUED", // QUEUED, PROCESSING, COMPLETED, FAILED, CANCELLED, API_NOT_CONFIGURED
    val outputFilePath: String = "",
    val outputFormat: String = "PNG_COMPOSITE",
    val fileSizeBytes: Long = 0L,
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_qc_reports")
data class VfxQcReportEntity(
    @PrimaryKey val qcId: String = "vfxqc-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val overallStatus: String, // READY, WARNING, BLOCKED
    val checksJson: String,
    val warningsJson: String,
    val recommendationsJson: String,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase18_vfx_providers")
data class VfxProviderStatusEntity(
    @PrimaryKey val providerId: String,
    val displayName: String,
    val providerType: String, // AI_VIDEO_VFX, AI_IMAGE, BLENDER_3D, FFMPEG_COMPOSITOR, CLOUD_RENDER, LOCAL_COMPOSITOR
    val capabilitiesJson: String,
    val status: String, // CONNECTED, NOT_CONFIGURED, PROCESSING, FAILED, COMPLETED
    val configDetail: String,
    val lastTestedAt: Long? = null,
    val lastTestResult: String = "Not tested",
    val requiresBackendCredentials: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
