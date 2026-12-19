package com.example.director

import com.example.ai.agents.QualityControlStatus

/**
 * Complete creative input for Module 1: Supreme Autonomous AI Director.
 */
data class DirectorRequest(
    val projectId: String,
    val movieTitle: String,
    val storyConcept: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val characters: List<DirectorCharacterInput> = emptyList(),
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val preferredImageProviderId: String = "gemini-image-services",
    val preferredVideoProviderId: String = "google-veo",
    val outputQuality: String = "1080p Cinema Master"
)

data class DirectorCharacterInput(
    val name: String,
    val roleType: String = "PROTAGONIST",
    val referenceImageUri: String? = null,
    val appearanceNotes: String = ""
)

/**
 * Module 2: Editable & Approvable Autonomous Production Plan.
 */
data class EditableSceneSpec(
    val sceneNumber: Int,
    val title: String,
    val locationName: String,
    val description: String,
    val requiredCharacters: List<String>,
    val estimatedSeconds: Int = 20,
    val requiredImagesCount: Int = 2,
    val requiredVideoClipsCount: Int = 1,
    val requiredDialogueLinesCount: Int = 2,
    val requiredSfxCount: Int = 2,
    val requiredMusicCuesCount: Int = 1,
    val requiredVfxCount: Int = 1
)

data class WorkloadAndCostEstimate(
    val totalScenes: Int,
    val totalImageAssets: Int,
    val totalVideoClips: Int,
    val totalDialogueAudio: Int,
    val totalSoundEffects: Int,
    val totalMusicCues: Int,
    val totalVfxShots: Int,
    val estimatedMinutes: Int,
    val estimatedCostUsd: Double?, // null when pricing is unavailable for selected provider
    val costBreakdownNotes: String,
    val providerPricingAvailable: Boolean
)

data class AutonomousProductionPlan(
    val projectId: String,
    val movieTitle: String,
    val storyConcept: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val visualStyle: String,
    val preferredImageProviderId: String,
    val preferredVideoProviderId: String,
    val outputQuality: String,
    val logline: String,
    val synopsis: String,
    val requiredCharacters: List<DirectorCharacterInput>,
    val requiredLocations: List<String>,
    val scenes: List<EditableSceneSpec>,
    val workloadEstimate: WorkloadAndCostEstimate,
    val status: String = "PENDING_APPROVAL", // DRAFT, PENDING_APPROVAL, APPROVED, LOCKED, REJECTED
    val isLocked: Boolean = false,
    val aiSourceNote: String = ""
)

/**
 * Module 3: 13 Independent Scene Operations.
 */
enum class SceneOperationType(val index: Int, val label: String) {
    SCREENPLAY_ANALYSIS(1, "Screenplay Analysis"),
    CHARACTER_SELECTION(2, "Character Selection"),
    LOCATION_SELECTION(3, "Location Selection"),
    CINEMATOGRAPHY_PLANNING(4, "Cinematography Planning"),
    IMAGE_PROMPT_GENERATION(5, "Image Prompt Generation"),
    VIDEO_PROMPT_GENERATION(6, "Video Prompt Generation"),
    IMAGE_GENERATION_REQUEST(7, "Image Generation Request"),
    VIDEO_GENERATION_REQUEST(8, "Video Generation Request"),
    DIALOGUE_GENERATION(9, "Dialogue Generation"),
    VOICE_GENERATION(10, "Voice Generation"),
    SOUND_DESIGN(11, "Sound Design"),
    CONTINUITY_CHECKING(12, "Continuity Checking"),
    SCENE_APPROVAL(13, "Scene Approval")
}

/**
 * Module 4: Required 10 Shot Types for AI Shot Director.
 */
enum class ShotType(val displayName: String, val defaultLens: String) {
    ESTABLISHING("Establishing Shot", "18mm Wide Anamorphic"),
    WIDE("Wide Shot", "24mm Cinema Prime"),
    MEDIUM("Medium Shot", "35mm T1.5 Anamorphic"),
    CLOSE_UP("Close-Up", "85mm Portrait Prime"),
    EXTREME_CLOSE_UP("Extreme Close-Up", "100mm Macro T2.0"),
    OVER_THE_SHOULDER("Over-the-Shoulder (OTS)", "50mm Master Prime"),
    TRACKING("Tracking Shot", "32mm Gimbal Stabilized"),
    POV("POV Shot", "28mm Subjective Lens"),
    REACTION("Reaction Shot", "75mm T1.8 Telephoto"),
    INSERT("Insert Shot", "65mm Detail Macro")
}

