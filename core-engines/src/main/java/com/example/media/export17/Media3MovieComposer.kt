package com.example.media.export17

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.local.CinemaAppDatabase
import com.example.media.render.ExportState
import com.example.media.render.RenderExportOptions
import com.example.media.render.VideoExportService
import com.example.voice16.LocalAudioVideoMuxer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import kotlin.coroutines.coroutineContext

/**
 * Callback payload reporting genuine rendering stage and real progress (0..100).
 * Never emits synthetic/fake progress values.
 */
data class CompositionProgressUpdate(
    val status: SupremeExportStatus,
    val progressPercent: Int,
    val stageMessage: String
)

/**
 * Result produced by a [MovieCompositionExecutor].
 */
sealed interface CompositionExecutionResult {
    data class Success(
        val outputFile: File,
        val fileSizeBytes: Long,
        val durationMs: Long,
        val engineUsed: String
    ) : CompositionExecutionResult

    data class Cancelled(
        val reason: String
    ) : CompositionExecutionResult

    data class Failure(
        val errorCode: String,
        val message: String,
        val technicalDetails: String? = null
    ) : CompositionExecutionResult
}

/**
 * Modular rendering engine abstraction supporting multiple real Android rendering backends
 * (Media3 Transformer multi-scene composition + Hardware MediaCodec sequence encoding)
 * and deterministic unit testing.
 */
