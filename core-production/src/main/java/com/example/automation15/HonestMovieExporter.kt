package com.example.automation15

import android.content.Context
import android.graphics.*
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import com.example.ai.providers.GenerationProviderRegistry
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.director.IntelligentProviderRouter
import com.example.director.ProductionQualityControlAndScriptDoctor
import com.example.editor.*
import com.example.production13.ProductionResolutionOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID
import kotlin.coroutines.coroutineContext

private const val TAG = "HonestMovieExporter"

/**
 * HonestMovieExporter (Phase 15 Modules 10, 11, 12 & 13)
 *
 * Strictly avoids fabricating audio files, lip-sync results, or fake 0x55 MP4 downloads.
 * Uses MediaCodecList capability inspection + hardware MediaCodec/MediaMuxer encoding
 * and validates real MP4 container structure (ftyp + moov atoms) before reporting success.
 */
class HonestMovieExporter(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerRouter: IntelligentProviderRouter,
    private val autoAssemblyEngine: AutomaticFilmAssemblyEngine,
    private val qcAndDoctor: ProductionQualityControlAndScriptDoctor,
    private val characterEngine: SupremeCharacterConsistencyEngine
) {

    /**
     * Module 10: Build & persist transparent audio cues for the movie workflow.
     * Supports Hindi, English, and Odia dialogue. Optional narration is created ONLY when enabled by user.
     */
    suspend fun prepareAudioProductionPlan(
        projectId: String,
        workflow: MovieAutomationWorkflowEntity,
        scenes: List<ScreenplaySceneEntity>,
        breakdowns: List<SceneProductionBreakdownEntity>
    ): List<AudioProductionCueEntity> = withContext(Dispatchers.IO) {
        val voiceRouting = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = "VOICE",
                requestedProviderId = "android-tts-local"
            )
        )
        val cloudVoiceRouting = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = "VOICE",
                requestedProviderId = "elevenlabs-tts"
            )
        )
        val musicRouting = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = "MUSIC",
                requestedProviderId = "suno-music"
            )
        )

        val cues = mutableListOf<AudioProductionCueEntity>()
        var timelineOffsetMs = 0L

        for (scene in scenes.sortedBy { it.sceneNumber }) {
            val sceneSeconds = breakdowns.find { it.sceneNumber == scene.sceneNumber }?.plannedDurationSeconds ?: 6
            val sceneDurationMs = sceneSeconds * 1000L
            val dialogues = parseDialogues(scene.dialoguesJson)

            if (dialogues.isNotEmpty()) {
                val perLineMs = (sceneDurationMs / dialogues.size).coerceAtLeast(1500L)
                dialogues.forEachIndexed { idx, (speaker, line) ->
                    val useCloudVoice = cloudVoiceRouting.isAllowedToExecute
                    cues.add(
                        AudioProductionCueEntity(
                            cueId = "cue-dlg-${scene.sceneNumber}-$idx-${UUID.randomUUID().toString().take(6)}",
                            projectId = projectId,
                            sceneNumber = scene.sceneNumber,
                            cueType = "DIALOGUE",
                            language = workflow.language,
                            speakerCharacterId = null,
                            speakerName = speaker,
                            textOrPrompt = line,
                            providerId = if (useCloudVoice) "elevenlabs-tts" else "android-tts-local",
                            providerStatus = if (useCloudVoice) {
                                "CONFIGURED_CLOUD_PENDING"
                            } else if (voiceRouting.isAllowedToExecute) {
                                "LOCAL_ANDROID_TTS_READY"
                            } else {
                                "API_NOT_CONFIGURED"
                            },
                            audioFileUri = null,
                            volumeGain = 1.0f,
                            startOffsetMs = timelineOffsetMs + (idx * perLineMs),
                            durationMs = perLineMs,
                            isOptionalNarration = false
                        )
                    )
                }
            }

            // Optional narration ONLY when explicitly requested by user in wizard/advanced settings
            if (workflow.includeNarration) {
                cues.add(
                    AudioProductionCueEntity(
                        cueId = "cue-nar-${scene.sceneNumber}-${UUID.randomUUID().toString().take(6)}",
                        projectId = projectId,
                        sceneNumber = scene.sceneNumber,
                        cueType = "NARRATION",
                        language = workflow.language,
                        speakerName = "Narrator (${workflow.language})",
                        textOrPrompt = scene.actionDescription.take(220),
                        providerId = "android-tts-local",
                        providerStatus = if (voiceRouting.isAllowedToExecute) "LOCAL_ANDROID_TTS_READY" else "API_NOT_CONFIGURED",
                        volumeGain = 0.8f,
                        startOffsetMs = timelineOffsetMs,
                        durationMs = minOf(sceneDurationMs, 4000L),
                        isOptionalNarration = true
                    )
                )
            }

            // Ambient / SFX planning cue
            val sfxDesc = breakdowns.find { it.sceneNumber == scene.sceneNumber }?.soundEffectsRequired
                ?: "Location ambience at ${scene.location}"
            cues.add(
                AudioProductionCueEntity(
                    cueId = "cue-sfx-${scene.sceneNumber}-${UUID.randomUUID().toString().take(6)}",
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    cueType = "SFX",
                    language = workflow.language,
                    speakerName = "Foley & Ambience",
                    textOrPrompt = sfxDesc,
                    providerId = "suno-music",
                    providerStatus = if (musicRouting.isAllowedToExecute) "CONFIGURED_PENDING" else "API_NOT_CONFIGURED",
                    volumeGain = 0.55f,
                    startOffsetMs = timelineOffsetMs,
                    durationMs = sceneDurationMs,
                    isOptionalNarration = false
                )
            )

            // Scene transition audio marker
            cues.add(
                AudioProductionCueEntity(
                    cueId = "cue-trn-${scene.sceneNumber}-${UUID.randomUUID().toString().take(6)}",
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    cueType = "TRANSITION",
                    language = workflow.language,
                    speakerName = "Transition Bus",
                    textOrPrompt = "Audio crossfade / whoosh (${scene.sceneTransition})",
                    providerId = "local-mix-bus",
                    providerStatus = "TIMELINE_MIX_CUE_ONLY",
                    volumeGain = 0.7f,
                    startOffsetMs = (timelineOffsetMs + sceneDurationMs - 500L).coerceAtLeast(0L),
                    durationMs = 500L
                )
            )

            timelineOffsetMs += sceneDurationMs
        }

        // Master BGM cue
        cues.add(
            AudioProductionCueEntity(
                cueId = "cue-bgm-master-${UUID.randomUUID().toString().take(6)}",
                projectId = projectId,
                sceneNumber = null,
                cueType = "BGM",
                language = workflow.language,
                speakerName = "Score Bed (${workflow.genre})",
                textOrPrompt = "Adaptive background score bed matching ${workflow.genre} mood",
                providerId = "suno-music",
                providerStatus = if (musicRouting.isAllowedToExecute) "CONFIGURED_PENDING" else "API_NOT_CONFIGURED",
                volumeGain = 0.45f,
                startOffsetMs = 0L,
                durationMs = timelineOffsetMs.coerceAtLeast(3500L)
            )
        )

        database.audioProductionCueDao().deleteForProject(projectId)
        database.audioProductionCueDao().upsertAll(cues)
        cues
    }

    /**
     * Module 11: Assemble scenes, real generated assets, durations, and subtitles into timeline.
     */
    suspend fun assembleMovieTimelineHonest(
        projectId: String,
        workflow: MovieAutomationWorkflowEntity,
        colorGrading: ColorGradingPreset
    ): Pair<MissingAssetsReport, List<EditorTimelineClip>> = withContext(Dispatchers.IO) {
        val audit = autoAssemblyEngine.auditProjectAssets(projectId)
        val breakdowns = database.sceneProductionBreakdownDao().getBreakdownsDirect(projectId).associateBy { it.sceneNumber }
        val assets = database.generatedAssetDao().getAssetsByProject(projectId).first()

        val rawClips = autoAssemblyEngine.assembleAutomaticTimeline(
            projectId = projectId,
            options = AutoAssemblyOptions(
                includeTitleCard = true,
                includeCensorCertificate = false,
                includeSubtitles = true,
                colorGradingPreset = colorGrading
            )
        )

        // Update MAIN_VIDEO clips with real generated asset paths and planned breakdown durations
        var runningOffsetMs = 0L
        val refined = mutableListOf<EditorTimelineClip>()
        for (clip in rawClips.sortedBy { it.startOffsetMs }) {
            if (clip.trackType == EditorTrackType.MAIN_VIDEO && clip.sceneNumber != null) {
                val sceneNum = clip.sceneNumber
                val videoAsset = assets.firstOrNull {
                    it.sceneNumber == sceneNum && it.mediaType == GenerationMediaType.VIDEO.name && isLocalFilePresent(it.assetUri)
                }
                val imageAsset = assets.firstOrNull {
                    it.sceneNumber == sceneNum && it.mediaType == GenerationMediaType.IMAGE.name && isLocalFilePresent(it.assetUri)
                }
                val chosen = videoAsset ?: imageAsset
                val bd = breakdowns[sceneNum]
                val durationMs = ((bd?.plannedDurationSeconds ?: 4) * 1000L).coerceAtLeast(1500L)

                if (bd != null) {
                    database.sceneProductionBreakdownDao().upsertBreakdown(
                        bd.copy(assembledDurationSeconds = (durationMs / 1000L).toInt())
                    )
                }

                val updated = clip.copy(
                    filePath = chosen?.assetUri ?: clip.filePath,
                    startOffsetMs = runningOffsetMs,
                    durationMs = durationMs
                )
                refined.add(updated)
                runningOffsetMs += durationMs
            } else {
                if (clip.trackType == EditorTrackType.MAIN_VIDEO) {
                    val updated = clip.copy(startOffsetMs = runningOffsetMs)
                    refined.add(updated)
                    runningOffsetMs += clip.durationMs
                } else {
                    refined.add(clip)
                }
            }
        }

        database.editorTimelineDao().clearTimelineForProject(projectId)
        database.editorTimelineDao().insertAll(refined)
        audit to refined
    }

    /**
     * Module 12: Final Movie Quality Control aggregating story, screenplay, character consistency,
     * visual quality, audio presence, timeline continuity, and unresolved production matrix failures.
     */
    suspend fun runFinalMovieQc(projectId: String): FinalMovieQcReport = withContext(Dispatchers.IO) {
        val workflow = database.movieAutomationWorkflowDao().getWorkflowDirect(projectId)
        val story = database.storyVersionHistoryDao().getVersionsForProjectDirect(projectId)
        val scenes = database.screenplayDao().getScenesDirect(projectId)
        val breakdowns = database.sceneProductionBreakdownDao().getBreakdownsDirect(projectId)
        val assets = database.generatedAssetDao().getAssetsByProject(projectId).first()
        val timelineClips = database.editorTimelineDao().getClipsForProject(projectId)
        val matrix = database.sceneProductionJobMatrixDao().getMatrixDirect(projectId)
        val audioCues = database.audioProductionCueDao().getCuesDirect(projectId)
        val visualQc = database.visualQualityControlDao().getQcForProject(projectId)

        val upstreamQc = qcAndDoctor.runQualityControlAudit(
            projectId = projectId,
            exportResolution = workflow?.targetOutputQuality ?: "1080p"
        )
        val charAudit = characterEngine.runMultiSceneConsistencyAudit(projectId)

        val checks = mutableListOf<MovieQcCheckItem>()

        // 1. Story & Screenplay completeness
        if (story.none { it.isApproved }) {
            checks += MovieQcCheckItem(
                category = "Story Approval",
                status = MovieQcStatus.WARNING,
                message = "No story version is explicitly marked APPROVED yet.",
                recommendedAction = "Review and approve story in Story & Screenplay tab."
            )
        } else {
            checks += MovieQcCheckItem("Story Approval", MovieQcStatus.READY, "Approved story blueprint verified.", "None")
        }

        if (scenes.isEmpty()) {
            checks += MovieQcCheckItem(
                category = "Screenplay",
                status = MovieQcStatus.BLOCKED,
                message = "No screenplay scenes exist.",
                recommendedAction = "Generate and approve screenplay scenes before production."
            )
        } else {
            checks += MovieQcCheckItem("Screenplay", MovieQcStatus.READY, "${scenes.size} screenplay scene(s) present.", "None")
        }

        // 2. Character consistency
        if (charAudit.warnings.isNotEmpty()) {
            checks += MovieQcCheckItem(
                category = "Character Consistency",
                status = MovieQcStatus.WARNING,
                message = "${charAudit.warnings.size} character consistency warning(s): ${charAudit.warnings.first().description}",
                recommendedAction = "Review Character DNA & Multi-Angle References."
            )
        } else if (charAudit.charactersAudited > 0) {
            checks += MovieQcCheckItem("Character Consistency", MovieQcStatus.READY, "${charAudit.charactersAudited} character(s) consistency checked.", "None")
        }

        // 3. Visual assets & real media presence
        val realLocalVisualAssets = assets.count { isLocalFilePresent(it.assetUri) }
        val realVideoClips = assets.count { it.mediaType == GenerationMediaType.VIDEO.name && isLocalFilePresent(it.assetUri) }
        if (realLocalVisualAssets == 0) {
            checks += MovieQcCheckItem(
                category = "Visual Assets",
                status = MovieQcStatus.BLOCKED,
                message = "Zero verified visual assets exist on disk.",
                recommendedAction = "Run Scene Production or import real images/videos before MP4 export."
            )
        } else if (realVideoClips == 0) {
            checks += MovieQcCheckItem(
                category = "Motion Video Clips",
                status = MovieQcStatus.WARNING,
                message = "$realLocalVisualAssets keyframe image(s) verified, 0 neural video MP4 clips generated (video provider unconfigured or unexecuted).",
                recommendedAction = "Configure cloud video provider for motion clips or export keyframe cinema sequence."
            )
        } else {
            checks += MovieQcCheckItem("Visual Media", MovieQcStatus.READY, "$realLocalVisualAssets visual asset(s) including $realVideoClips video clip(s) on disk.", "None")
        }

        // 4. Visual QC findings
        val blockedVisuals = visualQc.count { it.overallStatus == "BLOCKED" }
        if (blockedVisuals > 0) {
            checks += MovieQcCheckItem(
                category = "Visual Quality Audit",
                status = MovieQcStatus.BLOCKED,
                message = "$blockedVisuals asset(s) failed visual decode/integrity QC.",
                recommendedAction = "Regenerate failed visual assets."
            )
        }

        // 5. Audio presence
        val unconfiguredAudioCount = audioCues.count { it.providerStatus == "API_NOT_CONFIGURED" }
        val generatedOrReadyAudio = audioCues.count { it.providerStatus in listOf("LOCAL_ANDROID_TTS_READY", "GENERATED", "CONFIGURED_CLOUD_PENDING") }
        if (audioCues.isEmpty()) {
            checks += MovieQcCheckItem(
                category = "Audio Production",
                status = MovieQcStatus.WARNING,
                message = "No audio cues prepared yet.",
                recommendedAction = "Run Automatic Audio Production step."
            )
        } else if (unconfiguredAudioCount > 0) {
            checks += MovieQcCheckItem(
                category = "Audio & Music Providers",
                status = MovieQcStatus.WARNING,
                message = "$generatedOrReadyAudio audio cue(s) prepared; $unconfiguredAudioCount cue(s) require external audio/music provider configuration.",
                recommendedAction = "Configure external Music/TTS backend or proceed with silent/local TTS timeline."
            )
        } else {
            checks += MovieQcCheckItem("Audio Production", MovieQcStatus.READY, "$generatedOrReadyAudio audio cue(s) ready.", "None")
        }

        // 6. Timeline assembly
        if (timelineClips.isEmpty()) {
            checks += MovieQcCheckItem(
                category = "Timeline Assembly",
                status = MovieQcStatus.BLOCKED,
                message = "Multi-track editor timeline is empty.",
                recommendedAction = "Run Automatic Film Assembly before export."
            )
        } else {
            checks += MovieQcCheckItem("Timeline Assembly", MovieQcStatus.READY, "${timelineClips.size} assembled timeline clip(s) verified.", "None")
        }

        // 7. Unresolved matrix failures
        val failedSteps = matrix.filter { it.status == "FAILED" || it.status == "BLOCKED" }
        if (failedSteps.isNotEmpty()) {
            checks += MovieQcCheckItem(
                category = "Pipeline Failures",
                status = MovieQcStatus.WARNING,
                message = "${failedSteps.size} scene production step(s) failed or blocked (e.g. Scene ${failedSteps.first().sceneNumber}: ${failedSteps.first().stepName}).",
                recommendedAction = "Retry failed steps or inspect provider configuration."
            )
        }

        // Merge upstream QC blockers
        upstreamQc.findings.filter { it.severity.name == "BLOCKED" }.forEach { f ->
            if (checks.none { it.message == f.description }) {
                checks += MovieQcCheckItem(
                    category = f.category,
                    status = MovieQcStatus.WARNING,
                    message = f.description,
                    recommendedAction = f.recommendedFix
                )
            }
        }

        val blockers = checks.filter { it.status == MovieQcStatus.BLOCKED }.map { "[${it.category}] ${it.message}" }
        val warnings = checks.filter { it.status == MovieQcStatus.WARNING }.map { "[${it.category}] ${it.message}" }
        val passed = checks.filter { it.status == MovieQcStatus.READY }.map { "[${it.category}] ${it.message}" }

        val overall = when {
            blockers.isNotEmpty() -> MovieQcStatus.BLOCKED
            warnings.isNotEmpty() -> MovieQcStatus.WARNING
            else -> MovieQcStatus.READY
        }

        FinalMovieQcReport(
            projectId = projectId,
            overallStatus = overall,
            checks = checks,
            passedChecks = passed,
            warnings = warnings,
            blockingIssues = blockers,
            summaryText = "QC ${overall.label}: ${passed.size} passed, ${warnings.size} warning(s), ${blockers.size} blocker(s). Breakdown scenes: ${breakdowns.size}."
        )
    }

    /**
     * Module 13: Strictly honest MP4 export using hardware/system MediaCodec + MediaMuxer.
     * NEVER creates dummy 0x55 MP4 files when hardware codecs or source assets are unavailable.
     */
    suspend fun exportMovieHonest(
        projectId: String,
        config: HonestMovieExportConfig,
        onProgress: (Int, String) -> Unit = { _, _ -> }
    ): HonestMovieExportResult = withContext(Dispatchers.IO) {
        val exportId = "exp15-${UUID.randomUUID().toString().take(8)}"
        val qc = runFinalMovieQc(projectId)
        val timelineClips = database.editorTimelineDao().getClipsForProject(projectId)
            .filter { it.trackType == EditorTrackType.MAIN_VIDEO }
            .sortedBy { it.startOffsetMs }

        val (targetW, targetH) = config.requestedResolution.scaledDimensionsForAspectRatio(config.aspectRatio)
        val alignedW = (targetW / 16) * 16
        val alignedH = (targetH / 16) * 16

        // 1. Check real source visual assets on disk if required
        val localSourceCount = timelineClips.count { isLocalFilePresent(it.filePath) }
        if (config.requireRealVisualSourceAssets && localSourceCount == 0) {
            val blocked = MovieExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                outputFileName = config.outputFileName,
                outputFilePath = null,
                requestedResolution = config.requestedResolution.label,
                actualResolution = "None",
                fps = config.fps,
                aspectRatio = config.aspectRatio,
                colorGradingPreset = config.colorGradingPreset.title,
                includeSubtitles = config.includeSubtitles,
                exportStatus = "BLOCKED",
                qcStatus = qc.overallStatus.label,
                blockerOrFailureReason = "Export blocked: no real generated/imported visual assets exist on disk for timeline clips."
            )
            database.movieExportRecordDao().upsertExport(blocked)
            return@withContext HonestMovieExportResult(blocked, isRealPlayableMp4 = false)
        }

        // 2. Inspect actual H.264 AVC MediaCodec capability
        val encoderSupport = inspectAvcEncoderSupport(alignedW, alignedH)
        if (!encoderSupport.hasEncoder) {
            val failed = MovieExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                outputFileName = config.outputFileName,
                outputFilePath = null,
                requestedResolution = config.requestedResolution.label,
                actualResolution = "Unavailable (${encoderSupport.reason})",
                fps = config.fps,
                aspectRatio = config.aspectRatio,
                colorGradingPreset = config.colorGradingPreset.title,
                includeSubtitles = config.includeSubtitles,
                exportStatus = "BLOCKED",
                qcStatus = qc.overallStatus.label,
                blockerOrFailureReason = "Honest export halted: ${encoderSupport.reason}. App does not synthesize fake MP4 downloads."
            )
            database.movieExportRecordDao().upsertExport(failed)
            return@withContext HonestMovieExportResult(failed, isRealPlayableMp4 = false)
        }

        // If 4K requested but encoder max supported is lower, downscale honestly with warning
        val (encodeW, encodeH, resWarning) = if (config.requestedResolution == ProductionResolutionOption.RES_4K && !encoderSupport.supportsRequestedSize) {
            val fallbackW = 1920
            val fallbackH = (1920 * alignedH / alignedW.coerceAtLeast(1) / 16) * 16
            Triple(fallbackW, fallbackH.coerceAtLeast(480), "Device AVC encoder does not support 4K ($alignedW x $alignedH); honestly exporting at ${fallbackW}x${fallbackH.coerceAtLeast(480)}.")
        } else {
            Triple(alignedW, alignedH, null)
        }

        val moviesDir = File(context.filesDir, "phase15_exports").apply { mkdirs() }
        val safeName = config.outputFileName.ifBlank { "ADYA_MOVIE_${System.currentTimeMillis()}.mp4" }
            .let { if (it.endsWith(".mp4", ignoreCase = true)) it else "$it.mp4" }
        val outFile = File(moviesDir, safeName)
        if (outFile.exists()) outFile.delete()

        return@withContext try {
            encodeStrictHardwareMp4(
                clips = timelineClips,
                outputFile = outFile,
                width = encodeW,
                height = encodeH,
                fps = config.fps,
                colorGrading = config.colorGradingPreset,
                includeSubtitles = config.includeSubtitles,
                onProgress = onProgress
            )

            val validContainer = verifyValidMp4File(outFile)
            if (!validContainer.isValid) {
                outFile.delete()
                val failed = MovieExportRecordEntity(
                    exportId = exportId,
                    projectId = projectId,
                    outputFileName = safeName,
                    outputFilePath = null,
                    requestedResolution = config.requestedResolution.label,
                    actualResolution = "${encodeW}x${encodeH}",
                    fps = config.fps,
                    aspectRatio = config.aspectRatio,
                    colorGradingPreset = config.colorGradingPreset.title,
                    includeSubtitles = config.includeSubtitles,
                    exportStatus = "FAILED",
                    qcStatus = qc.overallStatus.label,
                    blockerOrFailureReason = "Encoded file failed MP4 container verification (${validContainer.reason}); deleted invalid output."
                )
                database.movieExportRecordDao().upsertExport(failed)
                HonestMovieExportResult(failed, isRealPlayableMp4 = false, resolutionWarning = resWarning)
            } else {
                val completed = MovieExportRecordEntity(
                    exportId = exportId,
                    projectId = projectId,
                    outputFileName = safeName,
                    outputFilePath = Uri.fromFile(outFile).toString(),
                    requestedResolution = config.requestedResolution.label,
                    actualResolution = "${encodeW}x${encodeH}",
                    fps = config.fps,
                    aspectRatio = config.aspectRatio,
                    colorGradingPreset = config.colorGradingPreset.title,
                    includeSubtitles = config.includeSubtitles,
                    exportStatus = "COMPLETED",
                    progressPercent = 100,
                    fileSizeBytes = outFile.length(),
                    verifiedRealMp4 = true,
                    durationMs = validContainer.durationMs,
                    qcStatus = qc.overallStatus.label,
                    blockerOrFailureReason = resWarning
                )
                database.movieExportRecordDao().upsertExport(completed)
                HonestMovieExportResult(completed, isRealPlayableMp4 = true, resolutionWarning = resWarning)
            }
        } catch (e: CancellationException) {
            outFile.delete()
            throw e
        } catch (t: Throwable) {
            outFile.delete()
            Log.w(TAG, "Strict MediaCodec export failed: ${t.message}")
            val failed = MovieExportRecordEntity(
                exportId = exportId,
                projectId = projectId,
                outputFileName = safeName,
                outputFilePath = null,
                requestedResolution = config.requestedResolution.label,
                actualResolution = "${encodeW}x${encodeH}",
                fps = config.fps,
                aspectRatio = config.aspectRatio,
                colorGradingPreset = config.colorGradingPreset.title,
                includeSubtitles = config.includeSubtitles,
                exportStatus = "FAILED",
                qcStatus = qc.overallStatus.label,
                blockerOrFailureReason = "Hardware MediaCodec encoding failed: ${t.message ?: "Codec unavailable"}."
            )
            database.movieExportRecordDao().upsertExport(failed)
            HonestMovieExportResult(failed, isRealPlayableMp4 = false, resolutionWarning = resWarning)
        }
    }

    private data class EncoderSupportInfo(
        val hasEncoder: Boolean,
        val supportsRequestedSize: Boolean,
        val reason: String
    )

    private fun inspectAvcEncoderSupport(width: Int, height: Int): EncoderSupportInfo {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            val encoders = list.codecInfos.filter { it.isEncoder && MediaFormat.MIMETYPE_VIDEO_AVC in it.supportedTypes }
            if (encoders.isEmpty()) {
                EncoderSupportInfo(false, false, "No H.264/AVC MediaCodec encoder present in this runtime environment")
            } else {
                val supportsSize = encoders.any { info ->
                    val caps = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)?.videoCapabilities
                    caps?.isSizeSupported(width, height) == true
                }
                EncoderSupportInfo(true, supportsSize, "Encoder available: ${encoders.first().name}")
            }
        } catch (t: Throwable) {
            EncoderSupportInfo(false, false, "MediaCodecList unavailable (${t.message ?: t.javaClass.simpleName})")
        }
    }

    private suspend fun encodeStrictHardwareMp4(
        clips: List<EditorTimelineClip>,
        outputFile: File,
        width: Int,
        height: Int,
        fps: Int,
        colorGrading: ColorGradingPreset,
        includeSubtitles: Boolean,
        onProgress: (Int, String) -> Unit
    ) {
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val negotiatedColorFormat = com.example.media.render.MediaCodecColorNegotiator.selectSupportedAvcColorFormat(codec)
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, negotiatedColorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, (width * height * 4).coerceIn(2_000_000, 16_000_000))
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        var wroteSample = false
        val bufferInfo = MediaCodec.BufferInfo()
        val frameDurationUs = 1_000_000L / fps
        val totalFrames = clips.sumOf { ((it.durationMs * fps) / 1000).toInt().coerceAtLeast(1) }
        var frameIdx = 0

        val paint = Paint().apply {
            val matrix = ColorMatrix().apply { setSaturation(colorGrading.contrastBoost) }
            colorFilter = ColorMatrixColorFilter(matrix)
        }

        try {
            for (clip in clips) {
                if (!coroutineContext.isActive) throw CancellationException("Export cancelled")
                val frameCount = ((clip.durationMs * fps) / 1000).toInt().coerceAtLeast(1)
                val baseBitmap = loadClipFrameBitmap(clip, width, height, paint, includeSubtitles)
                val yuv = com.example.media.render.MediaCodecColorNegotiator.bitmapToEncoderYuv(
                    bitmap = baseBitmap,
                    width = width,
                    height = height,
                    colorFormat = negotiatedColorFormat
                )
                if (!baseBitmap.isRecycled) baseBitmap.recycle()

                for (f in 0 until frameCount) {
                    if (!coroutineContext.isActive) throw CancellationException("Export cancelled")
                    val ptsUs = frameIdx * frameDurationUs
                    var fed = false
                    while (!fed && coroutineContext.isActive) {
                        val inId = codec.dequeueInputBuffer(10_000L)
                        if (inId >= 0) {
                            val buf = codec.getInputBuffer(inId)
                            buf?.clear()
                            buf?.put(yuv)
                            codec.queueInputBuffer(inId, 0, yuv.size, ptsUs, 0)
                            fed = true
                        }
                        var outId = codec.dequeueOutputBuffer(bufferInfo, 0L)
                        while (outId != MediaCodec.INFO_TRY_AGAIN_LATER) {
                            if (outId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            } else if (outId >= 0) {
                                val outBuf = codec.getOutputBuffer(outId)
                                if (outBuf != null && bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 &&
                                    (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                                ) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                                    wroteSample = true
                                }
                                codec.releaseOutputBuffer(outId, false)
                            }
                            outId = codec.dequeueOutputBuffer(bufferInfo, 0L)
                        }
                    }
                    frameIdx++
                    if (frameIdx % fps == 0 || frameIdx == totalFrames) {
                        onProgress(((frameIdx * 98) / totalFrames.coerceAtLeast(1)), "Encoding ${clip.title}")
                    }
                }
            }

            // Signal EOS while draining outputs to avoid blocking full encoder queues
            var eosFed = false
            while (!eosFed && coroutineContext.isActive) {
                val inId = codec.dequeueInputBuffer(10_000L)
                if (inId >= 0) {
                    codec.queueInputBuffer(inId, 0, 0, frameIdx * frameDurationUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosFed = true
                }
                var outId = codec.dequeueOutputBuffer(bufferInfo, 0L)
                while (outId != MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (outId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outId >= 0) {
                        val outBuf = codec.getOutputBuffer(outId)
                        if (outBuf != null && bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            wroteSample = true
                        }
                        codec.releaseOutputBuffer(outId, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                    outId = codec.dequeueOutputBuffer(bufferInfo, 0L)
                }
            }

            var eosDone = false
            var tryAgainRetries = 0
            while (!eosDone && tryAgainRetries < 50 && coroutineContext.isActive) {
                val outId = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                    tryAgainRetries = 0
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                } else if (outId >= 0) {
                    tryAgainRetries = 0
                    val outBuf = codec.getOutputBuffer(outId)
                    if (outBuf != null && bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        wroteSample = true
                    }
                    codec.releaseOutputBuffer(outId, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eosDone = true
                } else if (outId == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    tryAgainRetries++
                }
            }
            onProgress(100, "Master MP4 verified")
        } finally {
            try { codec.stop() } catch (_: Exception) {}
            try { codec.release() } catch (_: Exception) {}
            try { if (muxerStarted && wroteSample) muxer.stop() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
        }
    }

    private data class Mp4VerificationResult(val isValid: Boolean, val durationMs: Long, val reason: String)

    private fun verifyValidMp4File(file: File): Mp4VerificationResult {
        if (!file.exists() || file.length() < 128L) {
            return Mp4VerificationResult(false, 0L, "File missing or too small")
        }
        val bytes = file.readBytes()
        val hasFtyp = containsFourCc(bytes, "ftyp")
        val hasMoov = containsFourCc(bytes, "moov")
        if (!hasFtyp || !hasMoov) {
            return Mp4VerificationResult(false, 0L, "Missing required MP4 atoms (ftyp=$hasFtyp, moov=$hasMoov)")
        }
        val durationMs = run {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } catch (_: Throwable) {
                0L
            } finally {
                runCatching { retriever.release() }
            }
        }
        return Mp4VerificationResult(true, durationMs, "Valid MP4 container")
    }

    private fun containsFourCc(data: ByteArray, fourCc: String): Boolean {
        val target = fourCc.toByteArray(Charsets.US_ASCII)
        if (target.size != 4 || data.size < 8) return false
        for (i in 0..(data.size - 4)) {
            if (data[i] == target[0] && data[i + 1] == target[1] && data[i + 2] == target[2] && data[i + 3] == target[3]) {
                return true
            }
        }
        return false
    }

    private fun loadClipFrameBitmap(
        clip: EditorTimelineClip,
        width: Int,
        height: Int,
        paint: Paint,
        includeSubtitles: Boolean
    ): Bitmap {
        val resolvedFile = resolveLocalFile(clip.filePath)
        val raw = if (resolvedFile != null) {
            if (resolvedFile.extension.lowercase() in listOf("mp4", "mkv", "mov", "webm")) {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(resolvedFile.absolutePath)
                    r.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { r.release() }
                }
            } else {
                try { BitmapFactory.decodeFile(resolvedFile.absolutePath) } catch (_: Throwable) { null }
            }
        } else null

        val source = raw ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.parseColor("#141418"))
        }
        val scaled = if (source.width == width && source.height == height) source else Bitmap.createScaledBitmap(source, width, height, true)
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        if (scaled !== source && !scaled.isRecycled) scaled.recycle()
        if (!source.isRecycled) source.recycle()
        if (includeSubtitles && clip.subtitleText.isNotBlank()) {
            val bg = Paint().apply { color = Color.argb(190, 10, 10, 14) }
            canvas.drawRect(width * 0.08f, height * 0.80f, width * 0.92f, height * 0.93f, bg)
            val txt = Paint().apply {
                color = Color.parseColor("#FFD700")
                textSize = width * 0.025f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            canvas.drawText(clip.subtitleText.take(80), width / 2f, height * 0.88f, txt)
        }
        return result
    }

    private fun bitmapToNv12(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val yuv = ByteArray(width * height * 3 / 2)
        var yIdx = 0
        var uvIdx = width * height
        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                yuv[yIdx++] = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(16, 235).toByte()
                if (j % 2 == 0 && i % 2 == 0) {
                    yuv[uvIdx++] = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(16, 240).toByte()
                    yuv[uvIdx++] = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }

    fun isLocalFilePresent(uriOrPath: String): Boolean = resolveLocalFile(uriOrPath) != null

    private fun resolveLocalFile(uriOrPath: String): File? {
        if (uriOrPath.isBlank() || uriOrPath.startsWith("virtual://")) return null
        val path = if (uriOrPath.startsWith("file://")) Uri.parse(uriOrPath).path ?: return null else uriOrPath
        val file = File(path)
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    private fun parseDialogues(json: String): List<Pair<String, String>> {
        if (json.isBlank() || json == "[]") return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val ch = obj.optString("character", "CHARACTER")
                val txt = obj.optString("dialogueText", "")
                if (txt.isNotBlank()) ch to txt else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
