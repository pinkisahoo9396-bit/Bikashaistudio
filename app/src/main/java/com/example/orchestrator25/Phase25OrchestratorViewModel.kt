package com.example.orchestrator25

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CinemaGeminiAiService
import com.example.ai.FirebaseAiLogicPhase22Gateway
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase25CostApprovalEntity
import com.example.data.local.Phase25DirectorSuggestionEntity
import com.example.data.local.Phase25ProductionJobEntity
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.data.local.Phase25StepStateEntity
import com.example.data.local.Phase25TaskHistoryEntity
import com.example.video23.GoogleVeoVideoAdapter
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Immutable UI state for the Phase 25 One-Click Full Movie Production Control Center.
 */
data class Phase25UiState(
    val projectId: String = "default_project",
    // Create New Movie form state
    val movieTitle: String = "",
    val genre: String = "Action Thriller",
    val language: MovieProductionLanguage = MovieProductionLanguage.HINDI,
    val targetDurationMinutes: Int = 15,
    val storyConcept: String = "",
    val visualStyle: String = "Cinematic 35mm Anamorphic",
    val cinematicQuality: String = "1080p Full HD (24fps)",
    val aspectRatio: String = "16:9",
    val targetFps: Int = 24,
    val hero: LeadCharacterBrief = LeadCharacterBrief(role = "HERO"),
    val heroine: LeadCharacterBrief = LeadCharacterBrief(role = "HEROINE"),
    val villain: LeadCharacterBrief = LeadCharacterBrief(role = "VILLAIN"),
    val extraReferenceUris: List<String> = emptyList(),
    val preferredVideoProviderId: String = GoogleVeoVideoAdapter.PROVIDER_ID,
    val preferredVoiceProviderId: String = "elevenlabs_tts_proxy",
    val preferredMusicProviderId: String = "authorized_music_proxy",
    val freeOnDeviceMode: Boolean = false,
    val trustedBackendUrlDraft: String = "",
    val savedTrustedBackendUrl: String = "",
    // Verified pricing & provider routing
    val providerRoutes: List<Phase25ProviderRouteReport> = emptyList(),
    val verifiedEstimateUsd: Double? = null,
    val verifiedEstimateNote: String = "No verified third-party provider pricing is available without configured provider credentials.",
    // Persistent production queue & active job telemetry
    val jobs: List<Phase25ProductionJobEntity> = emptyList(),
    val selectedJobId: String? = null,
    val activeJob: Phase25ProductionJobEntity? = null,
    val steps: List<Phase25StepStateEntity> = emptyList(),
    val scenes: List<Phase25SceneMatrixEntity> = emptyList(),
    val history: List<Phase25TaskHistoryEntity> = emptyList(),
    val costApprovals: List<Phase25CostApprovalEntity> = emptyList(),
    val directorSuggestions: List<Phase25DirectorSuggestionEntity> = emptyList(),
    val assetVault: Phase25AssetVaultSummary? = null,
    val productionReport: Phase25ProductionReport? = null,
    // Tier 1 One-Click 30-Second Test Movie telemetry & Real-Device Verification
    val isRunning30sTestMovie: Boolean = false,
    val thirtySecondTestReport: Tier1ThirtySecondTestReport? = null,
    val approvedGalleryImageUris: List<String> = emptyList(),
    val approvedGalleryImagesCount: Int = 0,
    val deviceCapabilities: DeviceMediaCapabilitySnapshot? = null,
    val deviceCapabilitiesSummary: String = "",
    val galleryImportStatusMessage: String? = null,
    // Dialogs & transient notifications
    val pendingCostProposal: Phase25CostApprovalProposal? = null,
    val recoverySummary: OrchestratorRecoverySummary? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val completedStepsCount: Int
        get() = steps.count { OrchestratorStepStatus.fromStored(it.status) == OrchestratorStepStatus.COMPLETED }

    val overallProgressFraction: Float
        get() = if (steps.isEmpty()) 0f else completedStepsCount.toFloat() / steps.size.toFloat()
}

