package com.example.data.models

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class CinemaType(val label: String, val iconName: String) {
    FEATURE_FILM("Feature Film", "movie"),
    TV_SERIAL("TV Serial (1-1000 Eps)", "tv"),
    WEB_SERIES("Web Series (1-25 Eps)", "stream"),
    ANIMATION_3D_FILM("3D Animation Film", "animation"),
    ANIMATION_3D_SERIAL("3D Animation Serial", "video_library"),
    CONVERT_REAL_TO_3D("Real -> 3D Converter", "transform"),
    CONVERT_3D_TO_REAL("3D -> Real Converter", "auto_fix_high"),
    REMASTER_4K("Classic & B/W 4K Remaster", "hd")
}

enum class AspectRatioMode(val label: String, val ratio: Float) {
    CINEMATIC_16_9("16:9 Cinema", 16f / 9f),
    SHORTS_9_16("9:16 Reels/Shorts", 9f / 16f),
    SQUARE_1_1("1:1 Feed", 1f),
    ANAMORPHIC_21_9("21:9 Widescreen", 21f / 9f)
}

enum class TrackType(val label: String, val defaultColor: Color) {
    VIDEO("Video Track", TrackVideoColor),
    OVERLAY("Layer / VFX", TrackOverlayColor),
    AUDIO("Music & BGM", TrackAudioColor),
    VOICE("Voiceover / Clones", TrackVoiceColor),
    SUBTITLE("Multilingual Subtitle", TrackSubtitleColor)
}

data class TimelineClip(
    val id: String,
    val trackType: TrackType,
    val title: String,
    val startMs: Long,
    val durationMs: Long,
    val color: Color = trackType.defaultColor,
    val volume: Float = 1.0f,
    val speed: Float = 1.0f,
    val isChromaKeyEnabled: Boolean = false,
    val filterName: String = "Normal",
    val panZoomEffect: String = "Ken Burns Static",
    val textOrDialogue: String = "",
    val transitionOutId: String = "cross_dissolve",
    val transitionOutDurationMs: Long = 800L,
    val transitionOutEasing: String = "EASE_IN_OUT",
    val lutId: String = "",
    val lutIntensity: Float = 1.0f,
    val colorContrast: Float = 0f,
    val colorSaturation: Float = 0f,
    val colorWarmth: Float = 0f
)

enum class FilterPreset(val displayName: String, val description: String) {
    NORMAL("Natural HDR", "Standard 4K Studio Color"),
    BOLLYWOOD_WARM("Bollywood Golden", "Warm skin tones, saturated vibrant hues"),
    HOLLYWOOD_TEAL("Hollywood Teal & Orange", "Blockbuster cinematic contrast"),
    NOIR_VINTAGE("Noir Film Classic", "Moody monochrome with vintage film grain"),
    CYBER_NEON("Cyberpunk Neon", "High-glow futuristic contrast"),
    PIXAR_3D("Pixar 3D Vibrance", "Soft volumetric lighting & render depth")
}

enum class CharacterRole(val roleName: String, val category: String) {
    HERO("Hero (Lead Actor)", "Lead"),
    HEROINE("Heroine (Lead Actress)", "Lead"),
    VILLAIN("Villain (Main Antagonist)", "Antagonist"),
    HERO_FATHER("Hero's Father", "Family"),
    HERO_MOTHER("Hero's Mother", "Family"),
    HEROINE_FATHER("Heroine's Father", "Family"),
    HEROINE_MOTHER("Heroine's Mother", "Family"),
    HERO_BROTHER("Hero's Brother", "Family"),
    HERO_SISTER("Hero's Sister", "Family"),
    HEROINE_BROTHER("Heroine's Brother", "Family"),
    HEROINE_SISTER("Heroine's Sister", "Family"),
    HERO_UNCLE("Hero's Uncle (Chacha)", "Family"),
    HEROINE_UNCLE("Heroine's Uncle (Chacha)", "Family"),
    BEST_FRIEND("Best Friend / Companion", "Allies"),
    VILLAIN_BROTHER("Villain's Brother", "Antagonist"),
    VILLAIN_SISTER("Villain's Sister", "Antagonist"),
    VILLAIN_FRIEND("Villain's Ally", "Antagonist"),
    VILLAIN_UNCLE("Villain's Uncle", "Antagonist"),
    HERO_CHILD("Hero's Son / Daughter", "Family"),
    VILLAIN_CHILD("Villain's Son / Daughter", "Family")
}

data class CharacterProfile(
    val id: String,
    val role: CharacterRole,
    val customName: String,
    val isReplaced: Boolean = false,
    val wardrobe: String = "Cinematic Suit",
    val voiceType: String = "Bikash Kumar Naik Voice Clone (AI)",
    val language: String = "Hindi + Multi-Lang",
    val matchConfidence: Int = 98,
    val expressionSync: Boolean = true,
    val fullBodyScanCompleted: Boolean = true
)

enum class CensorRating(val code: String, val ageTag: String, val description: String) {
    U("U", "Unrestricted", "Universal Exhibition - Suitable for All Ages"),
    UA_13("U/A 13+", "Parental Guidance", "Parental Guidance for children below 13"),
    UA_16("U/A 16+", "Age 16+", "Recommended for viewers 16 years and above"),
    A("A", "Adults Only", "Restricted to Adults (18+)")
}

data class CensorCertificate(
    val certificateId: String,
    val filmTitle: String,
    val rating: CensorRating,
    val director: String = "Bikash Kumar Naik",
    val producer: String = "Universal Studio Entertainment",
    val durationText: String = "02 Hrs 42 Mins 18 Secs",
    val issueDate: String = "26-10-2026",
    val censorBoardLocation: String = "Mumbai / New Delhi (CBFC Official)"
)

