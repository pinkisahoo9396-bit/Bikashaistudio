package com.example.moviehouse23

import com.example.tier2.Tier2DeploymentStage

/**
 * PART 10 — Three Owner Control Operating Modes for Tier 2.3 Movie Production House.
 */
enum class OwnerOperatingMode(
    val title: String,
    val titleHindi: String,
    val description: String
) {
    MANUAL_MODE(
        title = "MANUAL MODE",
        titleHindi = "मैनुअल मोड",
        description = "Owner manually triggers and approves every creative, generation, rendering, and release stage."
    ),
    SUPERVISED_AUTONOMOUS_MODE(
        title = "SUPERVISED AUTONOMOUS MODE",
        titleHindi = "सुपरवाइज़्ड ऑटोनॉमस मोड",
        description = "AI CEO runs routine local creative steps automatically and pauses for Owner review before external cloud/OTT stages."
    ),
    OWNER_APPROVED_AUTONOMOUS_MODE(
        title = "OWNER-APPROVED AUTONOMOUS MODE",
        titleHindi = "मालिक-स्वीकृत ऑटोनॉमस मोड",
        description = "AI CEO autonomously runs all routine reversible production work under ₹0.00 cap; hard-blocks paid, legal, publishing, financial, or destructive actions without explicit Owner approval."
    )
}

/**
 * Six mandatory actions that ALWAYS require explicit Owner approval across all operating modes.
 */
enum class OwnerApprovalActionType(val label: String) {
    PAID_SERVICES("Paid Services / Cloud GPU Spend"),
    EXTERNAL_CONTRACTS("External Contracts & Agreements"),
    COPYRIGHT_SENSITIVE_DISTRIBUTION("Copyright-Sensitive Distribution"),
    PUBLIC_PUBLISHING("Public OTT / Platform Publishing"),
    FINANCIAL_TRANSACTIONS("Financial Transactions & Payouts"),
    DESTRUCTIVE_OPERATIONS("Destructive / Irreversible Operations")
}

data class MovieOwnerApprovalGate(
    val gateId: String,
    val actionType: OwnerApprovalActionType,
    val summary: String,
    val estimatedCostInr: Double = 0.0,
    val approvedByOwner: Boolean = false,
    val status: String = "OWNER_APPROVAL_REQUIRED" // OWNER_APPROVAL_REQUIRED | APPROVED | REJECTED
)

/**
 * PART 2 — All 27 Specialist Autonomous Production Department Agents sharing unified Project Memory.
 */
