package com.example.ai.providers

import android.content.Context
import android.util.Log
import com.example.data.local.GeneratedAssetDao
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.GenerationJobDao
import com.example.data.local.GenerationJobEntity
import com.example.data.models.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GenerationJobManager"

class GenerationJobManager(
    private val context: Context,
    private val jobDao: GenerationJobDao,
    private val assetDao: GeneratedAssetDao,
    private val providerRegistry: GenerationProviderRegistry,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(context)
    ),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun submitImageJob(
        projectId: String,
        sceneId: String? = null,
        prompt: String,
        negativePrompt: String? = null,
        characterId: String? = null,
        characterName: String? = null,
        characterVisualSummary: String? = null,
        referenceImageUri: String? = null,
        aspectRatio: String = "16:9",
        resolution: String = "1K",
        visualStyle: String = "Hollywood Nolan IMAX 70mm",
        lightingAndCamera: String = "Low-Angle 24mm Anamorphic, Chiaroscuro 8:1",
        providerId: String = providerRegistry.selectedImageProviderId.value,
        sceneNumber: Int? = null,
        shotNumber: Int? = null
    ): String {
        val jobId = "job-img-${System.currentTimeMillis()}"
        val adapter = providerRegistry.getAdapter(providerId)

        val jobEntity = GenerationJobEntity(
            jobId = jobId,
            projectId = projectId,
            sceneId = sceneId ?: sceneNumber?.let { "scene-$it" },
            shotId = shotNumber?.let { "shot-$it" },
            mediaType = GenerationMediaType.IMAGE.name,
            generationMode = if (referenceImageUri != null) GenerationMode.IMAGE_TO_IMAGE.name else GenerationMode.TEXT_TO_IMAGE.name,
            providerId = providerId,
            providerName = adapter.provider.name,
            status = GenerationJobStatus.QUEUED.name,
            prompt = prompt,
            negativePrompt = negativePrompt,
            characterId = characterId,
            characterName = characterName,
            referenceImageUri = referenceImageUri,
            firstFrameUri = null,
            lastFrameUri = null,
            aspectRatio = aspectRatio,
            resolution = resolution,
            durationSeconds = null,
            cameraMovement = null,
            lightingStyle = lightingAndCamera,
            submittedTimestamp = System.currentTimeMillis(),
            completedTimestamp = null,
            progressPercent = 0,
            errorMessage = null,
            outputAssetUri = null,
            outputThumbnailUri = null,
            retryCount = 0
        )

        val request = ImageGenerationRequest(
            projectId = projectId,
            sceneId = sceneId ?: sceneNumber?.let { "scene-$it" },
            prompt = prompt,
            negativePrompt = negativePrompt,
            referenceImageUri = referenceImageUri,
            characterId = characterId,
            characterName = characterName,
            characterVisualSummary = characterVisualSummary,
            aspectRatio = aspectRatio,
            resolution = resolution,
            visualStyle = visualStyle,
            lightingAndCamera = lightingAndCamera,
            sceneNumber = sceneNumber,
            shotNumber = shotNumber
        )

        val coroutineJob = scope.launch {
            jobDao.insertJob(jobEntity)
            executeImageJob(jobId, request, adapter)
        }
        activeJobs[jobId] = coroutineJob
        return jobId
    }

    fun submitVideoJob(
        projectId: String,
        sceneId: String? = null,
        shotId: String? = null,
        prompt: String,
        firstFrameUri: String? = null,
        lastFrameUri: String? = null,
        characterId: String? = null,
        characterName: String? = null,
        characterVisualSummary: String? = null,
        cameraMovement: String = "Slow creeping push-in on 3-axis gimbal",
        motionDescription: String = "24fps motion vectors, volumetric atmospheric rain",
        lightingAndAtmosphere: String = "Amber rim light, volumetric steam, anamorphic flares",
        durationSeconds: Int = 5,
        aspectRatio: String = "16:9",
        resolution: String = "1080p",
        providerId: String = providerRegistry.selectedVideoProviderId.value,
        sceneNumber: Int? = null,
        shotNumber: Int? = null
    ): String {
        val jobId = "job-vid-${System.currentTimeMillis()}"
        val adapter = providerRegistry.getAdapter(providerId)

        val jobEntity = GenerationJobEntity(
            jobId = jobId,
            projectId = projectId,
            sceneId = sceneId ?: sceneNumber?.let { "scene-$it" },
            shotId = shotId ?: shotNumber?.let { "shot-$it" },
            mediaType = GenerationMediaType.VIDEO.name,
            generationMode = if (firstFrameUri != null) GenerationMode.IMAGE_TO_VIDEO.name else GenerationMode.TEXT_TO_VIDEO.name,
            providerId = providerId,
            providerName = adapter.provider.name,
            status = GenerationJobStatus.QUEUED.name,
            prompt = prompt,
            negativePrompt = null,
            characterId = characterId,
            characterName = characterName,
            referenceImageUri = firstFrameUri,
            firstFrameUri = firstFrameUri,
            lastFrameUri = lastFrameUri,
            aspectRatio = aspectRatio,
            resolution = resolution,
            durationSeconds = durationSeconds,
            cameraMovement = cameraMovement,
            lightingStyle = lightingAndAtmosphere,
            submittedTimestamp = System.currentTimeMillis(),
            completedTimestamp = null,
            progressPercent = 0,
            errorMessage = null,
            outputAssetUri = null,
            outputThumbnailUri = null,
            retryCount = 0
        )

        val request = VideoGenerationRequest(
            projectId = projectId,
            sceneId = sceneId ?: sceneNumber?.let { "scene-$it" },
            shotId = shotId ?: shotNumber?.let { "shot-$it" },
            prompt = prompt,
            firstFrameUri = firstFrameUri,
            lastFrameUri = lastFrameUri,
            characterId = characterId,
            characterName = characterName,
            characterVisualSummary = characterVisualSummary,
            cameraMovement = cameraMovement,
            motionDescription = motionDescription,
            lightingAndAtmosphere = lightingAndAtmosphere,
            durationSeconds = durationSeconds,
            aspectRatio = aspectRatio,
            resolution = resolution,
            sceneNumber = sceneNumber,
            shotNumber = shotNumber
        )

        val coroutineJob = scope.launch {
            jobDao.insertJob(jobEntity)
            executeVideoJob(jobId, request, adapter)
        }
        activeJobs[jobId] = coroutineJob
        return jobId
    }

    private suspend fun executeImageJob(
        jobId: String,
        request: ImageGenerationRequest,
        adapter: GenerationProviderAdapter
    ) {
        val existing = jobDao.getJobById(jobId) ?: return

        try {
            val isLocalFree = adapter.provider.id == "standalone-seedance-original"
            val creds = providerRegistry.resolveExecutionCredentials(adapter.provider.id)
            if (adapter.provider.id !in setOf("gemini-image-services", "standalone-seedance-original") && !creds.isEnabled) {
                val msg = if (creds.apiKey.isNullOrBlank() || creds.endpointUrl.isNullOrBlank()) {
                    "${adapter.provider.name} is NOT_CONFIGURED: configure HTTPS backend endpoint and encrypted credentials first."
                } else {
                    "${adapter.provider.name} is currently disabled in Provider Control Center."
                }
                jobDao.updateJob(
                    existing.copy(
                        status = GenerationJobStatus.FAILED.name,
                        errorMessage = msg,
                        completedTimestamp = System.currentTimeMillis()
                    )
                )
                return
            }

            val tracker = com.example.ai.ApiUsageTracker.getInstance()
            val budgetCheck = tracker.checkBudgetAndDuplicate(
                providerId = adapter.provider.id,
                operationKey = "IMAGE",
                payloadFingerprint = "${request.projectId}|${request.prompt}|${request.aspectRatio}",
                estimatedCostUsd = if (isLocalFree) 0.0 else 0.02,
                userApprovedPaidOp = true,
                isLocalFree = isLocalFree
            )
            if (!budgetCheck.allowed) {
                jobDao.updateJob(
                    existing.copy(
                        status = GenerationJobStatus.FAILED.name,
                        errorMessage = budgetCheck.reason ?: "Blocked by cost/duplicate guard.",
                        completedTimestamp = System.currentTimeMillis()
                    )
                )
                return
            }

            jobDao.updateJob(existing.copy(status = GenerationJobStatus.SUBMITTED.name, progressPercent = 20))
            jobDao.updateJob(existing.copy(status = GenerationJobStatus.PROCESSING.name, progressPercent = 50))

            var result = adapter.generateImageWithEndpoint(
                context = context,
                request = request,
                customApiKey = creds.apiKey,
                endpointUrl = creds.endpointUrl
            )
            if (result is ProviderGenerationResult.AsyncQueued) {
                result = pollUntilTerminal(adapter, result.remoteJobId, creds.apiKey, creds.endpointUrl, jobId, existing)
            }
            when (result) {
                is ProviderGenerationResult.Success -> {
                    val fileLen = resolveLocalAssetBytes(result.assetUri)
                    val assetId = "asset-img-${System.currentTimeMillis()}"
                    val asset = GeneratedAssetEntity(
                        assetId = assetId,
                        projectId = request.projectId,
                        sceneId = request.sceneId,
                        sceneNumber = request.sceneNumber ?: request.sceneId?.filter { it.isDigit() }?.toIntOrNull(),
                        shotNumber = request.shotNumber,
                        title = if (request.sceneNumber != null && request.shotNumber != null) {
                            "S${request.sceneNumber} Shot ${request.shotNumber} • ${request.visualStyle}"
                        } else {
                            "Image • ${request.visualStyle}"
                        },
                        mediaType = GenerationMediaType.IMAGE.name,
                        assetUri = result.assetUri,
                        thumbnailUri = result.thumbnailUri ?: result.assetUri,
                        providerName = adapter.provider.name,
                        prompt = request.prompt,
                        aspectRatio = request.aspectRatio,
                        resolution = request.resolution,
                        durationSeconds = null,
                        createdAt = System.currentTimeMillis(),
                        isApproved = false,
                        fileSizeBytes = fileLen
                    )
                    assetDao.insertAsset(asset)
                    syncAssetToFirestore(asset)

                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.COMPLETED.name,
                            progressPercent = 100,
                            completedTimestamp = System.currentTimeMillis(),
                            outputAssetUri = result.assetUri,
                            outputThumbnailUri = result.thumbnailUri ?: result.assetUri,
                            errorMessage = null
                        )
                    )
                }
                is ProviderGenerationResult.Error -> {
                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.FAILED.name,
                            errorMessage = result.errorMessage,
                            completedTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                is ProviderGenerationResult.AsyncQueued -> {
                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.PROCESSING.name,
                            progressPercent = 85,
                            errorMessage = "Remote job ${result.remoteJobId} still processing on provider queue."
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            jobDao.updateJob(
                existing.copy(
                    status = GenerationJobStatus.CANCELLED.name,
                    completedTimestamp = System.currentTimeMillis()
                )
            )
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error executing image job $jobId", e)
            jobDao.updateJob(
                existing.copy(
                    status = GenerationJobStatus.FAILED.name,
                    errorMessage = e.localizedMessage ?: "Generation failed.",
                    completedTimestamp = System.currentTimeMillis()
                )
            )
        } finally {
            activeJobs.remove(jobId)
        }
    }

    private suspend fun executeVideoJob(
        jobId: String,
        request: VideoGenerationRequest,
        adapter: GenerationProviderAdapter
    ) {
        val existing = jobDao.getJobById(jobId) ?: return

        try {
            val isLocalFree = adapter.provider.id == "standalone-seedance-original" ||
                adapter.provider.id == LtxZeroGpuVideoAdapter.PROVIDER_ID
            val creds = providerRegistry.resolveExecutionCredentials(adapter.provider.id)
            if (!isLocalFree && !creds.isEnabled) {
                val msg = if (creds.apiKey.isNullOrBlank() || creds.endpointUrl.isNullOrBlank()) {
                    "${adapter.provider.name} is NOT_CONFIGURED: configure HTTPS backend endpoint and encrypted credentials in Provider Control Center."
                } else {
                    "${adapter.provider.name} is currently disabled."
                }
                jobDao.updateJob(
                    existing.copy(
                        status = GenerationJobStatus.FAILED.name,
                        errorMessage = msg,
                        completedTimestamp = System.currentTimeMillis()
                    )
                )
                return
            }

            val tracker = com.example.ai.ApiUsageTracker.getInstance()
            val budgetCheck = tracker.checkBudgetAndDuplicate(
                providerId = adapter.provider.id,
                operationKey = "VIDEO",
                payloadFingerprint = "${request.projectId}|${request.prompt}|${request.durationSeconds}",
                estimatedCostUsd = if (isLocalFree) 0.0 else (0.05 * request.durationSeconds),
                userApprovedPaidOp = true,
                isLocalFree = isLocalFree
            )
            if (!budgetCheck.allowed) {
                jobDao.updateJob(
                    existing.copy(
                        status = GenerationJobStatus.FAILED.name,
                        errorMessage = budgetCheck.reason ?: "Blocked by cost/duplicate guard.",
                        completedTimestamp = System.currentTimeMillis()
                    )
                )
                return
            }

            jobDao.updateJob(existing.copy(status = GenerationJobStatus.SUBMITTED.name, progressPercent = 25))
            jobDao.updateJob(existing.copy(status = GenerationJobStatus.PROCESSING.name, progressPercent = 55))

            var result = adapter.generateVideoWithEndpoint(
                context = context,
                request = request,
                customApiKey = creds.apiKey,
                endpointUrl = creds.endpointUrl
            )
            if (result is ProviderGenerationResult.AsyncQueued) {
                result = pollUntilTerminal(adapter, result.remoteJobId, creds.apiKey, creds.endpointUrl, jobId, existing)
            }
            when (result) {
                is ProviderGenerationResult.Success -> {
                    val fileLen = resolveLocalAssetBytes(result.assetUri)
                    val assetId = "asset-vid-${System.currentTimeMillis()}"
                    val asset = GeneratedAssetEntity(
                        assetId = assetId,
                        projectId = request.projectId,
                        sceneId = request.sceneId,
                        sceneNumber = request.sceneNumber ?: request.sceneId?.filter { it.isDigit() }?.toIntOrNull(),
                        shotNumber = request.shotNumber ?: request.shotId?.filter { it.isDigit() }?.toIntOrNull(),
                        title = "Video Clip • ${request.durationSeconds}s (${request.resolution})",
                        mediaType = GenerationMediaType.VIDEO.name,
                        assetUri = result.assetUri,
                        thumbnailUri = result.thumbnailUri ?: result.assetUri,
                        providerName = adapter.provider.name,
                        prompt = request.prompt,
                        aspectRatio = request.aspectRatio,
                        resolution = request.resolution,
                        durationSeconds = request.durationSeconds,
                        createdAt = System.currentTimeMillis(),
                        isApproved = false,
                        fileSizeBytes = fileLen
                    )
                    assetDao.insertAsset(asset)
                    syncAssetToFirestore(asset)

                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.COMPLETED.name,
                            progressPercent = 100,
                            completedTimestamp = System.currentTimeMillis(),
                            outputAssetUri = result.assetUri,
                            outputThumbnailUri = result.thumbnailUri ?: result.assetUri,
                            errorMessage = null
                        )
                    )
                }
                is ProviderGenerationResult.Error -> {
                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.FAILED.name,
                            errorMessage = result.errorMessage,
                            completedTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                is ProviderGenerationResult.AsyncQueued -> {
                    jobDao.updateJob(
                        existing.copy(
                            status = GenerationJobStatus.PROCESSING.name,
                            progressPercent = 85,
                            errorMessage = "Remote job ${result.remoteJobId} still queued; tap Retry to re-check status."
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            jobDao.updateJob(
                existing.copy(
                    status = GenerationJobStatus.CANCELLED.name,
                    completedTimestamp = System.currentTimeMillis()
                )
            )
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error executing video job $jobId", e)
            jobDao.updateJob(
                existing.copy(
                    status = GenerationJobStatus.FAILED.name,
                    errorMessage = e.localizedMessage ?: "Video generation failed.",
                    completedTimestamp = System.currentTimeMillis()
                )
            )
        } finally {
            activeJobs.remove(jobId)
        }
    }

    private suspend fun pollUntilTerminal(
        adapter: GenerationProviderAdapter,
        remoteJobId: String,
        apiKey: String?,
        endpointUrl: String?,
        localJobId: String,
        existing: GenerationJobEntity
    ): ProviderGenerationResult {
        var latest: ProviderGenerationResult = ProviderGenerationResult.AsyncQueued(remoteJobId)
        for (attempt in 1..6) {
            delay(2_000L)
            latest = adapter.pollJobStatusWithEndpoint(
                context = context,
                jobId = remoteJobId,
                customApiKey = apiKey,
                endpointUrl = endpointUrl
            )
            if (latest !is ProviderGenerationResult.AsyncQueued) {
                return latest
            }
            jobDao.updateJob(
                existing.copy(
                    jobId = localJobId,
                    status = GenerationJobStatus.PROCESSING.name,
                    progressPercent = (60 + attempt * 5).coerceAtMost(95)
                )
            )
        }
        return latest
    }

    private fun resolveLocalAssetBytes(uriStr: String): Long {
        return try {
            val path = android.net.Uri.parse(uriStr).path ?: uriStr
            val f = java.io.File(path)
            if (f.exists() && f.isFile) f.length() else 0L
        } catch (_: Throwable) {
            0L
        }
    }

    fun cancelJob(jobId: String) {
        val job = activeJobs[jobId]
        if (job != null && job.isActive) {
            job.cancel()
        }
        scope.launch {
            val existing = jobDao.getJobById(jobId)
            if (existing != null) {
                jobDao.updateJob(
                    existing.copy(
                        status = GenerationJobStatus.CANCELLED.name,
                        completedTimestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun retryJob(jobId: String) {
        scope.launch {
            val existing = jobDao.getJobById(jobId) ?: return@launch
            val adapter = providerRegistry.getAdapter(existing.providerId)
            val updated = existing.copy(
                status = GenerationJobStatus.QUEUED.name,
                progressPercent = 0,
                errorMessage = null,
                retryCount = existing.retryCount + 1,
                submittedTimestamp = System.currentTimeMillis()
            )
            jobDao.updateJob(updated)

            if (existing.mediaType == GenerationMediaType.IMAGE.name) {
                val req = ImageGenerationRequest(
                    projectId = existing.projectId,
                    sceneId = existing.sceneId,
                    prompt = existing.prompt,
                    negativePrompt = existing.negativePrompt,
                    referenceImageUri = existing.referenceImageUri,
                    characterId = existing.characterId,
                    characterName = existing.characterName,
                    aspectRatio = existing.aspectRatio,
                    resolution = existing.resolution,
                    lightingAndCamera = existing.lightingStyle ?: "Cinematic"
                )
                executeImageJob(jobId, req, adapter)
            } else {
                val req = VideoGenerationRequest(
                    projectId = existing.projectId,
                    sceneId = existing.sceneId,
                    shotId = existing.shotId,
                    prompt = existing.prompt,
                    firstFrameUri = existing.firstFrameUri,
                    lastFrameUri = existing.lastFrameUri,
                    characterId = existing.characterId,
                    characterName = existing.characterName,
                    cameraMovement = existing.cameraMovement ?: "Steady push-in",
                    durationSeconds = existing.durationSeconds ?: 5,
                    aspectRatio = existing.aspectRatio,
                    resolution = existing.resolution
                )
                executeVideoJob(jobId, req, adapter)
            }
        }
    }

    private fun syncAssetToFirestore(asset: GeneratedAssetEntity) {
        val user = auth.currentUser ?: return
        val docRef = firestore.collection("users")
            .document(user.uid)
            .collection("projects")
            .document(asset.projectId)
            .collection("generated_assets")
            .document(asset.assetId)

        val map = mapOf(
            "assetId" to asset.assetId,
            "projectId" to asset.projectId,
            "sceneId" to asset.sceneId,
            "title" to asset.title,
            "mediaType" to asset.mediaType,
            "assetUri" to asset.assetUri,
            "providerName" to asset.providerName,
            "prompt" to asset.prompt,
            "aspectRatio" to asset.aspectRatio,
            "resolution" to asset.resolution,
            "durationSeconds" to asset.durationSeconds,
            "createdAt" to asset.createdAt,
            "isApproved" to asset.isApproved
        ).filterValues { it != null }
        docRef.set(map).addOnFailureListener {
            Log.w(TAG, "Failed syncing asset to Firestore: ${it.message}")
        }
    }
}
