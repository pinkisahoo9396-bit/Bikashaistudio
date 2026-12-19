package com.example.mayavi35

import com.example.data.local.MayaviCinemaAgentEntity
import com.example.data.local.MayaviVideoSoftwareModuleEntity

enum class MayaviAgentDivision(val code: String, val displayName: String) {
    CREATIVE_INTELLIGENCE("A", "Creative Intelligence"),
    VISUAL_PRODUCTION("B", "Visual Production"),
    CHARACTER_INTELLIGENCE("C", "Character Intelligence"),
    VIDEO_PRODUCTION("D", "Video Production"),
    AUDIO_PRODUCTION("E", "Audio Production"),
    CINEMA_POST_PRODUCTION("F", "Cinema Post-Production")
}

enum class MayaviProductionType(val displayName: String, val defaultScenes: Int) {
    HOLLYWOOD_FILM("Hollywood-Style Film", 18),
    BOLLYWOOD_FILM("Bollywood-Style Film", 20),
    SHORT_FILM("Short Film", 8),
    FEATURE_FILM("Feature Film", 24),
    MUSIC_VIDEO("Music Video", 10),
    SONG("Cinematic Song", 6),
    ANIMATED_FILM("Animated Film", 16),
    TRAILER("Movie Trailer", 12),
    COMMERCIAL_VIDEO("Commercial Ad", 5),
    DOCUMENTARY("Documentary", 12)
}

enum class MayaviLanguageOption(val code: String, val displayName: String) {
    HINDI("hi", "Hindi (हिन्दी)"),
    ENGLISH("en", "English"),
    ODIA("or", "Odia (ଓଡ଼ିଆ)"),
    BENGALI("bn", "Bengali (Extensible)"),
    TAMIL("ta", "Tamil (Extensible)"),
    SPANISH("es", "Spanish (Extensible)")
}

/**
 * Unified 18-Stage One-Click Full Movie Production Pipeline.
 */
enum class MayaviPipelineStage(
    val index: Int,
    val displayName: String,
    val leadAgentId: String,
    val leadAgentName: String,
    val dependsOn: MayaviPipelineStage?,
    val requiresExternalMediaCompute: Boolean
) {
    USER_IDEA(1, "User Idea Intake", "agent_a4_film_director", "AI Film Director", null, false),
    STORY(2, "Story Architecture", "agent_a1_storyteller", "AI Storyteller", USER_IDEA, false),
    SCREENPLAY(3, "Screenplay Drafting", "agent_a2_screenwriter", "AI Screenwriter", STORY, false),
    CHARACTER_LOCK(4, "Character DNA Lock", "agent_c1_character_dna_mgr", "Character DNA Manager", SCREENPLAY, false),
    COSTUME_AND_STYLE(5, "Costume & Visual Style", "agent_b4_costume_designer", "AI Costume Designer", CHARACTER_LOCK, false),
    WORLDS_AND_LOCATIONS(6, "Worlds & Locations", "agent_b6_environment_artist", "AI Environment Artist", COSTUME_AND_STYLE, false),
    STORYBOARD(7, "Storyboard Blocking", "agent_b1_storyboard_artist", "AI Storyboard Artist", WORLDS_AND_LOCATIONS, false),
    CAMERA_AND_LIGHTING(8, "Camera & Lighting Plan", "agent_b7_cinematographer", "AI Cinematographer", STORYBOARD, false),
    SCENE_GENERATION(9, "AI Scene Generation", "agent_d1_text_to_video", "Text-to-Video Engine", CAMERA_AND_LIGHTING, true),
    DIALOGUE_AND_VOICE(10, "Dialogue & Voice Acting", "agent_e4_voice_artist", "AI Voice Artist", SCENE_GENERATION, true),
    LIP_SYNC(11, "Facial Lip-Sync Alignment", "agent_e8_lipsync_engineer", "AI Lip-Sync Engineer", DIALOGUE_AND_VOICE, true),
    MUSIC_AND_SOUND(12, "Music, Songs & Spatial SFX", "agent_e1_music_composer", "AI Music Composer", LIP_SYNC, true),
    VFX_AND_CGI(13, "VFX & CGI Compositing", "agent_f1_vfx_director", "AI VFX Director", MUSIC_AND_SOUND, true),
    EDITING(14, "Non-Linear Film Editing", "agent_f5_film_editor", "Film Editor", VFX_AND_CGI, false),
    COLOR_GRADING(15, "Cinematic Color Grading", "agent_f4_color_grading", "Color Grading Agent", EDITING, false),
    QUALITY_CONTROL(16, "10-Point Quality Control", "agent_f8_final_quality_controller", "Final Quality Controller", COLOR_GRADING, false),
    FINAL_RENDER(17, "Independent Master Render", "agent_d8_rendering_engine", "Rendering Engine", QUALITY_CONTROL, false),
    MP4_EXPORT(18, "MP4 Export & Integrity Check", "agent_d8_rendering_engine", "Rendering Engine", FINAL_RENDER, false)
}