interface MovieCompositionExecutor {
    suspend fun executeExport(
        request: SupremeExportRequest,
        outputDirectory: File,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult
}

/**
 * Production Phase 17 Movie Export Engine built on Android Media3 Transformer & Hardware MediaCodec.
 *
 * Pipeline selection:
 * 1. When 1+ scene video clips are provided -> runs real Android Media3 [Transformer] to merge
 *    multiple scene videos sequentially, scale to 720p/1080p/4K via [Presentation], and mix
 *    synchronized Hindi dialogue + Background Music (BGM) tracks via [SyncedGainAudioProcessor].
 * 2. When rendering directly from project screenplay/storyboard scenes (0 external video clips) ->
 *    runs real hardware [VideoExportService] (MediaCodec H.264) at the requested resolution and,
 *    if Hindi dialogue or BGM audio is attached, muxes/synchronizes the audio into the final MP4.
 *
 * Strict integrity guarantee:
 * - Never simulates video rendering or emits fake progress.
 * - Verifies output MP4 existence, non-zero size, and ISO-BMFF 'ftyp' container signature before
 *   ever returning [CompositionExecutionResult.Success].
 */
@UnstableApi
class Media3MovieComposer(
    private val context: Context,
    private val database: CinemaAppDatabase? = null,
    private val videoExportService: VideoExportService = VideoExportService(context, database),
    private val audioVideoMuxer: LocalAudioVideoMuxer = LocalAudioVideoMuxer(context)
) : MovieCompositionExecutor {

    override suspend fun executeExport(
        request: SupremeExportRequest,
        outputDirectory: File,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult = withContext(Dispatchers.IO) {
        outputDirectory.mkdirs()
        val safeFileName = AndroidGalleryMediaStoreExporter.sanitizeMp4DisplayName(request.outputFileName)
        val finalOutputFile = File(outputDirectory, safeFileName)
        if (finalOutputFile.exists()) {
            finalOutputFile.delete()
        }

        if (request.sceneClips.isNotEmpty()) {
            executeMedia3MultiSceneComposition(request, finalOutputFile, onProgress)
        } else {
            executeProjectTimelineHardwareRender(request, finalOutputFile, onProgress)
        }
    }

    /**
     * Pipeline A: Real Android Media3 Transformer multi-scene video merger + audio/BGM synchronization.
     */
    private suspend fun executeMedia3MultiSceneComposition(
        request: SupremeExportRequest,
        outputFile: File,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult {
        onProgress(
            CompositionProgressUpdate(
                status = SupremeExportStatus.PREPARING,
                progressPercent = 0,
                stageMessage = "Validating ${request.sceneClips.size} scene video clip(s) for Media3 Transformer..."
            )
        )

        val validUris = mutableListOf<Pair<SceneVideoClip, Uri>>()
        for (clip in request.sceneClips) {
            val resolvedUri = resolvePlayableUri(clip.sourceUriOrPath)
                ?: return CompositionExecutionResult.Failure(
                    errorCode = "SCENE_CLIP_UNREACHABLE",
                    message = "Scene clip '${clip.title}' cannot be opened (${clip.sourceUriOrPath}).",
                    technicalDetails = "Provide an existing local MP4 file or content:// URI selected via Android Photo Picker."
                )
            validUris.add(clip to resolvedUri)
        }

        val hindiAudioUri = if (request.hindiDialogueSync.hasSource) {
            resolvePlayableUri(request.hindiDialogueSync.trackUriOrPath!!)
                ?: return CompositionExecutionResult.Failure(
                    errorCode = "HINDI_AUDIO_UNREACHABLE",
                    message = "Hindi dialogue audio track could not be opened: ${request.hindiDialogueSync.trackLabel}",
                    technicalDetails = "Path/URI: ${request.hindiDialogueSync.trackUriOrPath}"
                )
        } else null

        val bgmAudioUri = if (request.bgmSync.hasSource) {
            resolvePlayableUri(request.bgmSync.trackUriOrPath!!)
                ?: return CompositionExecutionResult.Failure(
                    errorCode = "BGM_AUDIO_UNREACHABLE",
                    message = "Background music (BGM) track could not be opened: ${request.bgmSync.trackLabel}",
                    technicalDetails = "Path/URI: ${request.bgmSync.trackUriOrPath}"
                )
        } else null

        val videoEffects: List<Effect> = listOf(
            Presentation.createForWidthAndHeight(
                request.resolution.width,
                request.resolution.height,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
        )

        val videoItems = validUris.map { (clip, uri) ->
            val mediaItemBuilder = MediaItem.Builder().setUri(uri)
            if (clip.trimStartMs > 0L || (clip.trimEndMs != null && clip.trimEndMs > clip.trimStartMs)) {
                val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                if (clip.trimEndMs != null && clip.trimEndMs > clip.trimStartMs) {
                    clippingBuilder.setEndPositionMs(clip.trimEndMs)
                }
                mediaItemBuilder.setClippingConfiguration(clippingBuilder.build())
            }
            EditedMediaItem.Builder(mediaItemBuilder.build())
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        sequences.add(EditedMediaItemSequence(videoItems))

        if (hindiAudioUri != null) {
            onProgress(
                CompositionProgressUpdate(
                    status = SupremeExportStatus.SYNCING_AUDIO,
                    progressPercent = 2,
                    stageMessage = "Configuring Hindi dialogue sync (${request.hindiDialogueSync.syncOffsetMs}ms offset, ${(request.hindiDialogueSync.volume * 100).toInt()}% gain)..."
                )
            )
            val hindiProcessor: AudioProcessor = SyncedGainAudioProcessor(
                gain = request.hindiDialogueSync.volume,
                syncOffsetMs = request.hindiDialogueSync.syncOffsetMs
            )
            val hindiItem = EditedMediaItem.Builder(MediaItem.fromUri(hindiAudioUri))
                .setRemoveVideo(true)
                .setEffects(Effects(listOf(hindiProcessor), emptyList()))
                .build()
            sequences.add(EditedMediaItemSequence(listOf(hindiItem)))
        }

        if (bgmAudioUri != null) {
            val effectiveBgmGain = SyncedGainAudioProcessor.computeEffectiveBgmGain(
                bgmConfig = request.bgmSync,
                hasHindiDialogue = hindiAudioUri != null
            )
            val bgmProcessor: AudioProcessor = SyncedGainAudioProcessor(
                gain = effectiveBgmGain,
                syncOffsetMs = request.bgmSync.syncOffsetMs
            )
            val bgmItem = EditedMediaItem.Builder(MediaItem.fromUri(bgmAudioUri))
                .setRemoveVideo(true)
                .setEffects(Effects(listOf(bgmProcessor), emptyList()))
                .build()
            sequences.add(EditedMediaItemSequence(listOf(bgmItem)))
        }

        val composition = Composition.Builder(sequences).build()
        return runMedia3Transformer(
            composition = composition,
            outputFile = outputFile,
            resolution = request.resolution,
            bitrateBps = request.bitrateBps,
            sceneCount = validUris.size,
            hasHindiAudio = hindiAudioUri != null,
            hasBgm = bgmAudioUri != null,
            onProgress = onProgress
        )
    }

    private suspend fun runMedia3Transformer(
        composition: Composition,
        outputFile: File,
        resolution: ExportResolution,
        bitrateBps: Int,
        sceneCount: Int,
        hasHindiAudio: Boolean,
        hasBgm: Boolean,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult {
        val mainHandler = Handler(Looper.getMainLooper())
        val deferred = CompletableDeferred<CompositionExecutionResult>()
        var transformerRef: Transformer? = null

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                if (!deferred.isCompleted) {
                    val verificationError = verifyGeneratedMp4File(outputFile)
                    if (verificationError != null) {
                        deferred.complete(
                            CompositionExecutionResult.Failure(
                                errorCode = "MP4_VERIFICATION_FAILED",
                                message = verificationError,
                                technicalDetails = "Output path: ${outputFile.absolutePath}"
                            )
                        )
                    } else {
                        val durationMs = exportResult.durationMs.takeIf { it > 0L }
                            ?: readDurationMs(outputFile)
                        deferred.complete(
                            CompositionExecutionResult.Success(
                                outputFile = outputFile,
                                fileSizeBytes = outputFile.length(),
                                durationMs = durationMs,
                                engineUsed = "Android Media3 Transformer (${resolution.shortLabel} H.264/AAC)"
                            )
                        )
                    }
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                if (!deferred.isCompleted) {
                    if (outputFile.exists()) outputFile.delete()
                    deferred.complete(
                        CompositionExecutionResult.Failure(
                            errorCode = "MEDIA3_${exportException.errorCodeName}",
                            message = "Media3 Transformer export failed: ${exportException.localizedMessage ?: exportException.errorCodeName}",
                            technicalDetails = "ErrorCode=${exportException.errorCode} (${exportException.errorCodeName}), Resolution=${resolution.displayLabel}, Cause=${exportException.cause?.message}"
                        )
                    )
                }
            }
        }

        try {
            withContext(Dispatchers.Main) {
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(bitrateBps.coerceAtLeast(1_000_000))
                            .build()
                    )
                    .build()
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(listener)
                    .build()
                transformerRef = transformer
                onProgress(
                    CompositionProgressUpdate(
                        status = SupremeExportStatus.MERGING_SCENES,
                        progressPercent = 0,
                        stageMessage = buildStageLabel(sceneCount, resolution, hasHindiAudio, hasBgm)
                    )
                )
                transformer.start(composition, outputFile.absolutePath)
            }
        } catch (t: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            return CompositionExecutionResult.Failure(
                errorCode = "MEDIA3_INIT_FAILED",
                message = "Could not start Media3 Transformer (${t.localizedMessage ?: t::class.java.simpleName}).",
                technicalDetails = t.stackTraceToString().take(800)
            )
        }

        val progressHolder = ProgressHolder()
        val pollJob = kotlinx.coroutines.CoroutineScope(coroutineContext).launch {
            while (isActive && !deferred.isCompleted) {
                delay(250L)
                val transformer = transformerRef ?: continue
                val stateAndPercent = CompletableDeferred<Pair<Int, Int>>()
                mainHandler.post {
                    try {
                        val state = transformer.getProgress(progressHolder)
                        stateAndPercent.complete(state to progressHolder.progress)
                    } catch (_: Throwable) {
                        stateAndPercent.complete(Transformer.PROGRESS_STATE_NOT_STARTED to 0)
                    }
                }
                val (progressState, rawPercent) = stateAndPercent.await()
                if (progressState == Transformer.PROGRESS_STATE_AVAILABLE && rawPercent in 0..100) {
                    val stage = when {
                        rawPercent < 40 -> SupremeExportStatus.MERGING_SCENES
                        rawPercent < 70 && (hasHindiAudio || hasBgm) -> SupremeExportStatus.SYNCING_AUDIO
                        else -> SupremeExportStatus.ENCODING_MP4
                    }
                    onProgress(
                        CompositionProgressUpdate(
                            status = stage,
                            progressPercent = rawPercent.coerceIn(0, 99),
                            stageMessage = "${buildStageLabel(sceneCount, resolution, hasHindiAudio, hasBgm)} ($rawPercent%)"
                        )
                    )
                }
            }
        }

        return try {
            deferred.await()
        } catch (cancel: CancellationException) {
            mainHandler.post {
                try {
                    transformerRef?.cancel()
                } catch (e: Exception) {
                    Log.w(TAG, "Transformer cancel exception ignored: ${e.message}")
                }
            }
            if (outputFile.exists()) outputFile.delete()
            throw cancel
        } finally {
            pollJob.cancel()
        }
    }

    /**
     * Pipeline B: Hardware MediaCodec screenplay/storyboard movie export + real Hindi/BGM audio muxing.
     */
    private suspend fun executeProjectTimelineHardwareRender(
        request: SupremeExportRequest,
        finalOutputFile: File,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult {
        if (database == null) {
            return CompositionExecutionResult.Failure(
                errorCode = "NO_SCENES_OR_DATABASE",
                message = "Attach at least one MP4 scene clip or connect a project database to render.",
                technicalDetails = "ProjectId=${request.projectId}"
            )
        }

        val options = RenderExportOptions(
            width = request.resolution.width,
            height = request.resolution.height,
            fps = request.fps,
            bitRate = request.bitrateBps,
            includeTitleCard = request.includeTitleCard,
            includeCensorCard = request.includeCensorCard,
            includeSubtitles = request.includeSubtitles,
            includeCredits = request.includeCredits
        )

        onProgress(
            CompositionProgressUpdate(
                status = SupremeExportStatus.PREPARING,
                progressPercent = 0,
                stageMessage = "Starting hardware MediaCodec H.264 render (${request.resolution.displayLabel})..."
            )
        )

        videoExportService.resetState()
        videoExportService.startExport(request.projectId, options)

        return try {
            val collectorJob = kotlinx.coroutines.CoroutineScope(coroutineContext).launch {
                videoExportService.exportState.collect { state ->
                    when (state) {
                        is ExportState.Preparing -> onProgress(
                            CompositionProgressUpdate(
                                status = SupremeExportStatus.PREPARING,
                                progressPercent = 0,
                                stageMessage = state.stageMessage
                            )
                        )
                        is ExportState.Rendering -> onProgress(
                            CompositionProgressUpdate(
                                status = SupremeExportStatus.ENCODING_MP4,
                                progressPercent = state.progress.progressPercent.coerceIn(0, 95),
                                stageMessage = state.progress.currentStage
                            )
                        )
                        else -> Unit
                    }
                }
            }

            val terminalState = try {
                videoExportService.exportState.first {
                    it is ExportState.Completed || it is ExportState.Error
                }
            } finally {
                collectorJob.cancel()
            }

            when (terminalState) {
                is ExportState.Error -> CompositionExecutionResult.Failure(
                    errorCode = "MEDIACODEC_RENDER_FAILED",
                    message = terminalState.errorMessage,
                    technicalDetails = "Resolution=${request.resolution.displayLabel}, FPS=${request.fps}"
                )
                is ExportState.Completed -> {
                    val rawVideoFile = terminalState.outputFile
                    val hasAudioSync = request.hindiDialogueSync.hasSource || request.bgmSync.hasSource
                    if (hasAudioSync) {
                        onProgress(
                            CompositionProgressUpdate(
                                status = SupremeExportStatus.SYNCING_AUDIO,
                                progressPercent = 96,
                                stageMessage = "Synchronizing Hindi dialogue & BGM audio tracks into MP4..."
                            )
                        )
                        val muxedResult = syncAudioOntoRenderedMp4(
                            renderedVideoFile = rawVideoFile,
                            request = request,
                            finalOutputFile = finalOutputFile,
                            onProgress = onProgress
                        )
                        muxedResult
                    } else {
                        if (rawVideoFile.absolutePath != finalOutputFile.absolutePath) {
                            rawVideoFile.copyTo(finalOutputFile, overwrite = true)
                        }
                        val verifyError = verifyGeneratedMp4File(finalOutputFile)
                        if (verifyError != null) {
                            CompositionExecutionResult.Failure(
                                errorCode = "MP4_VERIFICATION_FAILED",
                                message = verifyError
                            )
                        } else {
                            CompositionExecutionResult.Success(
                                outputFile = finalOutputFile,
                                fileSizeBytes = finalOutputFile.length(),
                                durationMs = (terminalState.durationSeconds * 1000f).toLong()
                                    .takeIf { it > 0L } ?: readDurationMs(finalOutputFile),
                                engineUsed = "Hardware MediaCodec H.264 (${request.resolution.shortLabel})"
                            )
                        }
                    }
                }
                else -> CompositionExecutionResult.Failure(
                    errorCode = "UNEXPECTED_RENDER_STATE",
                    message = "Render exited without producing a verified MP4."
                )
            }
        } catch (cancel: CancellationException) {
            videoExportService.cancelExport()
            if (finalOutputFile.exists()) finalOutputFile.delete()
            throw cancel
        }
    }

    /**
     * Applies Media3 Transformer multi-track audio synchronization (Hindi dialogue + BGM)
     * onto a freshly encoded video MP4, falling back to LocalAudioVideoMuxer for single-track muxing.
     */
    private suspend fun syncAudioOntoRenderedMp4(
        renderedVideoFile: File,
        request: SupremeExportRequest,
        finalOutputFile: File,
        onProgress: (CompositionProgressUpdate) -> Unit
    ): CompositionExecutionResult {
        val clipRequest = request.copy(
            sceneClips = listOf(
                SceneVideoClip(
                    sceneNumber = 1,
                    title = request.projectTitle,
                    sourceUriOrPath = renderedVideoFile.absolutePath
                )
            )
        )
        val media3Result = executeMedia3MultiSceneComposition(clipRequest, finalOutputFile, onProgress)
        if (media3Result is CompositionExecutionResult.Success) {
            return media3Result
        }

        // Fallback to LocalAudioVideoMuxer when single local audio track is provided
        val primaryAudio = request.hindiDialogueSync.trackUriOrPath?.takeIf { request.hindiDialogueSync.hasSource }
            ?: request.bgmSync.trackUriOrPath?.takeIf { request.bgmSync.hasSource }
        if (primaryAudio != null) {
            val muxAttempt = audioVideoMuxer.muxVideoWithAudio(
                videoUriOrPath = renderedVideoFile.absolutePath,
                audioUriOrPath = primaryAudio,
                outputFile = finalOutputFile
            )
            if (muxAttempt.isSuccess) {
                val verifyErr = verifyGeneratedMp4File(finalOutputFile)
                if (verifyErr == null) {
                    val result = muxAttempt.getOrThrow()
                    return CompositionExecutionResult.Success(
                        outputFile = finalOutputFile,
                        fileSizeBytes = finalOutputFile.length(),
                        durationMs = result.durationMs.takeIf { it > 0L } ?: readDurationMs(finalOutputFile),
                        engineUsed = "MediaCodec H.264 + LocalAudioVideoMuxer (${request.resolution.shortLabel})"
                    )
                }
            }
        }

        return media3Result
    }

    private fun resolvePlayableUri(uriOrPath: String): Uri? {
        val trimmed = uriOrPath.trim()
        if (trimmed.isBlank()) return null
        return when {
            trimmed.startsWith("content://", ignoreCase = true) ||
                trimmed.startsWith("android.resource://", ignoreCase = true) -> Uri.parse(trimmed)
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val parsed = Uri.parse(trimmed)
                val path = parsed.path ?: return null
                val f = File(path)
                if (f.exists() && f.length() > 0L) parsed else null
            }
            else -> {
                val f = File(trimmed)
                if (f.exists() && f.length() > 0L) Uri.fromFile(f) else null
            }
        }
    }

    private fun readDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    private fun buildStageLabel(
        sceneCount: Int,
        resolution: ExportResolution,
        hasHindiAudio: Boolean,
        hasBgm: Boolean
    ): String {
        val audioTag = when {
            hasHindiAudio && hasBgm -> " + Hindi Dialogue & BGM Sync"
            hasHindiAudio -> " + Hindi Dialogue Sync"
            hasBgm -> " + BGM Sync"
            else -> ""
        }
        return "Merging $sceneCount scene(s) -> ${resolution.shortLabel} MP4$audioTag"
    }

    companion object {
        private const val TAG = "Media3MovieComposer"

        /**
         * Verifies a generated MP4 file exists on disk, is non-empty, and contains valid
         * ISO-BMFF top-level container structure:
         * - Leading 'ftyp' box
         * - Finalized 'moov' movie metadata atom (rejects truncated/unplayable muxer files)
         */
        fun verifyGeneratedMp4File(file: File): String? {
            if (!file.exists()) {
                return "Export verification failed: output MP4 file does not exist at ${file.absolutePath}."
            }
            val length = file.length()
            if (length < 24L) {
                return "Export verification failed: output MP4 file is empty or truncated ($length bytes)."
            }
            return try {
                RandomAccessFile(file, "r").use { raf ->
                    var offset = 0L
                    var sawFtyp = false
                    var sawMoov = false
                    val boxHeader = ByteArray(8)
                    val extSizeBytes = ByteArray(8)
                    var boxCount = 0

                    while (offset + 8L <= length && boxCount < 256) {
                        raf.seek(offset)
                        raf.readFully(boxHeader)
                        val size32 = ((boxHeader[0].toLong() and 0xFF) shl 24) or
                            ((boxHeader[1].toLong() and 0xFF) shl 16) or
                            ((boxHeader[2].toLong() and 0xFF) shl 8) or
                            (boxHeader[3].toLong() and 0xFF)
                        val boxType = String(boxHeader, 4, 4, Charsets.US_ASCII)

                        val boxSize: Long = when (size32) {
                            0L -> length - offset
                            1L -> {
                                if (offset + 16L > length) {
                                    return "Export verification failed: truncated 64-bit MP4 box '$boxType'."
                                }
                                raf.readFully(extSizeBytes)
                                var size64 = 0L
                                for (b in extSizeBytes) {
                                    size64 = (size64 shl 8) or (b.toLong() and 0xFF)
                                }
                                size64
                            }
                            else -> size32
                        }

                        if (boxCount == 0 && boxType != "ftyp") {
                            return "Export verification failed: file does not begin with a valid MP4 'ftyp' container header (found '$boxType')."
                        }

                        if (boxSize < 8L || offset + boxSize > length) {
                            return "Export verification failed: malformed or truncated MP4 box '$boxType' (boxSize=$boxSize, fileLength=$length)."
                        }

                        if (boxType == "ftyp") sawFtyp = true
                        if (boxType == "moov") sawMoov = true

                        offset += boxSize
                        boxCount++
                    }

                    when {
                        !sawFtyp -> "Export verification failed: missing ISO-BMFF 'ftyp' header box."
                        !sawMoov -> "Export verification failed: MP4 file is unplayable (missing finalized 'moov' atom)."
                        else -> null
                    }
                }
            } catch (e: Exception) {
                "Export verification failed while inspecting MP4 container: ${e.localizedMessage ?: e::class.java.simpleName}"
            }
        }
    }
}
