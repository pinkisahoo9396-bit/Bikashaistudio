package com.example.ai.providers

import android.content.Context
import com.example.ai.ApiUsageTracker
import com.example.data.models.AiModelProvider
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.data.models.ImageGenerationRequest
import com.example.data.models.ProviderConnectionStatus
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject

class RunwayGen3Adapter(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : GenerationProviderAdapter {
    override val provider = AiModelProvider(
        id = "runway-gen3",
        name = "Runway Gen-3 Alpha",
        engineModel = "gen3-alpha-turbo",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.AUTH_REQUIRED,
        statusDetail = "Runway Gen-3 Alpha Cinematic Video Node. Configure HTTPS backend proxy + encrypted key in Provider Control Center.",
        supportedModes = listOf(GenerationMode.TEXT_TO_VIDEO, GenerationMode.IMAGE_TO_VIDEO),
        supportedAspectRatios = listOf("16:9", "9:16"),
        supportedResolutions = listOf("720p Turbo", "1080p Cinema Master"),
        supportedDurationsSeconds = listOf(5, 10),
        pricingPerUnit = "$0.05 / sec (Runway Token Tier)",
        configInstructions = "Enter Runway Gen-3 HTTPS proxy endpoint URL and encrypted API key in Provider Configuration.",
        isApiKeyConfigured = false,
        documentationUrl = "https://runwayml.com"
    )

    override suspend fun generateImage(context: Context, request: ImageGenerationRequest, customApiKey: String?): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Runway Gen-3 is a specialized video generation model.", isRetryable = false)
    }

    override suspend fun generateVideo(context: Context, request: VideoGenerationRequest, customApiKey: String?): ProviderGenerationResult =
        generateVideoWithEndpoint(context, request, customApiKey, null, httpClient)

    override suspend fun generateVideoWithEndpoint(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("providerId", provider.id)
            put("model", provider.engineModel)
            put("projectId", request.projectId)
            put("prompt", request.prompt)
            put("cameraMovement", request.cameraMovement)
            put("durationSeconds", request.durationSeconds)
            put("aspectRatio", request.aspectRatio)
            put("resolution", request.resolution)
            put("firstFrameUri", request.firstFrameUri ?: "")
        }
        val result = BackendProxyHttpTransport.submitMediaGeneration(
            context = context,
            providerName = provider.name,
            endpointUrl = endpointUrl,
            bearerToken = customApiKey,
            payload = payload,
            outputSubdir = "adya_generated_assets",
            filePrefix = "runway",
            fileExtension = "mp4",
            durationSeconds = request.durationSeconds,
            client = httpClient
        )
        val tracker = ApiUsageTracker.getInstance()
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_RUNWAY,
            engineNumber = 12,
            operation = "generateVideo(${request.durationSeconds}s)",
            durationMs = System.currentTimeMillis() - started,
            isSuccess = result !is ProviderGenerationResult.Error,
            costOverride = if (result is ProviderGenerationResult.Error) 0.0 else tracker.calculateEstimatedCost(ApiUsageTracker.SERVICE_RUNWAY, videoSeconds = request.durationSeconds),
            errorMessage = (result as? ProviderGenerationResult.Error)?.errorMessage
        )
        result
    }

    override suspend fun pollJobStatus(jobId: String, customApiKey: String?): ProviderGenerationResult =
        pollJobStatusWithEndpoint(null, jobId, customApiKey, null, httpClient)

    override suspend fun pollJobStatusWithEndpoint(
        context: Context?,
        jobId: String,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = BackendProxyHttpTransport.pollAsyncJob(
        context = context,
        providerName = provider.name,
        endpointUrl = endpointUrl,
        jobId = jobId,
        bearerToken = customApiKey,
        outputSubdir = "adya_generated_assets",
        filePrefix = "runway",
        fileExtension = "mp4",
        client = httpClient
    )
}

