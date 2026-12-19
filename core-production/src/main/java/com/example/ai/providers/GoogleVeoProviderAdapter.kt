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

class GoogleVeoProviderAdapter(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : GenerationProviderAdapter {

    override val provider: AiModelProvider = AiModelProvider(
        id = "google-veo",
        name = "Google Veo",
        engineModel = "veo-2-ultra-cinema",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.AUTH_REQUIRED,
        statusDetail = "Google Veo 1080p/4K Video Engine. Requires authorized HTTPS backend proxy URL + encrypted credential in Provider Control Center.",
        supportedModes = listOf(
            GenerationMode.TEXT_TO_VIDEO,
            GenerationMode.IMAGE_TO_VIDEO,
            GenerationMode.FIRST_LAST_FRAME
        ),
        supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
        supportedResolutions = listOf("1080p Cinematic", "4K UHD Master"),
        supportedDurationsSeconds = listOf(5, 10, 15),
        pricingPerUnit = "$0.05 / sec (Vertex AI Veo Tier)",
        configInstructions = "Google Veo operates via authorized Vertex AI / Enterprise HTTPS backend proxy. Configure endpoint URL + encrypted key in Provider Configuration.",
        isApiKeyConfigured = false,
        documentationUrl = "https://deepmind.google/technologies/veo/"
    )

    override suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Google Veo is a specialized video generation model.", isRetryable = false)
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
            put("characterVisualSummary", request.characterVisualSummary ?: "")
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
            filePrefix = "veo",
            fileExtension = "mp4",
            durationSeconds = request.durationSeconds,
            client = httpClient
        )

        val elapsed = System.currentTimeMillis() - started
        val tracker = ApiUsageTracker.getInstance()
        val estCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_GOOGLE_VEO,
            videoSeconds = request.durationSeconds
        )
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GOOGLE_VEO,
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
        filePrefix = "veo",
        fileExtension = "mp4",
        client = httpClient
    )
}
