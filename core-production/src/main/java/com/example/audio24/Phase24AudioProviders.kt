package com.example.audio24

import android.content.Context
import android.util.Log
import com.example.video23.BackendHttpResponse
import com.example.voice16.AndroidPlatformTtsSynthesizer
import com.example.voice16.SpeechSynthesizerDelegate
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID

private const val TAG = "Phase24AudioProviders"

sealed interface AudioGenerationOutcome {
    data class Submitted(
        val providerId: String,
        val providerJobId: String,
        val statusMessage: String,
        val remoteOutputUrl: String? = null
    ) : AudioGenerationOutcome

    data class CompletedDirectAudio(
        val providerId: String,
        val audioBytes: ByteArray,
        val formatLabel: String,
        val statusMessage: String
    ) : AudioGenerationOutcome

    data class Failed(
        val providerId: String,
        val status: AudioProviderStatus,
        val message: String
    ) : AudioGenerationOutcome
}

sealed interface AudioJobPollOutcome {
    data class InProgress(val providerJobId: String, val message: String) : AudioJobPollOutcome
    data class Completed(val providerJobId: String, val remoteOutputUrl: String, val message: String) : AudioJobPollOutcome
    data class Failed(val providerJobId: String, val status: AudioProviderStatus, val message: String) : AudioJobPollOutcome
}

interface RealAudioProviderAdapter {
    val providerId: String
    val displayName: String
    val capabilities: Set<AudioProviderCapability>
    val requiresTrustedBackendProxy: Boolean
    val supportsVoiceCloning: Boolean
    val officialEndpointPath: String
    val officialDocumentationNote: String

    suspend fun checkAvailability(gateway: SecureAudioBackendGateway): AudioProviderStatusReport
    fun estimateCost(jobType: Phase24AudioJobType, durationSeconds: Int, characterCount: Int): AudioCostEstimate
    suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome

    suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome

    suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome

    suspend fun pollJob(
        gateway: SecureAudioBackendGateway,
        providerJobId: String
    ): AudioJobPollOutcome
}

/**
 * Outcome of direct local or Gemini TTS speech synthesis to a verified file on disk.
 */
data class DirectSpeechFileResult(
    val success: Boolean,
    val outputFilePath: String?,
    val formatLabel: String?,
    val providerId: String,
    val statusMessage: String,
    val fallbackUsed: Boolean = false
)

/**
 * 1. Google Firebase AI Logic Audio & Planning Adapter.
 * Uses the provisioned Firebase AI Logic SDK (`Firebase.ai`) for structured scene audio planning
 * (`gemini-3.8-flash`) and real speech synthesis via `gemini-3.1-flash-tts-preview`
 * (`ResponseModality.AUDIO` -> `InlineDataPart`), with `AndroidPlatformTtsSynthesizer` fallback.
 *
 * Disclosure: Google AI Pro consumer membership does NOT automatically provide third-party API access.
 */
