package com.example.production13

import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.director.VerifiedProviderStatus

enum class CameraShotType(val label: String, val promptToken: String) {
    EXTREME_WIDE("Extreme Wide", "Extreme wide establishing shot, expansive cinema scale"),
    WIDE("Wide", "Wide shot showing full environment and character staging"),
    MEDIUM("Medium", "Medium shot framing waist-up performance"),
    MEDIUM_CLOSE_UP("Medium Close-Up", "Medium close-up chest-to-head cinema framing"),
    CLOSE_UP("Close-Up", "Tight close-up capturing micro-expressions and eye light"),
    EXTREME_CLOSE_UP("Extreme Close-Up", "Extreme close-up macro detail on eyes or key prop"),
    OVER_THE_SHOULDER("Over-the-Shoulder", "Over-the-shoulder dialogue framing with shallow depth"),
    POV("POV", "First-person point-of-view subjective camera perspective"),
    TRACKING("Tracking", "Tracking shot moving smoothly alongside the subject"),
    AERIAL("Aerial", "High-altitude aerial / drone establishing perspective"),
    LOW_ANGLE("Low-Angle", "Heroic low-angle camera looking upward at subject"),
    HIGH_ANGLE("High-Angle", "Elevated high-angle camera looking down at scene")
}

enum class CameraMovementType(val label: String, val promptToken: String) {
    PAN("Pan", "Smooth horizontal tripod pan"),
    TILT("Tilt", "Controlled vertical camera tilt"),
    DOLLY_IN("Dolly In", "Slow cinematic dolly push-in toward subject"),
    DOLLY_OUT("Dolly Out", "Measured dolly pull-back revealing surroundings"),
    TRACKING("Tracking", "Lateral Steadicam tracking follow shot"),
    CRANE("Crane", "Sweeping jib crane vertical and horizontal arc"),
    ORBIT("Orbit", "360-degree circular gimbal orbit around subject"),
    HANDHELD("Handheld", "Organic documentary handheld micro-motion"),
    STATIC("Static", "Locked-off tripod static frame"),
    SLOW_MOTION("Slow Motion", "High-frame-rate fluid slow motion capture")
}

enum class LightingPresetType(val label: String, val promptToken: String) {
    NATURAL_DAYLIGHT("Natural Daylight", "Balanced natural overcast-and-sun daylight"),
    GOLDEN_HOUR("Golden Hour", "Warm low-sun golden hour directional glow and long shadows"),
    MOONLIGHT("Moonlight", "Cool silver-blue nocturnal moonlight with soft contrast"),
    LOW_KEY("Low-Key Lighting", "Dramatic low-key chiaroscuro lighting with deep shadows"),
    HIGH_KEY("High-Key Lighting", "Bright even high-key illumination with clean highlights"),
    BACKLIGHTING("Backlighting", "Strong silhouette backlighting with luminous edge separation"),
    RIM_LIGHTING("Rim Lighting", "Crisp sculpted rim key separating character silhouette"),
    VOLUMETRIC("Volumetric Lighting", "Atmospheric volumetric light shafts and haze depth")
}

enum class ProductionResolutionOption(
    val id: String,
    val label: String,
    val targetWidth: Int,
    val targetHeight: Int
) {
    RES_480P("480p", "480p SD (854x480)", 854, 480),
    RES_720P("720p", "720p HD (1280x720)", 1280, 720),
    RES_1080P("1080p", "1080p Full HD (1920x1080)", 1920, 1080),
    RES_2K("2K", "2K Cinema (2048x1152)", 2048, 1152),
    RES_4K("4K", "4K UHD (3840x2160)", 3840, 2160);

    fun scaledDimensionsForAspectRatio(aspectRatio: String): Pair<Int, Int> {
        return when (aspectRatio) {
            "9:16" -> targetHeight to targetWidth
            "1:1" -> {
                val side = minOf(targetWidth, targetHeight).coerceAtLeast(targetHeight)
                side to side
            }
            "4:3" -> targetWidth to ((targetWidth * 3) / 4)
            "2.39:1" -> targetWidth to ((targetWidth / 2.39f).toInt().coerceAtLeast(240))
            else -> targetWidth to targetHeight
        }
    }
}

