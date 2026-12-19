package com.example.video23

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CharacterClipMappingEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.VideoAssetVaultEntity
import com.example.data.local.VideoGenerationJobEntity
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class Phase23UiState(
    val projectId: String = "proj-mayaavi-01",
    val selectedTabIndex: Int = 0,
    val selectedProviderId: String = GoogleVeoVideoAdapter.PROVIDER_ID,
    val selectedModelId: String = "veo-3.1-generate-preview",
    val generationKind: VideoGenerationKind = VideoGenerationKind.TEXT_TO_VIDEO,
    val sceneId: String? = null,
    val sceneNumber: Int? = null,
    val sceneDescription: String = "",
    val detailedPrompt: String = "",
    val visualStyle: String = "Cinematic 35mm Anamorphic",
    val aspectRatio: String = "16:9",
    val durationSeconds: Int = 6,
    val resolution: String = "720p",
    val lighting: String = "Dramatic volumetric chiaroscuro lighting",
    val motionIntensity: MotionIntensity = MotionIntensity.MEDIUM,
    val negativePrompt: String = "",
    val selectedCameraControls: Set<CinematicCameraControl> = setOf(CinematicCameraControl.DOLLY_IN),
    val startingImageUri: String? = null,
    val sceneImageUri: String? = null,
    val motionPrompt: String = "",
    val subjectMovement: String = "",
    val environmentalMovement: String = "",
    val availableCharacters: List<CharacterVideoReference> = emptyList(),
    val selectedCharacterIds: Set<String> = emptySet(),
    val promptVersion: Int = 1,
    val backendConfig: SecureBackendConfiguration = SecureBackendConfiguration(),
    val backendUrlDraft: String = "",
    val providerStatuses: List<VideoProviderStatusReport> = emptyList(),
    val scenePipeline: List<SceneVideoPipelineItem> = emptyList(),
    val jobs: List<VideoGenerationJobEntity> = emptyList(),
    val assets: List<VideoAssetVaultEntity> = emptyList(),
    val characterMappings: List<CharacterClipMappingEntity> = emptyList(),
    val selectedPreviewAssetId: String? = null,
    val versionHistoryForSelectedAsset: List<VideoAssetVaultEntity> = emptyList(),
    val pendingPaidApprovalRequest: VideoGenerationRequestSpec? = null,
    val pendingCostEstimate: VideoCostEstimate? = null,
    val pendingApprovedOverwriteClip: VideoAssetVaultEntity? = null,
    val pendingOverwriteRequest: VideoGenerationRequestSpec? = null,
    val isSubmitting: Boolean = false,
    val isCheckingProviders: Boolean = false,
    val bannerMessage: String? = null,
    val validationErrors: List<String> = emptyList()
)

