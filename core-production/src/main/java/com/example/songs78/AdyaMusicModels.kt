package com.example.songs78

import java.util.UUID

/**
 * Supported music genres for ADYA Supreme AI Songs Studio & Music Intelligence Engine.
 * Each genre defines authentic musical defaults (BPM, root MIDI key, scale intervals,
 * and default instrumental ensemble) used by both Firebase AI Logic prompts and the
 * real on-device DSP synthesis engine.
 */
enum class MusicGenre(
    val displayName: String,
    val defaultBpm: Int,
    val defaultRootMidi: Int,
    val scaleIntervals: List<Int>,
    val usesIndianPercussion: Boolean,
    val defaultInstruments: List<InstrumentType>
) {
    BOLLYWOOD(
        "Bollywood", 104, 62, listOf(0, 2, 4, 5, 7, 9, 11), true,
        listOf(InstrumentType.PIANO, InstrumentType.FLUTE, InstrumentType.TABLA, InstrumentType.ORCHESTRA, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    ROMANTIC(
        "Romantic", 78, 60, listOf(0, 2, 4, 5, 7, 9, 11), false,
        listOf(InstrumentType.PIANO, InstrumentType.GUITAR, InstrumentType.FLUTE, InstrumentType.ORCHESTRA, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    SAD(
        "Sad", 68, 57, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.PIANO, InstrumentType.GUITAR, InstrumentType.ORCHESTRA, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    DEVOTIONAL(
        "Devotional", 84, 60, listOf(0, 2, 4, 7, 9), true,
        listOf(InstrumentType.FLUTE, InstrumentType.TABLA, InstrumentType.DHOLAK, InstrumentType.SYNTH, InstrumentType.VOCAL_GUIDE)
    ),
    BHAJAN(
        "Bhajan", 88, 62, listOf(0, 2, 4, 7, 9), true,
        listOf(InstrumentType.FLUTE, InstrumentType.TABLA, InstrumentType.DHOLAK, InstrumentType.PIANO, InstrumentType.VOCAL_GUIDE)
    ),
    ODIA(
        "Odia Music", 98, 62, listOf(0, 2, 4, 5, 7, 9, 11), true,
        listOf(InstrumentType.FLUTE, InstrumentType.DHOLAK, InstrumentType.TABLA, InstrumentType.GUITAR, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    HINDI(
        "Hindi Music", 96, 60, listOf(0, 2, 4, 5, 7, 9, 11), true,
        listOf(InstrumentType.PIANO, InstrumentType.GUITAR, InstrumentType.TABLA, InstrumentType.ORCHESTRA, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    K_POP(
        "K-Pop", 122, 61, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.SYNTH, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.PIANO, InstrumentType.VOCAL_GUIDE)
    ),
    KOREAN_POP(
        "Korean Pop", 118, 64, listOf(0, 2, 4, 5, 7, 9, 11), false,
        listOf(InstrumentType.SYNTH, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.GUITAR, InstrumentType.VOCAL_GUIDE)
    ),
    ENGLISH_POP(
        "English Pop", 116, 60, listOf(0, 2, 4, 5, 7, 9, 11), false,
        listOf(InstrumentType.PIANO, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.SYNTH, InstrumentType.VOCAL_GUIDE)
    ),
    CLASSICAL(
        "Classical", 72, 62, listOf(0, 1, 4, 5, 7, 8, 11), true,
        listOf(InstrumentType.FLUTE, InstrumentType.TABLA, InstrumentType.ORCHESTRA, InstrumentType.PIANO)
    ),
    FOLK(
        "Folk", 108, 65, listOf(0, 2, 4, 7, 9), true,
        listOf(InstrumentType.GUITAR, InstrumentType.FLUTE, InstrumentType.DHOLAK, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    RAP(
        "Rap", 92, 55, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.SYNTH, InstrumentType.PIANO)
    ),
    HIP_HOP(
        "Hip-Hop", 90, 53, listOf(0, 3, 5, 7, 10), false,
        listOf(InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.SYNTH, InstrumentType.PIANO)
    ),
    ROCK(
        "Rock", 128, 52, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.GUITAR, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.SYNTH, InstrumentType.VOCAL_GUIDE)
    ),
    ELECTRONIC(
        "Electronic", 126, 57, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.SYNTH, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.PIANO)
    ),
    PATRIOTIC(
        "Patriotic", 94, 60, listOf(0, 2, 4, 5, 7, 9, 11), true,
        listOf(InstrumentType.ORCHESTRA, InstrumentType.FLUTE, InstrumentType.TABLA, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.VOCAL_GUIDE)
    ),
    CINEMATIC_ORCHESTRAL(
        "Cinematic Orchestral", 82, 50, listOf(0, 2, 3, 5, 7, 8, 10), false,
        listOf(InstrumentType.ORCHESTRA, InstrumentType.PIANO, InstrumentType.DRUMS, InstrumentType.BASS, InstrumentType.FLUTE)
    ),
    CHILDRENS(
        "Children's Music", 112, 60, listOf(0, 2, 4, 5, 7, 9, 11), false,
        listOf(InstrumentType.PIANO, InstrumentType.FLUTE, InstrumentType.GUITAR, InstrumentType.DRUMS, InstrumentType.VOCAL_GUIDE)
    )
}

enum class SongLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val isRtl: Boolean = false
) {
    HINDI("hi", "Hindi", "हिन्दी"),
    ENGLISH("en", "English", "English"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    KOREAN("ko", "Korean", "한국어"),
    JAPANESE("ja", "Japanese", "日本語"),
    CHINESE("zh", "Chinese", "中文"),
    SPANISH("es", "Spanish", "Español"),
    FRENCH("fr", "French", "Français"),
    ARABIC("ar", "Arabic", "العربية", isRtl = true)
}

enum class SongMood(val displayName: String) {
    UPLIFTING("Uplifting"),
    ROMANTIC("Romantic"),
    MELANCHOLIC("Melancholic"),
    DEVOTIONAL("Devotional"),
    ENERGETIC("Energetic"),
    EPIC("Epic Cinematic"),
    PEACEFUL("Peaceful"),
    NOSTALGIC("Nostalgic")
}

enum class VocalStyle(
    val displayName: String,
    val basePitchOffset: Int,
    val formantCenterHz: Double,
    val isConsentRequiredForCloning: Boolean = true
) {
    FEMALE_SYNTH_GUIDE("Female Lead (Synth Guide)", 0, 1280.0),
    MALE_SYNTH_GUIDE("Male Lead (Synth Guide)", -12, 680.0),
    DUET_GUIDE("Duet Harmony (Synth Guide)", 0, 980.0),
    CHOIR_PAD("Choir Harmony Pad", 0, 820.0),
    DEVOTIONAL_CHANT("Devotional Tone", -5, 760.0),
    INSTRUMENTAL_ONLY("Instrumental Only", 0, 0.0)
}

enum class InstrumentType(val displayName: String, val midiProgram: Int, val midiChannel: Int) {
    PIANO("Piano", 0, 0),
    GUITAR("Guitar", 24, 1),
    FLUTE("Flute", 73, 2),
    TABLA("Tabla", 116, 3),
    DHOLAK("Dholak", 117, 4),
    DRUMS("Drums & Percussion", 0, 9),
    ORCHESTRA("Orchestra Strings", 48, 5),
    BASS("Bass", 33, 6),
    SYNTH("Synthesizer", 89, 7),
    VOCAL_GUIDE("Vocal Guide Melody", 52, 8)
}

enum class SongPipelineMode(val displayName: String) {
    TEXT_TO_MUSIC("Text-to-Music"),
    LYRICS_TO_SONG("Lyrics-to-Song"),
    TEXT_TO_SINGING("Text-to-Singing (Guide + Lyrics)"),
    MELODY_GENERATION("Melody Generation"),
    INSTRUMENT_GENERATION("Instrument Generation"),
    FULL_SONG_COMPOSITION("Full Song Composition"),
    AUDIO_EXTENSION("Audio Extension"),
    SECTION_REPLACEMENT("Section Replacement")
}

enum class MusicAgentRole(val title: String, val responsibility: String) {
    DIRECTOR("AI Music Director", "Sets creative vision, structure, pacing, and emotional arc."),
    LYRICIST("AI Lyricist", "Writes original multilingual verses, chorus, bridge, and outro."),
    COMPOSER("AI Composer", "Designs chord progressions, key signatures, and harmonic motifs."),
    MELODY_GENERATOR("AI Melody Generator", "Builds singable lead motifs aligned to syllable count."),
    VOCAL_SYNTHESIZER("AI Vocal Synthesizer", "Plans vocal timing, pitch guide, and formant parameters (consent-gated)."),
    SINGER("AI Singer", "Manages pronunciation, phrasing, breath marks, and honest voice-model routing."),
    INSTRUMENTALIST("AI Instrumentalist", "Arranges piano, guitar, flute, tabla, dholak, orchestra, bass & synth."),
    SOUND_ENGINEER("AI Sound Engineer", "Configures high-pass filtering, noise gate, and clean gain staging."),
    MIXING_ENGINEER("AI Mixing Engineer", "Balances stem levels, stereo panning, reverb, and vocal pocket."),
    MASTERING_ENGINEER("AI Mastering Engineer", "Targets -1.0 dBFS ceiling, LUFS/RMS balance, and zero clipping."),
    VIDEO_DIRECTOR("AI Music Video Director", "Builds lip-sync cue sheet, shots & ADYA Cinema Engine handoff."),
    DISTRIBUTION_MANAGER("AI Distribution Manager", "Prepares PaAbXstreem metadata, artwork prompt, and release manifest.")
}

data class SongSection(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val lyrics: String,
    val startMs: Long,
    val endMs: Long,
    val chords: List<String> = emptyList()
)

data class MidiNoteEvent(
    val instrument: InstrumentType,
    val midiNote: Int,
    val startBeat: Double,
    val durationBeats: Double,
    val velocity: Int = 96
)

data class TrackMixSettings(
    val instrument: InstrumentType,
    val gain: Float = 0.8f,
    val pan: Float = 0.0f, // -1f left .. +1f right
    val muted: Boolean = false,
    val solo: Boolean = false
)

data class AgentStepReport(
    val role: MusicAgentRole,
    val status: String,
    val outputSummary: String
)

data class SongComposition(
    val id: String = "song_" + UUID.randomUUID().toString().take(8),
    val title: String,
    val albumTitle: String = "Singles",
    val artistCredit: String = "ADYA Supreme AI Studio",
    val genre: MusicGenre,
    val mood: SongMood,
    val language: SongLanguage,
    val vocalStyle: VocalStyle,
    val pipelineMode: SongPipelineMode = SongPipelineMode.FULL_SONG_COMPOSITION,
    val bpm: Int,
    val keyRootMidi: Int,
    val keyName: String,
    val totalBars: Int,
    val durationMs: Long,
    val sections: List<SongSection>,
    val noteEvents: List<MidiNoteEvent>,
    val mixSettings: List<TrackMixSettings>,
    val agentsReports: List<AgentStepReport> = emptyList(),
    val audioSourceLabel: String = "ON_DEVICE_DSP_PCM_SYNTH",
    val vocalSynthesisHonestStatus: String = "SYNTH_GUIDE_MELODY_ONLY_NOT_NEURAL_HUMAN_SINGING",
    val lyricsSource: String = "PROCEDURAL_OR_USER_ENTERED",
    val userConsentForVoice: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val wavFilePath: String? = null,
    val midiFilePath: String? = null,
    val srtFilePath: String? = null,
    val coverArtPrompt: String = ""
)

data class WavAudioVerification(
    val filePath: String,
    val headerValid: Boolean,
    val codec: String,
    val sampleRateHz: Int,
    val channels: Int,
    val bitDepth: Int,
    val frameCount: Long,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val peakAmplitude: Float,
    val peakDbfs: Double,
    val rmsAmplitude: Double,
    val rmsDbfs: Double,
    val dcOffset: Double,
    val clippedSamples: Long,
    val isNonSilent: Boolean,
    val sha256: String,
    val verifiedAtMs: Long = System.currentTimeMillis()
)

data class VocalSeparationResult(
    val centerVocalEstimate: StereoPcmBuffer,
    val sideInstrumentalEstimate: StereoPcmBuffer,
    val method: String = "MID_SIDE_CENTER_PHASE_ESTIMATION"
)

data class OpenSourceMusicModelSpec(
    val id: String,
    val name: String,
    val task: String,
    val license: String,
    val commerciallyUsable: Boolean,
    val minVramGb: Int,
    val costTier: String,
    val runtimeStatus: String,
    val notes: String
)

object OpenSourceMusicModelRegistry {
    val models: List<OpenSourceMusicModelSpec> = listOf(
        OpenSourceMusicModelSpec(
            id = "adya_dsp_pcm_v1",
            name = "ADYA Kotlin DSP Multitrack Engine v1",
            task = "Instrument Synthesis, Mixing, Mastering, Noise Gate, Mid/Side Stem Split, WAV/MIDI Export",
            license = "First-Party Project Code (Apache-2.0 compatible)",
            commerciallyUsable = true,
            minVramGb = 0,
            costTier = "₹0.00 (On-Device CPU)",
            runtimeStatus = "READY_ON_DEVICE",
            notes = "Real PCM 44.1kHz 16-bit stereo audio synthesis verified on JVM & Android without paid APIs."
        ),
        OpenSourceMusicModelSpec(
            id = "firebase_ai_logic_gemini",
            name = "Firebase AI Logic (gemini-4-hydrogen / gemini-3.5-flash-lite)",
            task = "Multilingual Lyrics, Chord Progressions, Melody Events, Agent Council, Video Storyboard",
            license = "Authorized Google Firebase AI Logic (App Check protected)",
            commerciallyUsable = true,
            minVramGb = 0,
            costTier = "₹0.00 (Free Quota — no API key in APK)",
            runtimeStatus = "WIRED_AWAITING_EMULATOR_OR_DEVICE",
            notes = "Structured JSON Schema pipeline wired; requires live Android Emulator/device with App Check."
        ),
        OpenSourceMusicModelSpec(
            id = "ace_step_v1",
            name = "ACE-Step (Music + Singing Foundation Model)",
            task = "Full Song Text-to-Music + Multilingual Singing Audio",
            license = "Apache-2.0",
            commerciallyUsable = true,
            minVramGb = 8,
            costTier = "₹0.00 (Self-hosted on free Colab/Kaggle T4 GPU)",
            runtimeStatus = "AWAITING_FREE_EXTERNAL_GPU_RUNTIME",
            notes = "Legally open-source Apache-2.0 model; cannot run inside Android APK CPU directly without remote GPU."
        ),
        OpenSourceMusicModelSpec(
            id = "yue_open_song",
            name = "YuE (Lyrics-to-Song Open Foundation Model)",
            task = "Lyrics-to-Full-Song Vocal + Accompaniment",
            license = "Apache-2.0",
            commerciallyUsable = true,
            minVramGb = 16,
            costTier = "₹0.00 (Requires authorized free GPU grant)",
            runtimeStatus = "AWAITING_FREE_EXTERNAL_GPU_RUNTIME",
            notes = "Strong multilingual singing; requires external GPU endpoint when Owner connects one."
        ),
        OpenSourceMusicModelSpec(
            id = "diffrhythm_open",
            name = "DiffRhythm (Latent Diffusion Full-Song Model)",
            task = "Fast Lyrics-to-Music Generation",
            license = "Apache-2.0",
            commerciallyUsable = true,
            minVramGb = 8,
            costTier = "₹0.00 (Free Colab/HF ZeroGPU if authorized)",
            runtimeStatus = "AWAITING_FREE_EXTERNAL_GPU_RUNTIME",
            notes = "Open weights; zero proprietary Suno code/weights copied."
        ),
        OpenSourceMusicModelSpec(
            id = "demucs_htdemucs",
            name = "Demucs (htdemucs)",
            task = "Neural 4-Stem Vocal/Drums/Bass/Other Separation",
            license = "MIT",
            commerciallyUsable = true,
            minVramGb = 4,
            costTier = "₹0.00 (Local Python/GPU)",
            runtimeStatus = "FALLBACK_TO_DSP_MID_SIDE_ON_DEVICE",
            notes = "On-device app currently uses zero-dep DSP Mid/Side separation until remote Demucs endpoint is linked."
        ),
        OpenSourceMusicModelSpec(
            id = "diffsinger_svs",
            name = "DiffSinger",
            task = "Consent-Gated Singing Voice Synthesis (MIDI + Lyrics -> Singing)",
            license = "MIT",
            commerciallyUsable = true,
            minVramGb = 4,
            costTier = "₹0.00 (Self-hosted GPU)",
            runtimeStatus = "AWAITING_CONSENT_VOICE_PACK_AND_GPU",
            notes = "Pairs directly with our exported SMF .mid + SRT lyric timing."
        ),
        OpenSourceMusicModelSpec(
            id = "musicgen_meta",
            name = "AudioCraft / MusicGen",
            task = "Text-to-Instrumental Audio",
            license = "Code: MIT | Weights: CC-BY-NC-4.0 (Non-Commercial!)",
            commerciallyUsable = false,
            minVramGb = 8,
            costTier = "₹0.00 (Research Only — NOT for commercial monetization)",
            runtimeStatus = "FLAGGED_NON_COMMERCIAL_BY_LICENSE_AUDIT",
            notes = "Blocked from commercial PaAbXstreem release packages unless commercial license obtained."
        )
    )
}

enum class MusicJobStatus {
    QUEUED, RUNNING, CHECKPOINTED, COMPLETED, FAILED, CANCELLED
}

data class MusicGenerationJob(
    val id: String = "job_" + UUID.randomUUID().toString().take(8),
    val title: String,
    val prompt: String,
    val genre: MusicGenre,
    val language: SongLanguage,
    val pipelineMode: SongPipelineMode,
    val status: MusicJobStatus = MusicJobStatus.QUEUED,
    val progressPercent: Int = 0,
    val currentStage: String = "Queued",
    val checkpointStep: Int = 0,
    val songId: String? = null,
    val errorMessage: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class MusicVideoShot(
    val shotNumber: Int,
    val startMs: Long,
    val endMs: Long,
    val sceneDescription: String,
    val characterAction: String,
    val lipSyncLyricLine: String,
    val cameraMovement: String
)

data class MusicVideoCueSheet(
    val songId: String,
    val songTitle: String,
    val language: SongLanguage,
    val cinemaEngineHandoffReady: Boolean = true,
    val mp4RenderStatus: String = "AWAITING_FREE_VIDEO_GPU_OR_CINEMA_ENGINE_RENDER",
    val shots: List<MusicVideoShot>
)

data class PaAbXstreemReleasePackage(
    val songId: String,
    val title: String,
    val albumTitle: String,
    val artistCredit: String,
    val genre: String,
    val language: String,
    val bpm: Int,
    val keyName: String,
    val durationMs: Long,
    val isrcStatus: String = "UNSIGNED_PENDING_REGISTRATION",
    val distributionStatus: String = "PACKAGE_PREPARED_AWAITING_PAABXSTREEM_AUTH",
    val verifiedStreams: Long = 0L,
    val verifiedRoyaltiesInr: Double = 0.0,
    val coverArtPrompt: String,
    val commercialLicenseClear: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)
