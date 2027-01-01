package com.example.audio24

import android.content.Context
import android.net.Uri
import com.example.data.local.AudioTimelineClipEntity
import com.example.data.local.CharacterDialogueMappingEntity
import com.example.data.local.CharacterMusicalMotifEntity
import com.example.data.local.CharacterVoiceProfileEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.LipSyncSessionEntity
import com.example.data.local.Phase24AudioJobEntity
import com.example.data.local.Phase24AudioTimelineClipEntity
import com.example.data.local.SceneMusicPlanEntity
import com.example.data.local.SoundDesignCueEntity
import com.example.data.local.VideoBackendConfigEntity
import com.example.data.local.VoiceProfileVersionEntity
import com.example.music17.AudioDspAndExportService
import com.example.video23.SecureBackendConfiguration
import com.example.voice16.RealAudioSynthesisAndQcService
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

/**
 * Core Phase 24 orchestrator connecting Room persistence, honest provider adapters,
 * zero-secrets HTTPS backend gateway, local licensed asset import, multi-track timeline,
 * real WAV mixing/export, and Phases 1–23 movie workflow tables.
 */
class Phase24AudioProductionCoordinator(
    private val context: Context,
    private val database: CinemaAppDatabase,
    val providerManager: Phase24AudioProviderManager,
    private val localTtsService: RealAudioSynthesisAndQcService = RealAudioSynthesisAndQcService(context),
    private val dspExportService: AudioDspAndExportService = AudioDspAndExportService(context)
) {
    private val voiceProfileDao = database.phase24VoiceProfileDao()
    private val voiceVersionDao = database.phase24VoiceProfileVersionDao()
    private val dialogueDao = database.phase24DialogueMappingDao()
    private val musicPlanDao = database.phase24MusicPlanDao()
    private val motifDao = database.phase24CharacterMotifDao()
    private val soundCueDao = database.phase24SoundDesignCueDao()
    private val lipSyncDao = database.phase24LipSyncSessionDao()
    private val timelineDao = database.phase24AudioTimelineClipDao()
    private val audioJobDao = database.phase24AudioJobDao()
    private val backendConfigDao = database.videoBackendConfigDao()

    // --- Reactive Observers ---
    fun observeVoiceProfiles(projectId: String): Flow<List<CharacterVoiceProfileEntity>> =
        voiceProfileDao.observeProfiles(projectId)

    fun observeVoiceVersions(projectId: String): Flow<List<VoiceProfileVersionEntity>> =
        voiceVersionDao.observeVersionsForProject(projectId)

    fun observeDialogueMappings(projectId: String): Flow<List<CharacterDialogueMappingEntity>> =
        dialogueDao.observeMappings(projectId)

    fun observeMusicPlans(projectId: String): Flow<List<SceneMusicPlanEntity>> =
        musicPlanDao.observePlans(projectId)

    fun observeCharacterMotifs(projectId: String): Flow<List<CharacterMusicalMotifEntity>> =
        motifDao.observeMotifs(projectId)

    fun observeSoundCues(projectId: String): Flow<List<SoundDesignCueEntity>> =
        soundCueDao.observeCues(projectId)

    fun observeLipSyncSessions(projectId: String): Flow<List<LipSyncSessionEntity>> =
        lipSyncDao.observeSessions(projectId)

    fun observeTimelineClips(projectId: String): Flow<List<Phase24AudioTimelineClipEntity>> =
        timelineDao.observeClips(projectId)

    fun observeAudioJobs(projectId: String): Flow<List<Phase24AudioJobEntity>> =
        audioJobDao.observeJobs(projectId)

    // --- Shared Secure Backend Configuration ---
    suspend fun loadAndApplyBackendConfig(): SecureBackendConfiguration {
        val entity = backendConfigDao.getConfig()
        val config = if (entity != null) {
            SecureBackendConfiguration(
                backendBaseUrl = entity.backendBaseUrl,
                requireFirebaseAuth = entity.requireFirebaseAuth,
                requireAppCheck = entity.requireAppCheck,
                maxRequestsPerMinute = entity.rateLimitPerMinute
            )
        } else {
            SecureBackendConfiguration()
        }
        providerManager.gateway.updateConfig(config)
        return config
    }

    suspend fun saveBackendConfig(config: SecureBackendConfiguration): Result<SecureBackendConfiguration> {
        val cleanUrl = config.backendBaseUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val validationError = providerManager.gateway.validateBackendUrl(cleanUrl)
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }
        }
        val normalized = config.copy(backendBaseUrl = cleanUrl)
        providerManager.gateway.updateConfig(normalized)
        backendConfigDao.upsertConfig(
            VideoBackendConfigEntity(
                configId = "DEFAULT",
                backendBaseUrl = normalized.backendBaseUrl,
                requireFirebaseAuth = normalized.requireFirebaseAuth,
                requireAppCheck = normalized.requireAppCheck,
                rateLimitPerMinute = normalized.maxRequestsPerMinute.coerceIn(1, 60),
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success(normalized)
    }

    // --- 1 & 2. Character Voice Profiles, Consistency & Version History ---
    suspend fun saveOrUpdateVoiceProfile(
        projectId: String,
        characterId: String,
        characterName: String,
        archetype: VoiceCharacterArchetype,
        language: AudioLanguage,
        defaultEmotion: VoiceEmotion,
        pitch: Float,
        speakingSpeed: Float,
        timbreDescription: String,
        preferredProviderId: String,
        providerVoiceId: String = "",
        changeNote: String = "Updated character voice settings"
    ): Result<CharacterVoiceProfileEntity> {
        val cleanName = characterName.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Character name is required."))
        }
        val safeCharId = characterId.trim().ifBlank {
            "char-${cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-")}"
        }
        val existing = voiceProfileDao.getProfileForCharacter(projectId, safeCharId)
        val nextVersion = (existing?.currentVersion ?: 0) + 1
        val profileId = existing?.profileId ?: "vp-${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()

        val updated = CharacterVoiceProfileEntity(
            profileId = profileId,
            projectId = projectId,
            characterId = safeCharId,
            characterName = cleanName,
            archetype = archetype.name,
            language = language.name,
            defaultEmotion = defaultEmotion.name,
            pitch = pitch.coerceIn(0.5f, 1.8f),
            speakingSpeed = speakingSpeed.coerceIn(0.5f, 1.8f),
            timbreDescription = timbreDescription.trim().ifBlank { archetype.defaultTimbreHint },
            preferredProviderId = preferredProviderId.ifBlank { GoogleFirebaseAiAudioAdapter.PROVIDER_ID },
            providerVoiceId = providerVoiceId.trim(),
            isApproved = existing?.isApproved ?: false,
            currentVersion = nextVersion,
            voiceCloningConsentGranted = existing?.voiceCloningConsentGranted ?: false,
            voiceCloningOwnerName = existing?.voiceCloningOwnerName.orEmpty(),
            voiceCloningConsentStatement = existing?.voiceCloningConsentStatement.orEmpty(),
            voiceCloningAuthorizedProviderId = existing?.voiceCloningAuthorizedProviderId,
            updatedAt = now
        )
        voiceProfileDao.upsertProfile(updated)
        voiceVersionDao.insertVersion(
            VoiceProfileVersionEntity(
                versionId = "vpv-${UUID.randomUUID().toString().take(10)}",
                profileId = profileId,
                projectId = projectId,
                characterId = safeCharId,
                versionNumber = nextVersion,
                archetype = updated.archetype,
                language = updated.language,
                defaultEmotion = updated.defaultEmotion,
                pitch = updated.pitch,
                speakingSpeed = updated.speakingSpeed,
                timbreDescription = updated.timbreDescription,
                preferredProviderId = updated.preferredProviderId,
                isApprovedSnapshot = updated.isApproved,
                changeNote = changeNote.ifBlank { "Version $nextVersion saved" },
                createdAt = now
            )
        )
        return Result.success(updated)
    }

    suspend fun approveVoiceProfile(profileId: String): Result<CharacterVoiceProfileEntity> {
        val existing = voiceProfileDao.getProfileById(profileId)
            ?: return Result.failure(IllegalArgumentException("Voice profile not found."))
        val nextVersion = existing.currentVersion + 1
        val now = System.currentTimeMillis()
        val approved = existing.copy(
            isApproved = true,
            currentVersion = nextVersion,
            updatedAt = now
        )
        voiceProfileDao.upsertProfile(approved)
        voiceVersionDao.insertVersion(
            VoiceProfileVersionEntity(
                versionId = "vpv-${UUID.randomUUID().toString().take(10)}",
                profileId = approved.profileId,
                projectId = approved.projectId,
                characterId = approved.characterId,
                versionNumber = nextVersion,
                archetype = approved.archetype,
                language = approved.language,
                defaultEmotion = approved.defaultEmotion,
                pitch = approved.pitch,
                speakingSpeed = approved.speakingSpeed,
                timbreDescription = approved.timbreDescription,
                preferredProviderId = approved.preferredProviderId,
                isApprovedSnapshot = true,
                changeNote = "Approved for cross-scene character voice consistency",
                createdAt = now
            )
        )
        return Result.success(approved)
    }

    suspend fun getVoiceProfileVersionHistory(profileId: String): List<VoiceProfileVersionEntity> =
        voiceVersionDao.getVersionsForProfile(profileId)

    /**
     * Strict Voice Cloning Gate:
     * Refuses to enable voice cloning unless:
     * 1. Selected provider genuinely supports voice cloning AND is currently READY (authorized backend configured).
     * 2. Explicit written voice-owner name and consent statement are provided and user confirmed consent.
     */
    suspend fun configureAuthorizedVoiceCloningConsent(
        profileId: String,
        providerId: String,
        voiceOwnerName: String,
        consentStatement: String,
        explicitConsentConfirmed: Boolean
    ): Result<CharacterVoiceProfileEntity> {
        val existing = voiceProfileDao.getProfileById(profileId)
            ?: return Result.failure(IllegalArgumentException("Voice profile not found."))
        if (!explicitConsentConfirmed || voiceOwnerName.isBlank() || consentStatement.trim().length < 10) {
            return Result.failure(
                IllegalArgumentException("Voice cloning requires explicit voice-owner name, consent statement (>=10 chars), and user confirmation.")
            )
        }
        val adapter = providerManager.getAdapter(providerId)
            ?: return Result.failure(IllegalArgumentException("Unknown provider '$providerId'."))
        if (!adapter.supportsVoiceCloning) {
            return Result.failure(
                IllegalStateException("${adapter.displayName} does not support authorized voice cloning.")
            )
        }
        val report = adapter.checkAvailability(providerManager.gateway)
        if (report.status != AudioProviderStatus.READY) {
            return Result.failure(
                IllegalStateException("Voice cloning blocked (${report.status.displayLabel}): ${report.statusDetail}")
            )
        }
        val updated = existing.copy(
            voiceCloningConsentGranted = true,
            voiceCloningOwnerName = voiceOwnerName.trim(),
            voiceCloningConsentStatement = consentStatement.trim(),
            voiceCloningAuthorizedProviderId = providerId,
            updatedAt = System.currentTimeMillis()
        )
        voiceProfileDao.upsertProfile(updated)
        return Result.success(updated)
    }

    /**
     * Maps a dialogue line to a character, automatically reusing their approved voice profile version.
     */
    suspend fun saveDialogueMapping(
        projectId: String,
        sceneNumber: Int,
        profileId: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        dialogueText: String,
        deliveryNotes: String = "",
        startOffsetMs: Long = 0L
    ): Result<CharacterDialogueMappingEntity> {
        val cleanText = dialogueText.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dialogue text cannot be empty."))
        }
        val profile = voiceProfileDao.getProfileById(profileId)
            ?: return Result.failure(IllegalArgumentException("Select or create a character voice profile first."))
        val sceneExisting = dialogueDao.getMappingsForScene(projectId, sceneNumber)
        val estimatedDurMs = (cleanText.length * 65L).coerceIn(1200L, 45_000L)
        val mapping = CharacterDialogueMappingEntity(
            mappingId = "dlg-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            sceneNumber = sceneNumber.coerceAtLeast(1),
            speakingOrder = sceneExisting.size + 1,
            characterId = profile.characterId,
            characterName = profile.characterName,
            voiceProfileId = profile.profileId,
            voiceProfileVersion = profile.currentVersion,
            language = language.name,
            emotion = emotion.name,
            dialogueText = cleanText,
            deliveryNotes = deliveryNotes.trim().ifBlank { emotion.deliveryHint },
            startOffsetMs = startOffsetMs.coerceAtLeast(0L),
            durationMs = estimatedDurMs,
            audioFilePath = null,
            audioProviderId = null,
            audioStatus = "NO_AUDIO_YET",
            isApproved = false,
            updatedAt = System.currentTimeMillis()
        )
        dialogueDao.upsertMapping(mapping)
        return Result.success(mapping)
    }

    /**
     * Synthesizes local on-device Android TTS audio (free, offline, zero fake files).
     * Reports failure honestly if the device/JVM lacks Android TTS or the selected language voice pack.
     */
    suspend fun synthesizeDialogueWithLocalDeviceTts(mappingId: String): Result<CharacterDialogueMappingEntity> {
        val mapping = dialogueDao.getMappingById(mappingId)
            ?: return Result.failure(IllegalArgumentException("Dialogue mapping not found."))
        val profile = voiceProfileDao.getProfileById(mapping.voiceProfileId)
        val lang = AudioLanguage.fromStored(mapping.language)
        val outcome = localTtsService.synthesizeLocalTts(
            text = mapping.dialogueText,
            language = lang.displayName,
            pitch = profile?.pitch ?: 1.0f,
            speakingSpeed = profile?.speakingSpeed ?: 1.0f,
            projectId = mapping.projectId,
            lineId = mapping.mappingId
        )
        val outcomeFilePath = outcome.outputFilePath
        if (!outcome.success || outcomeFilePath.isNullOrBlank()) {
            val failed = mapping.copy(
                audioStatus = "FAILED",
                updatedAt = System.currentTimeMillis()
            )
            dialogueDao.upsertMapping(failed)
            return Result.failure(IllegalStateException(outcome.detailMessage))
        }
        val verified = AudioContainerValidator.inspectFile(File(outcomeFilePath))
        if (!verified.isValidAudioContainer) {
            return Result.failure(IllegalStateException("Local TTS file failed audio header verification: ${verified.detail}"))
        }
        val updated = mapping.copy(
            audioFilePath = outcomeFilePath,
            audioProviderId = outcome.providerId,
            durationMs = verified.durationMs.coerceAtLeast(outcome.durationMs).coerceAtLeast(500L),
            audioStatus = "LOCAL_TTS_READY",
            updatedAt = System.currentTimeMillis()
        )
        dialogueDao.upsertMapping(updated)
        return Result.success(updated)
    }

    suspend fun attachImportedAudioToDialogue(
        mappingId: String,
        sourceUri: Uri
    ): Result<CharacterDialogueMappingEntity> {
        val mapping = dialogueDao.getMappingById(mappingId)
            ?: return Result.failure(IllegalArgumentException("Dialogue mapping not found."))
        val imported = providerManager.gateway.importLicensedAudioFromUri(
            sourceUri = sourceUri,
            projectId = mapping.projectId,
            labelPrefix = "dlg_${mapping.characterName}"
        ).getOrElse { return Result.failure(it) }

        val updated = mapping.copy(
            audioFilePath = imported.localFile.absolutePath,
            audioProviderId = "licensed_import",
            durationMs = imported.durationMs.coerceAtLeast(500L),
            audioStatus = "IMPORTED_VERIFIED",
            updatedAt = System.currentTimeMillis()
        )
        dialogueDao.upsertMapping(updated)
        return Result.success(updated)
    }

    suspend fun exportDialogueAudio(mappingId: String): AudioExportOutcome {
        val mapping = dialogueDao.getMappingById(mappingId)
            ?: return AudioExportOutcome(false, null, null, 0L, "Dialogue mapping not found.")
        val path = mapping.audioFilePath
            ?: return AudioExportOutcome(
                false,
                null,
                null,
                0L,
                "Export disabled: no verified audio data exists for this dialogue line yet."
            )
        return providerManager.gateway.exportVerifiedAudioToDeviceMusic(
            sourceAudioFile = File(path),
            displayName = "Bikash_S${mapping.sceneNumber}_${mapping.characterName}_${mapping.language}"
        )
    }

    // --- 3. AI Music Composer & Character Motifs ---
    suspend fun saveSceneMusicPlan(
        projectId: String,
        sceneNumber: Int,
        title: String,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        instrumentationNotes: String,
        providerId: String = AuthorizedMusicProxyAdapter.PROVIDER_ID
    ): Result<SceneMusicPlanEntity> {
        val plan = SceneMusicPlanEntity(
            planId = "mus-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            sceneNumber = sceneNumber.coerceAtLeast(1),
            title = title.trim().ifBlank { "Scene $sceneNumber ${category.displayName} Score" },
            category = category.name,
            durationSeconds = durationSeconds.coerceIn(5, 600),
            intensity = intensity.coerceIn(0f, 1f),
            tempoBpm = tempoBpm.coerceIn(40, 200),
            moodPrompt = moodPrompt.trim().ifBlank { "${category.displayName} cinematic background score" },
            instrumentationNotes = instrumentationNotes.trim().ifBlank { category.instrumentationHint },
            providerId = providerId,
            status = "PLANNED_LOCAL",
            audioFilePath = null,
            licenseAttribution = "",
            isApproved = false,
            updatedAt = System.currentTimeMillis()
        )
        musicPlanDao.upsertPlan(plan)
        return Result.success(plan)
    }

    suspend fun attachLicensedMusicToPlan(
        planId: String,
        sourceUri: Uri,
        licenseAttribution: String
    ): Result<SceneMusicPlanEntity> {
        val plan = musicPlanDao.getPlanById(planId)
            ?: return Result.failure(IllegalArgumentException("Music plan not found."))
        val imported = providerManager.gateway.importLicensedAudioFromUri(
            sourceUri = sourceUri,
            projectId = plan.projectId,
            labelPrefix = "bgm_s${plan.sceneNumber}"
        ).getOrElse { return Result.failure(it) }
        val updated = plan.copy(
            audioFilePath = imported.localFile.absolutePath,
            status = "IMPORTED_VERIFIED",
            licenseAttribution = licenseAttribution.trim().ifBlank { "User-imported licensed audio" },
            updatedAt = System.currentTimeMillis()
        )
        musicPlanDao.upsertPlan(updated)
        return Result.success(updated)
    }

    suspend fun saveCharacterMusicalMotif(
        projectId: String,
        characterId: String,
        characterName: String,
        themeTitle: String,
        category: CinematicMusicCategory,
        leadInstrument: String,
        keySignature: String,
        recurringScenesCsv: String,
        motifNotes: String
    ): Result<CharacterMusicalMotifEntity> {
        if (characterName.isBlank() || themeTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Character name and motif title are required."))
        }
        val motif = CharacterMusicalMotifEntity(
            motifId = "motif-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            characterId = characterId.ifBlank { "char-${characterName.lowercase().replace(Regex("[^a-z0-9]+"), "-")}" },
            characterName = characterName.trim(),
            themeTitle = themeTitle.trim(),
            category = category.name,
            leadInstrument = leadInstrument.trim().ifBlank { category.instrumentationHint },
            keySignature = keySignature.trim().ifBlank { "D Minor" },
            recurringScenesCsv = recurringScenesCsv.trim().ifBlank { "1" },
            motifNotes = motifNotes.trim(),
            referenceAudioPath = null,
            updatedAt = System.currentTimeMillis()
        )
        motifDao.upsertMotif(motif)
        return Result.success(motif)
    }

    // --- 4. Cinematic Sound Design (No Fake Audio Generation!) ---
    suspend fun saveSoundDesignCue(
        projectId: String,
        sceneNumber: Int,
        category: SoundEffectCategory,
        title: String,
        isAmbience: Boolean,
        placementStartMs: Long,
        durationMs: Long,
        volume: Float,
        licenseAttribution: String = ""
    ): Result<SoundDesignCueEntity> {
        val cue = SoundDesignCueEntity(
            cueId = "sfx-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            sceneNumber = sceneNumber.coerceAtLeast(1),
            category = category.name,
            title = title.trim().ifBlank { "Scene $sceneNumber ${category.displayName}" },
            isAmbience = isAmbience,
            placementStartMs = placementStartMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceIn(300L, 600_000L),
            volume = volume.coerceIn(0f, 1.5f),
            isMuted = false,
            importedAudioPath = null,
            licenseAttribution = licenseAttribution.trim(),
            verifiedAudioFormat = null,
            updatedAt = System.currentTimeMillis()
        )
        soundCueDao.upsertCue(cue)
        return Result.success(cue)
    }

    suspend fun updateSoundCueControls(cueId: String, placementStartMs: Long, volume: Float, isMuted: Boolean): Result<SoundDesignCueEntity> {
        val existing = soundCueDao.getCueById(cueId)
            ?: return Result.failure(IllegalArgumentException("Sound cue not found."))
        val updated = existing.copy(
            placementStartMs = placementStartMs.coerceAtLeast(0L),
            volume = volume.coerceIn(0f, 1.5f),
            isMuted = isMuted,
            updatedAt = System.currentTimeMillis()
        )
        soundCueDao.upsertCue(updated)
        return Result.success(updated)
    }

    suspend fun importLicensedAssetForSoundCue(
        cueId: String,
        sourceUri: Uri,
        licenseAttribution: String
    ): Result<SoundDesignCueEntity> {
        val cue = soundCueDao.getCueById(cueId)
            ?: return Result.failure(IllegalArgumentException("Sound cue not found."))
        val imported = providerManager.gateway.importLicensedAudioFromUri(
            sourceUri = sourceUri,
            projectId = cue.projectId,
            labelPrefix = "sfx_${cue.category.lowercase()}"
        ).getOrElse { return Result.failure(it) }

        val updated = cue.copy(
            importedAudioPath = imported.localFile.absolutePath,
            durationMs = imported.durationMs.coerceAtLeast(300L),
            verifiedAudioFormat = imported.formatLabel,
            licenseAttribution = licenseAttribution.trim().ifBlank { "User-imported licensed sound asset" },
            updatedAt = System.currentTimeMillis()
        )
        soundCueDao.upsertCue(updated)
        return Result.success(updated)
    }

    // --- 5. Lip-Sync Engine (Strict Honesty: Preview NEVER Claims Completed) ---
    suspend fun createOrUpdateLipSyncSession(
        projectId: String,
        sceneNumber: Int,
        characterId: String,
        characterName: String,
        dialogueMappingId: String?,
        voiceAudioPath: String?,
        sceneVideoPath: String?,
        linkedVideoAssetId: String?,
        dialogueStartMs: Long,
        dialogueDurationMs: Long,
        avOffsetMs: Long
    ): Result<LipSyncSessionEntity> {
        val providerReport = providerManager.checkProvider(AuthorizedLipSyncWorkerAdapter.PROVIDER_ID)
        val initialStatus = if (providerReport.status == AudioProviderStatus.API_NOT_CONFIGURED) {
            LipSyncStatus.AWAITING_PROVIDER_CONFIG
        } else {
            LipSyncStatus.PREVIEW_TIMING_ONLY
        }
        val detail = if (initialStatus == LipSyncStatus.AWAITING_PROVIDER_CONFIG) {
            "API NOT CONFIGURED: Timing alignment saved for UI preview only. Lip-sync rendering has NOT been executed."
        } else {
            "UI preview timing alignment saved (A/V offset ${avOffsetMs}ms). Submit to authorized Lip-Sync worker with cost approval to render."
        }
        val session = LipSyncSessionEntity(
            sessionId = "ls-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            sceneNumber = sceneNumber.coerceAtLeast(1),
            characterId = characterId.ifBlank { "char-${characterName.lowercase().replace(Regex("[^a-z0-9]+"), "-")}" },
            characterName = characterName.trim().ifBlank { "Character" },
            dialogueMappingId = dialogueMappingId,
            voiceAudioPath = voiceAudioPath,
            sceneVideoPath = sceneVideoPath,
            linkedVideoAssetId = linkedVideoAssetId,
            dialogueStartMs = dialogueStartMs.coerceAtLeast(0L),
            dialogueDurationMs = dialogueDurationMs.coerceIn(300L, 300_000L),
            avOffsetMs = avOffsetMs.coerceIn(-2000L, 2000L),
            providerId = AuthorizedLipSyncWorkerAdapter.PROVIDER_ID,
            providerJobId = null,
            status = initialStatus.name,
            outputVideoPath = null,
            statusDetail = detail,
            userApprovedPaid = false,
            updatedAt = System.currentTimeMillis()
        )
        lipSyncDao.upsertSession(session)
        return Result.success(session)
    }

    /**
     * Adjusts A/V sync offset for UI preview ONLY. Never marks lip-sync as completed.
     */
    suspend fun updateLipSyncTimingPreview(
        sessionId: String,
        dialogueStartMs: Long,
        avOffsetMs: Long
    ): Result<LipSyncSessionEntity> {
        val existing = lipSyncDao.getSessionById(sessionId)
            ?: return Result.failure(IllegalArgumentException("Lip-sync session not found."))
        val safeStatus = if (LipSyncStatus.fromStored(existing.status) == LipSyncStatus.COMPLETED_VERIFIED) {
            LipSyncStatus.PREVIEW_TIMING_ONLY
        } else {
            LipSyncStatus.fromStored(existing.status)
        }
        val updated = existing.copy(
            dialogueStartMs = dialogueStartMs.coerceAtLeast(0L),
            avOffsetMs = avOffsetMs.coerceIn(-2000L, 2000L),
            status = safeStatus.name,
            statusDetail = "Preview timing updated (start=${dialogueStartMs}ms, A/V offset=${avOffsetMs}ms). Lip-sync video not rendered yet.",
            updatedAt = System.currentTimeMillis()
        )
        lipSyncDao.upsertSession(updated)
        return Result.success(updated)
    }

    // --- 6. Multi-Track Audio Timeline (5 Tracks + Real WAV Export) ---
    suspend fun addTimelineClip(
        projectId: String,
        sceneNumber: Int,
        trackType: AudioTrackType,
        title: String,
        sourceAudioPath: String?,
        linkedEntityId: String? = null,
        linkedVideoAssetId: String? = null,
        startOffsetMs: Long = 0L,
        durationMs: Long = 4000L,
        volume: Float = 1.0f,
        videoSyncOffsetMs: Long = 0L
    ): Result<Phase24AudioTimelineClipEntity> {
        val safeDur = durationMs.coerceIn(250L, 600_000L)
        val clip = Phase24AudioTimelineClipEntity(
            clipId = "tclip-${UUID.randomUUID().toString().take(10)}",
            projectId = projectId,
            sceneNumber = sceneNumber.coerceAtLeast(1),
            trackType = trackType.name,
            title = title.trim().ifBlank { "${trackType.displayName} Clip" },
            sourceAudioPath = sourceAudioPath?.takeIf { it.isNotBlank() },
            linkedEntityId = linkedEntityId,
            linkedVideoAssetId = linkedVideoAssetId,
            startOffsetMs = startOffsetMs.coerceAtLeast(0L),
            durationMs = safeDur,
            trimStartMs = 0L,
            trimEndMs = safeDur,
            volume = volume.coerceIn(0f, 1.5f),
            isMuted = false,
            videoSyncOffsetMs = videoSyncOffsetMs.coerceIn(-5000L, 5000L),
            updatedAt = System.currentTimeMillis()
        )
        timelineDao.upsertClip(clip)
        return Result.success(clip)
    }

    suspend fun updateTimelineClip(
        clipId: String,
        startOffsetMs: Long? = null,
        trimStartMs: Long? = null,
        trimEndMs: Long? = null,
        volume: Float? = null,
        isMuted: Boolean? = null,
        videoSyncOffsetMs: Long? = null
    ): Result<Phase24AudioTimelineClipEntity> {
        val existing = timelineDao.getClipById(clipId)
            ?: return Result.failure(IllegalArgumentException("Timeline clip not found."))
        val newTrimStart = (trimStartMs ?: existing.trimStartMs).coerceAtLeast(0L)
        val newTrimEnd = (trimEndMs ?: existing.trimEndMs).coerceAtLeast(newTrimStart + 200L)
        val effectiveDuration = (newTrimEnd - newTrimStart).coerceAtLeast(200L)
        val updated = existing.copy(
            startOffsetMs = (startOffsetMs ?: existing.startOffsetMs).coerceAtLeast(0L),
            trimStartMs = newTrimStart,
            trimEndMs = newTrimEnd,
            durationMs = effectiveDuration,
            volume = (volume ?: existing.volume).coerceIn(0f, 1.5f),
            isMuted = isMuted ?: existing.isMuted,
            videoSyncOffsetMs = (videoSyncOffsetMs ?: existing.videoSyncOffsetMs).coerceIn(-5000L, 5000L),
            updatedAt = System.currentTimeMillis()
        )
        timelineDao.upsertClip(updated)
        return Result.success(updated)
    }

    suspend fun deleteTimelineClip(clipId: String) {
        timelineDao.deleteClip(clipId)
    }

    /**
     * Bounces verified on-disk WAV clips from the 5-track timeline into a real stereo PCM WAV master.
     * Refuses honestly if zero real on-disk WAV clips are present; never generates fake audio.
     */
    suspend fun exportMultiTrackTimelineWav(
        projectId: String,
        sceneNumber: Int?,
        outputDisplayName: String
    ): AudioExportOutcome {
        val allClips = timelineDao.getClips(projectId)
            .filter { sceneNumber == null || it.sceneNumber == sceneNumber }
            .filter { AudioTrackType.fromStored(it.trackType) != AudioTrackType.LIP_SYNC_TIMING }

        val mapped = allClips.mapNotNull { clip ->
            val path = clip.sourceAudioPath ?: return@mapNotNull null
            val info = AudioContainerValidator.inspectFile(File(path))
            if (!info.isValidAudioContainer || info.formatLabel != "WAV") return@mapNotNull null
            AudioTimelineClipEntity(
                clipId = clip.clipId,
                projectId = clip.projectId,
                sceneNumber = clip.sceneNumber,
                trackType = clip.trackType,
                assetId = clip.linkedEntityId,
                title = clip.title,
                filePath = path,
                startOffsetMs = (clip.startOffsetMs + clip.videoSyncOffsetMs).coerceAtLeast(0L),
                durationMs = clip.durationMs,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.trimEndMs,
                volume = clip.volume,
                pan = 0f,
                isMuted = clip.isMuted,
                isSolo = false,
                isLooping = false,
                fadeInMs = 50L,
                fadeOutMs = 80L,
                eqLowDb = 0f,
                eqMidDb = 0f,
                eqHighDb = 0f,
                compressionRatio = 1.2f,
                noiseReductionAmount = 0f,
                reverbMix = 0f,
                updatedAt = clip.updatedAt
            )
        }

        if (mapped.isEmpty()) {
            return AudioExportOutcome(
                success = false,
                exportedPathOrUri = null,
                displayLocation = null,
                fileSizeBytes = 0L,
                message = "Export blocked: no unmuted on-disk WAV audio clips exist on this timeline. Import licensed WAV assets or synthesize local TTS first."
            )
        }

        val mixed = dspExportService.mixTimelineClipsToStereoWav(
            projectId = projectId,
            outputFileName = outputDisplayName.ifBlank { "Bikash_AudioMaster_${projectId}.wav" },
            clips = mapped,
            includeLimiterSafeguard = true
        ).getOrElse { err ->
            return AudioExportOutcome(
                success = false,
                exportedPathOrUri = null,
                displayLocation = null,
                fileSizeBytes = 0L,
                message = err.message ?: "Multi-track WAV mix failed."
            )
        }

        return providerManager.gateway.exportVerifiedAudioToDeviceMusic(
            sourceAudioFile = mixed.outputFile,
            displayName = outputDisplayName.ifBlank { "Bikash_AudioMaster_${projectId}" }
        )
    }

    // --- 7 & 9. Paid Cloud Job Preparation, Hard Cost Approval & Polling ---
    suspend fun preparePaidCloudJob(
        jobType: Phase24AudioJobType,
        providerId: String,
        targetEntityId: String,
        sceneNumber: Int
    ): Result<PendingAudioPaidJobRequest> {
        val adapter = providerManager.getAdapter(providerId)
            ?: return Result.failure(IllegalArgumentException("Unknown provider '$providerId'."))
        val availability = adapter.checkAvailability(providerManager.gateway)
        if (availability.status == AudioProviderStatus.API_NOT_CONFIGURED) {
            return Result.failure(
                IllegalStateException("API NOT CONFIGURED: ${availability.statusDetail}")
            )
        }
        val (summary, desc, durSec, charCount) = when (jobType) {
            Phase24AudioJobType.VOICE_SYNTHESIS -> {
                val dlg = dialogueDao.getMappingById(targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Dialogue mapping not found."))
                Quad(
                    "Voice Synthesis (${dlg.characterName}, ${dlg.language})",
                    dlg.dialogueText.take(120),
                    (dlg.durationMs / 1000L).toInt().coerceAtLeast(2),
                    dlg.dialogueText.length
                )
            }
            Phase24AudioJobType.MUSIC_GENERATION -> {
                val plan = musicPlanDao.getPlanById(targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Music plan not found."))
                Quad(
                    "Music Score (${plan.category}, ${plan.durationSeconds}s)",
                    plan.moodPrompt.take(120),
                    plan.durationSeconds,
                    plan.moodPrompt.length
                )
            }
            Phase24AudioJobType.LIP_SYNC_PROCESSING -> {
                val session = lipSyncDao.getSessionById(targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Lip-sync session not found."))
                val voicePath = session.voiceAudioPath
                val videoPath = session.sceneVideoPath
                if (voicePath.isNullOrBlank() || videoPath.isNullOrBlank()) {
                    return Result.failure(
                        IllegalStateException("Both a real voice audio file and a scene video file are required before submitting Lip-Sync.")
                    )
                }
                Quad(
                    "Lip-Sync Render (Scene ${session.sceneNumber} • ${session.characterName})",
                    "Audio: ${File(voicePath).name} | Video: ${File(videoPath).name} | Offset: ${session.avOffsetMs}ms",
                    (session.dialogueDurationMs / 1000L).toInt().coerceAtLeast(3),
                    0
                )
            }
        }
        val cost = adapter.estimateCost(jobType, durSec, charCount)
        return Result.success(
            PendingAudioPaidJobRequest(
                jobType = jobType,
                providerId = providerId,
                targetEntityId = targetEntityId,
                sceneNumber = sceneNumber,
                summaryTitle = summary,
                payloadDescription = desc,
                costEstimate = cost
            )
        )
    }

    suspend fun executeApprovedPaidCloudJob(
        request: PendingAudioPaidJobRequest,
        userApprovedPaid: Boolean
    ): Result<Phase24AudioJobEntity> {
        val now = System.currentTimeMillis()
        if (!userApprovedPaid) {
            return Result.failure(
                IllegalStateException("Paid generation blocked: explicit user cost approval is required.")
            )
        }
        val adapter = providerManager.getAdapter(request.providerId)
            ?: return Result.failure(IllegalArgumentException("Unknown provider '${request.providerId}'."))

        val jobId = "ajob-${UUID.randomUUID().toString().take(10)}"
        val idempotencyKey = "${request.jobType.name}:${request.providerId}:${request.targetEntityId}"
        val outcome: AudioGenerationOutcome = when (request.jobType) {
            Phase24AudioJobType.VOICE_SYNTHESIS -> {
                val dlg = dialogueDao.getMappingById(request.targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Dialogue line not found."))
                val profile = voiceProfileDao.getProfileById(dlg.voiceProfileId)
                adapter.submitVoiceSynthesis(
                    gateway = providerManager.gateway,
                    text = dlg.dialogueText,
                    language = AudioLanguage.fromStored(dlg.language),
                    emotion = VoiceEmotion.fromStored(dlg.emotion),
                    archetype = VoiceCharacterArchetype.fromStored(profile?.archetype),
                    voiceId = profile?.providerVoiceId.orEmpty(),
                    speakingSpeed = profile?.speakingSpeed ?: 1.0f,
                    pitch = profile?.pitch ?: 1.0f,
                    idempotencyKey = idempotencyKey,
                    userApprovedPaid = true
                )
            }
            Phase24AudioJobType.MUSIC_GENERATION -> {
                val plan = musicPlanDao.getPlanById(request.targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Music plan not found."))
                adapter.submitMusicGeneration(
                    gateway = providerManager.gateway,
                    category = CinematicMusicCategory.fromStored(plan.category),
                    durationSeconds = plan.durationSeconds,
                    intensity = plan.intensity,
                    tempoBpm = plan.tempoBpm,
                    moodPrompt = plan.moodPrompt,
                    idempotencyKey = idempotencyKey,
                    userApprovedPaid = true
                )
            }
            Phase24AudioJobType.LIP_SYNC_PROCESSING -> {
                val session = lipSyncDao.getSessionById(request.targetEntityId)
                    ?: return Result.failure(IllegalArgumentException("Lip-sync session not found."))
                adapter.submitLipSyncJob(
                    gateway = providerManager.gateway,
                    sceneNumber = session.sceneNumber,
                    characterName = session.characterName,
                    voiceAudioPath = session.voiceAudioPath.orEmpty(),
                    sceneVideoPath = session.sceneVideoPath.orEmpty(),
                    dialogueStartMs = session.dialogueStartMs,
                    avOffsetMs = session.avOffsetMs,
                    idempotencyKey = idempotencyKey,
                    userApprovedPaid = true
                )
            }
        }

        return when (outcome) {
            is AudioGenerationOutcome.Failed -> {
                val jobStatus = if (outcome.status == AudioProviderStatus.API_NOT_CONFIGURED) {
                    Phase24JobStatus.BLOCKED_UNCONFIGURED
                } else {
                    Phase24JobStatus.FAILED
                }
                val job = Phase24AudioJobEntity(
                    jobId = jobId,
                    projectId = resolveProjectId(request),
                    sceneNumber = request.sceneNumber,
                    jobType = request.jobType.name,
                    providerId = request.providerId,
                    targetEntityId = request.targetEntityId,
                    providerJobId = null,
                    userApprovedPaid = true,
                    estimatedCostUsd = request.costEstimate.estimatedCostUsd,
                    status = jobStatus.name,
                    outputFilePath = null,
                    statusMessage = outcome.status.displayLabel,
                    errorMessage = outcome.message,
                    createdAt = now,
                    updatedAt = now
                )
                audioJobDao.upsertJob(job)
                if (request.jobType == Phase24AudioJobType.LIP_SYNC_PROCESSING) {
                    lipSyncDao.getSessionById(request.targetEntityId)?.let { session ->
                        val nextLsStatus = if (outcome.status == AudioProviderStatus.API_NOT_CONFIGURED) {
                            LipSyncStatus.AWAITING_PROVIDER_CONFIG
                        } else {
                            LipSyncStatus.FAILED
                        }
                        lipSyncDao.upsertSession(
                            session.copy(
                                status = nextLsStatus.name,
                                statusDetail = outcome.message,
                                updatedAt = now
                            )
                        )
                    }
                }
                Result.failure(IllegalStateException(outcome.message))
            }
            is AudioGenerationOutcome.Submitted -> {
                val projectId = resolveProjectId(request)
                var finalOutputPath: String? = null
                var finalStatus = Phase24JobStatus.QUEUED
                var finalMsg = outcome.statusMessage

                if (!outcome.remoteOutputUrl.isNullOrBlank()) {
                    if (request.jobType == Phase24AudioJobType.LIP_SYNC_PROCESSING) {
                        val downloaded = providerManager.gateway.downloadVerifiedLipSyncMp4(
                            remoteVideoUrl = outcome.remoteOutputUrl,
                            projectId = projectId,
                            sessionId = request.targetEntityId
                        )
                        if (downloaded.isSuccess) {
                            finalOutputPath = downloaded.getOrThrow().absolutePath
                            finalStatus = Phase24JobStatus.COMPLETED
                            finalMsg = "Verified lip-sync MP4 downloaded."
                        } else {
                            finalStatus = Phase24JobStatus.FAILED
                            finalMsg = downloaded.exceptionOrNull()?.message ?: "Lip-sync MP4 verification failed."
                        }
                    } else {
                        val downloaded = providerManager.gateway.downloadVerifiedAudio(
                            remoteAudioUrl = outcome.remoteOutputUrl,
                            projectId = projectId,
                            assetId = request.targetEntityId
                        )
                        if (downloaded.isSuccess) {
                            finalOutputPath = downloaded.getOrThrow().localFile.absolutePath
                            finalStatus = Phase24JobStatus.COMPLETED
                            finalMsg = "Verified cloud audio downloaded (${downloaded.getOrThrow().formatLabel})."
                        } else {
                            finalStatus = Phase24JobStatus.FAILED
                            finalMsg = downloaded.exceptionOrNull()?.message ?: "Audio verification failed."
                        }
                    }
                }

                val job = Phase24AudioJobEntity(
                    jobId = jobId,
                    projectId = projectId,
                    sceneNumber = request.sceneNumber,
                    jobType = request.jobType.name,
                    providerId = request.providerId,
                    targetEntityId = request.targetEntityId,
                    providerJobId = outcome.providerJobId,
                    userApprovedPaid = true,
                    estimatedCostUsd = request.costEstimate.estimatedCostUsd,
                    status = finalStatus.name,
                    outputFilePath = finalOutputPath,
                    statusMessage = finalMsg,
                    errorMessage = if (finalStatus == Phase24JobStatus.FAILED) finalMsg else null,
                    createdAt = now,
                    updatedAt = now
                )
                audioJobDao.upsertJob(job)
                applyJobStateToTargetEntity(job, finalOutputPath)
                Result.success(job)
            }
            is AudioGenerationOutcome.CompletedDirectAudio -> {
                val projectId = resolveProjectId(request)
                val outDir = File(context.filesDir, "phase24_audio/$projectId").apply { mkdirs() }
                val ext = when {
                    outcome.formatLabel.contains("MP3", ignoreCase = true) -> "mp3"
                    outcome.formatLabel.contains("OGG", ignoreCase = true) -> "ogg"
                    outcome.formatLabel.contains("FLAC", ignoreCase = true) -> "flac"
                    else -> "wav"
                }
                val outFile = File(outDir, "direct_${request.targetEntityId.take(24)}_${jobId.takeLast(6)}.$ext")
                outFile.writeBytes(outcome.audioBytes)
                val validation = AudioContainerValidator.inspectFile(outFile)
                val verifiedPath = if (validation.isValidAudioContainer) outFile.absolutePath else null
                if (!validation.isValidAudioContainer) {
                    runCatching { outFile.delete() }
                }
                val finalStatus = if (verifiedPath != null) Phase24JobStatus.COMPLETED else Phase24JobStatus.FAILED
                val finalMessage = if (verifiedPath != null) {
                    "${outcome.statusMessage} Saved & verified (${validation.formatLabel})."
                } else {
                    "Direct audio failed container verification: ${validation.detail}"
                }
                val job = Phase24AudioJobEntity(
                    jobId = jobId,
                    projectId = projectId,
                    sceneNumber = request.sceneNumber,
                    jobType = request.jobType.name,
                    providerId = outcome.providerId,
                    targetEntityId = request.targetEntityId,
                    providerJobId = "direct-$jobId",
                    userApprovedPaid = true,
                    estimatedCostUsd = request.costEstimate.estimatedCostUsd,
                    status = finalStatus.name,
                    outputFilePath = verifiedPath,
                    statusMessage = finalMessage,
                    errorMessage = if (verifiedPath == null) finalMessage else null,
                    createdAt = now,
                    updatedAt = now
                )
                audioJobDao.upsertJob(job)
                applyJobStateToTargetEntity(job, verifiedPath)
                if (verifiedPath != null) {
                    Result.success(job)
                } else {
                    Result.failure(IllegalStateException(finalMessage))
                }
            }
        }
    }

    suspend fun pollAudioJob(jobId: String): Result<Phase24AudioJobEntity> {
        val job = audioJobDao.getJobById(jobId)
            ?: return Result.failure(IllegalArgumentException("Audio job not found."))
        val providerJobId = job.providerJobId
            ?: return Result.failure(IllegalStateException("Job has no remote provider job ID to poll."))
        val adapter = providerManager.getAdapter(job.providerId)
            ?: return Result.failure(IllegalArgumentException("Unknown provider '${job.providerId}'."))

        val now = System.currentTimeMillis()
        return when (val poll = adapter.pollJob(providerManager.gateway, providerJobId)) {
            is AudioJobPollOutcome.InProgress -> {
                val updated = job.copy(
                    status = Phase24JobStatus.PROCESSING.name,
                    statusMessage = poll.message,
                    updatedAt = now
                )
                audioJobDao.upsertJob(updated)
                applyJobStateToTargetEntity(updated, null)
                Result.success(updated)
            }
            is AudioJobPollOutcome.Failed -> {
                val updated = job.copy(
                    status = Phase24JobStatus.FAILED.name,
                    statusMessage = poll.status.displayLabel,
                    errorMessage = poll.message,
                    updatedAt = now
                )
                audioJobDao.upsertJob(updated)
                applyJobStateToTargetEntity(updated, null)
                Result.failure(IllegalStateException(poll.message))
            }
            is AudioJobPollOutcome.Completed -> {
                val jobType = Phase24AudioJobType.valueOf(job.jobType)
                val downloadedPath = if (jobType == Phase24AudioJobType.LIP_SYNC_PROCESSING) {
                    providerManager.gateway.downloadVerifiedLipSyncMp4(
                        remoteVideoUrl = poll.remoteOutputUrl,
                        projectId = job.projectId,
                        sessionId = job.targetEntityId
                    ).getOrElse { err ->
                        val failed = job.copy(
                            status = Phase24JobStatus.FAILED.name,
                            errorMessage = err.message,
                            statusMessage = "Downloaded MP4 failed verification",
                            updatedAt = now
                        )
                        audioJobDao.upsertJob(failed)
                        applyJobStateToTargetEntity(failed, null)
                        return Result.failure(err)
                    }.absolutePath
                } else {
                    providerManager.gateway.downloadVerifiedAudio(
                        remoteAudioUrl = poll.remoteOutputUrl,
                        projectId = job.projectId,
                        assetId = job.targetEntityId
                    ).getOrElse { err ->
                        val failed = job.copy(
                            status = Phase24JobStatus.FAILED.name,
                            errorMessage = err.message,
                            statusMessage = "Downloaded audio failed verification",
                            updatedAt = now
                        )
                        audioJobDao.upsertJob(failed)
                        applyJobStateToTargetEntity(failed, null)
                        return Result.failure(err)
                    }.localFile.absolutePath
                }

                val completed = job.copy(
                    status = Phase24JobStatus.COMPLETED.name,
                    outputFilePath = downloadedPath,
                    statusMessage = poll.message,
                    errorMessage = null,
                    updatedAt = now
                )
                audioJobDao.upsertJob(completed)
                applyJobStateToTargetEntity(completed, downloadedPath)
                Result.success(completed)
            }
        }
    }

    private suspend fun applyJobStateToTargetEntity(job: Phase24AudioJobEntity, verifiedPath: String?) {
        val now = System.currentTimeMillis()
        when (Phase24AudioJobType.valueOf(job.jobType)) {
            Phase24AudioJobType.VOICE_SYNTHESIS -> {
                dialogueDao.getMappingById(job.targetEntityId)?.let { dlg ->
                    val status = when {
                        verifiedPath != null -> "CLOUD_VERIFIED"
                        job.status == Phase24JobStatus.FAILED.name -> "FAILED"
                        else -> dlg.audioStatus
                    }
                    dialogueDao.upsertMapping(
                        dlg.copy(
                            audioFilePath = verifiedPath ?: dlg.audioFilePath,
                            audioProviderId = job.providerId,
                            audioStatus = status,
                            updatedAt = now
                        )
                    )
                }
            }
            Phase24AudioJobType.MUSIC_GENERATION -> {
                musicPlanDao.getPlanById(job.targetEntityId)?.let { plan ->
                    val status = when {
                        verifiedPath != null -> "GENERATED_VERIFIED"
                        job.status == Phase24JobStatus.FAILED.name -> "FAILED"
                        else -> plan.status
                    }
                    musicPlanDao.upsertPlan(
                        plan.copy(
                            audioFilePath = verifiedPath ?: plan.audioFilePath,
                            status = status,
                            updatedAt = now
                        )
                    )
                }
            }
            Phase24AudioJobType.LIP_SYNC_PROCESSING -> {
                lipSyncDao.getSessionById(job.targetEntityId)?.let { session ->
                    val lsStatus = when {
                        verifiedPath != null -> LipSyncStatus.COMPLETED_VERIFIED
                        job.status == Phase24JobStatus.QUEUED.name -> LipSyncStatus.QUEUED
                        job.status == Phase24JobStatus.PROCESSING.name -> LipSyncStatus.PROCESSING
                        job.status == Phase24JobStatus.FAILED.name -> LipSyncStatus.FAILED
                        else -> LipSyncStatus.fromStored(session.status)
                    }
                    lipSyncDao.upsertSession(
                        session.copy(
                            providerJobId = job.providerJobId ?: session.providerJobId,
                            status = lsStatus.name,
                            outputVideoPath = verifiedPath ?: session.outputVideoPath,
                            statusDetail = job.errorMessage ?: job.statusMessage,
                            userApprovedPaid = job.userApprovedPaid,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    private suspend fun resolveProjectId(request: PendingAudioPaidJobRequest): String {
        return when (request.jobType) {
            Phase24AudioJobType.VOICE_SYNTHESIS -> dialogueDao.getMappingById(request.targetEntityId)?.projectId
            Phase24AudioJobType.MUSIC_GENERATION -> musicPlanDao.getPlanById(request.targetEntityId)?.projectId
            Phase24AudioJobType.LIP_SYNC_PROCESSING -> lipSyncDao.getSessionById(request.targetEntityId)?.projectId
        } ?: "proj-mayaavi-01"
    }

    // --- 8. Full Movie Workflow Integration (Screenplay + Breakdown + Character DNA + Dialogue + Video + Editor + Render) ---
    suspend fun buildSceneAudioProductionPlans(projectId: String): List<SceneAudioProductionPlanItem> {
        val screenplayScenes = database.screenplayDao().getScenesDirect(projectId)
        val breakdowns = database.sceneProductionBreakdownDao().getBreakdownsDirect(projectId)
        val supremeChars = database.supremeCharacterProfileDao().getProfiles(projectId)
        val baseChars = database.characterDnaDao().getCharactersDirect(projectId)
        val voiceProfiles = voiceProfileDao.getProfiles(projectId)
        val dialogueMappings = dialogueDao.getMappings(projectId)
        val legacyDialogues = database.dialogueLineItemDao().getLinesForProject(projectId)
        val musicPlans = musicPlanDao.getPlans(projectId)
        val soundCues = soundCueDao.getCues(projectId)
        val videoAssets = database.videoAssetVaultDao().getAssetsForProject(projectId)
        val lipSyncSessions = lipSyncDao.getSessions(projectId)
        val timelineClips = timelineDao.getClips(projectId)
        val editorMeta = database.phase19ClipMetadataDao().getForProject(projectId)
        val renderJobs = database.masterRenderJobDao().getForProject(projectId)

        val sceneNumbers = linkedSetOf<Int>().apply {
            screenplayScenes.forEach { add(it.sceneNumber) }
            breakdowns.forEach { add(it.sceneNumber) }
            dialogueMappings.forEach { add(it.sceneNumber) }
            musicPlans.forEach { add(it.sceneNumber) }
            soundCues.forEach { add(it.sceneNumber) }
            videoAssets.mapNotNull { it.sceneNumber }.forEach { add(it) }
            if (isEmpty()) add(1)
        }.sorted()

        val totalCharacters = maxOf(supremeChars.size, baseChars.size, voiceProfiles.size)
        val approvedVoiceCount = voiceProfiles.count { it.isApproved }

        return sceneNumbers.map { sceneNum ->
            val sp = screenplayScenes.firstOrNull { it.sceneNumber == sceneNum }
            val bd = breakdowns.firstOrNull { it.sceneNumber == sceneNum }
            val sceneDlgs = dialogueMappings.filter { it.sceneNumber == sceneNum }
            val legacySceneDlgs = legacyDialogues.filter { it.sceneNumber == sceneNum }
            val realDlgCount = sceneDlgs.count {
                val p = it.audioFilePath
                !p.isNullOrBlank() && File(p).exists()
            }
            val sceneMusic = musicPlans.firstOrNull { it.sceneNumber == sceneNum }
            val musicPath = sceneMusic?.audioFilePath
            val musicReady = !musicPath.isNullOrBlank() && File(musicPath).exists()
            val sceneSfx = soundCues.filter { it.sceneNumber == sceneNum }
            val verifiedSfxCount = sceneSfx.count {
                val p = it.importedAudioPath
                !p.isNullOrBlank() && File(p).exists()
            }
            val sceneVideo = videoAssets.firstOrNull { it.sceneNumber == sceneNum && it.approvalStatus == "APPROVED" }
                ?: videoAssets.firstOrNull { it.sceneNumber == sceneNum }
            val sceneLipSync = lipSyncSessions.firstOrNull { it.sceneNumber == sceneNum }
            val lsStatus = sceneLipSync?.let { LipSyncStatus.fromStored(it.status) } ?: LipSyncStatus.AWAITING_PROVIDER_CONFIG
            val sceneTimelineCount = timelineClips.count { it.sceneNumber == sceneNum }
            val editorLinked = editorMeta.any { it.sceneNumber == sceneNum } || (sceneVideo?.isAddedToTimeline == true)
            val renderReady = renderJobs.isNotEmpty() || (realDlgCount > 0 && sceneTimelineCount > 0)

            val summary = buildString {
                append("Voices: $approvedVoiceCount/$totalCharacters approved")
                append(" • Dialogue audio: $realDlgCount/${maxOf(sceneDlgs.size, legacySceneDlgs.size)}")
                append(" • Music: ${sceneMusic?.category ?: "Unplanned"}")
                append(" • SFX: $verifiedSfxCount/${sceneSfx.size} verified")
                append(" • Lip-Sync: ${lsStatus.displayLabel}")
            }

            SceneAudioProductionPlanItem(
                projectId = projectId,
                sceneNumber = sceneNum,
                sceneTitle = sp?.sceneTitle ?: bd?.sceneHeading ?: "Scene $sceneNum",
                screenplayLocation = sp?.location ?: bd?.location ?: "Unassigned Location",
                characterCount = totalCharacters,
                approvedVoiceProfilesCount = approvedVoiceCount,
                dialogueLinesCount = maxOf(sceneDlgs.size, legacySceneDlgs.size),
                dialogueWithRealAudioCount = realDlgCount,
                musicPlanCategory = sceneMusic?.category,
                musicAudioReady = musicReady,
                soundCuesCount = sceneSfx.size,
                verifiedSoundAssetsCount = verifiedSfxCount,
                linkedVideoAssetId = sceneVideo?.assetId,
                linkedVideoTitle = sceneVideo?.title,
                lipSyncStatus = lsStatus,
                timelineClipCount = sceneTimelineCount,
                editorLinked = editorLinked,
                renderReady = renderReady,
                readinessSummary = summary
            )
        }
    }

    /**
     * Auto-prepares local audio production plans for every scene from Character DNA, Screenplay & Video Vault
     * WITHOUT making any paid API calls or fabricating fake audio files.
     */
    suspend fun prepareSceneAudioPlansFromMovieWorkflow(projectId: String): Int {
        val supremeChars = database.supremeCharacterProfileDao().getProfiles(projectId)
        val baseChars = database.characterDnaDao().getCharactersDirect(projectId)
        val existingProfiles = voiceProfileDao.getProfiles(projectId).associateBy { it.characterId }

        // Ensure every Character DNA entry has a reusable Voice Profile
        supremeChars.forEach { ch ->
            if (ch.characterId !in existingProfiles) {
                val archetype = when {
                    ch.role.contains("heroine", true) || ch.role.contains("female", true) -> VoiceCharacterArchetype.HEROINE
                    ch.role.contains("villain", true) || ch.role.contains("antagonist", true) -> VoiceCharacterArchetype.VILLAIN
                    ch.role.contains("hero", true) || ch.role.contains("protagonist", true) -> VoiceCharacterArchetype.HERO
                    else -> VoiceCharacterArchetype.SUPPORTING
                }
                saveOrUpdateVoiceProfile(
                    projectId = projectId,
                    characterId = ch.characterId,
                    characterName = ch.characterName,
                    archetype = archetype,
                    language = AudioLanguage.HINDI,
                    defaultEmotion = VoiceEmotion.SERIOUS,
                    pitch = archetype.defaultPitch,
                    speakingSpeed = archetype.defaultSpeed,
                    timbreDescription = ch.voiceDescription.ifBlank { archetype.defaultTimbreHint },
                    preferredProviderId = GoogleFirebaseAiAudioAdapter.PROVIDER_ID,
                    changeNote = "Auto-imported from Phase 14 Character DNA"
                )
            }
        }
        baseChars.forEach { ch ->
            if (ch.characterId !in existingProfiles && voiceProfileDao.getProfileForCharacter(projectId, ch.characterId) == null) {
                saveOrUpdateVoiceProfile(
                    projectId = projectId,
                    characterId = ch.characterId,
                    characterName = ch.name,
                    archetype = VoiceCharacterArchetype.SUPPORTING,
                    language = AudioLanguage.HINDI,
                    defaultEmotion = VoiceEmotion.SERIOUS,
                    pitch = 1.0f,
                    speakingSpeed = 1.0f,
                    timbreDescription = ch.voiceDescription.ifBlank { ch.personality },
                    preferredProviderId = GoogleFirebaseAiAudioAdapter.PROVIDER_ID,
                    changeNote = "Auto-imported from Character DNA"
                )
            }
        }

        // Ensure each screenplay scene has a music plan and an ambient sound cue slot
        val scenes = database.screenplayDao().getScenesDirect(projectId)
        val existingPlans = musicPlanDao.getPlans(projectId).map { it.sceneNumber }.toSet()
        val existingCues = soundCueDao.getCues(projectId).map { it.sceneNumber }.toSet()
        var createdPlans = 0

        val targetScenes = if (scenes.isNotEmpty()) scenes.map { it.sceneNumber to it.sceneTitle } else listOf(1 to "Scene 1")
        targetScenes.forEach { (sceneNum, sceneTitle) ->
            if (sceneNum !in existingPlans) {
                saveSceneMusicPlan(
                    projectId = projectId,
                    sceneNumber = sceneNum,
                    title = "$sceneTitle — BGM Plan",
                    category = CinematicMusicCategory.EMOTIONAL,
                    durationSeconds = 30,
                    intensity = 0.65f,
                    tempoBpm = CinematicMusicCategory.EMOTIONAL.defaultBpm,
                    moodPrompt = "Cinematic background score planned for $sceneTitle",
                    instrumentationNotes = CinematicMusicCategory.EMOTIONAL.instrumentationHint
                )
                createdPlans++
            }
            if (sceneNum !in existingCues) {
                saveSoundDesignCue(
                    projectId = projectId,
                    sceneNumber = sceneNum,
                    category = SoundEffectCategory.ENVIRONMENT,
                    title = "$sceneTitle — Room Ambience",
                    isAmbience = true,
                    placementStartMs = 0L,
                    durationMs = 15_000L,
                    volume = 0.55f
                )
            }
        }
        return createdPlans
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