enum class ProductionDepartmentId(
    val number: Int,
    val title: String,
    val division: String,
    val primaryResponsibility: String
) {
    EXECUTIVE_FILM_PRODUCER(1, "Executive Film Producer", "Leadership", "Greenlight, ₹0.00 budget governance, milestone tracking, and Owner approvals"),
    SUPREME_FILM_DIRECTOR(2, "Supreme Film Director", "Direction", "Unified creative vision across story, acting, camera, VFX, editing, and final delivery"),
    STORY_WRITER(3, "Story Writer", "Writing", "Original film concept, 3-act narrative arc, emotional themes, and logline"),
    SCREENPLAY_WRITER(4, "Screenplay Writer", "Writing", "Scene-by-scene screenplay formatting, beat timing, and visual action lines"),
    DIALOGUE_WRITER(5, "Dialogue Writer", "Writing", "Natural Hindi/English/Odia cinematic dialogues matching character voice DNA"),
    CHARACTER_DESIGNER(6, "Character Designer", "Character & Art", "Character profiles, immutable Character DNA seeds, facial and visual identity locks"),
    CASTING_DIRECTOR(7, "Casting Director", "Character & Art", "Archetype casting, voice timbre matching, and likeness consent verification"),
    ACTING_DIRECTOR(8, "Acting Director", "Direction", "Scene-level emotional performance cues, pacing, gestures, and expression notes"),
    CINEMATOGRAPHER_DOP(9, "Cinematographer / DOP", "Camera & Look", "Lens choice, framing, shot composition, and camera movement choreography"),
    LIGHTING_DIRECTOR(10, "Lighting Director", "Camera & Look", "Time-of-day lighting continuity, key/fill ratios, and atmospheric mood"),
    PRODUCTION_DESIGNER(11, "Production Designer", "Art & World", "Architectural sets, backgrounds, locations, and cultural period authenticity"),
    COSTUME_DESIGNER(12, "Costume Designer", "Art & World", "Character wardrobe continuity, fabric palette, and scene-specific outfit locks"),
    MAKEUP_ARTIST(13, "Makeup Artist", "Art & World", "Ageing, weather/action continuity marks, hair, and lighting-safe appearance"),
    ACTION_FIGHT_DIRECTOR(14, "Action and Fight Director", "Direction", "Stunt beats, safe kinetic choreography, camera impact rhythm, and pacing"),
    STORYBOARD_ARTIST(15, "Storyboard Artist", "Pre-Visualization", "Shot-by-shot visual panels, aspect ratio framing, and scene transition notes"),
    AI_IMAGE_ARTIST(16, "AI Image Artist", "Visual Generation", "FLUX.1-schnell character stills and scene keyframes with Gallery fallback"),
    AI_VIDEO_DIRECTOR(17, "AI Video Director", "Visual Generation", "LTX-Video / Wan 2.1 motion shots with Media3 Ken Burns fallback"),
    VFX_CGI_SUPERVISOR(18, "VFX and CGI Supervisor", "Post & VFX", "Compositing plan, atmospheric particles, matte extensions where supported"),
    MUSIC_DIRECTOR(19, "Music Director", "Music & Audio", "Film background score architecture, leitmotifs, and emotional dynamics"),
    SONGWRITER_COMPOSER(20, "Songwriter and Composer", "Music & Audio", "Original lyrical themes, harmonic progressions, and 44.1kHz PCM score synthesis"),
    SINGER_VOICE_DIRECTOR(21, "Singer and Voice Director", "Music & Audio", "Kokoro TTS Hindi/English vocal direction + local Android TTS Odia fallback"),
    SOUND_DESIGNER(22, "Sound Designer", "Music & Audio", "Foley ambience, spatial soundscapes, SFX layering, and loudness normalization"),
    FILM_EDITOR(23, "Film Editor", "Post-Production", "Scene assembly, narrative rhythm cuts, timeline EDL, and subtitle timing"),
    COLOR_GRADING_ARTIST(24, "Color Grading Artist", "Post-Production", "Consistent cinematic LUT profile, skin-tone protection, and shot matching"),
    CONTINUITY_SUPERVISOR(25, "Continuity Supervisor", "Quality & Continuity", "10-dimension visual, wardrobe, voice, lighting, camera, and A/V sync audit"),
    QUALITY_CONTROL_DIRECTOR(26, "Quality Control Director", "Quality & Continuity", "15-track QA verification, ISO BMFF MP4 integrity check, and defect gate"),
    OTT_DISTRIBUTION_MANAGER(27, "OTT Distribution Manager", "Distribution", "Authorized PaAbXstreem metadata, subtitles, compliance & Owner release gate")
}

data class DepartmentAssignmentRecord(
    val department: ProductionDepartmentId,
    val status: Tier2DeploymentStage,
    val taskSummary: String,
    val artifactOrQueueRef: String? = null
)

/**
 * PART 3 — Master Command "CREATE COMPLETE CINEMATIC MOVIE" 19 Ordered Production Steps.
 */
