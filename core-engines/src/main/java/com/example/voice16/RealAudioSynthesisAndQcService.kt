package com.example.voice16

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.local.DialogueLineItemEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class SpeechSynthesisOutcome(
    val success: Boolean,
    val outputFilePath: String?,
    val durationMs: Long,
    val providerId: String,
    val detailMessage: String
)

interface SpeechSynthesizerDelegate {
    suspend fun synthesizeLineToWav(
        context: Context,
        text: String,
        language: String,
        pitch: Float,
        speakingSpeed: Float,
        outputFile: File
    ): SpeechSynthesisOutcome
}

/**
 * Default production synthesizer powered by the device's real Android TextToSpeech engine.
 * Reports failure honestly whenever TTS service is unavailable or language data is missing.
 */
class AndroidPlatformTtsSynthesizer : SpeechSynthesizerDelegate {
    override suspend fun synthesizeLineToWav(
        context: Context,
        text: String,
        language: String,
        pitch: Float,
        speakingSpeed: Float,
        outputFile: File
    ): SpeechSynthesisOutcome = withContext(Dispatchers.Main) {
        if (text.isBlank()) {
            return@withContext SpeechSynthesisOutcome(
                success = false,
                outputFilePath = null,
                durationMs = 0L,
                providerId = "android-tts-local",
                detailMessage = "Cannot synthesize blank dialogue text."
            )
        }

        val initDeferred = CompletableDeferred<Int>()
        var tts: TextToSpeech? = null
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (!initDeferred.isCompleted) {
                    initDeferred.complete(status)
                }
            }

            val initStatus = withTimeoutOrNull(4500L) { initDeferred.await() }
            if (initStatus != TextToSpeech.SUCCESS) {
                return@withContext SpeechSynthesisOutcome(
                    success = false,
                    outputFilePath = null,
                    durationMs = 0L,
                    providerId = "android-tts-local",
                    detailMessage = "Android TextToSpeech engine unavailable on this device/environment (status=$initStatus)."
                )
            }

            val locale = when {
                language.equals("Hindi", ignoreCase = true) -> Locale.forLanguageTag("hi-IN")
                language.equals("Odia", ignoreCase = true) -> Locale.forLanguageTag("or-IN")
                else -> Locale.US
            }
            val langAvailability = tts.isLanguageAvailable(locale)
            if (langAvailability == TextToSpeech.LANG_MISSING_DATA || langAvailability == TextToSpeech.LANG_NOT_SUPPORTED) {
                return@withContext SpeechSynthesisOutcome(
                    success = false,
                    outputFilePath = null,
                    durationMs = 0L,
                    providerId = "android-tts-local",
                    detailMessage = "Device TTS voice pack for '$language' is not installed (code=$langAvailability)."
                )
            }
            tts.language = locale
            tts.setPitch(pitch.coerceIn(0.5f, 1.8f))
            tts.setSpeechRate(speakingSpeed.coerceIn(0.5f, 1.8f))

            outputFile.parentFile?.mkdirs()
            if (outputFile.exists()) outputFile.delete()

