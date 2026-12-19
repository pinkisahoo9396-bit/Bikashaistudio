package com.example.ecosystem

import com.example.ui.AppScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Core implementation readiness status for each Phase 12 cinematic engine.
 */
enum class Status(
    val displayLabel: String,
    val isOperational: Boolean
) {
    IMPLEMENTED("Implemented", true),
    UI_ONLY("UI Only", false),
    API_NOT_CONFIGURED("API Not Configured", false),
    NOT_IMPLEMENTED("Not Implemented", false);

    fun toImplementationStatus(): EngineImplementationStatus = when (this) {
        IMPLEMENTED -> EngineImplementationStatus.IMPLEMENTED
        UI_ONLY -> EngineImplementationStatus.UI_ONLY
        API_NOT_CONFIGURED -> EngineImplementationStatus.API_NOT_CONFIGURED
        NOT_IMPLEMENTED -> EngineImplementationStatus.NOT_IMPLEMENTED
    }
}

/**
 * Extended readiness classification used by Phase 12 diagnostics and dashboard telemetry cards.
 */
enum class EngineImplementationStatus(
    val displayLabel: String,
    val isOperational: Boolean
) {
    IMPLEMENTED("Implemented", true),
    PARTIALLY_IMPLEMENTED("Partially Implemented", true),
    UI_ONLY("UI Only", false),
    API_NOT_CONFIGURED("API Not Configured", false),
    NOT_IMPLEMENTED("Not Implemented", false),
    FAILED_TEST("Failed Test", false);

    fun toStatus(): Status = when (this) {
        IMPLEMENTED, PARTIALLY_IMPLEMENTED -> Status.IMPLEMENTED
        UI_ONLY -> Status.UI_ONLY
        API_NOT_CONFIGURED -> Status.API_NOT_CONFIGURED
        NOT_IMPLEMENTED, FAILED_TEST -> Status.NOT_IMPLEMENTED
    }

    fun toEcosystemAuditStatus(): EcosystemAuditStatus = when (this) {
        IMPLEMENTED -> EcosystemAuditStatus.IMPLEMENTED
        PARTIALLY_IMPLEMENTED -> EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
        UI_ONLY -> EcosystemAuditStatus.UI_ONLY
        API_NOT_CONFIGURED -> EcosystemAuditStatus.API_NOT_CONFIGURED
        NOT_IMPLEMENTED -> EcosystemAuditStatus.NOT_IMPLEMENTED
        FAILED_TEST -> EcosystemAuditStatus.FAILED_TEST
    }
}

fun EcosystemAuditStatus.toImplementationStatus(): EngineImplementationStatus = when (this) {
    EcosystemAuditStatus.IMPLEMENTED -> EngineImplementationStatus.IMPLEMENTED
    EcosystemAuditStatus.PARTIALLY_IMPLEMENTED -> EngineImplementationStatus.PARTIALLY_IMPLEMENTED
    EcosystemAuditStatus.UI_ONLY -> EngineImplementationStatus.UI_ONLY
    EcosystemAuditStatus.API_NOT_CONFIGURED -> EngineImplementationStatus.API_NOT_CONFIGURED
    EcosystemAuditStatus.NOT_IMPLEMENTED -> EngineImplementationStatus.NOT_IMPLEMENTED
    EcosystemAuditStatus.FAILED_TEST -> EngineImplementationStatus.FAILED_TEST
}

/**
 * Enum of all 20 Phase 12 cinematic engines in BIKASH AI STUDIO.
 */
