package com.example.movietransform73

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real Media3 Transformer rendering engine for on-device movie post-processing
 * (scene trim, color grade, warmth/exposure/saturation/contrast adjustments, H.264/AAC MP4 export)
 * plus honest GPU handoff reporting for heavy generative face/full-body/lip-sync swaps.
 *
 * Original imported movie files are NEVER modified or overwritten.
 */
class MovieTransformationRenderEngine(
    private val context: Context,
    private val analyzer: MovieIntelligenceAnalyzer = MovieIntelligenceAnalyzer()
) {

    @OptIn(UnstableApi::class)
    suspend fun renderModifiedMovie(
        project: TransformationProject,
        onProgress: (Float, String) -> Unit
    ): Result<RenderVerificationReport> = runCatching {
        val safety = MovieTransformationSafetyGate.evaluate(project)
        require(safety.isAllowed) {
            "Render blocked by safety gate: ${safety.blockers.first()}"
        }
        val media = project.mediaInfo ?: error("No source movie imported.")
        val sourceFile = File(media.originalCopyPath)
        require(sourceFile.exists() && sourceFile.length() > 0L) {
            "Original movie copy is missing: ${sourceFile.name}"
        }

        val pendingGpuTasks = collectPendingCloudGpuTasks(project)
        val outDir = File(context.filesDir, "movie_transformation_studio/renders/${project.projectId}").apply {
            mkdirs()
        }
        val outputFile = File(outDir, "modified_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val vfx = project.vfxConfig
        val videoEffects = mutableListOf<Effect>()
        if (vfx.enableColorGrade || vfx.enableLightingMatch || vfx.enableCinematicPostProcess) {
            val contrastNorm = (vfx.contrastMultiplier - 1.0f).coerceIn(-0.6f, 0.6f)
            if (kotlin.math.abs(contrastNorm) > 0.01f) {
                videoEffects += Contrast(contrastNorm)
            }
            val satAdjust = ((vfx.saturationMultiplier - 1.0f) * 100f).coerceIn(-100f, 100f)
            if (kotlin.math.abs(satAdjust) > 1f) {
                videoEffects += HslAdjustment.Builder()
                    .adjustSaturation(satAdjust)
                    .build()
            }
            val redScale = (1.0f + vfx.exposureDelta * 0.2f + vfx.warmthShift * 0.25f).coerceIn(0.6f, 1.5f)
            val greenScale = (1.0f + vfx.exposureDelta * 0.2f).coerceIn(0.6f, 1.5f)
            val blueScale = (1.0f + vfx.exposureDelta * 0.2f - vfx.warmthShift * 0.25f).coerceIn(0.6f, 1.5f)
            videoEffects += RgbAdjustment.Builder()
                .setRedScale(redScale)
                .setGreenScale(greenScale)
                .setBlueScale(blueScale)
                .build()
        }

        val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
        val trimStart = vfx.selectedTrimStartMs.coerceAtLeast(0L)
        val trimEnd = vfx.selectedTrimEndMs
        if (trimStart > 0L) {
            clippingBuilder.setStartPositionMs(trimStart)
        }
        if (trimEnd > trimStart && trimEnd <= media.durationMs) {
            clippingBuilder.setEndPositionMs(trimEnd)
        }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(sourceFile))
            .setClippingConfiguration(clippingBuilder.build())
            .build()

        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        onProgress(0.1f, "Starting Media3 Transformer...")
        runMedia3Transform(editedItem, outputFile, onProgress)

        onProgress(0.95f, "Verifying rendered MP4 integrity & SHA-256...")
        val verifiedInfo = withContext(Dispatchers.IO) {
            analyzer.inspectLocalFile(outputFile, outputFile.toURI().toString(), outputFile.name)
        }
        require(verifiedInfo.fileSizeBytes > 0L && analyzer.hasMp4FtypBox(outputFile)) {
            "Rendered output failed ISO-BMFF MP4 verification."
        }

        RenderVerificationReport(
            outputFilePath = outputFile.absolutePath,
            fileSizeBytes = verifiedInfo.fileSizeBytes,
            sha256 = verifiedInfo.sha256,
            hasValidMp4Container = true,
            videoCodec = verifiedInfo.videoCodec,
            audioCodec = verifiedInfo.audioCodec,
            durationMs = verifiedInfo.durationMs,
            width = verifiedInfo.width,
            height = verifiedInfo.height,
            syntheticMediaLabeled = project.rightsAttestation.syntheticMediaLabelEnabled,
            renderMode = if (pendingGpuTasks.isEmpty()) "LOCAL_MEDIA3_TRANSFORMER" else "LOCAL_MEDIA3_WITH_CLOUD_GPU_PENDING",
            pendingGpuTasks = pendingGpuTasks
        )
    }

    fun collectPendingCloudGpuTasks(project: TransformationProject): List<String> {
        val pending = mutableListOf<String>()
        val vfx = project.vfxConfig
        val hasCharRefs = project.characters.any { it.referencePhotos.isNotEmpty() }
        if (vfx.enableFaceReplacement && hasCharRefs) {
            pending += "Consented Face Replacement (run InsightFace/LivePortrait in Colab T4 notebook)"
        }
        if (vfx.enableFullBodyReplacement && hasCharRefs) {
            pending += "Full-Body Character Transformation (run ControlNet/MimicMotion in Colab T4 notebook)"
        }
        if (vfx.enableCostumeChange || vfx.enableHairStyleChange) {
            pending += "Costume/Hair Generative Restyle (run diffusion inpainting in Colab T4 notebook)"
        }
        if (vfx.enableBackgroundReplacement && vfx.backgroundPrompt.isNotBlank()) {
            pending += "AI Background Replacement (run matting + Wan2.1/SDXL in Colab T4 notebook)"
        }
        if (vfx.enableLipSyncAlignment && project.voiceTracks.isNotEmpty()) {
            pending += "Neural Lip-Sync Alignment (run MuseTalk/Wav2Lip in Colab T4 notebook)"
        }
        return pending
    }

    @OptIn(UnstableApi::class)
    private suspend fun runMedia3Transform(
        editedMediaItem: EditedMediaItem,
        outputFile: File,
        onProgress: (Float, String) -> Unit
    ) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<Unit> { cont ->
            val progressHolder = ProgressHolder()
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            var finished = false
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        finished = true
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        finished = true
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()

            transformer.start(editedMediaItem, outputFile.absolutePath)

            var progressTick = 0.15f
            val runnable = object : Runnable {
                override fun run() {
                    if (finished || !cont.isActive) return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        val frac = (progressHolder.progress / 100f).coerceIn(0.1f, 0.92f)
                        onProgress(frac, "Rendering video frames ${(frac * 100).toInt()}%...")
                    } else {
                        progressTick = (progressTick + 0.04f).coerceAtMost(0.85f)
                        onProgress(progressTick, "Processing Media3 pipeline...")
                    }
                    handler.postDelayed(this, 350L)
                }
            }
            handler.postDelayed(runnable, 350L)

            cont.invokeOnCancellation {
                finished = true
                handler.removeCallbacks(runnable)
                runCatching { transformer.cancel() }
            }
        }
    }
}