class Phase23VideoViewModel(
    val providerManager: VideoProviderManager,
    val jobQueueManager: Phase23VideoJobQueueManager,
    val backendGateway: SecureVideoBackendGateway,
    private val galleryExporter: GalleryExporter? = null,
    initialProjectId: String = "proj-mayaavi-01"
) : ViewModel() {

    private val _uiState = MutableStateFlow(Phase23UiState(projectId = initialProjectId))
    val uiState: StateFlow<Phase23UiState> = _uiState.asStateFlow()

    private var jobsCollector: Job? = null
    private var assetsCollector: Job? = null
    private var mappingsCollector: Job? = null
    private var refreshContextJob: Job? = null

    init {
        bindProject(initialProjectId)
        viewModelScope.launch {
            val saved = jobQueueManager.loadAndApplySavedBackendConfig()
            _uiState.update {
                it.copy(
                    backendConfig = saved,
                    backendUrlDraft = saved.backendBaseUrl
                )
            }
            refreshProviderAvailability()
        }
    }

    fun bindProject(projectId: String) {
        val cleanId = projectId.ifBlank { "proj-mayaavi-01" }
        _uiState.update { it.copy(projectId = cleanId) }

        jobsCollector?.cancel()
        assetsCollector?.cancel()
        mappingsCollector?.cancel()

        jobsCollector = viewModelScope.launch {
            jobQueueManager.observeJobs(cleanId).collect { jobs ->
                _uiState.update { it.copy(jobs = jobs) }
            }
        }
        assetsCollector = viewModelScope.launch {
            jobQueueManager.observeAssets(cleanId).collect { assets ->
                _uiState.update { state ->
                    val currentPreview = state.selectedPreviewAssetId
                        ?.takeIf { id -> assets.any { it.assetId == id } }
                        ?: assets.firstOrNull()?.assetId
                    state.copy(assets = assets, selectedPreviewAssetId = currentPreview)
                }
            }
        }
        mappingsCollector = viewModelScope.launch {
            jobQueueManager.observeCharacterMappings(cleanId).collect { mappings ->
                _uiState.update { it.copy(characterMappings = mappings) }
            }
        }
        refreshProjectContext()
    }

    fun stopObservers() {
        refreshContextJob?.cancel()
        jobsCollector?.cancel()
        assetsCollector?.cancel()
        mappingsCollector?.cancel()
        refreshContextJob = null
        jobsCollector = null
        assetsCollector = null
        mappingsCollector = null
    }

    override fun onCleared() {
        stopObservers()
        super.onCleared()
    }

    fun refreshProjectContext() {
        val state = _uiState.value
        refreshContextJob?.cancel()
        refreshContextJob = viewModelScope.launch {
            val chars = jobQueueManager.loadCharacterReferencesForScene(state.projectId, state.sceneNumber)
            val pipeline = jobQueueManager.buildScenePipeline(state.projectId)
            _uiState.update {
                it.copy(
                    availableCharacters = chars,
                    scenePipeline = pipeline
                )
            }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 4)) }
        if (index == 1) refreshProjectContext()
    }

    fun selectProvider(providerId: String) {
        val adapter = providerManager.getAdapter(providerId) ?: return
        val firstModel = adapter.models.firstOrNull() ?: return
        _uiState.update { state ->
            val nextKind = if (state.generationKind in firstModel.supportedKinds) {
                state.generationKind
            } else {
                firstModel.supportedKinds.first()
            }
            val nextDuration = if (state.durationSeconds in firstModel.supportedDurationsSeconds) {
                state.durationSeconds
            } else {
                firstModel.supportedDurationsSeconds.first()
            }
            val nextRes = if (state.resolution in firstModel.supportedResolutions) {
                state.resolution
            } else {
                firstModel.supportedResolutions.first()
            }
            val nextRatio = if (state.aspectRatio in firstModel.supportedAspectRatios) {
                state.aspectRatio
            } else {
                firstModel.supportedAspectRatios.first()
            }
            val filteredCameras = state.selectedCameraControls.filter { it.isSupportedBy(firstModel) }.toSet()
            state.copy(
                selectedProviderId = providerId,
                selectedModelId = firstModel.modelId,
                generationKind = nextKind,
                durationSeconds = nextDuration,
                resolution = nextRes,
                aspectRatio = nextRatio,
                selectedCameraControls = filteredCameras,
                negativePrompt = if (firstModel.supportsNegativePrompt) state.negativePrompt else "",
                validationErrors = emptyList()
            )
        }
    }

    fun selectModel(modelId: String) {
        val state = _uiState.value
        val model = providerManager.getModel(state.selectedProviderId, modelId) ?: return
        _uiState.update { cur ->
            cur.copy(
                selectedModelId = model.modelId,
                generationKind = if (cur.generationKind in model.supportedKinds) cur.generationKind else model.supportedKinds.first(),
                durationSeconds = if (cur.durationSeconds in model.supportedDurationsSeconds) cur.durationSeconds else model.supportedDurationsSeconds.first(),
                resolution = if (cur.resolution in model.supportedResolutions) cur.resolution else model.supportedResolutions.first(),
                aspectRatio = if (cur.aspectRatio in model.supportedAspectRatios) cur.aspectRatio else model.supportedAspectRatios.first(),
                selectedCameraControls = cur.selectedCameraControls.filter { it.isSupportedBy(model) }.toSet(),
                negativePrompt = if (model.supportsNegativePrompt) cur.negativePrompt else "",
                validationErrors = emptyList()
            )
        }
    }

    fun selectGenerationKind(kind: VideoGenerationKind) = _uiState.update {
        it.copy(generationKind = kind, validationErrors = emptyList())
    }

    fun updateSceneDescription(value: String) = _uiState.update { it.copy(sceneDescription = value) }
    fun updateDetailedPrompt(value: String) = _uiState.update { it.copy(detailedPrompt = value, validationErrors = emptyList()) }
    fun updateVisualStyle(value: String) = _uiState.update { it.copy(visualStyle = value) }
    fun updateAspectRatio(value: String) = _uiState.update { it.copy(aspectRatio = value) }
    fun updateDuration(seconds: Int) = _uiState.update { it.copy(durationSeconds = seconds) }
    fun updateResolution(value: String) = _uiState.update { it.copy(resolution = value) }
    fun updateLighting(value: String) = _uiState.update { it.copy(lighting = value) }
    fun updateMotionIntensity(intensity: MotionIntensity) = _uiState.update { it.copy(motionIntensity = intensity) }
    fun updateNegativePrompt(value: String) = _uiState.update { it.copy(negativePrompt = value) }
    fun updateStartingImageUri(uri: String?) = _uiState.update { it.copy(startingImageUri = uri, validationErrors = emptyList()) }
    fun updateSceneImageUri(uri: String?) = _uiState.update { it.copy(sceneImageUri = uri) }
    fun updateMotionPrompt(value: String) = _uiState.update { it.copy(motionPrompt = value) }
    fun updateSubjectMovement(value: String) = _uiState.update { it.copy(subjectMovement = value) }
    fun updateEnvironmentalMovement(value: String) = _uiState.update { it.copy(environmentalMovement = value) }

    fun toggleCameraControl(control: CinematicCameraControl) {
        val state = _uiState.value
        val model = providerManager.getModel(state.selectedProviderId, state.selectedModelId)
        if (model != null && !control.isSupportedBy(model)) {
            _uiState.update {
                it.copy(bannerMessage = "${control.displayName} is NOT SUPPORTED by ${model.displayName}.")
            }
            return
        }
        _uiState.update { cur ->
            val updated = cur.selectedCameraControls.toMutableSet()
            if (!updated.add(control)) updated.remove(control)
            cur.copy(selectedCameraControls = updated)
        }
    }

    fun toggleCharacterSelection(characterId: String) {
        _uiState.update { cur ->
            val updated = cur.selectedCharacterIds.toMutableSet()
            if (!updated.add(characterId)) updated.remove(characterId)
            cur.copy(selectedCharacterIds = updated)
        }
    }

    fun loadSceneIntoStudio(item: SceneVideoPipelineItem) {
        _uiState.update { cur ->
            cur.copy(
                selectedTabIndex = 0,
                generationKind = VideoGenerationKind.SCENE_TO_VIDEO,
                sceneId = item.sceneId,
                sceneNumber = item.sceneNumber,
                sceneDescription = item.heading,
                detailedPrompt = item.sceneDescription,
                availableCharacters = item.mappedCharacters.ifEmpty { cur.availableCharacters },
                selectedCharacterIds = item.mappedCharacters.map { it.characterId }.toSet(),
                bannerMessage = "Loaded ${item.heading} with ${item.mappedCharacters.size} Character DNA reference(s)."
            )
        }
    }

    fun buildCurrentRequest(userApprovedPaid: Boolean = false): VideoGenerationRequestSpec {
        val s = _uiState.value
        val selectedChars = s.availableCharacters.filter { it.characterId in s.selectedCharacterIds }
        return VideoGenerationRequestSpec(
            projectId = s.projectId,
            sceneId = s.sceneId,
            sceneNumber = s.sceneNumber,
            providerId = s.selectedProviderId,
            modelId = s.selectedModelId,
            generationKind = s.generationKind,
            sceneDescription = s.sceneDescription,
            detailedPrompt = s.detailedPrompt,
            visualStyle = s.visualStyle,
            aspectRatio = s.aspectRatio,
            durationSeconds = s.durationSeconds,
            resolution = s.resolution,
            cameraControls = s.selectedCameraControls.toList(),
            lighting = s.lighting,
            motionIntensity = s.motionIntensity,
            negativePrompt = s.negativePrompt.takeIf { it.isNotBlank() },
            startingImageUri = s.startingImageUri,
            sceneImageUri = s.sceneImageUri,
            motionPrompt = s.motionPrompt,
            subjectMovement = s.subjectMovement,
            environmentalMovement = s.environmentalMovement,
            characterReferences = selectedChars,
            promptVersion = s.promptVersion,
            userApprovedPaidGeneration = userApprovedPaid
        )
    }

    /**
     * Step 1 of submission: validates capability constraints and opens explicit Paid Cost Approval dialog.
     */
    fun requestGenerateVideo() {
        val draft = buildCurrentRequest(userApprovedPaid = false)
        val probeValidation = providerManager.validateRequest(draft.copy(userApprovedPaidGeneration = true))
        if (probeValidation is VideoRequestValidationResult.Invalid) {
            _uiState.update {
                it.copy(
                    validationErrors = probeValidation.errors,
                    bannerMessage = probeValidation.errors.firstOrNull()
                )
            }
            return
        }
        val costEstimate = providerManager.estimateCost(draft)
        _uiState.update {
            it.copy(
                validationErrors = emptyList(),
                pendingPaidApprovalRequest = draft.copy(estimatedCostUsd = costEstimate.estimatedUsd),
                pendingCostEstimate = costEstimate
            )
        }
    }

    fun dismissPaidApprovalDialog() {
        _uiState.update { it.copy(pendingPaidApprovalRequest = null, pendingCostEstimate = null) }
    }

    fun confirmPaidGenerationAndSubmit() {
        val req = _uiState.value.pendingPaidApprovalRequest ?: return
        _uiState.update { it.copy(pendingPaidApprovalRequest = null, pendingCostEstimate = null) }
        executeSubmit(req.copy(userApprovedPaidGeneration = true), allowOverwriteApproved = false)
    }

    fun confirmApprovedClipOverwrite() {
        val req = _uiState.value.pendingOverwriteRequest ?: return
        _uiState.update { it.copy(pendingOverwriteRequest = null, pendingApprovedOverwriteClip = null) }
        executeSubmit(req.copy(userApprovedPaidGeneration = true), allowOverwriteApproved = true)
    }

    fun dismissApprovedClipOverwrite() {
        _uiState.update { it.copy(pendingOverwriteRequest = null, pendingApprovedOverwriteClip = null) }
    }

    private fun executeSubmit(
        request: VideoGenerationRequestSpec,
        allowOverwriteApproved: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, bannerMessage = null) }
            when (val result = jobQueueManager.submitVideoJob(request, allowOverwriteApprovedClip = allowOverwriteApproved)) {
                is VideoJobSubmitResult.Submitted -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedTabIndex = 2,
                            promptVersion = it.promptVersion + 1,
                            bannerMessage = "Submitted job ${result.job.providerJobId ?: result.job.jobId} to ${result.job.providerId}."
                        )
                    }
                    refreshProjectContext()
                }
                is VideoJobSubmitResult.CompletedImmediately -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedTabIndex = 3,
                            selectedPreviewAssetId = result.asset.assetId,
                            promptVersion = it.promptVersion + 1,
                            bannerMessage = "Completed and verified MP4 clip '${result.asset.title}'."
                        )
                    }
                    refreshProjectContext()
                }
                is VideoJobSubmitResult.DuplicateActiveJob -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            bannerMessage = "Duplicate active request prevented: job ${result.existingJob.jobId} is already ${result.existingJob.status}."
                        )
                    }
                }
                is VideoJobSubmitResult.ApprovedClipOverwriteGuard -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            pendingApprovedOverwriteClip = result.approvedClip,
                            pendingOverwriteRequest = request,
                            bannerMessage = result.message
                        )
                    }
                }
                is VideoJobSubmitResult.ValidationFailed -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            validationErrors = result.errors,
                            bannerMessage = result.errors.firstOrNull()
                        )
                    }
                }
                is VideoJobSubmitResult.ProviderRejected -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            bannerMessage = "${result.providerStatus.displayLabel}: ${result.errorMessage}"
                        )
                    }
                }
            }
        }
    }

    fun pollJob(jobId: String) {
        viewModelScope.launch {
            when (val res = jobQueueManager.pollJobOnce(jobId)) {
                is VideoJobPollResult.CompletedWithAsset -> {
                    _uiState.update {
                        it.copy(
                            selectedPreviewAssetId = res.asset.assetId,
                            bannerMessage = "Clip '${res.asset.title}' verified and saved to Asset Vault."
                        )
                    }
                    refreshProjectContext()
                }
                is VideoJobPollResult.Updated -> {
                    _uiState.update { it.copy(bannerMessage = "Job ${res.job.jobId}: ${res.job.status} — ${res.job.statusMessage}") }
                }
                is VideoJobPollResult.Failed -> {
                    _uiState.update { it.copy(bannerMessage = "Poll failed: ${res.errorMessage}") }
                }
                is VideoJobPollResult.NotFound -> {
                    _uiState.update { it.copy(bannerMessage = "Job ${res.jobId} not found.") }
                }
            }
        }
    }

    fun resumePendingJobs() {
        val projectId = _uiState.value.projectId
        viewModelScope.launch {
            val results = jobQueueManager.resumePendingJobs(projectId)
            _uiState.update {
                it.copy(bannerMessage = "Polled ${results.size} pending video generation job(s).")
            }
            refreshProjectContext()
        }
    }

    fun retryJob(jobId: String) {
        viewModelScope.launch {
            when (val res = jobQueueManager.retryJob(jobId)) {
                is VideoJobSubmitResult.Submitted -> _uiState.update {
                    it.copy(bannerMessage = "Retried job as ${res.job.jobId} (attempt #${res.job.retryCount}).")
                }
                is VideoJobSubmitResult.ProviderRejected -> _uiState.update {
                    it.copy(bannerMessage = "Retry rejected (${res.providerStatus.displayLabel}): ${res.errorMessage}")
                }
                is VideoJobSubmitResult.ValidationFailed -> _uiState.update {
                    it.copy(bannerMessage = res.errors.joinToString("; "))
                }
                else -> Unit
            }
        }
    }

    fun cancelJob(jobId: String) {
        viewModelScope.launch {
            val outcome = jobQueueManager.cancelJob(jobId)
            val msg = when (outcome) {
                is ProviderCancelOutcome.Cancelled -> outcome.message
                is ProviderCancelOutcome.NotSupported -> outcome.message
                is ProviderCancelOutcome.Failed -> outcome.message
            }
            _uiState.update { it.copy(bannerMessage = msg) }
        }
    }

    fun selectPreviewAsset(assetId: String) {
        _uiState.update { it.copy(selectedPreviewAssetId = assetId) }
        val asset = _uiState.value.assets.firstOrNull { it.assetId == assetId }
        val assetSceneId = asset?.sceneId
        if (asset != null && !assetSceneId.isNullOrBlank()) {
            viewModelScope.launch {
                val versions = jobQueueManager.getClipVersionHistory(asset.projectId, assetSceneId)
                _uiState.update { it.copy(versionHistoryForSelectedAsset = versions) }
            }
        } else {
            _uiState.update { it.copy(versionHistoryForSelectedAsset = emptyList()) }
        }
    }

    fun approveClip(assetId: String) {
        viewModelScope.launch {
            val res = jobQueueManager.approveClip(assetId)
            _uiState.update { it.copy(bannerMessage = extractClipMessage(res)) }
            refreshProjectContext()
        }
    }

    fun rejectClip(assetId: String) {
        viewModelScope.launch {
            val res = jobQueueManager.rejectClip(assetId)
            _uiState.update { it.copy(bannerMessage = extractClipMessage(res)) }
            refreshProjectContext()
        }
    }

    fun renameClip(assetId: String, newTitle: String) {
        viewModelScope.launch {
            val res = jobQueueManager.renameClip(assetId, newTitle)
            _uiState.update { it.copy(bannerMessage = extractClipMessage(res)) }
        }
    }

    fun deleteClipConfirmed(assetId: String) {
        viewModelScope.launch {
            val res = jobQueueManager.deleteClip(assetId, userConfirmed = true)
            _uiState.update { it.copy(bannerMessage = extractClipMessage(res)) }
            refreshProjectContext()
        }
    }

    fun addClipToTimeline(assetId: String) {
        viewModelScope.launch {
            val res = jobQueueManager.addClipToTimeline(assetId)
            _uiState.update { it.copy(bannerMessage = extractClipMessage(res)) }
            refreshProjectContext()
        }
    }

    fun exportClipToGallery(asset: VideoAssetVaultEntity) {
        val exporter = galleryExporter ?: run {
            _uiState.update { it.copy(bannerMessage = "Gallery exporter unavailable in this runtime.") }
            return
        }
        viewModelScope.launch {
            when (val res = exporter.saveMp4ToGallery(File(asset.filePath), asset.title)) {
                is GallerySaveResult.Saved -> _uiState.update {
                    it.copy(bannerMessage = "Saved '${asset.title}' to Gallery (${res.relativeLocation}).")
                }
                is GallerySaveResult.PermissionRequired -> _uiState.update {
                    it.copy(bannerMessage = res.message)
                }
                is GallerySaveResult.Failed -> _uiState.update {
                    it.copy(bannerMessage = res.message)
                }
            }
        }
    }

    fun prepareRegenerateFromAsset(asset: VideoAssetVaultEntity) {
        _uiState.update { cur ->
            cur.copy(
                selectedTabIndex = 0,
                selectedProviderId = asset.providerId,
                selectedModelId = asset.modelId,
                sceneId = asset.sceneId,
                sceneNumber = asset.sceneNumber,
                detailedPrompt = asset.compiledPrompt,
                aspectRatio = asset.aspectRatio,
                resolution = asset.resolution,
                durationSeconds = asset.durationSeconds,
                promptVersion = asset.promptVersion + 1,
                bannerMessage = "Loaded clip '${asset.title}' into Studio for regeneration (v${asset.versionNumber + 1})."
            )
        }
    }

    fun updateBackendUrlDraft(url: String) = _uiState.update { it.copy(backendUrlDraft = url) }

    fun toggleRequireFirebaseAuth(enabled: Boolean) {
        val updated = _uiState.value.backendConfig.copy(requireFirebaseAuth = enabled)
        saveBackendConfig(updated)
    }

    fun toggleRequireAppCheck(enabled: Boolean) {
        val updated = _uiState.value.backendConfig.copy(requireAppCheck = enabled)
        saveBackendConfig(updated)
    }

    fun saveBackendUrlDraft() {
        val current = _uiState.value.backendConfig.copy(backendBaseUrl = _uiState.value.backendUrlDraft.trim())
        saveBackendConfig(current)
    }

    private fun saveBackendConfig(config: SecureBackendConfiguration) {
        viewModelScope.launch {
            val res = jobQueueManager.saveBackendConfig(config)
            res.fold(
                onSuccess = { saved ->
                    _uiState.update {
                        it.copy(
                            backendConfig = saved,
                            backendUrlDraft = saved.backendBaseUrl,
                            bannerMessage = if (saved.backendBaseUrl.isBlank()) {
                                "Backend URL cleared. Providers remain honestly API NOT CONFIGURED."
                            } else {
                                "Saved trusted HTTPS video backend URL. Probing providers..."
                            }
                        )
                    }
                    refreshProviderAvailability()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(bannerMessage = "Security check rejected backend URL: ${err.message}")
                    }
                }
            )
        }
    }

    fun refreshProviderAvailability() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingProviders = true) }
            val reports = providerManager.checkAllProvidersAvailability()
            _uiState.update {
                it.copy(
                    isCheckingProviders = false,
                    providerStatuses = reports
                )
            }
        }
    }

    fun clearBanner() = _uiState.update { it.copy(bannerMessage = null) }

    private fun extractClipMessage(res: ClipActionResult): String = when (res) {
        is ClipActionResult.Success -> res.message
        is ClipActionResult.RequiresConfirmation -> res.message
        is ClipActionResult.Failure -> res.message
    }

    companion object {
        fun createForContext(context: Context, projectId: String): Phase23VideoViewModel {
            val appCtx = context.applicationContext
            val db = CinemaAppDatabase.getDatabase(appCtx)
            val gateway = HttpsSecureVideoBackendGateway(appCtx)
            val manager = VideoProviderManager(gateway)
            val queue = Phase23VideoJobQueueManager(db, manager, gateway)
            val exporter = AndroidGalleryMediaStoreExporter(appCtx)
            return Phase23VideoViewModel(
                providerManager = manager,
                jobQueueManager = queue,
                backendGateway = gateway,
                galleryExporter = exporter,
                initialProjectId = projectId
            )
        }
    }
}
