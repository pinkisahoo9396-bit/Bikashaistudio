package com.example.data

import com.example.data.models.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class CinemaStudioRepository {

    private val _timelineClips = MutableStateFlow<List<TimelineClip>>(createDefaultClips())
    val timelineClips: StateFlow<List<TimelineClip>> = _timelineClips.asStateFlow()

    private val timelineUndoStack = ArrayDeque<List<TimelineClip>>()
    private val timelineRedoStack = ArrayDeque<List<TimelineClip>>()
    private val maxTimelineHistorySteps = 30

    private val _canUndoTimeline = MutableStateFlow(false)
    val canUndoTimeline: StateFlow<Boolean> = _canUndoTimeline.asStateFlow()

    private val _canRedoTimeline = MutableStateFlow(false)
    val canRedoTimeline: StateFlow<Boolean> = _canRedoTimeline.asStateFlow()

    private fun pushTimelineState(nextClips: List<TimelineClip>) {
        val current = _timelineClips.value
        if (nextClips == current) return
        if (timelineUndoStack.size >= maxTimelineHistorySteps) {
            timelineUndoStack.removeFirst()
        }
        timelineUndoStack.addLast(current)
        timelineRedoStack.clear()
        _timelineClips.value = nextClips
        _canUndoTimeline.value = timelineUndoStack.isNotEmpty()
        _canRedoTimeline.value = false
    }

    fun undoTimelineEdit(): Boolean {
        val previous = timelineUndoStack.removeLastOrNull() ?: return false
        timelineRedoStack.addLast(_timelineClips.value)
        _timelineClips.value = previous
        _canUndoTimeline.value = timelineUndoStack.isNotEmpty()
        _canRedoTimeline.value = timelineRedoStack.isNotEmpty()
        return true
    }

    fun redoTimelineEdit(): Boolean {
        val restored = timelineRedoStack.removeLastOrNull() ?: return false
        timelineUndoStack.addLast(_timelineClips.value)
        _timelineClips.value = restored
        _canUndoTimeline.value = timelineUndoStack.isNotEmpty()
        _canRedoTimeline.value = timelineRedoStack.isNotEmpty()
        return true
    }

    private val _characters = MutableStateFlow<List<CharacterProfile>>(createDefaultCharacters())
    val characters: StateFlow<List<CharacterProfile>> = _characters.asStateFlow()

    private val _censorCertificate = MutableStateFlow(
        CensorCertificate(
            certificateId = "CBFC/MUM/U/2026/09482",
            filmTitle = "MAYAAVI: THE ULTRA CINEMA",
            rating = CensorRating.UA_16,
            director = "Bikash Kumar Naik",
            producer = "Universal Studio & PaAbStream Entertainment",
            durationText = "02 Hrs 34 Mins 20 Secs",
            issueDate = "26-10-2026",
            censorBoardLocation = "Central Board of Film Certification (CBFC) - Mumbai"
        )
    )
    val censorCertificate: StateFlow<CensorCertificate> = _censorCertificate.asStateFlow()

    private val _selfHealingStatus = MutableStateFlow(SelfHealingStatus())
    val selfHealingStatus: StateFlow<SelfHealingStatus> = _selfHealingStatus.asStateFlow()

    private val _automatedProcesses = MutableStateFlow<List<AutomatedProcess>>(createDefaultAutomatedProcesses())
    val automatedProcesses: StateFlow<List<AutomatedProcess>> = _automatedProcesses.asStateFlow()

    private val _commandTelemetry = MutableStateFlow(CommandTelemetry())
    val commandTelemetry: StateFlow<CommandTelemetry> = _commandTelemetry.asStateFlow()

    // World Class AI Movie Studio System Engine
    private val _activeFilmStyle = MutableStateFlow(FilmStylePreset.HOLLYWOOD_NOLAN_IMAX)
    val activeFilmStyle: StateFlow<FilmStylePreset> = _activeFilmStyle.asStateFlow()

    private val _storyboardShots = MutableStateFlow<List<StoryboardShot>>(createDefaultStoryboard())
    val storyboardShots: StateFlow<List<StoryboardShot>> = _storyboardShots.asStateFlow()

    private val _lockedCharacters = MutableStateFlow<List<CharacterConsistencyLock>>(createDefaultLockedCharacters())
    val lockedCharacters: StateFlow<List<CharacterConsistencyLock>> = _lockedCharacters.asStateFlow()

    private val _backgroundEnvironments = MutableStateFlow<List<BackgroundEnvironment>>(createDefaultBackgrounds())
    val backgroundEnvironments: StateFlow<List<BackgroundEnvironment>> = _backgroundEnvironments.asStateFlow()

    private val _wardrobeCatalog = MutableStateFlow<List<WardrobeItem>>(createDefaultWardrobe())
    val wardrobeCatalog: StateFlow<List<WardrobeItem>> = _wardrobeCatalog.asStateFlow()

    private val _voiceCloneProfiles = MutableStateFlow<List<VoiceCloneProfile>>(createDefaultVoiceClones())
    val voiceCloneProfiles: StateFlow<List<VoiceCloneProfile>> = _voiceCloneProfiles.asStateFlow()

    private val _musicScore = MutableStateFlow(MusicScoreState())
    val musicScore: StateFlow<MusicScoreState> = _musicScore.asStateFlow()

    private val _deepFakeState = MutableStateFlow(DeepFakeStudioState())
    val deepFakeState: StateFlow<DeepFakeStudioState> = _deepFakeState.asStateFlow()

    private val _availableLightingStyles = MutableStateFlow<List<LightingStyle>>(createDefaultLightingStyles())
    val availableLightingStyles: StateFlow<List<LightingStyle>> = _availableLightingStyles.asStateFlow()

    private val _activeLightingStyle = MutableStateFlow<LightingStyle>(createDefaultLightingStyles().first())
    val activeLightingStyle: StateFlow<LightingStyle> = _activeLightingStyle.asStateFlow()

    private val _motionBlurState = MutableStateFlow(CinematicMotionBlurState())
    val motionBlurState: StateFlow<CinematicMotionBlurState> = _motionBlurState.asStateFlow()

    private val _audioMixingState = MutableStateFlow(AudioMixingEngineState())
    val audioMixingState: StateFlow<AudioMixingEngineState> = _audioMixingState.asStateFlow()

    private val _projectMetadata = MutableStateFlow(CinematicProjectMetadata())
    val projectMetadata: StateFlow<CinematicProjectMetadata> = _projectMetadata.asStateFlow()

    private val _exportTemplates = MutableStateFlow<List<CinematicExportTemplate>>(DEFAULT_EXPORT_TEMPLATES)
    val exportTemplates: StateFlow<List<CinematicExportTemplate>> = _exportTemplates.asStateFlow()

    private val _activeExportTemplateId = MutableStateFlow<String?>("tpl-hollywood-scifi")
    val activeExportTemplateId: StateFlow<String?> = _activeExportTemplateId.asStateFlow()

    private val _aiPartnerAgreements = MutableStateFlow<List<AiVideoPartnerAgreement>>(DEFAULT_AI_PARTNER_AGREEMENTS)
    val aiPartnerAgreements: StateFlow<List<AiVideoPartnerAgreement>> = _aiPartnerAgreements.asStateFlow()

    private val _supremeEngines = MutableStateFlow<List<EngineModule>>(SUPREME_20_ENGINES)
    val supremeEngines: StateFlow<List<EngineModule>> = _supremeEngines.asStateFlow()

    private val _selectedEngineNumber = MutableStateFlow(1)
    val selectedEngineNumber: StateFlow<Int> = _selectedEngineNumber.asStateFlow()

    private val _movieProjects = MutableStateFlow<List<MovieProject>>(DEFAULT_MOVIE_PROJECTS)
    val movieProjects: StateFlow<List<MovieProject>> = _movieProjects.asStateFlow()

    private val _oneClickPipeline = MutableStateFlow(OneClickProductionPipeline())
    val oneClickPipeline: StateFlow<OneClickProductionPipeline> = _oneClickPipeline.asStateFlow()

    private val _aiModelProviders = MutableStateFlow<List<AiModelProviderInfo>>(DEFAULT_AI_MODEL_PROVIDERS)
    val aiModelProviders: StateFlow<List<AiModelProviderInfo>> = _aiModelProviders.asStateFlow()

    fun toggleTurboMode() {
        val current = _commandTelemetry.value
        val newTurbo = !current.isTurboMode
        _commandTelemetry.value = current.copy(
            isTurboMode = newTurbo,
            gpuLoadPercent = if (newTurbo) 98 else 86,
            renderThroughputFps = if (newTurbo) 240 else 144,
            activeWorkers = if (newTurbo) 32 else 18
        )
    }

    fun toggleProcessStatus(processId: String) {
        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == processId) {
                val nextStatus = when (proc.status) {
                    ProcessStatus.RUNNING -> ProcessStatus.PAUSED
                    ProcessStatus.PAUSED -> ProcessStatus.RUNNING
                    ProcessStatus.COMPLETED -> ProcessStatus.RUNNING
                    ProcessStatus.QUEUED -> ProcessStatus.RUNNING
                }
                val resetProgress = if (proc.status == ProcessStatus.COMPLETED) 0.05f else proc.progress
                proc.copy(status = nextStatus, progress = resetProgress)
            } else proc
        }
    }

    fun pauseAllProcesses() {
        _automatedProcesses.value = _automatedProcesses.value.map {
            if (it.status == ProcessStatus.RUNNING) it.copy(status = ProcessStatus.PAUSED) else it
        }
    }

    fun resumeAllProcesses() {
        _automatedProcesses.value = _automatedProcesses.value.map {
            if (it.status == ProcessStatus.PAUSED || it.status == ProcessStatus.QUEUED) {
                it.copy(status = ProcessStatus.RUNNING)
            } else it
        }
    }

    fun queueNewProcess(
        name: String,
        category: ProcessCategory,
        description: String,
        targetAsset: String
    ) {
        val newProc = AutomatedProcess(
            id = UUID.randomUUID().toString(),
            name = name,
            category = category,
            description = description,
            progress = 0.02f,
            status = ProcessStatus.RUNNING,
            speedMetric = when (category) {
                ProcessCategory.BACKGROUND_RENDERING -> "160 fps (4K HDR)"
                ProcessCategory.SCENE_SYNTHESIS -> "48 TFLOPS Neural"
                ProcessCategory.ASSET_INGESTION -> "Zero-Latency Rigging"
                ProcessCategory.SENSOR_SYNC -> "1000 Hz Gyro"
                else -> "Autonomous Kernel"
            },
            etaSeconds = 45,
            targetAsset = targetAsset,
            allocatedThreads = if (_commandTelemetry.value.isTurboMode) 16 else 8
        )
        _automatedProcesses.value = listOf(newProc) + _automatedProcesses.value
    }

    fun advanceProcessProgress(turboMultiplier: Float = 1.0f) {
        val currentProcesses = _automatedProcesses.value
        var newlyCompleted = 0
        val updated = currentProcesses.map { proc ->
            if (proc.status == ProcessStatus.RUNNING) {
                val step = (0.012f + (0.008f * (proc.id.hashCode() % 3).coerceAtLeast(0))) * turboMultiplier
                val nextProgress = (proc.progress + step).coerceAtMost(1.0f)
                val newStatus = if (nextProgress >= 1.0f) {
                    newlyCompleted++
                    ProcessStatus.COMPLETED
                } else ProcessStatus.RUNNING
                val nextEta = if (newStatus == ProcessStatus.COMPLETED) 0 else ((1.0f - nextProgress) * 60).toInt().coerceAtLeast(1)
                proc.copy(progress = nextProgress, status = newStatus, etaSeconds = nextEta)
            } else proc
        }
        _automatedProcesses.value = updated
        if (newlyCompleted > 0) {
            val telemetry = _commandTelemetry.value
            _commandTelemetry.value = telemetry.copy(
                totalTasksCompleted = telemetry.totalTasksCompleted + newlyCompleted
            )
        }
    }

    // Timeline editing actions
    fun addClip(trackType: TrackType, title: String, durationMs: Long = 4000L) {
        val current = _timelineClips.value
        val lastEnd = current.filter { it.trackType == trackType }.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        val newClip = TimelineClip(
            id = UUID.randomUUID().toString(),
            trackType = trackType,
            title = title,
            startMs = lastEnd,
            durationMs = durationMs
        )
        pushTimelineState(current + newClip)
    }

    fun splitClipAtTime(clipId: String, splitTimeMs: Long) {
        val current = _timelineClips.value
        val clip = current.find { it.id == clipId } ?: return
        if (splitTimeMs <= clip.startMs || splitTimeMs >= clip.startMs + clip.durationMs) return

        val duration1 = splitTimeMs - clip.startMs
        val duration2 = (clip.startMs + clip.durationMs) - splitTimeMs

        val clip1 = clip.copy(durationMs = duration1)
        val clip2 = clip.copy(
            id = UUID.randomUUID().toString(),
            title = "${clip.title} (Part 2)",
            startMs = splitTimeMs,
            durationMs = duration2
        )

        pushTimelineState(current.filterNot { it.id == clipId } + listOf(clip1, clip2))
    }

    fun deleteClip(clipId: String) {
        pushTimelineState(_timelineClips.value.filterNot { it.id == clipId })
    }

    fun updateClipVolume(clipId: String, volume: Float) {
        pushTimelineState(_timelineClips.value.map {
            if (it.id == clipId) it.copy(volume = volume) else it
        })
    }

    fun updateClipSpeed(clipId: String, speed: Float) {
        pushTimelineState(_timelineClips.value.map {
            if (it.id == clipId) it.copy(speed = speed) else it
        })
    }

    fun toggleChromaKey(clipId: String) {
        pushTimelineState(_timelineClips.value.map {
            if (it.id == clipId) it.copy(isChromaKeyEnabled = !it.isChromaKeyEnabled) else it
        })
    }

    fun updateClipFilter(clipId: String, filterName: String) {
        val lut = com.example.editor.CinematicLutLibrary.byIdOrFilterName(filterName)
        pushTimelineState(_timelineClips.value.map {
            if (it.id == clipId) it.copy(filterName = filterName, lutId = lut.id) else it
        })
    }

    fun updateClipColorGrade(
        clipId: String,
        lutId: String,
        intensity: Float = 1.0f,
        contrastDelta: Float = 0f,
        saturationDelta: Float = 0f,
        warmthDelta: Float = 0f
    ) {
        val lut = com.example.editor.CinematicLutLibrary.byIdOrFilterName(lutId)
        val clampedIntensity = intensity.coerceIn(0f, 1f)
        val clampedContrast = contrastDelta.coerceIn(-0.5f, 0.5f)
        val clampedSat = saturationDelta.coerceIn(-0.5f, 0.5f)
        val clampedWarmth = warmthDelta.coerceIn(-0.5f, 0.5f)

        _timelineClips.value = _timelineClips.value.map {
            if (it.id == clipId) {
                it.copy(
                    filterName = lut.name,
                    lutId = lut.id,
                    lutIntensity = clampedIntensity,
                    colorContrast = clampedContrast,
                    colorSaturation = clampedSat,
                    colorWarmth = clampedWarmth
                )
            } else it
        }
    }

    fun applyColorGradeToAllVideoClips(
        lutId: String,
        intensity: Float = 1.0f,
        contrastDelta: Float = 0f,
        saturationDelta: Float = 0f,
        warmthDelta: Float = 0f
    ) {
        val lut = com.example.editor.CinematicLutLibrary.byIdOrFilterName(lutId)
        val clampedIntensity = intensity.coerceIn(0f, 1f)
        val clampedContrast = contrastDelta.coerceIn(-0.5f, 0.5f)
        val clampedSat = saturationDelta.coerceIn(-0.5f, 0.5f)
        val clampedWarmth = warmthDelta.coerceIn(-0.5f, 0.5f)

        _timelineClips.value = _timelineClips.value.map {
            if (it.trackType == TrackType.VIDEO) {
                it.copy(
                    filterName = lut.name,
                    lutId = lut.id,
                    lutIntensity = clampedIntensity,
                    colorContrast = clampedContrast,
                    colorSaturation = clampedSat,
                    colorWarmth = clampedWarmth
                )
            } else it
        }
    }

    fun resetClipColorGrade(clipId: String) {
        updateClipColorGrade(
            clipId = clipId,
            lutId = com.example.editor.CinematicLutLibrary.ID_REC709_NATURAL,
            intensity = 1.0f,
            contrastDelta = 0f,
            saturationDelta = 0f,
            warmthDelta = 0f
        )
    }

    fun updateClipTransition(
        clipId: String,
        transitionId: String,
        durationMs: Long = 800L,
        easingName: String = "EASE_IN_OUT"
    ) {
        val clampedDuration = com.example.editor.CinematicTransitionLibrary.clampDuration(durationMs)
        _timelineClips.value = _timelineClips.value.map {
            if (it.id == clipId) {
                it.copy(
                    transitionOutId = transitionId,
                    transitionOutDurationMs = clampedDuration,
                    transitionOutEasing = easingName
                )
            } else it
        }
    }

    fun applyTransitionToAllVideoClips(
        transitionId: String,
        durationMs: Long = 800L,
        easingName: String = "EASE_IN_OUT"
    ) {
        val clampedDuration = com.example.editor.CinematicTransitionLibrary.clampDuration(durationMs)
        _timelineClips.value = _timelineClips.value.map {
            if (it.trackType == TrackType.VIDEO) {
                it.copy(
                    transitionOutId = transitionId,
                    transitionOutDurationMs = clampedDuration,
                    transitionOutEasing = easingName
                )
            } else it
        }
    }

    fun clearClipTransition(clipId: String) {
        updateClipTransition(
            clipId = clipId,
            transitionId = com.example.editor.CinematicTransitionLibrary.ID_HARD_CUT,
            durationMs = 200L,
            easingName = "LINEAR"
        )
    }

    // Character swap updates
    fun updateCharacterProfile(
        role: CharacterRole,
        newName: String,
        wardrobe: String,
        voiceType: String,
        language: String
    ) {
        _characters.value = _characters.value.map { profile ->
            if (profile.role == role) {
                profile.copy(
                    customName = newName,
                    isReplaced = true,
                    wardrobe = wardrobe,
                    voiceType = voiceType,
                    language = language,
                    matchConfidence = 99
                )
            } else profile
        }
    }

    fun resetAllCharacters() {
        _characters.value = createDefaultCharacters()
    }

    // Certificate generation
    fun updateCertificate(
        title: String,
        rating: CensorRating,
        director: String = "Bikash Kumar Naik",
        producer: String = "Universal Studio Entertainment"
    ) {
        _censorCertificate.value = _censorCertificate.value.copy(
            filmTitle = title.uppercase(),
            rating = rating,
            director = director,
            producer = producer,
            certificateId = "CBFC/2026/${(1000..9999).random()}/${rating.code}"
        )
    }

    // Adya Pro 1-Click Auto Full Movie Editing Enhancement
    fun applyAdyaAutoEditEnhancements() {
        val current = _timelineClips.value
        _timelineClips.value = current.map { clip ->
            when (clip.trackType) {
                TrackType.VIDEO -> clip.copy(
                    filterName = "Hollywood Teal & Orange",
                    speed = 1.0f,
                    panZoomEffect = "Adya Smart Dynamic Pan",
                    isChromaKeyEnabled = true
                )
                TrackType.AUDIO -> clip.copy(
                    volume = 0.65f // Automatic ducking beneath speech
                )
                TrackType.VOICE -> clip.copy(
                    volume = 1.30f // Boost dialogue presence
                )
                else -> clip
            }
        }
    }

    // Trigger self-healing repair run
    fun runAutoSelfHealing() {
        val current = _selfHealingStatus.value
        _selfHealingStatus.value = current.copy(
            autoRepairStatus = "Self-Healing Cycle Executed: 0 Errors Found, Cache Purged, Timeline Synced",
            autoFixCount = current.autoFixCount + 1,
            sensorMotionStatus = "Direct Sensor Motion Re-Calibrated (0.00ms latency)"
        )
    }

    private fun createDefaultClips(): List<TimelineClip> = listOf(
        TimelineClip(
            id = "c1",
            trackType = TrackType.VIDEO,
            title = "Scene 1: Master Cinema Opening",
            startMs = 0L,
            durationMs = 6000L,
            filterName = "Hollywood Teal & Orange",
            transitionOutId = "anamorphic_flare",
            transitionOutDurationMs = 900L,
            transitionOutEasing = "CINEMATIC_EXPO",
            lutId = "hollywood_teal_orange"
        ),
        TimelineClip(
            id = "c2",
            trackType = TrackType.VIDEO,
            title = "Scene 2: High Octane Action Climax",
            startMs = 6000L,
            durationMs = 7000L,
            filterName = "Bollywood Golden Royale",
            isChromaKeyEnabled = true,
            transitionOutId = "film_burn",
            transitionOutDurationMs = 1000L,
            transitionOutEasing = "EASE_IN_OUT",
            lutId = "bollywood_golden_epic"
        ),
        TimelineClip(
            id = "c3",
            trackType = TrackType.VIDEO,
            title = "Scene 3: Emotional Climax & Twist",
            startMs = 13000L,
            durationMs = 8000L,
            filterName = "Kodak 2383 35mm Print",
            transitionOutId = "dip_to_black",
            transitionOutDurationMs = 1000L,
            transitionOutEasing = "EASE_IN_OUT",
            lutId = "kodak_2383_print"
        ),
        TimelineClip(
            id = "l1",
            trackType = TrackType.OVERLAY,
            title = "VFX: Cinematic Lens Flare & Sparks",
            startMs = 2000L,
            durationMs = 9000L
        ),
        TimelineClip(
            id = "a1",
            trackType = TrackType.AUDIO,
            title = "BGM: Hans Zimmer Style Epic Score",
            startMs = 0L,
            durationMs = 21000L,
            volume = 0.85f
        ),
        TimelineClip(
            id = "sfx1",
            trackType = TrackType.AUDIO,
            title = "SFX: 7.1 Dolby Atmos Foley & Impacts",
            startMs = 1000L,
            durationMs = 15000L,
            volume = 0.80f
        ),
        TimelineClip(
            id = "v1",
            trackType = TrackType.VOICE,
            title = "Voice Clone: Bikash Kumar Naik Dialogue",
            startMs = 4000L,
            durationMs = 8000L,
            textOrDialogue = "Main wapas aunga, har ek sach ka hisaab lene!"
        ),
        TimelineClip(
            id = "s1",
            trackType = TrackType.SUBTITLE,
            title = "English Subtitle: I will return to unveil the truth",
            startMs = 4000L,
            durationMs = 8000L
        )
    )

    private fun createDefaultCharacters(): List<CharacterProfile> {
        return CharacterRole.values().map { role ->
            val defaultActor = when (role) {
                CharacterRole.HERO -> "Bikash Kumar Naik (AI Fitted)"
                CharacterRole.HEROINE -> "Priya Sharma (AI Matched)"
                CharacterRole.VILLAIN -> "Vikram Singhania (AI Antagonist)"
                CharacterRole.HERO_FATHER -> "Raghav Naik (Father)"
                CharacterRole.HERO_MOTHER -> "Kalyani Naik (Mother)"
                CharacterRole.HEROINE_FATHER -> "Mohan Lal (Father)"
                CharacterRole.HEROINE_MOTHER -> "Suman Lal (Mother)"
                CharacterRole.HERO_BROTHER -> "Karan Naik (Brother)"
                CharacterRole.HERO_SISTER -> "Sneha Naik (Sister)"
                CharacterRole.HEROINE_BROTHER -> "Aman Roy (Brother)"
                CharacterRole.HEROINE_SISTER -> "Riya Roy (Sister)"
                CharacterRole.HERO_UNCLE -> "Balwant Chacha (Uncle)"
                CharacterRole.HEROINE_UNCLE -> "Harish Chacha (Uncle)"
                CharacterRole.BEST_FRIEND -> "Sameer (Trusted Friend)"
                CharacterRole.VILLAIN_BROTHER -> "Jaggu (Enforcer Brother)"
                CharacterRole.VILLAIN_SISTER -> "Maya (Scheming Sister)"
                CharacterRole.VILLAIN_FRIEND -> "Raka (Loyal Goon)"
                CharacterRole.VILLAIN_UNCLE -> "Shamsher (Crime Uncle)"
                CharacterRole.HERO_CHILD -> "Aarav (Hero's Son)"
                CharacterRole.VILLAIN_CHILD -> "Kabir (Villain's Son)"
            }

            CharacterProfile(
                id = UUID.randomUUID().toString(),
                role = role,
                customName = defaultActor,
                isReplaced = (role == CharacterRole.HERO), // Hero replaced with Bikash by default
                wardrobe = if (role == CharacterRole.HEROINE || role == CharacterRole.HERO_MOTHER) "Royal Silk Saree" else "Cinematic Tuxedo Suit",
                voiceType = if (role == CharacterRole.HERO) "Bikash Kumar Naik Original AI Voice" else "Dynamic Voice Clone",
                language = "Hindi + Odia + English + Multi-Lang",
                matchConfidence = 99
            )
        }
    }

    private fun createDefaultAutomatedProcesses(): List<AutomatedProcess> {
        return listOf(
            AutomatedProcess(
                id = "proc-render-4k",
                name = "4K 60FPS Multi-Pass CineRender",
                category = ProcessCategory.BACKGROUND_RENDERING,
                description = "Rendering master 3840x2160 timeline with 10-bit HDR Rec.2020 color grading and optical frame interpolation.",
                progress = 0.68f,
                status = ProcessStatus.RUNNING,
                speedMetric = "148 fps (4K HDR)",
                etaSeconds = 42,
                targetAsset = "Sequence 04: Climax Combat & VFX",
                allocatedThreads = 16
            ),
            AutomatedProcess(
                id = "proc-scene-synth",
                name = "Neural Scene Synthesis & Extrapolation",
                category = ProcessCategory.SCENE_SYNTHESIS,
                description = "Synthesizing cinematic 3D environment with dynamic ray-traced reflections and volumetric dust particles.",
                progress = 0.84f,
                status = ProcessStatus.RUNNING,
                speedMetric = "42 TFLOPS Neural",
                etaSeconds = 18,
                targetAsset = "Scene 12: Royal Palace Courtyard",
                allocatedThreads = 12
            ),
            AutomatedProcess(
                id = "proc-asset-neural",
                name = "Neural Wardrobe & Mesh Synthesis",
                category = ProcessCategory.ASSET_INGESTION,
                description = "33-point body skeletal rigging and real-time fabric texture uv-unwrapping.",
                progress = 0.94f,
                status = ProcessStatus.RUNNING,
                speedMetric = "60 fps Zero-Latency",
                etaSeconds = 6,
                targetAsset = "Lead Wardrobe: Royal Silk Saree & Tactical Armor",
                allocatedThreads = 8
            ),
            AutomatedProcess(
                id = "proc-voice-clone",
                name = "Bikash Voice Clone Multilingual Synthesis",
                category = ProcessCategory.ASSET_INGESTION,
                description = "Synthesizing Bikash Kumar Naik's authoritative vocal timbre across Hindi, Odia, English, and South Indian dialects.",
                progress = 0.52f,
                status = ProcessStatus.RUNNING,
                speedMetric = "99.4% Timbre Match",
                etaSeconds = 38,
                targetAsset = "Tracks 03-08: Multilingual Dialogue Stems",
                allocatedThreads = 8
            ),
            AutomatedProcess(
                id = "proc-av1-encode",
                name = "AV1 / H.265 Master Stream Packager",
                category = ProcessCategory.BACKGROUND_RENDERING,
                description = "Packaging 1-Click export for PaAbStream & YouTube Ultra 4K Premiere window.",
                progress = 0.36f,
                status = ProcessStatus.RUNNING,
                speedMetric = "3.2 GB/s NVMe",
                etaSeconds = 110,
                targetAsset = "PaAbStream Master Delivery Package",
                allocatedThreads = 10
            ),
            AutomatedProcess(
                id = "proc-sensor-motion",
                name = "6-DoF Direct Sensor Motion Calibration",
                category = ProcessCategory.SENSOR_SYNC,
                description = "Synchronizing hardware gyroscope & accelerometer feeds with camera shake damping and tilt horizon locking.",
                progress = 0.98f,
                status = ProcessStatus.RUNNING,
                speedMetric = "1000 Hz Polling",
                etaSeconds = 2,
                targetAsset = "Virtual Camera Gimbal Stabilizer",
                allocatedThreads = 4
            ),
            AutomatedProcess(
                id = "proc-healing-defraq",
                name = "Autonomous Code & Memory Self-Optimization",
                category = ProcessCategory.HEALING,
                description = "Defragmenting AI tensor buffers, validating zero memory leak, and updating real-time antivirus heuristics.",
                progress = 0.77f,
                status = ProcessStatus.RUNNING,
                speedMetric = "4.8 GB/s Bus",
                etaSeconds = 24,
                targetAsset = "Adya Studio Core Kernel",
                allocatedThreads = 6
            )
        )
    }

    // World Class AI Movie Studio Engine Operations

    fun applyOneClickFilmStyle(style: FilmStylePreset) {
        _activeFilmStyle.value = style

        // Update clips with the corresponding filter & soundtrack style
        val filterName = when (style) {
            FilmStylePreset.HOLLYWOOD_NOLAN_IMAX -> "Hollywood Teal & Orange"
            FilmStylePreset.BOLLYWOOD_SLB_GRANDEUR -> "Bollywood Golden"
            FilmStylePreset.SOUTH_INDIAN_MASS -> "Noir Film Classic"
            FilmStylePreset.MARVEL_CGI_EPIC -> "Cyberpunk Neon"
            FilmStylePreset.CLASSIC_YASH_ROMANCE -> "Natural HDR"
        }

        _timelineClips.value = _timelineClips.value.map { clip ->
            when (clip.trackType) {
                TrackType.VIDEO -> clip.copy(
                    filterName = filterName,
                    panZoomEffect = if (style == FilmStylePreset.SOUTH_INDIAN_MASS) "Dynamic Whip Pan" else "Anamorphic Slow Glide"
                )
                TrackType.AUDIO -> clip.copy(
                    title = "BGM Score: ${style.bgmStyle}",
                    volume = 0.85f
                )
                else -> clip
            }
        }

        _musicScore.value = _musicScore.value.copy(
            currentStyleTitle = style.bgmStyle,
            tempoBpm = when (style) {
                FilmStylePreset.HOLLYWOOD_NOLAN_IMAX -> 138
                FilmStylePreset.BOLLYWOOD_SLB_GRANDEUR -> 108
                FilmStylePreset.SOUTH_INDIAN_MASS -> 144
                FilmStylePreset.MARVEL_CGI_EPIC -> 128
                FilmStylePreset.CLASSIC_YASH_ROMANCE -> 86
            }
        )

        // Re-generate storyboard shots matching the selected style
        generateFullMovieStoryboard(scriptPrompt = "Auto-Direct ${style.title}", style = style)
    }

    fun lockCharacterPhoto(role: CharacterRole, photoSource: String, customName: String) {
        _lockedCharacters.value = _lockedCharacters.value.map { char ->
            if (char.role == role) {
                char.copy(
                    characterName = customName,
                    photoSource = photoSource,
                    isLockedAcrossFullMovie = true,
                    consistencyScore = 100,
                    lockTimestamp = "Direct 512-Vector Locked"
                )
            } else char
        }

        // Also update the main character profile
        updateCharacterProfile(
            role = role,
            newName = customName,
            wardrobe = "Royal Silk Sherwani",
            voiceType = "Bikash Kumar Naik Original AI Voice",
            language = "Hindi + Odia + Multi-Lang"
        )

        // Propagate locked character identity across all storyboard scenes
        _storyboardShots.value = _storyboardShots.value.map { shot ->
            if (role == CharacterRole.HERO) {
                shot.copy(
                    characterLocked = "$customName (100% Biometric Locked)",
                    consistencyVerification = "100% Identity Preserved"
                )
            } else shot
        }
    }

    fun toggleCharacterFullMovieLock(characterId: String) {
        _lockedCharacters.value = _lockedCharacters.value.map { char ->
            if (char.id == characterId) {
                val newLock = !char.isLockedAcrossFullMovie
                char.copy(
                    isLockedAcrossFullMovie = newLock,
                    consistencyScore = if (newLock) 100 else 82
                )
            } else char
        }
    }

    fun generateFullMovieStoryboard(scriptPrompt: String, style: FilmStylePreset) {
        val hero = _lockedCharacters.value.find { it.role == CharacterRole.HERO }?.characterName ?: "Bikash Kumar Naik"
        val villain = _lockedCharacters.value.find { it.role == CharacterRole.VILLAIN }?.characterName ?: "Vikram Singhania"

        _storyboardShots.value = listOf(
            StoryboardShot(
                id = "sb-1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Prologue: Thunderous Entry",
                shotType = "Extreme Low Angle 70mm",
                cameraMotion = "Dolly In Fast + 6-DoF Sensor Tilt Up",
                characterLocked = "$hero (Hero - 100% Locked)",
                wardrobe = "Tactical Carbon-Fiber Armor",
                background = "Hollywood Anamorphic Night City",
                dialogueScript = "\"जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!\"",
                vfxNotes = "Volumetric rain droplets, lens flare anamorphic horizontal streaks"
            ),
            StoryboardShot(
                id = "sb-2",
                sceneNumber = 1,
                shotNumber = 2,
                title = "The Confrontation Face-Off",
                shotType = "Over-The-Shoulder Two-Shot",
                cameraMotion = "Steadicam Glide with Damped Gyro Orbit",
                characterLocked = "$hero vs $villain (Both 100% Locked)",
                wardrobe = "Royal Silk Sherwani & Black Velvet Tuxedo",
                background = "Bollywood Grand Palace Courtyard",
                dialogueScript = "\"मेरी सल्तनत का फैसला कानून करेगा, तुम्हारा घमंड नहीं!\"",
                vfxNotes = "Golden candle luma, micro-expression eyebrow tension tracking"
            ),
            StoryboardShot(
                id = "sb-3",
                sceneNumber = 2,
                shotNumber = 1,
                title = "South Mass Super-Action Peak",
                shotType = "1000fps High-Speed Slow-Motion Macro",
                cameraMotion = "Rapid Whip Pan to Dutch Roll Angle",
                characterLocked = "$hero (Hero - 100% Locked)",
                wardrobe = "Traditional Angrakha Kurta with Brass Bracers",
                background = "South Indian Epic Desert Arena",
                dialogueScript = "\"अकेला आया था, पूरी दुनिया जीत कर जाऊंगा!\"",
                vfxNotes = "Dynamic sand debris, slow-motion cloth drape physics simulation"
            ),
            StoryboardShot(
                id = "sb-4",
                sceneNumber = 2,
                shotNumber = 2,
                title = "Romantic Interlude & Melodic Harmony",
                shotType = "Golden Hour Floating Two-Shot",
                cameraMotion = "Velvet Steadicam Circle Glide",
                characterLocked = "$hero & Priya Sharma (100% Locked)",
                wardrobe = "Pure Silk Banarasi Saree & Tailored Suit",
                background = "Swiss Alps Snow Mountain Sunset",
                dialogueScript = "\"सांसें चाहे रुक जाएं, लेकिन ये कहानी कभी खत्म नहीं होगी।\"",
                vfxNotes = "Soft snow bloom, subsurface scattering skin realism"
            ),
            StoryboardShot(
                id = "sb-5",
                sceneNumber = 3,
                shotNumber = 1,
                title = "The Climax: Supreme Destiny",
                shotType = "Wide Vista Aerial Drone Orbit",
                cameraMotion = "6-DoF Sensor Gyroscope Freefly Crane",
                characterLocked = "$hero (Hero - 100% Locked)",
                wardrobe = "Nanotech Cyber Exosuit (Luminescent)",
                background = "Futuristic Cyberpunk Neo-Delhi",
                dialogueScript = "\"मायावी ऑलराउंडर... द लेजेंड नेवर डाइज!\"",
                vfxNotes = "Sub-bass vibration sync, 8K ray-traced multi-plane depth"
            )
        )
    }

    fun selectBackgroundEnvironment(sceneIndex: Int, bgId: String) {
        val selectedBg = _backgroundEnvironments.value.find { it.id == bgId } ?: return
        _storyboardShots.value = _storyboardShots.value.mapIndexed { index, shot ->
            if (sceneIndex == -1 || index == sceneIndex) {
                shot.copy(
                    background = selectedBg.name,
                    vfxNotes = "${selectedBg.lightingEnvironment} - Ray-traced integration"
                )
            } else shot
        }
    }

    fun selectWardrobe(characterRole: CharacterRole, wardrobeItem: WardrobeItem) {
        _lockedCharacters.value = _lockedCharacters.value.map { char ->
            if (char.role == characterRole) {
                char.copy(
                    currentWardrobe = wardrobeItem.name
                )
            } else char
        }

        _storyboardShots.value = _storyboardShots.value.map { shot ->
            if (characterRole == CharacterRole.HERO) {
                shot.copy(wardrobe = wardrobeItem.name)
            } else shot
        }
    }

    fun updateMusicStem(stemName: String, volume: Float) {
        val current = _musicScore.value
        _musicScore.value = when (stemName.lowercase()) {
            "dialogue" -> current.copy(dialogueVolume = volume)
            "orchestra" -> current.copy(orchestraVolume = volume)
            "ethnic" -> current.copy(ethnicMelodyVolume = volume)
            "bass" -> current.copy(bassPercussionVolume = volume)
            else -> current
        }
    }

    fun toggleMusicPreview() {
        val current = _musicScore.value
        _musicScore.value = current.copy(isPlayingPreview = !current.isPlayingPreview)
    }

    fun updateVoiceClone(profileId: String, emotion: String, lang: String) {
        _voiceCloneProfiles.value = _voiceCloneProfiles.value.map { profile ->
            if (profile.id == profileId) {
                profile.copy(
                    emotionalInflection = emotion,
                    language = lang
                )
            } else profile
        }
    }

    fun toggleDeepFakeFeature(feature: String) {
        val current = _deepFakeState.value
        _deepFakeState.value = when (feature) {
            "anatomical" -> current.copy(anatomicalRetargetingActive = !current.anatomicalRetargetingActive)
            "microExpression" -> current.copy(microExpressionSync = !current.microExpressionSync)
            "neckBlending" -> current.copy(neckHairlineBlending = !current.neckHairlineBlending)
            "subsurface" -> current.copy(subsurfaceScattering = !current.subsurfaceScattering)
            else -> current
        }
    }

    // Default Datasets

    private fun createDefaultStoryboard(): List<StoryboardShot> {
        return listOf(
            StoryboardShot(
                id = "sb-1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Prologue: Thunderous Entry",
                shotType = "Extreme Low Angle 70mm",
                cameraMotion = "Dolly In Fast + 6-DoF Sensor Tilt Up",
                characterLocked = "Bikash Kumar Naik (Hero - 100% Locked)",
                wardrobe = "Tactical Carbon-Fiber Armor",
                background = "Hollywood Anamorphic Night City",
                dialogueScript = "\"जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!\"",
                vfxNotes = "Volumetric rain droplets, lens flare anamorphic horizontal streaks"
            ),
            StoryboardShot(
                id = "sb-2",
                sceneNumber = 1,
                shotNumber = 2,
                title = "The Confrontation Face-Off",
                shotType = "Over-The-Shoulder Two-Shot",
                cameraMotion = "Steadicam Glide with Damped Gyro Orbit",
                characterLocked = "Bikash Kumar Naik vs Vikram Singhania (100% Locked)",
                wardrobe = "Royal Silk Sherwani & Black Velvet Tuxedo",
                background = "Bollywood Grand Palace Courtyard",
                dialogueScript = "\"मेरी सल्तनत का फैसला कानून करेगा, तुम्हारा घमंड नहीं!\"",
                vfxNotes = "Golden candle luma, micro-expression eyebrow tension tracking"
            ),
            StoryboardShot(
                id = "sb-3",
                sceneNumber = 2,
                shotNumber = 1,
                title = "South Mass Super-Action Peak",
                shotType = "1000fps High-Speed Slow-Motion Macro",
                cameraMotion = "Rapid Whip Pan to Dutch Roll Angle",
                characterLocked = "Bikash Kumar Naik (Hero - 100% Locked)",
                wardrobe = "Traditional Angrakha Kurta with Brass Bracers",
                background = "South Indian Epic Desert Arena",
                dialogueScript = "\"अकेला आया था, पूरी दुनिया जीत कर जाऊंगा!\"",
                vfxNotes = "Dynamic sand debris, slow-motion cloth drape physics simulation"
            ),
            StoryboardShot(
                id = "sb-4",
                sceneNumber = 2,
                shotNumber = 2,
                title = "Romantic Interlude & Melodic Harmony",
                shotType = "Golden Hour Floating Two-Shot",
                cameraMotion = "Velvet Steadicam Circle Glide",
                characterLocked = "Bikash Kumar Naik & Priya Sharma (100% Locked)",
                wardrobe = "Pure Silk Banarasi Saree & Tailored Suit",
                background = "Swiss Alps Snow Mountain Sunset",
                dialogueScript = "\"सांसें चाहे रुक जाएं, लेकिन ये कहानी कभी खत्म नहीं होगी।\"",
                vfxNotes = "Soft snow bloom, subsurface scattering skin realism"
            ),
            StoryboardShot(
                id = "sb-5",
                sceneNumber = 3,
                shotNumber = 1,
                title = "The Climax: Supreme Destiny",
                shotType = "Wide Vista Aerial Drone Orbit",
                cameraMotion = "6-DoF Sensor Gyroscope Freefly Crane",
                characterLocked = "Bikash Kumar Naik (Hero - 100% Locked)",
                wardrobe = "Nanotech Cyber Exosuit (Luminescent)",
                background = "Futuristic Cyberpunk Neo-Delhi",
                dialogueScript = "\"मायावी ऑलराउंडर... द लेजेंड नेवर डाइज!\"",
                vfxNotes = "Sub-bass vibration sync, 8K ray-traced multi-plane depth"
            )
        )
    }

    private fun createDefaultLockedCharacters(): List<CharacterConsistencyLock> {
        return listOf(
            CharacterConsistencyLock(
                id = "lock-1",
                characterName = "Bikash Kumar Naik",
                role = CharacterRole.HERO,
                photoSource = "Bikash_Master_Photo_HQ.jpg",
                isLockedAcrossFullMovie = true,
                consistencyScore = 100,
                facialTopologyPoints = 512,
                anatomicalSkeletonPoints = 33,
                currentWardrobe = "Royal Silk Sherwani",
                currentExpression = "Authoritative Intensity",
                lockTimestamp = "Direct Biometric Locked"
            ),
            CharacterConsistencyLock(
                id = "lock-2",
                characterName = "Priya Sharma",
                role = CharacterRole.HEROINE,
                photoSource = "Priya_Lead_Photo_HQ.jpg",
                isLockedAcrossFullMovie = true,
                consistencyScore = 100,
                facialTopologyPoints = 512,
                anatomicalSkeletonPoints = 33,
                currentWardrobe = "Royal Banarasi Silk Saree",
                currentExpression = "Graceful Elegance",
                lockTimestamp = "Direct Biometric Locked"
            ),
            CharacterConsistencyLock(
                id = "lock-3",
                characterName = "Vikram Singhania",
                role = CharacterRole.VILLAIN,
                photoSource = "Vikram_Antagonist_Photo_HQ.jpg",
                isLockedAcrossFullMovie = true,
                consistencyScore = 99,
                facialTopologyPoints = 512,
                anatomicalSkeletonPoints = 33,
                currentWardrobe = "Italian Velvet Tuxedo",
                currentExpression = "Cold Ruthless Gaze",
                lockTimestamp = "Direct Biometric Locked"
            ),
            CharacterConsistencyLock(
                id = "lock-4",
                characterName = "Raghav Naik",
                role = CharacterRole.HERO_FATHER,
                photoSource = "Raghav_Senior_Photo.jpg",
                isLockedAcrossFullMovie = true,
                consistencyScore = 99,
                facialTopologyPoints = 512,
                anatomicalSkeletonPoints = 33,
                currentWardrobe = "Traditional Kurta Dhoti",
                currentExpression = "Noble Dignity",
                lockTimestamp = "Direct Biometric Locked"
            )
        )
    }

    private fun createDefaultBackgrounds(): List<BackgroundEnvironment> {
        return listOf(
            BackgroundEnvironment(
                id = "bg-1",
                name = "Hollywood Anamorphic Night City",
                category = "Hollywood Blockbuster",
                lightingEnvironment = "Teal & Orange Volumetric Neon Rays",
                description = "Rain-slicked asphalt, towering skyscrapers, holographic signs with dynamic specular reflections."
            ),
            BackgroundEnvironment(
                id = "bg-2",
                name = "Bollywood Grand Palace Courtyard",
                category = "Bollywood Grand Palace",
                lightingEnvironment = "10,000 Golden Candle Chandelier Radiance",
                description = "Opulent Rajasthani royal arches, marble water fountains, rose petal carpet with warm diffuse bounce."
            ),
            BackgroundEnvironment(
                id = "bg-3",
                name = "South Indian Epic Desert Arena",
                category = "South Indian Epic",
                lightingEnvironment = "High Noon Harsh Sun with Floating Dust Embers",
                description = "Colossal stone monoliths, battle-hardened war chariots, dynamic dust clouds and lens flares."
            ),
            BackgroundEnvironment(
                id = "bg-4",
                name = "Futuristic Cyberpunk Neo-Delhi",
                category = "Sci-Fi Cyber",
                lightingEnvironment = "Pulsing Cyan & Magenta Laser Grid",
                description = "Flying speeder highways, biometric surveillance drones, transparent glass sky-walks."
            ),
            BackgroundEnvironment(
                id = "bg-5",
                name = "Swiss Alps Snow Mountain Sunset",
                category = "Exotic Nature",
                lightingEnvironment = "Alpenglow Golden Peak HDR",
                description = "Powder snow peaks, pine forest mists, serene frozen lakes with crystal surface refraction."
            ),
            BackgroundEnvironment(
                id = "bg-6",
                name = "Ultra 8K Green Screen / VFX Volume",
                category = "Green Screen / VFX",
                lightingEnvironment = "Neutral Studio Multi-Point Balanced LED",
                description = "Zero-spill chroma key stage with automated real-time alpha matte extraction."
            )
        )
    }

    private fun createDefaultWardrobe(): List<WardrobeItem> {
        return listOf(
            WardrobeItem(
                id = "ward-1",
                name = "Royal Silk Sherwani (Gold Zari)",
                category = "Royal Ethnic",
                fabricSimulation = "Weighted Silk Drape & Metallic Embroidery Physics",
                description = "Hand-woven Banarasi silk with genuine gold zari thread and royal ruby brooches."
            ),
            WardrobeItem(
                id = "ward-2",
                name = "Royal Banarasi Silk Saree (Crimson)",
                category = "Royal Ethnic",
                fabricSimulation = "Fluid 60FPS Micro-Pleat Wind Simulation",
                description = "Heritage crimson drape with heavy pallu and Kundan gold jewelry sets."
            ),
            WardrobeItem(
                id = "ward-3",
                name = "Tactical Carbon-Fiber Armor",
                category = "Tactical Combat",
                fabricSimulation = "Rigid Segmented Ballistic Kevlar with Matt Finish",
                description = "Military-grade tactical vest, tactical gauntlets, and utility harness."
            ),
            WardrobeItem(
                id = "ward-4",
                name = "Italian Midnight Velvet Tuxedo",
                category = "Hollywood Formal",
                fabricSimulation = "Structured Wool-Velvet with Satin Peak Lapels",
                description = "Savile Row tailored bespoke tuxedo with silk bowtie and mother-of-pearl cufflinks."
            ),
            WardrobeItem(
                id = "ward-5",
                name = "Nanotech Cyber Exosuit (Luminescent)",
                category = "Sci-Fi Cyberpunk",
                fabricSimulation = "Self-Healing Nanopolymer Mesh with Cyan Energy Channels",
                description = "Adaptive exoskeleton with kinetic energy absorption and HUD collar."
            ),
            WardrobeItem(
                id = "ward-6",
                name = "Traditional Angrakha Kurta & Dhoti",
                category = "Traditional Indian",
                fabricSimulation = "Airy Linen-Cotton Aerodynamic Billow",
                description = "Flared warrior angrakha with leather belt and antique brass bracers."
            )
        )
    }

    private fun createDefaultVoiceClones(): List<VoiceCloneProfile> {
        return listOf(
            VoiceCloneProfile(
                id = "vc-1",
                speakerName = "Bikash Kumar Naik Original AI Voice",
                language = "Hindi, Odia, English, Bengali",
                emotionalInflection = "Authoritative Epic Hero",
                lipSyncFidelity = "99.9% Phoneme-Viseme Sync",
                sampleDialogue = "\"जब तक इंसाफ नहीं मिलता, ये जंग खत्म नहीं होगी!\""
            ),
            VoiceCloneProfile(
                id = "vc-2",
                speakerName = "Deep Hollywood Trailer Narrator",
                language = "English (US Cinema)",
                emotionalInflection = "Grave Cinematic Resonance",
                lipSyncFidelity = "99.8% Phoneme-Viseme Sync",
                sampleDialogue = "\"In a world where destiny is written in stone, one man rises...\""
            ),
            VoiceCloneProfile(
                id = "vc-3",
                speakerName = "South Indian High-Pitch Mass Hero",
                language = "Telugu, Tamil, Kannada, Hindi",
                emotionalInflection = "Fierce Roaring Intensity",
                lipSyncFidelity = "99.8% Phoneme-Viseme Sync",
                sampleDialogue = "\"तूफान को रास्ता नहीं दिया जाता, तूफान खुद रास्ता बनाता है!\""
            ),
            VoiceCloneProfile(
                id = "vc-4",
                speakerName = "Bollywood Melodic Leading Voice",
                language = "Hindi & Urdu Nuance",
                emotionalInflection = "Soulful & Emotional",
                lipSyncFidelity = "99.7% Phoneme-Viseme Sync",
                sampleDialogue = "\"मोहब्बत वो नहीं जो अल्फाज बयां करें, वो है जो आंखों में नजर आए।\""
            )
        )
    }

    fun applyLightingStyle(styleId: String) {
        val style = _availableLightingStyles.value.find { it.id == styleId } ?: return
        applyLightingStyle(style)
    }

    fun applyLightingStyle(style: LightingStyle) {
        _activeLightingStyle.value = style

        val blur = _motionBlurState.value
        val blurText = if (blur.isEnabled) {
            "Motion Blur: ${blur.presetName} (${(blur.intensity * 100).toInt()}%, ${blur.shutterAngleDegrees}° Shutter)"
        } else {
            "Motion Blur: Disabled"
        }

        // Update automated process for Scene Synthesis with live photon bounce & kelvin metrics
        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == "proc-scene-synth") {
                proc.copy(
                    description = "Synthesizing AI Scene with ${style.name} (${style.category}). $blurText. Kelvin: ${style.colorTemperatureKelvin}K, Volumetric: ${(style.volumetricDensity * 100).toInt()}%, Rim Light: ${(style.rimLightIntensity * 100).toInt()}%. Ray-traced photons active.",
                    speedMetric = if (blur.isEnabled) "${blur.shutterAngleDegrees}° Blur • ${style.rayTracedBounces} Bounces (${style.colorTemperatureKelvin}K)" else "${style.rayTracedBounces} Bounces (${style.colorTemperatureKelvin}K)",
                    targetAsset = "AI Scene Synthesis: ${style.name} Lighting Phase",
                    status = ProcessStatus.RUNNING,
                    progress = 0.92f
                )
            } else proc
        }

        // Update storyboard shots with lighting vfx notes
        _storyboardShots.value = _storyboardShots.value.map { shot ->
            shot.copy(
                vfxNotes = "${style.name} (${style.colorTemperatureKelvin}K, ${style.cinematicDescription}) + 6-DoF sensor stabilization | $blurText"
            )
        }

        // Update timeline clips grading/filter
        _timelineClips.value = _timelineClips.value.map { clip ->
            clip.copy(filterName = style.name)
        }
    }

    fun updateLightingVolumetric(density: Float) {
        val current = _activeLightingStyle.value
        val updated = current.copy(volumetricDensity = density.coerceIn(0f, 1f))
        _activeLightingStyle.value = updated
        _availableLightingStyles.value = _availableLightingStyles.value.map {
            if (it.id == updated.id) updated else it
        }
        applyLightingStyle(updated)
    }

    fun updateLightingKelvin(kelvin: Int) {
        val current = _activeLightingStyle.value
        val updated = current.copy(colorTemperatureKelvin = kelvin.coerceIn(1800, 12000))
        _activeLightingStyle.value = updated
        _availableLightingStyles.value = _availableLightingStyles.value.map {
            if (it.id == updated.id) updated else it
        }
        applyLightingStyle(updated)
    }

    fun toggleCinematicMotionBlur() {
        val current = _motionBlurState.value
        val newEnabled = !current.isEnabled
        _motionBlurState.value = current.copy(isEnabled = newEnabled)
        updateSceneSynthesisPipelineWithMotionBlur()
    }

    fun updateMotionBlurIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.0f, 1.0f)
        val current = _motionBlurState.value
        val preset = when {
            clamped <= 0.25f -> "90° Action Crisp"
            clamped <= 0.55f -> "180° Cinema Standard"
            clamped <= 0.80f -> "270° Fluid Dream"
            else -> "360° Maximum Streak"
        }
        val angle = when {
            clamped <= 0.25f -> 90
            clamped <= 0.55f -> 180
            clamped <= 0.80f -> 270
            else -> 360
        }
        _motionBlurState.value = current.copy(
            intensity = clamped,
            presetName = preset,
            shutterAngleDegrees = angle,
            isEnabled = true
        )
        updateSceneSynthesisPipelineWithMotionBlur()
    }

    fun setMotionBlurShutterAngle(degrees: Int) {
        val current = _motionBlurState.value
        val (intensity, preset) = when (degrees) {
            90 -> 0.25f to "90° Action Crisp"
            180 -> 0.50f to "180° Cinema Standard"
            270 -> 0.75f to "270° Fluid Dream"
            360 -> 1.00f to "360° Maximum Streak"
            else -> (degrees / 360f).coerceIn(0f, 1f) to "${degrees}° Custom Shutter"
        }
        _motionBlurState.value = current.copy(
            shutterAngleDegrees = degrees,
            intensity = intensity,
            presetName = preset,
            isEnabled = true
        )
        updateSceneSynthesisPipelineWithMotionBlur()
    }

    private fun updateSceneSynthesisPipelineWithMotionBlur() {
        val blur = _motionBlurState.value
        val style = _activeLightingStyle.value
        val blurText = if (blur.isEnabled) {
            "Motion Blur: ${blur.presetName} (${(blur.intensity * 100).toInt()}%, ${blur.shutterAngleDegrees}° Shutter)"
        } else {
            "Motion Blur: Disabled (Zero Shutter Drag)"
        }

        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == "proc-scene-synth") {
                proc.copy(
                    description = "Synthesizing AI Scene with ${style.name} (${style.category}). $blurText. Kelvin: ${style.colorTemperatureKelvin}K, Volumetric: ${(style.volumetricDensity * 100).toInt()}%. Optical flow subsamples: ${if (blur.isEnabled) blur.opticalFlowSubsamples else 0}.",
                    speedMetric = if (blur.isEnabled) "${blur.shutterAngleDegrees}° Blur • ${style.rayTracedBounces} Bounces" else "Sharp • ${style.rayTracedBounces} Bounces"
                )
            } else proc
        }

        _storyboardShots.value = _storyboardShots.value.map { shot ->
            val cleanVfx = shot.vfxNotes.substringBefore(" | Motion Blur")
            shot.copy(
                vfxNotes = "$cleanVfx | $blurText"
            )
        }
    }

    fun updateBgmVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(
            bgmChannel = current.bgmChannel.copy(volume = clamped)
        )
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun updateDialogueVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(
            dialogueChannel = current.dialogueChannel.copy(volume = clamped)
        )
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun updateSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(
            sfxChannel = current.sfxChannel.copy(volume = clamped)
        )
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun updateMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(masterVolume = clamped)
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun toggleChannelMute(channel: AudioChannelType) {
        val current = _audioMixingState.value
        _audioMixingState.value = when (channel) {
            AudioChannelType.BGM -> current.copy(
                bgmChannel = current.bgmChannel.copy(isMuted = !current.bgmChannel.isMuted)
            )
            AudioChannelType.DIALOGUE -> current.copy(
                dialogueChannel = current.dialogueChannel.copy(isMuted = !current.dialogueChannel.isMuted)
            )
            AudioChannelType.SFX -> current.copy(
                sfxChannel = current.sfxChannel.copy(isMuted = !current.sfxChannel.isMuted)
            )
            AudioChannelType.MASTER -> current.copy(
                isMasterMuted = !current.isMasterMuted
            )
        }
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun toggleAutoDucking() {
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(isAutoDuckingEnabled = !current.isAutoDuckingEnabled)
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun toggleDolbyAtmos() {
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(isDolbyAtmosSurround = !current.isDolbyAtmosSurround)
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun toggleVocalClarity() {
        val current = _audioMixingState.value
        _audioMixingState.value = current.copy(isVocalClarityBoost = !current.isVocalClarityBoost)
        syncAudioMixerWithTimelineAndProcesses()
    }

    fun applyAudioSoundscapePreset(presetName: String) {
        val current = _audioMixingState.value
        _audioMixingState.value = when (presetName) {
            "Cinematic Blockbuster 7.1" -> current.copy(
                activeSoundscapePreset = presetName,
                bgmChannel = current.bgmChannel.copy(volume = 0.75f, isMuted = false),
                dialogueChannel = current.dialogueChannel.copy(volume = 0.95f, isMuted = false),
                sfxChannel = current.sfxChannel.copy(volume = 0.85f, isMuted = false),
                isAutoDuckingEnabled = true,
                isDolbyAtmosSurround = true,
                isVocalClarityBoost = true
            )
            "Intimate Dialogue Focus" -> current.copy(
                activeSoundscapePreset = presetName,
                bgmChannel = current.bgmChannel.copy(volume = 0.40f, isMuted = false),
                dialogueChannel = current.dialogueChannel.copy(volume = 1.00f, isMuted = false),
                sfxChannel = current.sfxChannel.copy(volume = 0.50f, isMuted = false),
                isAutoDuckingEnabled = true,
                isDolbyAtmosSurround = false,
                isVocalClarityBoost = true
            )
            "High-Energy Action SFX" -> current.copy(
                activeSoundscapePreset = presetName,
                bgmChannel = current.bgmChannel.copy(volume = 0.85f, isMuted = false),
                dialogueChannel = current.dialogueChannel.copy(volume = 0.85f, isMuted = false),
                sfxChannel = current.sfxChannel.copy(volume = 1.00f, isMuted = false),
                isAutoDuckingEnabled = true,
                isDolbyAtmosSurround = true,
                isVocalClarityBoost = false
            )
            "Lyrical Bollywood Melody" -> current.copy(
                activeSoundscapePreset = presetName,
                bgmChannel = current.bgmChannel.copy(volume = 0.90f, isMuted = false),
                dialogueChannel = current.dialogueChannel.copy(volume = 0.90f, isMuted = false),
                sfxChannel = current.sfxChannel.copy(volume = 0.45f, isMuted = false),
                isAutoDuckingEnabled = true,
                isDolbyAtmosSurround = true,
                isVocalClarityBoost = true
            )
            else -> current.copy(activeSoundscapePreset = presetName)
        }
        syncAudioMixerWithTimelineAndProcesses()
    }

    private fun syncAudioMixerWithTimelineAndProcesses() {
        val mix = _audioMixingState.value
        val bgmVol = if (mix.isMasterMuted || mix.bgmChannel.isMuted) 0.0f else mix.bgmChannel.volume * mix.masterVolume
        val dlgVol = if (mix.isMasterMuted || mix.dialogueChannel.isMuted) 0.0f else mix.dialogueChannel.volume * mix.masterVolume
        val sfxVol = if (mix.isMasterMuted || mix.sfxChannel.isMuted) 0.0f else mix.sfxChannel.volume * mix.masterVolume

        // Synchronize timeline clips
        _timelineClips.value = _timelineClips.value.map { clip ->
            when (clip.trackType) {
                TrackType.AUDIO -> {
                    if (clip.title.contains("SFX", ignoreCase = true)) clip.copy(volume = sfxVol)
                    else clip.copy(volume = bgmVol)
                }
                TrackType.VOICE -> clip.copy(volume = dlgVol)
                else -> clip
            }
        }

        // Synchronize MusicScoreState
        val score = _musicScore.value
        _musicScore.value = score.copy(
            dialogueVolume = dlgVol,
            orchestraVolume = bgmVol,
            bassPercussionVolume = sfxVol
        )

        // Update scene synthesis process with live audio mixing telemetry
        val audioMixSummary = "Audio Mix: BGM ${(bgmVol * 100).toInt()}% | Dialogue ${(dlgVol * 100).toInt()}% | SFX ${(sfxVol * 100).toInt()}%${if (mix.isAutoDuckingEnabled) " [Ducking Active]" else ""}${if (mix.isDolbyAtmosSurround) " [Atmos 7.1]" else ""}"
        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == "proc-scene-synth") {
                val baseDesc = proc.description.substringBefore(" • Audio Mix: ")
                proc.copy(
                    description = "$baseDesc • $audioMixSummary"
                )
            } else proc
        }
    }

    fun updateProjectMetadata(
        title: String,
        director: String,
        productionDate: String,
        productionCompany: String = _projectMetadata.value.productionCompany,
        synopsis: String = _projectMetadata.value.synopsis,
        libraryCategory: String = _projectMetadata.value.libraryCategory
    ) {
        val current = _projectMetadata.value
        val updated = current.copy(
            projectTitle = title.ifBlank { current.projectTitle },
            directorCredit = director.ifBlank { current.directorCredit },
            productionDate = productionDate.ifBlank { current.productionDate },
            productionCompany = productionCompany.ifBlank { current.productionCompany },
            synopsis = synopsis.ifBlank { current.synopsis },
            libraryCategory = libraryCategory.ifBlank { current.libraryCategory },
            lastModifiedTimestamp = "Updated Just Now"
        )
        _projectMetadata.value = updated

        // Synchronize with censor certificate
        _censorCertificate.value = _censorCertificate.value.copy(
            filmTitle = updated.projectTitle,
            director = updated.directorCredit,
            producer = updated.productionCompany,
            issueDate = updated.productionDate
        )

        // Synchronize with master packaging pipeline process
        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == "proc-av1-encode") {
                proc.copy(
                    targetAsset = "${updated.projectTitle} - Delivery Package (Dir: ${updated.directorCredit})"
                )
            } else proc
        }
    }

    fun addGenreTag(tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isBlank()) return
        val current = _projectMetadata.value
        if (!current.genreTags.any { it.equals(cleanTag, ignoreCase = true) }) {
            _projectMetadata.value = current.copy(
                genreTags = current.genreTags + cleanTag,
                lastModifiedTimestamp = "Updated Just Now"
            )
        }
    }

    fun removeGenreTag(tag: String) {
        val current = _projectMetadata.value
        _projectMetadata.value = current.copy(
            genreTags = current.genreTags.filterNot { it.equals(tag, ignoreCase = true) },
            lastModifiedTimestamp = "Updated Just Now"
        )
    }

    // Cinematic Export Templates / Preset Manager
    fun applyExportTemplate(templateId: String) {
        val template = _exportTemplates.value.find { it.id == templateId } ?: return
        _activeExportTemplateId.value = template.id

        // 1. Apply Lighting Style & parameters
        val matchedStyle = _availableLightingStyles.value.find { it.id == template.lightingStyleId }
            ?: _availableLightingStyles.value.first()
        val styledLighting = matchedStyle.copy(
            colorTemperatureKelvin = template.lightingKelvin,
            volumetricDensity = template.lightingVolumetric
        )
        _activeLightingStyle.value = styledLighting
        _availableLightingStyles.value = _availableLightingStyles.value.map {
            if (it.id == styledLighting.id) styledLighting else it
        }

        // 2. Apply Motion Blur
        val blurPreset = when {
            template.motionBlurIntensity <= 0.25f -> "90° Action Crisp"
            template.motionBlurIntensity <= 0.55f -> "180° Cinema Standard"
            template.motionBlurIntensity <= 0.80f -> "270° Fluid Dream"
            else -> "360° Maximum Streak"
        }
        _motionBlurState.value = CinematicMotionBlurState(
            isEnabled = template.motionBlurEnabled,
            intensity = template.motionBlurIntensity,
            shutterAngleDegrees = template.motionBlurShutterAngle,
            opticalFlowSubsamples = 16,
            presetName = blurPreset,
            description = "Template preset active: ${template.name}"
        )
        updateSceneSynthesisPipelineWithMotionBlur()

        // 3. Apply Audio Mixing
        val currentAudio = _audioMixingState.value
        _audioMixingState.value = currentAudio.copy(
            bgmChannel = currentAudio.bgmChannel.copy(volume = template.audioBgmVolume, isMuted = false),
            dialogueChannel = currentAudio.dialogueChannel.copy(volume = template.audioDialogueVolume, isMuted = false),
            sfxChannel = currentAudio.sfxChannel.copy(volume = template.audioSfxVolume, isMuted = false),
            masterVolume = template.audioMasterVolume,
            isMasterMuted = false,
            isAutoDuckingEnabled = template.audioAutoDucking,
            isDolbyAtmosSurround = template.audioDolbyAtmos,
            isVocalClarityBoost = template.audioVocalClarity,
            activeSoundscapePreset = template.audioSoundscapePreset
        )
        syncAudioMixerWithTimelineAndProcesses()

        // 4. Update automated process telemetry & target asset
        _automatedProcesses.value = _automatedProcesses.value.map { proc ->
            if (proc.id == "proc-scene-synth") {
                proc.copy(
                    targetAsset = "AI Scene Synthesis: [Template: ${template.name}]",
                    speedMetric = "${template.motionBlurShutterAngle}° Shutter • ${template.lightingKelvin}K"
                )
            } else if (proc.id == "proc-av1-encode") {
                proc.copy(
                    description = "Automated AV1 10-Bit HDR Encoding pipeline with [${template.name}] audio/visual profile."
                )
            } else proc
        }
    }

    fun saveCurrentAsExportTemplate(
        name: String,
        description: String,
        category: String = "Custom Master"
    ): CinematicExportTemplate {
        val currentLighting = _activeLightingStyle.value
        val currentBlur = _motionBlurState.value
        val currentAudio = _audioMixingState.value

        val newTemplate = CinematicExportTemplate(
            id = "tpl-custom-${System.currentTimeMillis()}",
            name = name.ifBlank { "Custom Cinematic Template" },
            description = description.ifBlank { "User-defined lighting, motion blur and audio master preset." },
            category = category.ifBlank { "Creator Custom" },
            lightingStyleId = currentLighting.id,
            lightingKelvin = currentLighting.colorTemperatureKelvin,
            lightingVolumetric = currentLighting.volumetricDensity,
            motionBlurEnabled = currentBlur.isEnabled,
            motionBlurIntensity = currentBlur.intensity,
            motionBlurShutterAngle = currentBlur.shutterAngleDegrees,
            audioBgmVolume = currentAudio.bgmChannel.volume,
            audioDialogueVolume = currentAudio.dialogueChannel.volume,
            audioSfxVolume = currentAudio.sfxChannel.volume,
            audioMasterVolume = currentAudio.masterVolume,
            audioAutoDucking = currentAudio.isAutoDuckingEnabled,
            audioDolbyAtmos = currentAudio.isDolbyAtmosSurround,
            audioVocalClarity = currentAudio.isVocalClarityBoost,
            audioSoundscapePreset = currentAudio.activeSoundscapePreset,
            isBuiltIn = false,
            creationTimestamp = "Created Just Now"
        )

        _exportTemplates.value = _exportTemplates.value + newTemplate
        _activeExportTemplateId.value = newTemplate.id
        return newTemplate
    }

    fun deleteExportTemplate(templateId: String) {
        val target = _exportTemplates.value.find { it.id == templateId }
        if (target?.isBuiltIn == true) return // Protect built-in presets
        _exportTemplates.value = _exportTemplates.value.filterNot { it.id == templateId }
        if (_activeExportTemplateId.value == templateId) {
            _activeExportTemplateId.value = _exportTemplates.value.firstOrNull()?.id
        }
    }

    // AI Video Engine Company Partnership & 10% Revenue Share Agreement Hub
    fun updateAiPartnerRevenueShare(partnerId: String, sharePercent: Float) {
        val clamped = sharePercent.coerceIn(5.0f, 50.0f)
        _aiPartnerAgreements.value = _aiPartnerAgreements.value.map { agreement ->
            if (agreement.id == partnerId) {
                agreement.copy(
                    revenueSharePercent = clamped,
                    contractClause = "Exclusive ${String.format(java.util.Locale.US, "%.1f", clamped)}% Box-Office & Streaming Revenue Share in exchange for 100% Free Uncapped 8K Video Synthesis Engine API Access."
                )
            } else agreement
        }
    }

    fun signAiPartnerAgreement(partnerId: String) {
        _aiPartnerAgreements.value = _aiPartnerAgreements.value.map { agreement ->
            if (agreement.id == partnerId) {
                agreement.copy(
                    contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
                    freeAccessGranted = true,
                    activeContractDate = "2026-11-03",
                    computeQuota = "Uncapped Real-Time Priority GPU Cluster (Zero Cost)"
                )
            } else agreement
        }
    }

    fun requestFreeAccessKey(partnerId: String) {
        val randomSuffix = UUID.randomUUID().toString().take(6).uppercase()
        _aiPartnerAgreements.value = _aiPartnerAgreements.value.map { agreement ->
            if (agreement.id == partnerId) {
                val tokenPrefix = agreement.companyName.replace(" ", "").take(6).uppercase()
                agreement.copy(
                    freeAccessToken = "${tokenPrefix}-FREE-10PCT-${randomSuffix}",
                    freeAccessGranted = true,
                    contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED
                )
            } else agreement
        }
    }

    fun addCustomAiPartner(
        companyName: String,
        engineModel: String,
        revenueShare: Float = 10.0f
    ): AiVideoPartnerAgreement {
        val id = "partner-${UUID.randomUUID().toString().take(6)}"
        val token = "${companyName.take(6).uppercase()}-FREE-10PCT-${UUID.randomUUID().toString().take(6).uppercase()}"
        val agreement = AiVideoPartnerAgreement(
            id = id,
            companyName = companyName.ifBlank { "Custom AI Studio Partner" },
            modelEngine = engineModel.ifBlank { "Generative Cinema Diffusion 4K" },
            revenueSharePercent = revenueShare.coerceIn(5f, 50f),
            freeAccessGranted = true,
            freeAccessToken = token,
            computeQuota = "Uncapped Enterprise Dedicated GPU Nodes",
            contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
            contractClause = "Exclusive ${String.format(java.util.Locale.US, "%.1f", revenueShare)}% Commercial Royalty in exchange for Free Full Enterprise Engine Access.",
            dedicatedGpuCluster = "64x NVIDIA H100 SXM5",
            freeFramesRendered = 0,
            costSavedUsd = "$0.00 (Zero Token Fees Active)",
            activeContractDate = "2026-11-03"
        )
        _aiPartnerAgreements.value = _aiPartnerAgreements.value + agreement
        return agreement
    }

    // Supreme Cinema 20 Engine Navigation & Control
    fun selectEngine(engineNumber: Int) {
        _selectedEngineNumber.value = engineNumber.coerceIn(1, 20)
    }

    fun createMovieProject(
        title: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        visualStyle: String,
        videoQuality: String,
        synopsis: String
    ): MovieProject {
        val newProj = MovieProject(
            id = "proj-${UUID.randomUUID().toString().take(6)}",
            title = title.ifBlank { "Untitled AI Cinema Master" },
            genre = genre.ifBlank { "Science Fiction" },
            language = language.ifBlank { "Hindi" },
            durationMinutes = durationMinutes.coerceAtLeast(1),
            visualStyle = visualStyle.ifBlank { "Hollywood Nolan IMAX 70mm" },
            videoQuality = videoQuality.ifBlank { "4K UHD Master" },
            status = "Pre-Production (Phase 1 Initialized)",
            scenesCount = 12,
            completionPercent = 10,
            lastEdited = "Just Created",
            synopsis = synopsis.ifBlank { "A new AI cinematic production directed in Bikash AI Studio." }
        )
        _movieProjects.value = listOf(newProj) + _movieProjects.value
        updateProjectMetadata(
            title = newProj.title,
            director = newProj.director,
            productionDate = "2026-11-08",
            synopsis = newProj.synopsis
        )
        return newProj
    }

    fun updateOneClickParams(
        title: String,
        genre: String,
        language: String,
        duration: Int,
        idea: String,
        style: String,
        quality: String
    ) {
        val current = _oneClickPipeline.value
        _oneClickPipeline.value = current.copy(
            movieTitle = title,
            genre = genre,
            language = language,
            durationMinutes = duration,
            storyIdea = idea,
            visualStyle = style,
            videoQuality = quality
        )
    }

    fun startOneClickProduction() {
        val current = _oneClickPipeline.value
        _oneClickPipeline.value = current.copy(
            isRunning = true,
            currentStepIndex = 1,
            stepsCompleted = listOf(1),
            currentStatusMessage = "Step 1/16: Generating complete narrative story & premise..."
        )
    }

    fun advanceOneClickStep() {
        val current = _oneClickPipeline.value
        if (current.currentStepIndex < 16) {
            val nextStep = current.currentStepIndex + 1
            val stepNames = listOf(
                "Generate complete story",
                "Generate screenplay",
                "Generate character profiles",
                "Generate character reference images",
                "Create character consistency profiles",
                "Generate world and location references",
                "Generate scene-by-scene storyboard",
                "Generate cinematic shot lists",
                "Generate AI images",
                "Generate AI video clips",
                "Generate dialogue and voice",
                "Generate lip synchronization",
                "Generate background music",
                "Generate sound effects",
                "Assemble scenes",
                "Generate final movie"
            )
            val isFinal = nextStep == 16
            val msg = if (isFinal) {
                "Movie Production Complete: 16/16 Steps Approved & Master 4K Cinema Ready!"
            } else {
                "Step $nextStep/16: ${stepNames.getOrElse(nextStep - 1) { "Processing step" }}..."
            }
            _oneClickPipeline.value = current.copy(
                currentStepIndex = nextStep,
                stepsCompleted = (current.stepsCompleted + nextStep).distinct(),
                currentStatusMessage = msg,
                isRunning = !isFinal
            )
        } else {
            _oneClickPipeline.value = current.copy(
                isRunning = false,
                currentStatusMessage = "Movie Production Complete: 16/16 Steps Approved & Master 4K Cinema Ready!"
            )
        }
    }

    fun resetOneClickPipeline() {
        _oneClickPipeline.value = OneClickProductionPipeline()
    }



    private fun createDefaultLightingStyles(): List<LightingStyle> {
        return listOf(
            LightingStyle(
                id = "noir",
                name = "Film Noir Chiaroscuro",
                category = "Hollywood Classic",
                colorTemperatureKelvin = 5600,
                volumetricDensity = 0.65f,
                rimLightIntensity = 0.90f,
                shadowHardness = 0.95f,
                rayTracedBounces = 24,
                cinematicDescription = "Venetian blind shadows, silver gelatin separation, deep silhouette cutaways",
                accentColorHex = 0xFFE0E0E0L,
                keyLightAngleDegrees = 65,
                fillRatio = "8:1",
                promptTag = "film noir, high contrast chiaroscuro, venetian blinds, dramatic silhouette rim light"
            ),
            LightingStyle(
                id = "golden_hour",
                name = "Golden Hour Warm Radiance",
                category = "Natural Magic Hour",
                colorTemperatureKelvin = 2800,
                volumetricDensity = 0.78f,
                rimLightIntensity = 0.85f,
                shadowHardness = 0.35f,
                rayTracedBounces = 32,
                cinematicDescription = "Low-angle amber sun flare, soft atmospheric dust glow, warm skin backlighting",
                accentColorHex = 0xFFFFB300L,
                keyLightAngleDegrees = 15,
                fillRatio = "2:1",
                promptTag = "golden hour, warm amber sun flare, soft atmospheric haze, radiant sunset halo"
            ),
            LightingStyle(
                id = "scifi_neon",
                name = "Sci-Fi Cyber Neon",
                category = "Cyberpunk VFX",
                colorTemperatureKelvin = 8500,
                volumetricDensity = 0.88f,
                rimLightIntensity = 0.95f,
                shadowHardness = 0.60f,
                rayTracedBounces = 32,
                cinematicDescription = "Dual-tone electric cyan & magenta laser rims, wet reflective asphalt bounce, neon bloom",
                accentColorHex = 0xFF00E5FFL,
                keyLightAngleDegrees = 75,
                fillRatio = "3:1",
                promptTag = "sci-fi neon, cyberpunk cyan and magenta rim lights, holographic volumetric rays"
            ),
            LightingStyle(
                id = "volumetric_moonlight",
                name = "Volumetric Moonlight Fog",
                category = "Atmospheric Midnight",
                colorTemperatureKelvin = 4200,
                volumetricDensity = 0.85f,
                rimLightIntensity = 0.75f,
                shadowHardness = 0.45f,
                rayTracedBounces = 20,
                cinematicDescription = "Cool lunar beam diffusion through creeping fog, silver rim highlights, deep misty sky fill",
                accentColorHex = 0xFF80D8FFL,
                keyLightAngleDegrees = 50,
                fillRatio = "5:1",
                promptTag = "volumetric moonlight, misty nocturnal fog, cool blue silver rim, ethereal night glow"
            ),
            LightingStyle(
                id = "high_key_studio",
                name = "High-Key Balanced Studio",
                category = "Commercial 8K",
                colorTemperatureKelvin = 5200,
                volumetricDensity = 0.15f,
                rimLightIntensity = 0.50f,
                shadowHardness = 0.15f,
                rayTracedBounces = 16,
                cinematicDescription = "Evenly diffused wrap-around beauty illumination, zero harsh shadows, 8K skin pore clarity",
                accentColorHex = 0xFFFFF9C4L,
                keyLightAngleDegrees = 45,
                fillRatio = "1:1",
                promptTag = "high-key studio lighting, soft diffused beauty dish, crystal clear even fill"
            ),
            LightingStyle(
                id = "ember_firelight",
                name = "Ember Firelight & Torch",
                category = "Epic Action & History",
                colorTemperatureKelvin = 2100,
                volumetricDensity = 0.72f,
                rimLightIntensity = 0.82f,
                shadowHardness = 0.70f,
                rayTracedBounces = 24,
                cinematicDescription = "Flickering campfire torch flame, glowing copper sparks, specular metal and armor reflections",
                accentColorHex = 0xFFFF6D00L,
                keyLightAngleDegrees = 30,
                fillRatio = "6:1",
                promptTag = "flickering firelight, glowing ember sparks, dynamic torch illumination, warm copper shadows"
            )
        )
    }
}


