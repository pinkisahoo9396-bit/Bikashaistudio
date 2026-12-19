package com.example.video23

import com.example.data.local.CharacterClipMappingDao
import com.example.data.local.CharacterClipMappingEntity
import com.example.data.local.CharacterCostumeTimelineDao
import com.example.data.local.CharacterDnaDao
import com.example.data.local.CharacterReferenceAssetDao
import com.example.data.local.CharacterSceneMemoryDao
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.ScreenplayDao
import com.example.data.local.StoryIntelligenceDao
import com.example.data.local.StoryboardDao
import com.example.data.local.SupremeCharacterProfileDao
import com.example.data.local.VideoAssetVaultDao
import com.example.data.local.VideoAssetVaultEntity
import com.example.data.local.VideoBackendConfigDao
import com.example.data.local.VideoBackendConfigEntity
import com.example.data.local.VideoGenerationJobDao
import com.example.data.local.VideoGenerationJobEntity
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTimelineDao
import com.example.editor.EditorTrackType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

sealed interface VideoJobSubmitResult {
    data class Submitted(val job: VideoGenerationJobEntity, val warnings: List<String> = emptyList()) : VideoJobSubmitResult
    data class CompletedImmediately(
        val job: VideoGenerationJobEntity,
        val asset: VideoAssetVaultEntity
    ) : VideoJobSubmitResult
    data class DuplicateActiveJob(val existingJob: VideoGenerationJobEntity) : VideoJobSubmitResult
    data class ApprovedClipOverwriteGuard(
        val approvedClip: VideoAssetVaultEntity,
        val message: String
    ) : VideoJobSubmitResult
    data class ValidationFailed(
        val errors: List<String>,
        val requiresPaidApproval: Boolean
    ) : VideoJobSubmitResult
    data class ProviderRejected(
        val job: VideoGenerationJobEntity,
        val providerStatus: VideoProviderStatus,
        val errorMessage: String
    ) : VideoJobSubmitResult
}

sealed interface VideoJobPollResult {
    data class Updated(val job: VideoGenerationJobEntity) : VideoJobPollResult
    data class CompletedWithAsset(
        val job: VideoGenerationJobEntity,
        val asset: VideoAssetVaultEntity
    ) : VideoJobPollResult
    data class Failed(
        val job: VideoGenerationJobEntity,
        val errorMessage: String
    ) : VideoJobPollResult
    data class NotFound(val jobId: String) : VideoJobPollResult
}

sealed interface ClipActionResult {
    data class Success(val message: String, val asset: VideoAssetVaultEntity? = null) : ClipActionResult
    data class RequiresConfirmation(val message: String) : ClipActionResult
    data class Failure(val message: String) : ClipActionResult
}

/**
 * Persistent Phase 23 Video Job Queue, Scene-to-Video Pipeline, Character DNA Reference Mapper,
 * and Asset Vault Manager.
 *
 * Guarantees:
 * - Never fabricates videos or fake progress percentages.
 * - Never submits duplicate active jobs with the same idempotencyKey.
 * - Never overwrites an approved scene clip unless explicit user confirmation is granted.
 * - Persists every job state transition, character-to-clip mapping, and verified MP4 asset in Room.
 */
