package com.example.audio24

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CharacterDialogueMappingEntity
import com.example.data.local.CharacterMusicalMotifEntity
import com.example.data.local.CharacterVoiceProfileEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.LipSyncSessionEntity
import com.example.data.local.Phase24AudioJobEntity
import com.example.data.local.Phase24AudioTimelineClipEntity
import com.example.data.local.SceneMusicPlanEntity
import com.example.data.local.SoundDesignCueEntity
import com.example.data.local.VideoAssetVaultEntity
import com.example.data.local.VoiceProfileVersionEntity
import com.example.video23.SecureBackendConfiguration
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase24UiState(
    val projectId: String = "proj-mayaavi-01",
    val selectedTabIndex: Int = 0, // 0=Voice, 1=Music, 2=SoundFX, 3=LipSync, 4=Timeline, 5=Workflow&API
    val selectedSceneNumber: Int = 1,

    // Voice Studio drafts
    val selectedLanguage: AudioLanguage = AudioLanguage.HINDI,
    val selectedArchetype: VoiceCharacterArchetype = VoiceCharacterArchetype.HERO,
    val selectedEmotion: VoiceEmotion = VoiceEmotion.POWERFUL,
    val characterNameDraft: String = "",
    val pitchDraft: Float = 0.95f,
    val speedDraft: Float = 1.0f,
    val timbreDraft: String = "",
    val selectedVoiceProviderId: String = GoogleFirebaseAiAudioAdapter.PROVIDER_ID,
    val selectedProfileId: String? = null,
    val dialogueTextDraft: String = "",
    val dialogueDeliveryDraft: String = "",

    // Music Composer drafts
    val selectedMusicCategory: CinematicMusicCategory = CinematicMusicCategory.ACTION,
    val musicTitleDraft: String = "",
    val musicDurationSecDraft: Int = 30,
    val musicIntensityDraft: Float = 0.72f,
    val musicTempoBpmDraft: Int = 132,
    val musicPromptDraft: String = "",
    val motifCharacterNameDraft: String = "",
    val motifThemeTitleDraft: String = "",
    val motifInstrumentDraft: String = "",
    val motifKeySignatureDraft: String = "D Minor",
    val motifScenesCsvDraft: String = "1, 3, 5",

    // Sound Design drafts
    val selectedSfxCategory: SoundEffectCategory = SoundEffectCategory.RAIN,
    val sfxTitleDraft: String = "",
    val sfxIsAmbienceDraft: Boolean = true,
    val sfxStartMsDraft: Long = 0L,
    val sfxVolumeDraft: Float = 0.8f,
    val sfxLicenseDraft: String = "",

    // Lip-Sync drafts
    val lipSyncSelectedDialogueId: String? = null,
    val lipSyncSelectedVideoAssetId: String? = null,
    val lipSyncStartMsDraft: Long = 0L,
    val lipSyncAvOffsetMsDraft: Long = 0L,

    // Persisted collections
    val voiceProfiles: List<CharacterVoiceProfileEntity> = emptyList(),
    val voiceProfileVersions: List<VoiceProfileVersionEntity> = emptyList(),
    val dialogueMappings: List<CharacterDialogueMappingEntity> = emptyList(),
    val musicPlans: List<SceneMusicPlanEntity> = emptyList(),
    val characterMotifs: List<CharacterMusicalMotifEntity> = emptyList(),
    val soundCues: List<SoundDesignCueEntity> = emptyList(),
    val lipSyncSessions: List<LipSyncSessionEntity> = emptyList(),
    val timelineClips: List<Phase24AudioTimelineClipEntity> = emptyList(),
    val audioJobs: List<Phase24AudioJobEntity> = emptyList(),
    val projectVideoAssets: List<VideoAssetVaultEntity> = emptyList(),
    val sceneAudioPlans: List<SceneAudioProductionPlanItem> = emptyList(),

    // Providers, Security & Dialogs
    val backendConfig: SecureBackendConfiguration = SecureBackendConfiguration(),
    val backendUrlDraft: String = "",
    val providerStatuses: List<AudioProviderStatusReport> = emptyList(),
    val activePreviewAudioPath: String? = null,
    val activePreviewLabel: String? = null,
    val pendingPaidJobRequest: PendingAudioPaidJobRequest? = null,
    val cloningConsentTargetProfileId: String? = null,
    val isBusy: Boolean = false,
    val bannerMessage: String? = null
)

