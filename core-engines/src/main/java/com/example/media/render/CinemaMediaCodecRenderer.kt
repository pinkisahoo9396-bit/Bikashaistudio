package com.example.media.render

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.example.media.export17.Media3MovieComposer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext

private const val TAG = "CinemaMediaCodec"
private const val TIMEOUT_USEC = 10_000L

class CinemaMediaCodecRenderer {

    @OptIn(UnstableApi::class)
    suspend fun encodeSequenceToMp4(
        frames: List<RenderFrame>,
        outputFile: File,
        options: RenderExportOptions,
        onProgress: (RenderProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val totalFrames = frames.sumOf { it.durationFrames }
        if (totalFrames <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Frame sequence is empty."))
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) {
            outputFile.delete()
        }

        val startTimeMs = System.currentTimeMillis()
        var currentFrameCount = 0

        try {
            // Attempt hardware-accelerated MediaCodec encoding
            encodeViaMediaCodec(
                frames = frames,
                outputFile = outputFile,
                options = options,
                totalFrames = totalFrames,
                startTimeMs = startTimeMs,
                onProgress = onProgress
            )
            val verificationError = Media3MovieComposer.verifyGeneratedMp4File(outputFile)
            if (verificationError != null) {
                if (outputFile.exists()) outputFile.delete()
                return@withContext Result.failure(IllegalStateException(verificationError))
            }
            Result.success(outputFile)
        } catch (e: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            throw e
        } catch (e: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
            Log.e(TAG, "Hardware MediaCodec encoding failed: $detail", e)
            Result.failure(
                IllegalStateException(
                    "MP4 encoding failed ($detail). Your project timeline was preserved; please retry on a device supporting video/avc MediaCodec.",
                    e
                )
            )
        }
    }

    private suspend fun encodeViaMediaCodec(
        frames: List<RenderFrame>,
        outputFile: File,
        options: RenderExportOptions,
        totalFrames: Int,
        startTimeMs: Long,
        onProgress: (RenderProgress) -> Unit
    ) {
        val width = options.width
        val height = options.height
        val fps = options.fps
        val bitRate = options.bitRate

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val negotiatedColorFormat = selectSupportedColorFormat(codec)
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, negotiatedColorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, options.iFrameIntervalSeconds)
        }
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        var wroteSample = false

        val bufferInfo = MediaCodec.BufferInfo()
        var frameIndex = 0
        val frameDurationUs = 1_000_000L / fps