class Phase23VideoJobQueueManager(
    private val providerManager: VideoProviderManager,
    private val backendGateway: SecureVideoBackendGateway,
    private val jobDao: VideoGenerationJobDao,
    private val assetDao: VideoAssetVaultDao,
    private val characterMappingDao: CharacterClipMappingDao,
    private val backendConfigDao: VideoBackendConfigDao,
    private val storyDao: StoryIntelligenceDao,
    private val screenplayDao: ScreenplayDao,
    private val storyboardDao: StoryboardDao,
    private val supremeCharacterDao: SupremeCharacterProfileDao,
    private val characterReferenceDao: CharacterReferenceAssetDao,
    private val characterCostumeDao: CharacterCostumeTimelineDao,
    private val characterSceneMemoryDao: CharacterSceneMemoryDao,
    private val legacyCharacterDnaDao: CharacterDnaDao,
    private val editorTimelineDao: EditorTimelineDao,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    constructor(
        database: CinemaAppDatabase,
        providerManager: VideoProviderManager,
        backendGateway: SecureVideoBackendGateway,
        clockMs: () -> Long = { System.currentTimeMillis() }
    ) : this(
        providerManager = providerManager,
        backendGateway = backendGateway,
        jobDao = database.videoGenerationJobDao(),
        assetDao = database.videoAssetVaultDao(),
        characterMappingDao = database.characterClipMappingDao(),
        backendConfigDao = database.videoBackendConfigDao(),
        storyDao = database.storyIntelligenceDao(),
        screenplayDao = database.screenplayDao(),
        storyboardDao = database.storyboardDao(),
        supremeCharacterDao = database.supremeCharacterProfileDao(),
        characterReferenceDao = database.characterReferenceAssetDao(),
        characterCostumeDao = database.characterCostumeTimelineDao(),
        characterSceneMemoryDao = database.characterSceneMemoryDao(),
        legacyCharacterDnaDao = database.characterDnaDao(),
        editorTimelineDao = database.editorTimelineDao(),
        clockMs = clockMs
    )

    fun observeJobs(projectId: String): Flow<List<VideoGenerationJobEntity>> =
        jobDao.observeJobsForProject(projectId)

    fun observeAssets(projectId: String): Flow<List<VideoAssetVaultEntity>> =
        assetDao.observeAssetsForProject(projectId)

    fun observeCharacterMappings(projectId: String): Flow<List<CharacterClipMappingEntity>> =
        characterMappingDao.observeMappingsForProject(projectId)

    fun observeBackendConfig(): Flow<VideoBackendConfigEntity?> =
        backendConfigDao.observeConfig()

    suspend fun loadAndApplySavedBackendConfig(): SecureBackendConfiguration {
        val saved = backendConfigDao.getConfig()
        val config = if (saved != null) {
            SecureBackendConfiguration(
                backendBaseUrl = saved.backendBaseUrl,
                requireFirebaseAuth = saved.requireFirebaseAuth,
                requireAppCheck = saved.requireAppCheck,
                maxRequestsPerMinute = saved.rateLimitPerMinute
            )
        } else {
            backendGateway.currentConfig()
        }
        backendGateway.updateConfig(config)
        return config
    }

    suspend fun saveBackendConfig(config: SecureBackendConfiguration): Result<SecureBackendConfiguration> {
        val cleanUrl = config.backendBaseUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val urlError = backendGateway.validateBackendUrl(cleanUrl)
            if (urlError != null) {
                return Result.failure(IllegalArgumentException(urlError))
            }
        }
        val normalized = config.copy(
            backendBaseUrl = cleanUrl,
            maxRequestsPerMinute = config.maxRequestsPerMinute.coerceIn(1, 60)
        )
        backendConfigDao.upsertConfig(
            VideoBackendConfigEntity(
                configId = "DEFAULT",
                backendBaseUrl = normalized.backendBaseUrl,
                requireFirebaseAuth = normalized.requireFirebaseAuth,
                requireAppCheck = normalized.requireAppCheck,
                rateLimitPerMinute = normalized.maxRequestsPerMinute,
                updatedAt = clockMs()
            )
        )
        backendGateway.updateConfig(normalized)
        return Result.success(normalized)
    }

    /**
     * Task 5: Integrates the existing Phase 14 Character DNA Engine (SupremeCharacterProfile,
     * CharacterReferenceAsset, CharacterCostumeTimeline, CharacterSceneMemory) and Phase 2
     * CharacterDnaEntity fallback into unified [CharacterVideoReference] objects.
     */
    suspend fun loadCharacterReferencesForScene(
        projectId: String,
        sceneNumber: Int?
    ): List<CharacterVideoReference> {
        val profiles = supremeCharacterDao.getProfiles(projectId)
        val refAssets = characterReferenceDao.getReferencesForProject(projectId)
        val costumes = characterCostumeDao.getCostumesForProject(projectId)
        val memories = characterSceneMemoryDao.getMemoriesForProject(projectId)

        val result = mutableListOf<CharacterVideoReference>()
        val seenIds = mutableSetOf<String>()

        profiles.forEach { profile ->
            seenIds += profile.characterId
            val approvedRef = refAssets
                .filter { it.characterId == profile.characterId && it.isApproved && it.imageUri.isNotBlank() }
                .sortedByDescending { it.versionNumber }
                .firstOrNull()
                ?: refAssets.firstOrNull { it.characterId == profile.characterId && it.imageUri.isNotBlank() }

            val activeCostume = if (sceneNumber != null) {
                costumes.firstOrNull {
                    it.characterId == profile.characterId && sceneNumber in it.sceneStart..it.sceneEnd
                }
            } else {
                costumes.firstOrNull { it.characterId == profile.characterId }
            }

            val sceneMemory = if (sceneNumber != null) {
                memories.firstOrNull { it.characterId == profile.characterId && it.sceneNumber == sceneNumber }
            } else null

            val appearance = listOfNotNull(
                profile.ageAppearance.takeIf { it.isNotBlank() },
                profile.faceDescription.takeIf { it.isNotBlank() },
                listOf(profile.hairColor, profile.hairStyle).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() },
                profile.eyeDescription.takeIf { it.isNotBlank() },
                profile.distinctiveFeatures.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            val costumeDesc = activeCostume?.costumeDescription?.takeIf { it.isNotBlank() }
                ?: profile.clothing

            val sceneLook = listOfNotNull(
                sceneMemory?.emotionalState?.takeIf { it.isNotBlank() }?.let { "emotion: $it" },
                sceneMemory?.facialExpression?.takeIf { it.isNotBlank() }?.let { "expression: $it" },
                sceneMemory?.physicalCondition?.takeIf { it.isNotBlank() }?.let { "condition: $it" },
                sceneMemory?.props?.takeIf { it.isNotBlank() }?.let { "props: $it" }
            ).joinToString(", ")

            result += CharacterVideoReference(
                characterId = profile.characterId,
                characterName = profile.characterName,
                appearanceDescription = appearance,
                costumeDescription = costumeDesc,
                sceneSpecificAppearance = sceneLook,
                approvedReferenceImageUri = approvedRef?.imageUri,
                isApproved = (profile.approvalStatus.equals("APPROVED", ignoreCase = true) || approvedRef?.isApproved == true),
                profileVersion = profile.profileVersion
            )
        }

        // Also include legacy Phase 2 Character DNA entries not yet migrated to Phase 14 profiles
        legacyCharacterDnaDao.getCharactersDirect(projectId).forEach { legacy ->
            if (legacy.characterId !in seenIds) {
                val appearance = listOf(
                    legacy.ageDescription,
                    legacy.facialAppearance,
                    legacy.hairstyle,
                    legacy.bodyAppearance
                ).filter { it.isNotBlank() }.joinToString(", ")
                result += CharacterVideoReference(
                    characterId = legacy.characterId,
                    characterName = legacy.name,
                    appearanceDescription = appearance,
                    costumeDescription = legacy.clothing,
                    sceneSpecificAppearance = "",
                    approvedReferenceImageUri = legacy.referenceImageUri?.takeIf { it.isNotBlank() },
                    isApproved = !legacy.referenceImageUri.isNullOrBlank(),
                    profileVersion = 1
                )
            }
        }
        return result
    }

    /**
     * Task 7: Builds the end-to-end Scene-to-Video pipeline from Story -> Screenplay -> Storyboard
     * -> Character Refs -> Video Jobs -> Asset Vault -> Timeline status.
     */
    suspend fun buildScenePipeline(projectId: String): List<SceneVideoPipelineItem> {
        val story = storyDao.getStory(projectId)
        val scenes = screenplayDao.getScenesDirect(projectId)
        val shots = storyboardDao.getShotsDirect(projectId)
        val jobs = jobDao.getJobsForProject(projectId)
        val assets = assetDao.getAssetsForProject(projectId)

        return scenes.map { scene ->
            val sceneShots = shots.filter { it.sceneNumber == scene.sceneNumber }
            val sceneJobs = jobs.filter { it.sceneId == scene.id || it.sceneNumber == scene.sceneNumber }
            val sceneAssets = assets.filter { it.sceneId == scene.id || it.sceneNumber == scene.sceneNumber }
            val approvedAsset = sceneAssets.firstOrNull { it.approvalStatus == VideoClipApprovalStatus.APPROVED.name }
            val latestJob = sceneJobs.maxByOrNull { it.updatedAt }
            val sceneCharacters = loadCharacterReferencesForScene(projectId, scene.sceneNumber)
            val charNamesFromScene = parseJsonStringList(scene.characterNamesJson)
            val filteredChars = if (charNamesFromScene.isEmpty()) {
                sceneCharacters
            } else {
                sceneCharacters.filter { ref ->
                    charNamesFromScene.any { it.equals(ref.characterName, ignoreCase = true) }
                }.ifEmpty { sceneCharacters }
            }

            val heading = "Scene ${scene.sceneNumber}: ${scene.intExt} ${scene.location} - ${scene.timeOfDay}".trim()
            val storyboardPrompt = sceneShots.firstOrNull()?.videoGenerationPrompt?.takeIf { it.isNotBlank() }
            val desc = storyboardPrompt ?: scene.actionDescription.ifBlank { scene.sceneTitle }

            SceneVideoPipelineItem(
                projectId = projectId,
                sceneId = scene.id,
                sceneNumber = scene.sceneNumber,
                heading = heading,
                sceneDescription = desc,
                hasApprovedStory = story != null && story.completeStory.isNotBlank(),
                hasScreenplayScene = true,
                storyboardShotsCount = sceneShots.size,
                mappedCharacters = filteredChars,
                latestJobStatus = latestJob?.let { runCatching { VideoJobStatus.valueOf(it.status) }.getOrDefault(VideoJobStatus.UNKNOWN) },
                latestJobId = latestJob?.jobId,
                clipsCount = sceneAssets.size,
                approvedClipId = approvedAsset?.assetId,
                isAddedToTimeline = sceneAssets.any { it.isAddedToTimeline }
            )
        }
    }

    /**
     * Task 3, 4, 7, 8: Validates request, checks duplicate idempotency, enforces approved-clip
     * overwrite protection, persists QUEUED job & character mappings, and submits via provider.
     */
    suspend fun submitVideoJob(
        request: VideoGenerationRequestSpec,
        allowOverwriteApprovedClip: Boolean = false
    ): VideoJobSubmitResult {
        val validation = providerManager.validateRequest(request)
        if (validation is VideoRequestValidationResult.Invalid) {
            return VideoJobSubmitResult.ValidationFailed(
                errors = validation.errors,
                requiresPaidApproval = validation.requiresPaidApproval
            )
        }
        val valid = validation as VideoRequestValidationResult.Valid

        // Duplicate prevention for identical active requests
        val duplicate = jobDao.findActiveJobByIdempotencyKey(request.projectId, valid.idempotencyKey)
        if (duplicate != null) {
            return VideoJobSubmitResult.DuplicateActiveJob(duplicate)
        }

        // Approved-clip overwrite protection (Task 7): never overwrite without explicit user approval
        val requestSceneId = request.sceneId
        if (!requestSceneId.isNullOrBlank() && !allowOverwriteApprovedClip) {
            val approvedExisting = assetDao.getApprovedAssetForScene(request.projectId, requestSceneId)
            if (approvedExisting != null) {
                return VideoJobSubmitResult.ApprovedClipOverwriteGuard(
                    approvedClip = approvedExisting,
                    message = "Scene already has an approved clip ('${approvedExisting.title}' v${approvedExisting.versionNumber}). " +
                        "Confirm explicitly before generating a new version."
                )
            }
        }

        val now = clockMs()
        val jobId = "vjob_${UUID.randomUUID().toString().take(12)}"
        val costEstimate = providerManager.estimateCost(request)
        val model = providerManager.getModel(request.providerId, request.modelId)
        val consistencyDisclosure = providerManager.getCharacterConsistencyDisclosure(request.providerId)

        val queuedJob = VideoGenerationJobEntity(
            jobId = jobId,
            projectId = request.projectId,
            sceneId = request.sceneId,
            sceneNumber = request.sceneNumber,
            providerId = request.providerId,
            modelId = request.modelId,
            generationKind = request.generationKind.name,
            providerJobId = null,
            idempotencyKey = valid.idempotencyKey,
            promptVersion = request.promptVersion,
            sceneDescription = request.sceneDescription,
            detailedPrompt = request.detailedPrompt,
            compiledPrompt = valid.compiledPrompt,
            visualStyle = request.visualStyle,
            aspectRatio = request.aspectRatio,
            durationSeconds = request.durationSeconds,
            resolution = request.resolution,
            frameRate = request.frameRate,
            negativePrompt = request.negativePrompt,
            lighting = request.lighting,
            motionIntensity = request.motionIntensity.name,
            cameraControlsJson = JSONArray(request.cameraControls.map { it.name }).toString(),
            startingImageUri = request.startingImageUri,
            sceneImageUri = request.sceneImageUri,
            motionPrompt = request.motionPrompt,
            subjectMovement = request.subjectMovement,
            environmentalMovement = request.environmentalMovement,
            characterIdsJson = JSONArray(request.characterReferences.map { it.characterId }).toString(),
            characterReferencesJson = serializeCharacterRefs(request.characterReferences),
            userApprovedPaidGeneration = request.userApprovedPaidGeneration,
            estimatedCostUsd = costEstimate.estimatedUsd,
            status = VideoJobStatus.QUEUED.name,
            queuePosition = null,
            progressPercent = null,
            retryCount = 0,
            statusMessage = "Queued locally. Submitting to ${request.providerId} via trusted backend.",
            createdAt = now,
            updatedAt = now
        )
        jobDao.upsertJob(queuedJob)

        // Task 5: Store character reference mappings for every generated clip/job
        if (request.characterReferences.isNotEmpty()) {
            val attachedSet = valid.attachedReferenceUris.toSet()
            val mappings = request.characterReferences.map { ref ->
                CharacterClipMappingEntity(
                    mappingId = "cmap_${UUID.randomUUID().toString().take(12)}",
                    projectId = request.projectId,
                    sceneId = request.sceneId,
                    sceneNumber = request.sceneNumber,
                    jobId = jobId,
                    videoAssetId = null,
                    characterId = ref.characterId,
                    characterName = ref.characterName,
                    approvedReferenceImageUri = ref.approvedReferenceImageUri,
                    appearanceSnapshot = ref.appearanceDescription,
                    costumeSnapshot = ref.costumeDescription,
                    sceneAppearanceSnapshot = ref.sceneSpecificAppearance,
                    providerId = request.providerId,
                    modelId = request.modelId,
                    passedAsImageReference = (model?.supportsReferenceImages == true) &&
                        ref.approvedReferenceImageUri?.trim()?.takeIf { it.isNotEmpty() }?.let { it in attachedSet } == true,
                    consistencyDisclosure = consistencyDisclosure,
                    createdAt = now
                )
            }
            characterMappingDao.upsertAll(mappings)
        }

        // Real provider submission via VideoProviderManager -> SecureVideoBackendGateway
        return when (val outcome = providerManager.submitValidatedRequest(request)) {
            is ProviderSubmissionOutcome.Accepted -> {
                val updated = queuedJob.copy(
                    providerJobId = outcome.providerJobId,
                    status = outcome.initialStatus.name,
                    queuePosition = outcome.queuePosition,
                    progressPercent = outcome.progressPercent,
                    statusMessage = outcome.statusMessage,
                    updatedAt = clockMs()
                )
                jobDao.updateJob(updated)
                VideoJobSubmitResult.Submitted(updated, valid.warnings)
            }
            is ProviderSubmissionOutcome.CompletedImmediately -> {
                val assetResult = finalizeCompletedJob(
                    job = queuedJob.copy(providerJobId = outcome.providerJobId),
                    remoteVideoUrl = outcome.remoteVideoUrl,
                    statusMessage = outcome.statusMessage
                )
                assetResult.fold(
                    onSuccess = { (finalJob, asset) ->
                        VideoJobSubmitResult.CompletedImmediately(finalJob, asset)
                    },
                    onFailure = { err ->
                        val failed = queuedJob.copy(
                            providerJobId = outcome.providerJobId,
                            status = VideoJobStatus.FAILED.name,
                            errorMessage = err.message ?: "Failed to download and verify generated MP4.",
                            statusMessage = "Download/verification failed.",
                            updatedAt = clockMs()
                        )
                        jobDao.updateJob(failed)
                        VideoJobSubmitResult.ProviderRejected(
                            job = failed,
                            providerStatus = VideoProviderStatus.FAILED,
                            errorMessage = failed.errorMessage.orEmpty()
                        )
                    }
                )
            }
            is ProviderSubmissionOutcome.Rejected -> {
                val failed = queuedJob.copy(
                    status = VideoJobStatus.FAILED.name,
                    errorMessage = outcome.errorMessage,
                    statusMessage = "${outcome.providerStatus.displayLabel}: ${outcome.errorMessage}",
                    updatedAt = clockMs()
                )
                jobDao.updateJob(failed)
                VideoJobSubmitResult.ProviderRejected(
                    job = failed,
                    providerStatus = outcome.providerStatus,
                    errorMessage = outcome.errorMessage
                )
            }
        }
    }

    /**
     * Task 8: Polls the remote provider once for an active job, updates Room state, and downloads + verifies
     * the real MP4 file into the Asset Vault when COMPLETED.
     */
    suspend fun pollJobOnce(jobId: String): VideoJobPollResult {
        val job = jobDao.getJobById(jobId) ?: return VideoJobPollResult.NotFound(jobId)
        val currentStatus = runCatching { VideoJobStatus.valueOf(job.status) }.getOrDefault(VideoJobStatus.UNKNOWN)
        if (currentStatus.isTerminal) {
            return VideoJobPollResult.Updated(job)
        }
        val providerJobId = job.providerJobId
        if (providerJobId.isNullOrBlank()) {
            val failed = job.copy(
                status = VideoJobStatus.FAILED.name,
                errorMessage = "Job cannot be polled because no remote providerJobId was assigned.",
                statusMessage = "Missing provider job ID.",
                updatedAt = clockMs()
            )
            jobDao.updateJob(failed)
            return VideoJobPollResult.Failed(failed, failed.errorMessage.orEmpty())
        }

        return when (val outcome = providerManager.pollProviderJob(job.providerId, job.modelId, providerJobId)) {
            is ProviderPollOutcome.InProgress -> {
                val updated = job.copy(
                    status = outcome.status.name,
                    queuePosition = outcome.queuePosition,
                    progressPercent = outcome.progressPercent,
                    statusMessage = outcome.statusMessage,
                    updatedAt = clockMs()
                )
                jobDao.updateJob(updated)
                VideoJobPollResult.Updated(updated)
            }
            is ProviderPollOutcome.Completed -> {
                finalizeCompletedJob(job, outcome.remoteVideoUrl, outcome.statusMessage).fold(
                    onSuccess = { (finalJob, asset) ->
                        VideoJobPollResult.CompletedWithAsset(finalJob, asset)
                    },
                    onFailure = { err ->
                        val failed = job.copy(
                            status = VideoJobStatus.FAILED.name,
                            remoteVideoUrl = outcome.remoteVideoUrl,
                            errorMessage = err.message ?: "Downloaded video failed MP4 integrity verification.",
                            statusMessage = "Video verification failed.",
                            updatedAt = clockMs()
                        )
                        jobDao.updateJob(failed)
                        VideoJobPollResult.Failed(failed, failed.errorMessage.orEmpty())
                    }
                )
            }
            is ProviderPollOutcome.Cancelled -> {
                val cancelled = job.copy(
                    status = VideoJobStatus.CANCELLED.name,
                    statusMessage = outcome.statusMessage,
                    updatedAt = clockMs()
                )
                jobDao.updateJob(cancelled)
                VideoJobPollResult.Updated(cancelled)
            }
            is ProviderPollOutcome.Failed -> {
                val failed = job.copy(
                    status = VideoJobStatus.FAILED.name,
                    errorMessage = outcome.errorMessage,
                    statusMessage = "${outcome.providerStatus.displayLabel}: ${outcome.errorMessage}",
                    updatedAt = clockMs()
                )
                jobDao.updateJob(failed)
                VideoJobPollResult.Failed(failed, outcome.errorMessage)
            }
        }
    }

    /**
     * Task 8: Polls a job until completion, failure, cancellation, max polls, or timeout.
     */
    suspend fun pollJobUntilTerminal(
        jobId: String,
        maxPolls: Int = 20,
        pollIntervalMs: Long = 3_000L,
        timeoutMs: Long = 300_000L
    ): VideoJobPollResult {
        val started = clockMs()
        var lastResult: VideoJobPollResult = VideoJobPollResult.NotFound(jobId)
        for (attempt in 1..maxPolls.coerceAtLeast(1)) {
            if (clockMs() - started > timeoutMs) {
                val existing = jobDao.getJobById(jobId) ?: return VideoJobPollResult.NotFound(jobId)
                val timedOut = existing.copy(
                    status = VideoJobStatus.FAILED.name,
                    errorMessage = "Video generation polling timed out after ${timeoutMs / 1000}s.",
                    statusMessage = "Polling timeout reached; you can retry or resume status check.",
                    updatedAt = clockMs()
                )
                jobDao.updateJob(timedOut)
                return VideoJobPollResult.Failed(timedOut, timedOut.errorMessage.orEmpty())
            }
            lastResult = pollJobOnce(jobId)
            when (lastResult) {
                is VideoJobPollResult.CompletedWithAsset,
                is VideoJobPollResult.Failed,
                is VideoJobPollResult.NotFound -> return lastResult
                is VideoJobPollResult.Updated -> {
                    val status = runCatching { VideoJobStatus.valueOf(lastResult.job.status) }.getOrDefault(VideoJobStatus.UNKNOWN)
                    if (status.isTerminal) return lastResult
                }
            }
            if (attempt < maxPolls && pollIntervalMs > 0L) {
                delay(pollIntervalMs)
            }
        }
        return lastResult
    }

    /**
     * Task 8: Resumes polling all pending/in-flight jobs persisted across app restarts.
     */
    suspend fun resumePendingJobs(projectId: String): List<VideoJobPollResult> {
        val pending = jobDao.getPendingJobsForProject(projectId)
        return pending.map { pollJobOnce(it.jobId) }
    }

    /**
     * Task 8: Retries a failed or cancelled job with incremented retryCount and fresh idempotency fingerprint.
     */
    suspend fun retryJob(jobId: String): VideoJobSubmitResult {
        val old = jobDao.getJobById(jobId)
            ?: return VideoJobSubmitResult.ValidationFailed(listOf("Job '$jobId' not found."), requiresPaidApproval = false)

        val request = VideoGenerationRequestSpec(
            projectId = old.projectId,
            sceneId = old.sceneId,
            sceneNumber = old.sceneNumber,
            providerId = old.providerId,
            modelId = old.modelId,
            generationKind = runCatching { VideoGenerationKind.valueOf(old.generationKind) }.getOrDefault(VideoGenerationKind.TEXT_TO_VIDEO),
            sceneDescription = old.sceneDescription,
            detailedPrompt = old.detailedPrompt,
            visualStyle = old.visualStyle,
            aspectRatio = old.aspectRatio,
            durationSeconds = old.durationSeconds,
            resolution = old.resolution,
            cameraControls = parseCameraControls(old.cameraControlsJson),
            lighting = old.lighting,
            motionIntensity = runCatching { MotionIntensity.valueOf(old.motionIntensity) }.getOrDefault(MotionIntensity.MEDIUM),
            frameRate = old.frameRate,
            negativePrompt = old.negativePrompt,
            startingImageUri = old.startingImageUri,
            sceneImageUri = old.sceneImageUri,
            motionPrompt = old.motionPrompt,
            subjectMovement = old.subjectMovement,
            environmentalMovement = old.environmentalMovement,
            characterReferences = deserializeCharacterRefs(old.characterReferencesJson),
            promptVersion = old.promptVersion,
            userApprovedPaidGeneration = old.userApprovedPaidGeneration,
            estimatedCostUsd = old.estimatedCostUsd,
            idempotencyKey = "${old.idempotencyKey}_r${old.retryCount + 1}"
        )
        val result = submitVideoJob(request, allowOverwriteApprovedClip = true)
        if (result is VideoJobSubmitResult.Submitted) {
            val bumped = result.job.copy(retryCount = old.retryCount + 1)
            jobDao.updateJob(bumped)
            return VideoJobSubmitResult.Submitted(bumped, result.warnings)
        }
        return result
    }

    /**
     * Task 8: Cancels a job via the provider when supported, otherwise reports honest NotSupported.
     */
    suspend fun cancelJob(jobId: String): ProviderCancelOutcome {
        val job = jobDao.getJobById(jobId) ?: return ProviderCancelOutcome.Failed("Job '$jobId' not found.")
        val providerJobId = job.providerJobId
        if (providerJobId.isNullOrBlank()) {
            val cancelled = job.copy(
                status = VideoJobStatus.CANCELLED.name,
                statusMessage = "Cancelled before remote provider submission.",
                updatedAt = clockMs()
            )
            jobDao.updateJob(cancelled)
            return ProviderCancelOutcome.Cancelled("Local queued job cancelled.")
        }
        val outcome = providerManager.cancelProviderJob(job.providerId, providerJobId)
        if (outcome is ProviderCancelOutcome.Cancelled) {
            jobDao.updateJob(
                job.copy(
                    status = VideoJobStatus.CANCELLED.name,
                    statusMessage = outcome.message,
                    updatedAt = clockMs()
                )
            )
        }
        return outcome
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Task 7 & Task 9: Scene Review, Asset Vault, Versioning & Film Timeline
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun approveClip(assetId: String): ClipActionResult {
        val asset = assetDao.getAssetById(assetId)
            ?: return ClipActionResult.Failure("Clip '$assetId' not found.")
        if (!File(asset.filePath).exists()) {
            return ClipActionResult.Failure("Cannot approve clip because the verified local MP4 file is missing.")
        }
        val now = clockMs()
        assetDao.updateApprovalStatus(assetId, VideoClipApprovalStatus.APPROVED.name, now)
        val updated = asset.copy(approvalStatus = VideoClipApprovalStatus.APPROVED.name, updatedAt = now)
        return ClipActionResult.Success("Clip '${asset.title}' approved for Film Timeline.", updated)
    }

    suspend fun rejectClip(assetId: String): ClipActionResult {
        val asset = assetDao.getAssetById(assetId)
            ?: return ClipActionResult.Failure("Clip '$assetId' not found.")
        val now = clockMs()
        assetDao.updateApprovalStatus(assetId, VideoClipApprovalStatus.REJECTED.name, now)
        val updated = asset.copy(approvalStatus = VideoClipApprovalStatus.REJECTED.name, updatedAt = now)
        return ClipActionResult.Success("Clip '${asset.title}' marked as rejected.", updated)
    }

    suspend fun renameClip(assetId: String, newTitle: String): ClipActionResult {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return ClipActionResult.Failure("Clip title cannot be empty.")
        val asset = assetDao.getAssetById(assetId)
            ?: return ClipActionResult.Failure("Clip '$assetId' not found.")
        val now = clockMs()
        assetDao.renameAsset(assetId, clean, now)
        return ClipActionResult.Success("Renamed clip to '$clean'.", asset.copy(title = clean, updatedAt = now))
    }

    suspend fun deleteClip(assetId: String, userConfirmed: Boolean): ClipActionResult {
        val asset = assetDao.getAssetById(assetId)
            ?: return ClipActionResult.Failure("Clip '$assetId' not found.")
        if (!userConfirmed) {
            return ClipActionResult.RequiresConfirmation("Explicit confirmation is required before deleting '${asset.title}'.")
        }
        runCatching { File(asset.filePath).takeIf { it.exists() }?.delete() }
        asset.thumbnailPath?.let { path -> runCatching { File(path).takeIf { it.exists() }?.delete() } }
        assetDao.deleteAsset(assetId)
        return ClipActionResult.Success("Deleted clip '${asset.title}' from Asset Vault.")
    }

    suspend fun addClipToTimeline(assetId: String): ClipActionResult {
        val asset = assetDao.getAssetById(assetId)
            ?: return ClipActionResult.Failure("Clip '$assetId' not found.")
        val file = File(asset.filePath)
        if (!file.exists() || file.length() <= 0L) {
            return ClipActionResult.Failure("Cannot add clip to timeline: local MP4 file is missing.")
        }
        val existingClips = editorTimelineDao.getClipsForTrack(asset.projectId, EditorTrackType.MAIN_VIDEO)
        val nextStartOffset = existingClips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
        val timelineClip = EditorTimelineClip(
            clipId = "p23_tl_${asset.assetId}",
            projectId = asset.projectId,
            trackType = EditorTrackType.MAIN_VIDEO,
            title = asset.title,
            filePath = asset.filePath,
            startOffsetMs = nextStartOffset,
            durationMs = (asset.durationSeconds.coerceAtLeast(1)) * 1000L,
            sceneNumber = asset.sceneNumber,
            sortOrder = existingClips.size
        )
        editorTimelineDao.insertClip(timelineClip)
        val now = clockMs()
        assetDao.setAddedToTimeline(assetId, true, now)
        return ClipActionResult.Success(
            "Added '${asset.title}' to Main Video Track at ${nextStartOffset / 1000}s.",
            asset.copy(isAddedToTimeline = true, updatedAt = now)
        )
    }

    suspend fun getClipVersionHistory(projectId: String, sceneId: String): List<VideoAssetVaultEntity> {
        return assetDao.getAssetsForScene(projectId, sceneId)
    }

    private suspend fun finalizeCompletedJob(
        job: VideoGenerationJobEntity,
        remoteVideoUrl: String,
        statusMessage: String
    ): Result<Pair<VideoGenerationJobEntity, VideoAssetVaultEntity>> {
        val assetId = "vasset_${UUID.randomUUID().toString().take(12)}"
        val download = backendGateway.downloadVerifiedMp4(
            remoteVideoUrl = remoteVideoUrl,
            projectId = job.projectId,
            assetId = assetId
        )
        if (download.isFailure) {
            return Result.failure(download.exceptionOrNull() ?: IllegalStateException("MP4 download failed"))
        }
        val verified = download.getOrThrow()
        val now = clockMs()

        val jobSceneId = job.sceneId
        val priorVersions = if (!jobSceneId.isNullOrBlank()) {
            assetDao.getAssetsForScene(job.projectId, jobSceneId)
        } else {
            emptyList()
        }
        val nextVersion = (priorVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val parentAssetId = priorVersions.firstOrNull()?.assetId
        val scenePrefix = job.sceneNumber?.let { "Scene $it - " } ?: ""
        val title = "${scenePrefix}${job.modelId} v$nextVersion"

        val asset = VideoAssetVaultEntity(
            assetId = assetId,
            projectId = job.projectId,
            sceneId = job.sceneId,
            sceneNumber = job.sceneNumber,
            jobId = job.jobId,
            title = title,
            filePath = verified.file.absolutePath,
            thumbnailPath = null,
            remoteSourceUrl = remoteVideoUrl,
            providerId = job.providerId,
            modelId = job.modelId,
            generationKind = job.generationKind,
            durationSeconds = job.durationSeconds,
            resolution = job.resolution,
            aspectRatio = job.aspectRatio,
            fileSizeBytes = verified.fileSizeBytes,
            promptVersion = job.promptVersion,
            compiledPrompt = job.compiledPrompt,
            characterIdsJson = job.characterIdsJson,
            characterReferenceMappingJson = job.characterReferencesJson,
            approvalStatus = VideoClipApprovalStatus.PENDING_REVIEW.name,
            isAddedToTimeline = false,
            versionNumber = nextVersion,
            parentAssetId = parentAssetId,
            createdAt = now,
            updatedAt = now
        )
        assetDao.upsertAsset(asset)
        characterMappingDao.bindAssetToJobMappings(job.jobId, assetId)

        val completedJob = job.copy(
            status = VideoJobStatus.COMPLETED.name,
            progressPercent = if (providerManager.getModel(job.providerId, job.modelId)?.supportsProgressPercentage == true) 100 else job.progressPercent,
            outputVideoAssetId = assetId,
            remoteVideoUrl = remoteVideoUrl,
            statusMessage = statusMessage,
            errorMessage = null,
            updatedAt = now
        )
        jobDao.updateJob(completedJob)
        return Result.success(completedJob to asset)
    }

    companion object {
        fun serializeCharacterRefs(refs: List<CharacterVideoReference>): String {
            val arr = JSONArray()
            refs.forEach { ref ->
                arr.put(
                    JSONObject().apply {
                        put("characterId", ref.characterId)
                        put("characterName", ref.characterName)
                        put("appearanceDescription", ref.appearanceDescription)
                        put("costumeDescription", ref.costumeDescription)
                        put("sceneSpecificAppearance", ref.sceneSpecificAppearance)
                        put("approvedReferenceImageUri", ref.approvedReferenceImageUri ?: "")
                        put("isApproved", ref.isApproved)
                        put("profileVersion", ref.profileVersion)
                    }
                )
            }
            return arr.toString()
        }

        fun deserializeCharacterRefs(json: String): List<CharacterVideoReference> {
            val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        CharacterVideoReference(
                            characterId = obj.optString("characterId"),
                            characterName = obj.optString("characterName"),
                            appearanceDescription = obj.optString("appearanceDescription"),
                            costumeDescription = obj.optString("costumeDescription"),
                            sceneSpecificAppearance = obj.optString("sceneSpecificAppearance"),
                            approvedReferenceImageUri = obj.optString("approvedReferenceImageUri").takeIf { it.isNotBlank() },
                            isApproved = obj.optBoolean("isApproved", false),
                            profileVersion = obj.optInt("profileVersion", 1)
                        )
                    )
                }
            }
        }

        fun parseCameraControls(json: String): List<CinematicCameraControl> {
            val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    runCatching { CinematicCameraControl.valueOf(arr.optString(i)) }.getOrNull()?.let { add(it) }
                }
            }
        }

        private fun parseJsonStringList(json: String): List<String> {
            val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
    }
}