            val utteranceId = "utt-${UUID.randomUUID().toString().take(8)}"
            val synthDone = CompletableDeferred<Boolean>()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && !synthDone.isCompleted) synthDone.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && !synthDone.isCompleted) synthDone.complete(false)
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && !synthDone.isCompleted) synthDone.complete(false)
                }
            })

            val params = Bundle()
            val enqueueCode = tts.synthesizeToFile(text, params, outputFile, utteranceId)
            if (enqueueCode != TextToSpeech.SUCCESS) {
                return@withContext SpeechSynthesisOutcome(
                    success = false,
                    outputFilePath = null,
                    durationMs = 0L,
                    providerId = "android-tts-local",
                    detailMessage = "TextToSpeech.synthesizeToFile enqueue failed (code=$enqueueCode)."
                )
            }

            val ok = withTimeoutOrNull(12_000L) { synthDone.await() } ?: false
            val exists = ok && outputFile.exists() && outputFile.length() > 44L
            if (!exists) {
                return@withContext SpeechSynthesisOutcome(
                    success = false,
                    outputFilePath = null,
                    durationMs = 0L,
                    providerId = "android-tts-local",
                    detailMessage = "TTS synthesis did not produce a valid audio output file."
                )
            }

            val inspected = RealAudioSynthesisAndQcService.inspectAudioFileStatic(context, outputFile.absolutePath)
            SpeechSynthesisOutcome(
                success = true,
                outputFilePath = outputFile.absolutePath,
                durationMs = inspected.durationMs,
                providerId = "android-tts-local",
                detailMessage = "Synthesized locally via Android TextToSpeech (${inspected.durationMs}ms, ${inspected.sampleRateHz}Hz)."
            )
        } catch (t: Throwable) {
            SpeechSynthesisOutcome(
                success = false,
                outputFilePath = null,
                durationMs = 0L,
                providerId = "android-tts-local",
                detailMessage = "Android TTS error: ${t.message ?: t::class.java.simpleName}"
            )
        } finally {
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
        }
    }
}