@OptIn(PublicPreviewAPI::class)
class GoogleFirebaseAiAudioAdapter(
    private val context: Context,
    private val firebaseAppProvider: () -> FirebaseApp? = {
        runCatching { FirebaseApp.getApps(context).firstOrNull() }.getOrNull()
    },
    private val androidTtsFallback: SpeechSynthesizerDelegate = AndroidPlatformTtsSynthesizer(),
    private val geminiTtsFetcher: (suspend (prompt: String, voiceName: String) -> Pair<ByteArray, String>?)? = null
) : RealAudioProviderAdapter {

    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Google Firebase AI Logic Audio"
    override val capabilities: Set<AudioProviderCapability> = setOf(
        AudioProviderCapability.AUDIO_PLANNING,
        AudioProviderCapability.VOICE_TTS
    )
    override val requiresTrustedBackendProxy: Boolean = false
    override val supportsVoiceCloning: Boolean = false
    override val officialEndpointPath: String = "firebase.ai/models/gemini-3.1-flash-tts-preview"
    override val officialDocumentationNote: String =
        "Uses provisioned Firebase AI Logic (App Check attested, no client API key). " +
            "Supports structured audio planning (gemini-3.8-flash) and real speech audio extraction " +
            "via gemini-3.1-flash-tts-preview with Android TextToSpeech fallback. " +
            "Google AI Pro membership does NOT automatically provide third-party API access."

    private val planningModel by lazy {
        Firebase.ai.generativeModel(
            modelName = com.example.ai.providers.GeminiModelFallbackPolicy.PRIMARY_MODEL,
            generationConfig = com.google.firebase.ai.type.generationConfig {
                thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
                    thinkingLevel = com.google.firebase.ai.type.ThinkingLevel.LOW
                }
            }
        )
    }

    override suspend fun checkAvailability(gateway: SecureAudioBackendGateway): AudioProviderStatusReport {
        val app = firebaseAppProvider()
        return if (app != null) {
            AudioProviderStatusReport(
                providerId = providerId,
                displayName = displayName,
                capabilities = capabilities,
                status = AudioProviderStatus.READY,
                requiresTrustedBackendProxy = false,
                supportsVoiceCloning = false,
                officialDocumentationNote = officialDocumentationNote,
                statusDetail = "Firebase AI Logic initialized (App Check enabled). Ready for Gemini scene audio planning and gemini-3.1-flash-tts-preview speech synthesis with Android TTS fallback."
            )
        } else {
            AudioProviderStatusReport(
                providerId = providerId,
                displayName = displayName,
                capabilities = capabilities,
                status = AudioProviderStatus.API_NOT_CONFIGURED,
                requiresTrustedBackendProxy = false,
                supportsVoiceCloning = false,
                officialDocumentationNote = officialDocumentationNote,
                statusDetail = "API NOT CONFIGURED: FirebaseApp is not initialized in this runtime environment."
            )
        }
    }

    override fun estimateCost(
        jobType: Phase24AudioJobType,
        durationSeconds: Int,
        characterCount: Int
    ): AudioCostEstimate = AudioCostEstimate(
        providerId = providerId,
        jobType = jobType,
        isVerifiedPricingAvailable = false,
        estimatedCostUsd = null,
        pricingDisclosure = "Firebase AI Logic free/Blaze quota applies per your Firebase project. No third-party billing key is used; Google AI Pro membership does not grant external API keys."
    )

    suspend fun generateStructuredAudioCueBrief(
        sceneTitle: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        dialogueText: String
    ): Result<String> {
        if (firebaseAppProvider() == null) {
            return Result.failure(IllegalStateException("API NOT CONFIGURED: FirebaseApp unavailable."))
        }
        return try {
            val prompt = """
                You are a Senior Film Sound & Dialogue Supervisor for Hindi/Indian & Global cinema.
                Provide a concise 3-line voice direction, music mood cue, and ambience cue for:
                Scene: $sceneTitle
                Language: ${language.displayName} (${language.bcp47Tag})
                Emotion: ${emotion.displayName}
                Dialogue: $dialogueText
            """.trimIndent()
            val response = withTimeout(45_000L) {
                planningModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("Firebase AI Logic returned an empty audio plan."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Firebase AI Logic timed out after 45 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI audio planning error", e)
            Result.failure(e)
        }
    }

    override suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome {
        if (text.isBlank()) {
            return AudioGenerationOutcome.Failed(
                providerId = providerId,
                status = AudioProviderStatus.UNAVAILABLE,
                message = "Dialogue text cannot be blank for voice synthesis."
            )
        }
        if (firebaseAppProvider() == null) {
            return AudioGenerationOutcome.Failed(
                providerId = providerId,
                status = AudioProviderStatus.API_NOT_CONFIGURED,
                message = "API NOT CONFIGURED: Firebase AI Logic is unavailable in this environment."
            )
        }

        val resolvedVoice = resolveGeminiPrebuiltVoiceName(voiceId, archetype)
        val prompt = buildGeminiTtsPrompt(text, language, emotion, archetype)
        var geminiFailureReason: String? = null

        try {
            val extracted: Pair<ByteArray, String>? = withTimeout(45_000L) {
                if (geminiTtsFetcher != null) {
                    geminiTtsFetcher.invoke(prompt, resolvedVoice)
                } else {
                    val ttsModel = Firebase.ai.generativeModel(
                        modelName = GEMINI_TTS_MODEL_ID,
                        generationConfig = generationConfig {
                            responseModalities = listOf(ResponseModality.AUDIO)
                            speechConfig = SpeechConfig(Voice(resolvedVoice))
                        }
                    )
                    val response = ttsModel.generateContent(prompt)
                    extractAudioPartFromResponse(response)
                }
            }
            if (extracted != null && extracted.first.isNotEmpty()) {
                val (normalizedBytes, formatLabel) = normalizeExtractedSpeechBytes(
                    rawBytes = extracted.first,
                    mimeType = extracted.second
                )
                if (normalizedBytes.size >= 44) {
                    return AudioGenerationOutcome.CompletedDirectAudio(
                        providerId = providerId,
                        audioBytes = normalizedBytes,
                        formatLabel = formatLabel,
                        statusMessage = "Synthesized real speech audio via $GEMINI_TTS_MODEL_ID ($resolvedVoice, $formatLabel, ${normalizedBytes.size} bytes)."
                    )
                }
            }
            geminiFailureReason = "$GEMINI_TTS_MODEL_ID returned no valid inline audio payload."
        } catch (e: TimeoutCancellationException) {
            geminiFailureReason = "$GEMINI_TTS_MODEL_ID timed out after 45s."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini TTS synthesis failed; attempting Android TextToSpeech fallback", e)
            geminiFailureReason = e.localizedMessage ?: e::class.java.simpleName
        }

        // Real on-device fallback: Android TextToSpeech synthesizeToFile()
        val tempFile = File(
            File(context.cacheDir, "phase24_tts_fallback").apply { mkdirs() },
            "tts_fb_${UUID.randomUUID().toString().take(8)}.wav"
        )
        return try {
            val localOutcome = androidTtsFallback.synthesizeLineToWav(
                context = context,
                text = text,
                language = language.displayName,
                pitch = pitch,
                speakingSpeed = speakingSpeed,
                outputFile = tempFile
            )
            val localFilePath = localOutcome.outputFilePath
            if (localOutcome.success && !localFilePath.isNullOrBlank()) {
                val outFile = File(localFilePath)
                val validation = AudioContainerValidator.inspectFile(outFile)
                if (validation.isValidAudioContainer) {
                    val bytes = outFile.readBytes()
                    AudioGenerationOutcome.CompletedDirectAudio(
                        providerId = localOutcome.providerId,
                        audioBytes = bytes,
                        formatLabel = "${validation.formatLabel} (Android TTS Fallback)",
                        statusMessage = "Gemini TTS unavailable ($geminiFailureReason); synthesized real speech via Android TextToSpeech (${bytes.size} bytes)."
                    )
                } else {
                    AudioGenerationOutcome.Failed(
                        providerId = providerId,
                        status = AudioProviderStatus.UNAVAILABLE,
                        message = "Gemini TTS failed ($geminiFailureReason) and Android TTS output failed validation (${validation.detail})."
                    )
                }
            } else {
                AudioGenerationOutcome.Failed(
                    providerId = providerId,
                    status = AudioProviderStatus.UNAVAILABLE,
                    message = "Gemini TTS failed ($geminiFailureReason) and Android TTS fallback unavailable (${localOutcome.detailMessage})."
                )
            }
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    /**
     * Synthesizes real speech directly to a verified WAV/audio file on disk.
     * Attempts `gemini-3.1-flash-tts-preview` first when FirebaseApp is initialized, then
     * automatically falls back to `AndroidPlatformTtsSynthesizer` (even offline) without
     * ever fabricating synthetic placeholder speech.
     */
    suspend fun synthesizeSpeechToVerifiedWavFile(
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        outputFile: File,
        gateway: SecureAudioBackendGateway? = null
    ): DirectSpeechFileResult {
        if (text.isBlank()) {
            return DirectSpeechFileResult(
                success = false,
                outputFilePath = null,
                formatLabel = null,
                providerId = providerId,
                statusMessage = "Cannot synthesize blank dialogue text."
            )
        }
        outputFile.parentFile?.mkdirs()

        var geminiError: String? = null
        if (firebaseAppProvider() != null) {
            val resolvedVoice = resolveGeminiPrebuiltVoiceName(voiceId, archetype)
            val prompt = buildGeminiTtsPrompt(text, language, emotion, archetype)
            try {
                val extracted: Pair<ByteArray, String>? = withTimeout(45_000L) {
                    if (geminiTtsFetcher != null) {
                        geminiTtsFetcher.invoke(prompt, resolvedVoice)
                    } else {
                        val ttsModel = Firebase.ai.generativeModel(
                            modelName = GEMINI_TTS_MODEL_ID,
                            generationConfig = generationConfig {
                                responseModalities = listOf(ResponseModality.AUDIO)
                                speechConfig = SpeechConfig(Voice(resolvedVoice))
                            }
                        )
                        val response = ttsModel.generateContent(prompt)
                        extractAudioPartFromResponse(response)
                    }
                }
                if (extracted != null && extracted.first.isNotEmpty()) {
                    val (normalizedBytes, formatLabel) = normalizeExtractedSpeechBytes(
                        rawBytes = extracted.first,
                        mimeType = extracted.second
                    )
                    outputFile.writeBytes(normalizedBytes)
                    val validation = AudioContainerValidator.inspectFile(outputFile)
                    if (validation.isValidAudioContainer) {
                        return DirectSpeechFileResult(
                            success = true,
                            outputFilePath = outputFile.absolutePath,
                            formatLabel = validation.formatLabel,
                            providerId = providerId,
                            statusMessage = "Real speech synthesized via $GEMINI_TTS_MODEL_ID ($resolvedVoice, ${outputFile.length()} bytes).",
                            fallbackUsed = false
                        )
                    }
                    runCatching { outputFile.delete() }
                    geminiError = "Gemini TTS output failed container verification (${validation.detail})."
                } else {
                    geminiError = "$GEMINI_TTS_MODEL_ID returned no inline audio part."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                geminiError = e.localizedMessage ?: e::class.java.simpleName
            }
        } else {
            geminiError = "FirebaseApp not initialized in current runtime"
        }

        // Fallback to Android TextToSpeech engine
        val localResult = androidTtsFallback.synthesizeLineToWav(
            context = context,
            text = text,
            language = language.displayName,
            pitch = pitch,
            speakingSpeed = speakingSpeed,
            outputFile = outputFile
        )
        val localResultPath = localResult.outputFilePath
        if (localResult.success && !localResultPath.isNullOrBlank()) {
            val outFile = File(localResultPath)
            val validation = AudioContainerValidator.inspectFile(outFile)
            if (validation.isValidAudioContainer) {
                return DirectSpeechFileResult(
                    success = true,
                    outputFilePath = outFile.absolutePath,
                    formatLabel = validation.formatLabel,
                    providerId = localResult.providerId,
                    statusMessage = "Real speech synthesized via Android TextToSpeech fallback (Gemini TTS skipped: $geminiError).",
                    fallbackUsed = true
                )
            }
        }
        return DirectSpeechFileResult(
            success = false,
            outputFilePath = null,
            formatLabel = null,
            providerId = providerId,
            statusMessage = "Speech synthesis unavailable — Gemini TTS: $geminiError; Android TTS: ${localResult.detailMessage}."
        )
    }

    override suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId = providerId,
        status = AudioProviderStatus.NOT_SUPPORTED,
        message = "Google Firebase AI Logic text models do not synthesize full music audio files directly. Configure an authorized music provider proxy or import licensed music."
    )

    override suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId = providerId,
        status = AudioProviderStatus.NOT_SUPPORTED,
        message = "Google Firebase AI Logic does not provide a video lip-sync rendering worker. Configure an authorized Lip-Sync backend worker."
    )

    override suspend fun pollJob(
        gateway: SecureAudioBackendGateway,
        providerJobId: String
    ): AudioJobPollOutcome = AudioJobPollOutcome.Failed(
        providerJobId = providerJobId,
        status = AudioProviderStatus.NOT_SUPPORTED,
        message = "Firebase AI Logic audio planning is synchronous and does not have background poll jobs."
    )

    companion object {
        const val PROVIDER_ID = "google_firebase_ai_audio"
        const val GEMINI_TTS_MODEL_ID = "gemini-3.1-flash-tts-preview"
        const val DEFAULT_GEMINI_TTS_SAMPLE_RATE = 24_000

        private val KNOWN_GEMINI_VOICES = setOf(
            "Kore", "Puck", "Charon", "Fenrir", "Aoede", "Leda", "Orus", "Zephyr"
        )

        fun resolveGeminiPrebuiltVoiceName(
            requestedVoiceId: String,
            archetype: VoiceCharacterArchetype
        ): String {
            val trimmed = requestedVoiceId.trim()
            if (trimmed in KNOWN_GEMINI_VOICES) return trimmed
            return when (archetype) {
                VoiceCharacterArchetype.HERO -> "Orus"
                VoiceCharacterArchetype.HEROINE -> "Kore"
                VoiceCharacterArchetype.VILLAIN -> "Charon"
                VoiceCharacterArchetype.SUPPORTING -> "Zephyr"
            }
        }

        fun buildGeminiTtsPrompt(
            text: String,
            language: AudioLanguage,
            emotion: VoiceEmotion,
            archetype: VoiceCharacterArchetype
        ): String =
            "Speak the following ${language.displayName} cinema dialogue clearly as a ${archetype.displayName} " +
                "with a ${emotion.displayName.lowercase(Locale.US)} delivery. Say only the dialogue text:\n$text"

        fun extractAudioPartFromResponse(response: GenerateContentResponse): Pair<ByteArray, String>? {
            val inlinePart = response.candidates
                .flatMap { it.content.parts }
                .filterIsInstance<InlineDataPart>()
                .firstOrNull { part ->
                    part.inlineData.isNotEmpty() &&
                        (part.mimeType.startsWith("audio/", ignoreCase = true) || part.mimeType.isBlank())
                } ?: return null
            return inlinePart.inlineData to inlinePart.mimeType
        }

        /**
         * Normalizes extracted Gemini TTS audio bytes:
         * - If already a verified WAV/MP3/AAC/OGG/FLAC container, preserves bytes as-is.
         * - If raw linear PCM (`audio/L16`, `audio/pcm`, `audio/raw`), wraps into a valid RIFF PCM16 WAV.
         */
        fun normalizeExtractedSpeechBytes(
            rawBytes: ByteArray,
            mimeType: String
        ): Pair<ByteArray, String> {
            val lowerMime = mimeType.lowercase(Locale.US)
            val alreadyContainer = rawBytes.size >= 12 && (
                (rawBytes[0] == 'R'.code.toByte() && rawBytes[1] == 'I'.code.toByte() &&
                    rawBytes[2] == 'F'.code.toByte() && rawBytes[3] == 'F'.code.toByte()) ||
                    (rawBytes[0] == 'I'.code.toByte() && rawBytes[1] == 'D'.code.toByte() &&
                        rawBytes[2] == '3'.code.toByte()) ||
                    (rawBytes[0] == 'O'.code.toByte() && rawBytes[1] == 'g'.code.toByte() &&
                        rawBytes[2] == 'g'.code.toByte() && rawBytes[3] == 'S'.code.toByte()) ||
                    (rawBytes[0] == 'f'.code.toByte() && rawBytes[1] == 'L'.code.toByte() &&
                        rawBytes[2] == 'a'.code.toByte() && rawBytes[3] == 'C'.code.toByte()) ||
                    (rawBytes[0] == 0xFF.toByte() && (rawBytes[1].toInt() and 0xE0) == 0xE0)
                )
            if (alreadyContainer) {
                val label = when {
                    lowerMime.contains("wav") || rawBytes[0] == 'R'.code.toByte() -> "WAV"
                    lowerMime.contains("mpeg") || lowerMime.contains("mp3") -> "MP3"
                    lowerMime.contains("ogg") -> "OGG"
                    lowerMime.contains("flac") -> "FLAC"
                    else -> "AUDIO"
                }
                return rawBytes to label
            }

            val sampleRate = parseSampleRateFromMime(lowerMime) ?: DEFAULT_GEMINI_TTS_SAMPLE_RATE
            val channels = parseChannelsFromMime(lowerMime) ?: 1
            val pcmBytes = if (lowerMime.contains("endianness=big")) {
                swap16BitEndianness(rawBytes)
            } else {
                rawBytes
            }
            val wavBytes = wrapPcm16BytesAsWav(
                pcm16LittleEndian = pcmBytes,
                sampleRateHz = sampleRate,
                channels = channels
            )
            return wavBytes to "WAV (PCM16 ${sampleRate}Hz)"
        }

        fun parseSampleRateFromMime(mimeType: String): Int? {
            val match = Regex("rate=(\\d+)").find(mimeType) ?: return null
            return match.groupValues.getOrNull(1)?.toIntOrNull()?.coerceIn(8_000, 96_000)
        }

        fun parseChannelsFromMime(mimeType: String): Int? {
            val match = Regex("channels=(\\d+)").find(mimeType) ?: return null
            return match.groupValues.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 2)
        }

        fun swap16BitEndianness(input: ByteArray): ByteArray {
            val evenLen = input.size - (input.size % 2)
            val out = ByteArray(evenLen)
            var i = 0
            while (i < evenLen) {
                out[i] = input[i + 1]
                out[i + 1] = input[i]
                i += 2
            }
            return out
        }

        fun wrapPcm16BytesAsWav(
            pcm16LittleEndian: ByteArray,
            sampleRateHz: Int = DEFAULT_GEMINI_TTS_SAMPLE_RATE,
            channels: Int = 1
        ): ByteArray {
            val safeChannels = channels.coerceIn(1, 2)
            val safeRate = sampleRateHz.coerceIn(8_000, 96_000)
            val alignedDataLen = pcm16LittleEndian.size - (pcm16LittleEndian.size % (safeChannels * 2))
            val byteRate = safeRate * safeChannels * 2
            val blockAlign = (safeChannels * 2).toShort()
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put('R'.code.toByte()); put('I'.code.toByte()); put('F'.code.toByte()); put('F'.code.toByte())
                putInt(36 + alignedDataLen)
                put('W'.code.toByte()); put('A'.code.toByte()); put('V'.code.toByte()); put('E'.code.toByte())
                put('f'.code.toByte()); put('m'.code.toByte()); put('t'.code.toByte()); put(' '.code.toByte())
                putInt(16) // PCM subchunk1 size
                putShort(1) // PCM format = 1
                putShort(safeChannels.toShort())
                putInt(safeRate)
                putInt(byteRate)
                putShort(blockAlign)
                putShort(16) // Bits per sample
                put('d'.code.toByte()); put('a'.code.toByte()); put('t'.code.toByte()); put('a'.code.toByte())
                putInt(alignedDataLen)
            }.array()
            val baos = ByteArrayOutputStream(44 + alignedDataLen)
            baos.write(header)
            if (alignedDataLen > 0) {
                baos.write(pcm16LittleEndian, 0, alignedDataLen)
            }
            return baos.toByteArray()
        }
    }
}

