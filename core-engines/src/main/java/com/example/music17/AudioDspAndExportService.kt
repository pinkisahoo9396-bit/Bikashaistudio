package com.example.music17

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.data.local.AudioCompositionAssetEntity
import com.example.data.local.AudioTimelineClipEntity
import com.example.voice16.RealAudioSynthesisAndQcService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/**
 * Real on-device DSP synthesis, multi-track mixing, loudness/clipping measurement,
 * PCM16 WAV writing, Android MediaCodec AAC/M4A encoding, and honest MP3 support inspection.
 */
class AudioDspAndExportService(private val context: Context) {

    data class DspMixMeasurement(
        val outputFile: File,
        val durationMs: Long,
        val fileSizeBytes: Long,
        val loudnessLufs: Double,
        val peakAmplitude: Double,
        val clippingDetected: Boolean,
        val tracksMixedCount: Int
    )

    fun synthesizeMusicalCompositionWav(
        projectId: String,
        fileName: String,
        category: MusicCategoryPreset,
        tempoBpm: Int,
        durationMs: Long,
        intensity: Float,
        culturalInfluence: String
    ): File {
        val sampleRate = 22050
        val safeDurMs = durationMs.coerceIn(1500L, 45_000L)
        val totalSamples = ((safeDurMs * sampleRate) / 1000L).toInt().coerceAtLeast(sampleRate)
        val samples = ShortArray(totalSamples)

        val beatSeconds = 60.0 / tempoBpm.coerceIn(50, 180)
        val scale = category.scaleSemitones
        val rootHz = category.baseFreqHz * (1.0 + if (culturalInfluence.contains("Odia", true)) 0.03 else 0.0)
        val normIntensity = intensity.coerceIn(0.2f, 1.0f).toDouble()

        val fadeSamples = (sampleRate * 0.25).toInt().coerceAtLeast(1)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatPos = t / beatSeconds
            val stepIdx = (beatPos.toInt() % scale.size)
            val noteHz = rootHz * 2.0.pow(scale[stepIdx] / 12.0)
            val octaveHz = noteHz * 2.0

            // Warm drone + harmonic lead + rhythmic percussive envelope
            val beatFrac = beatPos - floor(beatPos)
            val noteEnv = exp(-beatFrac * (2.2 + normIntensity * 1.4))
            val drone = sin(2.0 * PI * (rootHz * 0.5) * t) * 0.30
            val lead = (sin(2.0 * PI * noteHz * t) + 0.35 * sin(2.0 * PI * octaveHz * t)) * 0.32 * noteEnv
            val pulse = if (category.baseTempoBpm >= 100) {
                sin(2.0 * PI * 62.0 * t) * exp(-beatFrac * 9.0) * 0.28 * normIntensity
            } else {
                0.0
            }

            var env = 1.0
            if (i < fadeSamples) env = i.toDouble() / fadeSamples
            if (i > totalSamples - fadeSamples) env = (totalSamples - i).toDouble() / fadeSamples

            val mixed = ((drone + lead + pulse) * normIntensity * env * 0.85).coerceIn(-0.96, 0.96)
            samples[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }

        val dir = File(context.filesDir, "phase17_audio/$projectId").apply { mkdirs() }
        val outFile = File(dir, sanitizeWavName(fileName))
        RealAudioSynthesisAndQcService.writePcm16MonoWav(outFile, sampleRate, samples)
        return outFile
    }

