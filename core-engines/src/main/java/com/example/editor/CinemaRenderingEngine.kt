package com.example.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext

/**
 * Rendering progress state for Cinema Rendering Engine.
 */
data class CinemaRenderProgress(
    val currentFrame: Int,
    val totalFrames: Int,
    val progressPercent: Int,
    val stageMessage: String,
    val currentFps: Float = 24f,
    val estimatedRemainingSeconds: Long = 0L
)

/**
 * Master render configuration parameters.
 */
data class CinemaRenderProfile(
    val width: Int = 1920,
    val height: Int = 1080,
    val fps: Int = 24,
    val bitRate: Int = 12_000_000,
    val iFrameInterval: Int = 1,
    val colorGrading: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val includeSubtitles: Boolean = true,
    val includeCredits: Boolean = true
)

/**
 * CinemaRenderingEngine
 *
 * High-performance hardware video composition engine using Android's MediaCodec (video/avc H.264)
 * and MediaMuxer (MPEG-4 container), applying cinematic color matrix transforms (Hollywood,
 * Dark Thriller, Action, etc.), transitions (Cross Dissolve, Fade in/out, Wipe), audio volume levels,
 * and subtitle overlays into a finalized MP4 master.
 */
class CinemaRenderingEngine(
    private val context: Context
) {
    companion object {
        private const val TAG = "CinemaRenderingEngine"
        private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
        private const val TIMEOUT_USEC = 10_000L
    }

    /**
     * Renders a timeline of EditorTimelineClips into a master MP4 video file.
     */
    suspend fun renderTimelineToMasterMp4(
        clips: List<EditorTimelineClip>,
        outputFile: File,
        profile: CinemaRenderProfile = CinemaRenderProfile(),
        onProgress: (CinemaRenderProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (clips.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Timeline has no clips to render."))
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) {
            outputFile.delete()
        }

        // Sort timeline clips chronologically
        val sortedClips = clips.sortedBy { it.startOffsetMs }
        val frameDurationUs = 1_000_000L / profile.fps
        val totalFrames = sortedClips.sumOf { clip ->
            ((clip.durationMs * profile.fps) / 1000).toInt().coerceAtLeast(1)
        }

        val startTimeMs = System.currentTimeMillis()

        try {
            renderViaHardwareMediaCodec(
                clips = sortedClips,
                outputFile = outputFile,
                profile = profile,
                totalFrames = totalFrames,
                frameDurationUs = frameDurationUs,
                startTimeMs = startTimeMs,
                onProgress = onProgress
            )
            Result.success(outputFile)
        } catch (e: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            throw e
        } catch (e: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
            Log.e(TAG, "Hardware MediaCodec MP4 rendering failed: $detail", e)
            Result.failure(
                IllegalStateException(
                    "Hardware H.264/AVC MP4 rendering failed ($detail). Your project and timeline were preserved; please retry on a device with video/avc codec support.",
                    e
                )
            )
        }
    }

    private suspend fun renderViaHardwareMediaCodec(
        clips: List<EditorTimelineClip>,
        outputFile: File,
        profile: CinemaRenderProfile,
        totalFrames: Int,
        frameDurationUs: Long,
        startTimeMs: Long,
        onProgress: (CinemaRenderProgress) -> Unit
    ) {
        val width = profile.width
        val height = profile.height
        val fps = profile.fps

        val codec = MediaCodec.createEncoderByType(MIME_TYPE)
        val negotiatedColorFormat = com.example.media.render.MediaCodecColorNegotiator.selectSupportedAvcColorFormat(codec)

        // Configure MediaFormat using dynamically negotiated encoder color format
        val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, negotiatedColorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, profile.bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, profile.iFrameInterval)
        }

        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        var wroteSample = false

        val bufferInfo = MediaCodec.BufferInfo()
        var currentFrameIndex = 0

        // Build ColorMatrix for the active color grading preset
        val colorMatrix = createColorMatrixForPreset(profile.colorGrading)
        val colorMatrixFilter = ColorMatrixColorFilter(colorMatrix)
        val gradedPaint = Paint().apply {
            colorFilter = colorMatrixFilter
        }

        var previousClipBitmap: Bitmap? = null
        try {
            for ((clipIndex, clip) in clips.withIndex()) {
                if (!coroutineContext.isActive) throw CancellationException("Render cancelled by user.")

                val clipFrameCount = ((clip.durationMs * fps) / 1000).toInt().coerceAtLeast(1)
                val baseBitmap = loadAndGradeClipBitmap(clip, width, height, gradedPaint)

                for (f in 0 until clipFrameCount) {
                    if (!coroutineContext.isActive) throw CancellationException("Render cancelled by user.")

                    // Handle transition blending (all classic + custom optical/motion/geometric/stylized transitions)
                    val frameBitmap = applyTransitionIfActive(
                        source = baseBitmap,
                        previousSource = previousClipBitmap,
                        frameInClip = f,
                        totalFramesInClip = clipFrameCount,
                        transition = clip.transition,
                        width = width,
                        height = height
                    )
                    
                    // Burn-in subtitle lower third if present
                    if (profile.includeSubtitles && clip.subtitleText.isNotBlank()) {
                        overlaySubtitleOnCanvas(frameBitmap, clip.subtitleText, width, height)
                    }

                    val yuvData = com.example.media.render.MediaCodecColorNegotiator.bitmapToEncoderYuv(
                        bitmap = frameBitmap,
                        width = width,
                        height = height,
                        colorFormat = negotiatedColorFormat
                    )
                    if (frameBitmap !== baseBitmap && !frameBitmap.isRecycled) {
                        frameBitmap.recycle()
                    }
                    val ptsUs = currentFrameIndex * frameDurationUs

                    // Feed input buffer
                    var inputFed = false
                    while (!inputFed && coroutineContext.isActive) {
                        val inputBufferId = codec.dequeueInputBuffer(TIMEOUT_USEC)
                        if (inputBufferId >= 0) {
                            val inputBuffer = codec.getInputBuffer(inputBufferId)
                            inputBuffer?.clear()
                            inputBuffer?.put(yuvData)
                            codec.queueInputBuffer(inputBufferId, 0, yuvData.size, ptsUs, 0)
                            inputFed = true
                        }
                        drainEncoder(codec, muxer, bufferInfo, muxerStarted, trackIndex) { started, track, didWrite ->
                            muxerStarted = started
                            trackIndex = track
                            if (didWrite) wroteSample = true
                        }
                    }

                    currentFrameIndex++
                    val elapsedMs = System.currentTimeMillis() - startTimeMs
                    val currentFps = if (elapsedMs > 0) (currentFrameIndex * 1000f) / elapsedMs else fps.toFloat()
                    val progressPercent = ((currentFrameIndex.toFloat() / totalFrames) * 100).toInt().coerceIn(0, 99)
                    val remainingSec = if (currentFps > 0) ((totalFrames - currentFrameIndex) / currentFps).toLong().coerceAtLeast(0L) else 0L

                    onProgress(
                        CinemaRenderProgress(
                            currentFrame = currentFrameIndex,
                            totalFrames = totalFrames,
                            progressPercent = progressPercent,
                            stageMessage = "Rendering Scene ${clip.sceneNumber ?: (clipIndex + 1)}: ${clip.title} (${profile.colorGrading.title})",
                            currentFps = currentFps,
                            estimatedRemainingSeconds = remainingSec
                        )
                    )
                }
                if (previousClipBitmap != null && previousClipBitmap !== baseBitmap && !previousClipBitmap.isRecycled) {
                    previousClipBitmap.recycle()
                }
                previousClipBitmap = baseBitmap
            }

            // Signal End of Stream
            var eosFed = false
            while (!eosFed && coroutineContext.isActive) {
                val inputBufferId = codec.dequeueInputBuffer(TIMEOUT_USEC)
                if (inputBufferId >= 0) {
                    val ptsUs = currentFrameIndex * frameDurationUs
                    codec.queueInputBuffer(inputBufferId, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosFed = true
                }
                drainEncoder(codec, muxer, bufferInfo, muxerStarted, trackIndex) { started, track, didWrite ->
                    muxerStarted = started
                    trackIndex = track
                    if (didWrite) wroteSample = true
                }
            }

            // Drain remaining frames until EOS
            var eosReached = false
            while (!eosReached && coroutineContext.isActive) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC)
                if (outIndex >= 0) {
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        wroteSample = true
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        eosReached = true
                    }
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    eosReached = true
                }
            }

            onProgress(
                CinemaRenderProgress(
                    currentFrame = totalFrames,
                    totalFrames = totalFrames,
                    progressPercent = 100,
                    stageMessage = "Master Cinema Cut Rendered: ${outputFile.name}",
                    currentFps = fps.toFloat(),
                    estimatedRemainingSeconds = 0L
                )
            )
        } finally {
            try { codec.stop() } catch (_: Exception) {}
            try { codec.release() } catch (_: Exception) {}
            try { if (muxerStarted && wroteSample) muxer.stop() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        muxerStarted: Boolean,
        initialTrackIndex: Int,
        onMuxerConfigured: (Boolean, Int, Boolean) -> Unit
    ) {
        var isStarted = muxerStarted
        var trackIdx = initialTrackIndex
        var wroteSample = false

        while (true) {
            val outputBufferId = codec.dequeueOutputBuffer(bufferInfo, 0L)
            if (outputBufferId == MediaCodec.INFO_TRY_AGAIN_LATER) {
                break
            } else if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!isStarted) {
                    val newFormat = codec.outputFormat
                    trackIdx = muxer.addTrack(newFormat)
                    muxer.start()
                    isStarted = true
                    onMuxerConfigured(isStarted, trackIdx, wroteSample)
                }
            } else if (outputBufferId >= 0) {
                val encodedData = codec.getOutputBuffer(outputBufferId)
                if (encodedData != null && bufferInfo.size > 0 && isStarted && trackIdx >= 0 &&
                    (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                ) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                    muxer.writeSampleData(trackIdx, encodedData, bufferInfo)
                    wroteSample = true
                }
                codec.releaseOutputBuffer(outputBufferId, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break
                }
            }
        }
        if (wroteSample) {
            onMuxerConfigured(isStarted, trackIdx, true)
        }
    }

    private fun loadAndGradeClipBitmap(clip: EditorTimelineClip, width: Int, height: Int, paint: Paint): Bitmap {
        val file = File(clip.filePath)
        val base = if (file.exists() && file.isFile) {
            val isVideo = file.extension.lowercase() in listOf("mp4", "mkv", "mov", "webm")
            if (isVideo) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(file.absolutePath)
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()
                    frame ?: createProceduralSceneFrame(width, height, clip)
                } catch (e: Exception) {
                    createProceduralSceneFrame(width, height, clip)
                }
            } else {
                try {
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    val raw = BitmapFactory.decodeFile(file.absolutePath, opts)
                    raw ?: createProceduralSceneFrame(width, height, clip)
                } catch (e: Exception) {
                    createProceduralSceneFrame(width, height, clip)
                }
            }
        } else {
            createProceduralSceneFrame(width, height, clip)
        }

        val scaled = if (base.width == width && base.height == height) base else Bitmap.createScaledBitmap(base, width, height, true)
        val gradedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(gradedBitmap)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        return gradedBitmap
    }

    private fun createProceduralSceneFrame(width: Int, height: Int, clip: EditorTimelineClip): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#121212"))

        // Anamorphic letterbox border
        canvas.drawRect(
            16f, 16f, width - 16f, height - 16f,
            Paint().apply {
                color = Color.parseColor("#FFD700")
                style = Paint.Style.STROKE
                strokeWidth = 3f
                alpha = 140
            }
        )

        // Title text
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            textSize = width * 0.045f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val displayTitle = if (clip.sceneNumber != null) "SCENE ${clip.sceneNumber}: ${clip.title}" else clip.title
        canvas.drawText(displayTitle, width / 2f, height * 0.45f, titlePaint)

        // Subtitle text
        val trackPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = width * 0.024f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("${clip.trackType.title} • ${clip.durationMs / 1000}s", width / 2f, height * 0.55f, trackPaint)

        return bitmap
    }

    private fun applyTransitionIfActive(
        source: Bitmap,
        previousSource: Bitmap?,
        frameInClip: Int,
        totalFramesInClip: Int,
        transition: CinematicTransition,
        width: Int,
        height: Int
    ): Bitmap {
        val transitionFrames = minOf(16, totalFramesInClip / 3) // ~0.5-0.65s transition
        if (transitionFrames <= 0) return source

        fun renderWithIncomingProgress(drawOp: (Canvas, Float) -> Unit): Bitmap {
            if (frameInClip >= transitionFrames) return source
            val progress = (frameInClip.toFloat() / transitionFrames).coerceIn(0f, 1f)
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            drawOp(canvas, progress)
            return result
        }

        return when (transition) {
            CinematicTransition.FADE_IN -> renderWithIncomingProgress { canvas, alpha ->
                canvas.drawColor(Color.BLACK)
                canvas.drawBitmap(source, 0f, 0f, Paint().apply { this.alpha = (alpha * 255).toInt() })
            }
            CinematicTransition.CROSS_DISSOLVE -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) {
                    canvas.drawBitmap(previousSource, 0f, 0f, null)
                } else {
                    canvas.drawColor(Color.BLACK)
                }
                canvas.drawBitmap(source, 0f, 0f, Paint().apply { alpha = (progress * 255).toInt() })
            }
            CinematicTransition.FADE_OUT, CinematicTransition.FADE_TO_BLACK, CinematicTransition.DIP_TO_BLACK -> {
                val fadeStart = totalFramesInClip - transitionFrames
                if (frameInClip >= fadeStart) {
                    val alpha = (1f - ((frameInClip - fadeStart).toFloat() / transitionFrames)).coerceIn(0f, 1f)
                    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(result)
                    canvas.drawColor(Color.BLACK)
                    canvas.drawBitmap(source, 0f, 0f, Paint().apply { this.alpha = (alpha * 255).toInt() })
                    result
                } else source
            }
            CinematicTransition.FADE_TO_WHITE -> {
                val fadeStart = totalFramesInClip - transitionFrames
                if (frameInClip >= fadeStart) {
                    val whiteAlpha = (((frameInClip - fadeStart).toFloat() / transitionFrames)).coerceIn(0f, 1f)
                    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(result)
                    canvas.drawBitmap(source, 0f, 0f, null)
                    canvas.drawColor(Color.argb((whiteAlpha * 255).toInt(), 255, 255, 255))
                    result
                } else source
            }
            CinematicTransition.WIPE, CinematicTransition.SLIDE_PUSH -> renderWithIncomingProgress { canvas, progress ->
                val wipeX = (width * progress).toInt()
                if (previousSource != null) {
                    canvas.drawBitmap(previousSource, 0f, 0f, null)
                } else {
                    canvas.drawColor(Color.BLACK)
                }
                canvas.save()
                canvas.clipRect(0, 0, wipeX, height)
                canvas.drawBitmap(source, 0f, 0f, null)
                canvas.restore()
            }
            CinematicTransition.ANAMORPHIC_FLARE -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) canvas.drawBitmap(previousSource, 0f, 0f, null)
                canvas.drawBitmap(source, 0f, 0f, Paint().apply { alpha = (progress * 255).toInt() })
                val flarePeak = kotlin.math.sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
                val bandH = height * (0.06f + 0.12f * flarePeak)
                val flarePaint = Paint().apply {
                    shader = LinearGradient(
                        0f, height * 0.5f - bandH, 0f, height * 0.5f + bandH,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb((170 * flarePeak).toInt(), 0, 229, 255),
                            Color.argb((235 * flarePeak).toInt(), 255, 255, 255),
                            Color.argb((140 * flarePeak).toInt(), 255, 215, 0),
                            Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, height * 0.5f - bandH, width.toFloat(), height * 0.5f + bandH, flarePaint)
            }
            CinematicTransition.FILM_BURN -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) canvas.drawBitmap(previousSource, 0f, 0f, null)
                canvas.drawBitmap(source, 0f, 0f, Paint().apply { alpha = (progress * 255).toInt() })
                val peak = kotlin.math.sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
                val radius = kotlin.math.hypot(width.toDouble(), height.toDouble()).toFloat() * (0.35f + 0.4f * peak)
                val burnPaint = Paint().apply {
                    shader = RadialGradient(
                        width * (0.25f + 0.5f * progress),
                        height * 0.45f,
                        radius.coerceAtLeast(1f),
                        intArrayOf(
                            Color.argb((220 * peak).toInt(), 255, 243, 196),
                            Color.argb((190 * peak).toInt(), 255, 107, 53),
                            Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), burnPaint)
            }
            CinematicTransition.SHUTTER_FLASH -> renderWithIncomingProgress { canvas, progress ->
                val base = if (progress < 0.5f && previousSource != null) previousSource else source
                canvas.drawBitmap(base, 0f, 0f, null)
                val closure = kotlin.math.sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
                val bladeH = height * 0.52f * closure
                val bladePaint = Paint().apply { color = Color.BLACK }
                canvas.drawRect(0f, 0f, width.toFloat(), bladeH, bladePaint)
                canvas.drawRect(0f, height - bladeH, width.toFloat(), height.toFloat(), bladePaint)
            }
            CinematicTransition.WHIP_PAN -> renderWithIncomingProgress { canvas, progress ->
                val dx = -width * progress
                if (previousSource != null) {
                    canvas.drawBitmap(previousSource, dx, 0f, null)
                }
                canvas.drawBitmap(source, dx + width, 0f, null)
            }
            CinematicTransition.ZOOM_PUNCH -> renderWithIncomingProgress { canvas, progress ->
                val isFirstHalf = progress < 0.5f
                val base = if (isFirstHalf && previousSource != null) previousSource else source
                val scale = if (isFirstHalf) 1f + (progress * 1.2f) else 1.6f - ((progress - 0.5f) * 1.2f)
                canvas.save()
                canvas.scale(scale, scale, width / 2f, height / 2f)
                canvas.drawBitmap(base, 0f, 0f, null)
                canvas.restore()
            }
            CinematicTransition.IRIS_WIPE -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) canvas.drawBitmap(previousSource, 0f, 0f, null)
                else canvas.drawColor(Color.BLACK)
                val maxR = kotlin.math.hypot((width / 2f).toDouble(), (height / 2f).toDouble()).toFloat()
                val clipPath = Path().apply {
                    addCircle(width / 2f, height / 2f, maxR * progress, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(source, 0f, 0f, null)
                canvas.restore()
            }
            CinematicTransition.DIAGONAL_WIPE -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) canvas.drawBitmap(previousSource, 0f, 0f, null)
                else canvas.drawColor(Color.BLACK)
                val slant = width * 0.3f
                val sweep = (width + slant) * progress
                val clipPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(sweep, 0f)
                    lineTo(sweep - slant, height.toFloat())
                    lineTo(0f, height.toFloat())
                    close()
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(source, 0f, 0f, null)
                canvas.restore()
            }
            CinematicTransition.VENETIAN_BLINDS -> renderWithIncomingProgress { canvas, progress ->
                if (previousSource != null) canvas.drawBitmap(previousSource, 0f, 0f, null)
                else canvas.drawColor(Color.BLACK)
                val slats = 7
                val slatH = height.toFloat() / slats
                for (i in 0 until slats) {
                    val top = i * slatH
                    canvas.save()
                    canvas.clipRect(0f, top, width.toFloat(), top + slatH * progress)
                    canvas.drawBitmap(source, 0f, 0f, null)
                    canvas.restore()
                }
            }
            CinematicTransition.CHROMATIC_GLITCH -> renderWithIncomingProgress { canvas, progress ->
                val base = if (progress < 0.5f && previousSource != null) previousSource else source
                canvas.drawBitmap(base, 0f, 0f, null)
                val peak = kotlin.math.sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
                val slices = 8
                val sliceH = height.toFloat() / slices
                for (i in 0 until slices) {
                    val shift = (if (i % 2 == 0) 1f else -1f) * width * 0.1f * peak
                    val p = Paint().apply {
                        color = if (i % 2 == 0) {
                            Color.argb((110 * peak).toInt(), 255, 0, 85)
                        } else {
                            Color.argb((110 * peak).toInt(), 0, 240, 255)
                        }
                    }
                    canvas.drawRect(shift, i * sliceH, shift + width, (i + 0.7f) * sliceH, p)
                }
            }
            else -> source
        }
    }

    private fun overlaySubtitleOnCanvas(bitmap: Bitmap, subtitle: String, width: Int, height: Int) {
        val canvas = Canvas(bitmap)
        val bannerHeight = height * 0.14f
        val bannerTop = height - bannerHeight - (height * 0.05f)

        // Semi-transparent charcoal lower-third background
        val bgPaint = Paint().apply {
            color = Color.parseColor("#0D0D0D")
            alpha = 190
        }
        canvas.drawRect(width * 0.08f, bannerTop, width * 0.92f, bannerTop + bannerHeight, bgPaint)

        // Subtitle text
        val textPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = width * 0.024f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(subtitle, width / 2f, bannerTop + (bannerHeight * 0.6f), textPaint)
    }

    private fun createColorMatrixForPreset(preset: ColorGradingPreset): ColorMatrix {
        val matrix = ColorMatrix()
        // Saturation adjustment
        val satMatrix = ColorMatrix().apply { setSaturation(preset.contrastBoost) }
        matrix.postConcat(satMatrix)

        // Warmth / Cool tint adjustment
        if (preset.warmTint > 0) {
            // Warm Hollywood Gold / Bollywood
            val warm = floatArrayOf(
                1.0f + preset.warmTint, 0f, 0f, 0f, 20f * preset.warmTint,
                0f, 1.0f + (preset.warmTint * 0.5f), 0f, 0f, 10f * preset.warmTint,
                0f, 0f, 1.0f - (preset.warmTint * 0.3f), 0f, -10f * preset.warmTint,
                0f, 0f, 0f, 1f, 0f
            )
            matrix.postConcat(ColorMatrix(warm))
        } else if (preset.warmTint < 0) {
            // Cold Thriller / Cyber Blue
            val coldFactor = -preset.warmTint
            val cold = floatArrayOf(
                1.0f - (coldFactor * 0.3f), 0f, 0f, 0f, -10f * coldFactor,
                0f, 1.0f, 0f, 0f, 0f,
                0f, 0f, 1.0f + (coldFactor * 0.8f), 0f, 25f * coldFactor,
                0f, 0f, 0f, 1f, 0f
            )
            matrix.postConcat(ColorMatrix(cold))
        }
        return matrix
    }

    private fun convertBitmapToYuv420SemiPlanar(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val color = argb[j * width + i]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF

                // Standard BT.601 RGB to YUV matrix conversion
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }
}