/**
 * Base adapter for authorized cloud audio/music/lip-sync providers accessed ONLY through
 * the user's trusted HTTPS backend proxy. Never stores client secrets and never fabricates responses.
 */
abstract class ProxyAudioProviderAdapter : RealAudioProviderAdapter {

    override val requiresTrustedBackendProxy: Boolean = true

    override suspend fun checkAvailability(gateway: SecureAudioBackendGateway): AudioProviderStatusReport {
        if (!gateway.isBackendConfigured()) {
            return AudioProviderStatusReport(
                providerId = providerId,
                displayName = displayName,
                capabilities = capabilities,
                status = AudioProviderStatus.API_NOT_CONFIGURED,
                requiresTrustedBackendProxy = true,
                supportsVoiceCloning = supportsVoiceCloning,
                officialDocumentationNote = officialDocumentationNote,
                statusDetail = "API NOT CONFIGURED: Configure a trusted HTTPS backend proxy URL with authorized server-side credentials. Google AI Pro does not grant third-party API access."
            )
        }
        val response = gateway.getAudioProviderHealth(providerId)
        val status = mapHttpToProviderStatus(response)
        val detail = extractMessage(response) ?: when (status) {
            AudioProviderStatus.READY -> "Authorized backend reports $displayName READY."
            AudioProviderStatus.API_NOT_CONFIGURED -> "API NOT CONFIGURED on trusted backend proxy."
            AudioProviderStatus.AUTHENTICATION_REQUIRED -> "Sign in with Firebase Authentication to verify $displayName."
            AudioProviderStatus.QUOTA_EXCEEDED -> "$displayName quota exceeded on backend."
            else -> "$displayName unavailable (HTTP ${response.httpCode})."
        }
        return AudioProviderStatusReport(
            providerId = providerId,
            displayName = displayName,
            capabilities = capabilities,
            status = status,
            requiresTrustedBackendProxy = true,
            supportsVoiceCloning = supportsVoiceCloning,
            officialDocumentationNote = officialDocumentationNote,
            statusDetail = detail
        )
    }

