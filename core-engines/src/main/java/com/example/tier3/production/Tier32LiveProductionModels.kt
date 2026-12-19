package com.example.tier3.production

import com.example.ott40.OttContentFormat
import com.example.tier3.brain.BrainDepartmentId

/**
 * TIER 3.2 — ONE-CLICK SUPREME FULL MOVIE FACTORY & LIVE CAPABILITY ORCHESTRATOR MODELS.
 *
 * Strict Honesty, Zero-Cost & Final Rule Invariants:
 * - Supports both live runtime capability tags ([LiveCapabilityStatus]) and the 8-label
 *   factory verification classification ([FactoryTruthStatus]).
 * - Enforces ₹0.00 hard budget cap unless explicit Owner approval unlocks paid spend.
 * - A complete movie is NEVER declared generated until a real H.264/AAC MP4 is rendered,
 *   container-validated, played in ExoPlayer, AND successfully exported.
 */
enum class LiveCapabilityStatus(val label: String) {
    AVAILABLE("AVAILABLE"),
    CONFIGURED("CONFIGURED"),
    SIMULATED("SIMULATED"),
    BLOCKED("BLOCKED"),
    LIVE_VERIFIED("LIVE_VERIFIED")
}

/**
 * Exact 8-label verification taxonomy for Tier 3.2 Full Movie Factory reporting.
 */
