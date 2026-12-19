package com.example.media.export17

import android.content.Context
import com.example.ai.providers.BackendProxyHttpTransport
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.models.ProviderConnectionStatus
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest
import okhttp3.OkHttpClient

/**
 * Connection readiness for an external cloud video generation / mastering provider.
 */
enum class ExternalVideoProviderStatus {
    READY,
    API_NOT_CONFIGURED,
    ENDPOINT_MISSING,
    UNAVAILABLE
}

data class ExternalVideoProviderDescriptor(
    val providerId: String,
    val displayName: String,
    val supports4K: Boolean,
    val maxResolution: ExportResolution,
    val status: ExternalVideoProviderStatus,
    val statusDetail: String
)

data class ExternalVideoGenerationRequest(
    val jobId: String,
    val providerId: String,
    val projectTitle: String,
    val promptSummary: String,
    val resolution: ExportResolution,
    val fps: Int,
    val sceneCount: Int
)

/**
 * Result from an external video generation provider.
 * Implementations MUST never simulate video files when credentials or endpoints are absent.
 */
sealed interface ExternalVideoGenerationResult {
    data class Completed(
        val providerId: String,
        val remoteAssetUrl: String,
        val localMp4Path: String?,
        val durationMs: Long
    ) : ExternalVideoGenerationResult

    data class NotConfigured(
        val providerId: String,
        val reason: String
    ) : ExternalVideoGenerationResult

    data class Failed(
        val providerId: String,
        val errorCode: String,
        val reason: String
    ) : ExternalVideoGenerationResult
}

/**
 * Clean integration contract for external AI/cloud video generation & mastering APIs
 * (e.g., Google Veo, Runway Gen-3, Luma Dream Machine, Seedance).
 */
interface ExternalVideoGenerationProvider {
    suspend fun inspectAvailableProviders(): List<ExternalVideoProviderDescriptor>
    suspend fun requestCloudVideoGeneration(
        request: ExternalVideoGenerationRequest
    ): ExternalVideoGenerationResult
}

/**
 * Registry-backed implementation that inspects configured provider credentials & HTTPS endpoints
 * and dispatches live authenticated HTTPS video generation requests via [BackendProxyHttpTransport].
 * Strictly refuses to simulate video generation when cloud API keys/endpoints are not configured.
 */
class RegistryBackedExternalVideoProvider(
    private val providerRegistry: GenerationProviderRegistry,
    private val context: Context? = providerRegistry.appContextOrNull(),
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : ExternalVideoGenerationProvider {

    override suspend fun inspectAvailableProviders(): List<ExternalVideoProviderDescriptor> {
        val dynamicVideoProviders = providerRegistry
            .getDynamicProviders()
            .filter { it.category.name == "VIDEO" }

        return dynamicVideoProviders.map { provider ->
            val mappedStatus = when (provider.status) {
                ProviderConnectionStatus.CONNECTED -> ExternalVideoProviderStatus.READY
                ProviderConnectionStatus.PENDING_CONFIGURATION -> ExternalVideoProviderStatus.ENDPOINT_MISSING
                ProviderConnectionStatus.AUTH_REQUIRED -> ExternalVideoProviderStatus.API_NOT_CONFIGURED
                else -> ExternalVideoProviderStatus.UNAVAILABLE
            }
            val supports4K = provider.id.contains("veo", ignoreCase = true) ||
                provider.id.contains("runway", ignoreCase = true) ||
                provider.id.contains("seedance", ignoreCase = true)

            ExternalVideoProviderDescriptor(
                providerId = provider.id,
                displayName = provider.name,
                supports4K = supports4K,
                maxResolution = if (supports4K) ExportResolution.UHD_4K else ExportResolution.FHD_1080P,
                status = mappedStatus,
                statusDetail = provider.statusDetail
            )
        }
    }

    override suspend fun requestCloudVideoGeneration(
        request: ExternalVideoGenerationRequest
    ): ExternalVideoGenerationResult {
        val credentials = providerRegistry.resolveExecutionCredentials(request.providerId)
        if (!credentials.isEnabled || credentials.apiKey.isNullOrBlank()) {
            return ExternalVideoGenerationResult.NotConfigured(
                providerId = request.providerId,
                reason = "API NOT CONFIGURED: External video provider '${request.providerId}' requires a valid API key and HTTPS backend endpoint in Provider Control Center or AI Studio Secrets panel. Local on-device Media3/MediaCodec export remains available."
            )
        }
        val endpointUrl = credentials.endpointUrl?.trim()
        if (!BackendProxyHttpTransport.isValidHttpsEndpoint(endpointUrl)) {
            return ExternalVideoGenerationResult.NotConfigured(
                providerId = request.providerId,
                reason = "ENDPOINT MISSING: Encrypted API key found for '${request.providerId}', but a valid HTTPS proxy endpoint URL (https://...) is not configured."
            )
        }
        val appContext = context ?: return ExternalVideoGenerationResult.Failed(
            providerId = request.providerId,
            errorCode = "CLOUD_VIDEO_CONTEXT_UNAVAILABLE",
            reason = "Android application context is required to download verified cloud MP4 output."
        )

        val adapter = providerRegistry.getAdapter(request.providerId)
        val estimatedDurationSec = (request.sceneCount.coerceAtLeast(1) * 5).coerceIn(5, 60)
        val videoRequest = VideoGenerationRequest(
            projectId = request.jobId,
            prompt = "${request.projectTitle}: ${request.promptSummary}".trim(),
            cameraMovement = "Cinematic master continuity (${request.fps}fps)",
            motionDescription = "${request.sceneCount} scenes mastered at ${request.resolution.shortLabel}",
            durationSeconds = estimatedDurationSec,
            aspectRatio = "16:9",
            resolution = request.resolution.shortLabel
        )

        return when (
            val result = adapter.generateVideoWithEndpoint(
                context = appContext,
                request = videoRequest,
                customApiKey = credentials.apiKey,
                endpointUrl = endpointUrl,
                httpClient = httpClient
            )
        ) {
            is ProviderGenerationResult.Success -> {
                val localPath = result.assetUri
                    .takeIf { it.startsWith("file://") }
                    ?.removePrefix("file://")
                ExternalVideoGenerationResult.Completed(
                    providerId = request.providerId,
                    remoteAssetUrl = result.assetUri,
                    localMp4Path = localPath,
                    durationMs = (result.durationSeconds ?: estimatedDurationSec) * 1000L
                )
            }
            is ProviderGenerationResult.AsyncQueued -> {
                ExternalVideoGenerationResult.Failed(
                    providerId = request.providerId,
                    errorCode = "CLOUD_VIDEO_ASYNC_QUEUED",
                    reason = "Remote job '${result.remoteJobId}' queued at $endpointUrl (${result.message}). Poll via Generation Queue until the MP4 render completes."
                )
            }
            is ProviderGenerationResult.Error -> {
                ExternalVideoGenerationResult.Failed(
                    providerId = request.providerId,
                    errorCode = if (result.isRetryable) "CLOUD_VIDEO_RETRYABLE_ERROR" else "CLOUD_VIDEO_DISPATCH_FAILED",
                    reason = result.errorMessage
                )
            }
        }
    }
}
