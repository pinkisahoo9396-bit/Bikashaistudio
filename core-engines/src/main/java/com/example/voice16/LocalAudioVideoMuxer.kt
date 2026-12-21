package com.example.voice16

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AudioVideoMuxResult(
    val outputFile: File,
    val outputUri: String,
    val durationMs: Long,
    val note: String
)

/**
 * On-device audio+video container muxer for Engine 14 dialogue track attachment.
 * Combines a local H.264 MP4 video stream with a WAV/PCM or AAC/M4A/MP4 audio track into a playable MP4.
 * Strictly labeled as audio-track muxing (not neural facial lip movement).
 */
class LocalAudioVideoMuxer(private val context: Context) {

    suspend fun muxVideoWithAudio(
        videoUriOrPath: String,
        audioUriOrPath: String,
        outputFile: File
    ): Result<AudioVideoMuxResult> = withContext(Dispatchers.IO) {
        val videoFile = resolveLocalFile(videoUriOrPath)
            ?: return@withContext Result.failure(IllegalArgumentException("Video path '$videoUriOrPath' does not resolve to an accessible local file."))
        if (!videoFile.exists() || videoFile.length() == 0L) {
            return@withContext Result.failure(IllegalArgumentException("Video file not found or empty: ${videoFile.absolutePath}"))
        }

        val audioFile = resolveLocalFile(audioUriOrPath)
            ?: return@withContext Result.failure(IllegalArgumentException("Audio path '$audioUriOrPath' does not resolve to an accessible local file."))
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext Result.failure(IllegalArgumentException("Audio file not found or empty: ${audioFile.absolutePath}"))
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()

        val tempAacFile = if (audioFile.extension.lowercase() == "wav") {
            File(outputFile.parentFile, "tmp_mux_${System.currentTimeMillis()}.aac")
        } else null

        var videoExtractor: MediaExtractor? = null
        var audioExtractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var wroteVideoSample = false
        var wroteAudioSample = false
        var audioOutTrack = -1
        try {
            val encodedAudioSource = if (tempAacFile != null) {
                encodeWavToAdtsAac(audioFile, tempAacFile)
                tempAacFile
            } else {
                audioFile
            }

            videoExtractor = MediaExtractor().apply { setDataSource(videoFile.absolutePath) }
            audioExtractor = MediaExtractor().apply { setDataSource(encodedAudioSource.absolutePath) }
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var videoTrackIn = -1
            var audioTrackIn = -1
            var videoDurationUs = 0L

            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") && videoTrackIn == -1) {
                    videoTrackIn = i
                    videoDurationUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L
                }
            }
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/") && audioTrackIn == -1) {
                    audioTrackIn = i
                }
            }

            if (videoTrackIn == -1) {
                return@withContext Result.failure(IllegalStateException("No readable video track found inside ${videoFile.name}."))
            }

            videoExtractor.selectTrack(videoTrackIn)
            val videoOutTrack = muxer.addTrack(videoExtractor.getTrackFormat(videoTrackIn))
            audioOutTrack = if (audioTrackIn != -1) {
                audioExtractor.selectTrack(audioTrackIn)
                muxer.addTrack(audioExtractor.getTrackFormat(audioTrackIn))
            } else -1

            muxer.start()
            muxerStarted = true
            val buf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                info.offset = 0
                val sampleSize = videoExtractor.readSampleData(buf, 0)
                if (sampleSize < 0) break
                info.size = sampleSize
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = mapExtractorFlagsToBufferFlags(videoExtractor.sampleFlags)
                if (info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                    muxer.writeSampleData(videoOutTrack, buf, info)
                    wroteVideoSample = true
                }
                videoExtractor.advance()
            }

            if (audioOutTrack != -1) {
                val maxAudioTimeUs = if (videoDurationUs > 0L) videoDurationUs + 250_000L else Long.MAX_VALUE
                while (true) {
                    info.offset = 0
                    val sampleSize = audioExtractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val sampleTime = audioExtractor.sampleTime
                    if (sampleTime > maxAudioTimeUs) break
                    info.size = sampleSize
                    info.presentationTimeUs = sampleTime
                    info.flags = mapExtractorFlagsToBufferFlags(audioExtractor.sampleFlags)
                    if (info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        muxer.writeSampleData(audioOutTrack, buf, info)
                        wroteAudioSample = true
                    }
                    audioExtractor.advance()
                }
            }

            if (wroteVideoSample && (audioOutTrack == -1 || wroteAudioSample)) {
                muxer.stop()
                muxerStarted = false
            }
            muxer.release()
            muxer = null

            if (!outputFile.exists() || outputFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Muxer finished but output MP4 is empty."))
            }

            Result.success(
                AudioVideoMuxResult(
                    outputFile = outputFile,
                    outputUri = Uri.fromFile(outputFile).toString(),
                    durationMs = (videoDurationUs / 1000L).coerceAtLeast(1000L),
                    note = "On-device H.264 + AAC track muxing complete (audio synced at track level; neural facial lip movement requires configured Wav2Lip/Sync Labs cloud endpoint)."
                )
            )
        } catch (e: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            Result.failure(
                IllegalStateException("On-device audio+video track muxing failed (${e.message ?: e::class.java.simpleName}).", e)
            )
        } finally {
            runCatching {
                if (muxerStarted && wroteVideoSample && (audioOutTrack == -1 || wroteAudioSample)) {
                    muxer?.stop()
                }
            }
            runCatching { muxer?.release() }
            runCatching { videoExtractor?.release() }
            runCatching { audioExtractor?.release() }
            tempAacFile?.delete()
        }
    }

    private fun resolveLocalFile(uriOrPath: String): File? {
        val trimmed = uriOrPath.trim()
        if (trimmed.isBlank()) return null
        return try {
            if (trimmed.startsWith("content://")) {
                val tmp = File(context.cacheDir, "mux_in_${System.currentTimeMillis()}")
                context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
                tmp.takeIf { it.exists() && it.length() > 0L }
            } else {
                val path = Uri.parse(trimmed).path ?: trimmed
                File(path)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun encodeWavToAdtsAac(wavFile: File, outAacFile: File) {
        val bytes = FileInputStream(wavFile).use { it.readBytes() }
        if (bytes.size <= 44) error("WAV file too small (${bytes.size} bytes)")
        val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val channels = header.getShort(22).toInt().coerceIn(1, 2)
        val sampleRate = header.getInt(24).coerceIn(8000, 48000)
        val pcmData = bytes.copyOfRange(44, bytes.size)

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        outAacFile.outputStream().use { outStream ->
            val info = MediaCodec.BufferInfo()
            var offset = 0
            var eosSent = false
            var eosDone = false
            val bytesPerSampleFrame = channels * 2
            var totalSamples = 0L

            while (!eosDone) {
                if (!eosSent) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (offset >= pcmData.size) {
                            val pts = totalSamples * 1_000_000L / sampleRate
                            codec.queueInputBuffer(inIdx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eosSent = true
                        } else if (inBuf != null) {
                            inBuf.clear()
                            val chunk = minOf(inBuf.remaining(), pcmData.size - offset)
                            inBuf.put(pcmData, offset, chunk)
                            val pts = totalSamples * 1_000_000L / sampleRate
                            codec.queueInputBuffer(inIdx, 0, chunk, pts, 0)
                            offset += chunk
                            totalSamples += chunk / bytesPerSampleFrame
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val packet = ByteArray(info.size + 7)
                        addAdtsHeader(packet, packet.size, sampleRate, channels)
                        outBuf.position(info.offset)
                        outBuf.get(packet, 7, info.size)
                        outStream.write(packet)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eosDone = true
                }
            }
        }
        codec.stop()
        codec.release()
    }

    private fun addAdtsHeader(packet: ByteArray, packetLen: Int, sampleRate: Int, channels: Int) {
        val freqIdx = when (sampleRate) {
            48000 -> 3; 44100 -> 4; 32000 -> 5; 24000 -> 6; 22050 -> 7; 16000 -> 8; else -> 4
        }
        packet[0] = 0xFF.toByte()
        packet[1] = 0xF9.toByte()
        packet[2] = (((2 - 1) shl 6) + (freqIdx shl 2) + (channels shr 2)).toByte()
        packet[3] = (((channels and 3) shl 6) + (packetLen shr 11)).toByte()
        packet[4] = ((packetLen and 0x7FF) shr 3).toByte()
        packet[5] = (((packetLen and 7) shl 5) + 0x1F).toByte()
        packet[6] = 0xFC.toByte()
    }

    private fun mapExtractorFlagsToBufferFlags(sampleFlags: Int): Int {
        var bufferFlags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            bufferFlags = bufferFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
            bufferFlags = bufferFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return bufferFlags
    }
}
