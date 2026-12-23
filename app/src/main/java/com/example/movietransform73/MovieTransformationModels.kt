package com.example.movietransform73

import java.util.UUID

/**
 * Character roles supported independently in the Adya Supreme Movie Transformation Studio.
 */
enum class CharacterRole(val displayName: String, val badgeLabel: String) {
    HERO("Hero", "HERO"),
    HEROINE("Heroine", "HEROINE"),
    VILLAIN("Villain", "VILLAIN"),
    SUPPORTING("Supporting Character", "SUPPORT"),
    BACKGROUND("Background Character", "BG")
}

/**
 * Photo reference angles for the Photo-to-Character Engine.
 */
enum class ReferencePhotoAngle(val label: String) {
    FRONT_FACE("Front Face"),
    SIDE_FACE("Side Face"),
    MULTI_ANGLE("Multi-Angle"),
    FULL_BODY("Full Body"),
    EXPRESSION("Expression")
}

/**
 * Dialogue languages supported by the Voice & Speech Engine.
 */
enum class DialogueLanguage(val code: String, val displayName: String) {
    HINDI("hi-IN", "Hindi (हिन्दी)"),
    ENGLISH("en-IN", "English"),
    ODIA("or-IN", "Odia (ଓଡ଼ିଆ)")
}

enum class VoiceEmotion(val label: String) {
    NEUTRAL("Neutral"),
    HEROIC("Heroic"),
    EMOTIONAL("Emotional"),
    INTENSE("Intense"),
    CALM("Calm"),
    WHISPER("Whisper")
}

enum class TransformationScope(val label: String) {
    FACE_ONLY("Face Replacement"),
    FULL_BODY("Full-Body Transformation"),
    COSTUME_HAIR("Costume & Hair Restyle"),
    BACKGROUND_LIGHTING("Background & Lighting"),
    MOTION_DRIVEN("Motion-Driven Character")
}

data class MovieMediaInfo(
    val sourceUri: String,
    val originalCopyPath: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val bitrateBps: Long,
    val videoCodec: String,
    val audioCodec: String,
    val audioSampleRateHz: Int,
    val audioChannelCount: Int,
    val hasVideoTrack: Boolean,
    val hasAudioTrack: Boolean,
    val importedAtMs: Long = System.currentTimeMillis()
)

