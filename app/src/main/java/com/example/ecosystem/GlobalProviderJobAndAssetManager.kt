package com.example.ecosystem

import android.content.Context
import android.net.Uri
import com.example.ai.ApiUsageTracker
import com.example.ai.providers.GenerationProviderRegistry
import com.example.ai.providers.GenerationJobManager
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import com.example.util.ProviderSecretVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Phase 12 Modules 3, 4, 5 & 6:
 * - Module 3: Global AI Provider Manager (capability check, connection testing, masked keys, usage/error metrics)
 * - Module 4: Global Production Job Manager (all 11 categories, pause/resume/retry/cancel, duplicate protection, asset preservation)
 * - Module 5: Master Asset Library (13 categories, search, filter, preview, rename, delete w/ confirmation, storage sizing)
 * - Module 6: Multi-Project Isolation Manager (strict projectId isolation across Story, Screenplay, Characters, Locations, Scenes, Assets, Jobs, Timeline, Exports)
 */
class GlobalProviderJobAndAssetManager(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerRouter: IntelligentProviderRouter,
    private val generationJobManager: GenerationJobManager,
    private val securityManager: AccountCreditSecurityAndNotificationManager
) {

    // ── Module 3: Global AI Provider Manager ─────────────────────────────────────────────

    suspend fun inspectAllProviders(
        selectedImageProviderId: String,
        selectedVideoProviderId: String
    ): List<UnifiedProviderAudit> = withContext(Dispatchers.IO) {
        val dynamicProviders = providerRegistry.getDynamicProviders()
        val decisions = providerRouter.inspectAllProviderConnections().associateBy { it.activeProviderId }
        val usageStats = ApiUsageTracker.getInstance().usageSummary.value.serviceBreakdown
        val results = mutableListOf<UnifiedProviderAudit>()

        // 1. Firebase AI Logic (Gemini Text & Script)
        val geminiDecision = decisions["gemini-ai-logic"]
        val geminiUsage = usageStats[ApiUsageTracker.SERVICE_GEMINI] ?: usageStats["gemini-3.8-flash"]
        results.add(
            UnifiedProviderAudit(
                providerId = "gemini-ai-logic",
                name = "Firebase AI Logic (Gemini 3.8 Flash)",
                mediaCategory = "TEXT / STORY / SCREENPLAY / ANALYSIS",
                verifiedStatus = geminiDecision?.verifiedStatus?.name ?: VerifiedProviderStatus.UNCONFIGURED.name,
                isReadyToExecute = geminiDecision?.isAllowedToExecute == true,
                configuredViaBackendProxy = geminiDecision?.isAllowedToExecute == true,
                maskedCredentialLabel = if (geminiDecision?.isAllowedToExecute == true) "FIREBASE_APP_CHECK_MANAGED" else "UNCONFIGURED",
                capabilitiesSummary = "Story, Story Improvement, Scene Breakdown, Dialogue, Prompts, Planning",
                selectedModel = "gemini-3.8-flash",
                requestCount = geminiUsage?.totalRequests ?: 0,
                errorCount = geminiUsage?.failedCount ?: 0,
                estimatedCostLabel = "~$0.002 / request",
                statusDetail = geminiDecision?.blockedReason ?: "FirebaseApp initialized; routed via Firebase AI Logic SDK (gemini-3.8-flash).",
                lastError = geminiDecision?.blockedReason
            )
        )

        // 2. Local Hardware MediaCodec (H.264/AVC MP4 Renderer)
        val codecDecision = decisions["local-mediacodec"]
        results.add(
            UnifiedProviderAudit(
                providerId = "local-mediacodec",
                name = "Android Hardware MediaCodec + MediaMuxer",
                mediaCategory = "LOCAL MP4 RENDERING",
                verifiedStatus = codecDecision?.verifiedStatus?.name ?: VerifiedProviderStatus.BLOCKED.name,
                isReadyToExecute = codecDecision?.isAllowedToExecute == true,
                configuredViaBackendProxy = false,
                maskedCredentialLabel = "ON_DEVICE_CODEC",
                capabilitiesSummary = "H.264 / AVC MP4 Assembly & Export (720p/1080p/4K)",
                selectedModel = "video/avc",
                requestCount = 0,
                errorCount = if (codecDecision?.isAllowedToExecute == true) 0 else 1,
                estimatedCostLabel = "Free (On-Device)",
                statusDetail = codecDecision?.blockedReason ?: "Hardware/Software video/avc encoder detected on this device.",
                lastError = codecDecision?.blockedReason
            )
        )

        // 3. Registered Image & Video Providers
        dynamicProviders.forEach { provider ->
            val decision = decisions[provider.id]
            val config = database.providerConfigDao().getConfig(provider.id)
            val usage = usageStats[provider.name] ?: usageStats[provider.id]
            val masked = when {
                provider.id == "standalone-seedance-original" -> "ON_DEVICE_SYNTH_FALLBACK"
                provider.id == "gemini-image-services" -> "FIREBASE_AI_LOGIC_MANAGED"
                !ProviderSecretVault.hasConfiguredSecret(context, database.providerConfigDao(), provider.id, config) -> "NOT_CONFIGURED"
                else -> ProviderSecretVault.getMaskedSecretLabel(context, database.providerConfigDao(), provider.id)
            }
            val selectedMarker = when {
                provider.id == selectedImageProviderId -> " [Selected Image]"
                provider.id == selectedVideoProviderId -> " [Selected Video]"
                else -> ""
            }
            results.add(
                UnifiedProviderAudit(
                    providerId = provider.id,
                    name = "${provider.name}$selectedMarker",
                    mediaCategory = provider.category.name,
                    verifiedStatus = decision?.verifiedStatus?.name ?: VerifiedProviderStatus.UNCONFIGURED.name,
                    isReadyToExecute = decision?.isAllowedToExecute == true,
                    configuredViaBackendProxy = config?.endpointUrl?.startsWith("https://", ignoreCase = true) == true,
                    maskedCredentialLabel = masked,
                    capabilitiesSummary = provider.supportedModes.joinToString(", ") { it.name },
                    selectedModel = provider.id,
                    requestCount = usage?.totalRequests ?: 0,
                    errorCount = usage?.failedCount ?: 0,
                    estimatedCostLabel = provider.pricingPerUnit,
                    statusDetail = decision?.blockedReason ?: provider.statusDetail,
                    lastError = decision?.blockedReason
                )
            )
        }

        results
    }

    suspend fun testProviderConnection(
        providerId: String,
        runLiveNetworkProbe: Boolean = false
    ): UnifiedProviderAudit = withContext(Dispatchers.IO) {
        if (runLiveNetworkProbe) {
            val liveProbe = com.example.ai.providers.AiProviderControlCenter(
                context = context,
                providerConfigDao = database.providerConfigDao()
            ).testProviderConnection(providerId)
            securityManager.recordAuditLog(
                action = "PROVIDER_LIVE_PROBE",
                targetResource = providerId,
                detail = "LiveStatus=${liveProbe.status.name}: ${liveProbe.statusMessage}",
                outcome = if (liveProbe.status == com.example.ai.providers.LiveProviderStatus.CONNECTED) "ALLOWED" else "ERROR"
            )
        }
        val audit = inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        ).find { it.providerId == providerId }
            ?: UnifiedProviderAudit(
                providerId = providerId,
                name = providerId,
                mediaCategory = "UNKNOWN",
                verifiedStatus = VerifiedProviderStatus.UNCONFIGURED.name,
                isReadyToExecute = false,
                configuredViaBackendProxy = false,
                maskedCredentialLabel = "NOT_CONFIGURED",
                capabilitiesSummary = "None",
                selectedModel = providerId,
                requestCount = 0,
                errorCount = 1,
                estimatedCostLabel = "N/A",
                statusDetail = "Provider '$providerId' not found in registry.",
                lastError = "Unknown provider"
            )

        securityManager.recordAuditLog(
            action = "PROVIDER_CONNECTION_TEST",
            targetResource = providerId,
            detail = "Status=${audit.verifiedStatus}, Ready=${audit.isReadyToExecute}: ${audit.statusDetail}",
            outcome = if (audit.isReadyToExecute) "ALLOWED" else "ERROR"
        )
        audit
    }

    suspend fun saveProviderConfigSecurely(
        providerId: String,
        endpointUrl: String,
        apiKey: String,
        isEnabled: Boolean,
        notes: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!securityManager.checkRateLimit("provider_save_${securityManager.currentScopedUserId()}", 15, 60_000L)) {
            return@withContext Result.failure(IllegalStateException("Rate limit exceeded when saving provider settings."))
        }
        val cleanUrl = endpointUrl.trim()
        if (cleanUrl.isNotBlank() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Backend proxy endpoint MUST use HTTPS (https://...)."))
        }
        ProviderSecretVault.saveProviderConfig(
            context = context,
            dao = database.providerConfigDao(),
            providerId = providerId,
            endpointUrl = cleanUrl,
            rawApiKey = apiKey,
            isEnabled = isEnabled,
            customNotes = securityManager.redactSecrets(notes)
        )
        val hasKey = ProviderSecretVault.hasConfiguredSecret(context, database.providerConfigDao(), providerId)
        securityManager.recordAuditLog(
            action = "PROVIDER_CONFIG_UPDATED",
            targetResource = providerId,
            detail = "Updated config enabled=$isEnabled hasEndpoint=${cleanUrl.isNotBlank()} hasKey=$hasKey (vault_ref)",
            outcome = "ALLOWED"
        )
        Result.success(Unit)
    }

    // ── Module 4: Global Production Job Manager (11 Categories + Duplicate Guard + Recovery) ─

    suspend fun getAllUnifiedJobs(projectIdFilter: String? = null): List<UnifiedProductionJob> = withContext(Dispatchers.IO) {
        val list = mutableListOf<UnifiedProductionJob>()

        // 1. Phase 3/4 GenerationJobEntity
        val genJobs = queryGenerationJobs(projectIdFilter)
        genJobs.forEach { job ->
            val cat = if (job.mediaType.equals("IMAGE", ignoreCase = true)) {
                ProductionJobCategory.IMAGE
            } else {
                ProductionJobCategory.VIDEO
            }
            list.add(
                UnifiedProductionJob(
                    jobId = job.jobId,
                    sourceTable = "GENERATION_JOB",
                    category = cat,
                    projectId = job.projectId,
                    title = "${cat.label}: ${job.prompt.take(54)}",
                    providerId = job.providerId,
                    status = job.status,
                    progressPercent = job.progressPercent,
                    canPause = false,
                    canResume = false,
                    canRetry = job.status in setOf("FAILED", "CANCELLED"),
                    canCancel = job.status in setOf("QUEUED", "SUBMITTED", "PROCESSING"),
                    payloadHash = computeSha256("${job.projectId}|${job.mediaType}|${job.providerId}|${job.prompt}"),
                    errorMessage = job.errorMessage?.let { securityManager.redactSecrets(it) },
                    outputUri = job.outputAssetUri,
                    createdAt = job.submittedTimestamp
                )
            )
        }

        // 2. Phase 10 ProductionTaskEntity (covers Story, Screenplay, Character, Voice, Music, Sound, VFX, Editing, Rendering)
        val prodTasks = queryProductionTasks(projectIdFilter)
        prodTasks.forEach { task ->
            val cat = mapTaskTypeToJobCategory(task.taskType)
            val progress = when (task.status) {
                "COMPLETED" -> 100
                "RUNNING" -> 55
                "PAUSED" -> 45
                "WAITING_APPROVAL" -> 80
                else -> 0
            }
            list.add(
                UnifiedProductionJob(
                    jobId = task.taskId,
                    sourceTable = "PRODUCTION_TASK",
                    category = cat,
                    projectId = task.projectId,
                    title = task.title,
                    providerId = task.providerId ?: "studio-pipeline",
                    status = task.status,
                    progressPercent = progress,
                    canPause = task.status in setOf("READY", "RUNNING", "PENDING"),
                    canResume = task.status == "PAUSED",
                    canRetry = task.status in setOf("FAILED", "CANCELLED"),
                    canCancel = task.status in setOf("PENDING", "READY", "RUNNING", "PAUSED", "WAITING_APPROVAL"),
                    payloadHash = task.payloadHash.ifBlank { computeSha256("${task.projectId}|${task.taskType}|${task.title}") },
                    errorMessage = task.errorMessage?.let { securityManager.redactSecrets(it) },
                    outputUri = task.outputArtifactId,
                    createdAt = task.updatedAt
                )
            )
        }

        list.sortedByDescending { it.createdAt }
    }

    /**
     * Queues a production task with duplicate-payload protection across active jobs.
     */
    suspend fun submitJobWithDuplicateProtection(
        projectId: String,
        category: ProductionJobCategory,
        title: String,
        payloadDescription: String,
        providerId: String
    ): Result<ProductionTaskEntity> = withContext(Dispatchers.IO) {
        val cleanTitle = securityManager.validateAndSanitizeInput(title, "Job Title", 2, 140)
            .getOrElse { return@withContext Result.failure(it) }
        val payloadHash = computeSha256("$projectId|${category.name}|$providerId|$payloadDescription")

        val existing = database.productionTaskDao().findActiveByPayloadHash(projectId, payloadHash)
        if (existing != null) {
            securityManager.recordAuditLog(
                action = "DUPLICATE_JOB_BLOCKED",
                targetResource = existing.taskId,
                detail = "Blocked duplicate ${category.label} job submission for '$cleanTitle'.",
                outcome = "VALIDATION_ERROR"
            )
            return@withContext Result.failure(
                IllegalStateException("Duplicate job prevented: active ${existing.status} task '${existing.title}' (${existing.taskId}) matches this payload.")
            )
        }

        val task = ProductionTaskEntity(
            taskId = "job_${category.name.lowercase()}_${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            stageOrder = category.ordinal + 1,
            taskType = category.name,
            title = cleanTitle,
            status = "READY",
            providerId = providerId,
            payloadHash = payloadHash,
            outputSummary = "Queued in Global Production Job Manager"
        )
        database.productionTaskDao().upsertTask(task)
        securityManager.recordAuditLog("JOB_QUEUED", task.taskId, "Queued ${category.label} job '$cleanTitle'", "ALLOWED")
        Result.success(task)
    }

    suspend fun pauseJob(jobId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val task = database.productionTaskDao().getTaskById(jobId)
            ?: return@withContext Result.failure(IllegalArgumentException("Job '$jobId' does not support pause or was not found."))
        if (task.status !in setOf("PENDING", "READY", "RUNNING")) {
            return@withContext Result.failure(IllegalStateException("Cannot pause job in status ${task.status}."))
        }
        database.productionTaskDao().upsertTask(task.copy(status = "PAUSED", updatedAt = System.currentTimeMillis()))
        securityManager.notifyProductionPaused(task.projectId, task.title, "Paused by user via Global Job Manager.")
        Result.success(Unit)
    }

    suspend fun resumeJob(jobId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val task = database.productionTaskDao().getTaskById(jobId)
            ?: return@withContext Result.failure(IllegalArgumentException("Job '$jobId' not found."))
        if (task.status != "PAUSED") {
            return@withContext Result.failure(IllegalStateException("Job '$jobId' is not PAUSED (status=${task.status})."))
        }
        database.productionTaskDao().upsertTask(task.copy(status = "READY", updatedAt = System.currentTimeMillis()))
        Result.success(Unit)
    }

    suspend fun retryJob(jobId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val genJob = database.generationJobDao().getJobById(jobId)
        if (genJob != null) {
            generationJobManager.retryJob(jobId)
            securityManager.recordAuditLog("JOB_RETRY", jobId, "Retried generation job", "ALLOWED")
            return@withContext Result.success(Unit)
        }
        val task = database.productionTaskDao().getTaskById(jobId)
            ?: return@withContext Result.failure(IllegalArgumentException("Job '$jobId' not found."))
        database.productionTaskDao().upsertTask(
            task.copy(
                status = "READY",
                retryCount = task.retryCount + 1,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
        )
        securityManager.recordAuditLog("JOB_RETRY", jobId, "Reset failed production task for retry #${task.retryCount + 1}", "ALLOWED")
        Result.success(Unit)
    }

    suspend fun cancelJob(jobId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val genJob = database.generationJobDao().getJobById(jobId)
        if (genJob != null) {
            generationJobManager.cancelJob(jobId)
            return@withContext Result.success(Unit)
        }
        val task = database.productionTaskDao().getTaskById(jobId)
            ?: return@withContext Result.failure(IllegalArgumentException("Job '$jobId' not found."))
        // Preserve already completed generated assets untouched when cancelling a task
        database.productionTaskDao().upsertTask(
            task.copy(status = "CANCELLED", errorMessage = "Cancelled by user; existing completed assets preserved.", updatedAt = System.currentTimeMillis())
        )
        Result.success(Unit)
    }

    // ── Module 5: Master Asset Library (All 13 Categories) ───────────────────────────────

    suspend fun getAllMasterAssets(projectIdFilter: String? = null): List<MasterAssetItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MasterAssetItem>()
        val catalogMap = database.assetCatalogDao().getAll().associateBy { it.assetId }

        // 1. Extended catalog items (Character portraits, Location concepts, Audio, Music, SFX, VFX, Exports)
        val catalogEntries = if (projectIdFilter != null) {
            database.assetCatalogDao().getForProject(projectIdFilter)
        } else {
            database.assetCatalogDao().getAll()
        }

        // 2. Generated Assets table
        val genAssets = queryGeneratedAssets(projectIdFilter)
        genAssets.forEach { asset ->
            val overrideMeta = catalogMap[asset.assetId]
            val cat = overrideMeta?.let { parseAssetCategory(it.assetCategory) } ?: when {
                asset.mediaType.equals("VIDEO", ignoreCase = true) &&
                    asset.title.contains("export", ignoreCase = true) -> MasterAssetCategory.FINAL_MOVIE_EXPORT
                asset.mediaType.equals("VIDEO", ignoreCase = true) -> MasterAssetCategory.GENERATED_VIDEO
                asset.title.contains("storyboard", ignoreCase = true) -> MasterAssetCategory.STORYBOARD_FRAME
                asset.title.contains("portrait", ignoreCase = true) -> MasterAssetCategory.CHARACTER_PORTRAIT
                asset.title.contains("location", ignoreCase = true) -> MasterAssetCategory.LOCATION_CONCEPT
                asset.title.contains("background", ignoreCase = true) -> MasterAssetCategory.BACKGROUND_IMAGE
                else -> MasterAssetCategory.GENERATED_IMAGE
            }
            val sizeBytes = resolveRealFileSize(asset.assetUri, asset.fileSizeBytes)
            items.add(
                MasterAssetItem(
                    assetId = asset.assetId,
                    projectId = asset.projectId,
                    category = cat,
                    title = overrideMeta?.displayName ?: asset.title,
                    uri = asset.assetUri,
                    thumbnailUri = asset.thumbnailUri,
                    providerName = asset.providerName,
                    resolution = asset.resolution,
                    isApproved = asset.isApproved,
                    fileSizeBytes = sizeBytes,
                    versionNumber = overrideMeta?.versionNumber ?: 1,
                    versionSummary = overrideMeta?.versionHistorySummary ?: "v1",
                    sourceTable = "generated_assets",
                    createdAt = asset.createdAt
                )
            )
        }

        // 3. Character DNA reference images
        val characters = queryCharacters(projectIdFilter)
        characters.filter { !it.referenceImageUri.isNullOrBlank() }.forEach { ch ->
            val aid = "charref_${ch.projectId}_${ch.characterId}"
            if (items.none { it.assetId == aid }) {
                val uri = ch.referenceImageUri!!
                items.add(
                    MasterAssetItem(
                        assetId = aid,
                        projectId = ch.projectId,
                        category = MasterAssetCategory.CHARACTER_REFERENCE,
                        title = catalogMap[aid]?.displayName ?: "${ch.name} Reference DNA",
                        uri = uri,
                        thumbnailUri = uri,
                        providerName = "Character DNA Manager",
                        resolution = "Reference",
                        isApproved = true,
                        fileSizeBytes = resolveRealFileSize(uri, 0L),
                        versionNumber = catalogMap[aid]?.versionNumber ?: 1,
                        versionSummary = catalogMap[aid]?.versionHistorySummary ?: "v1 DNA Anchor",
                        sourceTable = "project_character_dna",
                        createdAt = ch.updatedAt
                    )
                )
            }
        }

        // 4. Timeline Video/Audio/Music/SFX/VFX/Final Export references
        val timelineClips = queryTimelineClips(projectIdFilter)
        timelineClips.filter { it.filePath.isNotBlank() }.forEach { clip ->
            val aid = "clipasset_${clip.clipId}"
            if (items.none { it.assetId == aid || it.uri == clip.filePath }) {
                val cat = when (clip.trackType) {
                    com.example.editor.EditorTrackType.CHARACTER_DIALOGUE,
                    com.example.editor.EditorTrackType.VOICEOVER -> MasterAssetCategory.DIALOGUE_AUDIO
                    com.example.editor.EditorTrackType.BACKGROUND_MUSIC -> MasterAssetCategory.MUSIC_TRACK
                    com.example.editor.EditorTrackType.SOUND_EFFECTS,
                    com.example.editor.EditorTrackType.AMBIENT_AUDIO -> MasterAssetCategory.SOUND_EFFECT
                    com.example.editor.EditorTrackType.VFX_OVERLAY -> MasterAssetCategory.VFX_ASSET
                    else -> if (clip.filePath.endsWith(".mp4", ignoreCase = true)) {
                        MasterAssetCategory.GENERATED_VIDEO
                    } else {
                        MasterAssetCategory.GENERATED_IMAGE
                    }
                }
                items.add(
                    MasterAssetItem(
                        assetId = aid,
                        projectId = clip.projectId,
                        category = cat,
                        title = catalogMap[aid]?.displayName ?: clip.title,
                        uri = clip.filePath,
                        thumbnailUri = null,
                        providerName = "Timeline Track (${clip.trackType.name})",
                        resolution = "${clip.durationMs / 1000}s",
                        isApproved = true,
                        fileSizeBytes = resolveRealFileSize(clip.filePath, 0L),
                        versionNumber = catalogMap[aid]?.versionNumber ?: 1,
                        versionSummary = catalogMap[aid]?.versionHistorySummary ?: "v1 Timeline",
                        sourceTable = "editor_timeline_clips",
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }

        // 5. Catalog-only assets (e.g., registered Final Exports, Voice Profiles, Audio Stems, Location concepts)
        val existingIds = items.map { it.assetId }.toSet()
        catalogEntries.filter { it.assetId !in existingIds }.forEach { meta ->
            items.add(
                MasterAssetItem(
                    assetId = meta.assetId,
                    projectId = meta.projectId,
                    category = parseAssetCategory(meta.assetCategory),
                    title = meta.displayName,
                    uri = meta.fileUri,
                    thumbnailUri = meta.fileUri,
                    providerName = "Master Asset Catalog",
                    resolution = "Catalog",
                    isApproved = true,
                    fileSizeBytes = resolveRealFileSize(meta.fileUri, meta.fileSizeBytes),
                    versionNumber = meta.versionNumber,
                    versionSummary = meta.versionHistorySummary,
                    sourceTable = "phase12_asset_catalog",
                    createdAt = meta.updatedAt
                )
            )
        }

        items.sortedByDescending { it.createdAt }
    }

    suspend fun registerCatalogAsset(
        projectId: String,
        category: MasterAssetCategory,
        displayName: String,
        fileUri: String,
        versionSummary: String = "v1"
    ): Result<AssetCatalogMetadataEntity> = withContext(Dispatchers.IO) {
        val cleanName = securityManager.validateAndSanitizeInput(displayName, "Asset Name", 1, 120)
            .getOrElse { return@withContext Result.failure(it) }
        val item = AssetCatalogMetadataEntity(
            assetId = "cat_" + UUID.randomUUID().toString().take(10),
            projectId = projectId,
            userId = securityManager.currentScopedUserId(),
            assetCategory = category.name,
            displayName = cleanName,
            fileUri = fileUri,
            fileSizeBytes = resolveRealFileSize(fileUri, 0L),
            versionNumber = 1,
            versionHistorySummary = versionSummary
        )
        database.assetCatalogDao().upsert(item)
        Result.success(item)
    }

    suspend fun renameMasterAsset(
        asset: MasterAssetItem,
        newName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = securityManager.validateAndSanitizeInput(newName, "Asset Name", 1, 120)
            .getOrElse { return@withContext Result.failure(it) }
        val existingGen = database.generatedAssetDao().getAssetById(asset.assetId)
        if (existingGen != null) {
            database.generatedAssetDao().updateAsset(existingGen.copy(title = cleanName))
        }
        val existingCatalog = database.assetCatalogDao().getById(asset.assetId)
        val nextVersion = (existingCatalog?.versionNumber ?: asset.versionNumber) + 1
        database.assetCatalogDao().upsert(
            AssetCatalogMetadataEntity(
                assetId = asset.assetId,
                projectId = asset.projectId,
                userId = securityManager.currentScopedUserId(),
                assetCategory = asset.category.name,
                displayName = cleanName,
                fileUri = asset.uri,
                fileSizeBytes = asset.fileSizeBytes,
                versionNumber = nextVersion,
                versionHistorySummary = "v$nextVersion renamed to '$cleanName'"
            )
        )
        securityManager.recordAuditLog("ASSET_RENAME", asset.assetId, "Renamed to '$cleanName'", "ALLOWED")
        Result.success(Unit)
    }

    suspend fun deleteMasterAssetWithConfirmation(
        asset: MasterAssetItem,
        userConfirmed: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!userConfirmed) {
            return@withContext Result.failure(IllegalStateException("Delete confirmation required before removing '${asset.title}'."))
        }
        database.generatedAssetDao().deleteAsset(asset.assetId)
        database.assetCatalogDao().deleteById(asset.assetId)
        securityManager.recordAuditLog("ASSET_DELETE", asset.assetId, "Deleted asset '${asset.title}' from ${asset.projectId}", "ALLOWED")
        Result.success(Unit)
    }

    // ── Module 6: Multi-Project Isolation Manager ────────────────────────────────────────

    suspend fun createIsolatedProject(
        title: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        visualStyle: String,
        synopsis: String = ""
    ): Result<MovieProjectEntity> = withContext(Dispatchers.IO) {
        val cleanTitle = securityManager.validateAndSanitizeInput(title, "Movie Title", 2, 100)
            .getOrElse { return@withContext Result.failure(it) }
        val project = MovieProjectEntity(
            projectId = "proj_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            genre = genre.ifBlank { "Drama" },
            language = language.ifBlank { "Hindi" },
            durationMinutes = durationMinutes.coerceIn(1, 240),
            visualStyle = visualStyle.ifBlank { "Cinematic 35mm" },
            videoQuality = "1080p Full HD",
            status = "Initialized",
            scenesCount = 0,
            completionPercent = 5,
            lastEdited = "Just now",
            synopsis = synopsis
        )
        database.movieProjectDao().insertOrUpdate(project)
        securityManager.recordAuditLog("PROJECT_CREATE", project.projectId, "Created isolated project '$cleanTitle'", "ALLOWED")
        Result.success(project)
    }

    suspend fun getAllIsolatedProjectSummaries(): List<ProjectIsolationSummary> = withContext(Dispatchers.IO) {
        val projects = queryAllProjects()
        projects.map { project ->
            val pid = project.projectId
            val hasStory = database.storyIntelligenceDao().getStory(pid) != null
            val scenes = database.screenplayDao().getScenesDirect(pid)
            val chars = database.characterDnaDao().getCharactersDirect(pid)
            val shots = database.storyboardDao().getShotsDirect(pid)
            val assets = queryGeneratedAssets(pid)
            val catalog = database.assetCatalogDao().getForProject(pid)
            val jobs = queryGenerationJobs(pid).size + database.productionTaskDao().getTasksForProject(pid).size
            val clips = database.editorTimelineDao().getClipsForProject(pid)
            val exports = assets.count { it.title.contains("export", ignoreCase = true) || it.assetUri.endsWith(".mp4", ignoreCase = true) } +
                catalog.count { it.assetCategory == MasterAssetCategory.FINAL_MOVIE_EXPORT.name }

            ProjectIsolationSummary(
                projectId = pid,
                title = project.title,
                genre = project.genre,
                language = project.language,
                durationMinutes = project.durationMinutes,
                hasStory = hasStory,
                scenesCount = scenes.size,
                charactersCount = chars.size,
                storyboardShotsCount = shots.size,
                assetsCount = assets.size + catalog.size,
                jobsCount = jobs,
                timelineClipsCount = clips.size,
                exportCount = exports,
                completionPercent = project.completionPercent,
                status = project.status,
                lastUpdatedTimestamp = project.lastUpdatedTimestamp
            )
        }
    }

    // ── Helpers & Direct Scoped DB Queries ───────────────────────────────────────────────

    private fun maskSecretKey(raw: String): String {
        if (raw.length <= 6) return "••••••"
        return "${raw.take(4)}••••${raw.takeLast(3)}"
    }

    private fun computeSha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun resolveRealFileSize(uriString: String, fallbackBytes: Long): Long {
        if (fallbackBytes > 0L) return fallbackBytes
        return try {
            val path = if (uriString.startsWith("file://")) Uri.parse(uriString).path else uriString
            if (!path.isNullOrBlank()) {
                val f = File(path)
                if (f.exists() && f.isFile) f.length() else 0L
            } else {
                0L
            }
        } catch (_: Throwable) {
            0L
        }
    }

    private fun mapTaskTypeToJobCategory(taskType: String): ProductionJobCategory {
        val upper = taskType.uppercase()
        return when {
            upper.contains("STORY") -> ProductionJobCategory.STORY
            upper.contains("SCREENPLAY") || upper.contains("SCRIPT") -> ProductionJobCategory.SCREENPLAY
            upper.contains("CHARACTER") -> ProductionJobCategory.CHARACTER
            upper.contains("IMAGE") || upper.contains("STORYBOARD") -> ProductionJobCategory.IMAGE
            upper.contains("VIDEO") -> ProductionJobCategory.VIDEO
            upper.contains("VOICE") || upper.contains("DIALOGUE") -> ProductionJobCategory.VOICE
            upper.contains("MUSIC") -> ProductionJobCategory.MUSIC
            upper.contains("SOUND") || upper.contains("SFX") -> ProductionJobCategory.SOUND
            upper.contains("VFX") || upper.contains("COLOR") -> ProductionJobCategory.VFX
            upper.contains("EDIT") || upper.contains("TIMELINE") -> ProductionJobCategory.EDITING
            upper.contains("RENDER") || upper.contains("EXPORT") -> ProductionJobCategory.RENDERING
            else -> ProductionJobCategory.STORY
        }
    }

    private fun parseAssetCategory(name: String): MasterAssetCategory {
        return MasterAssetCategory.entries.find { it.name == name } ?: MasterAssetCategory.GENERATED_IMAGE
    }

    private fun queryGenerationJobs(projectIdFilter: String?): List<GenerationJobEntity> {
        val db = database.openHelper.readableDatabase
        val sql = if (projectIdFilter != null) {
            "SELECT jobId, projectId, sceneId, shotId, mediaType, generationMode, providerId, providerName, status, prompt, aspectRatio, resolution, submittedTimestamp, completedTimestamp, progressPercent, errorMessage, outputAssetUri, outputThumbnailUri, retryCount FROM generation_jobs WHERE projectId = ? ORDER BY submittedTimestamp DESC"
        } else {
            "SELECT jobId, projectId, sceneId, shotId, mediaType, generationMode, providerId, providerName, status, prompt, aspectRatio, resolution, submittedTimestamp, completedTimestamp, progressPercent, errorMessage, outputAssetUri, outputThumbnailUri, retryCount FROM generation_jobs ORDER BY submittedTimestamp DESC"
        }
        val args = if (projectIdFilter != null) arrayOf(projectIdFilter) else emptyArray()
        val list = mutableListOf<GenerationJobEntity>()
        db.query(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    GenerationJobEntity(
                        jobId = c.getString(0),
                        projectId = c.getString(1),
                        sceneId = c.getString(2),
                        shotId = c.getString(3),
                        mediaType = c.getString(4),
                        generationMode = c.getString(5),
                        providerId = c.getString(6),
                        providerName = c.getString(7),
                        status = c.getString(8),
                        prompt = c.getString(9),
                        negativePrompt = null,
                        characterId = null,
                        characterName = null,
                        referenceImageUri = null,
                        firstFrameUri = null,
                        lastFrameUri = null,
                        aspectRatio = c.getString(10),
                        resolution = c.getString(11),
                        durationSeconds = null,
                        cameraMovement = null,
                        lightingStyle = null,
                        submittedTimestamp = c.getLong(12),
                        completedTimestamp = if (c.isNull(13)) null else c.getLong(13),
                        progressPercent = c.getInt(14),
                        errorMessage = c.getString(15),
                        outputAssetUri = c.getString(16),
                        outputThumbnailUri = c.getString(17),
                        retryCount = c.getInt(18)
                    )
                )
            }
        }
        return list
    }

    private fun queryProductionTasks(projectIdFilter: String?): List<ProductionTaskEntity> {
        val db = database.openHelper.readableDatabase
        val sql = if (projectIdFilter != null) {
            "SELECT taskId, projectId, stageOrder, sceneNumber, taskType, title, dependsOnTaskIds, priority, status, retryCount, maxRetries, providerId, payloadHash, errorMessage, outputSummary, outputArtifactId, updatedAt FROM phase10_production_tasks WHERE projectId = ? ORDER BY updatedAt DESC"
        } else {
            "SELECT taskId, projectId, stageOrder, sceneNumber, taskType, title, dependsOnTaskIds, priority, status, retryCount, maxRetries, providerId, payloadHash, errorMessage, outputSummary, outputArtifactId, updatedAt FROM phase10_production_tasks ORDER BY updatedAt DESC"
        }
        val args = if (projectIdFilter != null) arrayOf(projectIdFilter) else emptyArray()
        val list = mutableListOf<ProductionTaskEntity>()
        db.query(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ProductionTaskEntity(
                        taskId = c.getString(0),
                        projectId = c.getString(1),
                        stageOrder = c.getInt(2),
                        sceneNumber = if (c.isNull(3)) null else c.getInt(3),
                        taskType = c.getString(4),
                        title = c.getString(5),
                        dependsOnTaskIds = c.getString(6),
                        priority = c.getInt(7),
                        status = c.getString(8),
                        retryCount = c.getInt(9),
                        maxRetries = c.getInt(10),
                        providerId = c.getString(11),
                        payloadHash = c.getString(12),
                        errorMessage = c.getString(13),
                        outputSummary = c.getString(14),
                        outputArtifactId = c.getString(15),
                        updatedAt = c.getLong(16)
                    )
                )
            }
        }
        return list
    }

    private fun queryGeneratedAssets(projectIdFilter: String?): List<GeneratedAssetEntity> {
        val db = database.openHelper.readableDatabase
        val sql = if (projectIdFilter != null) {
            "SELECT assetId, projectId, sceneId, sceneNumber, shotNumber, title, mediaType, assetUri, thumbnailUri, providerName, prompt, aspectRatio, resolution, durationSeconds, createdAt, isApproved, fileSizeBytes FROM generated_assets WHERE projectId = ? ORDER BY createdAt DESC"
        } else {
            "SELECT assetId, projectId, sceneId, sceneNumber, shotNumber, title, mediaType, assetUri, thumbnailUri, providerName, prompt, aspectRatio, resolution, durationSeconds, createdAt, isApproved, fileSizeBytes FROM generated_assets ORDER BY createdAt DESC"
        }
        val args = if (projectIdFilter != null) arrayOf(projectIdFilter) else emptyArray()
        val list = mutableListOf<GeneratedAssetEntity>()
        db.query(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    GeneratedAssetEntity(
                        assetId = c.getString(0),
                        projectId = c.getString(1),
                        sceneId = c.getString(2),
                        sceneNumber = if (c.isNull(3)) null else c.getInt(3),
                        shotNumber = if (c.isNull(4)) null else c.getInt(4),
                        title = c.getString(5),
                        mediaType = c.getString(6),
                        assetUri = c.getString(7),
                        thumbnailUri = c.getString(8),
                        providerName = c.getString(9),
                        prompt = c.getString(10),
                        aspectRatio = c.getString(11),
                        resolution = c.getString(12),
                        durationSeconds = if (c.isNull(13)) null else c.getInt(13),
                        createdAt = c.getLong(14),
                        isApproved = c.getInt(15) == 1,
                        fileSizeBytes = c.getLong(16)
                    )
                )
            }
        }
        return list
    }

    private fun queryCharacters(projectIdFilter: String?): List<CharacterDnaEntity> {
        val db = database.openHelper.readableDatabase
        val sql = if (projectIdFilter != null) {
            "SELECT projectId, characterId, name, ageDescription, facialAppearance, hairstyle, clothing, bodyAppearance, personality, voiceDescription, referenceImageUri, consistencyDisclaimer, updatedAt FROM project_character_dna WHERE projectId = ?"
        } else {
            "SELECT projectId, characterId, name, ageDescription, facialAppearance, hairstyle, clothing, bodyAppearance, personality, voiceDescription, referenceImageUri, consistencyDisclaimer, updatedAt FROM project_character_dna"
        }
        val args = if (projectIdFilter != null) arrayOf(projectIdFilter) else emptyArray()
        val list = mutableListOf<CharacterDnaEntity>()
        db.query(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CharacterDnaEntity(
                        projectId = c.getString(0),
                        characterId = c.getString(1),
                        name = c.getString(2),
                        ageDescription = c.getString(3),
                        facialAppearance = c.getString(4),
                        hairstyle = c.getString(5),
                        clothing = c.getString(6),
                        bodyAppearance = c.getString(7),
                        personality = c.getString(8),
                        voiceDescription = c.getString(9),
                        referenceImageUri = c.getString(10),
                        consistencyDisclaimer = c.getString(11),
                        updatedAt = c.getLong(12)
                    )
                )
            }
        }
        return list
    }

    private fun queryTimelineClips(projectIdFilter: String?): List<com.example.editor.EditorTimelineClip> {
        val db = database.openHelper.readableDatabase
        val sql = if (projectIdFilter != null) {
            "SELECT clipId, projectId, trackType, title, filePath, startOffsetMs, durationMs FROM editor_timeline_clips WHERE projectId = ?"
        } else {
            "SELECT clipId, projectId, trackType, title, filePath, startOffsetMs, durationMs FROM editor_timeline_clips"
        }
        val args = if (projectIdFilter != null) arrayOf(projectIdFilter) else emptyArray()
        val list = mutableListOf<com.example.editor.EditorTimelineClip>()
        db.query(sql, args).use { c ->
            while (c.moveToNext()) {
                val track = runCatching {
                    com.example.editor.EditorTrackType.valueOf(c.getString(2))
                }.getOrDefault(com.example.editor.EditorTrackType.MAIN_VIDEO)
                list.add(
                    com.example.editor.EditorTimelineClip(
                        clipId = c.getString(0),
                        projectId = c.getString(1),
                        trackType = track,
                        title = c.getString(3),
                        filePath = c.getString(4),
                        startOffsetMs = c.getLong(5),
                        durationMs = c.getLong(6)
                    )
                )
            }
        }
        return list
    }

    private fun queryAllProjects(): List<MovieProjectEntity> {
        val db = database.openHelper.readableDatabase
        val list = mutableListOf<MovieProjectEntity>()
        db.query("SELECT projectId, title, genre, language, durationMinutes, visualStyle, videoQuality, status, scenesCount, completionPercent, lastEdited, synopsis, director, lastUpdatedTimestamp, isSyncedToFirestore FROM movie_projects ORDER BY lastUpdatedTimestamp DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    MovieProjectEntity(
                        projectId = c.getString(0),
                        title = c.getString(1),
                        genre = c.getString(2),
                        language = c.getString(3),
                        durationMinutes = c.getInt(4),
                        visualStyle = c.getString(5),
                        videoQuality = c.getString(6),
                        status = c.getString(7),
                        scenesCount = c.getInt(8),
                        completionPercent = c.getInt(9),
                        lastEdited = c.getString(10),
                        synopsis = c.getString(11),
                        director = c.getString(12),
                        lastUpdatedTimestamp = c.getLong(13),
                        isSyncedToFirestore = c.getInt(14) == 1
                    )
                )
            }
        }
        return list
    }
}