enum class EnhancementOperation(
    val label: String,
    val mediaType: GenerationMediaType,
    val supportsLocalExecution: Boolean,
    val honestyNote: String
) {
    UPSCALE_IMAGE(
        label = "Image Upscaling (Software Bicubic)",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Produces software-upscaled pixels explicitly flagged isUpscaled=true (not native 4K)."
    ),
    UPSCALE_VIDEO(
        label = "Video Super-Resolution Upscale",
        mediaType = GenerationMediaType.VIDEO,
        supportsLocalExecution = false,
        honestyNote = "Requires configured cloud GPU super-resolution service; device does not synthesize missing 4K detail."
    ),
    NOISE_REDUCTION(
        label = "Noise Reduction",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Applies local 3x3 spatial noise smoothing filter to new image copy."
    ),
    SHARPENING(
        label = "Detail Sharpening",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Applies local edge-enhancement sharpening convolution kernel to new image copy."
    ),
    COLOR_CORRECTION(
        label = "Color Correction",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Applies cinema ColorMatrix contrast and saturation grading to new image copy."
    ),
    EXPOSURE_CORRECTION(
        label = "Exposure Correction",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Applies calibrated luminance gain correction to new image copy."
    ),
    VIDEO_STABILIZATION(
        label = "Video Stabilization",
        mediaType = GenerationMediaType.VIDEO,
        supportsLocalExecution = false,
        honestyNote = "Optical-flow motion stabilization requires configured backend video processor."
    ),
    FRAME_INTERPOLATION(
        label = "Frame Interpolation (RIFE/Flow)",
        mediaType = GenerationMediaType.VIDEO,
        supportsLocalExecution = false,
        honestyNote = "AI frame interpolation requires configured cloud GPU motion service."
    ),
    ASPECT_RATIO_CONVERSION(
        label = "Aspect Ratio Conversion",
        mediaType = GenerationMediaType.IMAGE,
        supportsLocalExecution = true,
        honestyNote = "Center-crops/re-frames bitmap cleanly to requested aspect ratio."
    )
}

enum class QcDecisionStatus {
    READY,
    WARNING,
    BLOCKED
}

data class ProviderVisualCapabilities(
    val providerId: String,
    val providerName: String,
    val mediaType: GenerationMediaType,
    val supportedModes: List<GenerationMode>,
    val supportedAspectRatios: List<String>,
    val supportedResolutions: List<String>,
    val supportedDurationsSeconds: List<Int>,
    val supportsReferenceImages: Boolean,
    val maxNativeResolutionLabel: String,
    val verifiedStatus: VerifiedProviderStatus,
    val pricingNotice: String,
    val limitationNote: String
)

data class VisualProductionRequest(
    val projectId: String,
    val sceneNumber: Int? = null,
    val mode: GenerationMode,
    val providerId: String,
    val prompt: String,
    val negativePrompt: String? = null,
    val characterId: String? = null,
    val characterReferenceUri: String? = null,
    val environmentReferenceUri: String? = null,
    val sceneReferenceUri: String? = null,
    val stylePresetId: String? = null,
    val cameraShot: CameraShotType = CameraShotType.WIDE,
    val cameraMovement: CameraMovementType = CameraMovementType.DOLLY_IN,
    val lighting: LightingPresetType = LightingPresetType.GOLDEN_HOUR,
    val aspectRatio: String = "16:9",
    val requestedResolution: ProductionResolutionOption = ProductionResolutionOption.RES_1080P,
    val durationSeconds: Int = 5,
    val userConfirmedPaidOperation: Boolean = false,
    val userConfirmedWithoutCharacterRefs: Boolean = false
)

data class RealismDimensionFinding(
    val dimension: String,
    val heuristicObservation: String,
    val suggestion: String,
    val measuredMetricText: String
)

data class VisualRealismReport(
    val assetId: String,
    val assetUri: String,
    val mediaType: GenerationMediaType,
    val actualWidth: Int,
    val actualHeight: Int,
    val dimensions: List<RealismDimensionFinding>,
    val improvementSuggestions: List<String>,
    val disclaimer: String = "Observations derive from pixel statistics and structural metadata only. AI aesthetics and photorealism remain subjective and cannot be objectively guaranteed."
)

data class VisualQcCheckItem(
    val checkName: String,
    val status: QcDecisionStatus,
    val detail: String
)

data class VisualQcReport(
    val qcId: String,
    val assetId: String,
    val sceneNumber: Int?,
    val overallStatus: QcDecisionStatus,
    val actualWidth: Int,
    val actualHeight: Int,
    val aspectRatioActual: String,
    val durationMs: Long,
    val fileExists: Boolean,
    val isPlayableOrDecodable: Boolean,
    val checks: List<VisualQcCheckItem>,
    val realismSuggestions: List<String>
)

data class VisualContinuityInspection(
    val sceneNumber: Int,
    val checkedDimensions: List<String>,
    val warnings: List<String>,
    val suggestions: List<String>,
    val isAligned: Boolean
)

data class ClipPlanItem(
    val clipIndex: Int,
    val sceneNumber: Int,
    val durationSeconds: Int,
    val cameraShot: CameraShotType,
    val cameraMovement: CameraMovementType,
    val lighting: LightingPresetType,
    val promptSummary: String
)

data class MultiSceneClipPlan(
    val projectId: String,
    val providerId: String,
    val requestedTotalDurationSeconds: Int,
    val maxClipDurationSupportedSeconds: Int,
    val clips: List<ClipPlanItem>,
    val warningMessage: String
)
