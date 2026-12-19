package com.example.video23

import org.json.JSONArray
import org.json.JSONObject

/**
 * Unified interface for every authorized AI video generation provider adapter.
 * Each adapter implements ONLY officially documented REST request/response contracts
 * and routes execution through [SecureVideoBackendGateway] so API secrets never touch the client.
 */
interface RealVideoProviderAdapter {
    val providerId: String
    val displayName: String
    val officialDocsUrl: String
    val officialApiBaseUrl: String
    val models: List<VideoModelSpec>
    val characterConsistencyNote: String

    fun modelById(modelId: String): VideoModelSpec? = models.firstOrNull { it.modelId == modelId }

    fun officialSubmitPath(request: VideoGenerationRequestSpec): String
    fun officialPollPath(providerJobId: String, modelId: String): String
    fun officialCancelPath(providerJobId: String): String?
    fun extraProtocolHeaders(): Map<String, String> = emptyMap()

    fun buildProviderPayload(request: VideoGenerationRequestSpec, model: VideoModelSpec): JSONObject
    fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome
    fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome
}

/**
 * 1. Google Veo Adapter
 * Official Gemini API REST documentation:
 * - Submit: POST https://generativelanguage.googleapis.com/v1beta/models/{model}:predictLongRunning
 * - Poll:   GET  https://generativelanguage.googleapis.com/v1beta/{operationName}
 */
class GoogleVeoVideoAdapter : RealVideoProviderAdapter {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Google Veo"
    override val officialDocsUrl: String = "https://ai.google.dev/gemini-api/docs/video"
    override val officialApiBaseUrl: String = "https://generativelanguage.googleapis.com/v1beta"
    override val characterConsistencyNote: String =
        "Google Veo 3.1 supports up to 3 reference images via instances[].referenceImages. " +
            "Visual consistency varies by prompt phrasing, lighting, and shot angle; exact likeness is not guaranteed."

    override val models: List<VideoModelSpec> = listOf(
        VideoModelSpec(
            modelId = "veo-3.1-generate-preview",
            displayName = "Veo 3.1 Preview",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("720p", "1080p"),
            supportedDurationsSeconds = listOf(4, 6, 8),
            supportedFrameRates = emptyList(),
            supportsNegativePrompt = true,
            supportsStartingImage = true,
            supportsEndFrameImage = false,
            supportsReferenceImages = true,
            maxReferenceImages = 3,
            supportsSlowMotion = true,
            supportsNativeCameraParameters = false,
            supportsCancellation = false,
            supportsProgressPercentage = false,
            reliablePricePerSecondUsd = null,
            officialEndpointSummary = "POST /v1beta/models/veo-3.1-generate-preview:predictLongRunning",
            capabilitiesNote = "720p/1080p, 4/6/8s, up to 3 referenceImages, negativePrompt supported. Async long-running operation."
        )
    )

    override fun officialSubmitPath(request: VideoGenerationRequestSpec): String =
        "/models/${request.modelId}:predictLongRunning"

    override fun officialPollPath(providerJobId: String, modelId: String): String {
        val clean = providerJobId.trim().trimStart('/')
        return if (clean.startsWith("models/")) "/$clean" else "/models/$modelId/operations/$clean"
    }

    override fun officialCancelPath(providerJobId: String): String? = null

    override fun buildProviderPayload(
        request: VideoGenerationRequestSpec,
        model: VideoModelSpec
    ): JSONObject {
        val instance = JSONObject().apply {
            put("prompt", request.compileCinematicPrompt(model))
            val startImgUri = request.startingImageUri
            if (request.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO && !startImgUri.isNullOrBlank()) {
                put("image", JSONObject().apply { put("uri", startImgUri.trim()) })
            }
            val refUris = request.eligibleReferenceImageUris(model)
            if (refUris.isNotEmpty()) {
                val refsArray = JSONArray()
                refUris.forEach { uri ->
                    refsArray.put(
                        JSONObject().apply {
                            put("image", JSONObject().apply { put("uri", uri) })
                            put("referenceType", "ASSET")
                        }
                    )
                }
                put("referenceImages", refsArray)
            }
        }
        val parameters = JSONObject().apply {
            put("aspectRatio", request.aspectRatio)
            put("durationSeconds", request.durationSeconds)
            put("resolution", request.resolution)
            put("sampleCount", 1)
            val negPrompt = request.negativePrompt
            if (model.supportsNegativePrompt && !negPrompt.isNullOrBlank()) {
                put("negativePrompt", negPrompt.trim())
            }
        }
        return JSONObject().apply {
            put("instances", JSONArray().put(instance))
            put("parameters", parameters)
        }
    }

