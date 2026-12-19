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

class SeedanceProviderAdapter(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : GenerationProviderAdapter {

    override val provider: AiModelProvider = AiModelProvider(
        id = "seedance-video",
        name = "Seedance AI Video",
        engineModel = "seedance-diffusion-v3",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.AUTH_REQUIRED,
        statusDetail = "Seedance High-Fidelity Cinematic Physics Diffusion. Configure HTTPS backend proxy URL + encrypted API Key in Provider Control Center.",
        supportedModes = listOf(
            GenerationMode.TEXT_TO_VIDEO,
            GenerationMode.IMAGE_TO_VIDEO
        ),
        supportedAspectRatios = listOf("16:9", "9:16", "4:3"),
        supportedResolutions = listOf("1080p Master", "4K Ultra HDR"),
        supportedDurationsSeconds = listOf(5, 10, 15),
        pricingPerUnit = "$0.04 / sec (Cloud Diffusion Quota)",
        configInstructions = "Seedance engine requires authorized HTTPS proxy endpoint URL and encrypted API secret.",
        isApiKeyConfigured = false,
        documentationUrl = "https://seedance.ai"
    )

    override suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Seedance is an AI video generation engine.", isRetryable = false)
    }

    override suspend fun generateVideo(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult = generateVideoWithEndpoint(
        context = context,
        request = request,
        customApiKey = customApiKey,
        endpointUrl = null,
        httpClient = httpClient
    )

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
            put("sceneId", request.sceneId ?: "")
            put("shotId", request.shotId ?: "")
            put("prompt", request.prompt)
            put("cameraMovement", request.cameraMovement)
            put("motionDescription", request.motionDescription)
            put("lightingAndAtmosphere", request.lightingAndAtmosphere)
            put("durationSeconds", request.durationSeconds)
            put("aspectRatio", request.aspectRatio)
            put("resolution", request.resolution)
            put("characterName", request.characterName ?: "")
            put("firstFrameUri", request.firstFrameUri ?: "")
            put("lastFrameUri", request.lastFrameUri ?: "")
        }

        val result = BackendProxyHttpTransport.submitMediaGeneration(
            context = context,
            providerName = provider.name,
            endpointUrl = endpointUrl,
            bearerToken = customApiKey,
            payload = payload,
            outputSubdir = "adya_generated_assets",
            filePrefix = "seedance",
            fileExtension = "mp4",
            durationSeconds = request.durationSeconds,
            client = httpClient
        )

        val elapsed = System.currentTimeMillis() - started
        val tracker = ApiUsageTracker.getInstance()
        val estCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_SEEDANCE,
            videoSeconds = request.durationSeconds
        )
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_SEEDANCE,
            engineNumber = 12,
            operation = "generateVideo(${request.durationSeconds}s)",
            durationMs = elapsed,
            isSuccess = result !is ProviderGenerationResult.Error,
            costOverride = if (result is ProviderGenerationResult.Error) 0.0 else estCost,
            errorMessage = (result as? ProviderGenerationResult.Error)?.errorMessage
        )
        result
    }

    override suspend fun pollJobStatus(
        jobId: String,
        customApiKey: String?
    ): ProviderGenerationResult = pollJobStatusWithEndpoint(
        context = null,
        jobId = jobId,
        customApiKey = customApiKey,
        endpointUrl = null,
        httpClient = httpClient
    )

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
        filePrefix = "seedance",
        fileExtension = "mp4",
        client = httpClient
    )
}