enum class CinemaEngine(
    val engineNumber: Int,
    val displayName: String,
    val category: String,
    val pipelinePhase: String,
    val defaultStatus: Status,
    val implementationStatus: EngineImplementationStatus,
    val readinessSummary: String,
    val providerDependency: String,
    val uiModule: String,
    val backendModule: String,
    val persistenceLayer: String,
    val implementedCapabilities: List<String>,
    val missingOrBlockedCapabilities: List<String>,
    val targetScreen: AppScreen
) {
    SUPREME_DIRECTOR_AI(
        engineNumber = 1,
        displayName = "Supreme Director AI",
        category = "Directorial Intelligence",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Coordinates concept analysis, DAG orchestration, creative locks, and Gemini/heuristic planning.",
        providerDependency = "Firebase AI Logic (Gemini 3.8 Flash) + Heuristic Fallback",
        uiModule = "Production Control Center & AI Director Studio",
        backendModule = "AutonomousProductionOrchestrator + StoryAndDirectorIntelligenceEngine",
        persistenceLayer = "Room (phase10_production_plans, engine_project_states) + Firestore",
        implementedCapabilities = listOf(
            "Autonomous concept analysis & structured production DAG generation",
            "Creative approval checkpoints & lock protection",
            "Genre/tone pacing and director recommendations"
        ),
        missingOrBlockedCapabilities = listOf(
            "Real-time Multi-Director Collaborative Editing",
            "Physical Camera Rig Telemetry Sync"
        ),
        targetScreen = AppScreen.PRODUCTION_CONTROL_CENTER
    ),
    STORY_INTELLIGENCE_AI(
        engineNumber = 2,
        displayName = "Story Intelligence AI",
        category = "Narrative Architecture",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Builds structured 4-phase stories (Beginning, Middle, Climax, Ending) in Hindi, Odia, and English.",
        providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
        uiModule = "Story Generator Studio",
        backendModule = "project_story_intelligence DAO + StoryIntelligence 2.0",
        persistenceLayer = "Room (project_story_intelligence)",
        implementedCapabilities = listOf(
            "3-Act & 4-phase narrative builder",
            "Logline, synopsis, theme & tension curve analysis",
            "Hindi, Odia & English narrative support"
        ),
        missingOrBlockedCapabilities = listOf(
            "Branching Interactive Multiverse Story Graph",
            "Copyright Registry Lookup API"
        ),
        targetScreen = AppScreen.STORY_GENERATOR
    ),
    SCREENPLAY_AI(
        engineNumber = 3,
        displayName = "Screenplay AI",
        category = "Scriptwriting",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Generates & edits sluglines, action blocks, diffs, approvals, and Firestore Script-to-Cinema drafts.",
        providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
        uiModule = "Screenplay Editor & Script-to-Cinema",
        backendModule = "ScreenplayDao + ScriptDraftRepository",
        persistenceLayer = "Room (project_screenplay_scenes) + Firestore Drafts",
        implementedCapabilities = listOf(
            "Sluglines (INT/EXT, Location, Day/Night) & scene action blocks",
            "Scene versioning, diff preview, approve & restore",
            "Script-to-Cinema Firestore draft persistence"
        ),
        missingOrBlockedCapabilities = listOf(
            "FinalDraft (.fdx) Binary Exporter",
            "Multi-User Live Screenplay Co-Authoring"
        ),
        targetScreen = AppScreen.SCREENPLAY_EDITOR
    ),
    DIALOGUE_AI(
        engineNumber = 4,
        displayName = "Dialogue AI",
        category = "Scriptwriting",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Crafts multilingual dialogues with emotional subtext and vocal cues.",
        providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
        uiModule = "Dedicated Dialogue Studio",
        backendModule = "Embedded dialoguesJson in project_screenplay_scenes",
        persistenceLayer = "Room DB scene dialogues",
        implementedCapabilities = listOf(
            "Hindi, Odia & English dialogue synthesis",
            "Emotional subtext & vocal delivery cues"
        ),
        missingOrBlockedCapabilities = listOf(
            "Phonetic Accent Timing Matrix",
            "Automated SRT/VTT Timecode Alignment"
        ),
        targetScreen = AppScreen.DIALOGUE_STUDIO
    ),
    CHARACTER_DNA_ENGINE(
        engineNumber = 5,
        displayName = "Character DNA Engine",
        category = "Character Architecture",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Stores per-project visual/personality specs and Photo Picker reference images in Room & Firestore.",
        providerDependency = "Room DB + Firestore + Prompt Injection",
        uiModule = "Character DNA Manager & Studio",
        backendModule = "CharacterDnaDao + CharacterWorldSupervisor",
        persistenceLayer = "Room (project_character_dna) + Firestore",
        implementedCapabilities = listOf(
            "Facial traits, hairstyle, costume wardrobe, voice & psychology specs",
            "Reference image URI anchoring via Android Photo Picker"
        ),
        missingOrBlockedCapabilities = listOf(
            "3D Avatar / Blender Biometric Rig Export"
        ),
        targetScreen = AppScreen.CHARACTER_DNA_STUDIO
    ),
    CHARACTER_CONSISTENCY_AI(
        engineNumber = 6,
        displayName = "Character Consistency AI",
        category = "Visual Continuity",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.PARTIALLY_IMPLEMENTED,
        readinessSummary = "Uses prompt trait injection & reference-image routing; no on-device LoRA or biometric weight lock.",
        providerDependency = "Prompt Anchoring + Reference Image Capable Providers",
        uiModule = "Character Consistency Mesh & Identity Notice",
        backendModule = "ContinuityAuditManager + IntelligentProviderRouter",
        persistenceLayer = "Room Character DNA anchors & warnings",
        implementedCapabilities = listOf(
            "Prompt trait injection & reference-image capability routing",
            "Explicit non-guarantee identity variance disclosure"
        ),
        missingOrBlockedCapabilities = listOf(
            "On-Device LoRA / IP-Adapter Training",
            "Zero-Shot InstantID Biometric Embedding Verification"
        ),
        targetScreen = AppScreen.CHARACTER_CONSISTENCY_HUB
    ),
    WORLD_BUILDING_ENGINE(
        engineNumber = 7,
        displayName = "World Building Engine",
        category = "World & Lore",
        pipelinePhase = "Pre-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Maintains locations, architecture, weather, lore, and cross-scene visual anchors per project.",
        providerDependency = "Firebase AI Logic + Room Engine State",
        uiModule = "Engine 07 World Building Screen",
        backendModule = "CharacterWorldSupervisor + engine_project_states DAO",
        persistenceLayer = "Room (engine_project_states)",
        implementedCapabilities = listOf(
            "Locations, architectural motifs, atmospheric weather & lore tracking",
            "Cross-scene environment visual anchoring"
        ),
        missingOrBlockedCapabilities = listOf(
            "3D Unreal/Unity Terrain Scene Mesh Export"
        ),
        targetScreen = AppScreen.ENGINE_07_WORLD_BUILDING
    ),
    SCENE_GENERATOR(
        engineNumber = 8,
        displayName = "Scene Generator",
        category = "Pre-Production",
        pipelinePhase = "Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Executes 13-step scene sequencing, approval gates, diffs, and version rollback.",
        providerDependency = "AutonomousSceneDirector + ScreenplayDao",
        uiModule = "Scene Generation Workspace",
        backendModule = "AutonomousSceneDirector + Room",
        persistenceLayer = "Room (project_screenplay_scenes + phase10_scene_operations)",
        implementedCapabilities = listOf(
            "Scene sequencing, location, cast & emotional progression",
            "Scene approval gate, revision diff & version rollback"
        ),
        missingOrBlockedCapabilities = listOf(
            "SAG-AFTRA Call Sheet & Real Weather GPS Scouting"
        ),
        targetScreen = AppScreen.SCENE_GENERATION_WORKSPACE
    ),
    STORYBOARD_ENGINE(
        engineNumber = 9,
        displayName = "Storyboard Engine",
        category = "Visual Planning",
        pipelinePhase = "Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Plans shot framing (Wide, Medium, Close-Up, OTS, Tracking), lens specs, lighting, and pacing.",
        providerDependency = "IntelligentShotDirector + StoryboardDao",
        uiModule = "Storyboard Studio",
        backendModule = "project_storyboard_shots + phase10_shot_selections DAOs",
        persistenceLayer = "Room storyboard & shot selection tables",
        implementedCapabilities = listOf(
            "Wide / Medium / Close-Up / OTS / Tracking shot planning",
            "Editable camera movement, lens spec, lighting & pacing"
        ),
        missingOrBlockedCapabilities = listOf(
            "AR Live Camera Viewfinder Overlay",
            "Multi-Panel Printable PDF Storyboard Export"
        ),
        targetScreen = AppScreen.STORYBOARD_STUDIO
    ),
    CINEMATOGRAPHY_ENGINE(
        engineNumber = 10,
        displayName = "Cinematography Engine",
        category = "Cinematography",
        pipelinePhase = "Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Controls focal length, aperture, aspect ratio, key/fill ratios, Kelvin presets, and prompt studio.",
        providerDependency = "CinematographyAndPerformanceEngine",
        uiModule = "Cinematography Controls & Creative Control Room",
        backendModule = "CinematographyAndPerformanceEngine + Phase 11 Prompt Studio",
        persistenceLayer = "Room (phase10_shot_selections + phase11_prompt_studio)",
        implementedCapabilities = listOf(
            "Focal length, aperture, aspect ratio, key/fill lighting & Kelvin presets",
            "Editable shot recommendations with creative lock protection"
        ),
        missingOrBlockedCapabilities = listOf(
            "ARRI/RED Camera BLE Hardware Bridge",
            "Physical DMX Lighting Console Protocol"
        ),
        targetScreen = AppScreen.CREATIVE_CONTROL_ROOM
    ),
    AI_IMAGE_GENERATOR(
        engineNumber = 11,
        displayName = "AI Image Generator",
        category = "Asset Diffusion",
        pipelinePhase = "Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Generates keyframe images via Gemini Image Services with local raster fallback & Asset Vault sync.",
        providerDependency = "Gemini Image Services + Standalone Fallback",
        uiModule = "AI Image Studio & Master Asset Vault",
        backendModule = "GenerationJobManager + GeneratedAssetDao",
        persistenceLayer = "Room (generated_assets + phase12_asset_catalog)",
        implementedCapabilities = listOf(
            "Prompt-based keyframe image generation & persistence",
            "Multi-aspect ratio presets & Asset Library tagging"
        ),
        missingOrBlockedCapabilities = listOf(
            "Selective Mask In-Painting Canvas Brush",
            "Local On-Device SDXL Weights"
        ),
        targetScreen = AppScreen.IMAGE_STUDIO
    ),
    AI_VIDEO_GENERATOR(
        engineNumber = 12,
        displayName = "AI Video Generator",
        category = "Video Synthesis",
        pipelinePhase = "Production",
        defaultStatus = Status.API_NOT_CONFIGURED,
        implementationStatus = EngineImplementationStatus.API_NOT_CONFIGURED,
        readinessSummary = "Requires a verified HTTPS backend proxy & credentials for Veo/Seedance/Runway/Luma cloud video synthesis.",
        providerDependency = "Google Veo / Seedance / Runway / Luma HTTPS Backend Proxy",
        uiModule = "AI Video Studio & Queue Screen",
        backendModule = "IntelligentProviderRouter + GenerationJobManager",
        persistenceLayer = "Room (generation_jobs + phase10_production_tasks)",
        implementedCapabilities = listOf(
            "Honest capability, duration, reference-image & HTTPS proxy verification",
            "Local MediaCodec frame-sequence synthesis fallback when explicitly chosen"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Live External Cloud Video HTTPS Backend Proxy (Veo / Seedance / Runway)",
            "On-Device RIFE Neural Frame Interpolation"
        ),
        targetScreen = AppScreen.VIDEO_STUDIO
    ),
    VOICE_GENERATOR(
        engineNumber = 13,
        displayName = "Voice Generator",
        category = "Audio Post",
        pipelinePhase = "Post-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.PARTIALLY_IMPLEMENTED,
        readinessSummary = "Local Android TextToSpeech works on device; ElevenLabs cloud neural voice cloning is unconfigured.",
        providerDependency = "Android TextToSpeech (Local) / ElevenLabs Adapter (Unconfigured)",
        uiModule = "Voice Generator Studio",
        backendModule = "Android TextToSpeech + Room engine state",
        persistenceLayer = "Audio metadata in Asset Catalog & Timeline",
        implementedCapabilities = listOf(
            "Multilingual local speech parameters (pitch, rate, language)",
            "Dialogue tagging & timeline VOICEOVER track placement"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Cloud Neural Voice Cloning (ElevenLabs HTTPS Backend)",
            "Zero-Shot 3-Second Mic Voice Cloning"
        ),
        targetScreen = AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
    ),
    LIP_SYNC_ENGINE(
        engineNumber = 14,
        displayName = "Lip Sync Engine",
        category = "Visual Synchronization",
        pipelinePhase = "Post-Production",
        defaultStatus = Status.API_NOT_CONFIGURED,
        implementationStatus = EngineImplementationStatus.API_NOT_CONFIGURED,
        readinessSummary = "Phoneme viseme metadata rules exist; requires external SadTalker / Wav2Lip cloud GPU inference server.",
        providerDependency = "SadTalker / Wav2Lip / SyncLabs Cloud GPU Endpoint",
        uiModule = "Lip Sync Studio Screen",
        backendModule = "Viseme phoneme timing metadata rules only",
        persistenceLayer = "Room (engine_project_states)",
        implementedCapabilities = listOf(
            "Phoneme-to-viseme cue rules & dialogue timestamp mapping"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Wav2Lip / SadTalker Cloud Inference Server",
            "On-Device Neural Facial Lip Deformation"
        ),
        targetScreen = AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
    ),
    MUSIC_COMPOSER(
        engineNumber = 15,
        displayName = "Music Composer",
        category = "Soundtrack",
        pipelinePhase = "Post-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.PARTIALLY_IMPLEMENTED,
        readinessSummary = "On-device procedural WAV score composer (14 categories, 9 BGM themes, character motifs, transitions) implemented; cloud Suno/Udio API unconfigured.",
        providerDependency = "Local Procedural DSP Synth + Gemini Arrangement Notes / Suno-Udio Cloud Proxy (Unconfigured)",
        uiModule = "Music & Sound Studio (Tab 0 & 3)",
        backendModule = "MusicAndSoundDesignEngine + AudioDspAndExportService + AudioTimelineMixAndQcEngine",
        persistenceLayer = "Room (phase17_audio_assets, phase17_character_audio_identities, phase17_audio_timeline_versions)",
        implementedCapabilities = listOf(
            "14 music categories, 9 BGM themes, Hindi/English/Odia cues & versioned regeneration",
            "Character audio identity motifs linked to Character & Voice DNA",
            "8 music transition intelligence presets & WAV/M4A mastering"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Generative Cloud Music API (Suno / Udio)",
            "USB MIDI Controller & VST Host"
        ),
        targetScreen = AppScreen.MUSIC_SOUND_STUDIO
    ),
    SOUND_DESIGN(
        engineNumber = 16,
        displayName = "Sound Design",
        category = "Soundtrack",
        pipelinePhase = "Post-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.PARTIALLY_IMPLEMENTED,
        readinessSummary = "17 SFX categories, 13 environment beds, 9 action cues, 8-track mixing/EQ/reverb/LUFS QC, and 12-step Auto Director implemented; ElevenLabs SFX cloud unconfigured.",
        providerDependency = "Local Procedural Foley DSP + MediaCodec AAC / ElevenLabs SFX Proxy (Unconfigured)",
        uiModule = "Music & Sound Studio (Tab 1, 2, 3, 4)",
        backendModule = "MusicAndSoundDesignEngine + AudioTimelineMixAndQcEngine + AudioDspAndExportService",
        persistenceLayer = "Room (phase17_audio_clips, phase17_scene_audio_plans, phase17_audio_exports)",
        implementedCapabilities = listOf(
            "17 SFX types, 13 screenplay-linked environment beds & 9 action cues",
            "8-track audio timeline (trim, split, move, mute/solo, fade, EQ, reverb, compression)",
            "12-step Scene Audio Director, deterministic LUFS/clipping QC & WAV/M4A export"
        ),
        missingOrBlockedCapabilities = listOf(
            "Dolby Atmos 7.1.4 Spatial Audio Renderer",
            "API Not Configured: Cloud Generative SFX Audio Model (ElevenLabs SFX)"
        ),
        targetScreen = AppScreen.MUSIC_SOUND_STUDIO
    ),
    VFX_ENGINE(
        engineNumber = 17,
        displayName = "VFX Engine",
        category = "Post-Production",
        pipelinePhase = "Post-Production",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.PARTIALLY_IMPLEMENTED,
        readinessSummary = "Phase 18 VFX Control Room: 30 Special FX overlays, Chroma Key/ColorMatrix/Mask compositor, Timeline keyframes + Undo/Redo, AI VFX Director & 8-check QC; Blender 3D/FFmpeg/tracking/roto require backend workers.",
        providerDependency = "On-Device Canvas & MediaCodec AVC Compositor + Optional Cloud Workers (Blender/FFmpeg/Veo/Runway)",
        uiModule = "Supreme VFX Control Room",
        backendModule = "VfxDirectorAndConsistencyEngine + VfxRenderAndProviderManager + LocalVfxCompositorAndRenderService",
        persistenceLayer = "Room (phase18_vfx_assets, phase18_vfx_layers, phase18_vfx_timeline_items, phase18_vfx_render_jobs, phase18_vfx_qc_reports)",
        implementedCapabilities = listOf(
            "30 Special FX overlays (Environment, Action, Fantasy, Sci-Fi) & 2.5D CGI lighting cards",
            "Multi-layer Canvas compositor (Chroma Key, Mask feather, Blend, Transform, ColorMatrix)",
            "Keyframe VFX Timeline (Undo/Redo, Duplicate, Replace) synced to VFX_OVERLAY & 8-check QC"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Optical-Flow Motion Tracking & Neural Rotoscoping (FFmpeg / Cloud Worker)",
            "API Not Configured: Blender 3D Mesh (.GLB/.FBX/.BLEND) & 4K OpenEXR Cloud Render Farm"
        ),
        targetScreen = AppScreen.VFX_CONTROL_ROOM
    ),
    CONTINUITY_ENGINE(
        engineNumber = 18,
        displayName = "Continuity Engine",
        category = "Quality Control",
        pipelinePhase = "Quality & Assembly",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Runs 12-dimension consecutive-scene continuity audits and persists approve/dismiss resolutions.",
        providerDependency = "ContinuityAuditManager + SceneRegenerationAndContinuityEngine",
        uiModule = "Production Manager & Creative Control Room Continuity Tab",
        backendModule = "phase11_continuity_resolutions DAO + rule-based analyzer",
        persistenceLayer = "Room continuity warnings & user resolutions",
        implementedCapabilities = listOf(
            "12-dimension consecutive-scene continuity inspection",
            "Approve / Dismiss warning resolutions persisted per project"
        ),
        missingOrBlockedCapabilities = listOf(
            "Computer-Vision Optical-Flow Frame Comparison"
        ),
        targetScreen = AppScreen.CREATIVE_CONTROL_ROOM
    ),
    AUTOMATIC_FILM_EDITOR(
        engineNumber = 19,
        displayName = "Automatic Film Editor",
        category = "Timeline Assembly",
        pipelinePhase = "Quality & Assembly",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Phase 19 Post-Production Studio: 9-track timeline (trim/split/move/duplicate/delete), 9 transitions, 8 ColorMatrix grades, ducking audio sync, multilingual SRT/burn-in subtitles, 9-check continuity, Undo/Redo versions & 16-step assembly.",
        providerDependency = "FilmEditorTimelineAndSyncEngine + AiDirectorEditingAndContinuityEngine",
        uiModule = "Post-Production Studio (Timeline / Director / Color / Audio & Subs / Versions)",
        backendModule = "FilmEditorTimelineAndSyncEngine + AiDirectorEditingAndContinuityEngine",
        persistenceLayer = "Room (editor_timeline_clips, phase19_clip_metadata, phase19_edit_versions, phase19_subtitle_cues, phase19_color_grades, phase19_director_suggestions, phase19_continuity_reports)",
        implementedCapabilities = listOf(
            "Multi-track assembly, trim, split, move, reorder, duplicate & user-approved locks",
            "8 color presets + tonal sliders, 9 frame transitions & multilingual Hindi/English/Odia .SRT",
            "Dialogue-prioritized WAV music ducking, Undo/Redo version diffs & 9-check continuity"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: Cloud Speech-to-Text ASR (subtitles use screenplay dialogue text)",
            "Not Implemented: Hardware OpenGL 3D .cube LUT Shader & FCPXML/AAF Interchange"
        ),
        targetScreen = AppScreen.POST_PRODUCTION_STUDIO
    ),
    CINEMA_RENDERING_ENGINE(
        engineNumber = 20,
        displayName = "Cinema Rendering Engine",
        category = "Post-Production",
        pipelinePhase = "Mastering",
        defaultStatus = Status.IMPLEMENTED,
        implementationStatus = EngineImplementationStatus.IMPLEMENTED,
        readinessSummary = "Encodes verified H.264/AVC MP4 + AAC/WAV & SRT exports via MediaCodec/MediaMuxer with honest 4K source/codec gating, Scoped Storage MediaStore export & 16-step approval gate.",
        providerDependency = "Android MediaCodec (video/avc + audio/mp4a-latm) + MediaMuxer",
        uiModule = "Post-Production Studio Export Center & 1-Click Assembly",
        backendModule = "SupremeMovieAssemblerAndRenderManager + VideoExportService",
        persistenceLayer = "Room (phase19_assembly_jobs, phase19_render_jobs) + MP4 / MediaStore Movies",
        implementedCapabilities = listOf(
            "Verified H.264 MP4 + AAC/WAV + SRT rendering with real ftyp/moov verification",
            "Honest 720p/1080p/4K source & hardware capability gating & Scoped Storage MediaStore save"
        ),
        missingOrBlockedCapabilities = listOf(
            "API Not Configured: External Cloud 4K Render Farm Worker",
            "Not Implemented: Bundled FFmpeg Software Fallback & ProRes/DCP Exporter"
        ),
        targetScreen = AppScreen.POST_PRODUCTION_STUDIO
    );

    /**
     * Live [Status] currently stored for this engine in [RegistryManager].
     */
    val currentStatus: Status
        get() = RegistryManager.getStatus(this)

    fun toDescriptor(): CinemaEngineDescriptor = CinemaEngineDescriptor(
        engineNumber = engineNumber,
        name = displayName,
        category = category,
        pipelinePhase = pipelinePhase,
        defaultStatus = implementationStatus,
        readinessSummary = readinessSummary,
        providerDependency = providerDependency,
        uiModule = uiModule,
        backendModule = backendModule,
        persistenceLayer = persistenceLayer,
        implementedCapabilities = implementedCapabilities,
        missingOrBlockedCapabilities = missingOrBlockedCapabilities,
        targetScreen = targetScreen
    )

    companion object {
        fun fromNumber(number: Int): CinemaEngine? = entries.find { it.engineNumber == number }

        fun fromName(name: String): CinemaEngine? = entries.find {
            it.displayName.equals(name, ignoreCase = true) ||
                it.name.equals(name, ignoreCase = true)
        }
    }
}