    override fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToRejected(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Google Veo returned invalid JSON response.",
                httpCode = httpCode
            )
        val opName = json.optString("name").trim()
        if (opName.isEmpty()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Google Veo response missing long-running operation name.",
                httpCode = httpCode
            )
        }
        return ProviderSubmissionOutcome.Accepted(
            providerJobId = opName,
            initialStatus = VideoJobStatus.SUBMITTED,
            queuePosition = null,
            progressPercent = null,
            statusMessage = "Submitted to Google Veo long-running operation queue."
        )
    }

    override fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToPollFailed(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Google Veo poll returned invalid JSON.",
                httpCode = httpCode
            )
        val errorObj = json.optJSONObject("error")
        if (errorObj != null) {
            val code = errorObj.optInt("code", 500)
            val msg = errorObj.optString("message").ifBlank { "Google Veo operation failed." }
            return ProviderPollOutcome.Failed(
                providerStatus = classifyStatusFromHttp(code, msg),
                errorMessage = msg,
                isRetryable = code in setOf(429, 500, 503),
                httpCode = code
            )
        }
        val done = json.optBoolean("done", false)
        if (!done) {
            return ProviderPollOutcome.InProgress(
                status = VideoJobStatus.PROCESSING,
                queuePosition = null,
                progressPercent = null,
                statusMessage = "Google Veo operation in progress (provider does not report percentage progress)."
            )
        }
        val videoUri = json.optJSONObject("response")
            ?.optJSONObject("generateVideoResponse")
            ?.optJSONArray("generatedSamples")
            ?.optJSONObject(0)
            ?.optJSONObject("video")
            ?.optString("uri")
            ?.trim()
            .orEmpty()
        if (videoUri.isEmpty()) {
            return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Google Veo operation finished without a generated video URI."
            )
        }
        return ProviderPollOutcome.Completed(
            remoteVideoUrl = videoUri,
            statusMessage = "Google Veo video generation completed."
        )
    }

    companion object {
        const val PROVIDER_ID = "google-veo"
    }
}

/**
 * 2. BytePlus ModelArk Seedance Adapter
 * Official BytePlus ModelArk REST documentation:
 * - Submit: POST   https://ark.ap-southeast.bytepluses.com/api/v3/contents/generations/tasks
 * - Poll:   GET    https://ark.ap-southeast.bytepluses.com/api/v3/contents/generations/tasks/{id}
 * - Cancel: DELETE https://ark.ap-southeast.bytepluses.com/api/v3/contents/generations/tasks/{id}
 */
class SeedanceVideoAdapter : RealVideoProviderAdapter {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Seedance (BytePlus ModelArk)"
    override val officialDocsUrl: String = "https://docs.byteplus.com/en/docs/ModelArk"
    override val officialApiBaseUrl: String = "https://ark.ap-southeast.bytepluses.com/api/v3"
    override val characterConsistencyNote: String =
        "Seedance supports multimodal content image_url references (first frame / reference images). " +
            "Character consistency depends on reference clarity, model tier, and prompt alignment."

    override val models: List<VideoModelSpec> = listOf(
        VideoModelSpec(
            modelId = "seedance-1-5-pro",
            displayName = "Seedance 1.5 Pro",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3"),
            supportedResolutions = listOf("720p", "1080p"),
            supportedDurationsSeconds = listOf(5, 10),
            supportedFrameRates = emptyList(),
            supportsNegativePrompt = false,
            supportsStartingImage = true,
            supportsEndFrameImage = true,
            supportsReferenceImages = true,
            maxReferenceImages = 4,
            supportsSlowMotion = true,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = false,
            reliablePricePerSecondUsd = null,
            officialEndpointSummary = "POST /api/v3/contents/generations/tasks",
            capabilitiesNote = "720p/1080p, 5/10s, multimodal content array with text + image_url references, task cancellation."
        )
    )

    override fun officialSubmitPath(request: VideoGenerationRequestSpec): String =
        "/contents/generations/tasks"

    override fun officialPollPath(providerJobId: String, modelId: String): String =
        "/contents/generations/tasks/${providerJobId.trim()}"

    override fun officialCancelPath(providerJobId: String): String =
        "/contents/generations/tasks/${providerJobId.trim()}"

