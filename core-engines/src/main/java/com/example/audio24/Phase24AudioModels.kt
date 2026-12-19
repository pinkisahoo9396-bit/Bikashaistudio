package com.example.audio24

import java.io.File
import java.util.Locale

/**
 * Supported dialogue & voice studio languages for BIKASH AI STUDIO Phase 24.
 */
enum class AudioLanguage(
    val displayName: String,
    val bcp47Tag: String,
    val nativeLabel: String
) {
    HINDI("Hindi", "hi-IN", "हिन्दी"),
    ENGLISH("English", "en-US", "English"),
    ODIA("Odia", "or-IN", "ଓଡ଼ିଆ");

    fun toLocale(): Locale = when (this) {
        HINDI -> Locale.Builder().setLanguage("hi").setRegion("IN").build()
        ENGLISH -> Locale.US
        ODIA -> Locale.Builder().setLanguage("or").setRegion("IN").build()
    }

    companion object {
        fun fromStored(value: String?): AudioLanguage {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.displayName.equals(value, ignoreCase = true) ||
                    it.bcp47Tag.equals(value, ignoreCase = true)
            } ?: HINDI
        }
    }
}

/**
 * Character voice role archetypes for Hindi/Indian & Global cinema casting.
 */
enum class VoiceCharacterArchetype(
    val displayName: String,
    val defaultPitch: Float,
    val defaultSpeed: Float,
    val defaultTimbreHint: String
) {
    HERO("Hero", 0.95f, 1.0f, "Warm resonant baritone, commanding clarity"),
    HEROINE("Heroine", 1.12f, 1.0f, "Expressive mezzo-soprano, clear emotional nuance"),
    VILLAIN("Villain", 0.82f, 0.92f, "Deep gravelly bass, deliberate dramatic cadence"),
    SUPPORTING("Supporting", 1.02f, 1.03f, "Naturalistic conversational cinematic voice");

    companion object {
        fun fromStored(value: String?): VoiceCharacterArchetype {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: SUPPORTING
        }
    }
}

/**
 * Required expressive vocal emotions for the Voice Studio.
 */
enum class VoiceEmotion(val displayName: String, val deliveryHint: String) {
    HAPPY("Happy", "Bright, uplifted intonation and energetic phrasing"),
    SAD("Sad", "Soft breathy cadence with measured pauses"),
    ANGRY("Angry", "Sharp projection, heightened vocal tension, crisp consonants"),
    FEAR("Fear", "Tremulous breath control, faster hesitant rhythm"),
    ROMANTIC("Romantic", "Warm intimate timbre, gentle lyrical pacing"),
    SERIOUS("Serious", "Grounded, steady, authoritative delivery"),
    POWERFUL("Powerful", "Commanding cinematic projection with resonant chest tone");

    companion object {
        fun fromStored(value: String?): VoiceEmotion {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: SERIOUS
        }
    }
}

/**
 * Required cinematic background music categories for AI Music Composer.
 */
enum class CinematicMusicCategory(
    val displayName: String,
    val defaultBpm: Int,
    val instrumentationHint: String
) {
    ACTION("Action", 132, "Taiko & dhol percussion, brass ostinato, driving low strings"),
    SUSPENSE("Suspense", 84, "Sub-bass pulse, muted strings, distant metallic textures"),
    HORROR("Horror", 68, "Dissonant bowed clusters, eerie drones, sudden stingers"),
    ROMANCE("Romance", 76, "Bansuri flute, warm solo cello, acoustic guitar, soft pads"),
    EMOTIONAL("Emotional", 70, "Solo piano, sarangi/violin melody, swelling warm strings"),
    COMEDY("Comedy", 116, "Pizzicato strings, playful woodwinds, light tabla groove"),
    THRILLER("Thriller", 108, "Ticking synth arpeggios, tense string tremolos, deep hits"),
    PATRIOTIC("Patriotic", 98, "Grand orchestral brass, shehnai & chorus swells, snare march");

    companion object {
        fun fromStored(value: String?): CinematicMusicCategory {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: EMOTIONAL
        }
    }
}

/**
 * Required sound design & ambience categories.
 */
enum class SoundEffectCategory(val displayName: String, val defaultAmbience: Boolean) {
    FOOTSTEPS("Footsteps", false),
    PUNCHES("Punches", false),
    FIGHTING("Fighting", false),
    EXPLOSIONS("Explosions", false),
    VEHICLES("Vehicles", false),
    RAIN("Rain", true),
    THUNDER("Thunder", false),
    WIND("Wind", true),
    NATURE("Nature", true),
    ENVIRONMENT("Environment", true);

