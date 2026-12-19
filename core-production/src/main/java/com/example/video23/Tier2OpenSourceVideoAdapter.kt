package com.example.video23

import org.json.JSONObject

/**
 * Tier 2 Free-First Open-Source Cloud Video Provider Adapter.
 * Connects Phase 23 Video Generation Engine to the modular FastAPI Tier 2 Cloud AI Worker
 * running open-source / open-weights video models:
 * - Lightricks/LTX-Video (2B, LTXV Open Weights License) — Text-to-Video & Image-to-Video
 * - Wan-AI/Wan2.1-T2V-1.3B (Apache-2.0) — Lightweight Text-to-Video & Image-to-Video for 10GB–16GB free GPUs
 *
 * Security & Honesty Rules:
 * - Routes strictly over HTTPS via SecureVideoBackendGateway / Tier2CloudWorkerClient (zero secrets in APK).
 * - Never claims operational / LIVE VERIFIED until real ISO BMFF MP4 output is produced on a live GPU.
 * - Reports GPU_UNAVAILABLE honestly so Phase 25 can safely fall back to Tier 1 on-device Media3 Ken Burns.
 */
class Tier2OpenSourceVideoAdapter : RealVideoProviderAdapter {

    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Tier 2 Open-Source Cloud GPU (LTX-Video / Wan 2.1)"
    override val officialDocsUrl: String = "https://huggingface.co/Lightricks/LTX-Video"
    override val officialApiBaseUrl: String = "https://tier2-cloud-worker.configured-by-owner"
    override val characterConsistencyNote: String =
        "Supports starting keyframe Image-to-Video from FLUX.1-schnell or approved Gallery plates. " +
            "Visual consistency varies across free-tier GPU seeds and is never guaranteed."

    override val models: List<VideoModelSpec> = listOf(
        VideoModelSpec(
            modelId = MODEL_LTX_VIDEO,
            displayName = "LTX-Video 2B (LTXV Open Weights)",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
            supportedResolutions = listOf("540p", "720p"),
            supportedDurationsSeconds = listOf(3, 4, 5, 6),
            supportedFrameRates = listOf(16, 24),
            supportsNegativePrompt = true,
            supportsStartingImage = true,
            supportsEndFrameImage = false,
            supportsReferenceImages = true,
            maxReferenceImages = 1,
            supportsSlowMotion = true,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = false,
            reliablePricePerSecondUsd = 0.0,
            officialEndpointSummary = "POST /v1/generate/video (model_id=ltx_video)",
            capabilitiesNote = "LTXV Open Weights T2V/I2V (min 12GB VRAM). ₹0.00 on free-tier GPU worker; falls back to Tier 1 Media3 Ken Burns if GPU unavailable."
        ),
        VideoModelSpec(
            modelId = MODEL_WAN_2_1_1_3B,
            displayName = "Wan 2.1 1.3B (Apache-2.0)",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("480p", "720p"),
            supportedDurationsSeconds = listOf(3, 4, 5),
            supportedFrameRates = listOf(16),
            supportsNegativePrompt = true,
            supportsStartingImage = true,
            supportsEndFrameImage = false,
            supportsReferenceImages = true,
            maxReferenceImages = 1,
            supportsSlowMotion = false,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = false,
            reliablePricePerSecondUsd = 0.0,
            officialEndpointSummary = "POST /v1/generate/video (model_id=wan_2_1_1_3b)",
            capabilitiesNote = "Apache-2.0 lightweight 1.3B open-source video model (min 10GB VRAM, Kaggle/Colab T4 compatible). ₹0.00 free tier."
        )
    )

    override fun officialSubmitPath(request: VideoGenerationRequestSpec): String = "/v1/generate/video"

    override fun officialPollPath(providerJobId: String, modelId: String): String =
        "/v1/jobs/${providerJobId.trim()}"

    override fun officialCancelPath(providerJobId: String): String =
        "/v1/jobs/${providerJobId.trim()}/pause"