enum class MasterMovieStep(
    val stepNumber: Int,
    val title: String,
    val leadDepartment: ProductionDepartmentId,
    val requiresCloudGpu: Boolean = false,
    val requiresAndroidMediaCodec: Boolean = false,
    val requiresOwnerApprovalForPublicAction: Boolean = false
) {
    ORIGINAL_STORY(1, "Generate Original Story", ProductionDepartmentId.STORY_WRITER),
    SCREENPLAY_DEVELOPMENT(2, "Develop Screenplay", ProductionDepartmentId.SCREENPLAY_WRITER),
    CHARACTER_PROFILES_DNA(3, "Create Character Profiles & Character DNA", ProductionDepartmentId.CHARACTER_DESIGNER),
    SCENE_BY_SCENE_BREAKDOWN(4, "Create Scene-by-Scene Breakdown", ProductionDepartmentId.SUPREME_FILM_DIRECTOR),
    STORYBOARD_GENERATION(5, "Generate Storyboard", ProductionDepartmentId.STORYBOARD_ARTIST),
    VISUAL_REFERENCES(6, "Create Visual References", ProductionDepartmentId.PRODUCTION_DESIGNER),
    APPROVED_CHARACTER_IMAGES(7, "Generate Approved Character Images", ProductionDepartmentId.AI_IMAGE_ARTIST, requiresCloudGpu = true),
    VIDEO_SCENES(8, "Generate Video Scenes (Real AI Models)", ProductionDepartmentId.AI_VIDEO_DIRECTOR, requiresCloudGpu = true),
    DIALOGUE_AND_HINDI_VOICE(9, "Generate Dialogue & Hindi Voice", ProductionDepartmentId.SINGER_VOICE_DIRECTOR, requiresCloudGpu = true),
    MUSIC_AND_SFX(10, "Generate Music & Sound Effects", ProductionDepartmentId.MUSIC_DIRECTOR),
    VOICE_AND_LIP_SYNC(11, "Synchronize Voice & Lip Movement", ProductionDepartmentId.ACTING_DIRECTOR, requiresCloudGpu = true),
    SCENE_ASSEMBLY(12, "Assemble Scenes", ProductionDepartmentId.FILM_EDITOR),
    FILM_EDITING(13, "Perform Editing", ProductionDepartmentId.FILM_EDITOR),
    COLOR_GRADING(14, "Apply Color Grading", ProductionDepartmentId.COLOR_GRADING_ARTIST),
    VFX_PROCESSING(15, "Perform VFX Processing (Where Supported)", ProductionDepartmentId.VFX_CGI_SUPERVISOR),
    SUBTITLES_GENERATION(16, "Generate Subtitles (Hindi + English SRT)", ProductionDepartmentId.DIALOGUE_WRITER),
    FINAL_MOVIE_RENDER(17, "Render Final Movie", ProductionDepartmentId.FILM_EDITOR, requiresAndroidMediaCodec = true),
    VERIFY_EXPORTED_MP4(18, "Verify Actual Exported MP4", ProductionDepartmentId.QUALITY_CONTROL_DIRECTOR, requiresAndroidMediaCodec = true),
    AUTHORIZED_OTT_RELEASE_PREP(19, "Prepare Movie for Authorized OTT Release", ProductionDepartmentId.OTT_DISTRIBUTION_MANAGER, requiresOwnerApprovalForPublicAction = true)
}

data class MasterMovieStepExecution(
    val step: MasterMovieStep,
    val status: Tier2DeploymentStage,
    val executionMs: Long,
    val engineOrModelUsed: String,
    val outputFilePath: String? = null,
    val outputSha256: String? = null,
    val outputSizeBytes: Long = 0L,
    val queuedCloudJobId: String? = null,
    val detail: String,
    val resumedFromPreviousRun: Boolean = false
)

data class CharacterDnaProfile(
    val characterId: String,
    val name: String,
    val role: String,
    val dnaSeed: String,
    val faceIdentitySpec: String,
    val costumeLock: String,
    val makeupSpec: String,
    val voiceProfile: String,
    val actingDirection: String,
    val likenessConsentVerified: Boolean = false
)

data class DirectedSceneBlueprint(
    val sceneNumber: Int,
    val heading: String,
    val location: String,
    val timeOfDay: String,
    val lightingSpec: String,
    val cameraMovement: String,
    val cinematographyNotes: String,
    val productionDesignNotes: String,
    val actionChoreography: String,
    val vfxNotes: String,
    val musicCue: String,
    val soundDesignCue: String,
    val dialogueHindi: String,
    val dialogueEnglish: String,
    val characterIds: List<String>,
    val targetDurationSec: Int
)

/**
 * PART 5 — 10-Dimension World-Class Continuity System.
 */
data class ContinuityCheckItem(
    val checkNumber: Int,
    val dimensionName: String,
    val passed: Boolean,
    val severity: String, // PASS | WARNING | DEFECT_BLOCKING
    val evidence: String
)

