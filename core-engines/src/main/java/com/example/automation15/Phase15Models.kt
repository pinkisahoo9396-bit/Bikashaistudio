package com.example.automation15

import com.example.data.local.*
import com.example.director.VerifiedProviderStatus
import com.example.editor.ColorGradingPreset
import com.example.production13.ProductionResolutionOption

enum class MovieLanguage(val displayName: String, val isoCode: String) {
    HINDI("Hindi", "hi-IN"),
    ENGLISH("English", "en-US"),
    ODIA("Odia", "or-IN");

    companion object {
        fun fromString(raw: String): MovieLanguage {
            return entries.find {
                it.displayName.equals(raw.trim(), ignoreCase = true) ||
                    it.name.equals(raw.trim(), ignoreCase = true)
            } ?: ENGLISH
        }
    }
}

enum class AutomationWorkflowStage(val label: String, val orderIndex: Int) {
    WIZARD("Movie Creation Wizard", 1),
    STORY_DRAFT("Story Draft", 2),
    STORY_APPROVED("Story Approved", 3),
    SCREENPLAY_DRAFT("Screenplay Draft", 4),
    SCREENPLAY_APPROVED("Screenplay Approved", 5),
    BREAKDOWN_APPROVED("Scene Breakdown Approved", 6),
    STORYBOARD_APPROVED("Storyboard Approved", 7),
    CHARACTER_WORLD_PREP("Character & World Ready", 8),
    SCENE_PRODUCTION("Scene Production Running", 9),
    PAUSED("Production Paused", 10),
    AUDIO_PRODUCTION("Audio Production", 11),
    FILM_ASSEMBLY("Film Assembly", 12),
    QUALITY_CONTROL("Final Quality Control", 13),
    EXPORT_READY("Ready for MP4 Export", 14),
    COMPLETED("Movie Exported", 15),
    CANCELLED("Cancelled", 16)
}

