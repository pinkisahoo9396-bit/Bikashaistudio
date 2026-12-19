package com.example.orchestrator25

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Exact 8 individual step & workflow statuses required by Phase 25.
 */
enum class OrchestratorStepStatus(val displayLabel: String) {
    NOT_STARTED("NOT STARTED"),
    READY("READY"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    BLOCKED("BLOCKED"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    WAITING_FOR_APPROVAL("WAITING FOR APPROVAL");

    val isTerminalSuccess: Boolean
        get() = this == COMPLETED

    val blocksDependents: Boolean
        get() = this != COMPLETED

    companion object {
        fun fromStored(raw: String?): OrchestratorStepStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_STARTED
    }
}

/**
 * Strict capability separation: Gemini text intelligence is isolated from image, video,
 * voice, lip-sync, music, sound design, VFX, and local editorial/rendering pipelines.
 */
enum class ProductionCapabilityDomain(val displayLabel: String) {
    GEMINI_TEXT("Gemini Text Intelligence (Firebase AI Logic)"),
    CHARACTER_LOCAL_DNA("Character DNA & Continuity Hub"),
    IMAGE_GENERATION("External AI Image Generation"),
    VIDEO_GENERATION("External AI Video Generation (Veo / Seedance / Runway / Luma)"),
    VOICE_SYNTHESIS("Authorized Voice Synthesis"),
    LIP_SYNC("Authorized Lip-Sync Worker"),
    MUSIC_COMPOSITION("Authorized AI Music Composition"),
    SOUND_DESIGN("Sound Design & Licensed Audio Import"),
    VFX_PROCESSING("VFX & CGI Processing"),
    LOCAL_CONTINUITY("Local Continuity Audit"),
    LOCAL_FILM_EDITOR("Phase 19 Automatic Film Editor"),
    LOCAL_CINEMA_RENDER("MediaCodec / Media3 Cinema Rendering"),
    FINAL_QC("Final Quality Control")
}

/**
 * Supported movie languages for Phase 25 One-Click Production Control Center.
 */
enum class MovieProductionLanguage(val displayName: String, val nativeLabel: String) {
    HINDI("Hindi", "हिन्दी"),
    ENGLISH("English", "English"),
    ODIA("Odia", "ଓଡ଼ିଆ");

    companion object {
        fun fromStored(raw: String?): MovieProductionLanguage =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.displayName.equals(raw, ignoreCase = true)
            } ?: HINDI
    }
}

/**
 * Exact 20-step Master Production Workflow definition with strict dependency DAG edges.
 */
data class MasterWorkflowStepSpec(
    val stepNumber: Int,
    val stepKey: String,
    val title: String,
    val engineNumber: Int,
    val dependencies: List<Int>,
    val capabilityDomain: ProductionCapabilityDomain,
    val defaultProviderId: String,
    val isPaidExternalProvider: Boolean,
    val requiresApprovalCheckpoint: Boolean,
    val approvalAssetCategory: String? = null
)

object MasterProductionWorkflowCatalog {
    val STEPS: List<MasterWorkflowStepSpec> = listOf(
        MasterWorkflowStepSpec(
            stepNumber = 1,
            stepKey = "story_intelligence",
            title = "Story Intelligence",
            engineNumber = 2,
            dependencies = emptyList(),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = true,
            approvalAssetCategory = "STORY"
        ),
        MasterWorkflowStepSpec(
            stepNumber = 2,
            stepKey = "screenplay_generation",
            title = "Screenplay Generation",
            engineNumber = 3,
            dependencies = listOf(1),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = true,
            approvalAssetCategory = "SCREENPLAY"
        ),
        MasterWorkflowStepSpec(
            stepNumber = 3,
            stepKey = "dialogue_generation",
            title = "Dialogue Generation",
            engineNumber = 4,
            dependencies = listOf(2),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 4,
            stepKey = "character_dna_preparation",
            title = "Character DNA Preparation",
            engineNumber = 5,
            dependencies = listOf(1),
            capabilityDomain = ProductionCapabilityDomain.CHARACTER_LOCAL_DNA,
            defaultProviderId = "local-character-dna-studio",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = true,
            approvalAssetCategory = "CHARACTER_DNA"
        ),
        MasterWorkflowStepSpec(
            stepNumber = 5,
            stepKey = "character_consistency_verification",
            title = "Character Consistency Verification",
            engineNumber = 6,
            dependencies = listOf(4),
            capabilityDomain = ProductionCapabilityDomain.CHARACTER_LOCAL_DNA,
            defaultProviderId = "local-character-consistency-hub",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 6,
            stepKey = "world_building",
            title = "World Building",
            engineNumber = 7,
            dependencies = listOf(1),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 7,
            stepKey = "scene_breakdown",
            title = "Scene Breakdown",
            engineNumber = 8,
            dependencies = listOf(2, 5, 6),
            capabilityDomain = ProductionCapabilityDomain.LOCAL_CONTINUITY,
            defaultProviderId = "local-scene-breakdown",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 8,
            stepKey = "storyboard_generation",
            title = "Storyboard Generation",
            engineNumber = 9,
            dependencies = listOf(7),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 9,
            stepKey = "cinematography_planning",
            title = "Cinematography Planning",
            engineNumber = 10,
            dependencies = listOf(7, 8),
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            defaultProviderId = "firebase-ai-gemini-text",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = true,
            approvalAssetCategory = "AI_DIRECTOR"
        ),
        MasterWorkflowStepSpec(
            stepNumber = 10,
            stepKey = "image_generation",
            title = "Image Generation",
            engineNumber = 11,
            dependencies = listOf(5, 8, 9),
            capabilityDomain = ProductionCapabilityDomain.IMAGE_GENERATION,
            defaultProviderId = "trusted-backend-image-provider",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 11,
            stepKey = "video_generation",
            title = "Video Generation",
            engineNumber = 12,
            dependencies = listOf(9, 10),
            capabilityDomain = ProductionCapabilityDomain.VIDEO_GENERATION,
            defaultProviderId = "google-veo",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 12,
            stepKey = "voice_generation",
            title = "Voice Generation",
            engineNumber = 13,
            dependencies = listOf(3, 4),
            capabilityDomain = ProductionCapabilityDomain.VOICE_SYNTHESIS,
            defaultProviderId = "elevenlabs-tts-proxy",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 13,
            stepKey = "lip_sync_processing",
            title = "Lip-Sync Processing",
            engineNumber = 14,
            dependencies = listOf(11, 12),
            capabilityDomain = ProductionCapabilityDomain.LIP_SYNC,
            defaultProviderId = "trusted-lipsync-worker",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 14,
            stepKey = "music_composition",
            title = "Music Composition",
            engineNumber = 15,
            dependencies = listOf(7),
            capabilityDomain = ProductionCapabilityDomain.MUSIC_COMPOSITION,
            defaultProviderId = "licensed-ai-music-proxy",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 15,
            stepKey = "sound_design",
            title = "Sound Design",
            engineNumber = 16,
            dependencies = listOf(7),
            capabilityDomain = ProductionCapabilityDomain.SOUND_DESIGN,
            defaultProviderId = "phase24-sound-design",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 16,
            stepKey = "vfx_processing",
            title = "VFX Processing",
            engineNumber = 17,
            dependencies = listOf(11),
            capabilityDomain = ProductionCapabilityDomain.VFX_PROCESSING,
            defaultProviderId = "trusted-backend-vfx-worker",
            isPaidExternalProvider = true,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 17,
            stepKey = "continuity_verification",
            title = "Continuity Verification",
            engineNumber = 18,
            dependencies = listOf(5, 11, 13, 16),
            capabilityDomain = ProductionCapabilityDomain.LOCAL_CONTINUITY,
            defaultProviderId = "local-continuity-verifier",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 18,
            stepKey = "automatic_film_editing",
            title = "Automatic Film Editing",
            engineNumber = 19,
            dependencies = listOf(13, 14, 15, 17),
            capabilityDomain = ProductionCapabilityDomain.LOCAL_FILM_EDITOR,
            defaultProviderId = "phase19-film-editor",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = true,
            approvalAssetCategory = "FILM_EDIT"
        ),
        MasterWorkflowStepSpec(
            stepNumber = 19,
            stepKey = "cinema_rendering",
            title = "Cinema Rendering",
            engineNumber = 20,
            dependencies = listOf(18),
            capabilityDomain = ProductionCapabilityDomain.LOCAL_CINEMA_RENDER,
            defaultProviderId = "media3-cinema-renderer",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        ),
        MasterWorkflowStepSpec(
            stepNumber = 20,
            stepKey = "final_quality_control",
            title = "Final Quality Control",
            engineNumber = 1,
            dependencies = listOf(19),
            capabilityDomain = ProductionCapabilityDomain.FINAL_QC,
            defaultProviderId = "phase25-final-qc",
            isPaidExternalProvider = false,
            requiresApprovalCheckpoint = false
        )
    )

