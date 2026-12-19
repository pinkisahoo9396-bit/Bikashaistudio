package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 15 ENTITIES: Supreme Story-to-Full-Movie Automation Engine
// ═══════════════════════════════════════════════════════════════════════════════

@Entity(tableName = "phase15_movie_workflows")
data class MovieAutomationWorkflowEntity(
    @PrimaryKey val projectId: String,
    val movieTitle: String,
    val storyConcept: String,
    val genre: String,
    val language: String, // Hindi, English, Odia
    val targetDurationMinutes: Int,
    val visualStyle: String,
    val selectedCharacterIdsJson: String,
    val referenceImageUrisJson: String,
    val preferredImageProviderId: String,
    val preferredVideoProviderId: String,
    val targetOutputQuality: String,
    val includeNarration: Boolean = false,
    val aspectRatio: String = "16:9",
    val fps: Int = 24,
    val advancedSettingsJson: String = "{}",
    val currentStage: String = "WIZARD",
    val executionStatus: String = "DRAFT", // DRAFT, RUNNING, PAUSED, COMPLETED, FAILED, BLOCKED, CANCELLED
    val paidGenerationApproved: Boolean = false,
    val estimatedCredits: Int = 0,
    val totalScenesPlanned: Int = 0,
    val completedScenesCount: Int = 0,
    val statusMessage: String = "Project initialized in Movie Creation Wizard.",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase15_story_versions")
data class StoryVersionHistoryEntity(
    @PrimaryKey val versionId: String,
    val projectId: String,
    val versionNumber: Int,
    val logline: String,
    val completeSynopsis: String,
    val mainPlot: String,
    val subplotsJson: String,
    val characterArcsJson: String,
    val openingSequence: String,
    val turningPointsJson: String,
    val climax: String,
    val ending: String,
    val aiSource: String,
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val editorNotes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase15_screenplay_versions")
data class ScreenplayVersionSnapshotEntity(
    @PrimaryKey val versionId: String,
    val projectId: String,
    val versionNumber: Int,
    val language: String,
    val sceneCount: Int,
    val totalEstimatedSeconds: Int,
    val scenesSnapshotJson: String,
    val aiSource: String,
    val isApproved: Boolean = false,
    val changeNotes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase15_scene_breakdowns",
    primaryKeys = ["projectId", "sceneNumber"]
)
data class SceneProductionBreakdownEntity(
    val projectId: String,
    val sceneNumber: Int,
    val sceneHeading: String,
    val sceneObjective: String,
    val characterListJson: String,
    val location: String,
    val actionSequence: String,
    val dialogueLinesJson: String,
    val shotListSummary: String,
    val requiredImagesCount: Int,
    val requiredVideoClipsCount: Int,
    val requiredVoiceAssetsCount: Int,
    val soundEffectsRequired: String,
    val musicRequirements: String,
    val continuityRequirements: String,
    val plannedDurationSeconds: Int,
    val assembledDurationSeconds: Int = 0,
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase15_scene_job_matrix",
    primaryKeys = ["projectId", "sceneNumber", "stepNumber"]
)
data class SceneProductionJobMatrixEntity(
    val projectId: String,
    val sceneNumber: Int,
    val stepNumber: Int, // 1..16
    val stepName: String,
    val engineName: String,
    val status: String, // PENDING, RUNNING, COMPLETED, PAUSED, FAILED, API_NOT_CONFIGURED, BLOCKED, CANCELLED
    val payloadHash: String,
    val providerId: String = "",
    val outputAssetId: String? = null,
    val details: String = "",
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase15_audio_cues")
data class AudioProductionCueEntity(
    @PrimaryKey val cueId: String,
    val projectId: String,
    val sceneNumber: Int?, // null for movie-wide BGM/master score
    val cueType: String, // DIALOGUE, NARRATION, BGM, SFX, AMBIENT, TRANSITION
    val language: String,
    val speakerCharacterId: String? = null,
    val speakerName: String = "",
    val textOrPrompt: String,
    val providerId: String,
    val providerStatus: String, // LOCAL_ANDROID_TTS_READY, API_NOT_CONFIGURED, GENERATED, BLOCKED
    val audioFileUri: String? = null,
    val volumeGain: Float = 0.85f,
    val startOffsetMs: Long = 0L,
    val durationMs: Long = 3500L,
    val isOptionalNarration: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase15_movie_exports")
data class MovieExportRecordEntity(
    @PrimaryKey val exportId: String,
    val projectId: String,
    val outputFileName: String,
    val outputFilePath: String?,
    val requestedResolution: String,
    val actualResolution: String,
    val fps: Int,
    val aspectRatio: String,
    val colorGradingPreset: String,
    val includeSubtitles: Boolean,
    val exportStatus: String, // PENDING, ENCODING, COMPLETED, BLOCKED, FAILED
    val progressPercent: Int = 0,
    val fileSizeBytes: Long = 0L,
    val verifiedRealMp4: Boolean = false,
    val durationMs: Long = 0L,
    val qcStatus: String = "WARNING", // READY, WARNING, BLOCKED
    val blockerOrFailureReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