    override fun buildProviderPayload(
        request: VideoGenerationRequestSpec,
        model: VideoModelSpec
    ): JSONObject {
        val contentArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("type", "text")
                    put("text", request.compileCinematicPrompt(model))
                }
            )
            val startImageUri = request.startingImageUri
            if (request.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO && !startImageUri.isNullOrBlank()) {
                put(
                    JSONObject().apply {
                        put("type", "image_url")
                        put("image_url", JSONObject().apply { put("url", startImageUri.trim()) })
                        put("role", "first_frame")
                    }
                )
            }
            request.eligibleReferenceImageUris(model).forEach { uri ->
                put(
                    JSONObject().apply {
                        put("type", "image_url")
                        put("image_url", JSONObject().apply { put("url", uri) })
                        put("role", "reference_image")
                    }
                )
            }
        }
        return JSONObject().apply {
            put("model", request.modelId)
            put("content", contentArray)
            put("ratio", request.aspectRatio)
            put("duration", request.durationSeconds)
            put("resolution", request.resolution)
        }
    }

    override fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToRejected(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Seedance returned invalid JSON response.",
                httpCode = httpCode
            )
        val taskId = json.optString("id").trim()
        if (taskId.isEmpty()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Seedance response missing task id.",
                httpCode = httpCode
            )
        }
        val status = mapSeedanceStatus(json.optString("status"))
        return ProviderSubmissionOutcome.Accepted(
            providerJobId = taskId,
            initialStatus = status,
            queuePosition = null,
            progressPercent = null,
            statusMessage = "Seedance task accepted (status: ${status.displayLabel})."
        )
    }

    override fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToPollFailed(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Seedance poll returned invalid JSON.",
                httpCode = httpCode
            )
        return when (json.optString("status").lowercase()) {
            "succeeded", "completed" -> {
                val url = json.optJSONObject("content")?.optString("video_url")?.trim().orEmpty()
                if (url.isEmpty()) {
                    ProviderPollOutcome.Failed(
                        providerStatus = VideoProviderStatus.FAILED,
                        errorMessage = "Seedance succeeded without a video_url in content."
                    )
                } else {
                    ProviderPollOutcome.Completed(
                        remoteVideoUrl = url,
                        statusMessage = "Seedance video generation succeeded."
                    )
                }
            }
            "cancelled", "canceled" -> ProviderPollOutcome.Cancelled("Seedance task cancelled.")
            "failed" -> {
                val errMsg = json.optJSONObject("error")?.optString("message")
                    ?.ifBlank { null } ?: "Seedance generation failed."
                ProviderPollOutcome.Failed(
                    providerStatus = VideoProviderStatus.FAILED,
                    errorMessage = errMsg,
                    isRetryable = true
                )
            }
            "queued" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.QUEUED,
                progressPercent = null,
                statusMessage = "Queued in BytePlus ModelArk Seedance."
            )
            "running", "processing" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.PROCESSING,
                progressPercent = null,
                statusMessage = "Processing in BytePlus ModelArk Seedance."
            )
            else -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.UNKNOWN,
                progressPercent = null,
                statusMessage = "Unrecognized Seedance status: ${json.optString("status")}"
            )
        }
    }

    private fun mapSeedanceStatus(raw: String): VideoJobStatus = when (raw.lowercase()) {
        "queued" -> VideoJobStatus.QUEUED
        "running", "processing" -> VideoJobStatus.PROCESSING
        "succeeded", "completed" -> VideoJobStatus.COMPLETED
        "failed" -> VideoJobStatus.FAILED
        "cancelled", "canceled" -> VideoJobStatus.CANCELLED
        else -> VideoJobStatus.SUBMITTED
    }

    companion object {
        const val PROVIDER_ID = "seedance-video"
    }
}

/**
 * 3. Runway Dev API Adapter
 * Official Runway Dev API REST documentation:
 * - Text-to-Video:  POST   https://api.dev.runwayml.com/v1/text_to_video
 * - Image-to-Video: POST   https://api.dev.runwayml.com/v1/image_to_video
 * - Poll Task:      GET    https://api.dev.runwayml.com/v1/tasks/{id}
 * - Cancel Task:    DELETE https://api.dev.runwayml.com/v1/tasks/{id}
 * - Header:         X-Runway-Version: 2024-11-06
 */
class RunwayVideoAdapter : RealVideoProviderAdapter {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Runway"
    override val officialDocsUrl: String = "https://docs.dev.runwayml.com/"
    override val officialApiBaseUrl: String = "https://api.dev.runwayml.com/v1"
    override val characterConsistencyNote: String =
        "Runway Image-to-Video anchors visual identity via promptImage (first frame). " +
            "Multi-character reference arrays are not natively supported on standard endpoints; consistency depends on starting frame fidelity."

    override val models: List<VideoModelSpec> = listOf(
        VideoModelSpec(
            modelId = "gen4.5",
            displayName = "Runway Gen-4.5",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("720p"),
            supportedDurationsSeconds = listOf(5, 10),
            supportedFrameRates = emptyList(),
            supportsNegativePrompt = false,
            supportsStartingImage = true,
            supportsEndFrameImage = false,
            supportsReferenceImages = true,
            maxReferenceImages = 1,
            supportsSlowMotion = false,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = true,
            reliablePricePerSecondUsd = null,
            officialEndpointSummary = "POST /v1/text_to_video & POST /v1/image_to_video",
            capabilitiesNote = "720p (1280:720 / 720:1280), 5s or 10s, supports task progress and DELETE cancellation."
        ),
        VideoModelSpec(
            modelId = "gen4_turbo",
            displayName = "Runway Gen-4 Turbo (Image-to-Video)",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(VideoGenerationKind.IMAGE_TO_VIDEO),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
            supportedResolutions = listOf("720p"),
            supportedDurationsSeconds = listOf(5, 10),
            supportedFrameRates = emptyList(),
            supportsNegativePrompt = false,
            supportsStartingImage = true,
            supportsEndFrameImage = false,
            supportsReferenceImages = true,
            maxReferenceImages = 1,
            supportsSlowMotion = false,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = true,
            reliablePricePerSecondUsd = null,
            officialEndpointSummary = "POST /v1/image_to_video",
            capabilitiesNote = "Image-to-Video only, 720p, 5s/10s, requires starting promptImage, supports cancellation."
        )
    )

    override fun extraProtocolHeaders(): Map<String, String> = mapOf(
        "X-Runway-Version" to "2024-11-06"
    )

    override fun officialSubmitPath(request: VideoGenerationRequestSpec): String {
        return if (request.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO || !request.startingImageUri.isNullOrBlank()) {
            "/image_to_video"
        } else {
            "/text_to_video"
        }
    }

    override fun officialPollPath(providerJobId: String, modelId: String): String =
        "/tasks/${providerJobId.trim()}"

    override fun officialCancelPath(providerJobId: String): String =
        "/tasks/${providerJobId.trim()}"