/**
 * Thread-safe, reactive store providing and updating the [Status] of each [CinemaEngine].
 */
object RegistryManager {
    private val _statuses = MutableStateFlow<Map<CinemaEngine, Status>>(
        CinemaEngine.entries.associateWith { it.defaultStatus }
    )

    val statusesFlow: StateFlow<Map<CinemaEngine, Status>> = _statuses.asStateFlow()

    fun getStatus(engine: CinemaEngine): Status =
        _statuses.value[engine] ?: engine.defaultStatus

    fun getStatus(engineNumber: Int): Status? =
        CinemaEngine.fromNumber(engineNumber)?.let { getStatus(it) }

    fun getStatusByName(name: String): Status? =
        CinemaEngine.fromName(name)?.let { getStatus(it) }

    fun getAllStatuses(): Map<CinemaEngine, Status> = _statuses.value

    fun getAllEnginesWithStatus(): List<Pair<CinemaEngine, Status>> =
        CinemaEngine.entries.map { it to getStatus(it) }

    fun getEnginesByStatus(status: Status): List<CinemaEngine> =
        CinemaEngine.entries.filter { getStatus(it) == status }

    fun setStatus(engine: CinemaEngine, status: Status) {
        _statuses.update { current -> current + (engine to status) }
    }

    fun updateStatus(engine: CinemaEngine, status: Status) {
        setStatus(engine, status)
    }