        try {
            for (renderFrame in frames) {
                if (!coroutineContext.isActive) throw CancellationException("Video rendering was cancelled by user.")

                // Scale frame bitmap to match target dimensions or fallback to black canvas
                val createdFallback = renderFrame.bitmap == null
                val sourceBitmap = renderFrame.bitmap ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val scaledBitmap = if (sourceBitmap.width == width && sourceBitmap.height == height) {
                    sourceBitmap
                } else {
                    Bitmap.createScaledBitmap(sourceBitmap, width, height, true)
                }
                val yuvData = try {
                    if (negotiatedColorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) {
                        convertBitmapToYuv420Planar(scaledBitmap, width, height)
                    } else {
                        convertBitmapToYuv420SemiPlanar(scaledBitmap, width, height)
                    }
                } finally {
                    if (scaledBitmap !== sourceBitmap && !scaledBitmap.isRecycled) {
                        scaledBitmap.recycle()
                    }
                    if (createdFallback && !sourceBitmap.isRecycled) {
                        sourceBitmap.recycle()
                    }
                }

                // Feed this frame for durationFrames times
                for (rep in 0 until renderFrame.durationFrames) {
                    if (!coroutineContext.isActive) throw CancellationException("Video rendering was cancelled by user.")

                    val ptsUs = frameIndex * frameDurationUs

                    // Queue input buffer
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

                    frameIndex++
                    val elapsed = System.currentTimeMillis() - startTimeMs
                    val currentFps = if (elapsed > 0) (frameIndex * 1000f) / elapsed else fps.toFloat()
                    val progressPercent = ((frameIndex.toFloat() / totalFrames) * 100).toInt().coerceIn(0, 99)
                    val remainingMs = if (currentFps > 0) ((totalFrames - frameIndex) * 1000L / currentFps.toLong()).coerceAtLeast(0L) else 0L

                    onProgress(
                        RenderProgress(
                            currentFrame = frameIndex,
                            totalFrames = totalFrames,
                            progressPercent = progressPercent,
                            currentStage = "Encoding: ${renderFrame.title.ifBlank { "Scene Sequence" }}",
                            currentFps = currentFps,
                            elapsedMs = elapsed,
                            estimatedRemainingMs = remainingMs
                        )
                    )
                }
            }

            // Signal End-of-Stream
            var eosFed = false
            while (!eosFed && coroutineContext.isActive) {
                val inputBufferId = codec.dequeueInputBuffer(TIMEOUT_USEC)
                if (inputBufferId >= 0) {
                    val ptsUs = frameIndex * frameDurationUs
                    codec.queueInputBuffer(inputBufferId, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosFed = true
                }
                drainEncoder(codec, muxer, bufferInfo, muxerStarted, trackIndex) { started, track, didWrite ->
                    muxerStarted = started
                    trackIndex = track
                    if (didWrite) wroteSample = true
                }
            }

            // Drain remaining outputs until EOS is flagged (retry transient INFO_TRY_AGAIN_LATER)
            var allDrained = false
            var tryAgainCount = 0
            while (!allDrained && coroutineContext.isActive) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC)
                if (outIndex >= 0) {
                    tryAgainCount = 0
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
                        allDrained = true
                    }
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    tryAgainCount = 0
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    tryAgainCount++
                    if (tryAgainCount >= 200) {
                        allDrained = true
                    }
                }
            }

            onProgress(
                RenderProgress(
                    currentFrame = totalFrames,
                    totalFrames = totalFrames,
                    progressPercent = 100,
                    currentStage = "Master MP4 Packaging Finalized",
                    currentFps = options.fps.toFloat(),
                    elapsedMs = System.currentTimeMillis() - startTimeMs,
                    estimatedRemainingMs = 0L
                )
            )
        } finally {
            try {
                codec.stop()
            } catch (e: Exception) {
                Log.w(TAG, "Codec stop exception ignored: ${e.message}")
            }
            try {
                codec.release()
            } catch (e: Exception) {
                Log.w(TAG, "Codec release exception ignored: ${e.message}")
            }
            try {
                if (muxerStarted && wroteSample) {
                    muxer.stop()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Muxer stop exception ignored: ${e.message}")
            }
            try {
                muxer.release()
            } catch (e: Exception) {
                Log.w(TAG, "Muxer release exception ignored: ${e.message}")
            }
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        initialMuxerStarted: Boolean,
        initialTrackIndex: Int,
        onMuxerReady: (Boolean, Int, Boolean) -> Unit
    ) {
        var muxerStarted = initialMuxerStarted
        var trackIndex = initialTrackIndex
        var wroteSample = false

        while (true) {
            val outIndex = codec.dequeueOutputBuffer(bufferInfo, 0L)
            if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                break
            } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!muxerStarted) {
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                    onMuxerReady(true, trackIndex, wroteSample)
                }
            } else if (outIndex >= 0) {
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
                    break
                }
            }
        }
        if (wroteSample) {
            onMuxerReady(muxerStarted, trackIndex, true)
        }
    }

    private fun convertBitmapToYuv420SemiPlanar(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff

                // Y
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(16, 235).toByte()

                // UV semi-planar (NV12 format: U then V)
                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(16, 240).toByte()
                    yuv[uvIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }

    internal fun selectSupportedColorFormat(codec: MediaCodec): Int {
        val supported = runCatching {
            codec.codecInfo.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).colorFormats
        }.getOrNull() ?: return MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
        return when {
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            else -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
        }
    }

    internal fun convertBitmapToYuv420Planar(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val frameSize = width * height
        val chromaSize = frameSize / 4
        val yuv = ByteArray(frameSize + chromaSize * 2)
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + chromaSize

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(16, 235).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uIndex++] = u.coerceIn(16, 240).toByte()
                    yuv[vIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }
}

/**
 * Shared Android MediaCodec H.264/AVC color-format negotiator and YUV converter so every
 * hardware video export path adapts dynamically to vendor encoders (NV12 semi-planar,
 * I420 planar, or Flexible YUV420) instead of hardcoding a single vendor format.
 */
object MediaCodecColorNegotiator {
    @Suppress("DEPRECATION")
    fun selectSupportedAvcColorFormat(codec: MediaCodec): Int {
        val supported = runCatching {
            codec.codecInfo.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).colorFormats
        }.getOrNull() ?: return MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
        return when {
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible) ->
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            else -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
        }
    }

    @Suppress("DEPRECATION")
    fun bitmapToEncoderYuv(bitmap: Bitmap, width: Int, height: Int, colorFormat: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val frameSize = width * height
        val yuv = ByteArray(frameSize * 3 / 2)
        var yIndex = 0
        if (colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) {
            val chromaSize = frameSize / 4
            var uIndex = frameSize
            var vIndex = frameSize + chromaSize
            for (j in 0 until height) {
                for (i in 0 until width) {
                    val c = argb[j * width + i]
                    val r = (c shr 16) and 0xff
                    val g = (c shr 8) and 0xff
                    val b = c and 0xff
                    val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                    yuv[yIndex++] = y.coerceIn(16, 235).toByte()
                    if (j % 2 == 0 && i % 2 == 0) {
                        val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                        val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                        yuv[uIndex++] = u.coerceIn(16, 240).toByte()
                        yuv[vIndex++] = v.coerceIn(16, 240).toByte()
                    }
                }
            }
        } else {
            var uvIndex = frameSize
            for (j in 0 until height) {
                for (i in 0 until width) {
                    val c = argb[j * width + i]
                    val r = (c shr 16) and 0xff
                    val g = (c shr 8) and 0xff
                    val b = c and 0xff
                    val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                    yuv[yIndex++] = y.coerceIn(16, 235).toByte()
                    if (j % 2 == 0 && i % 2 == 0) {
                        val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                        val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                        yuv[uvIndex++] = u.coerceIn(16, 240).toByte()
                        yuv[uvIndex++] = v.coerceIn(16, 240).toByte()
                    }
                }
            }
        }
        return yuv
    }
}