    override fun buildProviderPayload(
        request: VideoGenerationRequestSpec,
        model: VideoModelSpec
    ): JSONObject {
        val ratio = when (request.aspectRatio) {
            "9:16" -> "720:1280"
            "1:1" -> "960:960"
            else -> "1280:720"
        }
        return JSONObject().apply {
            put("model", request.modelId)
            put("promptText", request.compileCinematicPrompt(model))
            put("ratio", ratio)
            put("duration", request.durationSeconds)
            val startImg = request.startingImageUri?.trim().takeIf { !it.isNullOrBlank() }
                ?: request.eligibleReferenceImageUris(model).firstOrNull()
            if (!startImg.isNullOrBlank()) {
                put("promptImage", startImg)
            }
        }
    }

    override fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToRejected(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Runway returned invalid JSON response.",
                httpCode = httpCode
            )
        val taskId = json.optString("id").trim()
        if (taskId.isEmpty()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Runway response missing task id.",
                httpCode = httpCode
            )
        }
        return ProviderSubmissionOutcome.Accepted(
            providerJobId = taskId,
            initialStatus = VideoJobStatus.SUBMITTED,
            statusMessage = "Runway task submitted."
        )
    }

    override fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToPollFailed(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Runway poll returned invalid JSON.",
                httpCode = httpCode
            )
        val progressPct = if (json.has("progress") && !json.isNull("progress")) {
            val rawProgress = json.optDouble("progress", -1.0)
            if (rawProgress in 0.0..1.0) (rawProgress * 100.0).toInt().coerceIn(0, 100) else null
        } else {
            null
        }
        return when (json.optString("status").uppercase()) {
            "SUCCEEDED" -> {
                val url = json.optJSONArray("output")?.optString(0)?.trim().orEmpty()
                if (url.isEmpty()) {
                    ProviderPollOutcome.Failed(
                        providerStatus = VideoProviderStatus.FAILED,
                        errorMessage = "Runway task succeeded without an output video URL."
                    )
                } else {
                    ProviderPollOutcome.Completed(
                        remoteVideoUrl = url,
                        statusMessage = "Runway generation succeeded."
                    )
                }
            }
            "CANCELLED" -> ProviderPollOutcome.Cancelled("Runway task cancelled.")
            "FAILED" -> {
                val detail = json.optString("failure").ifBlank { json.optString("failureCode").ifBlank { "Runway task failed." } }
                ProviderPollOutcome.Failed(
                    providerStatus = VideoProviderStatus.FAILED,
                    errorMessage = detail,
                    isRetryable = true
                )
            }
            "PENDING", "THROTTLED" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.QUEUED,
                progressPercent = progressPct,
                statusMessage = "Queued in Runway (${json.optString("status")})."
            )
            "RUNNING" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.PROCESSING,
                progressPercent = progressPct,
                statusMessage = "Generating in Runway."
            )
            else -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.UNKNOWN,
                progressPercent = progressPct,
                statusMessage = "Unknown Runway status: ${json.optString("status")}"
            )
        }
    }

    companion object {
        const val PROVIDER_ID = "runway-gen3"
    }
}

/**
 * 4. Luma Labs Dream Machine Adapter
 * Official Luma Dream Machine REST documentation:
 * - Submit: POST   https://api.lumalabs.ai/dream-machine/v1/generations
 * - Poll:   GET    https://api.lumalabs.ai/dream-machine/v1/generations/{id}
 * - Delete: DELETE https://api.lumalabs.ai/dream-machine/v1/generations/{id}
 */
class LumaVideoAdapter : RealVideoProviderAdapter {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Luma Dream Machine"
    override val officialDocsUrl: String = "https://docs.lumalabs.ai/"
    override val officialApiBaseUrl: String = "https://api.lumalabs.ai/dream-machine/v1"
    override val characterConsistencyNote: String =
        "Luma Ray-2 supports keyframe conditioning (frame0 image). " +
            "Character consistency across multiple shots relies on prompt descriptors and keyframe continuity, and is not guaranteed."

    override val models: List<VideoModelSpec> = listOf(
        VideoModelSpec(
            modelId = "ray-2",
            displayName = "Luma Ray 2",
            providerId = PROVIDER_ID,
            supportedKinds = setOf(
                VideoGenerationKind.TEXT_TO_VIDEO,
                VideoGenerationKind.IMAGE_TO_VIDEO,
                VideoGenerationKind.SCENE_TO_VIDEO
            ),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3"),
            supportedResolutions = listOf("720p", "1080p"),
            supportedDurationsSeconds = listOf(5, 9),
            supportedFrameRates = emptyList(),
            supportsNegativePrompt = false,
            supportsStartingImage = true,
            supportsEndFrameImage = true,
            supportsReferenceImages = true,
            maxReferenceImages = 1,
            supportsSlowMotion = false,
            supportsNativeCameraParameters = false,
            supportsCancellation = true,
            supportsProgressPercentage = false,
            reliablePricePerSecondUsd = null,
            officialEndpointSummary = "POST /dream-machine/v1/generations",
            capabilitiesNote = "720p/1080p, 5s or 9s, keyframe image conditioning via keyframes.frame0, DELETE cancellation."
        )
    )

    override fun officialSubmitPath(request: VideoGenerationRequestSpec): String = "/generations"

    override fun officialPollPath(providerJobId: String, modelId: String): String =
        "/generations/${providerJobId.trim()}"