    fun setStatuses(updates: Map<CinemaEngine, Status>) {
        if (updates.isEmpty()) return
        _statuses.update { current -> current + updates }
    }

    fun countByStatus(): Map<Status, Int> {
        val current = _statuses.value
        return Status.entries.associateWith { status ->
            CinemaEngine.entries.count { (current[it] ?: it.defaultStatus) == status }
        }
    }

    fun isOperational(engine: CinemaEngine): Boolean = getStatus(engine).isOperational

    fun syncWithRuntimeReadiness(
        firebaseReady: Boolean = true,
        externalVideoReady: Boolean = false,
        mediaCodecReady: Boolean = true,
        runtimeErrors: Map<Int, String?> = emptyMap()
    ) {
        val updated = CinemaEngine.entries.associateWith { engine ->
            val err = runtimeErrors[engine.engineNumber]
            if (!err.isNullOrBlank()) {
                Status.NOT_IMPLEMENTED
            } else {
                when (engine) {
                    CinemaEngine.SUPREME_DIRECTOR_AI,
                    CinemaEngine.STORY_INTELLIGENCE_AI,
                    CinemaEngine.SCREENPLAY_AI,
                    CinemaEngine.DIALOGUE_AI,
                    CinemaEngine.AI_IMAGE_GENERATOR ->
                        if (firebaseReady) Status.IMPLEMENTED else Status.API_NOT_CONFIGURED
                    CinemaEngine.AI_VIDEO_GENERATOR ->
                        if (externalVideoReady) Status.IMPLEMENTED else Status.API_NOT_CONFIGURED
                    CinemaEngine.CINEMA_RENDERING_ENGINE ->
                        if (mediaCodecReady) Status.IMPLEMENTED else Status.UI_ONLY
                    else -> engine.defaultStatus
                }
            }
        }
        _statuses.value = updated
    }