class Phase24AudioViewModel(
    val coordinator: Phase24AudioProductionCoordinator,
    private val database: CinemaAppDatabase,
    initialProjectId: String = "proj-mayaavi-01"
) : ViewModel() {

    private val _uiState = MutableStateFlow(Phase24UiState(projectId = initialProjectId))
    val uiState: StateFlow<Phase24UiState> = _uiState.asStateFlow()

    private val observerJobs = mutableListOf<Job>()

    init {
        bindProject(initialProjectId)
        viewModelScope.launch {
            val saved = coordinator.loadAndApplyBackendConfig()
            _uiState.update { it.copy(backendConfig = saved, backendUrlDraft = saved.backendBaseUrl) }
            refreshProviderStatuses()
        }
    }

    fun bindProject(projectId: String) {
        val cleanId = projectId.ifBlank { "proj-mayaavi-01" }
        _uiState.update { it.copy(projectId = cleanId) }
        stopObservers()

        observerJobs += viewModelScope.launch {
            coordinator.observeVoiceProfiles(cleanId).collect { list ->
                _uiState.update { state ->
                    val chosen = state.selectedProfileId?.takeIf { id -> list.any { it.profileId == id } }
                        ?: list.firstOrNull()?.profileId
                    state.copy(voiceProfiles = list, selectedProfileId = chosen)
                }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeVoiceVersions(cleanId).collect { list ->
                _uiState.update { it.copy(voiceProfileVersions = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeDialogueMappings(cleanId).collect { list ->
                _uiState.update { state ->
                    val dlgId = state.lipSyncSelectedDialogueId?.takeIf { id -> list.any { it.mappingId == id } }
                        ?: list.firstOrNull()?.mappingId
                    state.copy(dialogueMappings = list, lipSyncSelectedDialogueId = dlgId)
                }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeMusicPlans(cleanId).collect { list ->
                _uiState.update { it.copy(musicPlans = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeCharacterMotifs(cleanId).collect { list ->
                _uiState.update { it.copy(characterMotifs = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeSoundCues(cleanId).collect { list ->
                _uiState.update { it.copy(soundCues = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeLipSyncSessions(cleanId).collect { list ->
                _uiState.update { it.copy(lipSyncSessions = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeTimelineClips(cleanId).collect { list ->
                _uiState.update { it.copy(timelineClips = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            coordinator.observeAudioJobs(cleanId).collect { list ->
                _uiState.update { it.copy(audioJobs = list) }
            }
        }
        observerJobs += viewModelScope.launch {
            database.videoAssetVaultDao().observeAssetsForProject(cleanId).collect { assets ->
                _uiState.update { state ->
                    val vidId = state.lipSyncSelectedVideoAssetId?.takeIf { id -> assets.any { it.assetId == id } }
                        ?: assets.firstOrNull()?.assetId
                    state.copy(projectVideoAssets = assets, lipSyncSelectedVideoAssetId = vidId)
                }
            }
        }
        refreshWorkflowPlans()
    }

    fun stopObservers() {
        observerJobs.forEach { it.cancel() }
        observerJobs.clear()
    }

    override fun onCleared() {
        stopObservers()
        super.onCleared()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 5)) }
        if (index == 5) refreshWorkflowPlans()
    }

    fun selectScene(sceneNumber: Int) {
        _uiState.update { it.copy(selectedSceneNumber = sceneNumber.coerceIn(1, 99)) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    // --- Voice Studio Controls ---
    fun selectLanguage(language: AudioLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun selectArchetype(archetype: VoiceCharacterArchetype) {
        _uiState.update {
            it.copy(
                selectedArchetype = archetype,
                pitchDraft = archetype.defaultPitch,
                speedDraft = archetype.defaultSpeed,
                timbreDraft = it.timbreDraft.ifBlank { archetype.defaultTimbreHint }
            )
        }
    }

    fun selectEmotion(emotion: VoiceEmotion) {
        _uiState.update { it.copy(selectedEmotion = emotion) }
    }

    fun updateCharacterNameDraft(value: String) = _uiState.update { it.copy(characterNameDraft = value) }
    fun updatePitchDraft(value: Float) = _uiState.update { it.copy(pitchDraft = value.coerceIn(0.5f, 1.8f)) }
    fun updateSpeedDraft(value: Float) = _uiState.update { it.copy(speedDraft = value.coerceIn(0.5f, 1.8f)) }
    fun updateTimbreDraft(value: String) = _uiState.update { it.copy(timbreDraft = value) }
    fun selectVoiceProvider(providerId: String) = _uiState.update { it.copy(selectedVoiceProviderId = providerId) }
    fun selectVoiceProfile(profileId: String) = _uiState.update { it.copy(selectedProfileId = profileId) }
    fun updateDialogueTextDraft(value: String) = _uiState.update { it.copy(dialogueTextDraft = value) }
    fun updateDialogueDeliveryDraft(value: String) = _uiState.update { it.copy(dialogueDeliveryDraft = value) }

    fun saveCharacterVoiceProfile() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.saveOrUpdateVoiceProfile(
                projectId = s.projectId,
                characterId = "",
                characterName = s.characterNameDraft,
                archetype = s.selectedArchetype,
                language = s.selectedLanguage,
                defaultEmotion = s.selectedEmotion,
                pitch = s.pitchDraft,
                speakingSpeed = s.speedDraft,
                timbreDescription = s.timbreDraft,
                preferredProviderId = s.selectedVoiceProviderId
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { profile ->
                        state.copy(
                            selectedProfileId = profile.profileId,
                            characterNameDraft = "",
                            bannerMessage = "Saved voice profile '${profile.characterName}' (v${profile.currentVersion}, ${profile.language})."
                        )
                    },
                    onFailure = { err -> state.copy(bannerMessage = err.message) }
                )
            }
        }
    }

    fun approveVoiceProfile(profileId: String) {
        viewModelScope.launch {
            val res = coordinator.approveVoiceProfile(profileId)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { p -> state.copy(bannerMessage = "Approved voice profile '${p.characterName}' (v${p.currentVersion}) for cross-scene consistency.") },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    fun openVoiceCloningConsentDialog(profileId: String) {
        _uiState.update { it.copy(cloningConsentTargetProfileId = profileId) }
    }

    fun dismissVoiceCloningConsentDialog() {
        _uiState.update { it.copy(cloningConsentTargetProfileId = null) }
    }

    fun submitVoiceCloningConsent(
        profileId: String,
        providerId: String,
        ownerName: String,
        statement: String,
        confirmed: Boolean
    ) {
        viewModelScope.launch {
            val res = coordinator.configureAuthorizedVoiceCloningConsent(
                profileId = profileId,
                providerId = providerId,
                voiceOwnerName = ownerName,
                consentStatement = statement,
                explicitConsentConfirmed = confirmed
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = {
                        state.copy(
                            cloningConsentTargetProfileId = null,
                            bannerMessage = "Authorized voice cloning consent verified and recorded for ${it.characterName}."
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            cloningConsentTargetProfileId = null,
                            bannerMessage = err.message
                        )
                    }
                )
            }
        }
    }

    fun saveDialogueLine() {
        val s = _uiState.value
        val profileId = s.selectedProfileId
        if (profileId.isNullOrBlank()) {
            _uiState.update { it.copy(bannerMessage = "Create or select a Character Voice Profile before adding dialogue.") }
            return
        }
        viewModelScope.launch {
            val res = coordinator.saveDialogueMapping(
                projectId = s.projectId,
                sceneNumber = s.selectedSceneNumber,
                profileId = profileId,
                language = s.selectedLanguage,
                emotion = s.selectedEmotion,
                dialogueText = s.dialogueTextDraft,
                deliveryNotes = s.dialogueDeliveryDraft
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { dlg ->
                        state.copy(
                            dialogueTextDraft = "",
                            dialogueDeliveryDraft = "",
                            bannerMessage = "Mapped dialogue to ${dlg.characterName} (Scene ${dlg.sceneNumber}, ${dlg.language}, ${dlg.emotion})."
                        )
                    },
                    onFailure = { err -> state.copy(bannerMessage = err.message) }
                )
            }
        }
    }

    fun synthesizeLocalTtsForDialogue(mappingId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = coordinator.synthesizeDialogueWithLocalDeviceTts(mappingId)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { dlg ->
                        state.copy(
                            isBusy = false,
                            activePreviewAudioPath = dlg.audioFilePath,
                            activePreviewLabel = "${dlg.characterName} (${dlg.language} • Local TTS)",
                            bannerMessage = "Local device TTS synthesized verified WAV (${dlg.durationMs}ms)."
                        )
                    },
                    onFailure = { err ->
                        state.copy(isBusy = false, bannerMessage = err.message)
                    }
                )
            }
        }
    }

    fun importAudioForDialogue(mappingId: String, uri: Uri) {
        viewModelScope.launch {
            val res = coordinator.attachImportedAudioToDialogue(mappingId, uri)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { dlg ->
                        state.copy(
                            activePreviewAudioPath = dlg.audioFilePath,
                            activePreviewLabel = "${dlg.characterName} (Imported Audio)",
                            bannerMessage = "Imported verified voice audio for ${dlg.characterName}."
                        )
                    },
                    onFailure = { err -> state.copy(bannerMessage = err.message) }
                )
            }
        }
    }

    fun exportDialogueAudio(mappingId: String) {
        viewModelScope.launch {
            val outcome = coordinator.exportDialogueAudio(mappingId)
            _uiState.update { it.copy(bannerMessage = outcome.message) }
        }
    }

    fun previewAudioFile(path: String?, label: String) {
        if (path.isNullOrBlank()) {
            _uiState.update { it.copy(bannerMessage = "No verified audio file exists yet for '$label'.") }
            return
        }
        _uiState.update { it.copy(activePreviewAudioPath = path, activePreviewLabel = label) }
    }

    fun clearPreviewAudio() {
        _uiState.update { it.copy(activePreviewAudioPath = null, activePreviewLabel = null) }
    }

    // --- Music Composer Controls ---
    fun selectMusicCategory(cat: CinematicMusicCategory) {
        _uiState.update { it.copy(selectedMusicCategory = cat, musicTempoBpmDraft = cat.defaultBpm) }
    }

    fun updateMusicTitleDraft(v: String) = _uiState.update { it.copy(musicTitleDraft = v) }
    fun updateMusicDurationDraft(v: Int) = _uiState.update { it.copy(musicDurationSecDraft = v.coerceIn(5, 600)) }
    fun updateMusicIntensityDraft(v: Float) = _uiState.update { it.copy(musicIntensityDraft = v.coerceIn(0f, 1f)) }
    fun updateMusicPromptDraft(v: String) = _uiState.update { it.copy(musicPromptDraft = v) }

    fun saveMusicPlan() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.saveSceneMusicPlan(
                projectId = s.projectId,
                sceneNumber = s.selectedSceneNumber,
                title = s.musicTitleDraft,
                category = s.selectedMusicCategory,
                durationSeconds = s.musicDurationSecDraft,
                intensity = s.musicIntensityDraft,
                tempoBpm = s.musicTempoBpmDraft,
                moodPrompt = s.musicPromptDraft,
                instrumentationNotes = s.selectedMusicCategory.instrumentationHint
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { p ->
                        state.copy(
                            musicTitleDraft = "",
                            musicPromptDraft = "",
                            bannerMessage = "Saved Scene ${p.sceneNumber} ${p.category} music plan (${p.durationSeconds}s). Cloud generation requires an authorized music provider."
                        )
                    },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    fun importLicensedMusicForPlan(planId: String, uri: Uri) {
        viewModelScope.launch {
            val res = coordinator.attachLicensedMusicToPlan(planId, uri, "User-imported licensed music")
            _uiState.update { state ->
                res.fold(
                    onSuccess = { p ->
                        state.copy(
                            activePreviewAudioPath = p.audioFilePath,
                            activePreviewLabel = p.title,
                            bannerMessage = "Imported licensed music for '${p.title}'."
                        )
                    },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    fun updateMotifCharacterDraft(v: String) = _uiState.update { it.copy(motifCharacterNameDraft = v) }
    fun updateMotifThemeDraft(v: String) = _uiState.update { it.copy(motifThemeTitleDraft = v) }
    fun updateMotifInstrumentDraft(v: String) = _uiState.update { it.copy(motifInstrumentDraft = v) }
    fun updateMotifKeyDraft(v: String) = _uiState.update { it.copy(motifKeySignatureDraft = v) }
    fun updateMotifScenesDraft(v: String) = _uiState.update { it.copy(motifScenesCsvDraft = v) }

    fun saveCharacterMotif() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.saveCharacterMusicalMotif(
                projectId = s.projectId,
                characterId = "",
                characterName = s.motifCharacterNameDraft,
                themeTitle = s.motifThemeTitleDraft,
                category = s.selectedMusicCategory,
                leadInstrument = s.motifInstrumentDraft,
                keySignature = s.motifKeySignatureDraft,
                recurringScenesCsv = s.motifScenesCsvDraft,
                motifNotes = "Recurring ${s.selectedMusicCategory.displayName} motif"
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { m ->
                        state.copy(
                            motifCharacterNameDraft = "",
                            motifThemeTitleDraft = "",
                            bannerMessage = "Saved recurring motif '${m.themeTitle}' for ${m.characterName}."
                        )
                    },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    // --- Sound Design Controls ---
    fun selectSfxCategory(cat: SoundEffectCategory) {
        _uiState.update { it.copy(selectedSfxCategory = cat, sfxIsAmbienceDraft = cat.defaultAmbience) }
    }

    fun updateSfxTitleDraft(v: String) = _uiState.update { it.copy(sfxTitleDraft = v) }
    fun updateSfxIsAmbienceDraft(v: Boolean) = _uiState.update { it.copy(sfxIsAmbienceDraft = v) }
    fun updateSfxStartMsDraft(v: Long) = _uiState.update { it.copy(sfxStartMsDraft = v.coerceAtLeast(0L)) }
    fun updateSfxVolumeDraft(v: Float) = _uiState.update { it.copy(sfxVolumeDraft = v.coerceIn(0f, 1.5f)) }
    fun updateSfxLicenseDraft(v: String) = _uiState.update { it.copy(sfxLicenseDraft = v) }

    fun saveSoundCue() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.saveSoundDesignCue(
                projectId = s.projectId,
                sceneNumber = s.selectedSceneNumber,
                category = s.selectedSfxCategory,
                title = s.sfxTitleDraft,
                isAmbience = s.sfxIsAmbienceDraft,
                placementStartMs = s.sfxStartMsDraft,
                durationMs = if (s.sfxIsAmbienceDraft) 15_000L else 2_500L,
                volume = s.sfxVolumeDraft,
                licenseAttribution = s.sfxLicenseDraft
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { c ->
                        state.copy(
                            sfxTitleDraft = "",
                            bannerMessage = "Planned sound cue '${c.title}' (${c.category}). Import a licensed audio file to attach real audio."
                        )
                    },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    fun updateSoundCueVolumeOrMute(cueId: String, placementStartMs: Long, volume: Float, isMuted: Boolean) {
        viewModelScope.launch {
            coordinator.updateSoundCueControls(cueId, placementStartMs, volume, isMuted)
        }
    }

    fun importLicensedAudioForCue(cueId: String, uri: Uri) {
        viewModelScope.launch {
            val res = coordinator.importLicensedAssetForSoundCue(cueId, uri, _uiState.value.sfxLicenseDraft)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { c ->
                        state.copy(
                            activePreviewAudioPath = c.importedAudioPath,
                            activePreviewLabel = "${c.title} (${c.verifiedAudioFormat})",
                            bannerMessage = "Imported verified licensed ${c.verifiedAudioFormat} asset for '${c.title}'."
                        )
                    },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    // --- Lip-Sync Controls ---
    fun selectLipSyncDialogue(mappingId: String) = _uiState.update { it.copy(lipSyncSelectedDialogueId = mappingId) }
    fun selectLipSyncVideoAsset(assetId: String) = _uiState.update { it.copy(lipSyncSelectedVideoAssetId = assetId) }
    fun updateLipSyncStartMs(v: Long) = _uiState.update { it.copy(lipSyncStartMsDraft = v.coerceAtLeast(0L)) }
    fun updateLipSyncAvOffsetMs(v: Long) = _uiState.update { it.copy(lipSyncAvOffsetMsDraft = v.coerceIn(-2000L, 2000L)) }

    fun createLipSyncTimingSession() {
        val s = _uiState.value
        val dlg = s.dialogueMappings.firstOrNull { it.mappingId == s.lipSyncSelectedDialogueId }
        val vid = s.projectVideoAssets.firstOrNull { it.assetId == s.lipSyncSelectedVideoAssetId }
        val charName = dlg?.characterName ?: s.voiceProfiles.firstOrNull()?.characterName ?: "Lead Character"
        val charId = dlg?.characterId ?: s.voiceProfiles.firstOrNull()?.characterId ?: "char-lead"

        viewModelScope.launch {
            val res = coordinator.createOrUpdateLipSyncSession(
                projectId = s.projectId,
                sceneNumber = dlg?.sceneNumber ?: s.selectedSceneNumber,
                characterId = charId,
                characterName = charName,
                dialogueMappingId = dlg?.mappingId,
                voiceAudioPath = dlg?.audioFilePath,
                sceneVideoPath = vid?.filePath,
                linkedVideoAssetId = vid?.assetId,
                dialogueStartMs = s.lipSyncStartMsDraft,
                dialogueDurationMs = dlg?.durationMs ?: 3000L,
                avOffsetMs = s.lipSyncAvOffsetMsDraft
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { session -> state.copy(bannerMessage = session.statusDetail) },
                    onFailure = { e -> state.copy(bannerMessage = e.message) }
                )
            }
        }
    }

    fun nudgeLipSyncSessionOffset(sessionId: String, dialogueStartMs: Long, avOffsetMs: Long) {
        viewModelScope.launch {
            val res = coordinator.updateLipSyncTimingPreview(sessionId, dialogueStartMs, avOffsetMs)
            res.onSuccess { updated ->
                _uiState.update { it.copy(bannerMessage = updated.statusDetail) }
            }
        }
    }

    // --- 5-Track Audio Timeline Controls ---
    fun addItemToAudioTimeline(
        trackType: AudioTrackType,
        title: String,
        sourceAudioPath: String?,
        linkedEntityId: String? = null,
        startOffsetMs: Long = 0L,
        durationMs: Long = 4000L
    ) {
        val s = _uiState.value
        val linkedVideo = s.projectVideoAssets.firstOrNull { it.sceneNumber == s.selectedSceneNumber }?.assetId
        viewModelScope.launch {
            val res = coordinator.addTimelineClip(
                projectId = s.projectId,
                sceneNumber = s.selectedSceneNumber,
                trackType = trackType,
                title = title,
                sourceAudioPath = sourceAudioPath,
                linkedEntityId = linkedEntityId,
                linkedVideoAssetId = linkedVideo,
                startOffsetMs = startOffsetMs,
                durationMs = durationMs
            )
            res.onSuccess { clip ->
                _uiState.update { it.copy(bannerMessage = "Placed '${clip.title}' on ${trackType.displayName}.") }
            }
        }
    }

    fun updateTimelineClip(
        clipId: String,
        startOffsetMs: Long? = null,
        trimStartMs: Long? = null,
        trimEndMs: Long? = null,
        volume: Float? = null,
        isMuted: Boolean? = null,
        videoSyncOffsetMs: Long? = null
    ) {
        viewModelScope.launch {
            coordinator.updateTimelineClip(clipId, startOffsetMs, trimStartMs, trimEndMs, volume, isMuted, videoSyncOffsetMs)
        }
    }

    fun deleteTimelineClip(clipId: String) {
        viewModelScope.launch {
            coordinator.deleteTimelineClip(clipId)
            _uiState.update { it.copy(bannerMessage = "Removed clip from audio timeline.") }
        }
    }

    fun exportTimelineMasterWav() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val outcome = coordinator.exportMultiTrackTimelineWav(
                projectId = s.projectId,
                sceneNumber = s.selectedSceneNumber,
                outputDisplayName = "Bikash_S${s.selectedSceneNumber}_MasterMix"
            )
            _uiState.update { it.copy(isBusy = false, bannerMessage = outcome.message) }
        }
    }

    // --- Paid Cloud Generation Approval Flow ---
    fun requestPaidCloudJob(jobType: Phase24AudioJobType, providerId: String, targetEntityId: String) {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.preparePaidCloudJob(
                jobType = jobType,
                providerId = providerId,
                targetEntityId = targetEntityId,
                sceneNumber = s.selectedSceneNumber
            )
            _uiState.update { state ->
                res.fold(
                    onSuccess = { pending -> state.copy(pendingPaidJobRequest = pending) },
                    onFailure = { err -> state.copy(bannerMessage = err.message) }
                )
            }
        }
    }

    fun dismissPaidJobApproval() {
        _uiState.update { it.copy(pendingPaidJobRequest = null) }
    }

    fun confirmAndExecutePaidCloudJob() {
        val pending = _uiState.value.pendingPaidJobRequest ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingPaidJobRequest = null, isBusy = true) }
            val res = coordinator.executeApprovedPaidCloudJob(pending, userApprovedPaid = true)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { job ->
                        state.copy(isBusy = false, bannerMessage = "${job.status}: ${job.statusMessage}")
                    },
                    onFailure = { err ->
                        state.copy(isBusy = false, bannerMessage = err.message)
                    }
                )
            }
        }
    }

    fun pollAudioJob(jobId: String) {
        viewModelScope.launch {
            val res = coordinator.pollAudioJob(jobId)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { job -> state.copy(bannerMessage = "Job ${job.jobId}: ${job.status} — ${job.statusMessage}") },
                    onFailure = { err -> state.copy(bannerMessage = err.message) }
                )
            }
        }
    }

    // --- Workflow & Provider Security Config ---
    fun refreshWorkflowPlans() {
        val projectId = _uiState.value.projectId
        viewModelScope.launch {
            val plans = coordinator.buildSceneAudioProductionPlans(projectId)
            _uiState.update { it.copy(sceneAudioPlans = plans) }
        }
    }

    fun prepareAudioPlansFromMovieWorkflow() {
        val projectId = _uiState.value.projectId
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val created = coordinator.prepareSceneAudioPlansFromMovieWorkflow(projectId)
            val plans = coordinator.buildSceneAudioProductionPlans(projectId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    sceneAudioPlans = plans,
                    bannerMessage = "Synced ${plans.size} scene audio production plans from Screenplay, Character DNA & Video Vault ($created new scene plans created)."
                )
            }
        }
    }

    fun updateBackendUrlDraft(value: String) = _uiState.update { it.copy(backendUrlDraft = value) }

    fun saveBackendConfig() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = coordinator.saveBackendConfig(
                s.backendConfig.copy(backendBaseUrl = s.backendUrlDraft)
            )
            res.fold(
                onSuccess = { saved ->
                    _uiState.update {
                        it.copy(
                            backendConfig = saved,
                            backendUrlDraft = saved.backendBaseUrl,
                            bannerMessage = if (saved.backendBaseUrl.isBlank()) {
                                "Backend proxy cleared. Third-party audio providers are API NOT CONFIGURED."
                            } else {
                                "Saved trusted HTTPS audio backend proxy. Checking provider health..."
                            }
                        )
                    }
                    refreshProviderStatuses()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(bannerMessage = "Rejected backend URL: ${err.message}") }
                }
            )
        }
    }

    fun refreshProviderStatuses() {
        viewModelScope.launch {
            val reports = coordinator.providerManager.checkAllProviders()
            _uiState.update { it.copy(providerStatuses = reports) }
        }
    }

    companion object {
        fun createForContext(context: Context, initialProjectId: String = "proj-mayaavi-01"): Phase24AudioViewModel {
            val appCtx = context.applicationContext
            val db = CinemaAppDatabase.getDatabase(appCtx)
            val gateway = HttpsSecureAudioBackendGateway(appCtx)
            val manager = Phase24AudioProviderManager.createDefault(appCtx, gateway)
            val coordinator = Phase24AudioProductionCoordinator(appCtx, db, manager)
            return Phase24AudioViewModel(coordinator, db, initialProjectId)
        }
    }
}