    override fun officialCancelPath(providerJobId: String): String =
        "/generations/${providerJobId.trim()}"

    override fun buildProviderPayload(
        request: VideoGenerationRequestSpec,
        model: VideoModelSpec
    ): JSONObject {
        val payload = JSONObject().apply {
            put("model", request.modelId)
            put("prompt", request.compileCinematicPrompt(model))
            put("aspect_ratio", request.aspectRatio)
            put("resolution", request.resolution)
            put("duration", "${request.durationSeconds}s")
        }
        val frame0Url = request.startingImageUri?.trim().takeIf { !it.isNullOrBlank() }
            ?: request.eligibleReferenceImageUris(model).firstOrNull()
        if (!frame0Url.isNullOrBlank()) {
            payload.put(
                "keyframes",
                JSONObject().apply {
                    put(
                        "frame0",
                        JSONObject().apply {
                            put("type", "image")
                            put("url", frame0Url)
                        }
                    )
                }
            )
        }
        return payload
    }

    override fun parseSubmissionResponse(httpCode: Int, rawBody: String): ProviderSubmissionOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToRejected(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Luma returned invalid JSON response.",
                httpCode = httpCode
            )
        val genId = json.optString("id").trim()
        if (genId.isEmpty()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Luma response missing generation id.",
                httpCode = httpCode
            )
        }
        return ProviderSubmissionOutcome.Accepted(
            providerJobId = genId,
            initialStatus = VideoJobStatus.SUBMITTED,
            statusMessage = "Luma Dream Machine generation queued."
        )
    }

    override fun parsePollResponse(httpCode: Int, rawBody: String): ProviderPollOutcome {
        if (httpCode !in 200..299) {
            return mapHttpFailureToPollFailed(httpCode, rawBody, displayName)
        }
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = "Luma poll returned invalid JSON.",
                httpCode = httpCode
            )
        return when (json.optString("state").lowercase()) {
            "completed" -> {
                val url = json.optJSONObject("assets")?.optString("video")?.trim().orEmpty()
                if (url.isEmpty()) {
                    ProviderPollOutcome.Failed(
                        providerStatus = VideoProviderStatus.FAILED,
                        errorMessage = "Luma completed without an assets.video URL."
                    )
                } else {
                    ProviderPollOutcome.Completed(
                        remoteVideoUrl = url,
                        statusMessage = "Luma Dream Machine generation completed."
                    )
                }
            }
            "failed" -> ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.FAILED,
                errorMessage = json.optString("failure_reason").ifBlank { "Luma generation failed." },
                isRetryable = true
            )
            "queued" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.QUEUED,
                progressPercent = null,
                statusMessage = "Queued in Luma Dream Machine."
            )
            "dreaming", "processing" -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.PROCESSING,
                progressPercent = null,
                statusMessage = "Rendering in Luma Dream Machine."
            )
            else -> ProviderPollOutcome.InProgress(
                status = VideoJobStatus.UNKNOWN,
                progressPercent = null,
                statusMessage = "Unknown Luma state: ${json.optString("state")}"
            )
        }
    }

    companion object {
        const val PROVIDER_ID = "luma-dream-machine"
    }
}

/**
 * Unified Video Provider Manager coordinating all authorized video generation adapters,
 * request validation, model capability enforcement, honest cost estimation, and availability checks.
 */
