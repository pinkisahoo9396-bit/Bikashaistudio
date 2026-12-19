package com.example.music17

import android.content.Context
import android.media.MediaFormat
import com.example.data.local.*
import com.example.editor.CinematicTransition
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.voice16.AudioQcDecisionStatus
import com.example.voice16.RealAudioSynthesisAndQcService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.abs

/**
 * Coordinates Phase 17 Modules 7, 8, 9, 11, 12, 13, 14 & 15:
 * - Multi-Track Audio Timeline Editor (8 tracks + trim/split/move/volume/fade/loop/mute/solo + versions)
 * - Supreme Non-Destructive Audio Mixing Engine (EQ/Compression/Reverb/Noise Gate/Pan/Loudness/Clipping)
 * - 12-Step Automatic Scene Audio Director (preserves approved audio until user approves)
 * - Audio Quality Control distinguishing Automated Measurements vs Subjective AI Notes
 * - Centralized Audio Library (search/filter/preview/versions/confirm-delete)
 * - Audio Export (WAV, M4A/AAC via MediaCodec, honest MP3 encoder inspection)
 * - Centralized Audio Provider Manager with real diagnostic tests
 */
class AudioTimelineMixAndQcEngine(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val musicEngine: MusicAndSoundDesignEngine,
    private val dspService: AudioDspAndExportService
) {
    private val assetDao = database.audioCompositionAssetDao()
    private val clipDao = database.audioTimelineClipDao()
    private val versionDao = database.audioTimelineVersionDao()
    private val scenePlanDao = database.sceneAudioDirectorPlanDao()
    private val providerStatusDao = database.audioProviderStatusRecordDao()
    private val exportDao = database.audioMixExportRecordDao()

    // ─── MODULE 7: Advanced Audio Timeline Editor ──────────────────────────────

    suspend fun addAssetClipToTimeline(
        projectId: String,
        sceneNumber: Int?,
        track: Phase17AudioTrack,
        asset: AudioCompositionAssetEntity,
        startOffsetMs: Long,
        includeNarrationExplicitlyApproved: Boolean = false
    ): Result<AudioTimelineClipEntity> = withContext(Dispatchers.IO) {
        if (track == Phase17AudioTrack.NARRATION && !includeNarrationExplicitlyApproved) {
            return@withContext Result.failure(
                IllegalStateException("Narration track requires explicit 'Include Narration' user opt-in.")
            )
        }
        val clip = AudioTimelineClipEntity(
            clipId = "tclip-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            sceneNumber = sceneNumber ?: asset.sceneNumber,
            trackType = track.name,
            assetId = asset.assetId,
            title = asset.title,
            filePath = asset.filePath,
            language = asset.language,
            startOffsetMs = startOffsetMs.coerceAtLeast(0L),
            durationMs = asset.durationMs.coerceAtLeast(500L),
            trimStartMs = 0L,
            trimEndMs = asset.durationMs.coerceAtLeast(500L),
            volume = if (track == Phase17AudioTrack.BACKGROUND_MUSIC) 0.55f else 0.90f
        )
        clipDao.upsertClip(clip)
        syncPhase17ClipsIntoUnifiedEditorTimeline(projectId)
        Result.success(clip)
    }

    suspend fun syncPhase16DialoguesIntoTimeline(projectId: String): Int = withContext(Dispatchers.IO) {
        val lines = database.dialogueLineItemDao().getLinesForProject(projectId)
        val existing = clipDao.getClipsForProject(projectId).associateBy { it.assetId }
        var addedOrUpdated = 0
        lines.forEach { line ->
            val key = "p16-${line.lineId}"
            val clip = AudioTimelineClipEntity(
                clipId = existing[key]?.clipId ?: "tclip-dlg-${line.lineId.take(10)}",
                projectId = projectId,
                sceneNumber = line.sceneNumber,
                trackType = Phase17AudioTrack.DIALOGUE.name,
                assetId = key,
                title = "${line.characterName} (${line.language}): ${line.primaryText.take(28)}",
                filePath = line.audioFileUri,
                language = line.language,
                startOffsetMs = line.startTimeMs,
                durationMs = line.durationMs.coerceAtLeast(800L),
                trimStartMs = 0L,
                trimEndMs = line.durationMs.coerceAtLeast(800L),
                volume = 1.0f,
                fadeInMs = 60L,
                fadeOutMs = 120L,
                isApproved = line.approvalStatus == "APPROVED"
            )
            clipDao.upsertClip(clip)
            addedOrUpdated++
        }
        syncPhase17ClipsIntoUnifiedEditorTimeline(projectId)
        addedOrUpdated
    }

    suspend fun removeTimelineClip(clipId: String) = withContext(Dispatchers.IO) {
        val existing = clipDao.getClipById(clipId) ?: return@withContext
        clipDao.deleteClip(clipId)
        syncPhase17ClipsIntoUnifiedEditorTimeline(existing.projectId)
    }

    suspend fun trimTimelineClip(clipId: String, trimStartMs: Long, trimEndMs: Long): Result<AudioTimelineClipEntity> =
        withContext(Dispatchers.IO) {
            val clip = clipDao.getClipById(clipId)
                ?: return@withContext Result.failure(IllegalArgumentException("Timeline clip '$clipId' not found."))
            val safeStart = trimStartMs.coerceAtLeast(0L)
            val safeEnd = trimEndMs.coerceAtLeast(safeStart + 300L)
            val updated = clip.copy(
                trimStartMs = safeStart,
                trimEndMs = safeEnd,
                durationMs = safeEnd - safeStart,
                versionNumber = clip.versionNumber + 1,
                updatedAt = System.currentTimeMillis()
            )
            clipDao.upsertClip(updated)
            syncPhase17ClipsIntoUnifiedEditorTimeline(clip.projectId)
            Result.success(updated)
        }

    suspend fun splitTimelineClip(clipId: String, splitRelativeMs: Long): Result<Pair<AudioTimelineClipEntity, AudioTimelineClipEntity>> =
        withContext(Dispatchers.IO) {
            val clip = clipDao.getClipById(clipId)
                ?: return@withContext Result.failure(IllegalArgumentException("Timeline clip '$clipId' not found."))
            if (splitRelativeMs <= 250L || splitRelativeMs >= clip.durationMs - 250L) {
                return@withContext Result.failure(IllegalArgumentException("Split point must leave >=250ms in both halves."))
            }
            val firstHalf = clip.copy(
                durationMs = splitRelativeMs,
                trimEndMs = clip.trimStartMs + splitRelativeMs,
                versionNumber = clip.versionNumber + 1,
                updatedAt = System.currentTimeMillis()
            )
            val secondHalf = clip.copy(
                clipId = "tclip-split-${UUID.randomUUID().toString().take(8)}",
                title = "${clip.title} (Part 2)",
                startOffsetMs = clip.startOffsetMs + splitRelativeMs,
                durationMs = clip.durationMs - splitRelativeMs,
                trimStartMs = clip.trimStartMs + splitRelativeMs,
                trimEndMs = clip.trimStartMs + clip.durationMs,
                versionNumber = 1,
                updatedAt = System.currentTimeMillis()
            )
            clipDao.upsertClip(firstHalf)
            clipDao.upsertClip(secondHalf)
            syncPhase17ClipsIntoUnifiedEditorTimeline(clip.projectId)
            Result.success(firstHalf to secondHalf)
        }

    suspend fun moveTimelineClip(clipId: String, newStartOffsetMs: Long): Result<AudioTimelineClipEntity> =
        withContext(Dispatchers.IO) {
            val clip = clipDao.getClipById(clipId)
                ?: return@withContext Result.failure(IllegalArgumentException("Clip not found."))
            val updated = clip.copy(
                startOffsetMs = newStartOffsetMs.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis()
            )
            clipDao.upsertClip(updated)
            syncPhase17ClipsIntoUnifiedEditorTimeline(clip.projectId)
            Result.success(updated)
        }

    suspend fun updateClipMixAndTransport(
        clipId: String,
        volume: Float? = null,
        pan: Float? = null,
        fadeInMs: Long? = null,
        fadeOutMs: Long? = null,
        isLooping: Boolean? = null,
        isMuted: Boolean? = null,
        isSolo: Boolean? = null,
        eqLowDb: Float? = null,
        eqMidDb: Float? = null,
        eqHighDb: Float? = null,
        compressionRatio: Float? = null,
        reverbMix: Float? = null,
        noiseReductionAmount: Float? = null
    ): Result<AudioTimelineClipEntity> = withContext(Dispatchers.IO) {
        val clip = clipDao.getClipById(clipId)
            ?: return@withContext Result.failure(IllegalArgumentException("Clip not found."))
        val updated = clip.copy(
            volume = (volume ?: clip.volume).coerceIn(0f, 1.5f),
            pan = (pan ?: clip.pan).coerceIn(-1f, 1f),
            fadeInMs = (fadeInMs ?: clip.fadeInMs).coerceIn(0L, 10_000L),
            fadeOutMs = (fadeOutMs ?: clip.fadeOutMs).coerceIn(0L, 10_000L),
            isLooping = isLooping ?: clip.isLooping,
            isMuted = isMuted ?: clip.isMuted,
            isSolo = isSolo ?: clip.isSolo,
            eqLowDb = (eqLowDb ?: clip.eqLowDb).coerceIn(-12f, 12f),
            eqMidDb = (eqMidDb ?: clip.eqMidDb).coerceIn(-12f, 12f),
            eqHighDb = (eqHighDb ?: clip.eqHighDb).coerceIn(-12f, 12f),
            compressionRatio = (compressionRatio ?: clip.compressionRatio).coerceIn(1f, 8f),
            reverbMix = (reverbMix ?: clip.reverbMix).coerceIn(0f, 0.85f),
            noiseReductionAmount = (noiseReductionAmount ?: clip.noiseReductionAmount).coerceIn(0f, 1f),
            updatedAt = System.currentTimeMillis()
        )
        clipDao.upsertClip(updated)
        syncPhase17ClipsIntoUnifiedEditorTimeline(clip.projectId)
        Result.success(updated)
    }

    // ─── MODULE 8: Non-Destructive Audio Mixing Engine ─────────────────────────

    suspend fun renderAndSaveApprovedMixVersion(
        projectId: String,
        sceneNumber: Int?,
        label: String,
        approveMix: Boolean = true,
        includeLimiter: Boolean = true
    ): AudioMixResult = withContext(Dispatchers.IO) {
        val allClips = if (sceneNumber != null) {
            clipDao.getClipsForScene(projectId, sceneNumber)
        } else {
            clipDao.getClipsForProject(projectId)
        }
        val prevVersions = versionDao.getVersionsForProject(projectId)
        val nextVer = (prevVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1

        val fileName = "ADYA_MIX_${projectId}_${sceneNumber ?: "MASTER"}_v$nextVer.wav"
        val mixRes = dspService.mixTimelineClipsToStereoWav(
            projectId = projectId,
            outputFileName = fileName,
            clips = allClips,
            includeLimiterSafeguard = includeLimiter
        ).getOrElse { err ->
            return@withContext AudioMixResult(
                success = false,
                message = err.message ?: "Mixing failed."
            )
        }

        // Save mixed output as its own FINAL_MIX asset — original track assets remain untouched!
        val mixAsset = AudioCompositionAssetEntity(
            assetId = "mix-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            sceneNumber = sceneNumber,
            category = "FINAL_MIX",
            subCategory = "Stereo Master Mix",
            title = "${label.ifBlank { "Mix Master" }} v$nextVer",
            promptOrDescription = "Non-destructive mix of ${mixRes.tracksMixedCount} stem(s) | LUFS=${"%.1f".format(mixRes.loudnessLufs)}",
            genre = "Cinema Mix",
            atmosphere = "Mastered",
            language = "Multi",
            culturalInfluence = "24-bit/16-bit Stereo Mix Bus",
            instruments = "Mixed Dialogue + BGM + SFX + Ambience",
            tempoBpm = 0,
            intensityLevel = 1.0f,
            durationMs = mixRes.durationMs,
            format = "WAV",
            filePath = mixRes.outputFile.absolutePath,
            fileSizeBytes = mixRes.fileSizeBytes,
            providerId = "local-dsp-synth",
            providerStatus = "LOCAL_PCM_SYNTH",
            licenseType = "ORIGINAL_PROCEDURAL_ROYALTY_FREE",
            versionNumber = nextVer,
            isApproved = approveMix,
            isOriginalPreserved = true
        )
        assetDao.upsertAsset(mixAsset)

        val clipsSnapshot = JSONArray().apply {
            allClips.forEach { c ->
                put(JSONObject().apply {
                    put("clipId", c.clipId)
                    put("track", c.trackType)
                    put("vol", c.volume)
                    put("pan", c.pan)
                    put("startMs", c.startOffsetMs)
                })
            }
        }.toString()

        val verEntity = AudioTimelineVersionEntity(
            versionId = "tver-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            sceneNumber = sceneNumber,
            versionNumber = nextVer,
            snapshotLabel = label.ifBlank { "Mix v$nextVer" },
            clipsSnapshotJson = clipsSnapshot,
            mixParametersJson = "{\"limiter\":$includeLimiter,\"tracksMixed\":${mixRes.tracksMixedCount}}",
            mixedOutputAssetId = mixAsset.assetId,
            mixedOutputPath = mixRes.outputFile.absolutePath,
            measuredLoudnessLufs = mixRes.loudnessLufs,
            measuredPeakAmplitude = mixRes.peakAmplitude,
            clippingDetected = mixRes.clippingDetected,
            isApproved = approveMix
        )
        versionDao.upsertVersion(verEntity)

        AudioMixResult(
            success = true,
            versionEntity = verEntity,
            outputAsset = mixAsset,
            measuredLoudnessLufs = mixRes.loudnessLufs,
            measuredPeakAmplitude = mixRes.peakAmplitude,
            clippingDetected = mixRes.clippingDetected,
            message = "Saved non-destructive mix v$nextVer (${mixRes.tracksMixedCount} stems, ${"%.1f".format(mixRes.loudnessLufs)} LUFS)."
        )
    }

    // ─── MODULE 9: 12-Step Automatic Scene Audio Director ──────────────────────

    suspend fun runAutomaticSceneAudioDirector(
        projectId: String,
        sceneNumber: Int,
        userApprovedPlacementAndGeneration: Boolean,
        language: String = "Hindi",
        includeNarration: Boolean = false
    ): Result<SceneAudioDirectorPlanEntity> = withContext(Dispatchers.IO) {
        val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNumber }
            ?: return@withContext Result.failure(IllegalArgumentException("Screenplay Scene #$sceneNumber not found."))

        // Steps 1–5: Analyze scene description, emotion, actions, environment, dialogue sections
        val existingApproved = clipDao.getClipsForScene(projectId, sceneNumber).any { it.isApproved }
        val dialogues = database.dialogueLineItemDao().getLinesForScene(projectId, sceneNumber)
        val envPreset = musicEngine.recommendEnvironmentFromScene(scene)
        val emotionLower = "${scene.emotionalDirection} ${scene.actionDescription}".lowercase()
        val bgmTheme = when {
            emotionLower.contains("romance") || emotionLower.contains("love") -> BgmThemePreset.ROMANTIC_THEME
            emotionLower.contains("villain") || emotionLower.contains("threat") -> BgmThemePreset.VILLAIN_THEME
            emotionLower.contains("battle") || emotionLower.contains("fight") || emotionLower.contains("chase") -> BgmThemePreset.ACTION_THEME
            emotionLower.contains("sad") || emotionLower.contains("grief") -> BgmThemePreset.EMOTIONAL_THEME
            emotionLower.contains("suspense") || emotionLower.contains("mystery") -> BgmThemePreset.SUSPENSE_THEME
            else -> BgmThemePreset.HERO_THEME
        }

        val recommendedSfx = mutableListOf<SfxTypePreset>()
        val actLower = scene.actionDescription.lowercase()
        if (actLower.contains("walk") || actLower.contains("step") || actLower.contains("pier")) recommendedSfx += SfxTypePreset.FOOTSTEPS
        if (actLower.contains("fight") || actLower.contains("punch") || actLower.contains("strike")) recommendedSfx += SfxTypePreset.FIGHT
        if (actLower.contains("rain") || actLower.contains("storm") || actLower.contains("wave")) recommendedSfx += SfxTypePreset.RAIN
        if (recommendedSfx.isEmpty()) recommendedSfx += SfxTypePreset.FOOTSTEPS

        val trans = if (scene.sceneTransition.contains("DISSOLVE", true)) {
            MusicTransitionType.EMOTIONAL_TRANSITION
        } else {
            MusicTransitionType.SUSPENSE_BUILD_UP
        }

        // Steps 6–10: Preserve approved audio automatically without overwriting
        if (existingApproved && !userApprovedPlacementAndGeneration) {
            val preservedPlan = SceneAudioDirectorPlanEntity(
                projectId = projectId,
                sceneNumber = sceneNumber,
                emotionalAtmosphere = scene.emotionalDirection.ifBlank { "Dramatic" },
                characterActionsSummary = scene.actionDescription.take(180),
                environmentMatch = "${envPreset.label} (${scene.location} / ${scene.timeOfDay})",
                dialogueSectionsCount = dialogues.size,
                recommendedBgm = bgmTheme.label,
                recommendedSfxJson = JSONArray(recommendedSfx.map { it.label }).toString(),
                recommendedAmbience = envPreset.label,
                recommendedTransition = trans.label,
                placementPlanSummary = "Existing approved audio preserved! Explicit approval required to modify.",
                completedStepsCount = 9,
                approvalStatus = "PRESERVED_EXISTING",
                videoSyncStatus = evaluateVideoSyncStatus(projectId, sceneNumber),
                language = language
            )
            scenePlanDao.upsertPlan(preservedPlan)
            return@withContext Result.success(preservedPlan)
        }

        if (!userApprovedPlacementAndGeneration) {
            val previewPlan = SceneAudioDirectorPlanEntity(
                projectId = projectId,
                sceneNumber = sceneNumber,
                emotionalAtmosphere = scene.emotionalDirection.ifBlank { "Dramatic" },
                characterActionsSummary = scene.actionDescription.take(180),
                environmentMatch = "${envPreset.label} (${scene.location} / ${scene.timeOfDay})",
                dialogueSectionsCount = dialogues.size,
                recommendedBgm = bgmTheme.label,
                recommendedSfxJson = JSONArray(recommendedSfx.map { it.label }).toString(),
                recommendedAmbience = envPreset.label,
                recommendedTransition = trans.label,
                placementPlanSummary = "Plan ready: ${bgmTheme.label} + ${envPreset.label} + ${recommendedSfx.joinToString { it.label }}. Approve to generate & place.",
                completedStepsCount = 9,
                approvalStatus = "PENDING_APPROVAL",
                videoSyncStatus = evaluateVideoSyncStatus(projectId, sceneNumber),
                language = language
            )
            scenePlanDao.upsertPlan(previewPlan)
            return@withContext Result.success(previewPlan)
        }

        // Steps 10–12: Approved! Generate assets & place on timeline
        val bgm = musicEngine.generateBgmTheme(
            projectId = projectId,
            sceneNumber = sceneNumber,
            theme = bgmTheme,
            intensity = 0.72f,
            durationSeconds = 8,
            language = language
        ).getOrThrow()
        addAssetClipToTimeline(projectId, sceneNumber, Phase17AudioTrack.BACKGROUND_MUSIC, bgm, 0L, includeNarration)

        val env = musicEngine.generateEnvironmentalAudio(
            projectId = projectId,
            sceneNumber = sceneNumber,
            preset = envPreset,
            durationSeconds = 8,
            intensity = 0.55f,
            locationTag = scene.location,
            timeOfDayTag = scene.timeOfDay
        ).getOrThrow()
        addAssetClipToTimeline(projectId, sceneNumber, Phase17AudioTrack.ENVIRONMENTAL_AMBIENCE, env, 0L, includeNarration)

        recommendedSfx.forEachIndexed { idx, sfxPreset ->
            val sfxAsset = musicEngine.generateSoundEffect(
                projectId = projectId,
                sceneNumber = sceneNumber,
                sfxType = sfxPreset,
                intensity = 0.85f
            ).getOrThrow()
            addAssetClipToTimeline(
                projectId,
                sceneNumber,
                if (sfxPreset == SfxTypePreset.FOOTSTEPS) Phase17AudioTrack.FOLEY else Phase17AudioTrack.SOUND_EFFECTS,
                sfxAsset,
                idx * 1200L,
                includeNarration
            )
        }

        syncPhase16DialoguesIntoTimeline(projectId)
        val syncStatus = evaluateVideoSyncStatus(projectId, sceneNumber)

        val completedPlan = SceneAudioDirectorPlanEntity(
            projectId = projectId,
            sceneNumber = sceneNumber,
            emotionalAtmosphere = scene.emotionalDirection.ifBlank { "Dramatic" },
            characterActionsSummary = scene.actionDescription.take(180),
            environmentMatch = "${envPreset.label} (${scene.location} / ${scene.timeOfDay})",
            dialogueSectionsCount = dialogues.size,
            recommendedBgm = bgmTheme.label,
            recommendedSfxJson = JSONArray(recommendedSfx.map { it.label }).toString(),
            recommendedAmbience = envPreset.label,
            recommendedTransition = trans.label,
            placementPlanSummary = "12/12 Executed: ${bgm.title}, ${env.title}, ${recommendedSfx.size} SFX cue(s) placed & synchronized.",
            completedStepsCount = 12,
            approvalStatus = "APPROVED",
            videoSyncStatus = syncStatus,
            language = language
        )
        scenePlanDao.upsertPlan(completedPlan)
        Result.success(completedPlan)
    }

    // ─── MODULE 11: Audio Quality Control (Automated vs Subjective AI) ──────────

    suspend fun runPhase17AudioQualityControl(
        projectId: String,
        sceneNumber: Int? = null
    ): Phase17AudioQcReport = withContext(Dispatchers.IO) {
        val clips = if (sceneNumber != null) {
            clipDao.getClipsForScene(projectId, sceneNumber)
        } else {
            clipDao.getClipsForProject(projectId)
        }

        val checks = mutableListOf<Phase17AudioQcCheck>()
        val warnings = mutableListOf<String>()
        val blockers = mutableListOf<String>()

        if (clips.isEmpty()) {
            blockers += "No audio timeline clips present."
            checks += Phase17AudioQcCheck("Timeline Coverage", AudioQcDecisionStatus.BLOCKED, true, "Timeline contains 0 audio clips.")
        } else {
            var missing = 0
            var corrupt = 0
            var unsupported = 0
            var silent = 0
            var clipped = 0
            var durationMismatch = 0
            val rmsValues = mutableListOf<Double>()
            val seenPairs = mutableSetOf<String>()
            var duplicates = 0

            clips.forEach { clip ->
                val dupKey = "${clip.trackType}|${clip.title}|${clip.startOffsetMs}"
                if (!seenPairs.add(dupKey)) duplicates++

                val ins = RealAudioSynthesisAndQcService.inspectAudioFileStatic(context, clip.filePath)
                when {
                    !ins.exists -> missing++
                    !ins.isSupportedFormat -> unsupported++
                    !ins.isValidAudioHeader -> corrupt++
                    ins.isSilent -> silent++
                    ins.isClipping -> clipped++
                }
                if (ins.exists && ins.isValidAudioHeader) {
                    rmsValues += ins.rmsAmplitude
                    if (!clip.isLooping && clip.durationMs > ins.durationMs + 2500L) durationMismatch++
                }
            }

            checks += if (missing > 0) {
                blockers += "$missing clip(s) missing audio files."
                Phase17AudioQcCheck("Missing Audio Files", AudioQcDecisionStatus.BLOCKED, true, "$missing clip(s) have missing files on disk.")
            } else {
                Phase17AudioQcCheck("Missing Audio Files", AudioQcDecisionStatus.READY, true, "All ${clips.size} clip file(s) exist on disk.")
            }

            checks += if (corrupt > 0 || unsupported > 0) {
                blockers += "$corrupt corrupt & $unsupported unsupported audio container(s)."
                Phase17AudioQcCheck("Format & Header Integrity", AudioQcDecisionStatus.BLOCKED, true, "$corrupt corrupt, $unsupported unsupported.")
            } else if (missing == 0) {
                Phase17AudioQcCheck("Format & Header Integrity", AudioQcDecisionStatus.READY, true, "All audio containers passed header verification.")
            } else {
                Phase17AudioQcCheck("Format & Header Integrity", AudioQcDecisionStatus.WARNING, true, "Partial check due to missing file(s).")
            }

            checks += if (silent > 0) {
                blockers += "$silent audio clip(s) contain digital silence."
                Phase17AudioQcCheck("Silence Detection", AudioQcDecisionStatus.BLOCKED, true, "$silent clip(s) have RMS < 0.002.")
            } else if (missing == 0) {
                Phase17AudioQcCheck("Silence Detection", AudioQcDecisionStatus.READY, true, "Measurable waveform energy verified across clips.")
            } else {
                Phase17AudioQcCheck("Silence Detection", AudioQcDecisionStatus.WARNING, true, "Unable to verify silent state on missing files.")
            }

            checks += if (clipped > 0) {
                warnings += "$clipped clip(s) exceed -0.07 dBFS peak threshold."
                Phase17AudioQcCheck("Audio Clipping Detection", AudioQcDecisionStatus.WARNING, true, "$clipped clip(s) show waveform clipping.")
            } else {
                Phase17AudioQcCheck("Audio Clipping Detection", AudioQcDecisionStatus.READY, true, "Zero waveform peak clipping detected.")
            }

            val spread = if (rmsValues.size >= 2) rmsValues.max() - rmsValues.min() else 0.0
            checks += if (spread > 0.28) {
                warnings += "Volume imbalance spread=${"%.2f".format(spread)} across tracks."
                Phase17AudioQcCheck("Track Volume Balance", AudioQcDecisionStatus.WARNING, true, "RMS spread ${"%.2f".format(spread)} > 0.28.")
            } else {
                Phase17AudioQcCheck("Track Volume Balance", AudioQcDecisionStatus.READY, true, "Inter-track RMS balance nominal.")
            }

            checks += if (duplicates > 0 || durationMismatch > 0) {
                if (duplicates > 0) warnings += "$duplicates duplicate track placement(s)."
                if (durationMismatch > 0) warnings += "$durationMismatch non-looped clip(s) exceed source WAV length."
                Phase17AudioQcCheck("Timing & Duplicate Audit", AudioQcDecisionStatus.WARNING, true, "$duplicates duplicates, $durationMismatch duration mismatch.")
            } else {
                Phase17AudioQcCheck("Timing & Duplicate Audit", AudioQcDecisionStatus.READY, true, "No duplicate clips or invalid duration stretches.")
            }

            val videoSync = evaluateVideoSyncStatus(projectId, sceneNumber ?: 1)
            checks += if (videoSync == "SYNCED_WITH_VIDEO") {
                Phase17AudioQcCheck("Audio-Video Synchronization", AudioQcDecisionStatus.READY, true, "Audio timeline offsets aligned with video clips.")
            } else {
                warnings += "Video sync status: $videoSync."
                Phase17AudioQcCheck("Audio-Video Synchronization", AudioQcDecisionStatus.WARNING, true, "Video clips unaligned or not yet rendered ($videoSync).")
            }

            // Explicit subjective AI artistic evaluation separated clearly from automated checks
            val hasMusicAndAtmos = clips.any { it.trackType == Phase17AudioTrack.BACKGROUND_MUSIC.name } &&
                clips.any { it.trackType == Phase17AudioTrack.ENVIRONMENTAL_AMBIENCE.name }
            checks += Phase17AudioQcCheck(
                checkName = "Subjective AI Artistic Balance Note",
                status = if (hasMusicAndAtmos) AudioQcDecisionStatus.READY else AudioQcDecisionStatus.WARNING,
                isAutomatedMeasurement = false,
                detail = if (hasMusicAndAtmos) {
                    "Subjective AI note (not a deterministic measurement): Scene combines BGM + Environmental bed for layered cinema depth."
                } else {
                    "Subjective AI note (not a deterministic measurement): Consider pairing BGM with Environmental Ambience for richer cinematic texture."
                }
            )
        }

        val latestVer = versionDao.getVersionsForProject(projectId).firstOrNull()
        val overall = when {
            blockers.isNotEmpty() -> AudioQcDecisionStatus.BLOCKED
            warnings.isNotEmpty() -> AudioQcDecisionStatus.WARNING
            else -> AudioQcDecisionStatus.READY
        }

        Phase17AudioQcReport(
            projectId = projectId,
            sceneNumber = sceneNumber,
            overallStatus = overall,
            checks = checks,
            warnings = warnings,
            blockingReasons = blockers,
            measuredLoudnessLufs = latestVer?.measuredLoudnessLufs,
            summary = "Audio QC ${overall.label}: ${blockers.size} blocker(s), ${warnings.size} warning(s)."
        )
    }

    // ─── MODULE 13: Centralized Music & Sound Library ──────────────────────────

    suspend fun searchAndFilterLibrary(
        projectId: String,
        query: String = "",
        categoryFilter: String = "ALL",
        formatFilter: String = "ALL"
    ): List<AudioCompositionAssetEntity> = withContext(Dispatchers.IO) {
        assetDao.getAssetsForProject(projectId).filter { item ->
            val catOk = categoryFilter == "ALL" || item.category.equals(categoryFilter, true)
            val fmtOk = formatFilter == "ALL" || item.format.equals(formatFilter, true)
            val qOk = query.isBlank() ||
                item.title.contains(query, true) ||
                item.subCategory.contains(query, true) ||
                item.promptOrDescription.contains(query, true) ||
                item.instruments.contains(query, true)
            catOk && fmtOk && qOk
        }
    }

    suspend fun deleteAudioAssetWithConfirmation(
        assetId: String,
        userConfirmedDelete: Boolean
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!userConfirmedDelete) {
            return@withContext Result.failure(IllegalStateException("Delete blocked: user confirmation is required."))
        }
        val asset = assetDao.getById(assetId) ?: return@withContext Result.success(false)
        asset.filePath?.let { path ->
            RealAudioSynthesisAndQcService.resolveLocalFile(context, path)?.takeIf { it.exists() }?.delete()
        }
        assetDao.deleteById(assetId)
        Result.success(true)
    }

    // ─── MODULE 14: Cinematic Audio Export ─────────────────────────────────────

    suspend fun exportAudioMaster(
        projectId: String,
        sceneNumber: Int?,
        exportScope: String, // INDIVIDUAL_TRACK, SCENE_AUDIO, MOVIE_SOUNDTRACK, FINAL_MIXED_AUDIO
        requestedFormat: String, // WAV, M4A, AAC, MP3
        outputFileName: String,
        trackFilter: Phase17AudioTrack? = null,
        onProgress: (Int) -> Unit = {}
    ): AudioMixExportRecordEntity = withContext(Dispatchers.IO) {
        val exportId = "aexp-${UUID.randomUUID().toString().take(8)}"
        val fmtUpper = requestedFormat.uppercase().trim()

        if (fmtUpper == "MP3" && !dspService.isCodecEncoderSupported(MediaFormat.MIMETYPE_AUDIO_MPEG)) {
            val rec = AudioMixExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                sceneNumber = sceneNumber,
                exportScope = exportScope,
                requestedFormat = fmtUpper,
                actualFormat = "NONE",
                outputFileName = outputFileName,
                exportStatus = "UNSUPPORTED_FORMAT",
                qcStatus = "BLOCKED",
                progressPercent = 0,
                statusDetail = "UNSUPPORTED_FORMAT: Device MediaCodec has no MP3 (audio/mpeg) encoder. Use WAV or M4A/AAC."
            )
            exportDao.upsertExport(rec)
            return@withContext rec
        }

        onProgress(15)
        val clips = when (exportScope) {
            "INDIVIDUAL_TRACK" -> clipDao.getClipsForProject(projectId).filter {
                (sceneNumber == null || it.sceneNumber == sceneNumber) &&
                    (trackFilter == null || it.trackType == trackFilter.name)
            }
            "SCENE_AUDIO" -> clipDao.getClipsForScene(projectId, sceneNumber ?: 1)
            "MOVIE_SOUNDTRACK" -> clipDao.getClipsForProject(projectId).filter {
                it.trackType == Phase17AudioTrack.BACKGROUND_MUSIC.name
            }
            else -> clipDao.getClipsForProject(projectId)
        }

        val baseName = outputFileName.ifBlank { "ADYA_${exportScope}_${projectId}" }.substringBeforeLast('.')
        val wavResult = dspService.mixTimelineClipsToStereoWav(projectId, "$baseName.wav", clips)
        onProgress(55)

        if (wavResult.isFailure) {
            val rec = AudioMixExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                sceneNumber = sceneNumber,
                exportScope = exportScope,
                requestedFormat = fmtUpper,
                actualFormat = "NONE",
                outputFileName = outputFileName,
                exportStatus = "BLOCKED",
                qcStatus = "BLOCKED",
                progressPercent = 0,
                statusDetail = wavResult.exceptionOrNull()?.message ?: "Export blocked."
            )
            exportDao.upsertExport(rec)
            return@withContext rec
        }

        val mixData = wavResult.getOrThrow()
        val qc = runPhase17AudioQualityControl(projectId, sceneNumber)

        val finalRecord = if (fmtUpper == "WAV") {
            onProgress(100)
            AudioMixExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                sceneNumber = sceneNumber,
                exportScope = exportScope,
                requestedFormat = "WAV",
                actualFormat = "WAV",
                outputFileName = mixData.outputFile.name,
                outputFilePath = mixData.outputFile.absolutePath,
                fileSizeBytes = mixData.fileSizeBytes,
                durationMs = mixData.durationMs,
                progressPercent = 100,
                exportStatus = "COMPLETED",
                qcStatus = qc.overallStatus.name,
                statusDetail = "Exported real 16-bit Stereo PCM WAV (${mixData.tracksMixedCount} stems, ${"%.1f".format(mixData.loudnessLufs)} LUFS)."
            )
        } else {
            val destM4a = File(mixData.outputFile.parentFile, "$baseName.m4a")
            val aacRes = dspService.transcodeWavToM4aAac(mixData.outputFile, destM4a) { p ->
                onProgress(55 + (p * 45) / 100)
            }
            aacRes.fold(
                onSuccess = { m4aFile ->
                    AudioMixExportRecordEntity(
                        exportId = exportId,
                        projectId = projectId,
                        sceneNumber = sceneNumber,
                        exportScope = exportScope,
                        requestedFormat = fmtUpper,
                        actualFormat = "M4A_AAC",
                        outputFileName = m4aFile.name,
                        outputFilePath = m4aFile.absolutePath,
                        fileSizeBytes = m4aFile.length(),
                        durationMs = mixData.durationMs,
                        progressPercent = 100,
                        exportStatus = "COMPLETED",
                        qcStatus = qc.overallStatus.name,
                        statusDetail = "Encoded real AAC M4A (${m4aFile.length()} bytes) via Android MediaCodec + MediaMuxer."
                    )
                },
                onFailure = { err ->
                    AudioMixExportRecordEntity(
                        exportId = exportId,
                        projectId = projectId,
                        sceneNumber = sceneNumber,
                        exportScope = exportScope,
                        requestedFormat = fmtUpper,
                        actualFormat = "NONE",
                        outputFileName = "$baseName.m4a",
                        exportStatus = "FAILED",
                        qcStatus = "BLOCKED",
                        progressPercent = 55,
                        statusDetail = err.message ?: "AAC encoding failed."
                    )
                }
            )
        }

        exportDao.upsertExport(finalRecord)
        finalRecord
    }

    // ─── MODULE 15: Audio Provider Manager & Real Diagnostic Testing ───────────

    suspend fun refreshAndGetAudioProviders(): List<AudioProviderStatusRecordEntity> = withContext(Dispatchers.IO) {
        val configs = database.providerConfigDao().getAllConfigs().associateBy { it.providerId }
        val existing = providerStatusDao.getAllStatuses().associateBy { it.providerId }
        val aacReady = dspService.isCodecEncoderSupported(MediaFormat.MIMETYPE_AUDIO_AAC)

        val defs = listOf(
            AudioProviderStatusRecordEntity(
                providerId = "local-dsp-synth",
                displayName = "Adya Local Procedural DSP Audio Engine",
                category = "AUDIO_PROCESSING",
                capabilitiesJson = "14 Music Categories, 17 SFX, 13 Ambience, Multi-Track Stereo Mix, EQ/Comp/Reverb, WAV Export" + if (aacReady) ", AAC M4A Encode" else "",
                connectionStatus = "LOCAL_READY",
                configStatus = "BUILT_IN_LOCAL",
                lastTestedAt = existing["local-dsp-synth"]?.lastTestedAt,
                lastTestResult = existing["local-dsp-synth"]?.lastTestResult ?: "Ready on-device (offline capable)",
                licensingRestrictionNote = "Original procedural synthesis — zero external royalty claims.",
                requiresPaidApproval = false
            ),
            buildCloudAudioProviderRow("suno-music", "Suno Cloud Music API", "AI_MUSIC", "Generative multi-instrument full music tracks", "Commercial Plan Required by Suno Terms", configs["suno-music"], existing["suno-music"]),
            buildCloudAudioProviderRow("udio-music", "Udio Cloud Score API", "AI_MUSIC", "Cinematic vocal/orchestral scores", "Attribution / Commercial License per Udio Plan", configs["udio-music"], existing["udio-music"]),
            buildCloudAudioProviderRow("elevenlabs-sfx", "ElevenLabs Sound Effects & Voice", "AI_SFX", "Neural SFX & expressive neural speech", "Commercial Usage Requires Paid Tier", configs["elevenlabs-sfx"] ?: configs["elevenlabs-tts"], existing["elevenlabs-sfx"]),
            buildCloudAudioProviderRow("auphonic-master", "Auphonic Cloud Loudness Mastering", "AUDIO_ENHANCE", "Broadcast LUFS normalization & noise removal", "Minute-credit billing on cloud proxy", configs["auphonic-master"], existing["auphonic-master"])
        )
        defs.forEach { providerStatusDao.upsertStatus(it) }
        defs
    }

    suspend fun configureAudioProviderProxy(
        providerId: String,
        endpointUrl: String,
        apiKey: String,
        enabled: Boolean
    ) = withContext(Dispatchers.IO) {
        com.example.util.ProviderSecretVault.saveProviderConfig(
            context = context,
            dao = database.providerConfigDao(),
            providerId = providerId,
            endpointUrl = endpointUrl.trim(),
            rawApiKey = apiKey,
            isEnabled = enabled
        )
        refreshAndGetAudioProviders()
    }

    suspend fun testAudioProviderConnection(providerId: String): AudioProviderStatusRecordEntity = withContext(Dispatchers.IO) {
        refreshAndGetAudioProviders()
        val now = System.currentTimeMillis()
        val current = providerStatusDao.getStatus(providerId)
            ?: return@withContext AudioProviderStatusRecordEntity(
                providerId = providerId, displayName = providerId, category = "UNKNOWN",
                capabilitiesJson = "", connectionStatus = "UNCONFIGURED", configStatus = "UNKNOWN",
                lastTestedAt = now, lastTestResult = "Unknown provider"
            )

        if (providerId == "local-dsp-synth") {
            val aacOk = dspService.isCodecEncoderSupported(MediaFormat.MIMETYPE_AUDIO_AAC)
            val tested = current.copy(
                connectionStatus = "LOCAL_READY",
                lastTestedAt = now,
                lastTestResult = "PASS: Local PCM WAV DSP operational" + if (aacOk) "; MediaCodec AAC encoder available." else "; AAC encoder unavailable on JVM/device (WAV active).",
                lastErrorMessage = null
            )
            providerStatusDao.upsertStatus(tested)
            return@withContext tested
        }

        val cfgDao = database.providerConfigDao()
        val cfg = cfgDao.getConfig(providerId)
        val hasSecret = cfg != null && com.example.util.ProviderSecretVault.hasConfiguredSecret(context, cfgDao, providerId, cfg)
        if (cfg == null || !cfg.isEnabled || !cfg.endpointUrl.startsWith("https://", true) || !hasSecret) {
            val fail = current.copy(
                connectionStatus = "UNCONFIGURED",
                configStatus = "MISSING_HTTPS_PROXY_OR_KEY",
                lastTestedAt = now,
                lastTestResult = "FAILED: API_NOT_CONFIGURED (missing HTTPS backend proxy URL or credential).",
                lastErrorMessage = "Cannot connect without verified HTTPS proxy endpoint and key."
            )
            providerStatusDao.upsertStatus(fail)
            return@withContext fail
        }

        // Real HTTP reachability probe (never fakes connected!)
        val result = runCatching {
            val conn = (URL(cfg.endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 3500
                readTimeout = 3500
            }
            val code = conn.responseCode
            conn.disconnect()
            code
        }
        val updated = result.fold(
            onSuccess = { code ->
                if (code in 200..405) {
                    current.copy(
                        connectionStatus = "CONNECTED_VERIFIED",
                        lastTestedAt = now,
                        lastTestResult = "HTTP $code reachable from proxy endpoint.",
                        lastErrorMessage = null
                    )
                } else {
                    current.copy(
                        connectionStatus = "CONNECTION_FAILED",
                        lastTestedAt = now,
                        lastTestResult = "HTTP $code error from endpoint.",
                        lastErrorMessage = "Endpoint returned HTTP $code"
                    )
                }
            },
            onFailure = { err ->
                current.copy(
                    connectionStatus = "CONNECTION_FAILED",
                    lastTestedAt = now,
                    lastTestResult = "FAILED: ${err.message ?: "Network error"}",
                    lastErrorMessage = err.message
                )
            }
        )
        providerStatusDao.upsertStatus(updated)
        updated
    }

    suspend fun loadWorkspaceSnapshot(
        projectId: String,
        selectedSceneNumber: Int = 1,
        paidApproved: Boolean = false,
        includeOptionalNarration: Boolean = false,
        activeLanguage: String = "Hindi",
        exportProgressPercent: Int = 0
    ): MusicSoundWorkspaceSnapshot = withContext(Dispatchers.IO) {
        val providers = refreshAndGetAudioProviders()
        val assets = assetDao.getAssetsForProject(projectId)
        val identities = database.characterAudioIdentityDao().getIdentitiesForProject(projectId)
        val profiles = database.supremeCharacterProfileDao().getProfiles(projectId)
        val clips = clipDao.getClipsForProject(projectId)
        val versions = versionDao.getVersionsForProject(projectId)
        val plans = scenePlanDao.getPlansForProject(projectId)
        val transitions = musicEngine.recommendMusicTransitions(projectId)
        val exports = exportDao.getExportsForProject(projectId)
        val qc = if (clips.isNotEmpty()) runPhase17AudioQualityControl(projectId, selectedSceneNumber) else null

        MusicSoundWorkspaceSnapshot(
            projectId = projectId,
            selectedSceneNumber = selectedSceneNumber,
            paidGenerationApproved = paidApproved,
            includeOptionalNarration = includeOptionalNarration,
            activeLanguage = activeLanguage,
            assets = assets,
            characterAudioIdentities = identities,
            characters = profiles,
            timelineClips = clips,
            timelineVersions = versions,
            scenePlans = plans,
            transitionRecommendations = transitions,
            providerStatuses = providers,
            exportRecords = exports,
            latestQcReport = qc,
            exportProgressPercent = exportProgressPercent
        )
    }

    private suspend fun syncPhase17ClipsIntoUnifiedEditorTimeline(projectId: String) {
        val p17Clips = clipDao.getClipsForProject(projectId)
        val existingEditor = database.editorTimelineDao().getClipsForProject(projectId)
        val nonAudioClips = existingEditor.filter {
            it.trackType == EditorTrackType.MAIN_VIDEO ||
                it.trackType == EditorTrackType.SECONDARY_VIDEO ||
                it.trackType == EditorTrackType.VFX_OVERLAY ||
                it.trackType == EditorTrackType.SUBTITLE
        }
        val mappedAudio = p17Clips.mapIndexed { idx, c ->
            val editorTrack = when (c.trackType) {
                Phase17AudioTrack.DIALOGUE.name, Phase17AudioTrack.CHARACTER_VOICES.name -> EditorTrackType.CHARACTER_DIALOGUE
                Phase17AudioTrack.NARRATION.name -> EditorTrackType.VOICEOVER
                Phase17AudioTrack.BACKGROUND_MUSIC.name -> EditorTrackType.BACKGROUND_MUSIC
                Phase17AudioTrack.ENVIRONMENTAL_AMBIENCE.name -> EditorTrackType.AMBIENT_AUDIO
                else -> EditorTrackType.SOUND_EFFECTS
            }
            EditorTimelineClip(
                clipId = "p17-${c.clipId}",
                projectId = projectId,
                trackType = editorTrack,
                title = c.title,
                filePath = c.filePath ?: "",
                startOffsetMs = c.startOffsetMs,
                durationMs = c.durationMs,
                volume = if (c.isMuted) 0f else c.volume,
                transition = CinematicTransition.CROSS_DISSOLVE,
                sceneNumber = c.sceneNumber,
                sortOrder = idx
            )
        }
        database.editorTimelineDao().clearTimelineForProject(projectId)
        database.editorTimelineDao().insertAll(nonAudioClips + mappedAudio)
    }

    private suspend fun evaluateVideoSyncStatus(projectId: String, sceneNumber: Int): String {
        val videoAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
            .filter { it.sceneNumber == sceneNumber && (it.mediaType == "VIDEO" || it.mediaType == "IMAGE") }
        val editorClips = database.editorTimelineDao().getClipsForProject(projectId)
            .filter { it.sceneNumber == sceneNumber && it.trackType == EditorTrackType.MAIN_VIDEO }
        val audioClips = clipDao.getClipsForScene(projectId, sceneNumber)
        if (audioClips.isEmpty()) return "AWAITING_AUDIO"
        val maxAudioEnd = audioClips.maxOf { it.startOffsetMs + it.durationMs }
        val maxVideoEnd = editorClips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
        return when {
            videoAssets.isEmpty() && editorClips.isEmpty() -> "AWAITING_VIDEO_SYNC"
            maxVideoEnd > 0L && abs(maxVideoEnd - maxAudioEnd) > 6000L -> "MISMATCH_WARNING"
            else -> "SYNCED_WITH_VIDEO"
        }
    }

    private suspend fun buildCloudAudioProviderRow(
        id: String,
        name: String,
        category: String,
        caps: String,
        licenseNote: String,
        cfg: ProviderConfigEntity?,
        prev: AudioProviderStatusRecordEntity?
    ): AudioProviderStatusRecordEntity {
        val hasSecret = cfg != null && com.example.util.ProviderSecretVault.hasConfiguredSecret(
            context, database.providerConfigDao(), cfg.providerId, cfg
        )
        val hasHttpsProxy = cfg != null && cfg.isEnabled && cfg.endpointUrl.startsWith("https://", true) && hasSecret
        return AudioProviderStatusRecordEntity(
            providerId = id,
            displayName = name,
            category = category,
            capabilitiesJson = caps,
            connectionStatus = if (hasHttpsProxy) (prev?.connectionStatus ?: "CLIENT_KEY_UNVERIFIED") else "UNCONFIGURED",
            configStatus = if (hasHttpsProxy) "HTTPS_PROXY_SAVED" else "API_NOT_CONFIGURED",
            lastTestedAt = prev?.lastTestedAt,
            lastTestResult = prev?.lastTestResult ?: if (hasHttpsProxy) "Saved; tap Test Connection" else "Unconfigured",
            lastErrorMessage = prev?.lastErrorMessage,
            licensingRestrictionNote = licenseNote,
            requiresPaidApproval = true
        )
    }
}
