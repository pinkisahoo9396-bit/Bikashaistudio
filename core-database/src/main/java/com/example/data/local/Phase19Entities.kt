package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Phase 19 Room Entities — Supreme Automatic Film Editor, AI Director Editing
 * & Professional Cinematic Post-Production Engine.
 * Schema Version: 13 (MIGRATION_12_13).
 */

@Entity(tableName = "phase19_clip_metadata")
data class Phase19ClipMetadataEntity(
    @PrimaryKey val clipId: String,
    val projectId: String,
    val sceneNumber: Int = 1,
    val shotNumber: Int = 1,
    val characterNamesCsv: String = "",
    val assetType: String = "VIDEO", // VIDEO, IMAGE_KEYFRAME, DIALOGUE, VOICEOVER, MUSIC, SFX, VFX, SUBTITLE, TITLE_CARD
    val generationVersion: Int = 1,
    val transitionType: String = "CROSS_DISSOLVE",
    val transitionDurationMs: Long = 600L,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val audioSyncOffsetMs: Long = 0L,
    val isUserApproved: Boolean = false,
    val isLocked: Boolean = false,
    val isMissingSource: Boolean = false,
    val sourceStatusDetail: String = "UNVERIFIED",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_edit_versions")
data class FilmEditVersionEntity(
    @PrimaryKey val versionId: String = "editver-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val versionType: String = "DRAFT_EDIT", // DRAFT_EDIT, DIRECTORS_CUT, FINAL_CUT, ALTERNATE_CUT
    val versionNumber: Int = 1,
    val label: String,
    val actionType: String, // SNAPSHOT, REORDER, TRIM, SPLIT, MOVE, DUPLICATE, DELETE, REPLACE_SCENE, COLOR_GRADE, TRANSITION, DIRECTOR_APPLY, RESTORE
    val timelineSnapshotJson: String,
    val colorGradeSnapshotJson: String = "{}",
    val subtitlesSnapshotJson: String = "[]",
    val clipCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val isUndone: Boolean = false,
    val parentVersionId: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_subtitle_cues")
data class SubtitleCueEntity(
    @PrimaryKey val cueId: String = "sub-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val speakerName: String = "",
    val language: String = "Hindi", // Hindi, English, Odia
    val text: String,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 3000L,
    val fontFamily: String = "Sans", // Sans, Serif, Monospace, Display
    val fontSizeSp: Int = 18,
    val position: String = "BOTTOM", // BOTTOM, CENTER, TOP
    val textColorHex: String = "#FFD700",
    val bgColorHex: String = "#09090D",
    val bgOpacity: Float = 0.80f,
    val sourceType: String = "DIALOGUE_TEXT", // DIALOGUE_TEXT, USER_MANUAL, ASR_CLOUD
    val isBurnInEnabled: Boolean = true,
    val isApproved: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_color_grades")
data class EditColorGradeEntity(
    @PrimaryKey val gradeId: String, // "grade-$projectId-s$sceneNumber" (sceneNumber=0 -> Master Project)
    val projectId: String,
    val sceneNumber: Int = 0,
    val presetCode: String = "HOLLYWOOD_ACTION", // HOLLYWOOD_ACTION, DARK_THRILLER, HORROR, ROMANTIC_CINEMA, HISTORICAL_EPIC, FANTASY, DOCUMENTARY, NATURAL_REALISM
    val exposure: Float = 0.0f, // -2.0 to +2.0
    val contrast: Float = 1.15f, // 0.5 to 2.0
    val highlights: Float = 1.0f, // 0.5 to 1.5
    val shadows: Float = 1.0f, // 0.5 to 1.5
    val saturation: Float = 1.05f, // 0.0 to 2.0
    val temperature: Float = 0.08f, // -1.0 to +1.0
    val tint: Float = 0.0f, // -1.0 to +1.0
    val whiteBalanceKelvin: Int = 6500, // 2500 to 9500
    val lutName: String = "None (Matrix/Tone Curve)",
    val lutUri: String = "",
    val lutEngineStatus: String = "ON_DEVICE_COLOR_MATRIX_ONLY", // ON_DEVICE_COLOR_MATRIX_ONLY, CONFIGURED_3D_LUT, HARDWARE_SHADER_UNAVAILABLE
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_director_suggestions")
data class DirectorEditSuggestionEntity(
    @PrimaryKey val suggestionId: String = "dirrec-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val sceneNumber: Int = 1,
    val category: String, // SCENE_ORDER, SHOT_DURATION, TRANSITION, CAMERA_FRAMING, EMOTIONAL_PACING, ACTION_RHYTHM, DIALOGUE_SYNC, MUSIC_SFX_CUE, VFX_TIMING
    val title: String,
    val rationale: String,
    val recommendedValue: String,
    val targetClipId: String? = null,
    val payloadJson: String = "{}",
    val aiSource: String = "Rule + Screenplay Analyzer",
    val status: String = "PENDING", // PENDING, APPROVED, MODIFIED, REJECTED, SKIPPED_APPROVED_EDIT
    val userNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_continuity_reports")
data class StoryContinuityReportEntity(
    @PrimaryKey val reportId: String = "cont19-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val overallStatus: String, // PASS, WARNINGS, ISSUES_FOUND
    val totalChecks: Int = 9,
    val passedCount: Int = 0,
    val warningCount: Int = 0,
    val issueCount: Int = 0,
    val checksJson: String = "[]",
    val suggestedFixesJson: String = "[]",
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_assembly_jobs")
data class OneClickAssemblyJobEntity(
    @PrimaryKey val jobId: String = "asm19-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val versionType: String = "DRAFT_EDIT",
    val colorPresetCode: String = "HOLLYWOOD_ACTION",
    val subtitleLanguage: String = "Hindi",
    val targetResolution: String = "1080p",
    val targetFps: Int = 24,
    val currentStepNumber: Int = 0, // 0..16
    val totalSteps: Int = 16,
    val currentStepLabel: String = "Idle",
    val status: String = "IDLE", // IDLE, RUNNING, AWAITING_USER_APPROVAL, COMPLETED, FAILED, BLOCKED, CANCELLED
    val stepsStatusJson: String = "[]",
    val dependencySummary: String = "",
    val previewReady: Boolean = false,
    val userApprovedFinalRender: Boolean = false,
    val outputExportJobId: String? = null,
    val outputMp4Path: String? = null,
    val errorMessage: String = "",
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase19_render_jobs")
data class MasterRenderJobEntity(
    @PrimaryKey val jobId: String = "rnd19-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val versionId: String? = null,
    val movieTitle: String,
    val codecName: String = "H264_AVC",
    val containerFormat: String = "MP4",
    val requestedResolution: String = "1080p", // 720p, 1080p, 4K
    val actualResolution: String = "1920x1080",
    val sourceMaxResolution: String = "Unknown",
    val fps: Int = 24,
    val bitrateBps: Int = 8_000_000,
    val audioQuality: String = "AAC_192K", // AAC_192K, AAC_256K, WAV_SIDECAR
    val includeSubtitles: Boolean = true,
    val subtitleLanguage: String = "Hindi",
    val burnInSubtitles: Boolean = true,
    val exportSrtSidecar: Boolean = true,
    val destinationType: String = "APP_PRIVATE", // APP_PRIVATE, SHARED_MOVIES, CLOUD_WORKER
    val outputFileName: String,
    val outputFilePath: String = "",
    val sharedMediaUri: String = "",
    val srtFilePath: String = "",
    val mixedAudioPath: String = "",
    val durationMs: Long = 0L,
    val estimatedSizeBytes: Long = 0L,
    val actualFileSizeBytes: Long = 0L,
    val status: String = "QUEUED", // QUEUED, PREPARING, RENDERING, COMPLETED, FAILED, BLOCKED, CANCELLED
    val progressPercent: Int = 0,
    val stageMessage: String = "Queued",
    val recoveryActionHint: String = "",
    val billingAuditNote: String = "Local MediaCodec export (0 cloud credits)",
    val verifiedRealMp4: Boolean = false,
    val errorMessage: String = "",
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