data class CinemaEpisode(
    val episodeNumber: Int,
    val title: String,
    val durationMinutes: Int = 30,
    val cliffhanger: String,
    val status: String = "Ready to Render"
)

data class SelfHealingStatus(
    val isAllSystemsNominal: Boolean = true,
    val antivirusIntegrity: String = "100% Protected (Real-Time Shield)",
    val autoRepairStatus: String = "Self-Healing Active & Monitoring",
    val sensorMotionStatus: String = "Direct Sensor Motion Connected",
    val autoIntegrationStatus: String = "Autonomous Integration 2.0 Live",
    val autoFixCount: Int = 14
)

enum class ProcessCategory(val label: String, val iconName: String) {
    ALL("All Systems", "hub"),
    BACKGROUND_RENDERING("Background Rendering", "movie_filter"),
    SCENE_SYNTHESIS("Scene Synthesis", "auto_awesome"),
    ASSET_INGESTION("AI Asset Ingestion", "cloud_download"),
    SENSOR_SYNC("Sensor Calibration", "sensors"),
    HEALING("Auto-Optimization", "security")
}

enum class ProcessStatus(val label: String) {
    RUNNING("Processing"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    QUEUED("Queued")
}

data class AutomatedProcess(
    val id: String,
    val name: String,
    val category: ProcessCategory,
    val description: String,
    val progress: Float,
    val status: ProcessStatus = ProcessStatus.RUNNING,
    val speedMetric: String,
    val etaSeconds: Int,
    val targetAsset: String,
    val allocatedThreads: Int = 8
)

data class CommandTelemetry(
    val gpuLoadPercent: Int = 86,
    val npuNeuralTflops: Float = 34.8f,
    val activeWorkers: Int = 18,
    val renderThroughputFps: Int = 144,
    val ramAllocatedMb: Int = 2140,
    val totalTasksCompleted: Int = 128,
    val isTurboMode: Boolean = false
)

enum class FilmStylePreset(
    val title: String,
    val category: String,
    val colorGrading: String,
    val cameraPacing: String,
    val bgmStyle: String,
    val aspectRatio: String
) {
    HOLLYWOOD_NOLAN_IMAX(
        "Hollywood Nolan IMAX 70mm",
        "Hollywood",
        "Teal & Orange 4K Anamorphic",
        "Steadicam Tracking & Sensor Tilt",
        "Hans Zimmer Deep Brass & 808 Sub-Bass",
        "2.39:1 Anamorphic"
    ),
    BOLLYWOOD_SLB_GRANDEUR(
        "Bollywood SLB Royal Opus",
        "Bollywood",
        "Warm Golden Chandelier Glow",
        "Sweeping Crane & Velvet Dolly",
        "Orchestral Sitar, Bansuri & Dholak",
        "16:9 Cinema"
    ),
    SOUTH_INDIAN_MASS(
        "South Indian Mass Action (KGF/RRR)",
        "South Indian",
        "Ember Dust High-Contrast",
        "Ultra 1000fps Slow-Mo & Whip Pans",
        "Anirudh War Drums & Hyper Heavy Bass",
        "21:9 Ultra-Wide"
    ),
    MARVEL_CGI_EPIC(
        "Marvel VFX Blockbuster",
        "Hollywood",
        "Vivid Cosmic HDR & Quantum Flares",
        "360-Degree Drone Roll & Orbit",
        "Epic Symphonic Brass & Choral Surge",
        "16:9 IMAX"
    ),
    CLASSIC_YASH_ROMANCE(
        "Classic Yash Chopra Romance",
        "Bollywood",
        "Pastel Swiss Snow & Soft Bloom",
        "Gentle Floating Steadicam",
        "Acoustic Violins & Lata-style Harmonies",
        "16:9 Cinema"
    )
}

data class StoryboardShot(
    val id: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val title: String,
    val shotType: String,
    val cameraMotion: String,
    val characterLocked: String,
    val wardrobe: String,
    val background: String,
    val dialogueScript: String,
    val consistencyVerification: String = "100% Biometric Locked",
    val vfxNotes: String = "Ray-traced lighting + 6-DoF Sensor stabilization"
)

data class CharacterConsistencyLock(
    val id: String,
    val characterName: String,
    val role: CharacterRole,
    val photoSource: String,
    val isLockedAcrossFullMovie: Boolean = true,
    val consistencyScore: Int = 100,
    val facialTopologyPoints: Int = 512,
    val anatomicalSkeletonPoints: Int = 33,
    val currentWardrobe: String = "Royal Silk Sherwani",
    val currentExpression: String = "Heroic Cinematic Intensity",
    val lockTimestamp: String = "Direct Ingestion Locked"
)

data class BackgroundEnvironment(
    val id: String,
    val name: String,
    val category: String,
    val lightingEnvironment: String,
    val description: String,
    val iconTag: String = "landscape"
)

data class WardrobeItem(
    val id: String,
    val name: String,
    val category: String,
    val fabricSimulation: String,
    val description: String,
    val iconTag: String = "checkroom"
)

data class VoiceCloneProfile(
    val id: String,
    val speakerName: String,
    val language: String,
    val emotionalInflection: String,
    val lipSyncFidelity: String = "99.8% Phoneme-Viseme Sync",
    val sampleDialogue: String
)

data class MusicScoreState(
    val currentStyleTitle: String = "Hans Zimmer Orchestral Epic",
    val tempoBpm: Int = 138,
    val dialogueVolume: Float = 1.0f,
    val orchestraVolume: Float = 0.85f,
    val ethnicMelodyVolume: Float = 0.70f,
    val bassPercussionVolume: Float = 0.90f,
    val isPlayingPreview: Boolean = false,
    val activeStemsCount: Int = 4
)

data class DeepFakeStudioState(
    val anatomicalRetargetingActive: Boolean = true,
    val microExpressionSync: Boolean = true,
    val neckHairlineBlending: Boolean = true,
    val skinPoreFidelityPercent: Int = 99,
    val subsurfaceScattering: Boolean = true
)

data class LightingStyle(
    val id: String,
    val name: String,
    val category: String,
    val colorTemperatureKelvin: Int,
    val volumetricDensity: Float = 0.5f,
    val rimLightIntensity: Float = 0.8f,
    val shadowHardness: Float = 0.6f,
    val rayTracedBounces: Int = 16,
    val cinematicDescription: String,
    val accentColorHex: Long = 0xFFFFA000L,
    val keyLightAngleDegrees: Int = 45,
    val fillRatio: String = "4:1",
    val promptTag: String = "cinematic lighting"
)

data class CinematicMotionBlurState(
    val isEnabled: Boolean = true,
    val intensity: Float = 0.65f,
    val shutterAngleDegrees: Int = 180,
    val opticalFlowSubsamples: Int = 16,
    val presetName: String = "180° Cinema Standard",
    val description: String = "Natural temporal optical flow blur adhering to the 180° rotary shutter rule for filmic motion smoothing."
)

enum class AudioChannelType {
    BGM,
    DIALOGUE,
    SFX,
    MASTER
}

data class AudioChannelState(
    val volume: Float = 0.8f,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val pan: Float = 0.0f,
    val peakDb: Float = -6.0f
)

data class AudioMixingEngineState(
    val bgmChannel: AudioChannelState = AudioChannelState(volume = 0.75f, peakDb = -8.2f),
    val dialogueChannel: AudioChannelState = AudioChannelState(volume = 0.95f, peakDb = -3.5f),
    val sfxChannel: AudioChannelState = AudioChannelState(volume = 0.80f, peakDb = -6.0f),
    val masterVolume: Float = 1.0f,
    val isMasterMuted: Boolean = false,
    val isAutoDuckingEnabled: Boolean = true,
    val isDolbyAtmosSurround: Boolean = true,
    val isVocalClarityBoost: Boolean = true,
    val isLimiterActive: Boolean = true,
    val activeSoundscapePreset: String = "Cinematic Blockbuster 7.1",
    val sampleRateKhz: Int = 48
)

data class CinematicProjectMetadata(
    val projectId: String = "proj-mayaavi-2026",
    val projectTitle: String = "MAYAAVI: THE ULTRA CINEMA",
    val directorCredit: String = "Bikash Kumar Naik",
    val productionCompany: String = "Universal Studio & PaAbStream Entertainment",
    val productionDate: String = "2026-10-30",
    val releaseWindow: String = "Worldwide Theatrical & PaAbStream 4K Premiere",
    val genreTags: List<String> = listOf("Sci-Fi Action", "Epic Thriller", "Cyberpunk", "Bollywood Grand Drama"),
    val synopsis: String = "An all-rounder cinematic saga spanning time and destinies, directed with AI sensory precision.",
    val language: String = "Hindi (with Odia, English & South Indian Dubs)",
    val certificationRating: String = "UA 16+",
    val libraryCategory: String = "Master Feature Films",
    val lastModifiedTimestamp: String = "Just Now"
)

val SUGGESTED_GENRE_TAGS = listOf(
    "Sci-Fi Action",
    "Epic Thriller",
    "Cyberpunk",
    "Bollywood Romance",
    "Hollywood VFX Blockbuster",
    "Historical Period Drama",
    "Mythological Fantasy",
    "Film Noir Mystery",
    "High-Speed Action",
    "3D Animation Family"
)

data class CinematicExportTemplate(
    val id: String,
    val name: String,
    val description: String,
    val category: String = "Cinematic Standard",
    val lightingStyleId: String = "scifi_neon",
    val lightingKelvin: Int = 8500,
    val lightingVolumetric: Float = 0.88f,
    val motionBlurEnabled: Boolean = true,
    val motionBlurIntensity: Float = 0.65f,
    val motionBlurShutterAngle: Int = 180,
    val audioBgmVolume: Float = 0.75f,
    val audioDialogueVolume: Float = 0.95f,
    val audioSfxVolume: Float = 0.80f,
    val audioMasterVolume: Float = 1.0f,
    val audioAutoDucking: Boolean = true,
    val audioDolbyAtmos: Boolean = true,
    val audioVocalClarity: Boolean = true,
    val audioSoundscapePreset: String = "Cinematic Blockbuster 7.1",
    val isBuiltIn: Boolean = false,
    val creationTimestamp: String = "Studio Master"
)

val DEFAULT_EXPORT_TEMPLATES = listOf(
    CinematicExportTemplate(
        id = "tpl-hollywood-scifi",
        name = "Hollywood IMAX Sci-Fi Master",
        description = "High-octane neon cyber glow, 180° cinematic shutter blur, balanced Atmos audio with crisp dialogue & punchy VFX.",
        category = "Hollywood Sci-Fi",
        lightingStyleId = "scifi_neon",
        lightingKelvin = 8500,
        lightingVolumetric = 0.88f,
        motionBlurEnabled = true,
        motionBlurIntensity = 0.65f,
        motionBlurShutterAngle = 180,
        audioBgmVolume = 0.75f,
        audioDialogueVolume = 0.95f,
        audioSfxVolume = 0.85f,
        audioMasterVolume = 1.0f,
        audioAutoDucking = true,
        audioDolbyAtmos = true,
        audioVocalClarity = true,
        audioSoundscapePreset = "Cinematic Blockbuster 7.1",
        isBuiltIn = true,
        creationTimestamp = "Factory Calibrated"
    ),
    CinematicExportTemplate(
        id = "tpl-bollywood-royal",
        name = "Bollywood Grand Royal Opus",
        description = "Radiant 2800K golden hour illumination, subtle 144° shutter drift, dominant orchestral BGM with vocal priority ducking.",
        category = "Bollywood Drama",
        lightingStyleId = "golden_hour",
        lightingKelvin = 2800,
        lightingVolumetric = 0.78f,
        motionBlurEnabled = true,
        motionBlurIntensity = 0.50f,
        motionBlurShutterAngle = 180,
        audioBgmVolume = 0.90f,
        audioDialogueVolume = 0.90f,
        audioSfxVolume = 0.45f,
        audioMasterVolume = 1.0f,
        audioAutoDucking = true,
        audioDolbyAtmos = true,
        audioVocalClarity = true,
        audioSoundscapePreset = "Lyrical Bollywood Melody",
        isBuiltIn = true,
        creationTimestamp = "Factory Calibrated"
    ),
    CinematicExportTemplate(
        id = "tpl-noir-thriller",
        name = "Film Noir Chiaroscuro Mystery",
        description = "Venetian blind monochrome contrast, razor-sharp 90° crisp motion, whisper dialogue focus with subdued background music.",
        category = "Vintage Noir",
        lightingStyleId = "noir",
        lightingKelvin = 5600,
        lightingVolumetric = 0.65f,
        motionBlurEnabled = true,
        motionBlurIntensity = 0.25f,
        motionBlurShutterAngle = 90,
        audioBgmVolume = 0.40f,
        audioDialogueVolume = 1.00f,
        audioSfxVolume = 0.50f,
        audioMasterVolume = 1.0f,
        audioAutoDucking = true,
        audioDolbyAtmos = false,
        audioVocalClarity = true,
        audioSoundscapePreset = "Intimate Dialogue Focus",
        isBuiltIn = true,
        creationTimestamp = "Factory Calibrated"
    ),
    CinematicExportTemplate(
        id = "tpl-action-kinetic",
        name = "South Indian Kinetic Action Rush",
        description = "Flickering 2100K copper ember lighting, aggressive 270° fluid dream blur, maximum 100% SFX explosion volume & heavy limiter.",
        category = "High-Speed Action",
        lightingStyleId = "ember_firelight",
        lightingKelvin = 2100,
        lightingVolumetric = 0.72f,
        motionBlurEnabled = true,
        motionBlurIntensity = 0.80f,
        motionBlurShutterAngle = 270,
        audioBgmVolume = 0.85f,
        audioDialogueVolume = 0.85f,
        audioSfxVolume = 1.00f,
        audioMasterVolume = 1.0f,
        audioAutoDucking = true,
        audioDolbyAtmos = true,
        audioVocalClarity = false,
        audioSoundscapePreset = "High-Energy Action SFX",
        isBuiltIn = true,
        creationTimestamp = "Factory Calibrated"
    ),
    CinematicExportTemplate(
        id = "tpl-ethereal-moonlight",
        name = "Ethereal Volumetric Midnight",
        description = "Cool 4200K lunar fog diffusion, full 360° streak motion blur, immersive ambient soundscape for fantasy & supernatural scenes.",
        category = "Fantasy & Mystery",
        lightingStyleId = "volumetric_moonlight",
        lightingKelvin = 4200,
        lightingVolumetric = 0.85f,
        motionBlurEnabled = true,
        motionBlurIntensity = 0.95f,
        motionBlurShutterAngle = 360,
        audioBgmVolume = 0.80f,
        audioDialogueVolume = 0.70f,
        audioSfxVolume = 0.60f,
        audioMasterVolume = 1.0f,
        audioAutoDucking = false,
        audioDolbyAtmos = true,
        audioVocalClarity = true,
        audioSoundscapePreset = "Cinematic Blockbuster 7.1",
        isBuiltIn = true,
        creationTimestamp = "Factory Calibrated"
    )
)

enum class AiPartnerContractStatus(val label: String, val badgeColorHex: Long) {
    ACTIVE_SIGNED("Agreement Active & Verified", 0xFF00E676L),
    PENDING_SIGNATURE("Awaiting Seal & Signature", 0xFFFFD600L),
    NEGOTIATING("Partnership Terms Review", 0xFF00B0FFL),
    DRAFT("Draft Proposal", 0xFFB0BEC5L)
}

data class AiVideoPartnerAgreement(
    val id: String,
    val companyName: String,
    val modelEngine: String,
    val logoTag: String = "video_camera_back",
    val revenueSharePercent: Float = 10.0f,
    val freeAccessGranted: Boolean = true,
    val freeAccessToken: String,
    val computeQuota: String = "Uncapped Enterprise GPU Hours (Zero Cost)",
    val contractStatus: AiPartnerContractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
    val contractClause: String = "Exclusive 10% Box-Office & Streaming Revenue Share in exchange for 100% Free Uncapped 8K Video Synthesis Engine API Access.",
    val dedicatedGpuCluster: String = "64x NVIDIA H100 SXM5",
    val freeFramesRendered: Int = 42800,
    val costSavedUsd: String = "$14,980 (100% Waived)",
    val activeContractDate: String = "2026-11-01"
)

val DEFAULT_AI_PARTNER_AGREEMENTS = listOf(
    AiVideoPartnerAgreement(
        id = "partner-runway",
        companyName = "Runway AI Inc.",
        modelEngine = "Gen-3 Alpha Cinema Studio",
        revenueSharePercent = 10.0f,
        freeAccessGranted = true,
        freeAccessToken = "RUNWAY-FREE-ENT-10PCT-MAYAVI-2026",
        computeQuota = "Uncapped Real-Time 8K Video Clusters",
        contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
        contractClause = "Exclusive 10.0% Commercial Revenue Royalty in exchange for Free Full Enterprise API & Dedicated Cloud Cluster Access.",
        dedicatedGpuCluster = "64x NVIDIA H100 SXM5",
        freeFramesRendered = 38400,
        costSavedUsd = "$12,400 (100% Waived)",
        activeContractDate = "2026-11-01"
    ),
    AiVideoPartnerAgreement(
        id = "partner-sora",
        companyName = "OpenAI Cinema Hub",
        modelEngine = "Sora Pro Ultra Photoreal",
        revenueSharePercent = 10.0f,
        freeAccessGranted = true,
        freeAccessToken = "SORA-FREE-10PCT-ROYALTY-BIKASH-ENT",
        computeQuota = "Priority Neural Render Cluster (Zero Token Fee)",
        contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
        contractClause = "10.0% Box-Office Share for Uncapped High-Fidelity Physics & Multimodal Video Synthesis API Access.",
        dedicatedGpuCluster = "128x NVIDIA B200 NVL",
        freeFramesRendered = 51200,
        costSavedUsd = "$18,650 (100% Waived)",
        activeContractDate = "2026-11-02"
    ),
    AiVideoPartnerAgreement(
        id = "partner-luma",
        companyName = "Luma AI Corp",
        modelEngine = "Dream Machine Ray-2 Master",
        revenueSharePercent = 10.0f,
        freeAccessGranted = true,
        freeAccessToken = "LUMA-RAY2-FREE-10PCT-ZERO-COST-TOKEN",
        computeQuota = "Uncapped 60fps Dynamic Camera Rigs",
        contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
        contractClause = "10.0% Worldwide Streaming Royalty for Free Unlimited Direct-Sensor Motion Video Generation.",
        dedicatedGpuCluster = "48x NVIDIA H200 Superchip",
        freeFramesRendered = 29600,
        costSavedUsd = "$9,800 (100% Waived)",
        activeContractDate = "2026-11-01"
    ),
    AiVideoPartnerAgreement(
        id = "partner-kling",
        companyName = "Kling AI Global",
        modelEngine = "Kling 1.5 HD Cinema Pro",
        revenueSharePercent = 10.0f,
        freeAccessGranted = true,
        freeAccessToken = "KLING-10PCT-UNLIMITED-FREE-ACCESS-KEY",
        computeQuota = "Unlimited Biometric Consistency Video Nodes",
        contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
        contractClause = "10.0% Royalty Exchange for Free Zero-Cost 1080p/4K Multi-Actor Video Diffusion Pipeline.",
        dedicatedGpuCluster = "32x NVIDIA H100 SXM5",
        freeFramesRendered = 24100,
        costSavedUsd = "$7,950 (100% Waived)",
        activeContractDate = "2026-11-03"
    ),
    AiVideoPartnerAgreement(
        id = "partner-veo",
        companyName = "Google DeepMind Studio",
        modelEngine = "Veo 4K Cinema Engine",
        revenueSharePercent = 10.0f,
        freeAccessGranted = true,
        freeAccessToken = "GOOGLE-VEO-FREE-10PCT-AGREEMENT-PRO",
        computeQuota = "Direct Cloud TPU v5p Pod Slices",
        contractStatus = AiPartnerContractStatus.ACTIVE_SIGNED,
        contractClause = "10.0% Distribution Royalty for Free High-Speed Generative Cinema Video Synthesis.",
        dedicatedGpuCluster = "Cloud TPU v5p 64-Chip Pod",
        freeFramesRendered = 46300,
        costSavedUsd = "$16,200 (100% Waived)",
        activeContractDate = "2026-11-02"
    )
)

data class EngineModule(
    val engineNumber: Int,
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val iconTag: String,
    val description: String,
    val keyCapabilities: List<String>,
    val statusText: String = "Online & Calibrated",
    val progress: Float = 1.0f
)

val SUPREME_20_ENGINES = listOf(
    EngineModule(
        engineNumber = 1,
        id = "engine-01-director",
        title = "AI Director",
        subtitle = "Master Autonomous Film Direction",
        category = "Direction & Leadership",
        iconTag = "auto_awesome",
        description = "Autonomous decision-making engine orchestrating camera blocking, emotional pacing, scene tone, and cinematic continuity.",
        keyCapabilities = listOf("Autonomous Scene Blocking", "Multi-Act Tension Curve", "Dynamic Director Vision Lock", "Tone Consistency"),
        statusText = "Active Neural Core"
    ),
    EngineModule(
        engineNumber = 2,
        id = "engine-02-story",
        title = "Story Intelligence",
        subtitle = "Narrative Architecture & Premise",
        category = "Writing & Narrative",
        iconTag = "menu_book",
        description = "Deep narrative intelligence analyzing story arcs, plot twists, subplots, thematic resonance, and multi-genre tropes.",
        keyCapabilities = listOf("3-Act & 5-Act Narrative Structuring", "Character Motivation Tracking", "Subplot Weaving", "Genre Tropes Analysis"),
        statusText = "Ready for Premise"
    ),
    EngineModule(
        engineNumber = 3,
        id = "engine-03-screenplay",
        title = "Screenplay Generator",
        subtitle = "Industry Standard Scriptwriting",
        category = "Writing & Narrative",
        iconTag = "description",
        description = "Generates industry-standard screenplay formatting with sluglines, action descriptions, parentheticals, and dialogue beats.",
        keyCapabilities = listOf("Standard Slugline Parsing", "Action Beat Density", "Scene Transitions (CUT TO, DISSOLVE)", "Dual Dialogue Formatting"),
        statusText = "Drafting Engine Ready"
    ),
    EngineModule(
        engineNumber = 4,
        id = "engine-04-dialogue",
        title = "Dialogue Generator",
        subtitle = "Emotional Subtext & Vernacular",
        category = "Writing & Narrative",
        iconTag = "forum",
        description = "Crafts distinct character voices, emotional subtext, dialect nuances (Hindi, Odia, English), and snappy cinematic exchanges.",
        keyCapabilities = listOf("Vernacular Nuances", "Subtext Injection", "Multi-Speaker Rhythm", "Voice Persona Distinction"),
        statusText = "Voice Lexicon Synced"
    ),
    EngineModule(
        engineNumber = 5,
        id = "engine-05-character-dna",
        title = "Character DNA",
        subtitle = "Identity, Biometrics & Appearance",
        category = "Character & Casting",
        iconTag = "fingerprint",
        description = "Defines facial characteristics, hairstyle, wardrobe, skeletal anatomy, and character backstory profiles for persistent casting.",
        keyCapabilities = listOf("512-Point Facial Landmark Mapping", "Wardrobe Catalog Binding", "Anatomical Height/Build Rigging", "Voice Print Assignment"),
        statusText = "DNA Database Active"
    ),
    EngineModule(
        engineNumber = 6,
        id = "engine-06-character-consistency",
        title = "Character Consistency",
        subtitle = "Multi-Scene Face & Rig Lock",
        category = "Character & Casting",
        iconTag = "face",
        description = "Ensures 100% identical facial features, body proportions, and costume physics across different camera angles and scenes.",
        keyCapabilities = listOf("Zero-Drift Facial Identity", "Multi-Angle Lighting Recalibration", "Costume Tear & Weathering Lock", "Cross-Scene Verification"),
        statusText = "100% Lock Enabled"
    ),
    EngineModule(
        engineNumber = 7,
        id = "engine-07-world-building",
        title = "World Building",
        subtitle = "Locations & Environmental Physics",
        category = "Art & Production Design",
        iconTag = "public",
        description = "Generates immersive locations, architecture styles, weather conditions, celestial lighting, and geographic continuity.",
        keyCapabilities = listOf("Architectural Coherence", "Dynamic Weather Simulation", "Volumetric Atmosphere Depth", "Time-of-Day Transition"),
        statusText = "World Assets Loaded"
    ),
    EngineModule(
        engineNumber = 8,
        id = "engine-08-scene-generator",
        title = "Scene Generator",
        subtitle = "Beat-by-Beat Scene Breakdown",
        category = "Production & Staging",
        iconTag = "theaters",
        description = "Deconstructs screenplay scenes into emotional beats, camera setups, lighting requirements, and visual storytelling cues.",
        keyCapabilities = listOf("Scene Beat Decomposition", "Dramatic Intensity Mapping", "Spatial Blocking Coordinates", "Prop & Set Placement"),
        statusText = "Staging Ready"
    ),
    EngineModule(
        engineNumber = 9,
        id = "engine-09-storyboard",
        title = "Storyboard Generator",
        subtitle = "Visual Sequence Pre-visualization",
        category = "Pre-Visualization",
        iconTag = "photo_library",
        description = "Translates written scenes into sequential visual storyboard panels with shot framing, camera arrows, and dialogue captions.",
        keyCapabilities = listOf("Sequential Thumbnail Generation", "Dynamic Camera Vector Arrows", "Aspect Ratio Previews (16:9/21:9)", "Shot Reordering"),
        statusText = "Canvas Online"
    ),
    EngineModule(
        engineNumber = 10,
        id = "engine-10-cinematography",
        title = "Cinematography Engine",
        subtitle = "Camera Shots, Lenses & Lighting",
        category = "Cinematography & Visuals",
        iconTag = "videocam",
        description = "Hollywood camera shot instructions: Extreme Wide, Dolly, Crane, Drone, Anamorphic Lenses, and Chiaroscuro 3-point lighting setups.",
        keyCapabilities = listOf("13+ Camera Shot Formats", "Anamorphic & Prime Lens Rigs", "3-Point & Volumetric Lighting", "6-DoF Sensor Horizon Damping"),
        statusText = "Optics Calibrated"
    ),
    EngineModule(
        engineNumber = 11,
        id = "engine-11-image-generator",
        title = "AI Image Generator",
        subtitle = "Photorealistic Cinema Keyframes",
        category = "Visual Synthesis",
        iconTag = "image",
        description = "Synthesizes ultra-high resolution keyframe stills, costume renders, and environment concept art with ray-traced accuracy.",
        keyCapabilities = listOf("8K Photorealistic Keyframes", "Subsurface Skin Scattering", "Texture Fidelity (Fabrics & Metals)", "Negative Prompt Filtering"),
        statusText = "Diffusion Engine Idle"
    ),
    EngineModule(
        engineNumber = 12,
        id = "engine-12-video-generator",
        title = "AI Video Generator",
        subtitle = "Neural Film Clip Synthesis",
        category = "Visual Synthesis",
        iconTag = "movie_creation",
        description = "Dispatches cinematic video generation to partner models (Google Veo, Seedance, Runway, Sora, Luma, Kling) with temporal coherence.",
        keyCapabilities = listOf("Multi-Model API Dispatch", "60fps Fluid Motion Vectors", "Rotary Shutter Motion Blur", "Zero-Artifact Temporal Coherence"),
        statusText = "Clusters Connected"
    ),
    EngineModule(
        engineNumber = 13,
        id = "engine-13-voice-generator",
        title = "Voice Generator",
        subtitle = "Multilingual Neural Voiceover",
        category = "Audio & Speech",
        iconTag = "mic",
        description = "Generates lifelike vocal dialogue in Hindi, English, Odia, and regional dialects with custom timbre, breathiness, and pitch.",
        keyCapabilities = listOf("Bikash Kumar Naik Voice Clone", "Multi-Language Synthesis", "Emotional Intonation (Grief, Fury, Love)", "Acoustic Room Matching"),
        statusText = "TTS Vocoder Online"
    ),
    EngineModule(
        engineNumber = 14,
        id = "engine-14-lip-sync",
        title = "Lip Sync Engine",
        subtitle = "Phoneme-to-Viseme Synchronization",
        category = "Audio & Speech",
        iconTag = "record_voice_over",
        description = "Aligns synthesized vocal phonemes to character mouth visemes with 99.8% geometric precision and micro-expression tracking.",
        keyCapabilities = listOf("Phoneme-Viseme Coordinate Match", "Jaw & Cheek Muscle Simulation", "Tongue & Teeth Occlusion", "Multilingual Phoneme Support"),
        statusText = "Viseme Aligner Locked"
    ),
    EngineModule(
        engineNumber = 15,
        id = "engine-15-music-composer",
        title = "Music Composer",
        subtitle = "Generative Adaptive Film Score",
        category = "Music & Sound",
        iconTag = "music_note",
        description = "Composes original orchestral, ethnic, synthwave, or emotional film scores split into 4 independent stems for adaptive mixing.",
        keyCapabilities = listOf("4-Stem Arrangement (Orchestra, Melody, Bass, Dialogue)", "BPM Tempo Syncing", "Leitmotif Themes for Characters", "Dynamic Volume Ducking"),
        statusText = "Harmonic Synth Active"
    ),
    EngineModule(
        engineNumber = 16,
        id = "engine-16-sound-design",
        title = "Sound Design",
        subtitle = "Foley & Cinematic SFX",
        category = "Music & Sound",
        iconTag = "volume_up",
        description = "Synthesizes punching bass drops, sci-fi whooshes, ambient room tones, footsteps, and spatial Dolby Atmos 7.1 surround sound.",
        keyCapabilities = listOf("Custom Foley Sound FX", "Sub-Bass Impact Synthesizer", "Atmospheric Reverb Modeling", "Dolby Atmos 7.1 Panning"),
        statusText = "Foley Library Online"
    ),
    EngineModule(
        engineNumber = 17,
        id = "engine-17-vfx-engine",
        title = "VFX Engine",
        subtitle = "Compositing, Particles & Flares",
        category = "Post-Production",
        iconTag = "blur_on",
        description = "Applies real-time particle effects (fire, rain, sparks), anamorphic lens streaks, depth of field blur, and digital matte painting.",
        keyCapabilities = listOf("Volumetric Rain & Embers", "Anamorphic Optical Flares", "Green Screen Chroma Ingestion", "3D Camera Projection Matching"),
        statusText = "GPU Shader Pipeline Active"
    ),
    EngineModule(
        engineNumber = 18,
        id = "engine-18-continuity",
        title = "Continuity Engine",
        subtitle = "Wardrobe, Lighting & Prop Guard",
        category = "Quality & Integrity",
        iconTag = "verified_user",
        description = "Scans consecutive scenes to ensure consistency in wound locations, hair direction, prop placement, and lighting color temperature.",
        keyCapabilities = listOf("Cross-Cut Prop Verification", "Lighting Color Temp Match", "Temporal Eye-Line Checking", "Script Supervisor Diagnostics"),
        statusText = "Continuity Guard Active"
    ),
    EngineModule(
        engineNumber = 19,
        id = "engine-19-film-editor",
        title = "Automatic Film Editor",
        subtitle = "Multi-Track Timeline Assembly",
        category = "Editing & Assembly",
        iconTag = "movie_filter",
        description = "Intelligently cuts footage to music beats, inserts J/L cuts for seamless dialogue flow, applies color grades, and renders overlays.",
        keyCapabilities = listOf("Beat-Matched Assembly Cuts", "J-Cut & L-Cut Audio Overlaps", "Speed Ramps & Ken Burns", "Multi-Track Timeline Export"),
        statusText = "Timeline Engine Linked"
    ),
    EngineModule(
        engineNumber = 20,
        id = "engine-20-cinema-rendering",
        title = "Cinema Rendering Engine",
        subtitle = "4K Master Export & Delivery",
        category = "Export & Delivery",
        iconTag = "high_quality",
        description = "High-throughput multi-threaded rendering pipeline encoding 720p, 1080p, and 4K AV1/ProRes master delivery cuts with CBFC packaging.",
        keyCapabilities = listOf("4K UHD 60fps AV1 Encoding", "HDR10 & Dolby Vision Color Space", "Multi-Threaded NPU GPU Clusters", "Direct PaAbStream Distribution"),
        statusText = "144 FPS Hardware Accel"
    )
)

data class MovieProject(
    val id: String,
    val title: String,
    val genre: String,
    val language: String,
    val durationMinutes: Int,
    val visualStyle: String,
    val videoQuality: String,
    val status: String,
    val scenesCount: Int,
    val completionPercent: Int,
    val lastEdited: String,
    val synopsis: String,
    val director: String = "Bikash Kumar Naik"
)

val DEFAULT_MOVIE_PROJECTS = listOf(
    MovieProject(
        id = "proj-mayaavi-01",
        title = "MAYAAVI: THE ULTRA CINEMA",
        genre = "Science Fiction",
        language = "Hindi + Multi-Lang",
        durationMinutes = 154,
        visualStyle = "Hollywood Nolan IMAX 70mm",
        videoQuality = "4K UHD Master",
        status = "Active Production (Post-VFX)",
        scenesCount = 42,
        completionPercent = 92,
        lastEdited = "10 Mins Ago",
        synopsis = "A legendary all-rounder warrior emerges across dimensions to safeguard universal consciousness using futuristic sensor motion technology."
    ),
    MovieProject(
        id = "proj-cyber-delhi-02",
        title = "NEO-DELHI 2088",
        genre = "Cyberpunk Thriller",
        language = "Hindi / English",
        durationMinutes = 118,
        visualStyle = "Cyber Neon High-Contrast",
        videoQuality = "4K 60fps",
        status = "Screenplay & Storyboard Locked",
        scenesCount = 28,
        completionPercent = 74,
        lastEdited = "2 Hours Ago",
        synopsis = "In the neon-soaked alleys of futuristic Old Delhi, an undercover cyber detective investigates an elusive synthetic consciousness."
    ),
    MovieProject(
        id = "proj-royal-clash-03",
        title = "SAMRAAT: THE DYNASTY",
        genre = "Historical Period Drama",
        language = "Hindi + Odia",
        durationMinutes = 165,
        visualStyle = "Bollywood SLB Royal Opus",
        videoQuality = "1080p Cinema Master",
        status = "Character DNA Rigged",
        scenesCount = 36,
        completionPercent = 60,
        lastEdited = "Yesterday",
        synopsis = "An epic royal saga of sacrifice, golden chandeliers, thunderous battlefield cavalry, and the unyielding pride of an ancient empire."
    ),
    MovieProject(
        id = "proj-himalayan-void-04",
        title = "HIMALAYAN VOID",
        genre = "Horror Thriller",
        language = "Hindi",
        durationMinutes = 95,
        visualStyle = "Noir Film Classic",
        videoQuality = "1080p HDR",
        status = "Pre-Visualization",
        scenesCount = 18,
        completionPercent = 35,
        lastEdited = "3 Days Ago",
        synopsis = "A research mountaineering squad encounters an ancient anomalous frequency deep inside an uncharted Himalayan cavern."
    )
)

data class OneClickProductionPipeline(
    val currentStepIndex: Int = 0,
    val isRunning: Boolean = false,
    val movieTitle: String = "MAYAAVI: THE ULTRA CINEMA",
    val genre: String = "Science Fiction",
    val language: String = "Hindi",
    val durationMinutes: Int = 120,
    val storyIdea: String = "A futuristic saga of an all-rounder cinema director who unlocks sensory time manipulation.",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val videoQuality: String = "4K UHD Master",
    val stepsCompleted: List<Int> = emptyList(),
    val currentStatusMessage: String = "Engine Ready to Produce Full Movie",
    val estimatedSecondsRemaining: Int = 0
)

data class AiModelProviderInfo(
    val id: String,
    val name: String,
    val category: String,
    val engineModel: String,
    val status: String,
    val isConnected: Boolean = true,
    val latencyMs: Int = 85,
    val description: String,
    val requiresApiKey: Boolean = false,
    val authStatus: String = "Enterprise Authenticated"
)

val DEFAULT_AI_MODEL_PROVIDERS = listOf(
    AiModelProviderInfo(
        id = "prov-gemini",
        name = "Google Gemini Intelligence",
        category = "INTELLIGENCE",
        engineModel = "Gemini 2.0 Flash / Pro Studio",
        status = "Connected (Ultra-Low Latency)",
        isConnected = true,
        latencyMs = 45,
        description = "Powers Story Intelligence, Screenplay formatting, Dialogue Subtext, and Scene Decomposition.",
        authStatus = "Native Server-Side Gemini API Live"
    ),
    AiModelProviderInfo(
        id = "prov-veo",
        name = "Google Veo Cinema",
        category = "VIDEO",
        engineModel = "Veo 4K Cinema Engine",
        status = "Connected (Direct TPU Pod)",
        isConnected = true,
        latencyMs = 210,
        description = "Generates photorealistic high-motion 4K video clips with cinematic lighting adherence.",
        authStatus = "10% Royalty Free Enterprise Cluster"
    ),
    AiModelProviderInfo(
        id = "prov-seedance",
        name = "Seedance Video AI",
        category = "VIDEO",
        engineModel = "Seedance Ultra Motion 2.0",
        status = "Connected (60fps Pipeline)",
        isConnected = true,
        latencyMs = 180,
        description = "Multi-actor video diffusion specialized in camera tracking, slow-motion action, and stunt choreography.",
        authStatus = "Authorized Video Engine Gateway"
    ),
    AiModelProviderInfo(
        id = "prov-runway",
        name = "Runway Gen-3 Alpha",
        category = "VIDEO",
        engineModel = "Gen-3 Alpha Cinema Studio",
        status = "Connected (64x H100 GPU Pod)",
        isConnected = true,
        latencyMs = 195,
        description = "High-fidelity photorealistic video generation with temporal character consistency.",
        authStatus = "10% Royalty Agreement Signed (Free Access)"
    ),
    AiModelProviderInfo(
        id = "prov-gemini-img",
        name = "Gemini Image Studio",
        category = "IMAGE",
        engineModel = "Imagen 3 Cinema High-Res",
        status = "Connected (8K Precision)",
        isConnected = true,
        latencyMs = 90,
        description = "Generates concept art, visual storyboard thumbnails, costume references, and matte backgrounds.",
        authStatus = "Native Studio Authenticated"
    ),
    AiModelProviderInfo(
        id = "prov-cloud-tts",
        name = "Google Cloud Neural TTS",
        category = "VOICE",
        engineModel = "Neural2 & Journey Multilingual",
        status = "Connected (Studio HD Audio)",
        isConnected = true,
        latencyMs = 60,
        description = "Generates studio-grade vocal dialogue in Hindi, English, Odia, and Indian regional languages.",
        authStatus = "Cloud Speech Engine Active"
    ),
    AiModelProviderInfo(
        id = "prov-ffmpeg",
        name = "FFmpeg Cinema Processor",
        category = "EDITING",
        engineModel = "FFmpeg Hardware Accelerated AV1/H.264",
        status = "Local & Server-Side Engine Live",
        isConnected = true,
        latencyMs = 15,
        description = "Executes multi-track timeline rendering, clip trimming, J/L cuts, audio stem merging, and MP4 packaging.",
        authStatus = "Native Studio Core Ready"
    )
)