    override fun buildProviderPayload(
        request: VideoGenerationRequestSpec,
        model: VideoModelSpec
    ): JSONObject {
        val innerPayload = JSONObject().apply {
            put("prompt", request.compileCinematicPrompt(model))
            put("motion_prompt", request.motionPrompt)
            put("camera_prompt", request.cameraControls.joinToString(", ") { it.displayName })
            put("duration_seconds", request.durationSeconds)
            put("resolution", request.resolution)
            put("aspect_ratio", request.aspectRatio)
            if (!request.negativePrompt.isNullOrBlank()) {
                put("negative_prompt", request.negativePrompt)
            }
            val startImgUri = request.startingImageUri
            if (request.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO && !startImgUri.isNullOrBlank()) {
                put("starting_image_ref", startImgUri.trim())
            }
        }
        return JSONObject().apply {
            put("project_id", request.projectId)
            put("model_id", model.modelId)
            put("estimated_cost_inr", 0.0)
            put("execute_now", true)
            put("payload", innerPayload)
        }
    }

    override fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome {
        if (httpCode !in 200..299) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = if (httpCode == 401 || httpCode == 403) {
                    VideoProviderStatus.AUTHENTICATION_REQUIRED
                } else {
                    VideoProviderStatus.FAILED
                },
                errorMessage = "Tier 2 Open-Source Worker rejected video submission (HTTP $httpCode).",
                httpCode = httpCode
            )
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Invalid JSON response from Tier 2 Cloud Worker.",
                httpCode = httpCode
            )

        val jobId = json.optString("job_id").trim()
        val statusStr = json.optString("status").uppercase()
        if (statusStr == "GPU_UNAVAILABLE") {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.TEMPORARILY_UNAVAILABLE,
                errorMessage = json.optString("error_message").ifBlank {
                    "GPU_UNAVAILABLE on Tier 2 Worker. Use Tier 1 Media3 Ken Burns fallback."
                },
                httpCode = httpCode
            )
        }
        if (jobId.isBlank()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Tier 2 Worker response missing job_id.",
                httpCode = httpCode
            )
        }
        return ProviderSubmissionOutcome.Accepted(
            providerJobId = jobId,
            initialStatus = when (statusStr) {
                "RUNNING" -> VideoJobStatus.PROCESSING
                "COMPLETED" -> VideoJobStatus.COMPLETED
                else -> VideoJobStatus.QUEUED
            },
            queuePosition = null,
            progressPercent = null,
            statusMessage = "Submitted to Tier 2 Open-Source Video Worker ($statusStr)."
        )
    }

    override fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome {
        if (httpCode !in 200..299) {
            return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Tier 2 Worker poll failed (HTTP $httpCode).",
                isRetryable = httpCode >= 500,
                httpCode = httpCode
            )
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Invalid poll JSON from Tier 2 Worker.",
                isRetryable = false,
                httpCode = httpCode
            )

        return when (json.optString("status").uppercase()) {
            "COMPLETED" -> {
                val jobId = json.optString("job_id")
                val resultPath = json.optString("output_file_path").ifBlank { "/v1/jobs/$jobId/result" }
                ProviderPollOutcome.Completed(
                    remoteVideoUrl = resultPath,
                    statusMessage = "Tier 2 Open-Source Cloud GPU MP4 ready for validation."
                )
            }
            "GPU_UNAVAILABLE" -> ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.TEMPORARILY_UNAVAILABLE,
                errorMessage = json.optString("error_message").ifBlank {
                    "GPU_UNAVAILABLE: Free GPU unavailable; safely fall back to Tier 1 Media3 Ken Burns."
                },
                isRetryable = true,
                httpCode = httpCode
            )
            "FAILED" -> ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = json.optString("error_message").ifBlank { "Tier 2 video generation failed." },
                isRetryable = false,
                httpCode = httpCode
            )
            "PAUSED" -> ProviderPollOutcome.Cancelled(
                statusMessage = "Tier 2 video job paused."
            )
            "RUNNING", "RETRYING" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.PROCESSING,
                queuePosition = null,
                progressPercent = null,
                statusMessage = "Rendering on Tier 2 Open-Source Cloud GPU."
            )
            else -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.QUEUED,
                queuePosition = null,
                progressPercent = null,
                statusMessage = "Queued on Tier 2 Open-Source Cloud Worker."
            )
        }
    }

    companion object {
        const val PROVIDER_ID = "tier2-open-source-video"
        const val MODEL_LTX_VIDEO = "ltx_video"
        const val MODEL_WAN_2_1_1_3B = "wan_2_1_1_3b"
    }
}