enum class FactoryTruthStatus(val label: String) {
    IMPLEMENTED("IMPLEMENTED"),
    UNIT_TESTED("UNIT_TESTED"),
    CONFIGURED("CONFIGURED"),
    SIMULATED("SIMULATED"),
    LIVE_VERIFIED("LIVE_VERIFIED"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED"),
    BLOCKED("BLOCKED"),
    NOT_IMPLEMENTED("NOT_IMPLEMENTED")
}

enum class LiveCapabilityId(val code: String, val displayName: String, val displayHindi: String) {
    STORY_GENERATION("STORY_GENERATION", "Story Generation", "कहानी निर्माण"),
    CHARACTER_DNA("CHARACTER_DNA", "Character DNA", "कैरेक्टर डीएनए"),
    IMAGE_GENERATION("IMAGE_GENERATION", "Image Generation", "इमेज जनरेशन"),
    VIDEO_GENERATION("VIDEO_GENERATION", "Video Generation", "वीडियो जनरेशन"),
    VOICE_GENERATION("VOICE_GENERATION", "Voice Generation", "वॉइस जनरेशन"),
    MUSIC_GENERATION("MUSIC_GENERATION", "Music Generation", "संगीत निर्माण"),
    LIP_SYNC("LIP_SYNC", "Lip-Sync", "लिप-सिंक"),
    VFX("VFX", "VFX & CGI", "वीएफएक्स और सीजीआई"),
    EDITING("EDITING", "Automatic Movie Editing", "ऑटोमैटिक मूवी एडिटिंग"),
    H264_AAC_RENDERING("H264_AAC_RENDERING", "H.264/AAC Rendering", "H.264/AAC रेंडरिंग"),
    MP4_PLAYBACK("MP4_PLAYBACK", "MP4 Playback (ExoPlayer)", "MP4 प्लेबैक"),
    GALLERY_EXPORT("GALLERY_EXPORT", "Scoped Gallery Export", "गैलरी एक्सपोर्ट")
}

data class LiveCapabilityAssessment(
    val capability: LiveCapabilityId,
    val status: LiveCapabilityStatus,
    val activeBackend: String,
    val requiresExternalGpuOrDevice: Boolean,
    val zeroCostCompliant: Boolean,
    val evidenceEnglish: String,
    val evidenceHindi: String
)

data class ProviderVerificationRecord(
    val providerId: String,
    val displayName: String,
    val capabilityScope: String,
    val authenticated: Boolean,
    val freeQuotaSummary: String,
    val supportedModels: List<String>,
    val responseFormatVerified: Boolean,
    val status: LiveCapabilityStatus,
    val latencyMs: Long,
    val detail: String
)

// ==================== PART 1: ONE-CLICK MOVIE COMMAND & AUTOMATED PLAN ====================

/**
 * All 8 owner-configurable inputs for the One-Click Movie Factory command.
 */
data class OneClickMovieBrief(
    val title: String = "Adya: Legacy of Dawn",
    val storyConcept: String = "A young heritage guardian deciphers an ancient solar prism to restore dawn over Konark.",
    val languageCode: String = "hi",
    val genre: String = "Cinematic Sci-Fi Drama",
    val approximateDurationMinutes: Int = 90,
    val visualStyle: String = "IMAX Warm Golden Hour Anamorphic 35mm",
    val targetAudience: String = "Global Family & Cinema Audience",
    val outputFormat: OttContentFormat = OttContentFormat.FEATURE_FILM
)

data class AutomatedProductionPlan(
    val planId: String,
    val projectId: String,
    val brief: OneClickMovieBrief,
    val plannedSceneCount: Int,
    val plannedShotCount: Int,
    val assignedDepartments: List<BrainDepartmentId>,
    val stageSequence: List<Tier32ProductionStageId>,
    val requiredProviders: List<String>,
    val budgetAllocationInr: Double,
    val createdAtIso: String,
    val summaryEnglish: String,
    val summaryHindi: String
)

// ==================== PART 2: COMPLETE 20-STAGE PRODUCTION PIPELINE ====================

/**
 * Exact 20-Stage Integrated One-Click Full Movie Factory Pipeline with strict DAG dependencies.
 */
enum class Tier32ProductionStageId(
    val stepNumber: Int,
    val title: String,
    val titleHindi: String,
    val ownerDepartment: BrainDepartmentId,
    val mappedCapability: LiveCapabilityId,
    val dependsOnNames: List<String>
) {
    STORY_INTELLIGENCE(
        1, "Story Intelligence", "कहानी बुद्धिमत्ता",
        BrainDepartmentId.STORY_SCREENPLAY, LiveCapabilityId.STORY_GENERATION,
        emptyList()
    ),
    SCREENPLAY_GENERATION(
        2, "Screenplay Generation", "स्क्रीनप्ले निर्माण",
        BrainDepartmentId.STORY_SCREENPLAY, LiveCapabilityId.STORY_GENERATION,
        listOf("STORY_INTELLIGENCE")
    ),
    CHARACTER_DNA_CREATION(
        3, "Character DNA Creation", "कैरेक्टर डीएनए निर्माण",
        BrainDepartmentId.CHARACTER_DNA, LiveCapabilityId.CHARACTER_DNA,
        listOf("STORY_INTELLIGENCE")
    ),
    SCENE_BREAKDOWN(
        4, "Scene Breakdown", "दृश्य विभाजन",
        BrainDepartmentId.FILM_PRODUCTION, LiveCapabilityId.STORY_GENERATION,
        listOf("SCREENPLAY_GENERATION", "CHARACTER_DNA_CREATION")
    ),
    SHOT_PLANNING(
        5, "Shot Planning", "शॉट योजना",
        BrainDepartmentId.CINEMATOGRAPHY, LiveCapabilityId.CHARACTER_DNA,
        listOf("SCENE_BREAKDOWN")
    ),
    STORYBOARDING(
        6, "Storyboarding", "स्टोरीबोर्डिंग",
        BrainDepartmentId.CINEMATOGRAPHY, LiveCapabilityId.CHARACTER_DNA,
        listOf("SHOT_PLANNING")
    ),
    VISUAL_ASSET_GENERATION(
        7, "Visual Asset Generation", "विज़ुअल एसेट जनरेशन",
        BrainDepartmentId.CINEMATOGRAPHY, LiveCapabilityId.IMAGE_GENERATION,
        listOf("STORYBOARDING", "CHARACTER_DNA_CREATION")
    ),
    VIDEO_GENERATION(
        8, "Video Generation", "वीडियो जनरेशन",
        BrainDepartmentId.VFX_CGI, LiveCapabilityId.VIDEO_GENERATION,
        listOf("VISUAL_ASSET_GENERATION")
    ),
    ACTING_AND_DIALOGUE(
        9, "Acting and Dialogue", "अभिनय और संवाद",
        BrainDepartmentId.ACTING_DIALOGUE, LiveCapabilityId.VOICE_GENERATION,
        listOf("SCREENPLAY_GENERATION", "CHARACTER_DNA_CREATION")
    ),
    VOICE_GENERATION(
        10, "Voice Generation", "वॉइस जनरेशन",
        BrainDepartmentId.ACTING_DIALOGUE, LiveCapabilityId.VOICE_GENERATION,
        listOf("ACTING_AND_DIALOGUE")
    ),
    MUSIC_AND_SOUND_DESIGN(
        11, "Music and Sound Design", "संगीत और साउंड डिज़ाइन",
        BrainDepartmentId.MUSIC_SOUND, LiveCapabilityId.MUSIC_GENERATION,
        listOf("SCENE_BREAKDOWN")
    ),
    LIP_SYNC(
        12, "Lip-Sync", "लिप-सिंक",
        BrainDepartmentId.ACTING_DIALOGUE, LiveCapabilityId.LIP_SYNC,
        listOf("VIDEO_GENERATION", "VOICE_GENERATION")
    ),
    VFX_AND_CGI(
        13, "VFX and CGI", "वीएफएक्स और सीजीआई",
        BrainDepartmentId.VFX_CGI, LiveCapabilityId.VFX,
        listOf("SHOT_PLANNING", "VIDEO_GENERATION")
    ),
    VIDEO_EDITING(
        14, "Video Editing", "वीडियो एडिटिंग",
        BrainDepartmentId.EDITING_RENDERING, LiveCapabilityId.EDITING,
        listOf("SCENE_BREAKDOWN", "STORYBOARDING")
    ),
    AUDIO_MIXING(
        15, "Audio Mixing", "ऑडियो मिक्सिंग",
        BrainDepartmentId.MUSIC_SOUND, LiveCapabilityId.MUSIC_GENERATION,
        listOf("VOICE_GENERATION", "MUSIC_AND_SOUND_DESIGN")
    ),
    COLOR_GRADING(
        16, "Color Grading", "कलर ग्रेडिंग",
        BrainDepartmentId.EDITING_RENDERING, LiveCapabilityId.VFX,
        listOf("VIDEO_EDITING", "VFX_AND_CGI")
    ),
    MP4_RENDERING(
        17, "MP4 Rendering", "MP4 रेंडरिंग",
        BrainDepartmentId.EDITING_RENDERING, LiveCapabilityId.H264_AAC_RENDERING,
        listOf("VIDEO_EDITING", "AUDIO_MIXING", "COLOR_GRADING")
    ),
    QUALITY_ASSURANCE(
        18, "Quality Assurance", "गुणवत्ता जांच",
        BrainDepartmentId.QUALITY_ASSURANCE, LiveCapabilityId.MP4_PLAYBACK,
        listOf("MP4_RENDERING")
    ),
    OWNER_REVIEW(
        19, "Owner Review", "मालिक समीक्षा",
        BrainDepartmentId.AI_CEO, LiveCapabilityId.GALLERY_EXPORT,
        listOf("QUALITY_ASSURANCE")
    ),
    FINAL_MOVIE_EXPORT(
        20, "Final Movie Export", "फाइनल मूवी एक्सपोर्ट",
        BrainDepartmentId.PAABXSTREEM_OTT, LiveCapabilityId.GALLERY_EXPORT,
        listOf("OWNER_REVIEW")
    );

    val dependencies: List<Tier32ProductionStageId>
        get() = dependsOnNames.map { valueOf(it) }
}

enum class StageExecutionOutcome(val label: String) {
    COMPLETED("COMPLETED"),
    RETRIED_AND_RECOVERED("RETRIED_AND_RECOVERED"),
    BLOCKED_ESCALATED("BLOCKED_ESCALATED"),
    PENDING_OWNER_APPROVAL("PENDING_OWNER_APPROVAL"),
    FAILED("FAILED")
}

data class StageHandoffRecord(
    val handoffId: String,
    val fromStage: Tier32ProductionStageId,
    val toStage: Tier32ProductionStageId,
    val fromDepartment: BrainDepartmentId,
    val toDepartment: BrainDepartmentId,
    val dataSummary: String,
    val artifactRefs: List<String>,
    val brainMessageId: String?
)

data class Tier32StageExecutionRecord(
    val stage: Tier32ProductionStageId,
    val department: BrainDepartmentId,
    val capabilityStatus: LiveCapabilityStatus,
    val truthStatus: FactoryTruthStatus = FactoryTruthStatus.IMPLEMENTED,
    val outcome: StageExecutionOutcome,
    val attempts: Int,
    val maxRetries: Int,
    val providerUsed: String,
    val orchestratedTaskId: String? = null,
    val inputArtifactRefs: List<String> = emptyList(),
    val artifactPaths: List<String>,
    val artifactSha256: String?,
    val preservedOnError: Boolean,
    val detailEnglish: String,
    val detailHindi: String,
    val escalationReason: String? = null
)

// ==================== PART 3: 8-PILLAR CHARACTER & SCENE CONTINUITY ====================

data class CharacterContinuityLock(
    val characterId: String,
    val name: String,
    val appearanceSignature: String,
    val voiceProfileId: String,
    val costumeSpec: String,
    val ageRepresentation: String = "Adult",
    val personality: String = "Composed cinematic lead",
    val expressionsRange: List<String> = listOf("Calm", "Determined", "Warm"),
    val faceReferenceImagePath: String? = null,
    val signatureProps: List<String> = emptyList(),
    val continuityHash: String
)

data class SceneContinuitySpec(
    val sceneNumber: Int,
    val sceneTitle: String,
    val location: String,
    val lightingProfile: String,
    val cameraStyle: String,
    val activeCharacterIds: List<String>,
    val propsInScene: List<String>,
    val storyBeatAnchor: String,
    val shotCount: Int,
    val continuityVerified: Boolean,
    val continuityNotes: String
)

data class ContinuityAuditReport(
    val allEightPillarsPreserved: Boolean,
    // Exact 8 Part 3 pillars:
    val faceAndAppearanceLocked: Boolean,
    val voiceIdentityLocked: Boolean,
    val costumeLocked: Boolean,
    val ageRepresentationLocked: Boolean,
    val personalityLocked: Boolean,
    val expressionsLocked: Boolean,
    val locationContinuityLocked: Boolean,
    val sceneContinuityLocked: Boolean,
    // Auxiliary production continuity flags:
    val propsLocked: Boolean,
    val lightingLocked: Boolean,
    val cameraStyleLocked: Boolean,
    // Measurable verification & honesty:
    val visualReferenceVerified: Boolean,
    val measurableConsistencyScorePercent: Double,
    val honestConsistencyDisclaimer: String,
    val characters: List<CharacterContinuityLock>,
    val scenes: List<SceneContinuitySpec>,
    val violations: List<String>
) {
    // Backwards-compatible aliases
    val appearanceLocked: Boolean get() = faceAndAppearanceLocked
    val voiceLocked: Boolean get() = voiceIdentityLocked
    val costumesLocked: Boolean get() = costumeLocked
    val locationsLocked: Boolean get() = locationContinuityLocked
    val storyContinuityLocked: Boolean get() = sceneContinuityLocked
}

// ==================== PART 5: AUTOMATIC EDITING, MIXING, COLOR GRADING & RENDERING ====================

data class MovieEditingAndMediaReport(
    val sceneOrderingVerified: Boolean,
    val orderedSceneNumbers: List<Int>,
    val audioTrackPath: String?,
    val audioTrackSha256: String?,
    val bgmTrackPath: String? = null,
    val bgmTrackSha256: String? = null,
    val sfxTrackPath: String? = null,
    val sfxTrackSha256: String? = null,
    val mixedMasterAudioPath: String? = null,
    val mixedMasterAudioSha256: String? = null,
    val colorGradingLutPath: String? = null,
    val colorGradingLutSha256: String? = null,
    val subtitleSrtPath: String?,
    val audioVideoSyncVerified: Boolean,
    val avSyncDriftMs: Long?,
    val h264VideoEncoded: Boolean,
    val aacAudioEncoded: Boolean,
    val mp4ContainerValid: Boolean,
    val renderedMp4Path: String?,
    val renderedMp4SizeBytes: Long,
    val renderedMp4Sha256: String?,
    val renderStatus: LiveCapabilityStatus,
    val playbackVerified: Boolean,
    val playbackStatus: LiveCapabilityStatus,
    val playbackDetail: String,
    val galleryExported: Boolean,
    val galleryStatus: LiveCapabilityStatus,
    val galleryContentUri: String?,
    val galleryDetail: String
)

// ==================== PART 8: 9-CHECK QUALITY CONTROL & DEPARTMENT REWORK ====================

data class CinemaQaCheckItem(
    val checkId: String,
    val title: String,
    val sceneNumber: Int?, // null for movie-wide check
    val responsibleDepartment: BrainDepartmentId,
    val passed: Boolean,
    val status: LiveCapabilityStatus,
    val detail: String
)

data class CinemaQaReworkTicket(
    val ticketId: String,
    val checkId: String,
    val sceneNumber: Int?,
    val assignedDepartment: BrainDepartmentId,
    val reason: String,
    val actionRequired: String
)

data class CinemaQaReport(
    val overallPassed: Boolean,
    val passedCount: Int,
    val totalChecks: Int,
    val checks: List<CinemaQaCheckItem>,
    val reworkTickets: List<CinemaQaReworkTicket>,
    val summaryEnglish: String,
    val summaryHindi: String
)

// ==================== PART 7: 12-SECTION PRODUCTION CONTROL CENTER ====================

enum class ProductionControlCenterSection(val index: Int, val label: String, val tagSuffix: String) {
    CREATE_MOVIE(1, "1. Create Movie", "create_movie"),
    PRODUCTION_PLAN(2, "2. Production Plan", "production_plan"),
    STORY_AND_SCREENPLAY(3, "3. Story & Screenplay", "story_screenplay"),
    CHARACTER_DNA(4, "4. Character DNA", "character_dna"),
    SCENE_AND_SHOT_MANAGER(5, "5. Scene & Shots", "scene_shots"),
    MEDIA_GENERATION(6, "6. Media Generation", "media_gen"),
    VOICE_AND_MUSIC(7, "7. Voice & Music", "voice_music"),
    EDITING_AND_RENDERING(8, "8. Editing & Render", "editing_render"),
    QUALITY_CONTROL(9, "9. Quality Control", "quality_control"),
    PRODUCTION_TIMELINE(10, "10. 20-Stage Timeline", "timeline"),
    TASK_QUEUE(11, "11. Task Queue", "task_queue"),
    FINAL_MOVIE_LIBRARY(12, "12. Movie Library", "movie_library")
}

// ==================== PAABXSTREEM OTT & FINAL MOVIE LIBRARY ====================

data class PaAbXstreemReleasePackage(
    val ottMovieId: String,
    val title: String,
    val format: OttContentFormat,
    val primaryLanguage: String,
    val subtitleLanguages: List<String>,
    val subtitleSrtPath: String?,
    val posterMetadataSpec: String,
    val trailerMetadataSpec: String,
    val rightsVerified: Boolean,
    val ownerApprovalGateId: String,
    val ownerApproved: Boolean,
    val publicReleaseUnlocked: Boolean,
    val releaseStatusLabel: String
)

data class FinalMovieLibraryEntry(
    val projectId: String,
    val title: String,
    val format: OttContentFormat,
    val languageCode: String,
    val genre: String,
    val createdAtIso: String,
    val completedStagesCount: Int,
    val totalStagesCount: Int,
    val renderedMp4Path: String?,
    val mp4Validated: Boolean,
    val playbackVerified: Boolean,
    val galleryExported: Boolean,
    val galleryContentUri: String?,
    val completeMovieGenerated: Boolean,
    val truthStatus: FactoryTruthStatus,
    val actualCostInr: Double
)

// ==================== MASTER ORCHESTRATION REPORT & SNAPSHOT ====================

data class Tier32MovieProductionReport(
    val runId: String,
    val projectId: String,
    val title: String,
    val brief: OneClickMovieBrief,
    val productionPlan: AutomatedProductionPlan,
    val format: OttContentFormat,
    val languageCode: String,
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val budgetCapInr: Double,
    val actualCostInr: Double,
    val paidBillingActivated: Boolean,
    val capabilityMatrix: List<LiveCapabilityAssessment>,
    val providerVerifications: List<ProviderVerificationRecord>,
    val stages: List<Tier32StageExecutionRecord>,
    val stageHandoffs: List<StageHandoffRecord>,
    val storySynopsis: String,
    val screenplaySummaries: List<String>,
    val continuityReport: ContinuityAuditReport,
    val editingAndMediaReport: MovieEditingAndMediaReport,
    val qualityReport: CinemaQaReport,
    val ottReleasePackage: PaAbXstreemReleasePackage,
    val actualGpuJobsCompleted: Int,
    val actualMp4FilesRendered: Int,
    val preservedArtifactPaths: List<String>,
    val escalatedBlockers: List<String>,
    val progressReportEnglish: String,
    val progressReportHindi: String
) {
    val completedStagesCount: Int
        get() = stages.count {
            it.outcome == StageExecutionOutcome.COMPLETED ||
                it.outcome == StageExecutionOutcome.RETRIED_AND_RECOVERED
        }
    val blockedStagesCount: Int
        get() = stages.count { it.outcome == StageExecutionOutcome.BLOCKED_ESCALATED }

    /**
     * FINAL RULE ENFORCEMENT:
     * A complete movie is NEVER declared generated until a real MP4 has been rendered,
     * container-validated, played in ExoPlayer, AND successfully exported.
     */
    val completeMovieGenerated: Boolean
        get() = actualMp4FilesRendered > 0 &&
            editingAndMediaReport.mp4ContainerValid &&
            editingAndMediaReport.playbackVerified &&
            editingAndMediaReport.galleryExported

    val realMovieProductionCompleted: Boolean
        get() = completeMovieGenerated
}

data class Tier32CommandCenterSnapshot(
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val budgetCapInr: Double,
    val actualCostInr: Double,
    val capabilities: List<LiveCapabilityAssessment>,
    val providers: List<ProviderVerificationRecord>,
    val lastProductionReport: Tier32MovieProductionReport?,
    val movieLibrary: List<FinalMovieLibraryEntry> = emptyList(),
    val liveVerifiedCapabilitiesCount: Int,
    val availableCapabilitiesCount: Int,
    val configuredCapabilitiesCount: Int,
    val blockedCapabilitiesCount: Int,
    val verifiedProductionCompletionPercent: Double,
    val honestCompletionExplanation: String
)