class VideoProviderManager(
    private val backendGateway: SecureVideoBackendGateway,
    adapters: List<RealVideoProviderAdapter> = listOf(
        GoogleVeoVideoAdapter(),
        SeedanceVideoAdapter(),
        RunwayVideoAdapter(),
        LumaVideoAdapter()
    )
) {
    private val adapterMap: Map<String, RealVideoProviderAdapter> = adapters.associateBy { it.providerId }
    val tier2OpenSourceAdapter: Tier2OpenSourceVideoAdapter = Tier2OpenSourceVideoAdapter()

    fun allAdapters(): List<RealVideoProviderAdapter> = adapterMap.values.toList()

    fun allAdaptersIncludingTier2(): List<RealVideoProviderAdapter> =
        if (adapterMap.containsKey(Tier2OpenSourceVideoAdapter.PROVIDER_ID)) {
            adapterMap.values.toList()
        } else {
            adapterMap.values.toList() + tier2OpenSourceAdapter
        }

    fun getAdapter(providerId: String): RealVideoProviderAdapter? =
        adapterMap[providerId] ?: if (providerId == Tier2OpenSourceVideoAdapter.PROVIDER_ID) {
            tier2OpenSourceAdapter
        } else {
            null
        }

    fun getModel(providerId: String, modelId: String): VideoModelSpec? =
        getAdapter(providerId)?.modelById(modelId)

    fun getCharacterConsistencyDisclosure(providerId: String): String {
        val adapter = getAdapter(providerId)
        return adapter?.characterConsistencyNote
            ?: "Character consistency depends on the selected video provider's reference-image capabilities and is never guaranteed."
    }

    /**
     * Estimates cost ONLY when reliable provider pricing is available; otherwise returns null
     * with an honest disclosure and still enforces explicit user approval before paid generation.
     */
    fun estimateCost(request: VideoGenerationRequestSpec): VideoCostEstimate {
        val model = getModel(request.providerId, request.modelId)
            ?: return VideoCostEstimate(
                isReliablePricingAvailable = false,
                estimatedUsd = null,
                pricingDisclosure = "Model not found; reliable pricing unavailable.",
                requiresUserApproval = true
            )
        val perSec = model.reliablePricePerSecondUsd
        return if (perSec != null && perSec > 0.0) {
            val est = perSec * request.durationSeconds
            VideoCostEstimate(
                isReliablePricingAvailable = true,
                estimatedUsd = est,
                pricingDisclosure = "Estimated $${"%.2f".format(est)} (${request.durationSeconds}s × $${"%.3f".format(perSec)}/s). Final billing depends on provider invoice.",
                requiresUserApproval = true
            )
        } else {
            VideoCostEstimate(
                isReliablePricingAvailable = false,
                estimatedUsd = null,
                pricingDisclosure = "Reliable live pricing is not published by ${model.providerId} for ${model.modelId}. Provider billing charges may apply upon submission.",
                requiresUserApproval = true
            )
        }
    }

    /**
     * Strict pre-submission validation against real provider/model capabilities and paid approval rules.
     */
    fun validateRequest(request: VideoGenerationRequestSpec): VideoRequestValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (request.projectId.isBlank()) errors += "Movie project ID is required."

        val adapter = getAdapter(request.providerId)
        if (adapter == null) {
            errors += "Unsupported video provider: ${request.providerId}."
            return VideoRequestValidationResult.Invalid(errors)
        }
        val model = adapter.modelById(request.modelId)
        if (model == null) {
            errors += "Unsupported model '${request.modelId}' for ${adapter.displayName}."
            return VideoRequestValidationResult.Invalid(errors)
        }

        if (request.generationKind !in model.supportedKinds) {
            errors += "${model.displayName} does not support ${request.generationKind.displayLabel}."
        }
        if (request.detailedPrompt.isBlank() && request.motionPrompt.isBlank()) {
            errors += "A detailed cinematic prompt or motion prompt is required."
        }
        if (request.aspectRatio !in model.supportedAspectRatios) {
            errors += "Aspect ratio '${request.aspectRatio}' is not supported by ${model.displayName} (supported: ${model.supportedAspectRatios.joinToString()})."
        }
        if (request.resolution !in model.supportedResolutions) {
            errors += "Resolution '${request.resolution}' is not supported by ${model.displayName} (supported: ${model.supportedResolutions.joinToString()})."
        }
        if (request.durationSeconds !in model.supportedDurationsSeconds) {
            errors += "Duration ${request.durationSeconds}s is not supported by ${model.displayName} (supported: ${model.supportedDurationsSeconds.joinToString { "${it}s" }})."
        }
        if (request.frameRate != null && request.frameRate !in model.supportedFrameRates) {
            errors += "Custom frame rate (${request.frameRate}fps) is not supported by ${model.displayName}."
        }
        if (!request.negativePrompt.isNullOrBlank() && !model.supportsNegativePrompt) {
            errors += "Negative prompt is not supported by ${model.displayName}."
        }
        if (request.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO) {
            if (!model.supportsStartingImage) {
                errors += "${model.displayName} does not support starting images."
            } else if (request.startingImageUri.isNullOrBlank()) {
                errors += "Image-to-Video requires a starting image."
            }
        }

        val unsupportedCameras = request.cameraControls.filterNot { it.isSupportedBy(model) }
        if (unsupportedCameras.isNotEmpty()) {
            errors += "Unsupported camera control(s) for ${model.displayName}: ${unsupportedCameras.joinToString { it.displayName }}."
        }

        val approvedCharRefs = request.characterReferences.filter { it.isApproved && !it.approvedReferenceImageUri.isNullOrBlank() }
        if (approvedCharRefs.isNotEmpty() && !model.supportsReferenceImages) {
            warnings += "${model.displayName} does not accept reference image uploads; character descriptions will be passed in text prompt only."
        } else if (approvedCharRefs.size > model.maxReferenceImages && model.maxReferenceImages > 0) {
            warnings += "${model.displayName} supports up to ${model.maxReferenceImages} reference image(s); extra character references will be described in text only."
        }

        val needsPaidApproval = !request.userApprovedPaidGeneration
        if (needsPaidApproval) {
            errors += "Explicit user approval is required before submitting a paid cloud video generation request."
        }

        if (errors.isNotEmpty()) {
            return VideoRequestValidationResult.Invalid(errors = errors, requiresPaidApproval = needsPaidApproval)
        }

        return VideoRequestValidationResult.Valid(
            compiledPrompt = request.compileCinematicPrompt(model),
            idempotencyKey = request.computeIdempotencyKey(),
            attachedReferenceUris = request.eligibleReferenceImageUris(model),
            warnings = warnings
        )
    }

    /**
     * Checks honest runtime availability for a provider via the trusted backend gateway.
     * Never returns [VideoProviderStatus.READY] unless the backend is configured and responds HTTP 2xx with ready=true.
     */
    suspend fun checkProviderAvailability(providerId: String): VideoProviderStatusReport {
        val adapter = getAdapter(providerId)
            ?: return VideoProviderStatusReport(
                providerId = providerId,
                providerName = providerId,
                status = VideoProviderStatus.NOT_SUPPORTED,
                detailMessage = "Provider '$providerId' is not registered in VideoProviderManager.",
                officialEndpointSummary = "N/A",
                backendConfigured = backendGateway.isBackendConfigured(),
                authenticationRequired = false
            )

        val endpointSummary = adapter.models.firstOrNull()?.officialEndpointSummary ?: adapter.officialApiBaseUrl
        if (!backendGateway.isBackendConfigured()) {
            val urlErr = backendGateway.validateBackendUrl(backendGateway.currentConfig().backendBaseUrl)
            return VideoProviderStatusReport(
                providerId = adapter.providerId,
                providerName = adapter.displayName,
                status = VideoProviderStatus.API_NOT_CONFIGURED,
                detailMessage = urlErr ?: "Trusted HTTPS video backend is not configured. Third-party API keys remain backend-only.",
                officialEndpointSummary = endpointSummary,
                backendConfigured = false,
                authenticationRequired = false
            )
        }

        val response = backendGateway.getProviderHealth(adapter.providerId)
        if (response.transportError != null) {
            return VideoProviderStatusReport(
                providerId = adapter.providerId,
                providerName = adapter.displayName,
                status = VideoProviderStatus.TEMPORARILY_UNAVAILABLE,
                detailMessage = response.transportError,
                officialEndpointSummary = endpointSummary,
                backendConfigured = true,
                authenticationRequired = false,
                latencyMs = response.latencyMs
            )
        }

        val parsedStatus = when (response.httpCode) {
            in 200..299 -> {
                val json = runCatching { JSONObject(response.body) }.getOrNull()
                val rawStatus = json?.optString("status")?.uppercase().orEmpty()
                val configuredOnServer = json?.optBoolean("configured", rawStatus == "READY") ?: false
                when {
                    rawStatus == "READY" || (configuredOnServer && rawStatus.isEmpty()) -> VideoProviderStatus.READY
                    rawStatus == "API_NOT_CONFIGURED" || !configuredOnServer -> VideoProviderStatus.API_NOT_CONFIGURED
                    rawStatus == "AUTHENTICATION_REQUIRED" -> VideoProviderStatus.AUTHENTICATION_REQUIRED
                    rawStatus == "QUOTA_EXCEEDED" -> VideoProviderStatus.QUOTA_EXCEEDED
                    rawStatus == "GENERATION_IN_PROGRESS" -> VideoProviderStatus.GENERATION_IN_PROGRESS
                    rawStatus == "NOT_SUPPORTED" -> VideoProviderStatus.NOT_SUPPORTED
                    rawStatus == "TEMPORARILY_UNAVAILABLE" -> VideoProviderStatus.TEMPORARILY_UNAVAILABLE
                    else -> VideoProviderStatus.FAILED
                }
            }
            401, 403 -> VideoProviderStatus.AUTHENTICATION_REQUIRED
            429 -> VideoProviderStatus.QUOTA_EXCEEDED
            501 -> VideoProviderStatus.NOT_SUPPORTED
            502, 503, 504 -> VideoProviderStatus.TEMPORARILY_UNAVAILABLE
            else -> VideoProviderStatus.FAILED
        }

        val detail = extractJsonDetail(response.body) ?: when (parsedStatus) {
            VideoProviderStatus.READY -> "${adapter.displayName} verified ready via trusted HTTPS backend (${response.latencyMs}ms)."
            VideoProviderStatus.API_NOT_CONFIGURED -> "${adapter.displayName} credentials are not configured on the trusted backend."
            VideoProviderStatus.AUTHENTICATION_REQUIRED -> "User authentication or App Check verification is required."
            VideoProviderStatus.QUOTA_EXCEEDED -> "${adapter.displayName} quota or rate limit exceeded."
            VideoProviderStatus.TEMPORARILY_UNAVAILABLE -> "${adapter.displayName} backend is temporarily unavailable."
            else -> "${adapter.displayName} status check returned HTTP ${response.httpCode}."
        }

        return VideoProviderStatusReport(
            providerId = adapter.providerId,
            providerName = adapter.displayName,
            status = parsedStatus,
            detailMessage = detail,
            officialEndpointSummary = endpointSummary,
            backendConfigured = true,
            authenticationRequired = parsedStatus == VideoProviderStatus.AUTHENTICATION_REQUIRED,
            latencyMs = response.latencyMs
        )
    }

    suspend fun checkAllProvidersAvailability(): List<VideoProviderStatusReport> {
        return allAdapters().map { checkProviderAvailability(it.providerId) }
    }

    suspend fun submitValidatedRequest(request: VideoGenerationRequestSpec): ProviderSubmissionOutcome {
        val adapter = adapterMap[request.providerId]
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.NOT_SUPPORTED,
                errorMessage = "Unsupported provider: ${request.providerId}"
            )
        val model = adapter.modelById(request.modelId)
            ?: return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.NOT_SUPPORTED,
                errorMessage = "Unsupported model '${request.modelId}' for ${adapter.displayName}"
            )
        if (!backendGateway.isBackendConfigured()) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.API_NOT_CONFIGURED,
                errorMessage = "${adapter.displayName}: API NOT CONFIGURED. Configure the trusted HTTPS video backend first."
            )
        }
        val payload = adapter.buildProviderPayload(request, model)
        val response = backendGateway.submitProviderJob(
            providerId = adapter.providerId,
            modelId = model.modelId,
            officialEndpointPath = adapter.officialSubmitPath(request),
            providerPayload = payload,
            extraHeaders = adapter.extraProtocolHeaders(),
            idempotencyKey = request.computeIdempotencyKey(),
            userApprovedPaid = request.userApprovedPaidGeneration
        )
        if (response.transportError != null) {
            return ProviderSubmissionOutcome.Rejected(
                providerStatus = VideoProviderStatus.TEMPORARILY_UNAVAILABLE,
                errorMessage = response.transportError,
                isRetryable = true,
                httpCode = response.httpCode.takeIf { it > 0 }
            )
        }
        return adapter.parseSubmissionResponse(response.httpCode, response.body)
    }

    suspend fun pollProviderJob(
        providerId: String,
        modelId: String,
        providerJobId: String
    ): ProviderPollOutcome {
        val adapter = adapterMap[providerId]
            ?: return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.NOT_SUPPORTED,
                errorMessage = "Unsupported provider: $providerId"
            )
        if (!backendGateway.isBackendConfigured()) {
            return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.API_NOT_CONFIGURED,
                errorMessage = "${adapter.displayName}: Trusted HTTPS backend is not configured."
            )
        }
        val response = backendGateway.pollProviderJob(
            providerId = providerId,
            modelId = modelId,
            providerJobId = providerJobId,
            officialPollPath = adapter.officialPollPath(providerJobId, modelId),
            extraHeaders = adapter.extraProtocolHeaders()
        )
        if (response.transportError != null) {
            return ProviderPollOutcome.Failed(
                providerStatus = VideoProviderStatus.TEMPORARILY_UNAVAILABLE,
                errorMessage = response.transportError,
                isRetryable = true,
                httpCode = response.httpCode.takeIf { it > 0 }
            )
        }
        return adapter.parsePollResponse(response.httpCode, response.body)
    }

    suspend fun cancelProviderJob(
        providerId: String,
        providerJobId: String
    ): ProviderCancelOutcome {
        val adapter = adapterMap[providerId]
            ?: return ProviderCancelOutcome.NotSupported("Unsupported provider: $providerId")
        val cancelPath = adapter.officialCancelPath(providerJobId)
            ?: return ProviderCancelOutcome.NotSupported("${adapter.displayName} does not support remote job cancellation.")
        if (!backendGateway.isBackendConfigured()) {
            return ProviderCancelOutcome.Failed("Trusted HTTPS backend is not configured.")
        }
        val response = backendGateway.cancelProviderJob(
            providerId = providerId,
            providerJobId = providerJobId,
            officialCancelPath = cancelPath,
            extraHeaders = adapter.extraProtocolHeaders()
        )
        return when {
            response.transportError != null -> ProviderCancelOutcome.Failed(response.transportError)
            response.httpCode in 200..299 -> ProviderCancelOutcome.Cancelled("${adapter.displayName} job $providerJobId cancelled.")
            else -> ProviderCancelOutcome.Failed(
                extractJsonDetail(response.body) ?: "Cancel request returned HTTP ${response.httpCode}."
            )
        }
    }
}