    fun specFor(stepNumber: Int): MasterWorkflowStepSpec =
        STEPS.first { it.stepNumber == stepNumber }
}

/**
 * Lead character brief entered in the One-Click Movie Production Dashboard (Hero / Heroine / Villain).
 */
data class LeadCharacterBrief(
    val role: String, // HERO, HEROINE, VILLAIN
    val name: String = "",
    val appearance: String = "",
    val costume: String = "",
    val personality: String = "",
    val referenceImageUri: String? = null,
    val isLocked: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("role", role)
        put("name", name)
        put("appearance", appearance)
        put("costume", costume)
        put("personality", personality)
        put("referenceImageUri", referenceImageUri.orEmpty())
        put("isLocked", isLocked)
    }.toString()

    companion object {
        fun fromJson(raw: String, fallbackRole: String): LeadCharacterBrief {
            if (raw.isBlank()) return LeadCharacterBrief(role = fallbackRole)
            return runCatching {
                val obj = JSONObject(raw)
                LeadCharacterBrief(
                    role = obj.optString("role", fallbackRole),
                    name = obj.optString("name", ""),
                    appearance = obj.optString("appearance", ""),
                    costume = obj.optString("costume", ""),
                    personality = obj.optString("personality", ""),
                    referenceImageUri = obj.optString("referenceImageUri", "").takeIf { it.isNotBlank() },
                    isLocked = obj.optBoolean("isLocked", false)
                )
            }.getOrDefault(LeadCharacterBrief(role = fallbackRole))
        }
    }
}