/**
 * Module 5: Character & World Supervisor audit result.
 */
data class CharacterWorldWarning(
    val sceneNumber: Int,
    val domain: String, // CHARACTER_REFERENCE, APPEARANCE, CLOTHING, VOICE_PROFILE, LOCATION, ENVIRONMENT, CONTINUITY
    val severity: String, // INFO, WARNING, CRITICAL
    val message: String,
    val recommendation: String
)

data class WorldConsistencyAudit(
    val projectId: String,
    val sceneNumber: Int,
    val passedChecks: List<String>,
    val warnings: List<CharacterWorldWarning>,
    val identityPreservationDisclaimer: String,
    val isReadyWithWarnings: Boolean
)

/**
 * Module 6 & 13: Persistent 21-Step DAG Production Tasks.
 */
enum class ProductionTaskType(
    val stageOrder: Int,
    val title: String,
    val isExpensiveOrCreativeCheckpoint: Boolean = false
) {
    CONCEPT_ANALYSIS(1, "Analyze Movie Concept"),
    STORY_GENERATION(2, "Generate Complete Story"),
    SCREENPLAY_GENERATION(3, "Generate Screenplay", isExpensiveOrCreativeCheckpoint = true),
    CHARACTER_CREATION(4, "Create Character DNA Profiles"),
    WORLD_BUILDING(5, "Build Movie World & Locations"),
    SCENE_GENERATION(6, "Generate Scene Breakdowns"),
    STORYBOARD_CREATION(7, "Create Scene Storyboards"),
    CAMERA_DIRECTIONS(8, "Prepare Camera & Shot Directions", isExpensiveOrCreativeCheckpoint = true),
    IMAGE_GENERATION(9, "Generate Scene Keyframe Images"),
    VIDEO_GENERATION(10, "Generate Scene Video Clips"),
    DIALOGUE_GENERATION(11, "Generate Scene Dialogues"),
    VOICE_GENERATION(12, "Generate Character Voices"),
    LIP_SYNC(13, "Generate Lip-Sync Mapping"),
    MUSIC_GENERATION(14, "Generate Background Music"),
    SOUND_EFFECTS(15, "Add Sound Effects"),
    VFX_COMPOSITING(16, "Add VFX Presets"),
    CONTINUITY_CHECK(17, "Check Character & World Continuity"),
    TIMELINE_ASSEMBLY(18, "Assemble Movie Timeline", isExpensiveOrCreativeCheckpoint = true),
    QUALITY_CONTROL(19, "Run Final Quality Control"),
    FINAL_RENDER(20, "Render Final Movie"),
    MP4_EXPORT(21, "Export Playable MP4")
}

enum class ProductionTaskStatus {
    PENDING,
    BLOCKED,
    READY,
    RUNNING,
    WAITING_APPROVAL,
    COMPLETED,
    FAILED,
    PAUSED,
    CANCELLED
}

/**
 * Module 7: Honest Provider Connectivity & Routing.
 */
enum class VerifiedProviderStatus(val label: String) {
    VERIFIED_READY("Verified Ready"),
    LOCAL_ON_DEVICE("On-Device Hardware / Local"),
    UNCONFIGURED("Unconfigured (Backend Credentials Missing)"),
    CLIENT_KEY_ONLY_UNVERIFIED("Client Config Only (No Verified Backend Endpoint)"),
    CAPABILITY_UNSUPPORTED("Unsupported Task / Parameters"),
    RATE_LIMITED("Rate Limited"),
    BLOCKED("Blocked")
}

data class ProviderRoutingDecision(
    val taskCategory: String,
    val requestedProviderId: String,
    val activeProviderId: String,
    val verifiedStatus: VerifiedProviderStatus,
    val isAllowedToExecute: Boolean,
    val requiresUserConsentForSwitch: Boolean = false,
    val suggestedFallbackProviderId: String? = null,
    val switchReason: String? = null,
    val blockedReason: String? = null,
    val estimatedUnitCostUsd: Double? = null,
    val pricingAvailable: Boolean = false,
    val supportsReferenceImages: Boolean = false,
    val guaranteesPerfectIdentity: Boolean = false
)