    companion object {
        fun fromStored(value: String?): SoundEffectCategory {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: ENVIRONMENT
        }
    }
}

/**
 * Five mandatory tracks in the Phase 24 Multi-Track Audio Timeline.
 */
enum class AudioTrackType(val displayName: String, val trackOrder: Int) {
    DIALOGUE("Dialogue Track", 0),
    BACKGROUND_MUSIC("Background Music Track", 1),
    SOUND_EFFECTS("Sound Effects Track", 2),
    AMBIENT_SOUND("Ambient Sound Track", 3),
    LIP_SYNC_TIMING("Lip-Sync Timing Track", 4);

    companion object {
        fun fromStored(value: String?): AudioTrackType {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: DIALOGUE
        }
    }
}

/**
 * Honest Lip-Sync lifecycle states.
 * INVARIANT: UI preview alignment MUST remain [PREVIEW_TIMING_ONLY] and NEVER report [COMPLETED_VERIFIED].
 */
enum class LipSyncStatus(val displayLabel: String) {
    PREVIEW_TIMING_ONLY("PREVIEW TIMING ONLY (Not Lip-Synced)"),
    AWAITING_PROVIDER_CONFIG("API NOT CONFIGURED"),
    AWAITING_USER_APPROVAL("AWAITING PAID APPROVAL"),
    QUEUED("QUEUED ON WORKER"),
    PROCESSING("PROCESSING LIP-SYNC"),
    COMPLETED_VERIFIED("COMPLETED (VERIFIED OUTPUT)"),
    FAILED("FAILED");

    companion object {
        fun fromStored(value: String?): LipSyncStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PREVIEW_TIMING_ONLY
        }
    }
}

/**
 * Honest Audio Provider availability states.
 */
enum class AudioProviderStatus(val displayLabel: String) {
    READY("READY"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    AUTHENTICATION_REQUIRED("AUTHENTICATION REQUIRED"),
    QUOTA_EXCEEDED("QUOTA EXCEEDED"),
    TEMPORARILY_UNAVAILABLE("TEMPORARILY UNAVAILABLE"),
    UNAVAILABLE("UNAVAILABLE"),
    FAILED("FAILED"),
    NOT_SUPPORTED("NOT SUPPORTED");

    companion object {
        fun fromStored(value: String?): AudioProviderStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: API_NOT_CONFIGURED
        }
    }
}

enum class AudioProviderCapability(val label: String) {
    VOICE_TTS("Voice Synthesis (TTS)"),
    VOICE_CLONING("Authorized Voice Cloning"),
    MUSIC_GENERATION("AI Music Generation"),
    LIP_SYNC("AI Lip-Sync Worker"),
    AUDIO_PLANNING("Scene Audio Planning")
}

enum class Phase24AudioJobType(val label: String) {
    VOICE_SYNTHESIS("Voice Synthesis"),
    MUSIC_GENERATION("Music Generation"),
    LIP_SYNC_PROCESSING("Lip-Sync Processing")
}

enum class Phase24JobStatus(val label: String) {
    AWAITING_APPROVAL("Awaiting Approval"),
    QUEUED("Queued"),
    PROCESSING("Processing"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    BLOCKED_UNCONFIGURED("API Not Configured")
}

data class AudioProviderStatusReport(
    val providerId: String,
    val displayName: String,
    val capabilities: Set<AudioProviderCapability>,
    val status: AudioProviderStatus,
    val requiresTrustedBackendProxy: Boolean,
    val supportsVoiceCloning: Boolean,
    val officialDocumentationNote: String,
    val statusDetail: String,
    val checkedAtMs: Long = System.currentTimeMillis()
)

data class AudioCostEstimate(
    val providerId: String,
    val jobType: Phase24AudioJobType,
    val isVerifiedPricingAvailable: Boolean,
    val estimatedCostUsd: Double?,
    val pricingDisclosure: String
)

data class PendingAudioPaidJobRequest(
    val jobType: Phase24AudioJobType,
    val providerId: String,
    val targetEntityId: String,
    val sceneNumber: Int,
    val summaryTitle: String,
    val payloadDescription: String,
    val costEstimate: AudioCostEstimate
)

data class VerifiedAudioFileInfo(
    val filePath: String,
    val formatLabel: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val isValidAudioContainer: Boolean,
    val detail: String
)

data class SceneAudioProductionPlanItem(
    val projectId: String,
    val sceneNumber: Int,
    val sceneTitle: String,
    val screenplayLocation: String,
    val characterCount: Int,
    val approvedVoiceProfilesCount: Int,
    val dialogueLinesCount: Int,
    val dialogueWithRealAudioCount: Int,
    val musicPlanCategory: String?,
    val musicAudioReady: Boolean,
    val soundCuesCount: Int,
    val verifiedSoundAssetsCount: Int,
    val linkedVideoAssetId: String?,
    val linkedVideoTitle: String?,
    val lipSyncStatus: LipSyncStatus,
    val timelineClipCount: Int,
    val editorLinked: Boolean,
    val renderReady: Boolean,
    val readinessSummary: String
)

/**
 * Container-level binary audio verification so empty/fake/HTML payloads are never treated as real audio.
 */
object AudioContainerValidator {