    override suspend fun pollJob(
        gateway: SecureAudioBackendGateway,
        providerJobId: String
    ): AudioJobPollOutcome {
        if (!gateway.isBackendConfigured()) {
            return AudioJobPollOutcome.Failed(
                providerJobId = providerJobId,
                status = AudioProviderStatus.API_NOT_CONFIGURED,
                message = "API NOT CONFIGURED: Trusted backend proxy URL is missing."
            )
        }
        val response = gateway.pollAudioJob(
            providerId = providerId,
            providerJobId = providerJobId,
            officialPollPath = "$officialEndpointPath/$providerJobId"
        )
        if (response.transportError != null || response.httpCode !in 200..299) {
            return AudioJobPollOutcome.Failed(
                providerJobId = providerJobId,
                status = mapHttpToProviderStatus(response),
                message = extractMessage(response) ?: (response.transportError ?: "Poll failed (HTTP ${response.httpCode}).")
            )
        }
        val json = runCatching { JSONObject(response.body) }.getOrNull()
        val remoteStatus = json?.optString("status").orEmpty().uppercase()
        val outputUrl = json?.optString("outputUrl").orEmpty().ifBlank { json?.optString("audioUrl").orEmpty() }
            .ifBlank { json?.optString("videoUrl").orEmpty() }
        return when {
            remoteStatus in setOf("COMPLETED", "SUCCEEDED", "DONE") && outputUrl.isNotBlank() ->
                AudioJobPollOutcome.Completed(providerJobId, outputUrl, "$displayName job completed with verified output URL.")
            remoteStatus in setOf("FAILED", "ERROR", "CANCELLED") ->
                AudioJobPollOutcome.Failed(
                    providerJobId,
                    AudioProviderStatus.FAILED,
                    json?.optString("error").orEmpty().ifBlank { "$displayName reported job failure." }
                )
            else ->
                AudioJobPollOutcome.InProgress(
                    providerJobId,
                    json?.optString("message").orEmpty().ifBlank { "$displayName job status: ${remoteStatus.ifBlank { "PROCESSING" }}" }
                )
        }
    }