/**
 * Module 8: Comprehensive Scene- and Movie-Level Quality Control Report.
 */
data class QualityControlFinding(
    val category: String,
    val sceneNumber: Int? = null,
    val severity: QualityControlStatus, // READY (info/pass), WARNING, BLOCKED
    val description: String,
    val recommendedFix: String
)

data class ComprehensiveQcReport(
    val projectId: String,
    val overallStatus: QualityControlStatus,
    val readinessPercent: Int,
    val passedChecks: List<String>,
    val findings: List<QualityControlFinding>,
    val canExportPlayableMp4: Boolean,
    val generatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 9: AI Script Doctor (Non-destructive recommendations).
 */
data class ScriptDoctorSuggestion(
    val suggestionId: String,
    val dimension: String, // STRUCTURE, CHARACTER_DEV, DIALOGUE, PACING, EMOTION, ACTION_CONTINUITY, PLOT_HOLES, CLIMAX, ENDING
    val targetSceneNumber: Int?,
    val issueSummary: String,
    val proposedRevision: String,
    val isApplied: Boolean = false
)

data class ComprehensiveScriptDoctorReport(
    val projectId: String,
    val analysisSource: String, // "GEMINI_AI_LOGIC" or "DETERMINISTIC_STRUCTURAL_AUDIT (Gemini Unavailable)"
    val isAiConnected: Boolean,
    val structureNotes: String,
    val characterDevelopmentNotes: String,
    val dialogueQualityNotes: String,
    val scenePacingNotes: String,
    val emotionalProgressionNotes: String,
    val actionContinuityNotes: String,
    val plotHoleAlerts: List<String>,
    val climaxAssessment: String,
    val endingAssessment: String,
    val suggestions: List<ScriptDoctorSuggestion>,
    val generatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 10: Autonomous Error Recovery.
 */
enum class FailureCategory {
    RATE_LIMITED,
    TRANSIENT_NETWORK,
    MISSING_CREDENTIALS,
    UNSUPPORTED_PROVIDER,
    LOCKED_ASSET_CONFLICT,
    RENDER_CODEC_UNAVAILABLE,
    VALIDATION_BLOCKED,
    CANCELLED,
    UNKNOWN
}

data class ErrorRecoveryAssessment(
    val taskId: String,
    val category: FailureCategory,
    val safeErrorMessage: String,
    val shouldRetry: Boolean,
    val nextRetryDelayMs: Long,
    val preservedCompletedTasksCount: Int,
    val resolutionGuidance: String
)

/**
 * Module 12: User Approval & Locking Domains.
 */
enum class CreativeDomain(val label: String) {
    SCREENPLAY("Final Screenplay"),
    CHARACTER_APPEARANCE("Character Appearance"),
    SCENE_VISUAL("Scene Visuals"),
    DIALOGUE("Dialogue"),
    MUSIC("Music & Score"),
    VIDEO_CLIP("Video Clips"),
    FINAL_EDIT("Final Editing"),
    MOVIE_EXPORT("Movie Export")
}

/**
 * Module 11: Production Control Center Dashboard Snapshot.
 */
data class ProductionControlSnapshot(
    val projectId: String,
    val movieTitle: String,
    val productionStage: String,
    val totalScenes: Int,
    val completedScenes: Int,
    val pendingScenes: Int,
    val failedJobsCount: Int,
    val completedTasksCount: Int,
    val totalTasksCount: Int,
    val waitingApprovalCount: Int,
    val activeProvidersSummary: List<ProviderRoutingDecision>,
    val apiConnectionHonestSummary: String,
    val estimatedCostUsd: Double?,
    val recordedApiSpendUsd: Double,
    val continuityWarningsCount: Int,
    val renderingProgressPercent: Int,
    val finalExportStatus: String,
    val isPaused: Boolean,
    val isCancelled: Boolean
)

/**
 * Module 14: Final Movie Production Report (all 10 required sections).
 */
data class FinalMovieProductionReport(
    val projectId: String,
    val movieTitle: String,
    val productionSummary: String,
    val sceneCompletionReport: String,
    val assetReport: String,
    val characterConsistencyReport: String,
    val audioReport: String,
    val videoReport: String,
    val failedTaskReport: String,
    val costReport: String,
    val renderingReport: String,
    val finalExportInfo: String,
    val overallQcStatus: QualityControlStatus,
    val generatedAt: Long = System.currentTimeMillis()
)