/**
 * Full input blueprint for starting a Phase 25 One-Click Full Movie Production job.
 */
data class MovieProductionBlueprint(
    val projectId: String,
    val movieTitle: String,
    val genre: String = "Action Thriller",
    val language: MovieProductionLanguage = MovieProductionLanguage.HINDI,
    val targetDurationMinutes: Int = 10,
    val storyConcept: String,
    val hero: LeadCharacterBrief = LeadCharacterBrief(role = "HERO"),
    val heroine: LeadCharacterBrief = LeadCharacterBrief(role = "HEROINE"),
    val villain: LeadCharacterBrief = LeadCharacterBrief(role = "VILLAIN"),
    val extraReferenceImageUris: List<String> = emptyList(),
    val visualStyle: String = "Cinematic 35mm Anamorphic",
    val cinematicQuality: String = "1080p Full HD (24fps)",
    val aspectRatio: String = "16:9",
    val targetFps: Int = 24,
    val preferredVideoProviderId: String = "google-veo",
    val preferredVoiceProviderId: String = "elevenlabs-tts-proxy",
    val preferredMusicProviderId: String = "licensed-ai-music-proxy",
    val freeOnDeviceMode: Boolean = false,
    val targetDurationSeconds: Int? = null
) {
    fun computeIdempotencyKey(): String {
        val raw = listOf(
            projectId.trim(),
            movieTitle.trim().lowercase(),
            genre.trim().lowercase(),
            language.name,
            targetDurationMinutes.toString(),
            storyConcept.trim(),
            hero.name.trim().lowercase(),
            heroine.name.trim().lowercase(),
            villain.name.trim().lowercase(),
            visualStyle.trim().lowercase(),
            cinematicQuality.trim().lowercase()
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun allReferenceUrisJson(): String {
        val all = linkedSetOf<String>()
        hero.referenceImageUri?.takeIf { it.isNotBlank() }?.let { all += it }
        heroine.referenceImageUri?.takeIf { it.isNotBlank() }?.let { all += it }
        villain.referenceImageUri?.takeIf { it.isNotBlank() }?.let { all += it }
        extraReferenceImageUris.filter { it.isNotBlank() }.forEach { all += it }
        return JSONArray(all.toList()).toString()
    }
}

/**
 * Honest provider routing & availability report for Phase 25.
 */
data class Phase25ProviderRouteReport(
    val providerId: String,
    val displayName: String,
    val capabilityDomain: ProductionCapabilityDomain,
    val status: OrchestratorStepStatus,
    val requiresTrustedBackend: Boolean,
    val requiresPaidApproval: Boolean,
    val isVerifiedPricingAvailable: Boolean,
    val verifiedEstimatedCostUsd: Double?,
    val pricingDisclosure: String,
    val detailMessage: String
)

/**
 * Proposal presented to the user before ANY paid external generation call.
 */
data class Phase25CostApprovalProposal(
    val approvalId: String,
    val jobId: String,
    val stepNumber: Int?,
    val providerId: String,
    val providerDisplayName: String,
    val operationName: String,
    val isPricingVerified: Boolean,
    val verifiedEstimatedCostUsd: Double?,
    val pricingDisclosure: String,
    val suggestedBudgetCapUsd: Double?
)

/**
 * Summary of recovered unfinished jobs after app restart.
 */
data class OrchestratorRecoverySummary(
    val recoveredJobsCount: Int,
    val resetRunningStepsCount: Int,
    val message: String
)

/**
 * Honest Asset Vault snapshot for the active project/job.
 */
data class Phase25AssetVaultSummary(
    val verifiedImagesCount: Int = 0,
    val verifiedVideoClipsCount: Int = 0,
    val verifiedVoiceAssetsCount: Int = 0,
    val verifiedMusicAssetsCount: Int = 0,
    val verifiedSoundEffectsCount: Int = 0,
    val characterProfilesCount: Int = 0,
    val lockedCharactersCount: Int = 0,
    val referenceImagesCount: Int = 0,
    val timelineClipsCount: Int = 0,
    val preservedApprovedEditVersionsCount: Int = 0
)

/**
 * Truthful Final Production Report (Section 12).
 * INVARIANTS:
 * - [finalMp4Location] is non-null ONLY if a real verified MP4 file exists on disk (> 12 bytes with valid `ftyp` header).
 * - [totalActualCostUsd] is non-null ONLY if verified provider charge records exist.
 * - [isCompleteMovieAvailable] is true ONLY when all required scenes and final rendering are COMPLETED.
 */
data class Phase25ProductionReport(
    val jobId: String,
    val projectId: String,
    val movieTitle: String,
    val totalScenes: Int,
    val completedScenes: Int,
    val failedScenes: Int,
    val blockedScenes: Int,
    val generatedImagesCount: Int,
    val generatedVideoClipsCount: Int,
    val generatedVoiceAssetsCount: Int,
    val musicAndSoundAssetsCount: Int,
    val renderingStatus: OrchestratorStepStatus,
    val renderingDetail: String,
    val finalMp4Location: String?,
    val isVerifiedRealMp4OnDisk: Boolean,
    val totalActualCostUsd: Double?,
    val costDisclosure: String,
    val isCompleteMovieAvailable: Boolean,
    val generatedAtMs: Long = System.currentTimeMillis()
)