    protected fun parseSubmitResponse(response: BackendHttpResponse): AudioGenerationOutcome {
        if (response.transportError != null || response.httpCode !in 200..299) {
            return AudioGenerationOutcome.Failed(
                providerId = providerId,
                status = mapHttpToProviderStatus(response),
                message = extractMessage(response) ?: (response.transportError ?: "Backend rejected request (HTTP ${response.httpCode}).")
            )
        }
        val json = runCatching { JSONObject(response.body) }.getOrNull()
            ?: return AudioGenerationOutcome.Failed(
                providerId = providerId,
                status = AudioProviderStatus.FAILED,
                message = "Trusted backend returned malformed JSON."
            )
        val jobId = json.optString("jobId").ifBlank { json.optString("id") }.ifBlank { "job-${System.currentTimeMillis()}" }
        val outputUrl = json.optString("outputUrl").ifBlank { json.optString("audioUrl") }
            .ifBlank { json.optString("videoUrl") }.takeIf { it.isNotBlank() }
        val msg = json.optString("message").ifBlank { "Submitted to $displayName via trusted HTTPS proxy." }
        return AudioGenerationOutcome.Submitted(
            providerId = providerId,
            providerJobId = jobId,
            statusMessage = msg,
            remoteOutputUrl = outputUrl
        )
    }

