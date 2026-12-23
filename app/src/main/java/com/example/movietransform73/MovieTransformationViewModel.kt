package com.example.movietransform73

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Coordinates the complete Mission 73 Adya Supreme Movie Transformation Studio workflow:
 * import, analysis, multi-role character replacement, multi-angle photo references,
 * camera motion capture clips, voice recording (Hindi/English/Odia), safety/rights gating,
 * Firebase AI Logic planning, undo/redo command stack, Media3 local rendering,
 * and scoped MediaStore Gallery export.
 */
class MovieTransformationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val analyzer = MovieIntelligenceAnalyzer()
    private val repository = MovieTransformationRepository(application, analyzer)
    private val planner = MovieTransformationPlanner()
    private val renderEngine = MovieTransformationRenderEngine(application, analyzer)
    private val faceDetector = CharacterIntelligenceDetector()
    private val nlDirector = MovieNaturalLanguageDirector()
    private val gpuQueueManager = MovieGpuJobQueueManager(application)

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private val _uiState = MutableStateFlow(MovieTransformationUiState())
    val uiState: StateFlow<MovieTransformationUiState> = _uiState.asStateFlow()

    init {
        loadSavedProjects()
    }

    private fun loadSavedProjects() {
        viewModelScope.launch {
            val saved = repository.loadProjects()
            if (saved.isNotEmpty()) {
                val active = saved.first()
                _uiState.update {
                    it.copy(
                        activeProject = active,
                        savedProjects = saved,
                        safetyResult = MovieTransformationSafetyGate.evaluate(active),
                        statusMessage = "Loaded '${active.title}' (${active.scenes.size} scenes, ${active.characters.sumOf { c -> c.referencePhotos.size }} refs)."
                    )
                }
            }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 3)) }
    }

    fun selectRole(role: CharacterRole) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun setPreviewModifiedMode(modified: Boolean) {
        _uiState.update { it.copy(previewModifiedMode = modified) }
    }

    fun setActiveVoiceLanguage(language: DialogueLanguage) {
        _uiState.update { it.copy(activeVoiceLanguage = language) }
    }

    fun updateProjectTitle(title: String) {
        mutateProject(recordUndo = false) { it.copy(title = title) }
    }

    fun selectSavedProject(projectId: String) {
        val target = _uiState.value.savedProjects.firstOrNull { it.projectId == projectId } ?: return
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                activeProject = target,
                canUndo = false,
                canRedo = false,
                safetyResult = MovieTransformationSafetyGate.evaluate(target),
                statusMessage = "Switched to '${target.title}'."
            )
        }
    }

    fun createNewProject() {
        undoStack.clear()
        redoStack.clear()
        val fresh = TransformationProject()
        _uiState.update {
            it.copy(
                activeProject = fresh,
                aiPlanState = AiPlanUiState.Idle,
                canUndo = false,
                canRedo = false,
                previewModifiedMode = false,
                errorMessage = null,
                safetyResult = MovieTransformationSafetyGate.evaluate(fresh),
                statusMessage = "Created new project. Import an MP4/MOV movie to begin."
            )
        }
    }

    fun importMovie(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    jobStatus = TransformJobStatus.IMPORTING,
                    progressFraction = 0.25f,
                    errorMessage = null,
                    statusMessage = "Validating and preserving original movie..."
                )
            }
            val projectId = _uiState.value.activeProject.projectId
            val result = analyzer.importAndPreserveOriginal(getApplication(), uri, projectId)
            result.onSuccess { media ->
                val updatedProject = _uiState.value.activeProject.copy(
                    title = if (_uiState.value.activeProject.title.startsWith("Untitled")) {
                        media.fileName.substringBeforeLast('.')
                    } else _uiState.value.activeProject.title,
                    mediaInfo = media,
                    scenes = emptyList(),
                    vfxConfig = _uiState.value.activeProject.vfxConfig.copy(
                        selectedTrimStartMs = 0L,
                        selectedTrimEndMs = media.durationMs
                    )
                )
                persistAndPublish(
                    project = updatedProject,
                    jobStatus = TransformJobStatus.IDLE,
                    progress = 1f,
                    status = "Original movie preserved (${media.fileName}, ${media.width}x${media.height}, ${media.durationMs / 1000}s). Tap 'Analyze Movie'."
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        jobStatus = TransformJobStatus.ERROR,
                        progressFraction = 0f,
                        errorMessage = err.message ?: "Movie import failed.",
                        statusMessage = "Import failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun analyzeImportedMovie() {
        val media = _uiState.value.activeProject.mediaInfo
        if (media == null) {
            _uiState.update { it.copy(errorMessage = "Import a movie before running analysis.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    jobStatus = TransformJobStatus.ANALYZING,
                    progressFraction = 0.35f,
                    errorMessage = null,
                    statusMessage = "Analyzing scenes, luminance, codecs & audio tracks..."
                )
            }
            val scenes = analyzer.analyzeScenes(media)
            val faceReport = faceDetector.analyzeCharactersInMovie(media, scenes)
            val updated = _uiState.value.activeProject.copy(scenes = scenes)
            val method = scenes.firstOrNull()?.detectionMethod ?: "NONE"
            _uiState.update { it.copy(faceReport = faceReport) }
            persistAndPublish(
                project = updated,
                jobStatus = TransformJobStatus.IDLE,
                progress = 1f,
                status = "Detected ${scenes.size} scenes ($method) • Faces: ${faceReport.totalFacesDetected} (~${faceReport.uniqueTrackEstimate} track)."
            )
        }
    }

    fun extractOriginalAudio() {
        val media = _uiState.value.activeProject.mediaInfo
        if (media == null) {
            _uiState.update { it.copy(errorMessage = "Import a movie before extracting audio.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Extracting original audio track (.m4a)...") }
            val res = analyzer.extractAudioTrackToM4a(getApplication(), media, _uiState.value.activeProject.projectId)
            res.onSuccess { audioFile ->
                _uiState.update {
                    it.copy(
                        extractedAudioPath = audioFile.absolutePath,
                        qaItems = MovieTransformationQaEvaluator.evaluate(it.activeProject, it.faceReport, audioFile.absolutePath),
                        statusMessage = "Extracted original audio: ${audioFile.name} (${audioFile.length() / 1024} KB)."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "Audio extraction failed: ${err.message}") }
            }
        }
    }

    fun applyNaturalLanguageInstruction(instruction: String) {
        val project = _uiState.value.activeProject
        viewModelScope.launch {
            _uiState.update { it.copy(isParsingCommand = true, errorMessage = null, statusMessage = "Parsing natural-language direction via Firebase AI...") }
            val res = nlDirector.parseInstruction(instruction, project)
            res.onSuccess { cmd ->
                val updatedVfx = project.vfxConfig.copy(
                    enableFaceReplacement = cmd.enableFaceReplacement || project.vfxConfig.enableFaceReplacement,
                    enableFullBodyReplacement = cmd.enableFullBodyReplacement || project.vfxConfig.enableFullBodyReplacement,
                    enableCostumeChange = cmd.enableCostumeChange || project.vfxConfig.enableCostumeChange,
                    enableHairStyleChange = cmd.enableHairStyleChange || project.vfxConfig.enableHairStyleChange,
                    enableBackgroundReplacement = cmd.enableBackgroundReplacement || project.vfxConfig.enableBackgroundReplacement,
                    backgroundPrompt = cmd.backgroundPrompt.ifBlank { project.vfxConfig.backgroundPrompt },
                    enableMotionTracking = cmd.enableMotionTracking || cmd.preserveOriginalActingMovements,
                    enableLipSyncAlignment = cmd.enableLipSyncAlignment || project.vfxConfig.enableLipSyncAlignment
                )
                mutateProject(recordUndo = true, label = "AI Director Instruction") { p ->
                    p.copy(vfxConfig = updatedVfx)
                }
                _uiState.update {
                    it.copy(
                        isParsingCommand = false,
                        activeVoiceLanguage = cmd.preferredLanguage ?: it.activeVoiceLanguage,
                        lastNaturalLanguageSummary = "${cmd.modelUsed}: ${cmd.summary}",
                        statusMessage = "Applied NL direction (${cmd.modelUsed}): ${cmd.summary}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isParsingCommand = false,
                        errorMessage = err.message ?: "Failed to parse instruction."
                    )
                }
            }
        }
    }

    fun exportColabGpuBundle() {
        val project = _uiState.value.activeProject
        viewModelScope.launch {
            val res = gpuQueueManager.exportColabJobBundleZip(project)
            res.onSuccess { zip ->
                _uiState.update {
                    it.copy(
                        exportedGpuBundlePath = zip.absolutePath,
                        statusMessage = "Exported Colab T4 job bundle: ${zip.name} (${zip.length() / 1024} KB)."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "GPU bundle export failed.") }
            }
        }
    }

    fun incrementCameraXFrameCount() {
        _uiState.update { it.copy(cameraXFrameCount = it.cameraXFrameCount + 1) }
    }

    fun deleteBiometricAndVoiceData() {
        val project = _uiState.value.activeProject
        viewModelScope.launch {
            repository.stopActiveRecorderSafely()
            val deleted = repository.deleteBiometricAndVoiceData(project.projectId).getOrDefault(0)
            val cleared = project.copy(
                characters = project.characters.map {
                    it.copy(
                        referencePhotos = emptyList(),
                        identityConsentAttested = false,
                        subjectIsConfirmedAdult = false,
                        subjectConsentName = ""
                    )
                },
                motionClips = emptyList(),
                voiceTracks = emptyList()
            )
            persistAndPublish(
                project = cleared,
                jobStatus = TransformJobStatus.IDLE,
                progress = 0f,
                status = "Privacy wipe complete: removed $deleted reference/voice/motion file(s). Original movie kept intact."
            )
        }
    }

    fun updateRightsAttestation(transform: (RightsAndConsentAttestation) -> RightsAndConsentAttestation) {
        mutateProject(recordUndo = true, label = "Update Rights Attestation") { project ->
            val nextRights = transform(project.rightsAttestation).copy(attestedAtMs = System.currentTimeMillis())
            project.copy(rightsAttestation = nextRights)
        }
    }

    fun updateCharacterProfile(role: CharacterRole, transform: (CharacterReferenceProfile) -> CharacterReferenceProfile) {
        mutateProject(recordUndo = true, label = "Update ${role.displayName}") { project ->
            val updatedChars = project.characters.map { profile ->
                if (profile.role == role) transform(profile) else profile
            }
            project.copy(characters = updatedChars)
        }
    }

    fun addReferencePhoto(uri: Uri, role: CharacterRole, angle: ReferencePhotoAngle) {
        viewModelScope.launch {
            val projectId = _uiState.value.activeProject.projectId
            val result = repository.copyReferencePhoto(uri, projectId, role, angle)
            result.onSuccess { refPhoto ->
                mutateProject(recordUndo = true, label = "Add ${angle.label} photo") { project ->
                    val updatedChars = project.characters.map { profile ->
                        if (profile.role == role) {
                            profile.copy(referencePhotos = profile.referencePhotos + refPhoto)
                        } else profile
                    }
                    project.copy(characters = updatedChars)
                }
                _uiState.update { it.copy(statusMessage = "Added ${angle.label} reference for ${role.displayName}.") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save reference photo.") }
            }
        }
    }

    fun removeReferencePhoto(role: CharacterRole, photoId: String) {
        mutateProject(recordUndo = true, label = "Remove photo") { project ->
            project.copy(
                characters = project.characters.map { c ->
                    if (c.role == role) c.copy(referencePhotos = c.referencePhotos.filterNot { it.photoId == photoId })
                    else c
                }
            )
        }
    }

    fun addMotionClipFromGallery(uri: Uri, role: CharacterRole) {
        viewModelScope.launch {
            val project = _uiState.value.activeProject
            val targetId = project.characters.firstOrNull { it.role == role }?.characterId
            val result = repository.copyMotionVideo(uri, project.projectId, "${role.displayName} Motion Take", targetId)
            result.onSuccess { clip ->
                mutateProject(recordUndo = true, label = "Add Motion Clip") { p ->
                    p.copy(motionClips = p.motionClips + clip)
                }
                _uiState.update { it.copy(statusMessage = "Attached motion clip (${clip.durationMs / 1000}s) to ${role.displayName}.") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Failed to attach motion clip.") }
            }
        }
    }

    fun registerCameraMotionCapture(file: File, role: CharacterRole) {
        viewModelScope.launch {
            if (!file.exists() || file.length() == 0L) {
                _uiState.update { it.copy(errorMessage = "Captured motion video is empty or canceled.") }
                return@launch
            }
            val info = analyzer.inspectLocalFile(file)
            val project = _uiState.value.activeProject
            val targetId = project.characters.firstOrNull { it.role == role }?.characterId
            val clip = MotionCaptureClip(
                label = "${role.displayName} Camera Capture",
                sourceUriOrPath = file.absolutePath,
                captureSource = "CAMERA_CAPTURE",
                durationMs = info.durationMs,
                targetCharacterId = targetId,
                keyframeCountEstimate = ((info.durationMs / 1000L) * 24L).toInt().coerceAtLeast(1)
            )
            mutateProject(recordUndo = true, label = "Camera Motion Capture") { p ->
                p.copy(motionClips = p.motionClips + clip)
            }
            _uiState.update { it.copy(statusMessage = "Saved camera motion clip (${info.durationMs / 1000}s).") }
        }
    }

    fun createCameraMotionOutputFile(): File =
        repository.createMotionCaptureOutputFile(_uiState.value.activeProject.projectId)

    fun startVoiceRecording() {
        val res = repository.startVoiceRecording(_uiState.value.activeProject.projectId)
        res.onSuccess {
            _uiState.update {
                it.copy(
                    isRecordingVoice = true,
                    jobStatus = TransformJobStatus.RECORDING_VOICE,
                    errorMessage = null,
                    statusMessage = "Recording ${it.activeVoiceLanguage.displayName} voice track..."
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRecordingVoice = false,
                    jobStatus = TransformJobStatus.ERROR,
                    errorMessage = "Microphone recording failed: ${err.message}"
                )
            }
        }
    }

    fun stopVoiceRecordingAndSave(
        title: String,
        dialogueText: String,
        emotion: VoiceEmotion,
        consentAttested: Boolean,
        speakerName: String,
        targetRole: CharacterRole
    ) {
        val res = repository.stopVoiceRecording()
        res.onSuccess { (file, durationMs) ->
            val lang = _uiState.value.activeVoiceLanguage
            val targetCharId = _uiState.value.activeProject.characters.firstOrNull { it.role == targetRole }?.characterId
            val track = VoiceTrackSpec(
                title = title.ifBlank { "${targetRole.displayName} ${lang.code} Take" },
                language = lang,
                emotion = emotion,
                dialogueText = dialogueText,
                audioFilePath = file.absolutePath,
                durationMs = durationMs,
                targetCharacterId = targetCharId,
                voiceConsentAttested = consentAttested,
                speakerConsentName = speakerName
            )
            _uiState.update { it.copy(isRecordingVoice = false, jobStatus = TransformJobStatus.IDLE) }
            mutateProject(recordUndo = true, label = "Add Voice Track") { p ->
                p.copy(voiceTracks = p.voiceTracks + track)
            }
            _uiState.update { it.copy(statusMessage = "Saved ${lang.displayName} voice clip (${durationMs / 1000}s).") }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRecordingVoice = false,
                    jobStatus = TransformJobStatus.ERROR,
                    errorMessage = err.message ?: "Failed to stop voice recording."
                )
            }
        }
    }

    fun addScriptedVoiceTrack(
        title: String,
        dialogueText: String,
        emotion: VoiceEmotion,
        consentAttested: Boolean,
        speakerName: String,
        targetRole: CharacterRole
    ) {
        val lang = _uiState.value.activeVoiceLanguage
        val targetCharId = _uiState.value.activeProject.characters.firstOrNull { it.role == targetRole }?.characterId
        val track = VoiceTrackSpec(
            title = title.ifBlank { "${targetRole.displayName} Dialogue (${lang.code})" },
            language = lang,
            emotion = emotion,
            dialogueText = dialogueText,
            targetCharacterId = targetCharId,
            voiceConsentAttested = consentAttested,
            speakerConsentName = speakerName
        )
        mutateProject(recordUndo = true, label = "Add Dialogue Spec") { p ->
            p.copy(voiceTracks = p.voiceTracks + track)
        }
    }

    fun updateVfxConfig(transform: (VfxLayerConfig) -> VfxLayerConfig) {
        mutateProject(recordUndo = true, label = "Update VFX & Grade") { p ->
            p.copy(vfxConfig = transform(p.vfxConfig))
        }
    }

    fun generateAiTransformationPlan() {
        val project = _uiState.value.activeProject
        val safety = MovieTransformationSafetyGate.evaluate(project)
        if (!safety.isAllowed) {
            _uiState.update {
                it.copy(
                    safetyResult = safety,
                    aiPlanState = AiPlanUiState.Error(safety.blockers.first()),
                    jobStatus = TransformJobStatus.BLOCKED,
                    statusMessage = "Safety gate blocked AI planning."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiPlanState = AiPlanUiState.Loading,
                    jobStatus = TransformJobStatus.PLANNING_AI,
                    errorMessage = null,
                    statusMessage = "Generating structured transformation plan via Firebase AI..."
                )
            }
            try {
                val result = planner.generateTransformationPlan(project) { partial ->
                    _uiState.update { it.copy(aiPlanState = AiPlanUiState.Streaming(partial)) }
                }
                result.onSuccess { plan ->
                    val updated = project.copy(aiPlan = plan)
                    persistAndPublish(
                        project = updated,
                        jobStatus = TransformJobStatus.IDLE,
                        progress = 1f,
                        status = "Gemini (${plan.modelUsed}) generated ${plan.scenePlans.size}-scene transformation plan."
                    )
                    _uiState.update { it.copy(aiPlanState = AiPlanUiState.Success(plan)) }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            aiPlanState = AiPlanUiState.Error(err.localizedMessage ?: "Firebase AI plan failed."),
                            jobStatus = TransformJobStatus.ERROR,
                            errorMessage = err.localizedMessage ?: "Firebase AI plan failed.",
                            statusMessage = "AI plan error: ${err.localizedMessage}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun renderModifiedMovie() {
        val project = _uiState.value.activeProject
        val safety = MovieTransformationSafetyGate.evaluate(project)
        if (!safety.isAllowed) {
            _uiState.update {
                it.copy(
                    safetyResult = safety,
                    jobStatus = TransformJobStatus.BLOCKED,
                    errorMessage = safety.blockers.first(),
                    statusMessage = "Render blocked by safety gate."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    jobStatus = TransformJobStatus.RENDERING_LOCAL,
                    progressFraction = 0.05f,
                    errorMessage = null,
                    statusMessage = "Starting Media3 local edit & color render..."
                )
            }
            val result = renderEngine.renderModifiedMovie(project) { frac, msg ->
                _uiState.update { it.copy(progressFraction = frac, statusMessage = msg) }
            }
            result.onSuccess { report ->
                val updated = project.copy(latestRender = report)
                val nextStatus = if (report.pendingGpuTasks.isEmpty()) {
                    TransformJobStatus.COMPLETED
                } else {
                    TransformJobStatus.READY_WITH_GPU_HANDOFF
                }
                val summary = if (report.pendingGpuTasks.isEmpty()) {
                    "Verified MP4 ready (${report.fileSizeBytes / 1024} KB, SHA-256 ${report.sha256.take(12)}…)."
                } else {
                    "Local MP4 rendered (${report.fileSizeBytes / 1024} KB). ${report.pendingGpuTasks.size} heavy AI swap task(s) require Colab/Kaggle T4 GPU."
                }
                persistAndPublish(updated, nextStatus, 1f, summary)
                _uiState.update { it.copy(previewModifiedMode = true) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        jobStatus = TransformJobStatus.ERROR,
                        progressFraction = 0f,
                        errorMessage = err.message ?: "Media3 render failed.",
                        statusMessage = "Render failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun exportLatestRenderToGallery() {
        val report = _uiState.value.activeProject.latestRender
        if (report == null) {
            _uiState.update { it.copy(errorMessage = "Render a modified MP4 before exporting to Gallery.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    jobStatus = TransformJobStatus.EXPORTING_GALLERY,
                    progressFraction = 0.5f,
                    errorMessage = null,
                    statusMessage = "Exporting verified MP4 to Android Gallery (Movies/BikashAIStudio)..."
                )
            }
            val file = File(report.outputFilePath)
            val title = _uiState.value.activeProject.title
            val outName = "bikash_m73_${title.take(24)}_${System.currentTimeMillis()}.mp4"
            val result = repository.exportMp4ToGallery(file, title, outName)
            result.onSuccess { uriStr ->
                val updated = _uiState.value.activeProject.copy(
                    latestRender = report.copy(galleryExportUri = uriStr)
                )
                persistAndPublish(
                    project = updated,
                    jobStatus = TransformJobStatus.COMPLETED,
                    progress = 1f,
                    status = "Exported to Android Gallery: Movies/BikashAIStudio/$outName"
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        jobStatus = TransformJobStatus.ERROR,
                        errorMessage = "Gallery export failed: ${err.message}",
                        statusMessage = "Gallery export failed."
                    )
                }
            }
        }
    }

    fun undo() {
        val snapshot = undoStack.removeLastOrNull() ?: return
        val current = _uiState.value.activeProject
        redoStack.addLast(captureSnapshot(current, "Redo ${snapshot.description}"))
        val restored = applySnapshot(current, snapshot)
        viewModelScope.launch {
            persistAndPublish(restored, TransformJobStatus.IDLE, 0f, "Undid: ${snapshot.description}")
        }
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value.activeProject
        undoStack.addLast(captureSnapshot(current, snapshot.description))
        val restored = applySnapshot(current, snapshot)
        viewModelScope.launch {
            persistAndPublish(restored, TransformJobStatus.IDLE, 0f, "Redid: ${snapshot.description}")
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun mutateProject(
        recordUndo: Boolean,
        label: String = "Edit",
        transform: (TransformationProject) -> TransformationProject
    ) {
        val current = _uiState.value.activeProject
        if (recordUndo) {
            undoStack.addLast(captureSnapshot(current, label))
            if (undoStack.size > 25) undoStack.removeFirst()
            redoStack.clear()
        }
        val next = transform(current)
        val safety = MovieTransformationSafetyGate.evaluate(next)
        val gpuPlan = gpuQueueManager.buildGpuPlan(next)
        _uiState.update {
            it.copy(
                activeProject = next,
                safetyResult = safety,
                gpuPlan = gpuPlan,
                qaItems = MovieTransformationQaEvaluator.evaluate(next, it.faceReport, it.extractedAudioPath),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        viewModelScope.launch {
            val saved = repository.saveProject(next)
            val list = repository.loadProjects()
            _uiState.update { it.copy(activeProject = saved, savedProjects = list) }
        }
    }

    private suspend fun persistAndPublish(
        project: TransformationProject,
        jobStatus: TransformJobStatus,
        progress: Float,
        status: String
    ) {
        val saved = repository.saveProject(project)
        val list = repository.loadProjects()
        val gpuPlan = gpuQueueManager.buildGpuPlan(saved)
        _uiState.update {
            it.copy(
                activeProject = saved,
                savedProjects = list,
                jobStatus = jobStatus,
                progressFraction = progress,
                statusMessage = status,
                safetyResult = MovieTransformationSafetyGate.evaluate(saved),
                gpuPlan = gpuPlan,
                qaItems = MovieTransformationQaEvaluator.evaluate(saved, it.faceReport, it.extractedAudioPath),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun captureSnapshot(p: TransformationProject, label: String): EditorSnapshot =
        EditorSnapshot(
            description = label,
            characters = p.characters,
            motionClips = p.motionClips,
            voiceTracks = p.voiceTracks,
            vfxConfig = p.vfxConfig,
            rightsAttestation = p.rightsAttestation
        )

    private fun applySnapshot(p: TransformationProject, s: EditorSnapshot): TransformationProject =
        p.copy(
            characters = s.characters,
            motionClips = s.motionClips,
            voiceTracks = s.voiceTracks,
            vfxConfig = s.vfxConfig,
            rightsAttestation = s.rightsAttestation
        )

    override fun onCleared() {
        repository.stopActiveRecorderSafely()
        super.onCleared()
    }
}