/**
 * ViewModel coordinating the Phase 25 One-Click Full Movie Production Orchestrator UI.
 * All database writes and AI/orchestration work execute strictly off the Main thread.
 */
class Phase25OrchestratorViewModel(
    private val appContext: Context,
    private val database: CinemaAppDatabase,
    private val orchestrator: Phase25MovieOrchestrator,
    initialProjectId: String = "default_project",
    private val useWorkManager: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        Phase25UiState(
            projectId = initialProjectId.ifBlank { "default_project" },
            trustedBackendUrlDraft = orchestrator.providerRouter.getConfiguredTrustedBackendUrl(),
            savedTrustedBackendUrl = orchestrator.providerRouter.getConfiguredTrustedBackendUrl()
        )
    )
    val uiState: StateFlow<Phase25UiState> = _uiState.asStateFlow()

    private var jobDetailCollectors: List<Job> = emptyList()

    init {
        refreshProviderRoutesAndEstimate()
        refreshDeviceCapabilitiesAndGalleryCount()
        observeAllProductionJobs()
        recoverInterruptedJobs()
    }

    fun refreshDeviceCapabilitiesAndGalleryCount() {
        viewModelScope.launch(Dispatchers.IO) {
            val projectId = _uiState.value.projectId
            val existingCount = DefaultTier1ImageStageGateway
                .collectVerifiedApprovedProjectImages(database, projectId)
                .size
            val effectiveCount = maxOf(existingCount, _uiState.value.approvedGalleryImageUris.size)
            val caps = RealDeviceMp4Verifier.inspectDeviceCapabilities(
                context = appContext,
                approvedGalleryImagesCount = effectiveCount
            )
            _uiState.update { state ->
                state.copy(
                    deviceCapabilities = caps,
                    deviceCapabilitiesSummary = caps.summaryLine(),
                    approvedGalleryImagesCount = maxOf(existingCount, state.approvedGalleryImageUris.size)
                )
            }
        }
    }

    fun importApprovedGalleryImages(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        val projectId = _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            val importDir = java.io.File(appContext.filesDir, "tier1_approved_images/$projectId").apply { mkdirs() }
            val importedFileUris = mutableListOf<String>()
            val now = System.currentTimeMillis()
            uris.take(DefaultTier1ImageStageGateway.MAX_TIER1_SCENES).forEachIndexed { idx, uri ->
                val dest = java.io.File(importDir, "gallery_${idx + 1}_$now.jpg")
                val copied = runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { out -> input.copyTo(out) }
                        true
                    } ?: false
                }.getOrDefault(false)
                if (copied && DefaultTier1ImageStageGateway.isVerifiedImageFile(dest)) {
                    val fileUri = android.net.Uri.fromFile(dest).toString()
                    importedFileUris.add(fileUri)
                    database.generatedAssetDao().insertAsset(
                        com.example.data.local.GeneratedAssetEntity(
                            assetId = "t1_gal_${projectId}_${now}_$idx",
                            projectId = projectId,
                            sceneId = null,
                            sceneNumber = idx + 1,
                            shotNumber = 1,
                            title = "User-Approved Gallery Image #${idx + 1}",
                            mediaType = "IMAGE",
                            assetUri = dest.absolutePath,
                            thumbnailUri = dest.absolutePath,
                            providerName = "User-Approved Gallery Image",
                            prompt = "User-selected via Android Photo Picker",
                            aspectRatio = _uiState.value.aspectRatio.ifBlank { "16:9" },
                            resolution = "Original",
                            durationSeconds = null,
                            createdAt = now,
                            isApproved = true,
                            fileSizeBytes = dest.length()
                        )
                    )
                }
            }
            val totalVerified = DefaultTier1ImageStageGateway
                .collectVerifiedApprovedProjectImages(database, projectId)
                .size
            val combinedNow = (_uiState.value.approvedGalleryImageUris + importedFileUris).distinct()
            val readyCount = maxOf(totalVerified, combinedNow.size)
            val refreshedCaps = RealDeviceMp4Verifier.inspectDeviceCapabilities(
                context = appContext,
                approvedGalleryImagesCount = readyCount
            )
            _uiState.update { state ->
                val combined = (state.approvedGalleryImageUris + importedFileUris).distinct()
                state.copy(
                    approvedGalleryImageUris = combined,
                    approvedGalleryImagesCount = maxOf(totalVerified, combined.size),
                    deviceCapabilities = refreshedCaps,
                    deviceCapabilitiesSummary = refreshedCaps.summaryLine(),
                    galleryImportStatusMessage = if (importedFileUris.isNotEmpty()) {
                        "Verified & approved ${importedFileUris.size} Gallery image(s) for Tier 1 fallback (${maxOf(totalVerified, combined.size)} ready)."
                    } else {
                        "Selected image(s) could not be decoded as valid PNG/JPEG/WEBP files."
                    },
                    statusMessage = if (importedFileUris.isNotEmpty()) {
                        "Approved ${importedFileUris.size} Gallery image(s) saved safely via Android Photo Picker."
                    } else {
                        state.statusMessage
                    },
                    errorMessage = if (importedFileUris.isEmpty()) {
                        "No valid decodable images were found in the selection."
                    } else {
                        null
                    }
                )
            }
        }
    }

    private fun observeAllProductionJobs() {
        viewModelScope.launch(Dispatchers.IO) {
            database.phase25ProductionJobDao().observeAllJobs().collect { allJobs ->
                val currentSelected = _uiState.value.selectedJobId
                val nextSelected = when {
                    currentSelected != null && allJobs.any { it.jobId == currentSelected } -> currentSelected
                    allJobs.isNotEmpty() -> allJobs.first().jobId
                    else -> null
                }
                val active = allJobs.firstOrNull { it.jobId == nextSelected }
                val selectionChanged = nextSelected != currentSelected

                _uiState.update {
                    it.copy(
                        jobs = allJobs,
                        selectedJobId = nextSelected,
                        activeJob = active
                    )
                }

                if (selectionChanged) {
                    attachJobDetailObservers(nextSelected)
                }
                if (nextSelected != null && active != null) {
                    refreshVaultAndReport(nextSelected, active.projectId)
                } else {
                    _uiState.update {
                        it.copy(
                            steps = emptyList(),
                            scenes = emptyList(),
                            history = emptyList(),
                            costApprovals = emptyList(),
                            directorSuggestions = emptyList(),
                            assetVault = null,
                            productionReport = null
                        )
                    }
                }
            }
        }
    }

    private fun attachJobDetailObservers(jobId: String?) {
        jobDetailCollectors.forEach { it.cancel() }
        jobDetailCollectors = emptyList()
        if (jobId == null) return

        val stepsJob = viewModelScope.launch(Dispatchers.IO) {
            database.phase25StepStateDao().observeStepsForJob(jobId).collect { steps ->
                _uiState.update { it.copy(steps = steps) }
                val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
                refreshVaultAndReport(jobId, projectId)
            }
        }
        val scenesJob = viewModelScope.launch(Dispatchers.IO) {
            database.phase25SceneMatrixDao().observeScenesForJob(jobId).collect { scenes ->
                _uiState.update { it.copy(scenes = scenes) }
                val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
                refreshVaultAndReport(jobId, projectId)
            }
        }
        val historyJob = viewModelScope.launch(Dispatchers.IO) {
            database.phase25TaskHistoryDao().observeHistoryForJob(jobId).collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
        val costJob = viewModelScope.launch(Dispatchers.IO) {
            database.phase25CostApprovalDao().observeApprovalsForJob(jobId).collect { approvals ->
                _uiState.update { it.copy(costApprovals = approvals) }
            }
        }
        val directorJob = viewModelScope.launch(Dispatchers.IO) {
            database.phase25DirectorSuggestionDao().observeSuggestionsForJob(jobId).collect { suggestions ->
                _uiState.update { it.copy(directorSuggestions = suggestions) }
            }
        }
        jobDetailCollectors = listOf(stepsJob, scenesJob, historyJob, costJob, directorJob)
    }

    private fun refreshVaultAndReport(jobId: String, projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val vault = runCatching { orchestrator.buildAssetVaultSummary(projectId) }.getOrNull()
            val report = runCatching { orchestrator.generateProductionReport(jobId) }.getOrNull()
            _uiState.update {
                it.copy(
                    assetVault = vault ?: it.assetVault,
                    productionReport = report ?: it.productionReport
                )
            }
        }
    }

    fun recoverInterruptedJobs() {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = orchestrator.recoverUnfinishedJobsAfterRestart()
            if (summary.resetRunningStepsCount > 0) {
                _uiState.update {
                    it.copy(
                        recoverySummary = summary,
                        statusMessage = summary.message
                    )
                }
            }
        }
    }

    fun refreshProviderRoutesAndEstimate() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val routes = orchestrator.providerRouter.evaluateAllProviders()
            val (verifiedEstUsd, estimateNote) = orchestrator.providerRouter.buildHonestProjectCostEstimate(
                preferredVideoProviderId = state.preferredVideoProviderId,
                targetDurationMinutes = state.targetDurationMinutes
            )
            val savedUrl = orchestrator.providerRouter.getConfiguredTrustedBackendUrl()
            _uiState.update {
                it.copy(
                    providerRoutes = routes,
                    verifiedEstimateUsd = verifiedEstUsd,
                    verifiedEstimateNote = estimateNote,
                    savedTrustedBackendUrl = savedUrl
                )
            }
        }
    }

    // ---- Form Mutators ----

    fun updateMovieTitle(value: String) = _uiState.update { it.copy(movieTitle = value, errorMessage = null) }
    fun updateGenre(value: String) = _uiState.update { it.copy(genre = value) }
    fun updateLanguage(language: MovieProductionLanguage) = _uiState.update { it.copy(language = language) }
    fun updateTargetDuration(minutes: Int) {
        _uiState.update { it.copy(targetDurationMinutes = minutes.coerceIn(1, 180)) }
        refreshProviderRoutesAndEstimate()
    }
    fun updateStoryConcept(value: String) = _uiState.update { it.copy(storyConcept = value, errorMessage = null) }
    fun updateVisualStyle(value: String) = _uiState.update { it.copy(visualStyle = value) }
    fun updateCinematicQuality(value: String) = _uiState.update { it.copy(cinematicQuality = value) }
    fun updateAspectRatio(value: String) = _uiState.update { it.copy(aspectRatio = value) }
    fun updateTargetFps(fps: Int) = _uiState.update { it.copy(targetFps = fps.coerceIn(24, 60)) }

    fun updateHero(transform: (LeadCharacterBrief) -> LeadCharacterBrief) =
        _uiState.update { it.copy(hero = transform(it.hero)) }

    fun updateHeroine(transform: (LeadCharacterBrief) -> LeadCharacterBrief) =
        _uiState.update { it.copy(heroine = transform(it.heroine)) }

    fun updateVillain(transform: (LeadCharacterBrief) -> LeadCharacterBrief) =
        _uiState.update { it.copy(villain = transform(it.villain)) }

    fun attachCharacterReferenceUri(role: String, uriString: String) {
        val validationError = orchestrator.providerRouter.validateReferenceAssetUri(uriString)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        _uiState.update { state ->
            when (role.uppercase()) {
                "HERO" -> state.copy(
                    hero = state.hero.copy(referenceImageUri = uriString),
                    statusMessage = "Hero reference image linked safely via Android Photo Picker.",
                    errorMessage = null
                )
                "HEROINE" -> state.copy(
                    heroine = state.heroine.copy(referenceImageUri = uriString),
                    statusMessage = "Heroine reference image linked safely via Android Photo Picker.",
                    errorMessage = null
                )
                "VILLAIN" -> state.copy(
                    villain = state.villain.copy(referenceImageUri = uriString),
                    statusMessage = "Villain reference image linked safely via Android Photo Picker.",
                    errorMessage = null
                )
                else -> state.copy(
                    extraReferenceUris = (state.extraReferenceUris + uriString).distinct(),
                    statusMessage = "Character reference image attached.",
                    errorMessage = null
                )
            }
        }
    }

    fun updatePreferredVideoProvider(providerId: String) {
        _uiState.update { it.copy(preferredVideoProviderId = providerId) }
        refreshProviderRoutesAndEstimate()
    }

    fun toggleFreeOnDeviceMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                freeOnDeviceMode = enabled,
                preferredVideoProviderId = if (enabled) {
                    Tier1FreeCinemaProviders.VIDEO_FREE_KEN_BURNS
                } else {
                    GoogleVeoVideoAdapter.PROVIDER_ID
                },
                preferredVoiceProviderId = if (enabled) {
                    Tier1FreeCinemaProviders.VOICE_FREE_GEMINI_ANDROID_TTS
                } else {
                    "elevenlabs_tts_proxy"
                },
                preferredMusicProviderId = if (enabled) {
                    Tier1FreeCinemaProviders.MUSIC_FREE_LOCAL_DSP
                } else {
                    "authorized_music_proxy"
                },
                statusMessage = if (enabled) {
                    "Tier 1 Free On-Device Mode enabled ($0.00): Gemini free quota + Android TTS fallback + Local DSP audio + Ken Burns / Media3 MP4."
                } else {
                    "Switched to Cloud Studio mode (paid third-party APIs require credentials & explicit cost approval)."
                }
            )
        }
        refreshProviderRoutesAndEstimate()
    }

    fun runOneClick30SecondTestMovie() {
        val state = _uiState.value
        if (state.isBusy || state.isRunning30sTestMovie) return
        val refUris = (listOfNotNull(
            state.hero.referenceImageUri,
            state.heroine.referenceImageUri,
            state.villain.referenceImageUri
        ) + state.extraReferenceUris + state.approvedGalleryImageUris).distinct()

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    isRunning30sTestMovie = true,
                    errorMessage = null,
                    statusMessage = "Running Tier 1 One-Click 30-Second Test Movie (Story -> Screenplay -> Storyboard -> Images -> Voice -> Music/SFX -> Media3 MP4)..."
                )
            }
            val report = orchestrator.runOneClick30SecondTestMovie(
                movieTitle = state.movieTitle.trim().ifBlank { "Dawn Over Konark (30s Test Film)" },
                storyConcept = state.storyConcept.trim().ifBlank {
                    "At first light over the Sun Temple of Konark, a young astronomer discovers a hidden solar alignment that brings her village together in hope."
                },
                language = state.language,
                genre = state.genre,
                visualStyle = state.visualStyle,
                referenceImageUris = refUris
            )
            val createdJob = database.phase25ProductionJobDao().getJobById(report.jobId)
            if (createdJob != null) {
                attachJobDetailObservers(createdJob.jobId)
                refreshVaultAndReport(createdJob.jobId, createdJob.projectId)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isRunning30sTestMovie = false,
                    selectedJobId = createdJob?.jobId ?: it.selectedJobId,
                    activeJob = createdJob ?: it.activeJob,
                    thirtySecondTestReport = report,
                    statusMessage = if (report.mp4ExistsAndVerified) {
                        "30-Second Test Movie rendered & verified (${report.mp4FileSizeBytes} bytes). Play below or open in Android Gallery."
                    } else {
                        "30-Second Test Movie finished ${report.passedChecksCount}/${report.totalChecksCount} checks. Inspect exact blockers below."
                    },
                    errorMessage = if (!report.mp4ExistsAndVerified && report.blockers.isNotEmpty()) {
                        report.blockers.first()
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun updateTrustedBackendUrlDraft(value: String) =
        _uiState.update { it.copy(trustedBackendUrlDraft = value) }

    fun saveTrustedBackendUrl() {
        val raw = _uiState.value.trustedBackendUrlDraft.trim()
        val result = orchestrator.providerRouter.configureTrustedBackendUrl(raw)
        result.fold(
            onSuccess = { normalized ->
                _uiState.update {
                    it.copy(
                        savedTrustedBackendUrl = normalized,
                        trustedBackendUrlDraft = normalized,
                        statusMessage = if (normalized.isEmpty()) {
                            "Cleared trusted backend URL. Third-party cloud providers remain API NOT CONFIGURED."
                        } else {
                            "Saved HTTPS trusted backend endpoint ($normalized). Credentials remain server-side."
                        },
                        errorMessage = null
                    )
                }
                refreshProviderRoutesAndEstimate()
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(errorMessage = err.message ?: "Only HTTPS trusted backend URLs are permitted.")
                }
            }
        )
    }

    // ---- Orchestrator Actions ----

    fun selectJob(jobId: String) {
        if (_uiState.value.selectedJobId == jobId) return
        val match = _uiState.value.jobs.firstOrNull { it.jobId == jobId }
        _uiState.update { it.copy(selectedJobId = jobId, activeJob = match) }
        attachJobDetailObservers(jobId)
        if (match != null) {
            refreshVaultAndReport(jobId, match.projectId)
        }
    }

    fun startMovieProduction() {
        val state = _uiState.value
        val blueprint = MovieProductionBlueprint(
            projectId = state.projectId,
            movieTitle = state.movieTitle,
            genre = state.genre,
            language = state.language,
            targetDurationMinutes = state.targetDurationMinutes,
            storyConcept = state.storyConcept,
            visualStyle = state.visualStyle,
            cinematicQuality = state.cinematicQuality,
            aspectRatio = state.aspectRatio,
            targetFps = state.targetFps,
            hero = state.hero,
            heroine = state.heroine,
            villain = state.villain,
            extraReferenceImageUris = state.extraReferenceUris,
            preferredVideoProviderId = state.preferredVideoProviderId,
            preferredVoiceProviderId = state.preferredVoiceProviderId,
            preferredMusicProviderId = state.preferredMusicProviderId,
            freeOnDeviceMode = state.freeOnDeviceMode
        )

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            when (val created = orchestrator.createMovieProductionJob(blueprint)) {
                is CreateMovieJobResult.ValidationError -> {
                    _uiState.update { it.copy(isBusy = false, errorMessage = created.message) }
                }
                is CreateMovieJobResult.DuplicateActiveJob -> {
                    _uiState.update {
                        it.copy(
                            selectedJobId = created.existingJob.jobId,
                            activeJob = created.existingJob,
                            statusMessage = created.message
                        )
                    }
                    attachJobDetailObservers(created.existingJob.jobId)
                    triggerBackgroundOrchestration(created.existingJob.jobId, created.existingJob.projectId)
                }
                is CreateMovieJobResult.Created -> {
                    _uiState.update {
                        it.copy(
                            selectedJobId = created.job.jobId,
                            activeJob = created.job,
                            statusMessage = created.message
                        )
                    }
                    attachJobDetailObservers(created.job.jobId)
                    triggerBackgroundOrchestration(created.job.jobId, created.job.projectId)
                }
            }
        }
    }

    private suspend fun triggerBackgroundOrchestration(jobId: String, projectId: String) {
        if (useWorkManager) {
            val workId = runCatching {
                Phase25ProductionWorker.enqueueUniqueOrchestrationWork(appContext, jobId).toString()
            }.getOrNull()
            if (workId != null) {
                database.phase25ProductionJobDao().getJobById(jobId)?.let { existing ->
                    database.phase25ProductionJobDao().upsertJob(
                        existing.copy(activeWorkRequestId = workId, updatedAt = System.currentTimeMillis())
                    )
                }
            } else {
                orchestrator.runOrchestrationPass(jobId)
            }
        } else {
            orchestrator.runOrchestrationPass(jobId)
        }
        refreshVaultAndReport(jobId, projectId)
        _uiState.update { it.copy(isBusy = false) }
    }

    fun pauseActiveJob() {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            if (useWorkManager) {
                runCatching { Phase25ProductionWorker.cancelOrchestrationWork(appContext, jobId) }
            }
            orchestrator.pauseJob(jobId)
            refreshVaultAndReport(jobId, projectId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = "Production job paused safely. All completed assets and progress are preserved."
                )
            }
        }
    }

    fun resumeActiveJob() {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            orchestrator.resumeJob(jobId, executeImmediately = false)
            triggerBackgroundOrchestration(jobId, projectId)
            _uiState.update {
                it.copy(statusMessage = "Resumed production pipeline from the latest verified checkpoint.")
            }
        }
    }

    fun cancelActiveJob() {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            if (useWorkManager) {
                runCatching { Phase25ProductionWorker.cancelOrchestrationWork(appContext, jobId) }
            }
            orchestrator.cancelJob(jobId)
            refreshVaultAndReport(jobId, projectId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = "Production job cancelled safely. No paid operations were launched."
                )
            }
        }
    }

    fun retryStep(stepNumber: Int) {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = orchestrator.retryStep(jobId, stepNumber)
            result.fold(
                onSuccess = {
                    triggerBackgroundOrchestration(jobId, projectId)
                    _uiState.update {
                        it.copy(statusMessage = "Retrying Step $stepNumber in dependency order.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Step $stepNumber is not eligible for retry."
                        )
                    }
                }
            )
        }
    }

    fun approveStepCheckpoint(stepNumber: Int) {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = orchestrator.approveStepCheckpoint(jobId, stepNumber)
            result.fold(
                onSuccess = {
                    triggerBackgroundOrchestration(jobId, projectId)
                    _uiState.update {
                        it.copy(statusMessage = "Approved Step $stepNumber checkpoint. Advancing dependent steps.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Approval failed."
                        )
                    }
                }
            )
        }
    }

    // ---- AI Director Actions ----

    fun saveDirectorSuggestion(
        suggestionId: String,
        sceneObjective: String,
        cameraAngles: String,
        shotDurationSeconds: Int,
        visualStyleRecommendation: String,
        characterContinuityNotes: String,
        transitionSuggestion: String,
        productionInstructions: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = orchestrator.updateEditableDirectorSuggestion(
                suggestionId = suggestionId,
                sceneObjective = sceneObjective,
                cameraAngles = cameraAngles,
                shotDurationSeconds = shotDurationSeconds,
                visualStyleRecommendation = visualStyleRecommendation,
                characterContinuityNotes = characterContinuityNotes,
                transitionSuggestion = transitionSuggestion,
                productionInstructions = productionInstructions
            )
            result.fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Saved editable AI Director notes for Scene ${updated.sceneNumber}.",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Unable to save director edits.") }
                }
            )
        }
    }

    fun approveDirectorSuggestion(suggestionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = orchestrator.approveDirectorSuggestion(suggestionId)
            result.fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Approved Scene ${updated.sceneNumber} AI Director plan.",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Unable to approve director plan.") }
                }
            )
        }
    }

    // ---- Scene-by-Scene Manager Actions ----

    fun approveScene(sceneNumber: Int) {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            val result = orchestrator.approveScene(jobId, sceneNumber)
            result.fold(
                onSuccess = {
                    refreshVaultAndReport(jobId, projectId)
                    _uiState.update {
                        it.copy(
                            statusMessage = "Scene $sceneNumber approved and locked.",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Unable to approve scene.") }
                }
            )
        }
    }

    fun retryOrGenerateScene(sceneNumber: Int) {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = orchestrator.retryOrGenerateScene(jobId, sceneNumber)
            result.fold(
                onSuccess = { updated ->
                    refreshVaultAndReport(jobId, projectId)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Scene ${updated.sceneNumber}: ${updated.lastError ?: "Updated scene status (${updated.finalSceneStatus})."}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Scene update failed.")
                    }
                }
            )
        }
    }

    // ---- Cost Approval & Credit Control ----

    fun openCostApprovalForStep(stepNumber: Int) {
        val jobId = _uiState.value.selectedJobId ?: return
        val spec = MasterProductionWorkflowCatalog.specFor(stepNumber)
        val step = _uiState.value.steps.firstOrNull { it.stepNumber == stepNumber }
        val providerId = step?.providerId ?: spec.defaultProviderId
        viewModelScope.launch(Dispatchers.IO) {
            val proposal = runCatching {
                orchestrator.requestPaidCostApproval(
                    jobId = jobId,
                    stepNumber = stepNumber,
                    providerId = providerId,
                    operationName = spec.title
                )
            }.getOrNull()
            if (proposal != null) {
                _uiState.update { it.copy(pendingCostProposal = proposal, errorMessage = null) }
            } else {
                _uiState.update { it.copy(errorMessage = "Unable to build cost approval proposal for Step $stepNumber.") }
            }
        }
    }

    fun confirmPendingCostApproval(approvedBudgetUsd: Double?, userNote: String) {
        val proposal = _uiState.value.pendingCostProposal ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        viewModelScope.launch(Dispatchers.IO) {
            val result = orchestrator.approveCostProposal(
                approvalId = proposal.approvalId,
                approvedBudgetUsd = approvedBudgetUsd
            )
            result.fold(
                onSuccess = {
                    val noteSuffix = if (userNote.isNotBlank()) " Note: $userNote." else ""
                    _uiState.update {
                        it.copy(
                            pendingCostProposal = null,
                            statusMessage = "Recorded explicit cost approval for ${proposal.providerDisplayName}.$noteSuffix Paid execution still requires verified backend credentials."
                        )
                    }
                    refreshVaultAndReport(proposal.jobId, projectId)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            pendingCostProposal = null,
                            errorMessage = err.message ?: "Could not record cost approval."
                        )
                    }
                }
            )
        }
    }

    fun cancelPendingCostApproval() {
        val proposal = _uiState.value.pendingCostProposal ?: return
        viewModelScope.launch(Dispatchers.IO) {
            orchestrator.cancelCostProposal(approvalId = proposal.approvalId)
            _uiState.update {
                it.copy(
                    pendingCostProposal = null,
                    statusMessage = "Cancelled cost approval safely. Zero paid operations were started."
                )
            }
        }
    }

    fun refreshReportAndVault() {
        val jobId = _uiState.value.selectedJobId ?: return
        val projectId = _uiState.value.activeJob?.projectId ?: _uiState.value.projectId
        refreshVaultAndReport(jobId, projectId)
        refreshProviderRoutesAndEstimate()
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null, recoverySummary = null) }
    }

    companion object {
        fun createForContext(
            context: Context,
            projectId: String = "default_project",
            useWorkManager: Boolean = true
        ): Phase25OrchestratorViewModel {
            val appCtx = context.applicationContext ?: context
            val db = CinemaAppDatabase.getDatabase(appCtx)
            val backendConfig = SecureBackendConfiguration()
            val videoGateway = HttpsSecureVideoBackendGateway(context = appCtx, initialConfig = backendConfig)
            val audioGateway = HttpsSecureAudioBackendGateway(context = appCtx, initialConfig = backendConfig)
            val geminiService = CinemaGeminiAiService()
            val gateway = FirebaseAiLogicPhase22Gateway(appCtx, geminiService)
            val phase22Workflow = Phase22MovieIntelligenceWorkflow(
                context = appCtx,
                database = db,
                gateway = gateway
            )
            val router = Phase25ProviderRouter(
                context = appCtx,
                geminiGateway = gateway,
                videoProviderManager = VideoProviderManager(backendGateway = videoGateway),
                videoBackendGateway = videoGateway,
                audioProviderManager = Phase24AudioProviderManager.createDefault(appCtx, audioGateway),
                audioBackendGateway = audioGateway
            )
            val orchestrator = Phase25MovieOrchestrator(
                context = appCtx,
                database = db,
                providerRouter = router,
                phase22Workflow = phase22Workflow
            )
            return Phase25OrchestratorViewModel(
                appContext = appCtx,
                database = db,
                orchestrator = orchestrator,
                initialProjectId = projectId,
                useWorkManager = useWorkManager
            )
        }
    }
}