enum class AutomationExecutionStatus(val label: String) {
    DRAFT("Draft"),
    RUNNING("Running"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    BLOCKED("Blocked"),
    CANCELLED("Cancelled")
}

enum class ScenePipelineStep(
    val stepNumber: Int,
    val title: String,
    val engineName: String
) {
    SCENE_BRIEFING(1, "Scene Briefing & Intent", "Supreme Director AI"),
    CHARACTER_IDENTITY_CHECK(2, "Character Identity & Refs", "Character Consistency AI"),
    WORLD_LOCATION_CHECK(3, "World & Location Consistency", "World Building Engine"),
    CINEMATOGRAPHY_PLAN(4, "Camera, Lens & Lighting Plan", "Cinematography Engine"),
    IMAGE_PROMPT_BUILD(5, "Keyframe Prompt Synthesis", "Storyboard Engine"),
    KEYFRAME_IMAGE_GEN(6, "Keyframe Image Generation", "AI Image Generator"),
    KEYFRAME_REALISM_QC(7, "Visual Realism & Defect Audit", "Realism Intelligence"),
    DURATION_CLIP_SPLIT(8, "Duration & Clip Split Plan", "Scene Duration Planner"),
    VIDEO_MOTION_SETUP(9, "Video Motion Prompt Setup", "Scene Generator"),
    VIDEO_CLIP_GEN(10, "AI Video Clip Generation", "AI Video Generator"),
    DIALOGUE_LANG_VERIFY(11, "Dialogue & Language Verify", "Dialogue AI"),
    VOICE_SYNTHESIS_CHECK(12, "Voice Synthesis / TTS Check", "Voice Generator"),
    LIP_SYNC_READINESS(13, "Lip-Sync Capability Check", "Lip Sync Engine"),
    AUDIO_STEM_MAPPING(14, "BGM, SFX & Ambience Mapping", "Music & Sound Design"),
    TIMELINE_CLIP_LINK(15, "Timeline Track Registration", "Automatic Film Editor"),
    SCENE_CONTINUITY_QC(16, "Scene Continuity & QC Gate", "Continuity Engine")
}

enum class MovieQcStatus(val label: String) {
    READY("READY"),
    WARNING("WARNING"),
    BLOCKED("BLOCKED")
}

data class AdvancedMovieSettings(
    val fps: Int = 24,
    val aspectRatio: String = "16:9",
    val targetSceneCountOverride: Int? = null,
    val dialogueTone: String = "Cinematic Dramatic",
    val includeNarration: Boolean = false,
    val enableLipSyncIfConfigured: Boolean = false,
    val colorGradingPreset: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val paidGenerationApproved: Boolean = false,
    val maxEstimatedCreditsCap: Int = 500,
    val requireCheckpointApproval: Boolean = true
)

data class MovieCreationWizardConfig(
    val projectId: String,
    val movieTitle: String,
    val storyConcept: String,
    val genre: String,
    val language: MovieLanguage = MovieLanguage.ENGLISH,
    val targetDurationMinutes: Int = 10,
    val visualStyle: String = "Photorealistic Cinema",
    val selectedCharacterIds: List<String> = emptyList(),
    val referenceImageUris: List<String> = emptyList(),
    val preferredImageProviderId: String = "gemini-image-services",
    val preferredVideoProviderId: String = "google-veo",
    val targetOutputQuality: ProductionResolutionOption = ProductionResolutionOption.RES_1080P,
    val advanced: AdvancedMovieSettings = AdvancedMovieSettings()
)

data class ProductionCostEstimate(
    val projectId: String,
    val isEstimateDisclaimer: String = "ESTIMATE ONLY — Actual provider credits, duration, and charges depend on live provider pricing and retry count.",
    val totalScenes: Int,
    val totalStoryboardShots: Int,
    val estimatedImageGenerations: Int,
    val estimatedVideoClipSegments: Int,
    val estimatedVoiceCues: Int,
    val estimatedAudioCues: Int,
    val estimatedCredits: Int,
    val estimatedProcessingMinutesRange: String,
    val paidProviderCallsCount: Int,
    val freeLocalStepsCount: Int,
    val imageProviderStatus: VerifiedProviderStatus,
    val videoProviderStatus: VerifiedProviderStatus,
    val requiresUserApprovalForPaid: Boolean,
    val userApprovedPaid: Boolean
)

data class EditableStoryBlueprint(
    val projectId: String,
    val versionNumber: Int,
    val logline: String,
    val completeSynopsis: String,
    val mainPlot: String,
    val subplots: List<String>,
    val characterArcs: List<String>,
    val openingSequence: String,
    val turningPoints: List<String>,
    val climax: String,
    val ending: String,
    val aiSource: String,
    val isApproved: Boolean,
    val isLocked: Boolean
)

data class EditableStoryboardShotSpec(
    val sceneNumber: Int,
    val shotNumber: Int,
    val framing: String,
    val cameraAngle: String,
    val cameraMovement: String,
    val lighting: String,
    val composition: String,
    val characterPose: String,
    val emotion: String,
    val backgroundDetails: String,
    val dialogueOrActionContext: String,
    val promptDescription: String,
    val targetShotSeconds: Int
)

data class CharacterWorldPrepReport(
    val projectId: String,
    val preparedCharacterNames: List<String>,
    val lockedCharacterCount: Int,
    val approvedReferenceCount: Int,
    val missingReferenceWarnings: List<String>,
    val costumeTimelineCount: Int,
    val worldLocations: List<String>,
    val costumeContinuityWarnings: List<String>,
    val isReadyForProduction: Boolean
)

data class SceneClipSplitPlan(
    val sceneNumber: Int,
    val sceneTitle: String,
    val plannedSceneSeconds: Int,
    val clipCount: Int,
    val clipDurationsSeconds: List<Int>,
    val generatedVideoSeconds: Int,
    val hasVerifiedVisualKeyframe: Boolean
)

data class MovieDurationAndClipPlan(
    val projectId: String,
    val targetMovieDurationSeconds: Int,
    val plannedStoryboardSeconds: Int,
    val actualGeneratedMediaSeconds: Int,
    val videoProviderId: String,
    val providerMaxClipSeconds: Int,
    val sceneSplits: List<SceneClipSplitPlan>,
    val honestyNote: String
)

data class MovieQcCheckItem(
    val category: String,
    val status: MovieQcStatus,
    val message: String,
    val recommendedAction: String
)

data class FinalMovieQcReport(
    val projectId: String,
    val overallStatus: MovieQcStatus,
    val checks: List<MovieQcCheckItem>,
    val passedChecks: List<String>,
    val warnings: List<String>,
    val blockingIssues: List<String>,
    val summaryText: String
)

data class HonestMovieExportConfig(
    val outputFileName: String,
    val requestedResolution: ProductionResolutionOption = ProductionResolutionOption.RES_1080P,
    val fps: Int = 24,
    val aspectRatio: String = "16:9",
    val colorGradingPreset: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val includeSubtitles: Boolean = true,
    val requireRealVisualSourceAssets: Boolean = true
)

data class HonestMovieExportResult(
    val exportRecord: MovieExportRecordEntity,
    val isRealPlayableMp4: Boolean,
    val resolutionWarning: String? = null
)

data class ReopenableMovieProjectSummary(
    val workflow: MovieAutomationWorkflowEntity,
    val approvedStoryVersion: Int?,
    val approvedScreenplayVersion: Int?,
    val breakdownCount: Int,
    val completedMatrixSteps: Int,
    val totalMatrixSteps: Int,
    val failedOrBlockedSteps: Int,
    val latestExportStatus: String?
)

data class StoryToMovieWorkspaceSnapshot(
    val workflow: MovieAutomationWorkflowEntity? = null,
    val costEstimate: ProductionCostEstimate? = null,
    val storyVersions: List<StoryVersionHistoryEntity> = emptyList(),
    val screenplaySnapshots: List<ScreenplayVersionSnapshotEntity> = emptyList(),
    val screenplayScenes: List<ScreenplaySceneEntity> = emptyList(),
    val breakdowns: List<SceneProductionBreakdownEntity> = emptyList(),
    val storyboardShots: List<StoryboardShotEntity> = emptyList(),
    val characterWorldPrep: CharacterWorldPrepReport? = null,
    val durationClipPlan: MovieDurationAndClipPlan? = null,
    val jobMatrix: List<SceneProductionJobMatrixEntity> = emptyList(),
    val audioCues: List<AudioProductionCueEntity> = emptyList(),
    val qcReport: FinalMovieQcReport? = null,
    val exports: List<MovieExportRecordEntity> = emptyList(),
    val projectHistory: List<ReopenableMovieProjectSummary> = emptyList()
)