    fun syncFromLiveTelemetry(liveEntries: List<UnifiedEngineEntry>) {
        if (liveEntries.isEmpty()) return
        val updates = buildMap {
            liveEntries.forEach { live ->
                CinemaEngine.fromNumber(live.engineNumber)?.let { engine ->
                    put(engine, live.status.toImplementationStatus().toStatus())
                }
            }
        }
        setStatuses(updates)
    }

    fun resetToDefaults() {
        _statuses.value = CinemaEngine.entries.associateWith { it.defaultStatus }
    }
}

/**
 * Static + runtime-extensible blueprint describing one Phase 12 cinematic engine.
 */
data class CinemaEngineDescriptor(
    val engineNumber: Int,
    val name: String,
    val category: String,
    val pipelinePhase: String,
    val defaultStatus: EngineImplementationStatus,
    val readinessSummary: String,
    val providerDependency: String,
    val uiModule: String,
    val backendModule: String,
    val persistenceLayer: String,
    val implementedCapabilities: List<String>,
    val missingOrBlockedCapabilities: List<String>,
    val targetScreen: AppScreen
)

/**
 * Resolved Phase 12 engine state presented to UI components after merging live runtime telemetry,
 * provider readiness, and Room counts when available.
 */
data class CinemaEngineRegistryEntry(
    val descriptor: CinemaEngineDescriptor,
    val status: EngineImplementationStatus,
    val configurationDetail: String,
    val lastExecutionStatus: String = "IDLE",
    val lastTaskExecuted: String? = null,
    val errorDetails: String? = null,
    val missingOrBlockedCapabilities: List<String> = descriptor.missingOrBlockedCapabilities
) {
    val engineNumber: Int get() = descriptor.engineNumber
    val name: String get() = descriptor.name
    val category: String get() = descriptor.category
    val pipelinePhase: String get() = descriptor.pipelinePhase
    val providerDependency: String get() = descriptor.providerDependency
    val targetScreen: AppScreen get() = descriptor.targetScreen
}