    companion object {
        fun mapHttpToProviderStatus(response: BackendHttpResponse): AudioProviderStatus {
            if (response.transportError != null) {
                return if (response.transportError.contains("not configured", ignoreCase = true)) {
                    AudioProviderStatus.API_NOT_CONFIGURED
                } else {
                    AudioProviderStatus.TEMPORARILY_UNAVAILABLE
                }
            }
            val parsed = runCatching { JSONObject(response.body) }.getOrNull()
            val explicit = parsed?.optString("status")?.uppercase().orEmpty()
            if (explicit.isNotBlank()) {
                when (explicit) {
                    "READY", "OK", "HEALTHY" -> return AudioProviderStatus.READY
                    "API_NOT_CONFIGURED", "NOT_CONFIGURED" -> return AudioProviderStatus.API_NOT_CONFIGURED
                    "AUTHENTICATION_REQUIRED", "UNAUTHENTICATED" -> return AudioProviderStatus.AUTHENTICATION_REQUIRED
                    "QUOTA_EXCEEDED" -> return AudioProviderStatus.QUOTA_EXCEEDED
                    "TEMPORARILY_UNAVAILABLE" -> return AudioProviderStatus.TEMPORARILY_UNAVAILABLE
                    "NOT_SUPPORTED" -> return AudioProviderStatus.NOT_SUPPORTED
                }
            }
            return when (response.httpCode) {
                in 200..299 -> AudioProviderStatus.READY
                401, 403 -> AudioProviderStatus.AUTHENTICATION_REQUIRED
                429 -> AudioProviderStatus.QUOTA_EXCEEDED
                501 -> AudioProviderStatus.API_NOT_CONFIGURED
                502, 503, 504 -> AudioProviderStatus.TEMPORARILY_UNAVAILABLE
                else -> AudioProviderStatus.FAILED
            }
        }

        fun extractMessage(response: BackendHttpResponse): String? {
            if (response.body.isBlank()) return response.transportError
            val parsed = runCatching { JSONObject(response.body) }.getOrNull()
            return parsed?.optString("error")?.takeIf { it.isNotBlank() }
                ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
                ?: response.transportError
        }
    }
}

/**
 * 2. OpenAI TTS Adapter (official endpoint `/v1/audio/speech` proxied via trusted HTTPS backend).
 */
class OpenAiTtsProxyAdapter : ProxyAudioProviderAdapter() {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "OpenAI TTS (Proxy)"
    override val capabilities: Set<AudioProviderCapability> = setOf(AudioProviderCapability.VOICE_TTS)
    override val supportsVoiceCloning: Boolean = false
    override val officialEndpointPath: String = "/v1/audio/speech"
    override val officialDocumentationNote: String =
        "Official OpenAI Audio Speech API (/v1/audio/speech) invoked exclusively by your trusted HTTPS backend proxy. No OpenAI key is stored in the APK."

    override fun estimateCost(
        jobType: Phase24AudioJobType,
        durationSeconds: Int,
        characterCount: Int
    ): AudioCostEstimate = AudioCostEstimate(
        providerId = providerId,
        jobType = jobType,
        isVerifiedPricingAvailable = false,
        estimatedCostUsd = null,
        pricingDisclosure = "Pricing is billed to your backend's OpenAI account ($characterCount chars). Verify live OpenAI TTS pricing in your OpenAI dashboard before approving."
    )

    override suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome {
        if (!gateway.isBackendConfigured()) {
            return AudioGenerationOutcome.Failed(
                providerId,
                AudioProviderStatus.API_NOT_CONFIGURED,
                "API NOT CONFIGURED: Configure a trusted HTTPS backend proxy with OpenAI TTS credentials."
            )
        }
        val payload = JSONObject().apply {
            put("model", "gpt-4o-mini-tts")
            put("input", text)
            put("voice", voiceId.ifBlank { "alloy" })
            put("response_format", "wav")
            put("speed", speakingSpeed.coerceIn(0.25f, 4.0f).toDouble())
            put("instructions", "Speak in ${language.displayName} (${language.bcp47Tag}) as a ${archetype.displayName} with ${emotion.displayName} emotion: ${emotion.deliveryHint}")
        }
        return parseSubmitResponse(
            gateway.submitAudioJob(
                providerId = providerId,
                jobType = Phase24AudioJobType.VOICE_SYNTHESIS,
                officialEndpointPath = officialEndpointPath,
                payload = payload,
                idempotencyKey = idempotencyKey,
                userApprovedPaid = userApprovedPaid
            )
        )
    }