data class MayaviCharacterDnaDraft(
    val name: String,
    val role: String,
    val facialIdentity: String,
    val facialProportions: String,
    val hairstyle: String,
    val skinAppearance: String,
    val bodyProportions: String,
    val costumeIdentity: String,
    val voiceIdentity: String,
    val ageAppearance: String,
    val personality: String,
    val continuityRules: String
)

data class MayaviQcCheckItem(
    val checkCode: String,
    val label: String,
    val passed: Boolean,
    val objectiveMetric: String,
    val honestyNote: String
)

data class MayaviActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String,
    val requiresOwnerApproval: Boolean = false
)

object Mayavi35Catalog {

    /**
     * All 46 Specialized Cinema AI Agents across Divisions A–F (7 + 8 + 7 + 8 + 8 + 8 = 46).
     */
    fun seedAll46Agents(nowMs: Long): List<MayaviCinemaAgentEntity> {
        fun a(
            id: String,
            div: MayaviAgentDivision,
            name: String,
            resp: String,
            engineNum: Int?,
            tier: String
        ) = MayaviCinemaAgentEntity(
            agentId = id,
            divisionCode = div.code,
            divisionName = div.displayName,
            agentName = name,
            responsibilitySummary = resp,
            linkedEngineNumber = engineNum,
            status = "READY",
            readinessTier = tier,
            tasksCompletedCount = 0,
            revisionsRequestedCount = 0,
            conflictsDetectedCount = 0,
            lastOutputSummary = "Initialized and awaiting AI CEO task assignment.",
            updatedAt = nowMs
        )

        return listOf(
            // A. CREATIVE INTELLIGENCE (7)
            a("agent_a1_storyteller", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Storyteller", "Narrative arc, emotional beats, and multi-act story architecture.", 2, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a2_screenwriter", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Screenwriter", "Hollywood/Bollywood scene-by-scene Fountain screenplay writing.", 3, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a3_dialogue_writer", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Dialogue Writer", "Hindi, English, Odia & multilingual dramatic dialogue crafting.", 4, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a4_film_director", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Film Director", "End-to-end directorial vision, pacing, and creative sign-off.", 1, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a5_creative_director", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Creative Director", "Tone, brand aesthetic, and cross-department creative cohesion.", 1, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a6_script_doctor", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Script Doctor", "Plot-hole detection, pacing polish, and script revision requests.", 3, "LOCAL_ENGINE_ACTIVE"),
            a("agent_a7_scene_planner", MayaviAgentDivision.CREATIVE_INTELLIGENCE, "AI Scene Planner", "Shot breakdown, scene dependencies, and production scheduling.", 8, "LOCAL_ENGINE_ACTIVE"),

            // B. VISUAL PRODUCTION (8)
            a("agent_b1_storyboard_artist", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Storyboard Artist", "Panel-by-panel visual framing and camera blocking sequences.", 9, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b2_character_designer", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Character Designer", "Hero, Heroine, Villain and ensemble visual character sheets.", 5, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b3_visual_artist", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Visual Artist", "Concept frames, key art, and cinema look-development.", 11, "HYBRID_GEMINI_READY"),
            a("agent_b4_costume_designer", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Costume Designer", "Period, regional, modern wardrobe sets and scene costume changes.", 5, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b5_background_designer", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Background Designer", "Location architecture, sets, and backdrop plates.", 7, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b6_environment_artist", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Environment Artist", "World-building atmosphere, weather, and volumetric environments.", 7, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b7_cinematographer", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Cinematographer", "Lens focal length, camera angles, dolly/crane movement directives.", 10, "LOCAL_ENGINE_ACTIVE"),
            a("agent_b8_lighting_director", MayaviAgentDivision.VISUAL_PRODUCTION, "AI Lighting Director", "Three-point, neon, golden-hour, and chiaroscuro lighting rigs.", 10, "LOCAL_ENGINE_ACTIVE"),

            // C. CHARACTER INTELLIGENCE (7)
            a("agent_c1_character_dna_mgr", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Character DNA Manager", "Master identity profiles, reference locks, and reusable DNA vault.", 5, "LOCAL_ENGINE_ACTIVE"),
            a("agent_c2_face_consistency", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Face Consistency Engine", "Facial geometry and multi-angle reference anchor tracking.", 6, "REQUIRES_EXTERNAL_API"),
            a("agent_c3_costume_consistency", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Costume Consistency Engine", "Scene-to-scene wardrobe lock and justified change verification.", 6, "LOCAL_ENGINE_ACTIVE"),
            a("agent_c4_body_consistency", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Body Consistency Engine", "Height, build, posture, and silhouette continuity tracking.", 6, "LOCAL_ENGINE_ACTIVE"),
            a("agent_c5_voice_identity", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Character Voice Identity", "Per-character vocal timbre, accent, pitch, and consent guard.", 13, "LOCAL_ENGINE_ACTIVE"),
            a("agent_c6_emotion_controller", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Character Emotion Controller", "Scene emotional arcs, micro-expression cues, and acting direction.", 13, "LOCAL_ENGINE_ACTIVE"),
            a("agent_c7_continuity_checker", MayaviAgentDivision.CHARACTER_INTELLIGENCE, "Character Continuity Checker", "Detects visual, prop, injury, and wardrobe conflicts across scenes.", 18, "LOCAL_ENGINE_ACTIVE"),

            // D. VIDEO PRODUCTION (8)
            a("agent_d1_text_to_video", MayaviAgentDivision.VIDEO_PRODUCTION, "Text-to-Video Engine", "Prompt-to-motion synthesis via independent/authorized video gateway.", 12, "REQUIRES_PAID_GPU"),
            a("agent_d2_image_to_video", MayaviAgentDivision.VIDEO_PRODUCTION, "Image-to-Video Engine", "Animates approved keyframe plates while preserving character DNA.", 12, "REQUIRES_PAID_GPU"),
            a("agent_d3_scene_generation", MayaviAgentDivision.VIDEO_PRODUCTION, "Scene Generation Engine", "Compiles multi-shot scene manifests and asset dependencies.", 8, "LOCAL_ENGINE_ACTIVE"),
            a("agent_d4_camera_motion", MayaviAgentDivision.VIDEO_PRODUCTION, "Camera Motion Engine", "6-DoF sensor trajectories, pans, tracking shots, and stabilization.", 10, "LOCAL_ENGINE_ACTIVE"),
            a("agent_d5_background_replacement", MayaviAgentDivision.VIDEO_PRODUCTION, "Background Replacement Engine", "Foreground matte separation and virtual production backdrop swap.", 17, "REQUIRES_PAID_GPU"),
            a("agent_d6_video_editing", MayaviAgentDivision.VIDEO_PRODUCTION, "Video Editing Engine", "Multi-track non-linear cuts, J/L-cuts, and cinematic transitions.", 19, "LOCAL_ENGINE_ACTIVE"),
            a("agent_d7_video_enhancement", MayaviAgentDivision.VIDEO_PRODUCTION, "Video Enhancement Engine", "Super-resolution, denoise, and frame interpolation pipeline contract.", 20, "REQUIRES_PAID_GPU"),
            a("agent_d8_rendering_engine", MayaviAgentDivision.VIDEO_PRODUCTION, "Rendering Engine", "FFmpeg/Media3 master assembly, codec verification, and MP4 export.", 20, "LOCAL_ENGINE_ACTIVE"),

            // E. AUDIO PRODUCTION (8)
            a("agent_e1_music_composer", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Music Composer", "Original orchestral, Bollywood, folk, and synth background scores.", 15, "REQUIRES_EXTERNAL_API"),
            a("agent_e2_music_director", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Music Director", "Character motifs, song choreography pacing, and cue sheets.", 15, "LOCAL_ENGINE_ACTIVE"),
            a("agent_e3_singer", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Singer", "Playback vocal tracks in Hindi, English, and Odia (authorized engines).", 15, "REQUIRES_EXTERNAL_API"),
            a("agent_e4_voice_artist", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Voice Artist", "Expressive multilingual character dialogue synthesis.", 13, "REQUIRES_EXTERNAL_API"),
            a("agent_e5_dialogue_director", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Dialogue Director", "Line timing, pauses, emotional intensity, and pronunciation notes.", 13, "LOCAL_ENGINE_ACTIVE"),
            a("agent_e6_sound_designer", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Sound Designer", "Foley, cinematic impacts, ambience, and spatial SFX layers.", 16, "LOCAL_ENGINE_ACTIVE"),
            a("agent_e7_sound_mixing", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Sound Mixing Engineer", "8-track loudness normalization (-14 LUFS) and anti-clipping checks.", 16, "LOCAL_ENGINE_ACTIVE"),
            a("agent_e8_lipsync_engineer", MayaviAgentDivision.AUDIO_PRODUCTION, "AI Lip-Sync Engineer", "Phoneme-to-viseme alignment and facial speech sync verification.", 14, "REQUIRES_EXTERNAL_API"),

            // F. CINEMA POST-PRODUCTION (8)
            a("agent_f1_vfx_director", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "AI VFX Director", "Particle sims, magic/Mayavi effects, explosions, and shot supervision.", 17, "LOCAL_ENGINE_ACTIVE"),
            a("agent_f2_cgi_production", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "CGI Production Agent", "3D asset placement, camera tracking, and Blender/USD handoff specs.", 17, "REQUIRES_PAID_GPU"),
            a("agent_f3_animation_agent", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Animation Agent", "2D/3D stylized character animation and keyframe interpolation.", 17, "REQUIRES_PAID_GPU"),
            a("agent_f4_color_grading", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Color Grading Agent", "3D LUT pipelines, ARRI/Kodak film emulation, and exposure matching.", 19, "LOCAL_ENGINE_ACTIVE"),
            a("agent_f5_film_editor", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Film Editor", "Narrative assembly, rhythm cutting, and director's cut versioning.", 19, "LOCAL_ENGINE_ACTIVE"),
            a("agent_f6_trailer_creator", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Trailer Creator", "High-impact 60-second teaser/trailer beat selection and pacing.", 19, "LOCAL_ENGINE_ACTIVE"),
            a("agent_f7_subtitle_generator", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Subtitle Generator", "Timecoded SRT/WebVTT multilingual subtitles and sync alignment.", 19, "LOCAL_ENGINE_ACTIVE"),
            a("agent_f8_final_quality_controller", MayaviAgentDivision.CINEMA_POST_PRODUCTION, "Final Quality Controller", "10-point objective QC audit across video, audio, continuity & export.", 18, "LOCAL_ENGINE_ACTIVE")
        )
    }

    /**
     * 9 Independent Video Software Modules + 4 BVM Roadmap Research Modules.
     */
    fun seedVideoSoftwareModules(nowMs: Long): List<MayaviVideoSoftwareModuleEntity> {
        fun m(
            id: String,
            code: String,
            name: String,
            cat: String,
            summary: String,
            status: String,
            metric: String
        ) = MayaviVideoSoftwareModuleEntity(
            moduleId = id,
            moduleCode = code,
            displayName = name,
            category = cat,
            architectureSummary = summary,
            implementationStatus = status,
            objectiveMetricLabel = metric,
            requiresCommercialApi = false,
            isProprietaryModelTrained = false,
            isProprietaryModelDeployed = false,
            updatedAt = nowMs
        )

        return listOf(
            m("sw_01_inference_gw", "SW-01", "Video Inference Gateway", "INDEPENDENT_SOFTWARE", "HTTPS async job contract routing open-weight or self-hosted video workers with zero mandatory commercial API lock-in.", "LOCAL_CONTRACT_READY", "Async JSON contract verified; 0 paid GPUs attached"),
            m("sw_02_model_adapter", "SW-02", "Model Adapter Architecture", "INDEPENDENT_SOFTWARE", "Pluggable adapter interface supporting open-weight DiT checkpoints, LoRA style adapters, and future BVM weights.", "LOCAL_CONTRACT_READY", "Adapter registry ready (open-weight & BVM slots)"),
            m("sw_03_gpu_scheduler", "SW-03", "GPU Job Scheduler", "INDEPENDENT_SOFTWARE", "Priority queue with VRAM budget caps, retry backoff, and mandatory Owner approval before any paid GPU spend.", "ARCHITECTURE_DESIGNED", "Queue policy ready; requires external H100/A100 cluster"),
            m("sw_04_render_pipeline", "SW-04", "Video Rendering Pipeline", "INDEPENDENT_SOFTWARE", "Deterministic frame-graph compositor connecting Engine 19/20 timeline edits, LUTs, audio stems, and subtitle tracks.", "LOCAL_CONTRACT_READY", "1080p/4K Media3/Codec pipeline spec active"),
            m("sw_05_ffmpeg_integration", "SW-05", "FFmpeg Command & Filter Integration", "INDEPENDENT_SOFTWARE", "Structured FFmpeg filtergraph builder for muxing H.264/HEVC video, AAC 48kHz audio, LUTs, and burned/soft SRT tracks.", "LOCAL_CONTRACT_READY", "Filtergraph compiler verified; native binary optional"),
            m("sw_06_scene_compositor", "SW-06", "Scene Composition Engine", "INDEPENDENT_SOFTWARE", "Layered background, character matte, VFX overlay, and camera motion transform graph.", "LOCAL_CONTRACT_READY", "Multi-layer composition graph validated locally"),
            m("sw_07_media_asset_mgr", "SW-07", "Media Asset Manager", "INDEPENDENT_SOFTWARE", "Content-hashed local/cloud asset vault with provenance, checksums, and non-destructive clip versioning.", "LOCAL_CONTRACT_READY", "Backed by Room v22 + Phase 23 VideoAssetVault"),
            m("sw_08_video_export_mgr", "SW-08", "Video Export Manager", "INDEPENDENT_SOFTWARE", "MP4 container validator verifying moov/ftyp atoms, resolution, FPS, audio sync, and non-zero stream integrity.", "LOCAL_CONTRACT_READY", "MP4 integrity verifier active"),
            m("sw_09_model_perf_monitor", "SW-09", "Model Performance Monitor", "INDEPENDENT_SOFTWARE", "Tracks latency, FPS, VRAM peak, FVD/VBench temporal coherence, and cost-per-rendered-second.", "LOCAL_CONTRACT_READY", "Telemetry collectors ready; awaiting live GPU runs"),
            m("bvm_01_open_weight", "BVM-01", "BVM Open-Weight Diffusion & Spatiotemporal Attention", "BVM_ROADMAP", "Evaluates Apache-2.0/MIT 3D-VAE + Spatiotemporal DiT video architectures for Hindi/English/Odia cinematic storytelling.", "ARCHITECTURE_DESIGNED", "Research spec ready — NOT TRAINED / NOT DEPLOYED"),
            m("bvm_02_motion_coherence", "BVM-02", "BVM Motion Consistency & Temporal Coherence", "BVM_ROADMAP", "Benchmarks optical-flow smoothness, camera-trajectory adherence, and multi-second subject identity stability.", "REQUIRES_PAID_GPU", "0 live GPU benchmark hours executed"),
            m("bvm_03_licensed_datasets", "BVM-03", "BVM Licensed Video Datasets & Provenance", "BVM_ROADMAP", "Strict commercial dataset licensing & creator consent registry — zero unlicensed web scraping.", "REQUIRES_LICENSED_DATASET", "0 licensed TB ingested"),
            m("bvm_04_gpu_infra", "BVM-04", "BVM Multi-GPU Training Infrastructure", "BVM_ROADMAP", "Distributed multi-node H100/A100 training topology, checkpoint recovery, and Owner-capped training budgets.", "REQUIRES_PAID_GPU", "0 paid GPUs provisioned")
        )
    }
}