    fun synthesizeSfxOrAmbienceWav(
        projectId: String,
        fileName: String,
        soundKind: String,
        durationMs: Long,
        intensity: Float
    ): File {
        val sampleRate = 22050
        val safeDurMs = durationMs.coerceIn(400L, 20_000L)
        val totalSamples = ((safeDurMs * sampleRate) / 1000L).toInt().coerceAtLeast(8000)
        val samples = ShortArray(totalSamples)
        val kindLower = soundKind.lowercase()
        val amp = intensity.coerceIn(0.25f, 1.0f).toDouble()

        var seed = (kindLower.hashCode().toLong() and 0x7FFFFFFFL) + 1337L
        fun nextNoise(): Double {
            seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
            return (seed.toDouble() / 0x3FFFFFFFL.toDouble()) - 1.0
        }

        var lowPassState = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / totalSamples
            val white = nextNoise()
            lowPassState = lowPassState * 0.92 + white * 0.08

            val raw = when {
                kindLower.contains("punch") || kindLower.contains("impact") || kindLower.contains("explosion") || kindLower.contains("blast") || kindLower.contains("gun") -> {
                    val bodyFreq = if (kindLower.contains("explosion") || kindLower.contains("blast")) 48.0 else 95.0
                    val decay = exp(-t * (if (kindLower.contains("explosion")) 2.4 else 8.0))
                    (sin(2.0 * PI * bodyFreq * exp(-t * 3.0) * t) * 0.75 + lowPassState * 0.55) * decay
                }
                kindLower.contains("footstep") -> {
                    val stepPhase = (t * 2.1) % 1.0
                    val hitEnv = exp(-stepPhase * 16.0)
                    (sin(2.0 * PI * 115.0 * stepPhase) * 0.5 + white * 0.35) * hitEnv
                }
                kindLower.contains("rain") || kindLower.contains("wind") || kindLower.contains("storm") || kindLower.contains("ocean") || kindLower.contains("water") || kindLower.contains("fire") -> {
                    val swell = 0.65 + 0.35 * sin(2.0 * PI * 0.35 * t)
                    (lowPassState * 0.72 + white * 0.14) * swell
                }
                kindLower.contains("temple") || kindLower.contains("magic") || kindLower.contains("fantasy") -> {
                    val bell1 = sin(2.0 * PI * 528.0 * t) * exp(-t * 1.4)
                    val bell2 = sin(2.0 * PI * 792.0 * t) * exp(-t * 1.9)
                    (bell1 * 0.55 + bell2 * 0.35 + lowPassState * 0.12)
                }
                else -> { // Whoosh, transition, vehicle, door, battle, room tone
                    val sweepHz = 110.0 + 360.0 * sin(PI * progress)
                    (sin(2.0 * PI * sweepHz * t) * 0.45 + lowPassState * 0.45) * sin(PI * progress).coerceAtLeast(0.15)
                }
            }

            val edgeFade = min(1.0, min(i / 400.0, (totalSamples - i) / 400.0))
            samples[i] = ((raw * amp * edgeFade * 0.88).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }

        val dir = File(context.filesDir, "phase17_audio/$projectId").apply { mkdirs() }
        val outFile = File(dir, sanitizeWavName(fileName))
        RealAudioSynthesisAndQcService.writePcm16MonoWav(outFile, sampleRate, samples)
        return outFile
    }

