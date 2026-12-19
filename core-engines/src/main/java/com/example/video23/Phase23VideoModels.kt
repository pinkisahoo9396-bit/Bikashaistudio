package com.example.video23

import java.security.MessageDigest

/**
 * Honest runtime availability status for every AI video provider in Phase 23.
 */
enum class VideoProviderStatus(val displayLabel: String) {
    READY("READY"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    AUTHENTICATION_REQUIRED("AUTHENTICATION REQUIRED"),
    QUOTA_EXCEEDED("QUOTA EXCEEDED"),
    TEMPORARILY_UNAVAILABLE("TEMPORARILY UNAVAILABLE"),
    GENERATION_IN_PROGRESS("GENERATION IN PROGRESS"),
    FAILED("FAILED"),
    NOT_SUPPORTED("NOT SUPPORTED")
}

/**
 * Honest persistent video generation job lifecycle states.
 */
enum class VideoJobStatus(val displayLabel: String) {
    QUEUED("QUEUED"),
    SUBMITTED("SUBMITTED"),
    PROCESSING("PROCESSING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    CANCELLED("CANCELLED"),
    UNKNOWN("UNKNOWN");

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED

    val isActive: Boolean
        get() = this == QUEUED || this == SUBMITTED || this == PROCESSING
}

enum class VideoGenerationKind(val displayLabel: String) {
    TEXT_TO_VIDEO("Text-to-Video"),
    IMAGE_TO_VIDEO("Image-to-Video"),
    SCENE_TO_VIDEO("Scene-to-Video")
}

enum class MotionIntensity(val displayLabel: String, val promptDirective: String) {
    LOW("Subtle / Low", "subtle restrained motion, steady calm pacing"),
    MEDIUM("Balanced / Medium", "natural cinematic motion, balanced subject and camera pacing"),
    HIGH("Dynamic / High", "energetic dynamic motion, brisk cinematic momentum"),
    EXTREME("Intense / Action", "high-intensity kinetic action motion, rapid physical dynamics")
}

enum class VideoClipApprovalStatus(val displayLabel: String) {
    PENDING_REVIEW("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

/**
 * Full 18-control Cinematic Camera System.
 * Controls are translated into provider-compatible prompts or parameters.
 * Controls requiring special provider support (such as [SLOW_MOTION]) are guarded by model capability checks.
 */
enum class CinematicCameraControl(
    val displayName: String,
    val category: String,
    val promptDirective: String,
    val requiresSlowMotionSupport: Boolean = false
) {
    WIDE_SHOT("Wide Shot", "Framing", "wide establishing shot framing the full environment and subject"),
    EXTREME_WIDE_SHOT("Extreme Wide Shot", "Framing", "extreme wide vista shot emphasizing vast scale and landscape"),
    MEDIUM_SHOT("Medium Shot", "Framing", "medium shot framed from waist up balancing character and setting"),
    CLOSE_UP("Close-Up", "Framing", "intimate close-up shot focused on facial expression and emotion"),
    EXTREME_CLOSE_UP("Extreme Close-Up", "Framing", "extreme close-up macro detail shot on eyes or critical prop"),
    OVER_THE_SHOULDER("Over-the-Shoulder", "Framing", "over-the-shoulder perspective shot connecting characters in dialogue"),
    TRACKING_SHOT("Tracking Shot", "Movement", "smooth tracking camera moving alongside the subject"),
    DOLLY_IN("Dolly In", "Movement", "controlled dolly-in push toward the subject for rising tension"),
    DOLLY_OUT("Dolly Out", "Movement", "smooth dolly-out pull back revealing surrounding environment"),
    CRANE_SHOT("Crane Shot", "Movement", "sweeping vertical crane camera elevation move"),
    AERIAL_SHOT("Aerial Shot", "Movement", "elevated aerial drone cinematography overlooking the scene"),
    HANDHELD_CAMERA("Handheld Camera", "Movement", "organic handheld camera movement with natural cinema micro-shake"),
    PAN_LEFT("Pan Left", "Axis", "smooth horizontal camera pan to the left"),
    PAN_RIGHT("Pan Right", "Axis", "smooth horizontal camera pan to the right"),
    TILT_UP("Tilt Up", "Axis", "vertical camera tilt upward revealing height"),
    TILT_DOWN("Tilt Down", "Axis", "vertical camera tilt downward toward the foreground"),
    ORBIT_SHOT("Orbit Shot", "Movement", "circular 360-degree orbital camera wrap around the subject"),
    SLOW_MOTION("Slow Motion", "Temporal", "cinematic slow-motion capture with fluid temporal clarity", requiresSlowMotionSupport = true);

    fun isSupportedBy(model: VideoModelSpec): Boolean {
        return !requiresSlowMotionSupport || model.supportsSlowMotion
    }

    fun translationModeFor(model: VideoModelSpec): String {
        if (!isSupportedBy(model)) return "UNSUPPORTED"
        return if (model.supportsNativeCameraParameters && category == "Movement") {
            "NATIVE_PARAM_AND_PROMPT"
        } else {
            "PROMPT_DIRECTIVE"
        }
    }
}

/**
 * Verified model capability contract for an authorized AI video provider.
 * Never claims unsupported resolutions (such as unverified 4K) or unsupported features.
 */
data class VideoModelSpec(
    val modelId: String,
    val displayName: String,
    val providerId: String,
    val supportedKinds: Set<VideoGenerationKind>,
    val supportedAspectRatios: List<String>,
    val supportedResolutions: List<String>,
    val supportedDurationsSeconds: List<Int>,
    val supportedFrameRates: List<Int> = emptyList(),
    val supportsNegativePrompt: Boolean = false,
    val supportsStartingImage: Boolean = true,
    val supportsEndFrameImage: Boolean = false,
    val supportsReferenceImages: Boolean = false,
    val maxReferenceImages: Int = 0,
    val supportsSlowMotion: Boolean = false,
    val supportsNativeCameraParameters: Boolean = false,
    val supportsCancellation: Boolean = false,
    val supportsProgressPercentage: Boolean = false,
    val reliablePricePerSecondUsd: Double? = null,
    val officialEndpointSummary: String,
    val capabilitiesNote: String
)

/**
 * Character DNA reference snapshot bound to a scene and video generation job.
 */
data class CharacterVideoReference(
    val characterId: String,
    val characterName: String,
    val appearanceDescription: String,
    val costumeDescription: String = "",
    val sceneSpecificAppearance: String = "",
    val approvedReferenceImageUri: String? = null,
    val isApproved: Boolean = false,
    val profileVersion: Int = 1
)

/**
 * Complete validated input specification for Text-to-Video, Image-to-Video, and Scene-to-Video generation.
 */
data class VideoGenerationRequestSpec(
    val projectId: String,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val providerId: String,
    val modelId: String,
    val generationKind: VideoGenerationKind,
    val sceneDescription: String = "",
    val detailedPrompt: String,
    val visualStyle: String = "Cinematic 35mm Film",
    val aspectRatio: String = "16:9",
    val durationSeconds: Int = 5,
    val resolution: String = "720p",
    val cameraControls: List<CinematicCameraControl> = emptyList(),
    val lighting: String = "Natural dramatic chiaroscuro lighting",
    val motionIntensity: MotionIntensity = MotionIntensity.MEDIUM,
    val frameRate: Int? = null,
    val negativePrompt: String? = null,
    val startingImageUri: String? = null,
    val sceneImageUri: String? = null,
    val motionPrompt: String = "",
    val subjectMovement: String = "",
    val environmentalMovement: String = "",
    val characterReferences: List<CharacterVideoReference> = emptyList(),
    val promptVersion: Int = 1,
    val userApprovedPaidGeneration: Boolean = false,
    val estimatedCostUsd: Double? = null,
    val idempotencyKey: String = ""
) {
    /**
     * Deterministic fingerprint used for duplicate active-request prevention.
     */
    fun computeIdempotencyKey(): String {
        if (idempotencyKey.isNotBlank()) return idempotencyKey.trim()
        val raw = listOf(
            projectId.trim(),
            sceneId.orEmpty().trim(),
            providerId.trim(),
            modelId.trim(),
            generationKind.name,
            detailedPrompt.trim(),
            motionPrompt.trim(),
            aspectRatio.trim(),
            durationSeconds.toString(),
            resolution.trim(),
            startingImageUri.orEmpty().trim(),
            cameraControls.joinToString(",") { it.name },
            characterReferences.joinToString(",") { it.characterId }
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    /**
     * Compiles the final provider-compatible cinematic prompt incorporating scene details,
     * character appearance/costume/scene continuity, motion directives, and supported camera controls.
     */
    fun compileCinematicPrompt(model: VideoModelSpec): String {
        val parts = mutableListOf<String>()
        if (sceneDescription.isNotBlank()) {
            parts += "Scene: ${sceneDescription.trim()}"
        }
        if (detailedPrompt.isNotBlank()) {
            parts += detailedPrompt.trim()
        }
        if (generationKind == VideoGenerationKind.IMAGE_TO_VIDEO) {
            if (motionPrompt.isNotBlank()) parts += "Motion: ${motionPrompt.trim()}"
            if (subjectMovement.isNotBlank()) parts += "Subject movement: ${subjectMovement.trim()}"
            if (environmentalMovement.isNotBlank()) parts += "Environment movement: ${environmentalMovement.trim()}"
        }
        val supportedCameras = cameraControls.filter { it.isSupportedBy(model) }
        if (supportedCameras.isNotEmpty()) {
            parts += "Camera: ${supportedCameras.joinToString("; ") { it.promptDirective }}"
        }
        if (visualStyle.isNotBlank()) parts += "Visual style: ${visualStyle.trim()}"
        if (lighting.isNotBlank()) parts += "Lighting: ${lighting.trim()}"
        parts += "Motion pacing: ${motionIntensity.promptDirective}"

        if (characterReferences.isNotEmpty()) {
            val charDirectives = characterReferences.joinToString(" | ") { ref ->
                buildString {
                    append(ref.characterName)
                    if (ref.appearanceDescription.isNotBlank()) append(" (${ref.appearanceDescription.trim()})")
                    if (ref.costumeDescription.isNotBlank()) append(", costume: ${ref.costumeDescription.trim()}")
                    if (ref.sceneSpecificAppearance.isNotBlank()) append(", scene look: ${ref.sceneSpecificAppearance.trim()}")
                }
            }
            parts += "Characters: $charDirectives"
        }
        return parts.joinToString(". ")
    }

    /**
     * Collects approved reference image URIs capped strictly to what the selected model officially supports.
     */
    fun eligibleReferenceImageUris(model: VideoModelSpec): List<String> {
        if (!model.supportsReferenceImages || model.maxReferenceImages <= 0) return emptyList()
        val uris = linkedSetOf<String>()
        sceneImageUri?.trim()?.takeIf { it.isNotBlank() }?.let { uris += it }
        characterReferences
            .filter { it.isApproved && !it.approvedReferenceImageUri.isNullOrBlank() }
            .forEach { ref -> uris += ref.approvedReferenceImageUri!!.trim() }
        return uris.take(model.maxReferenceImages)
    }
}

sealed interface VideoRequestValidationResult {
    data class Valid(
        val compiledPrompt: String,
        val idempotencyKey: String,
        val attachedReferenceUris: List<String>,
        val warnings: List<String> = emptyList()
    ) : VideoRequestValidationResult

    data class Invalid(
        val errors: List<String>,
        val requiresPaidApproval: Boolean = false
    ) : VideoRequestValidationResult
}

data class VideoCostEstimate(
    val isReliablePricingAvailable: Boolean,
    val estimatedUsd: Double?,
    val pricingDisclosure: String,
    val requiresUserApproval: Boolean = true
)

data class VideoProviderStatusReport(
    val providerId: String,
    val providerName: String,
    val status: VideoProviderStatus,
    val detailMessage: String,
    val officialEndpointSummary: String,
    val backendConfigured: Boolean,
    val authenticationRequired: Boolean,
    val checkedAtEpochMs: Long = System.currentTimeMillis(),
    val latencyMs: Long? = null
)

sealed interface ProviderSubmissionOutcome {
    data class Accepted(
        val providerJobId: String,
        val initialStatus: VideoJobStatus = VideoJobStatus.SUBMITTED,
        val queuePosition: Int? = null,
        val progressPercent: Int? = null,
        val statusMessage: String
    ) : ProviderSubmissionOutcome

    data class CompletedImmediately(
        val providerJobId: String,
        val remoteVideoUrl: String,
        val thumbnailUrl: String? = null,
        val durationSeconds: Int? = null,
        val resolution: String? = null,
        val statusMessage: String
    ) : ProviderSubmissionOutcome

    data class Rejected(
        val providerStatus: VideoProviderStatus,
        val errorMessage: String,
        val isRetryable: Boolean = false,
        val httpCode: Int? = null
    ) : ProviderSubmissionOutcome
}

sealed interface ProviderPollOutcome {
    data class InProgress(
        val status: VideoJobStatus,
        val queuePosition: Int? = null,
        val progressPercent: Int? = null,
        val statusMessage: String
    ) : ProviderPollOutcome

    data class Completed(
        val remoteVideoUrl: String,
        val thumbnailUrl: String? = null,
        val durationSeconds: Int? = null,
        val resolution: String? = null,
        val statusMessage: String
    ) : ProviderPollOutcome

    data class Failed(
        val providerStatus: VideoProviderStatus,
        val errorMessage: String,
        val isRetryable: Boolean = false,
        val httpCode: Int? = null
    ) : ProviderPollOutcome

    data class Cancelled(val statusMessage: String) : ProviderPollOutcome
}

sealed interface ProviderCancelOutcome {
    data class Cancelled(val message: String) : ProviderCancelOutcome
    data class NotSupported(val message: String) : ProviderCancelOutcome
    data class Failed(val message: String) : ProviderCancelOutcome
}

/**
 * Trusted backend gateway configuration.
 * Third-party provider API secrets are NEVER stored here or in the Android APK.
 */
data class SecureBackendConfiguration(
    val backendBaseUrl: String = "",
    val requireFirebaseAuth: Boolean = true,
    val requireAppCheck: Boolean = true,
    val maxRequestsPerMinute: Int = 10
)

/**
 * Scene-to-Video workflow readiness summary connecting Story -> Screenplay -> Storyboard -> Video -> Timeline.
 */
data class SceneVideoPipelineItem(
    val projectId: String,
    val sceneId: String,
    val sceneNumber: Int,
    val heading: String,
    val sceneDescription: String,
    val hasApprovedStory: Boolean,
    val hasScreenplayScene: Boolean,
    val storyboardShotsCount: Int,
    val mappedCharacters: List<CharacterVideoReference>,
    val latestJobStatus: VideoJobStatus?,
    val latestJobId: String?,
    val clipsCount: Int,
    val approvedClipId: String?,
    val isAddedToTimeline: Boolean
)
