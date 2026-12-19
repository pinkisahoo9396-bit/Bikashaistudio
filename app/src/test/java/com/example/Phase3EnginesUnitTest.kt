package com.example

import com.example.ai.providers.*
import com.example.data.models.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class Phase3EnginesUnitTest {

    @Test
    fun testProviderRegistryAndDefaultProviders() {
        val registry = GenerationProviderRegistry()
        val allProviders = registry.getAllProviders()

        assertTrue(allProviders.isNotEmpty())
        assertTrue(allProviders.size >= 5)

        val veo = allProviders.find { it.id == "google-veo" }
        assertNotNull(veo)
        assertEquals("Google Veo", veo?.name)
        assertEquals(GenerationMediaType.VIDEO, veo?.category)
        assertTrue(veo?.supportedModes?.contains(GenerationMode.TEXT_TO_VIDEO) == true)
        assertTrue(veo?.supportedModes?.contains(GenerationMode.IMAGE_TO_VIDEO) == true)
        assertTrue(veo?.supportedDurationsSeconds?.contains(5) == true)

        val geminiImg = allProviders.find { it.id == "gemini-image-services" }
        assertNotNull(geminiImg)
        assertEquals(GenerationMediaType.IMAGE, geminiImg?.category)
        assertEquals(ProviderConnectionStatus.CONNECTED, geminiImg?.status)

        val seedance = allProviders.find { it.id == "seedance-video" }
        assertNotNull(seedance)
        assertEquals("Seedance AI Video", seedance?.name)
        assertEquals(GenerationMediaType.VIDEO, seedance?.category)
    }

    @Test
    fun testImageGenerationRequestAndJobCreation() {
        val request = ImageGenerationRequest(
            projectId = "proj-mayaavi-01",
            sceneId = "scene-1",
            prompt = "Cinematic anamorphic hero framing, volumetric amber mist, 8k",
            negativePrompt = "blurry, low quality",
            characterId = "char-vikram-99",
            characterName = "Vikram Rathore",
            characterVisualSummary = "Tactical combat trench coat, chiseled jawline",
            aspectRatio = "16:9",
            resolution = "4K UHD Master",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            lightingAndCamera = "Low-Angle 24mm Anamorphic"
        )

        assertEquals("proj-mayaavi-01", request.projectId)
        assertEquals("16:9", request.aspectRatio)
        assertEquals("Vikram Rathore", request.characterName)
        assertTrue(request.prompt.contains("anamorphic"))

        val job = GenerationJob(
            id = "job-img-001",
            projectId = request.projectId,
            sceneId = request.sceneId,
            mediaType = GenerationMediaType.IMAGE,
            generationMode = GenerationMode.TEXT_TO_IMAGE,
            providerId = "gemini-image-services",
            providerName = "Gemini Image Services",
            status = GenerationJobStatus.QUEUED,
            prompt = request.prompt,
            negativePrompt = request.negativePrompt,
            characterId = request.characterId,
            characterName = request.characterName,
            aspectRatio = request.aspectRatio,
            resolution = request.resolution,
            submittedTimestamp = System.currentTimeMillis()
        )

        assertEquals(GenerationJobStatus.QUEUED, job.status)
        assertEquals(0, job.progressPercent)
        assertNull(job.completedTimestamp)

        // Simulate state transitions
        val submittedJob = job.copy(status = GenerationJobStatus.SUBMITTED, progressPercent = 20)
        assertEquals(GenerationJobStatus.SUBMITTED, submittedJob.status)

        val processingJob = submittedJob.copy(status = GenerationJobStatus.PROCESSING, progressPercent = 65)
        assertEquals(GenerationJobStatus.PROCESSING, processingJob.status)
        assertEquals(65, processingJob.progressPercent)

        val completedJob = processingJob.copy(
            status = GenerationJobStatus.COMPLETED,
            progressPercent = 100,
            completedTimestamp = System.currentTimeMillis(),
            outputAssetUri = "file:///storage/adya/img_001.png"
        )
        assertEquals(GenerationJobStatus.COMPLETED, completedJob.status)
        assertEquals(100, completedJob.progressPercent)
        assertNotNull(completedJob.outputAssetUri)
    }

    @Test
    fun testVideoGenerationRequestAndKeyframeInterpolation() {
        val request = VideoGenerationRequest(
            projectId = "proj-mayaavi-01",
            sceneId = "scene-1",
            shotId = "shot-1",
            prompt = "Camera tracking slow push-in through rain-slicked neon street",
            firstFrameUri = "file:///data/adya/frame_first.png",
            lastFrameUri = "file:///data/adya/frame_last.png",
            characterName = "Vikram Rathore",
            cameraMovement = "Slow creeping push-in on 3-axis gimbal",
            motionDescription = "24fps motion vectors, volumetric atmospheric rain",
            durationSeconds = 10,
            aspectRatio = "16:9",
            resolution = "1080p"
        )

        assertEquals(10, request.durationSeconds)
        assertEquals("16:9", request.aspectRatio)
        assertNotNull(request.firstFrameUri)
        assertNotNull(request.lastFrameUri)
        assertTrue(request.cameraMovement.contains("3-axis gimbal"))

        val videoAsset = GeneratedAsset(
            id = "asset-vid-001",
            projectId = request.projectId,
            sceneId = request.sceneId,
            sceneNumber = 1,
            shotNumber = 1,
            title = "Video Clip • 10s (1080p)",
            mediaType = GenerationMediaType.VIDEO,
            assetUri = "file:///data/adya/video_001.mp4",
            providerName = "Google Veo",
            prompt = request.prompt,
            aspectRatio = request.aspectRatio,
            resolution = request.resolution,
            durationSeconds = request.durationSeconds,
            isApproved = false
        )

        assertEquals("asset-vid-001", videoAsset.id)
        assertFalse(videoAsset.isApproved)

        // Approve asset for Master Cut
        val approvedAsset = videoAsset.copy(isApproved = true)
        assertTrue(approvedAsset.isApproved)
    }

    @Test
    fun testProviderConfigAndAuthenticationHandling() {
        val midjourney = MidjourneyEnterpriseAdapter().provider
        assertEquals(ProviderConnectionStatus.AUTH_REQUIRED, midjourney.status)
        assertFalse(midjourney.isApiKeyConfigured)
        assertTrue(midjourney.configInstructions.contains("Enterprise API"))

        val config = ProviderConfig(
            providerId = "midjourney-enterprise",
            apiKey = "sk-live-enterprise-secret-key-999",
            endpointUrl = "https://api.midjourney.internal/v2",
            isEnabled = true
        )

        assertEquals("midjourney-enterprise", config.providerId)
        assertTrue(config.apiKey.startsWith("sk-live"))
        assertTrue(config.isEnabled)
    }
}