data class WorldClassContinuityReport(
    val checks: List<ContinuityCheckItem>,
    val passedCount: Int,
    val warningCount: Int,
    val blockingDefectCount: Int,
    val readyForFinalRender: Boolean,
    val summary: String
)

/**
 * PART 6 — 15-Track Autonomous World-Class Testing Department (Tracks A–O).
 */
enum class QaEnvironmentType(val label: String) {
    JVM_UNIT("JVM_UNIT"),
    ROBOLECTRIC_PHONE_TABLET("ROBOLECTRIC_PHONE_TABLET"),
    CI_KVM_EMULATOR("CI_KVM_EMULATOR"),
    DESKTOP_BROWSER("DESKTOP_BROWSER"),
    PHYSICAL_DEVICE("PHYSICAL_DEVICE")
}

data class QaTestTrackResult(
    val trackCode: String, // A..O
    val trackName: String,
    val status: Tier2DeploymentStage,
    val environmentType: QaEnvironmentType,
    val evidence: String,
    val defectOrBlocker: String? = null
)

data class AutonomousDefectFixRecord(
    val defectId: String,
    val component: String,
    val exactError: String,
    val rootCause: String,
    val safeFixApplied: String,
    val targetedTestVerified: String,
    val regressionSuiteVerified: String
)

data class AutonomousTestingDepartmentReport(
    val tracks: List<QaTestTrackResult>,
    val testedCount: Int,
    val configuredCount: Int,
    val liveVerifiedCount: Int,
    val ownerSetupRequiredCount: Int,
    val blockedCount: Int,
    val failedCount: Int,
    val physicalDeviceTested: Boolean,
    val activeRuntimeEnvironment: String,
    val verifiedFixesLedger: List<AutonomousDefectFixRecord>,
    val actualCostInr: Double = 0.0
)

/**
 * PART 9 — Comprehensive Final Movie Quality Report.
 */
data class FinalMovieQualityReport(
    val projectId: String,
    val movieTitle: String,
    val storyCompletion: String,
    val screenplayCompletion: String,
    val characterConsistency: String,
    val sceneCompletion: String,
    val actualGeneratedImageCount: Int,
    val actualGeneratedVideoCount: Int,
    val voiceAndAudioStatus: String,
    val lipSyncStatus: String,
    val editingStatus: String,
    val renderingStatus: String,
    val actualMp4FileLocation: String?,
    val mp4FileSizeBytes: Long,
    val mp4DurationSeconds: Double,
    val mp4CodecAndResolution: String,
    val playbackVerification: String,
    val qualityControlScore: Int, // 0..100 honest score reflecting completed + blocked reality
    val remainingDefects: List<String>,
    val actualProductionCostInr: Double = 0.0
)

/**
 * Unified Shared Project Memory accessed by Supreme AI Film Director, all 27 Specialist Agents,
 * Autonomous Production Manager, Continuity Supervisor, and QA Department.
 */
data class SharedMovieProjectMemory(
    val projectId: String,
    val title: String,
    val logline: String,
    val genre: String,
    val language: String,
    val operatingMode: OwnerOperatingMode,
    val directorVision: String,
    val colorGradingLut: String,
    val characters: List<CharacterDnaProfile>,
    val scenes: List<DirectedSceneBlueprint>,
    val departmentAssignments: List<DepartmentAssignmentRecord>,
    val stepExecutions: List<MasterMovieStepExecution>,
    val completedStepNumbers: Set<Int>,
    val queuedCloudJobIds: List<String>,
    val verifiedLocalArtifacts: List<String>,
    val ownerApprovalGates: List<MovieOwnerApprovalGate>,
    val continuityReport: WorldClassContinuityReport,
    val qualityReport: FinalMovieQualityReport,
    val totalExecutionMs: Long,
    val actualCostInr: Double = 0.0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class MovieHouseProductionHistoryEntry(
    val projectId: String,
    val title: String,
    val operatingMode: OwnerOperatingMode,
    val completedLocalSteps: Int,
    val queuedGpuSteps: Int,
    val blockedRenderSteps: Int,
    val qcScore: Int,
    val actualCostInr: Double,
    val updatedAtEpochMs: Long
)