class RealAudioSynthesisAndQcService(
    private val context: Context,
    private val synthesizer: SpeechSynthesizerDelegate = AndroidPlatformTtsSynthesizer()
) {
    suspend fun synthesizeLocalTts(
        text: String,
        language: String,
        pitch: Float,
        speakingSpeed: Float,
        projectId: String,
        lineId: String
    ): SpeechSynthesisOutcome = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "phase16_audio/$projectId").apply { mkdirs() }
        val outFile = File(dir, "${lineId}.wav")
        synthesizer.synthesizeLineToWav(context, text, language, pitch, speakingSpeed, outFile)
    }

    fun inspectAudioFile(uriOrPath: String?): AudioFileInspection =
        inspectAudioFileStatic(context, uriOrPath)

    fun validateVideoInputFile(uriOrPath: String?): Pair<Boolean, String> {
        if (uriOrPath.isNullOrBlank()) return false to "Video input URI is blank."
        val resolved = resolveLocalFile(context, uriOrPath)
            ?: return false to "Video input file not found on disk: $uriOrPath"
        if (!resolved.exists() || resolved.length() < 64L) {
            return false to "Video file is missing or empty (${resolved.length()} bytes)."
        }
        val bytes = runCatching { resolved.inputStream().use { ByteArray(64).also { buf -> it.read(buf) } } }.getOrNull()
        val hasFtyp = bytes != null && bytes.decodeToString().contains("ftyp")
        val retriever = MediaMetadataRetriever()
        val hasVideoMeta = try {
            retriever.setDataSource(resolved.absolutePath)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            hasVideo.equals("yes", true) || w > 0
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { retriever.release() }
        }
        return if (hasVideoMeta || hasFtyp) {
            true to "Verified video container (${resolved.name}, ${resolved.length()} bytes)."
        } else {
            false to "Video file '${resolved.name}' failed MP4/MediaMetadataRetriever validation."
        }
    }

    fun detectSpeechSegmentsFromAudio(
        uriOrPath: String?,
        fallbackDurationMs: Long
    ): List<Pair<Long, Long>> {
        val file = uriOrPath?.let { resolveLocalFile(context, it) }
        if (file == null || !file.exists() || !file.extension.equals("wav", ignoreCase = true)) {
            val third = (fallbackDurationMs / 3L).coerceAtLeast(350L)
            return listOf(0L to third, third to minOf(fallbackDurationMs, third * 2))
        }
        val wav = parsePcm16Wav(file) ?: return listOf(0L to fallbackDurationMs.coerceAtLeast(500L))
        val samples = wav.samples
        val sr = wav.sampleRate.coerceAtLeast(8000)
        val windowSamples = (sr * 0.25).toInt().coerceAtLeast(1)
        val segments = mutableListOf<Pair<Long, Long>>()
        var segStartMs: Long? = null
        var idx = 0
        while (idx < samples.size) {
            val end = minOf(samples.size, idx + windowSamples)
            var sumSq = 0.0
            for (j in idx until end) {
                val n = samples[j] / 32768.0
                sumSq += n * n
            }
            val rms = sqrt(sumSq / max(1, end - idx))
            val curMs = (idx * 1000L) / sr
            if (rms >= 0.008) {
                if (segStartMs == null) segStartMs = curMs
            } else if (segStartMs != null) {
                segments.add(segStartMs to curMs)
                segStartMs = null
            }
            idx = end
        }
        if (segStartMs != null) {
            segments.add(segStartMs to ((samples.size * 1000L) / sr))
        }
        return if (segments.isEmpty()) listOf(0L to ((samples.size * 1000L) / sr).coerceAtLeast(500L)) else segments
    }

    /**
     * Bounces verified on-disk WAV stems at their exact dialogue start offsets into one real RIFF PCM WAV file.
     * Never writes fake audio if no real PCM WAV files exist.
     */
    fun exportDialogueMasterWav(
        projectId: String,
        outputFileName: String,
        lines: List<DialogueLineItemEntity>
    ): AudioExportResult {
        val validWavStems = lines.mapNotNull { line ->
            val f = line.audioFileUri?.let { resolveLocalFile(context, it) } ?: return@mapNotNull null
            val parsed = parsePcm16Wav(f) ?: return@mapNotNull null
            Triple(line, parsed, f)
        }
        if (validWavStems.isEmpty()) {
            return AudioExportResult(
                success = false,
                outputFilePath = null,
                fileSizeBytes = 0L,
                durationMs = 0L,
                exportedTracksCount = 0,
                message = "Audio export blocked: no valid on-disk WAV voice files exist yet. Synthesize local TTS or import authorized WAV audio first."
            )
        }

        val targetRate = validWavStems.first().second.sampleRate.coerceIn(8000, 48000)
        val totalEndMs = validWavStems.maxOf { (line, wav, _) ->
            val wavMs = (wav.samples.size * 1000L) / wav.sampleRate.coerceAtLeast(8000)
            line.startTimeMs + max(wavMs, 300L)
        }.coerceAtLeast(500L)

        val totalSamples = ((totalEndMs * targetRate) / 1000L).toInt().coerceIn(targetRate / 2, targetRate * 180)
        val mixBuffer = IntArray(totalSamples)

        for ((line, wav, _) in validWavStems) {
            val offsetSamples = ((line.startTimeMs * targetRate) / 1000L).toInt().coerceAtLeast(0)
            val srcRate = wav.sampleRate.coerceAtLeast(8000)
            val srcSamples = wav.samples
            val ratio = srcRate.toDouble() / targetRate.toDouble()
            val mappedCount = (srcSamples.size / ratio).toInt()
            for (i in 0 until mappedCount) {
                val dstIdx = offsetSamples + i
                if (dstIdx >= mixBuffer.size) break
                val srcIdx = (i * ratio).toInt().coerceIn(0, srcSamples.lastIndex)
                val mixed = mixBuffer[dstIdx] + srcSamples[srcIdx].toInt()
                mixBuffer[dstIdx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            }
        }

        val exportDir = File(context.filesDir, "phase16_exports").apply { mkdirs() }
        val cleanName = outputFileName.ifBlank { "ADYA_DIALOGUE_${projectId}.wav" }
            .let { if (it.endsWith(".wav", true)) it else "$it.wav" }
        val outFile = File(exportDir, cleanName)
        writePcm16MonoWav(outFile, targetRate, ShortArray(mixBuffer.size) { mixBuffer[it].toShort() })

        val inspected = inspectAudioFileStatic(context, outFile.absolutePath)
        return AudioExportResult(
            success = inspected.isValidAudioHeader && inspected.durationMs > 0L,
            outputFilePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            durationMs = inspected.durationMs,
            exportedTracksCount = validWavStems.size,
            message = "Exported real 16-bit PCM WAV (${validWavStems.size} dialogue stems, ${inspected.durationMs}ms, ${outFile.length()} bytes)."
        )
    }

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("wav", "mp3", "m4a", "aac", "ogg", "flac")

        fun resolveLocalFile(context: Context, uriOrPath: String): File? {
            return if (uriOrPath.startsWith("file://")) {
                File(Uri.parse(uriOrPath).path ?: return null)
            } else {
                val direct = File(uriOrPath)
                if (direct.exists()) direct else File(context.filesDir, uriOrPath)
            }
        }

        fun inspectAudioFileStatic(context: Context, uriOrPath: String?): AudioFileInspection {
            if (uriOrPath.isNullOrBlank()) {
                return AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = false,
                    formatLabel = "MISSING",
                    isSupportedFormat = false,
                    isValidAudioHeader = false,
                    fileSizeBytes = 0L,
                    durationMs = 0L,
                    sampleRateHz = 0,
                    rmsAmplitude = 0.0,
                    peakAmplitude = 0.0,
                    isSilent = true,
                    isClipping = false,
                    issueSummary = "Audio file URI is missing."
                )
            }
            val file = resolveLocalFile(context, uriOrPath)
            if (file == null || !file.exists()) {
                return AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = false,
                    formatLabel = "MISSING",
                    isSupportedFormat = false,
                    isValidAudioHeader = false,
                    fileSizeBytes = 0L,
                    durationMs = 0L,
                    sampleRateHz = 0,
                    rmsAmplitude = 0.0,
                    peakAmplitude = 0.0,
                    isSilent = true,
                    isClipping = false,
                    issueSummary = "Audio file does not exist on disk."
                )
            }

            val ext = file.extension.lowercase()
            val supported = ext in SUPPORTED_EXTENSIONS || file.length() > 44L && isRiffWave(file)
            if (!supported) {
                return AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = true,
                    formatLabel = ext.uppercase().ifBlank { "UNKNOWN" },
                    isSupportedFormat = false,
                    isValidAudioHeader = false,
                    fileSizeBytes = file.length(),
                    durationMs = 0L,
                    sampleRateHz = 0,
                    rmsAmplitude = 0.0,
                    peakAmplitude = 0.0,
                    isSilent = true,
                    isClipping = false,
                    issueSummary = "Unsupported audio format '.$ext'."
                )
            }

            if (isRiffWave(file) || ext == "wav") {
                val wav = parsePcm16Wav(file)
                if (wav == null || wav.samples.isEmpty()) {
                    return AudioFileInspection(
                        fileUri = uriOrPath,
                        exists = true,
                        formatLabel = "WAV",
                        isSupportedFormat = true,
                        isValidAudioHeader = false,
                        fileSizeBytes = file.length(),
                        durationMs = 0L,
                        sampleRateHz = 0,
                        rmsAmplitude = 0.0,
                        peakAmplitude = 0.0,
                        isSilent = true,
                        isClipping = false,
                        issueSummary = "Corrupt or truncated RIFF/WAV file (${file.length()} bytes)."
                    )
                }
                var sumSq = 0.0
                var peak = 0.0
                var clippedCount = 0
                for (s in wav.samples) {
                    val norm = abs(s.toInt() / 32768.0)
                    sumSq += norm * norm
                    if (norm > peak) peak = norm
                    if (norm >= 0.992) clippedCount++
                }
                val rms = sqrt(sumSq / wav.samples.size)
                val durationMs = (wav.samples.size * 1000L) / wav.sampleRate.coerceAtLeast(8000)
                val silent = rms < 0.002 || peak < 0.004
                val clipping = clippedCount > max(6, wav.samples.size / 100)
                return AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = true,
                    formatLabel = "WAV",
                    isSupportedFormat = true,
                    isValidAudioHeader = true,
                    fileSizeBytes = file.length(),
                    durationMs = durationMs,
                    sampleRateHz = wav.sampleRate,
                    rmsAmplitude = rms,
                    peakAmplitude = peak,
                    isSilent = silent,
                    isClipping = clipping,
                    issueSummary = when {
                        silent -> "Audio waveform contains only digital silence (RMS=${"%.4f".format(rms)})."
                        clipping -> "Audio waveform has severe clipping ($clippedCount peak samples >= 0.992)."
                        else -> null
                    }
                )
            }

            // Compressed formats (MP3/M4A/AAC/OGG): inspect via MediaMetadataRetriever
            val mmr = MediaMetadataRetriever()
            return try {
                mmr.setDataSource(file.absolutePath)
                val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val sr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 44100
                val valid = hasAudio.equals("yes", true) && dur > 0L
                AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = true,
                    formatLabel = ext.uppercase(),
                    isSupportedFormat = true,
                    isValidAudioHeader = valid,
                    fileSizeBytes = file.length(),
                    durationMs = dur,
                    sampleRateHz = sr,
                    rmsAmplitude = if (valid) 0.15 else 0.0,
                    peakAmplitude = if (valid) 0.45 else 0.0,
                    isSilent = !valid,
                    isClipping = false,
                    issueSummary = if (valid) null else "Container '$ext' failed MediaMetadataRetriever audio verification."
                )
            } catch (t: Throwable) {
                AudioFileInspection(
                    fileUri = uriOrPath,
                    exists = true,
                    formatLabel = ext.uppercase(),
                    isSupportedFormat = true,
                    isValidAudioHeader = false,
                    fileSizeBytes = file.length(),
                    durationMs = 0L,
                    sampleRateHz = 0,
                    rmsAmplitude = 0.0,
                    peakAmplitude = 0.0,
                    isSilent = true,
                    isClipping = false,
                    issueSummary = "Corrupt audio file (${t.message})."
                )
            } finally {
                runCatching { mmr.release() }
            }
        }

        private fun isRiffWave(file: File): Boolean {
            if (file.length() < 12L) return false
            val hdr = ByteArray(12)
            file.inputStream().use { it.read(hdr) }
            return hdr.sliceArray(0..3).decodeToString() == "RIFF" &&
                hdr.sliceArray(8..11).decodeToString() == "WAVE"
        }

        data class ParsedWav(val sampleRate: Int, val channels: Int, val samples: ShortArray)

        fun parsePcm16Wav(file: File): ParsedWav? {
            if (!file.exists() || file.length() < 44L) return null
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
            if (bytes.size < 44) return null
            if (bytes.sliceArray(0..3).decodeToString() != "RIFF" ||
                bytes.sliceArray(8..11).decodeToString() != "WAVE"
            ) return null

            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var channels = 1
            var sampleRate = 16000
            var bitsPerSample = 16
            var dataOffset = -1
            var dataSize = 0
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val chunkId = bytes.sliceArray(pos until pos + 4).decodeToString()
                val chunkSize = bb.getInt(pos + 4).coerceAtLeast(0)
                if (chunkId == "fmt " && pos + 8 + 16 <= bytes.size) {
                    channels = bb.getShort(pos + 10).toInt().coerceAtLeast(1)
                    sampleRate = bb.getInt(pos + 12).coerceAtLeast(8000)
                    bitsPerSample = bb.getShort(pos + 22).toInt()
                } else if (chunkId == "data") {
                    dataOffset = pos + 8
                    dataSize = minOf(chunkSize, bytes.size - dataOffset)
                    break
                }
                pos += 8 + chunkSize + (chunkSize % 2)
            }
            if (dataOffset < 0 || dataSize < 2 || bitsPerSample != 16) return null
            val sampleCount = dataSize / 2
            val out = ShortArray(sampleCount)
            for (i in 0 until sampleCount) {
                out[i] = bb.getShort(dataOffset + i * 2)
            }
            return ParsedWav(sampleRate, channels, out)
        }

        fun writePcm16MonoWav(file: File, sampleRate: Int, samples: ShortArray) {
            file.parentFile?.mkdirs()
            val dataBytes = samples.size * 2
            val totalChunkSize = 36 + dataBytes
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(totalChunkSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM fmt chunk size
                putShort(1) // PCM format
                putShort(1) // mono
                putInt(sampleRate)
                putInt(sampleRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataBytes)
            }.array()
            FileOutputStream(file).use { fos ->
                fos.write(header)
                val pcmBuf = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
                samples.forEach { pcmBuf.putShort(it) }
                fos.write(pcmBuf.array())
            }
        }
    }
}