    /**
     * Mixes verified WAV stems on timeline non-destructively (original files never modified)
     * with Trim, Looping, Fade-In/Out, 3-band EQ tilt, Soft Compression, Noise Gate, Reverb, and Stereo Pan.
     */
    fun mixTimelineClipsToStereoWav(
        projectId: String,
        outputFileName: String,
        clips: List<AudioTimelineClipEntity>,
        includeLimiterSafeguard: Boolean = true
    ): Result<DspMixMeasurement> {
        val anySolo = clips.any { it.isSolo }
        val playable = clips.filter { clip ->
            !clip.isMuted && (!anySolo || clip.isSolo) && !clip.filePath.isNullOrBlank()
        }

        val decodedStems = playable.mapNotNull { clip ->
            val file = RealAudioSynthesisAndQcService.resolveLocalFile(context, clip.filePath ?: "") ?: return@mapNotNull null
            val parsed = RealAudioSynthesisAndQcService.parsePcm16Wav(file) ?: return@mapNotNull null
            if (parsed.samples.isEmpty()) return@mapNotNull null
            clip to parsed
        }

        if (decodedStems.isEmpty()) {
            return Result.failure(
                IllegalStateException("Mix blocked: no unmuted on-disk WAV audio clips exist on the timeline.")
            )
        }

        val outRate = 22050
        val totalEndMs = decodedStems.maxOf { (clip, _) ->
            clip.startOffsetMs + clip.durationMs.coerceAtLeast(400L)
        }.coerceIn(500L, 180_000L)
        val totalFrames = ((totalEndMs * outRate) / 1000L).toInt().coerceAtLeast(outRate / 2)

        val leftBus = DoubleArray(totalFrames)
        val rightBus = DoubleArray(totalFrames)

        for ((clip, wav) in decodedStems) {
            val srcRate = wav.sampleRate.coerceAtLeast(8000)
            val trimStartSample = ((clip.trimStartMs * srcRate) / 1000L).toInt().coerceIn(0, wav.samples.lastIndex)
            val trimEndSample = if (clip.trimEndMs > clip.trimStartMs) {
                ((clip.trimEndMs * srcRate) / 1000L).toInt().coerceIn(trimStartSample + 1, wav.samples.size)
            } else {
                wav.samples.size
            }
            val spanLen = (trimEndSample - trimStartSample).coerceAtLeast(1)

            val dstStart = ((clip.startOffsetMs * outRate) / 1000L).toInt().coerceAtLeast(0)
            val dstLen = ((clip.durationMs * outRate) / 1000L).toInt().coerceAtLeast(1)
            val fadeInSamples = ((clip.fadeInMs * outRate) / 1000L).toInt().coerceAtLeast(1)
            val fadeOutSamples = ((clip.fadeOutMs * outRate) / 1000L).toInt().coerceAtLeast(1)

            val ratio = srcRate.toDouble() / outRate.toDouble()
            val eqTiltGain = 10.0.pow(((clip.eqLowDb * 0.25 + clip.eqMidDb * 0.5 + clip.eqHighDb * 0.25).coerceIn(-12.0, 12.0)) / 20.0)
            val compRatio = clip.compressionRatio.coerceIn(1.0f, 6.0f).toDouble()
            val noiseThreshold = clip.noiseReductionAmount.coerceIn(0f, 1f) * 0.035
            val reverb = clip.reverbMix.coerceIn(0f, 0.85f).toDouble()
            val panAngle = ((clip.pan.coerceIn(-1f, 1f) + 1f) * 0.5f) * (PI / 2.0)
            val gainL = cos(panAngle)
            val gainR = sin(panAngle)

            val delayBuf = DoubleArray(max(220, (outRate * 0.045).toInt()))
            var lpFilter = 0.0

            for (i in 0 until dstLen) {
                val dstIdx = dstStart + i
                if (dstIdx >= totalFrames) break

                val srcRel = (i * ratio).toInt()
                val sampleIdx = if (clip.isLooping) {
                    trimStartSample + (srcRel % spanLen)
                } else {
                    if (srcRel >= spanLen) continue
                    trimStartSample + srcRel
                }

                var s = wav.samples[sampleIdx] / 32768.0
                if (abs(s) < noiseThreshold) s *= 0.25

                // Lightweight low/high tonal tilt filter
                lpFilter = lpFilter * 0.85 + s * 0.15
                s = lpFilter * 10.0.pow(clip.eqLowDb / 24.0) + (s - lpFilter) * 10.0.pow(clip.eqHighDb / 24.0)
                s *= eqTiltGain * clip.volume.coerceIn(0f, 1.5f)

                // Soft-knee compressor above 0.45 threshold
                val absS = abs(s)
                if (absS > 0.45) {
                    val excess = (absS - 0.45) / compRatio
                    s = sign(s) * (0.45 + excess)
                }

                // Schroeder delay tap reverb
                val dIdx = i % delayBuf.size
                val wet = delayBuf[dIdx]
                delayBuf[dIdx] = s * 0.65 + wet * 0.30
                s = s * (1.0 - reverb * 0.35) + wet * reverb

                // Fade In / Fade Out envelopes
                var fade = 1.0
                if (i < fadeInSamples) fade *= i.toDouble() / fadeInSamples
                if (dstLen - i < fadeOutSamples) fade *= (dstLen - i).coerceAtLeast(0).toDouble() / fadeOutSamples
                s *= fade

                leftBus[dstIdx] += s * gainL
                rightBus[dstIdx] += s * gainR
            }
        }

        val interleaved = ShortArray(totalFrames * 2)
        var sumSq = 0.0
        var peak = 0.0
        var clippedSamples = 0
        for (i in 0 until totalFrames) {
            var l = leftBus[i]
            var r = rightBus[i]
            if (includeLimiterSafeguard) {
                if (abs(l) > 0.96) l = tanh(l) * 0.96
                if (abs(r) > 0.96) r = tanh(r) * 0.96
            }
            val monoAbs = max(abs(l), abs(r))
            if (monoAbs > peak) peak = monoAbs
            if (monoAbs >= 0.992) clippedSamples++
            sumSq += (l * l + r * r) * 0.5
            interleaved[i * 2] = (l.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            interleaved[i * 2 + 1] = (r.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }

        val rms = sqrt(sumSq / totalFrames.coerceAtLeast(1)).coerceAtLeast(1e-6)
        val lufsApprox = (20.0 * log10(rms) - 0.691).coerceIn(-70.0, 0.0)

        val dir = File(context.filesDir, "phase17_exports/$projectId").apply { mkdirs() }
        val outFile = File(dir, sanitizeWavName(outputFileName))
        writePcm16StereoWav(outFile, outRate, interleaved)

        return Result.success(
            DspMixMeasurement(
                outputFile = outFile,
                durationMs = totalEndMs,
                fileSizeBytes = outFile.length(),
                loudnessLufs = lufsApprox,
                peakAmplitude = peak,
                clippingDetected = clippedSamples > max(6, totalFrames / 150),
                tracksMixedCount = decodedStems.size
            )
        )
    }

    /**
     * Inspects whether Android MediaCodec actually supports hardware/software AAC or MP3 encoding.
     */
    fun isCodecEncoderSupported(mimeType: String): Boolean {
        return try {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Real Android MediaCodec AAC + MediaMuxer M4A export from a mixed WAV file.
     * Never writes a fake AAC/M4A file on JVM/headless devices lacking audio/mp4a-latm codec.
     */
    suspend fun transcodeWavToM4aAac(
        sourceWav: File,
        destM4a: File,
        onProgress: (Int) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isCodecEncoderSupported(MediaFormat.MIMETYPE_AUDIO_AAC)) {
            return@withContext Result.failure(
                IllegalStateException("Audio AAC encoder (audio/mp4a-latm) is unavailable on this runtime/JVM; export as WAV instead.")
            )
        }
        val parsed = RealAudioSynthesisAndQcService.parsePcm16Wav(sourceWav)
            ?: return@withContext Result.failure(IllegalArgumentException("Source WAV invalid for AAC encode."))

        runCatching {
            destM4a.parentFile?.mkdirs()
            if (destM4a.exists()) destM4a.delete()

            val sampleRate = parsed.sampleRate.coerceIn(16000, 48000)
            val channelCount = parsed.channels.coerceIn(1, 2)
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }

            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val muxer = MediaMuxer(destM4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            var wroteSample = false
            val bufferInfo = MediaCodec.BufferInfo()

            val pcmBytes = ByteBuffer.allocate(parsed.samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            parsed.samples.forEach { pcmBytes.putShort(it) }
            val rawArray = pcmBytes.array()

            try {
                var offset = 0
                var eosSent = false
                var eosDone = false
                var totalSamplesFed = 0L

                while (!eosDone) {
                    if (!eosSent) {
                        val inIdx = codec.dequeueInputBuffer(5000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            inBuf.clear()
                            if (offset >= rawArray.size) {
                                codec.queueInputBuffer(inIdx, 0, 0, (totalSamplesFed * 1_000_000L) / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                eosSent = true
                            } else {
                                val chunk = min(inBuf.remaining(), rawArray.size - offset)
                                inBuf.put(rawArray, offset, chunk)
                                val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
                                codec.queueInputBuffer(inIdx, 0, chunk, ptsUs, 0)
                                offset += chunk
                                totalSamplesFed += (chunk / (2 * channelCount))
                                onProgress(((offset.toFloat() / rawArray.size) * 90f).toInt().coerceIn(5, 95))
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0 &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted && trackIndex >= 0
                            ) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                                wroteSample = true
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eosDone = true
                        }
                    }
                }
                onProgress(100)
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
                runCatching { if (muxerStarted && wroteSample) muxer.stop() }
                runCatching { muxer.release() }
            }
            if (!destM4a.exists() || destM4a.length() < 64L) {
                throw IllegalStateException("MediaMuxer did not emit valid M4A AAC container.")
            }
            destM4a
        }
    }

    private fun sanitizeWavName(raw: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "audio_master.wav" }
        return if (clean.endsWith(".wav", true)) clean else "$clean.wav"
    }

    companion object {
        fun writePcm16StereoWav(outFile: File, sampleRate: Int, interleavedSamples: ShortArray) {
            outFile.parentFile?.mkdirs()
            val channels = 2
            val byteRate = sampleRate * channels * 2
            val dataSize = interleavedSamples.size * 2
            val bb = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
            bb.put("RIFF".toByteArray(Charsets.US_ASCII))
            bb.putInt(36 + dataSize)
            bb.put("WAVE".toByteArray(Charsets.US_ASCII))
            bb.put("fmt ".toByteArray(Charsets.US_ASCII))
            bb.putInt(16)
            bb.putShort(1)
            bb.putShort(channels.toShort())
            bb.putInt(sampleRate)
            bb.putInt(byteRate)
            bb.putShort((channels * 2).toShort())
            bb.putShort(16)
            bb.put("data".toByteArray(Charsets.US_ASCII))
            bb.putInt(dataSize)
            interleavedSamples.forEach { bb.putShort(it) }
            outFile.writeBytes(bb.array())
        }
    }
}