/**
 * Phase 12 canonical registry facade bridging [CinemaEngine], [Status], and [RegistryManager]
 * with Studio Dashboard & Master Control diagnostics UI.
 */
object CinemaEngineRegistry {

    val statusTypes: List<Status> = Status.entries
    val statuses: List<EngineImplementationStatus> = EngineImplementationStatus.entries
    val engines: List<CinemaEngine> = CinemaEngine.entries
    val entries: List<CinemaEngineDescriptor> = CinemaEngine.entries.map { it.toDescriptor() }

    fun getEngineEnum(engineNumber: Int): CinemaEngine? = CinemaEngine.fromNumber(engineNumber)

    fun getEngineStatus(engine: CinemaEngine): Status = RegistryManager.getStatus(engine)

    fun getAllEngines(): List<CinemaEngineDescriptor> = entries

    fun getByNumber(engineNumber: Int): CinemaEngineDescriptor? =
        CinemaEngine.fromNumber(engineNumber)?.toDescriptor()

    fun getByName(query: String): List<CinemaEngineDescriptor> {
        val q = query.trim()
        if (q.isBlank()) return entries
        return entries.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true) ||
                it.pipelinePhase.contains(q, ignoreCase = true) ||
                it.engineNumber.toString() == q
        }
    }

    fun getByPhase(phase: String): List<CinemaEngineDescriptor> =
        entries.filter { it.pipelinePhase.equals(phase, ignoreCase = true) }

    fun getByStatus(
        status: EngineImplementationStatus,
        resolved: List<CinemaEngineRegistryEntry> = evaluateReadiness()
    ): List<CinemaEngineRegistryEntry> = resolved.filter { it.status == status }

    /**
     * Evaluates readiness for all 20 engines given runtime provider flags & optional runtime error messages.
     */
    fun evaluateReadiness(
        firebaseReady: Boolean = true,
        externalVideoReady: Boolean = false,
        mediaCodecReady: Boolean = true,
        runtimeErrors: Map<Int, String?> = emptyMap()
    ): List<CinemaEngineRegistryEntry> {
        return CinemaEngine.entries.map { engine ->
            val descriptor = engine.toDescriptor()
            val err = runtimeErrors[engine.engineNumber]
            val baseStatus = when (engine) {
                CinemaEngine.SUPREME_DIRECTOR_AI,
                CinemaEngine.DIALOGUE_AI,
                CinemaEngine.AI_IMAGE_GENERATOR ->
                    if (firebaseReady) EngineImplementationStatus.IMPLEMENTED else EngineImplementationStatus.PARTIALLY_IMPLEMENTED
                CinemaEngine.AI_VIDEO_GENERATOR ->
                    if (externalVideoReady) EngineImplementationStatus.IMPLEMENTED else EngineImplementationStatus.API_NOT_CONFIGURED
                CinemaEngine.CINEMA_RENDERING_ENGINE ->
                    if (mediaCodecReady) EngineImplementationStatus.IMPLEMENTED else EngineImplementationStatus.PARTIALLY_IMPLEMENTED
                else -> engine.implementationStatus
            }
            val effectiveStatus = if (!err.isNullOrBlank()) EngineImplementationStatus.FAILED_TEST else baseStatus
            val configDetail = when (engine) {
                CinemaEngine.SUPREME_DIRECTOR_AI ->
                    if (firebaseReady) "Firebase AI Logic Initialized" else "Local Heuristic Mode (Firebase Uninitialized)"
                CinemaEngine.DIALOGUE_AI ->
                    if (firebaseReady) "Gemini Dialogue Engine Ready" else "Template Fallback Only"
                CinemaEngine.AI_IMAGE_GENERATOR ->
                    if (firebaseReady) "Gemini Image + Local Fallback Active" else "Local Raster Fallback Only"
                CinemaEngine.AI_VIDEO_GENERATOR ->
                    if (externalVideoReady) "External Video Provider Proxy Configured" else "API Not Configured (External Video HTTP Transport Missing)"
                CinemaEngine.CINEMA_RENDERING_ENGINE ->
                    if (mediaCodecReady) "Hardware/Software H.264 MediaCodec Ready" else "MediaCodec video/avc Unavailable in Current Runtime"
                else -> engine.readinessSummary
            }
            CinemaEngineRegistryEntry(
                descriptor = descriptor,
                status = effectiveStatus,
                configurationDetail = configDetail,
                lastExecutionStatus = if (!err.isNullOrBlank()) "ERROR" else "IDLE",
                errorDetails = err
            )
        }
    }

    /**
     * Resolves registry entries directly from [RegistryManager]'s stored statuses when no live Room
     * telemetry rows are supplied, or merges [liveEntries] when present.
     */
    fun resolveWithLiveTelemetry(
        liveEntries: List<UnifiedEngineEntry>,
        storedStatuses: Map<CinemaEngine, Status> = RegistryManager.getAllStatuses()
    ): List<CinemaEngineRegistryEntry> {
        if (liveEntries.isEmpty()) {
            val defaults = evaluateReadiness()
            return defaults.map { entry ->
                val engine = CinemaEngine.fromNumber(entry.engineNumber)
                val stored = engine?.let { storedStatuses[it] }
                if (engine != null && stored != null && stored != engine.defaultStatus) {
                    entry.copy(status = stored.toImplementationStatus())
                } else {
                    entry
                }
            }
        }
        val byNumber = liveEntries.associateBy { it.engineNumber }
        return CinemaEngine.entries.map { engine ->
            val descriptor = engine.toDescriptor()
            val live = byNumber[engine.engineNumber]
            if (live != null) {
                CinemaEngineRegistryEntry(
                    descriptor = descriptor,
                    status = live.status.toImplementationStatus(),
                    configurationDetail = live.configurationStatus,
                    lastExecutionStatus = live.lastExecutionStatus,
                    lastTaskExecuted = live.lastTaskExecuted,
                    errorDetails = live.errorDetails,
                    missingOrBlockedCapabilities = live.missingFeatures.ifEmpty { descriptor.missingOrBlockedCapabilities }
                )
            } else {
                CinemaEngineRegistryEntry(
                    descriptor = descriptor,
                    status = (storedStatuses[engine] ?: engine.defaultStatus).toImplementationStatus(),
                    configurationDetail = engine.readinessSummary
                )
            }
        }
    }

    fun statusCounts(resolved: List<CinemaEngineRegistryEntry>): Map<EngineImplementationStatus, Int> =
        EngineImplementationStatus.entries.associateWith { st -> resolved.count { it.status == st } }

    /**
     * Computes weighted readiness percentage (0..100):
     * - Implemented = 1.0
     * - Partially Implemented = 0.5
     * - UI Only / API Not Configured / Not Implemented / Failed Test = 0.0
     */
    fun computeReadinessPercent(resolved: List<CinemaEngineRegistryEntry>): Int {
        if (resolved.isEmpty()) return 0
        val score = resolved.sumOf { entry ->
            when (entry.status) {
                EngineImplementationStatus.IMPLEMENTED -> 1.0
                EngineImplementationStatus.PARTIALLY_IMPLEMENTED -> 0.5
                else -> 0.0
            }
        }
        return ((score / resolved.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }
}