class LumaDreamMachineAdapter(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : GenerationProviderAdapter {
    override val provider = AiModelProvider(
        id = "luma-dream-machine",
        name = "Luma Dream Machine",
        engineModel = "dream-machine-v1.5",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.AUTH_REQUIRED,
        statusDetail = "Luma Dream Machine 3D Camera Vector Engine. Configure HTTPS backend proxy + encrypted key in Provider Control Center.",
        supportedModes = listOf(GenerationMode.TEXT_TO_VIDEO, GenerationMode.IMAGE_TO_VIDEO),
        supportedAspectRatios = listOf("16:9", "9:16"),
        supportedResolutions = listOf("1080p HDR"),
        supportedDurationsSeconds = listOf(5),
        pricingPerUnit = "$0.04 / sec (Luma Token Tier)",
        configInstructions = "Enter Luma Dream Machine HTTPS proxy URL and encrypted API key in Provider Configuration.",
        isApiKeyConfigured = false,
        documentationUrl = "https://lumalabs.ai"
    )

    override suspend fun generateImage(context: Context, request: ImageGenerationRequest, customApiKey: String?): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Luma Dream Machine is a video generation engine.", isRetryable = false)
    }

    override suspend fun generateVideo(context: Context, request: VideoGenerationRequest, customApiKey: String?): ProviderGenerationResult =
        generateVideoWithEndpoint(context, request, customApiKey, null, httpClient)

    override suspend fun generateVideoWithEndpoint(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("providerId", provider.id)
            put("model", provider.engineModel)
            put("projectId", request.projectId)
            put("prompt", request.prompt)
            put("cameraMovement", request.cameraMovement)
            put("durationSeconds", request.durationSeconds)
            put("aspectRatio", request.aspectRatio)
            put("resolution", request.resolution)
            put("firstFrameUri", request.firstFrameUri ?: "")
        }
        val result = BackendProxyHttpTransport.submitMediaGeneration(
            context = context,
            providerName = provider.name,
            endpointUrl = endpointUrl,
            bearerToken = customApiKey,
            payload = payload,
            outputSubdir = "adya_generated_assets",
            filePrefix = "luma",
            fileExtension = "mp4",
            durationSeconds = request.durationSeconds,
            client = httpClient
        )
        val tracker = ApiUsageTracker.getInstance()
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_LUMA,
            engineNumber = 12,
            operation = "generateVideo(${request.durationSeconds}s)",
            durationMs = System.currentTimeMillis() - started,
            isSuccess = result !is ProviderGenerationResult.Error,
            costOverride = if (result is ProviderGenerationResult.Error) 0.0 else tracker.calculateEstimatedCost(ApiUsageTracker.SERVICE_LUMA, videoSeconds = request.durationSeconds),
            errorMessage = (result as? ProviderGenerationResult.Error)?.errorMessage
        )
        result
    }

    override suspend fun pollJobStatus(jobId: String, customApiKey: String?): ProviderGenerationResult =
        pollJobStatusWithEndpoint(null, jobId, customApiKey, null, httpClient)

    override suspend fun pollJobStatusWithEndpoint(
        context: Context?,
        jobId: String,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = BackendProxyHttpTransport.pollAsyncJob(
        context = context,
        providerName = provider.name,
        endpointUrl = endpointUrl,
        jobId = jobId,
        bearerToken = customApiKey,
        outputSubdir = "adya_generated_assets",
        filePrefix = "luma",
        fileExtension = "mp4",
        client = httpClient
    )
}

class MidjourneyEnterpriseAdapter(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : GenerationProviderAdapter {
    override val provider = AiModelProvider(
        id = "midjourney-enterprise",
        name = "Midjourney Enterprise API",
        engineModel = "midjourney-v6.1",
        category = GenerationMediaType.IMAGE,
        status = ProviderConnectionStatus.AUTH_REQUIRED,
        statusDetail = "Requires Midjourney Enterprise API credential + HTTPS backend proxy endpoint.",
        supportedModes = listOf(GenerationMode.TEXT_TO_IMAGE, GenerationMode.IMAGE_TO_IMAGE),
        supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3"),
        supportedResolutions = listOf("1K Standard", "2K Upscaled", "4K Master"),
        pricingPerUnit = "$0.04 / image (Fast GPU)",
        configInstructions = "To connect Midjourney, configure your Enterprise API key and HTTPS backend URL in Provider Configuration.",
        isApiKeyConfigured = false,
        documentationUrl = "https://midjourney.com"
    )

    override suspend fun generateImage(context: Context, request: ImageGenerationRequest, customApiKey: String?): ProviderGenerationResult =
        generateImageWithEndpoint(context, request, customApiKey, null, httpClient)

    override suspend fun generateImageWithEndpoint(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("providerId", provider.id)
            put("model", provider.engineModel)
            put("projectId", request.projectId)
            put("prompt", request.prompt)
            put("negativePrompt", request.negativePrompt ?: "")
            put("aspectRatio", request.aspectRatio)
            put("resolution", request.resolution)
            put("visualStyle", request.visualStyle)
            put("referenceImageUri", request.referenceImageUri ?: "")
        }
        val result = BackendProxyHttpTransport.submitMediaGeneration(
            context = context,
            providerName = provider.name,
            endpointUrl = endpointUrl,
            bearerToken = customApiKey,
            payload = payload,
            outputSubdir = "adya_generated_assets",
            filePrefix = "mj",
            fileExtension = "png",
            client = httpClient
        )
        ApiUsageTracker.getInstance().trackRequest(
            serviceName = provider.name,
            engineNumber = 11,
            operation = "generateImage(${request.resolution})",
            durationMs = System.currentTimeMillis() - started,
            isSuccess = result !is ProviderGenerationResult.Error,
            costOverride = if (result is ProviderGenerationResult.Error) 0.0 else 0.04,
            errorMessage = (result as? ProviderGenerationResult.Error)?.errorMessage
        )
        result
    }

    override suspend fun generateVideo(context: Context, request: VideoGenerationRequest, customApiKey: String?): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Midjourney is an image synthesis engine.", isRetryable = false)
    }

    override suspend fun pollJobStatus(jobId: String, customApiKey: String?): ProviderGenerationResult =
        pollJobStatusWithEndpoint(null, jobId, customApiKey, null, httpClient)

    override suspend fun pollJobStatusWithEndpoint(
        context: Context?,
        jobId: String,
        customApiKey: String?,
        endpointUrl: String?,
        httpClient: OkHttpClient
    ): ProviderGenerationResult = BackendProxyHttpTransport.pollAsyncJob(
        context = context,
        providerName = provider.name,
        endpointUrl = endpointUrl,
        jobId = jobId,
        bearerToken = customApiKey,
        outputSubdir = "adya_generated_assets",
        filePrefix = "mj",
        fileExtension = "png",
        client = httpClient
    )
}