    override suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "OpenAI TTS does not support cinematic background music generation."
    )

    override suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "OpenAI TTS does not support video lip-sync processing."
    )

    companion object {
        const val PROVIDER_ID = "openai_tts"
    }
}

/**
 * 3. ElevenLabs Voice Adapter (official endpoint `/v1/text-to-speech/{voice_id}` proxied via trusted HTTPS backend).
 */
class ElevenLabsVoiceProxyAdapter : ProxyAudioProviderAdapter() {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "ElevenLabs Voice (Proxy)"
    override val capabilities: Set<AudioProviderCapability> = setOf(
        AudioProviderCapability.VOICE_TTS,
        AudioProviderCapability.VOICE_CLONING
    )
    override val supportsVoiceCloning: Boolean = true
    override val officialEndpointPath: String = "/v1/text-to-speech/{voice_id}"
    override val officialDocumentationNote: String =
        "Official ElevenLabs TTS API (/v1/text-to-speech/{voice_id}) via trusted HTTPS backend proxy. Voice cloning requires explicit voice-owner consent and backend authorization."

    override fun estimateCost(
        jobType: Phase24AudioJobType,
        durationSeconds: Int,
        characterCount: Int
    ): AudioCostEstimate = AudioCostEstimate(
        providerId = providerId,
        jobType = jobType,
        isVerifiedPricingAvailable = false,
        estimatedCostUsd = null,
        pricingDisclosure = "ElevenLabs character credits ($characterCount chars) depend on your backend's subscription tier. Confirm current pricing on your ElevenLabs dashboard before approving."
    )

    override suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome {
        if (!gateway.isBackendConfigured()) {
            return AudioGenerationOutcome.Failed(
                providerId,
                AudioProviderStatus.API_NOT_CONFIGURED,
                "API NOT CONFIGURED: Configure a trusted HTTPS backend proxy with ElevenLabs credentials."
            )
        }
        val cleanVoiceId = voiceId.ifBlank { "default" }
        val payload = JSONObject().apply {
            put("text", text)
            put("model_id", "eleven_multilingual_v2")
            put("language_code", language.bcp47Tag.substringBefore("-"))
            put("voice_id", cleanVoiceId)
            put("voice_settings", JSONObject().apply {
                put("stability", if (emotion == VoiceEmotion.SERIOUS || emotion == VoiceEmotion.POWERFUL) 0.65 else 0.45)
                put("similarity_boost", 0.78)
                put("speed", speakingSpeed.coerceIn(0.7f, 1.2f).toDouble())
            })
        }
        return parseSubmitResponse(
            gateway.submitAudioJob(
                providerId = providerId,
                jobType = Phase24AudioJobType.VOICE_SYNTHESIS,
                officialEndpointPath = "/v1/text-to-speech/$cleanVoiceId",
                payload = payload,
                idempotencyKey = idempotencyKey,
                userApprovedPaid = userApprovedPaid
            )
        )
    }

    override suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "ElevenLabs Voice adapter is scoped to speech synthesis, not full score generation."
    )

    override suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "ElevenLabs Voice adapter does not perform video lip-sync rendering."
    )

    companion object {
        const val PROVIDER_ID = "elevenlabs_voice"
    }
}

/**
 * 4. Authorized AI Music Composer Proxy Adapter (delegates to the studio's configured backend music provider).
 */
class AuthorizedMusicProxyAdapter : ProxyAudioProviderAdapter() {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Authorized Music Provider (Proxy)"
    override val capabilities: Set<AudioProviderCapability> = setOf(AudioProviderCapability.MUSIC_GENERATION)
    override val supportsVoiceCloning: Boolean = false
    override val officialEndpointPath: String = "/v1/audio/music/generate"
    override val officialDocumentationNote: String =
        "Routes music generation through your configured HTTPS backend to your licensed music model. Never invents third-party endpoints or fabricates audio."

    override fun estimateCost(
        jobType: Phase24AudioJobType,
        durationSeconds: Int,
        characterCount: Int
    ): AudioCostEstimate = AudioCostEstimate(
        providerId = providerId,
        jobType = jobType,
        isVerifiedPricingAvailable = false,
        estimatedCostUsd = null,
        pricingDisclosure = "Music generation cost (${durationSeconds}s cue) is determined by your configured backend music provider. Confirm live pricing before approving."
    )

    override suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "Music provider adapter does not synthesize speech dialogue."
    )

    override suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome {
        if (!gateway.isBackendConfigured()) {
            return AudioGenerationOutcome.Failed(
                providerId,
                AudioProviderStatus.API_NOT_CONFIGURED,
                "API NOT CONFIGURED: Configure a trusted HTTPS backend proxy with an authorized music provider, or import licensed music locally."
            )
        }
        val payload = JSONObject().apply {
            put("category", category.name)
            put("durationSeconds", durationSeconds.coerceIn(5, 300))
            put("intensity", intensity.coerceIn(0f, 1f).toDouble())
            put("tempoBpm", tempoBpm.coerceIn(40, 200))
            put("prompt", moodPrompt)
        }
        return parseSubmitResponse(
            gateway.submitAudioJob(
                providerId = providerId,
                jobType = Phase24AudioJobType.MUSIC_GENERATION,
                officialEndpointPath = officialEndpointPath,
                payload = payload,
                idempotencyKey = idempotencyKey,
                userApprovedPaid = userApprovedPaid
            )
        )
    }

    override suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "Music provider adapter does not execute lip-sync processing."
    )

    companion object {
        const val PROVIDER_ID = "authorized_music_proxy"
    }
}