data class DetectedScene(
    val sceneId: String = "scene_${UUID.randomUUID().toString().take(8)}",
    val sceneNumber: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val confidenceScore: Float,
    val detectionMethod: String,
    val lightingSummary: String = "Auto-analyzed",
    val averageLuminance: Float = 0.5f,
    val detectedCharacterIds: List<String> = emptyList(),
    val assignedVoiceTrackId: String? = null,
    val notes: String = ""
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class ReferencePhoto(
    val photoId: String = "ref_${UUID.randomUUID().toString().take(8)}",
    val angle: ReferencePhotoAngle,
    val uriOrPath: String,
    val displayName: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

data class CharacterContinuityRules(
    val preserveFacialConsistency: Boolean = true,
    val preserveBodyAppearance: Boolean = true,
    val preserveClothingContinuity: Boolean = true,
    val preserveSceneContinuity: Boolean = true,
    val preserveLightingCompatibility: Boolean = true,
    val preserveCharacterProportions: Boolean = true,
    val allowFullBodyTransformation: Boolean = false
)

data class CharacterReferenceProfile(
    val characterId: String = "char_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val role: CharacterRole,
    val replacementScope: TransformationScope = TransformationScope.FACE_ONLY,
    val referencePhotos: List<ReferencePhoto> = emptyList(),
    val appearanceNotes: String = "",
    val costumePrompt: String = "",
    val hairStylePrompt: String = "",
    val identityConsentAttested: Boolean = false,
    val subjectIsConfirmedAdult: Boolean = false,
    val subjectConsentName: String = "",
    val continuityRules: CharacterContinuityRules = CharacterContinuityRules(),
    val assignedSceneNumbers: List<Int> = emptyList()
)

data class MotionCaptureClip(
    val clipId: String = "mocap_${UUID.randomUUID().toString().take(8)}",
    val label: String,
    val sourceUriOrPath: String,
    val captureSource: String, // "CAMERA_CAPTURE" or "GALLERY_VIDEO"
    val durationMs: Long,
    val targetCharacterId: String? = null,
    val targetSceneNumber: Int? = null,
    val keyframeCountEstimate: Int = 0,
    val recordedAtMs: Long = System.currentTimeMillis()
)

data class VoiceTrackSpec(
    val trackId: String = "voice_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val language: DialogueLanguage = DialogueLanguage.HINDI,
    val emotion: VoiceEmotion = VoiceEmotion.NEUTRAL,
    val dialogueText: String = "",
    val audioFilePath: String = "",
    val durationMs: Long = 0L,
    val targetCharacterId: String? = null,
    val targetSceneNumber: Int? = null,
    val voiceConsentAttested: Boolean = false,
    val speakerConsentName: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class VfxLayerConfig(
    val enableFaceReplacement: Boolean = false,
    val enableFullBodyReplacement: Boolean = false,
    val enableCostumeChange: Boolean = false,
    val enableHairStyleChange: Boolean = false,
    val enableBackgroundReplacement: Boolean = false,
    val enableLightingMatch: Boolean = true,
    val enableColorGrade: Boolean = true,
    val enableMotionTracking: Boolean = true,
    val enableLipSyncAlignment: Boolean = false,
    val enableCinematicPostProcess: Boolean = true,
    val exposureDelta: Float = 0.0f, // -1.0 .. +1.0
    val contrastMultiplier: Float = 1.08f, // 0.6 .. 1.6
    val saturationMultiplier: Float = 1.05f, // 0.0 .. 1.8
    val warmthShift: Float = 0.04f, // -0.5 .. +0.5
    val selectedTrimStartMs: Long = 0L,
    val selectedTrimEndMs: Long = 0L,
    val musicMixLabel: String = "Original Audio",
    val backgroundPrompt: String = ""
)

data class RightsAndConsentAttestation(
    val ownsOrLicensedSourceMovie: Boolean = false,
    val rightsholderName: String = "",
    val noDeceptiveImpersonationConfirmed: Boolean = false,
    val noSexualDeepfakeConfirmed: Boolean = false,
    val noMinorIdentityManipulationConfirmed: Boolean = false,
    val syntheticMediaLabelEnabled: Boolean = true,
    val attestedAtMs: Long = 0L
)

data class SafetyGateResult(
    val isAllowed: Boolean,
    val blockers: List<String>,
    val warnings: List<String> = emptyList(),
    val syntheticLabelText: String = "AI-Modified / Synthetic Media"
)

data class TransformationScenePlan(
    val sceneNumber: Int,
    val characterDirective: String,
    val costumeAndHairDirective: String,
    val lightingAndColorNote: String,
    val vfxAndMotionNote: String,
    val audioLipSyncNote: String,
    val recommendedGpuModel: String,
    val estimatedGpuMinutes: Int
)

data class TransformationAiPlan(
    val modelUsed: String,
    val projectSummary: String,
    val continuityStrategy: String,
    val gpuBatchStrategy: String,
    val safetyAuditNote: String,
    val scenePlans: List<TransformationScenePlan>,
    val generatedAtMs: Long = System.currentTimeMillis()
)

data class RenderVerificationReport(
    val outputFilePath: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val hasValidMp4Container: Boolean,
    val videoCodec: String,
    val audioCodec: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val syntheticMediaLabeled: Boolean,
    val galleryExportUri: String? = null,
    val renderMode: String, // "LOCAL_MEDIA3_TRANSFORMER" or "COLAB_GPU_REQUIRED"
    val pendingGpuTasks: List<String> = emptyList(),
    val verifiedAtMs: Long = System.currentTimeMillis()
)

enum class TransformJobStatus(val label: String) {
    IDLE("Ready"),
    IMPORTING("Importing & Validating Movie"),
    ANALYZING("Analyzing Scenes & Audio"),
    PLANNING_AI("Generating Gemini Transformation Plan"),
    RECORDING_VOICE("Recording Voice Track"),
    RENDERING_LOCAL("Rendering Modified MP4 (Media3)"),
    EXPORTING_GALLERY("Exporting to Android Gallery"),
    READY_WITH_GPU_HANDOFF("Local Edit Ready • Cloud GPU Needed for Heavy Swap"),
    COMPLETED("Verified & Ready"),
    BLOCKED("Blocked by Safety / Setup Requirement"),
    ERROR("Error")
}

data class EditorSnapshot(
    val description: String,
    val characters: List<CharacterReferenceProfile>,
    val motionClips: List<MotionCaptureClip>,
    val voiceTracks: List<VoiceTrackSpec>,
    val vfxConfig: VfxLayerConfig,
    val rightsAttestation: RightsAndConsentAttestation,
    val timestampMs: Long = System.currentTimeMillis()
)

data class TransformationProject(
    val projectId: String = "m73_${UUID.randomUUID().toString().take(8)}",
    val title: String = "Untitled Transformation Project",
    val mediaInfo: MovieMediaInfo? = null,
    val scenes: List<DetectedScene> = emptyList(),
    val characters: List<CharacterReferenceProfile> = defaultRoleSlots(),
    val motionClips: List<MotionCaptureClip> = emptyList(),
    val voiceTracks: List<VoiceTrackSpec> = emptyList(),
    val vfxConfig: VfxLayerConfig = VfxLayerConfig(),
    val rightsAttestation: RightsAndConsentAttestation = RightsAndConsentAttestation(),
    val aiPlan: TransformationAiPlan? = null,
    val latestRender: RenderVerificationReport? = null,
    val roomV40SyncedAtMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    companion object {
        fun defaultRoleSlots(): List<CharacterReferenceProfile> = listOf(
            CharacterReferenceProfile(characterId = "role_hero", name = "Hero", role = CharacterRole.HERO),
            CharacterReferenceProfile(characterId = "role_heroine", name = "Heroine", role = CharacterRole.HEROINE),
            CharacterReferenceProfile(characterId = "role_villain", name = "Villain", role = CharacterRole.VILLAIN),
            CharacterReferenceProfile(characterId = "role_supporting", name = "Supporting", role = CharacterRole.SUPPORTING),
            CharacterReferenceProfile(characterId = "role_background", name = "Background", role = CharacterRole.BACKGROUND)
        )
    }
}

sealed interface AiPlanUiState {
    data object Idle : AiPlanUiState
    data object Loading : AiPlanUiState
    data class Streaming(val partialText: String) : AiPlanUiState
    data class Success(val plan: TransformationAiPlan) : AiPlanUiState
    data class Error(val message: String) : AiPlanUiState
}

data class MovieTransformationUiState(
    val activeProject: TransformationProject = TransformationProject(),
    val savedProjects: List<TransformationProject> = emptyList(),
    val selectedTabIndex: Int = 0,
    val selectedRole: CharacterRole = CharacterRole.HERO,
    val previewModifiedMode: Boolean = false,
    val jobStatus: TransformJobStatus = TransformJobStatus.IDLE,
    val progressFraction: Float = 0f,
    val statusMessage: String = "Import an MP4/MOV movie via Photo Picker or SAF to start.",
    val errorMessage: String? = null,
    val safetyResult: SafetyGateResult = SafetyGateResult(isAllowed = false, blockers = listOf("Import a movie and attest ownership rights.")),
    val aiPlanState: AiPlanUiState = AiPlanUiState.Idle,
    val isRecordingVoice: Boolean = false,
    val activeVoiceLanguage: DialogueLanguage = DialogueLanguage.HINDI,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val faceReport: CharacterIntelligenceReport? = null,
    val extractedAudioPath: String? = null,
    val gpuPlan: GpuResourcePlan? = null,
    val exportedGpuBundlePath: String? = null,
    val qaItems: List<TransformationQaItem> = emptyList(),
    val lastNaturalLanguageSummary: String? = null,
    val isParsingCommand: Boolean = false,
    val cameraXFrameCount: Int = 0
)
