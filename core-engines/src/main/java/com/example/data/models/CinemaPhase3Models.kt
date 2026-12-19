package com.example.data.models

enum class GenerationMediaType {
    IMAGE,
    VIDEO
}

enum class GenerationMode {
    TEXT_TO_IMAGE,
    IMAGE_TO_IMAGE,
    TEXT_TO_VIDEO,
    IMAGE_TO_VIDEO,
    FIRST_LAST_FRAME
}

enum class ProviderConnectionStatus {
    CONNECTED,
    AUTH_REQUIRED,
    PENDING_CONFIGURATION,
    QUOTA_EXCEEDED,
    MAINTENANCE
}

data class AiModelProvider(
    val id: String,
    val name: String,
    val engineModel: String,
    val category: GenerationMediaType,
    val status: ProviderConnectionStatus,
    val statusDetail: String,
    val supportedModes: List<GenerationMode>,
    val supportedAspectRatios: List<String> = listOf("16:9", "9:16", "1:1", "4:3"),
    val supportedResolutions: List<String> = listOf("1K (1024x1024)", "2K (2048x1152)", "4K UHD"),
    val supportedDurationsSeconds: List<Int> = listOf(5, 10, 15),
    val pricingPerUnit: String = "Enterprise Standard",
    val configInstructions: String = "",
    val isApiKeyConfigured: Boolean = false,
    val customApiKey: String? = null,
    val customEndpointUrl: String? = null,
    val documentationUrl: String? = null
)

enum class GenerationJobStatus {
    QUEUED,
    SUBMITTED,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class GenerationJob(
    val id: String,
    val projectId: String,
    val sceneId: String? = null,
    val shotId: String? = null,
    val mediaType: GenerationMediaType,
    val generationMode: GenerationMode,
    val providerId: String,
    val providerName: String,
    val status: GenerationJobStatus = GenerationJobStatus.QUEUED,
    val prompt: String,
    val negativePrompt: String? = null,
    val characterId: String? = null,
    val characterName: String? = null,
    val referenceImageUri: String? = null,
    val firstFrameUri: String? = null,
    val lastFrameUri: String? = null,
    val aspectRatio: String = "16:9",
    val resolution: String = "1080p",
    val durationSeconds: Int? = null,
    val cameraMovement: String? = null,
    val lightingStyle: String? = null,
    val submittedTimestamp: Long = System.currentTimeMillis(),
    val completedTimestamp: Long? = null,
    val progressPercent: Int = 0,
    val errorMessage: String? = null,
    val outputAssetUri: String? = null,
    val outputThumbnailUri: String? = null,
    val retryCount: Int = 0
)

data class GeneratedAsset(
    val id: String,
    val projectId: String,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null,
    val title: String,
    val mediaType: GenerationMediaType,
    val assetUri: String,
    val thumbnailUri: String? = null,
    val providerName: String,
    val prompt: String,
    val aspectRatio: String = "16:9",
    val resolution: String = "1080p",
    val durationSeconds: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isApproved: Boolean = false,
    val fileSizeBytes: Long = 0L
)

data class ProviderConfig(
    val providerId: String,
    val apiKey: String = "",
    val endpointUrl: String = "",
    val isEnabled: Boolean = true,
    val customNotes: String = ""
)

data class ImageGenerationRequest(
    val projectId: String,
    val sceneId: String? = null,
    val prompt: String,
    val negativePrompt: String? = null,
    val referenceImageUri: String? = null,
    val characterId: String? = null,
    val characterName: String? = null,
    val characterVisualSummary: String? = null,
    val aspectRatio: String = "16:9",
    val resolution: String = "1K",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val lightingAndCamera: String = "Low-Angle 24mm Anamorphic, Chiaroscuro 8:1",
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null
)

data class VideoGenerationRequest(
    val projectId: String,
    val sceneId: String? = null,
    val shotId: String? = null,
    val prompt: String,
    val firstFrameUri: String? = null,
    val lastFrameUri: String? = null,
    val characterId: String? = null,
    val characterName: String? = null,
    val characterVisualSummary: String? = null,
    val cameraMovement: String = "Slow creeping push-in on 3-axis gimbal",
    val motionDescription: String = "24fps motion vectors, high dynamic range atmospheric rain",
    val lightingAndAtmosphere: String = "Amber rim light, volumetric steam, anamorphic flares",
    val durationSeconds: Int = 5,
    val aspectRatio: String = "16:9",
    val resolution: String = "1080p",
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null
)

data class PendingImageHandoff(
    val prompt: String,
    val negativePrompt: String? = null,
    val lightingAndCamera: String? = null,
    val visualStyle: String? = null,
    val aspectRatio: String? = null,
    val referenceImageUri: String? = null,
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null,
    val sourceLabel: String = "Pipeline Handoff"
)

data class PendingVideoHandoff(
    val prompt: String,
    val firstFrameUri: String? = null,
    val lastFrameUri: String? = null,
    val cameraMovement: String? = null,
    val motionDescription: String? = null,
    val lightingAndAtmosphere: String? = null,
    val aspectRatio: String? = null,
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null,
    val sourceLabel: String = "Pipeline Handoff"
)

sealed interface ProviderGenerationResult {
    data class Success(
        val assetUri: String,
        val thumbnailUri: String? = null,
        val durationSeconds: Int? = null,
        val details: String = ""
    ) : ProviderGenerationResult

    data class AsyncQueued(
        val remoteJobId: String,
        val estimatedDurationSeconds: Int = 30,
        val message: String = "Job queued with upstream provider."
    ) : ProviderGenerationResult

    data class Error(
        val errorMessage: String,
        val isRetryable: Boolean = true,
        val setupInstructions: String? = null
    ) : ProviderGenerationResult
}