/**
 * 5. Authorized Lip-Sync Worker Proxy Adapter.
 * Executes real lip-sync ONLY when a configured compatible backend worker is available.
 */
class AuthorizedLipSyncWorkerAdapter : ProxyAudioProviderAdapter() {
    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Authorized Lip-Sync Worker (Proxy)"
    override val capabilities: Set<AudioProviderCapability> = setOf(AudioProviderCapability.LIP_SYNC)
    override val supportsVoiceCloning: Boolean = false
    override val officialEndpointPath: String = "/v1/audio/lipsync/submit"
    override val officialDocumentationNote: String =
        "Connects to your configured HTTPS lip-sync worker backend. UI alignment remains PREVIEW TIMING ONLY until a real worker completes and returns a verified MP4."

    override fun estimateCost(
        jobType: Phase24AudioJobType,
        durationSeconds: Int,
        characterCount: Int
    ): AudioCostEstimate = AudioCostEstimate(
        providerId = providerId,
        jobType = jobType,
        isVerifiedPricingAvailable = false,
        estimatedCostUsd = null,
        pricingDisclosure = "Lip-sync worker GPU/API cost (${durationSeconds}s video) is billed on your configured backend. Confirm live pricing before approving."
    )

    override suspend fun submitVoiceSynthesis(
        gateway: SecureAudioBackendGateway,
        text: String,
        language: AudioLanguage,
        emotion: VoiceEmotion,
        archetype: VoiceCharacterArchetype,
        voiceId: String,
        speakingSpeed: Float,
        pitch: Float,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "Lip-Sync worker does not synthesize voice dialogue."
    )

    override suspend fun submitMusicGeneration(
        gateway: SecureAudioBackendGateway,
        category: CinematicMusicCategory,
        durationSeconds: Int,
        intensity: Float,
        tempoBpm: Int,
        moodPrompt: String,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome = AudioGenerationOutcome.Failed(
        providerId,
        AudioProviderStatus.NOT_SUPPORTED,
        "Lip-Sync worker does not generate music."
    )

    override suspend fun submitLipSyncJob(
        gateway: SecureAudioBackendGateway,
        sceneNumber: Int,
        characterName: String,
        voiceAudioPath: String,
        sceneVideoPath: String,
        dialogueStartMs: Long,
        avOffsetMs: Long,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): AudioGenerationOutcome {
        if (!gateway.isBackendConfigured()) {
            return AudioGenerationOutcome.Failed(
                providerId,
                AudioProviderStatus.API_NOT_CONFIGURED,
                "API NOT CONFIGURED: No authorized lip-sync worker backend is configured. Session remains PREVIEW TIMING ONLY."
            )
        }
        val payload = JSONObject().apply {
            put("sceneNumber", sceneNumber)
            put("characterName", characterName)
            put("voiceAudioRef", voiceAudioPath)
            put("sceneVideoRef", sceneVideoPath)
            put("dialogueStartMs", dialogueStartMs)
            put("avOffsetMs", avOffsetMs)
        }
        return parseSubmitResponse(
            gateway.submitAudioJob(
                providerId = providerId,
                jobType = Phase24AudioJobType.LIP_SYNC_PROCESSING,
                officialEndpointPath = officialEndpointPath,
                payload = payload,
                idempotencyKey = idempotencyKey,
                userApprovedPaid = userApprovedPaid
            )
        )
    }

    companion object {
        const val PROVIDER_ID = "authorized_lipsync_worker"
    }
}

/**
 * Unified Phase 24 Audio Provider Manager.
 */
class Phase24AudioProviderManager(
    val gateway: SecureAudioBackendGateway,
    val adapters: List<RealAudioProviderAdapter>
) {
    fun getAdapter(providerId: String): RealAudioProviderAdapter? =
        adapters.firstOrNull { it.providerId == providerId }

    fun getVoiceProviders(): List<RealAudioProviderAdapter> =
        adapters.filter { AudioProviderCapability.VOICE_TTS in it.capabilities }

    fun getMusicProviders(): List<RealAudioProviderAdapter> =
        adapters.filter { AudioProviderCapability.MUSIC_GENERATION in it.capabilities }

    fun getLipSyncProviders(): List<RealAudioProviderAdapter> =
        adapters.filter { AudioProviderCapability.LIP_SYNC in it.capabilities }

    suspend fun checkAllProviders(): List<AudioProviderStatusReport> =
        adapters.map { it.checkAvailability(gateway) }

    suspend fun checkProvider(providerId: String): AudioProviderStatusReport {
        val adapter = getAdapter(providerId)
            ?: return AudioProviderStatusReport(
                providerId = providerId,
                displayName = providerId,
                capabilities = emptySet(),
                status = AudioProviderStatus.NOT_SUPPORTED,
                requiresTrustedBackendProxy = true,
                supportsVoiceCloning = false,
                officialDocumentationNote = "Unknown provider.",
                statusDetail = "Provider '$providerId' is not registered."
            )
        return adapter.checkAvailability(gateway)
    }

    companion object {
        fun createDefault(
            context: Context,
            gateway: SecureAudioBackendGateway
        ): Phase24AudioProviderManager = Phase24AudioProviderManager(
            gateway = gateway,
            adapters = listOf(
                GoogleFirebaseAiAudioAdapter(context),
                OpenAiTtsProxyAdapter(),
                ElevenLabsVoiceProxyAdapter(),
                AuthorizedMusicProxyAdapter(),
                AuthorizedLipSyncWorkerAdapter(),
                Tier2KokoroTtsAdapter(),
                Tier2MuseTalkLipSyncAdapter()
            )
        )
    }
}