    private val SUPPORTED_EXTS = setOf("wav", "mp3", "m4a", "aac", "ogg", "flac")

    fun inspectFile(file: File?): VerifiedAudioFileInfo {
        if (file == null || !file.exists() || !file.isFile) {
            return VerifiedAudioFileInfo(
                filePath = file?.absolutePath.orEmpty(),
                formatLabel = "MISSING",
                fileSizeBytes = 0L,
                durationMs = 0L,
                isValidAudioContainer = false,
                detail = "Audio file does not exist on disk."
            )
        }
        val length = file.length()
        if (length < 16L) {
            return VerifiedAudioFileInfo(
                filePath = file.absolutePath,
                formatLabel = file.extension.uppercase().ifBlank { "UNKNOWN" },
                fileSizeBytes = length,
                durationMs = 0L,
                isValidAudioContainer = false,
                detail = "Audio file is too small ($length bytes) to contain valid audio data."
            )
        }
        val header = runCatching {
            file.inputStream().use { input ->
                val buf = ByteArray(minOf(64, length.toInt()))
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
        }.getOrElse { ByteArray(0) }

        val detected = detectContainerFormat(header)
        if (detected == null) {
            return VerifiedAudioFileInfo(
                filePath = file.absolutePath,
                formatLabel = file.extension.uppercase().ifBlank { "UNKNOWN" },
                fileSizeBytes = length,
                durationMs = 0L,
                isValidAudioContainer = false,
                detail = "Unrecognized or invalid audio header. Fake or text payloads are rejected."
            )
        }

        val durationMs = if (detected == "WAV") {
            estimateWavDurationMs(header, length)
        } else {
            // Conservative non-zero duration estimate for verified compressed streams when MediaMetadataRetriever is unavailable on JVM
            ((length * 8L) / 128L).coerceAtLeast(250L)
        }

        return VerifiedAudioFileInfo(
            filePath = file.absolutePath,
            formatLabel = detected,
            fileSizeBytes = length,
            durationMs = durationMs,
            isValidAudioContainer = true,
            detail = "Verified $detected audio ($length bytes)."
        )
    }

    fun detectContainerFormat(bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        val ascii0to4 = bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII)
        val ascii8to12 = bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII)
        val ascii4to8 = bytes.copyOfRange(4, 8).toString(Charsets.US_ASCII)
        return when {
            ascii0to4 == "RIFF" && ascii8to12 == "WAVE" -> "WAV"
            ascii0to4.startsWith("ID3") -> "MP3"
            (bytes[0].toInt() and 0xFF) == 0xFF && ((bytes[1].toInt() and 0xE0) == 0xE0) -> "MP3"
            ascii4to8 == "ftyp" -> "M4A"
            ascii0to4 == "OggS" -> "OGG"
            ascii0to4 == "fLaC" -> "FLAC"
            else -> null
        }
    }

    fun isSupportedExtension(ext: String): Boolean = ext.lowercase() in SUPPORTED_EXTS

    private fun estimateWavDurationMs(header: ByteArray, fileLength: Long): Long {
        if (header.size < 44) return 0L
        val byteRate = (header[28].toInt() and 0xFF) or
            ((header[29].toInt() and 0xFF) shl 8) or
            ((header[30].toInt() and 0xFF) shl 16) or
            ((header[31].toInt() and 0xFF) shl 24)
        if (byteRate <= 0) return 0L
        val dataBytes = (fileLength - 44L).coerceAtLeast(0L)
        return (dataBytes * 1000L) / byteRate
    }
}