private fun classifyStatusFromHttp(httpCode: Int, message: String): VideoProviderStatus {
    return when {
        httpCode == 401 || httpCode == 403 -> VideoProviderStatus.AUTHENTICATION_REQUIRED
        httpCode == 429 || message.contains("quota", ignoreCase = true) -> VideoProviderStatus.QUOTA_EXCEEDED
        httpCode == 501 -> VideoProviderStatus.NOT_SUPPORTED
        httpCode in setOf(408, 502, 503, 504) -> VideoProviderStatus.TEMPORARILY_UNAVAILABLE
        message.contains("not configured", ignoreCase = true) -> VideoProviderStatus.API_NOT_CONFIGURED
        else -> VideoProviderStatus.FAILED
    }
}

private fun extractJsonDetail(rawBody: String): String? {
    val json = runCatching { JSONObject(rawBody) }.getOrNull() ?: return rawBody.trim().take(200).ifBlank { null }
    val nestedError = json.optJSONObject("error")?.optString("message")?.trim()
    if (!nestedError.isNullOrBlank()) return nestedError
    return listOf("message", "error", "detail", "failure")
        .firstNotNullOfOrNull { key -> json.optString(key).trim().takeIf { it.isNotBlank() && it != "null" } }
}

private fun mapHttpFailureToRejected(
    httpCode: Int,
    rawBody: String,
    providerName: String
): ProviderSubmissionOutcome.Rejected {
    val detail = extractJsonDetail(rawBody) ?: "$providerName returned HTTP $httpCode."
    val status = classifyStatusFromHttp(httpCode, detail)
    return ProviderSubmissionOutcome.Rejected(
        providerStatus = status,
        errorMessage = detail,
        isRetryable = httpCode in setOf(408, 429, 500, 502, 503, 504),
        httpCode = httpCode
    )
}

private fun mapHttpFailureToPollFailed(
    httpCode: Int,
    rawBody: String,
    providerName: String
): ProviderPollOutcome.Failed {
    val detail = extractJsonDetail(rawBody) ?: "$providerName status poll returned HTTP $httpCode."
    val status = classifyStatusFromHttp(httpCode, detail)
    return ProviderPollOutcome.Failed(
        providerStatus = status,
        errorMessage = detail,
        isRetryable = httpCode in setOf(408, 429, 500, 502, 503, 504),
        httpCode = httpCode
    )
}
