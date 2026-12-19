package com.example.studio39

import com.example.data.local.Phase39StudioDepartmentEntity
import com.example.data.local.Phase39VideoPipelineStageEntity

enum class StudioOperatingMode(val code: String, val displayName: String, val summary: String) {
    MANUAL(
        code = "MANUAL",
        displayName = "Manual Control",
        summary = "Owner controls every filmmaking stage step-by-step."
    ),
    SUPERVISED(
        code = "SUPERVISED",
        displayName = "Supervised Studio",
        summary = "AI Agents execute production workflows and request Owner approval at key milestones."
    ),
    AUTONOMOUS(
        code = "AUTONOMOUS",
        displayName = "Autonomous AI CEO",
        summary = "BIKASH AI CEO coordinates approved studio pipelines within configured permissions and budgets."
    )
}

enum class CinemaDivision(val code: String, val displayName: String) {
    CREATIVE("CREATIVE", "Creative Division"),
    VISUAL("VISUAL", "Visual Division"),
    CINEMATOGRAPHY("CINEMATOGRAPHY", "Cinematography Division"),
    CHARACTER("CHARACTER", "Character Consistency Division"),
    VIDEO("VIDEO", "Video Generation Division"),
    AUDIO("AUDIO", "Music & Audio Division"),
    POST_PRODUCTION("POST_PRODUCTION", "Post-Production & VFX"),
    PRODUCTION("PRODUCTION", "Production & Quality Ops")
}

enum class MoviePipelineStage39(val index: Int, val label: String, val requiresExternalGpuOrApi: Boolean) {
    USER_IDEA(1, "1. User Idea Intake", false),
    AI_CEO_PLAN(2, "2. BIKASH AI CEO Master Plan", false),
    STORY_SCREENPLAY(3, "3. Story & Screenplay", false),
    CHARACTER_DNA(4, "4. Character DNA Creation", false),
    COSTUME_LOCATION(5, "5. Costume & Location Design", false),
    STORYBOARD(6, "6. Storyboard Generation", false),
    CINEMATIC_VIDEO(7, "7. Cinematic Video Generation", true),
    DIALOGUE_VOICE(8, "8. Dialogue & Voice Synthesis", true),
    MUSIC_SONGS(9, "9. Original Music & Songs", true),
    VFX_ANIMATION(10, "10. VFX & CGI Animation", true),
    FILM_EDITING(11, "11. Film Editing & Assembly", false),
    COLOR_GRADING(12, "12. Cinematic Color Grading", false),
    QUALITY_CONTROL(13, "13. 8-Point Automatic QC Gate", false),
    FINAL_RENDER(14, "14. Final Movie Render", true),
    MP4_EXPORT(15, "15. Verified MP4 Export", true)
}

enum class OwnerAuthorityGate39(val code: String, val displayName: String, val defaultImpact: String) {
    PAID_API_USAGE("PAID_API_USAGE", "Paid API Usage", "Prevents unauthorized paid calls to Veo, Runway, Luma, Seedance, ElevenLabs, or Suno."),
    GPU_SPENDING("GPU_SPENDING", "GPU Cluster Spending", "Requires Owner budget authorization before provisioning cloud H100/A100 GPUs."),
    EXTERNAL_PURCHASES("EXTERNAL_PURCHASES", "External Purchases", "Blocks any paid software, asset pack, or vendor subscription purchase."),
    PUBLIC_FILM_PUBLISHING("PUBLIC_FILM_PUBLISHING", "Public Film Publishing", "Requires Owner sign-off before releasing any movie or trailer to public channels."),
    COMMERCIAL_LICENSING("COMMERCIAL_LICENSING", "Commercial Licensing", "Verifies open-weight, music, voice, and footage rights before commercial use."),
    LEGAL_AGREEMENTS("LEGAL_AGREEMENTS", "Legal Agreements", "Locks partnership terms and revenue-sharing contracts behind Bikash Kumar Naik signature."),
    PRODUCTION_DEPLOYMENT("PRODUCTION_DEPLOYMENT", "Production Deployment", "Requires passing automated tests + Owner approval before shipping upgrades."),
    DESTRUCTIVE_OPERATIONS("DESTRUCTIVE_OPERATIONS", "Destructive Operations", "Prevents accidental deletion of projects, master timelines, or audit history.")
}

data class UnifiedStudioModuleCard(
    val moduleNumber: Int,
    val title: String,
    val subtitle: String,
    val routeKey: String,
    val statusBadge: String
)

data class Phase39MovieRequest(
    val movieTitle: String,
    val movieIdea: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val visualStyle: String,
    val targetAudience: String,
    val characterReferencesSummary: String,
    val preferredQuality: String,
    val studioStyle: String = "BOLLYWOOD_HOLLYWOOD_HYBRID",
    val operatingMode: StudioOperatingMode = StudioOperatingMode.SUPERVISED
)

object Phase39Catalog {

    const val HONESTY_CHARTER_BANNER =
        "Honesty Guarantee: BIKASH AI CEO orchestrates all 8 divisions, 41 specialist roles, 15-stage plans, Character DNA & 8-point QC locally. Live AI Video/Voice/Music rendering & real MP4 export require connected GPU workers or authorized backend API keys (never faked)."

    fun buildUnified15StudioModules(): List<UnifiedStudioModuleCard> = listOf(
        UnifiedStudioModuleCard(1, "Supreme AI CEO Control Room", "Central studio brain, task routing & company governance", "AI_CEO", "ACTIVE"),
        UnifiedStudioModuleCard(2, "One-Click Movie Studio", "15-stage Hollywood + Bollywood movie orchestrator", "ONE_CLICK_39", "ACTIVE"),
        UnifiedStudioModuleCard(3, "Story Intelligence Studio", "Logline, 3-act structure, Hindi/English/Odia screenplay", "STORY", "ACTIVE"),
        UnifiedStudioModuleCard(4, "Character DNA Studio", "9-attribute identity lock & reference conditioning", "CHARACTER_DNA", "ACTIVE"),
        UnifiedStudioModuleCard(5, "Costume Studio", "Scene-by-scene wardrobe & continuity timeline", "COSTUME", "ACTIVE"),
        UnifiedStudioModuleCard(6, "Storyboard Studio", "Shot panels, framing diagrams & visual continuity", "STORYBOARD", "ACTIVE"),
        UnifiedStudioModuleCard(7, "Cinematography Studio", "Camera motion, lighting, lens & shot design", "CINEMATOGRAPHY", "ACTIVE"),
        UnifiedStudioModuleCard(8, "AI Video Generation Studio", "Model adapters, GPU queue & verified video vault", "VIDEO", "API/GPU NEEDED"),
        UnifiedStudioModuleCard(9, "Music and Audio Studio", "Original songs, BGM, dialogue, SFX & lip-sync", "AUDIO", "API/GPU NEEDED"),
        UnifiedStudioModuleCard(10, "VFX Studio", "CGI assets, composite layers & Blender/SAM 2 plan", "VFX", "LOCAL + WORKER"),
        UnifiedStudioModuleCard(11, "Professional Film Editor", "Multi-track NLE timeline, cuts & color grading", "EDITOR", "ACTIVE"),
        UnifiedStudioModuleCard(12, "Rendering Center", "FFmpeg/Media3 render pipeline & MP4 verification", "RENDER", "LOCAL + MEDIA"),
        UnifiedStudioModuleCard(13, "Production Quality Center", "8-point automated scene QC & revision gate", "QC_39", "ACTIVE"),
        UnifiedStudioModuleCard(14, "AI Research Laboratory", "Mayavi Digital Intel, Open Models & Self-Evolving Lab", "RESEARCH_LAB", "ACTIVE"),
        UnifiedStudioModuleCard(15, "Owner Approval Center", "8 mandatory governance gates for Bikash Kumar Naik", "APPROVALS_39", "LOCKED SAFE")
    )

    fun buildAll41DepartmentRoles(nowMs: Long): List<Phase39StudioDepartmentEntity> {
        val raw = listOf(
            // CREATIVE (5)
            Triple(CinemaDivision.CREATIVE, "Story Writer", "Crafts original Hollywood & Bollywood cinema arcs, plot twists, and emotional themes." to "STORY"),
            Triple(CinemaDivision.CREATIVE, "Screenwriter", "Formats industry-standard scene headings, beat sheets, and action blocks." to "STORY"),
            Triple(CinemaDivision.CREATIVE, "Dialogue Writer", "Writes natural Hindi, English, and Odia cinematic dialogues with subtext." to "AUDIO"),
            Triple(CinemaDivision.CREATIVE, "Film Director", "Directs pacing, performances, camera blocking, and dramatic rhythm." to "AI_CEO"),
            Triple(CinemaDivision.CREATIVE, "Creative Director", "Guards overall artistic tone, visual language, and audience appeal." to "ONE_CLICK_39"),

            // VISUAL (6)
            Triple(CinemaDivision.VISUAL, "Storyboard Artist", "Translates every screenplay beat into ordered visual shot panels." to "STORYBOARD"),
            Triple(CinemaDivision.VISUAL, "Character Designer", "Designs memorable lead, supporting, and antagonist visual silhouettes." to "CHARACTER_DNA"),
            Triple(CinemaDivision.VISUAL, "Visual Artist", "Creates concept frames, lighting mood boards, and keyframe prompts." to "VIDEO"),
            Triple(CinemaDivision.VISUAL, "Costume Designer", "Plans period, Bollywood, and Hollywood wardrobes per scene." to "COSTUME"),
            Triple(CinemaDivision.VISUAL, "Background Designer", "Designs environmental depth, set dressing, and architectural tone." to "STORYBOARD"),
            Triple(CinemaDivision.VISUAL, "Location Designer", "Plans real-world & fantasy cinema locations with weather/time continuity." to "STORYBOARD"),

            // CINEMATOGRAPHY (4)
            Triple(CinemaDivision.CINEMATOGRAPHY, "Camera Director", "Directs dolly, crane, Steadicam, drone, and handheld camera trajectories." to "CINEMATOGRAPHY"),
            Triple(CinemaDivision.CINEMATOGRAPHY, "Lighting Director", "Designs key/fill/rim ratios, golden hour, neon noir, and studio lighting." to "CINEMATOGRAPHY"),
            Triple(CinemaDivision.CINEMATOGRAPHY, "Lens Specialist", "Selects anamorphic 2.39:1, 35mm/50mm/85mm focal lengths and depth of field." to "CINEMATOGRAPHY"),
            Triple(CinemaDivision.CINEMATOGRAPHY, "Shot Designer", "Combines blocking, composition rules, and transitions for every shot." to "CINEMATOGRAPHY"),

            // CHARACTER (5)
            Triple(CinemaDivision.CHARACTER, "Character DNA Architect", "Maintains master 9-attribute identity records for every film character." to "CHARACTER_DNA"),
            Triple(CinemaDivision.CHARACTER, "Face Consistency Lead", "Enforces facial feature alignment and reference-image conditioning." to "CHARACTER_DNA"),
            Triple(CinemaDivision.CHARACTER, "Costume Consistency Lead", "Detects wardrobe drift across consecutive and flashback scenes." to "COSTUME"),
            Triple(CinemaDivision.CHARACTER, "Voice Identity Director", "Binds consistent vocal timbre, pitch, and consent per character." to "AUDIO"),
            Triple(CinemaDivision.CHARACTER, "Emotion & Continuity Agent", "Tracks psychological state, injuries, props, and relationship continuity." to "QC_39"),

            // VIDEO (6)
            Triple(CinemaDivision.VIDEO, "Text-to-Video Specialist", "Compiles structured motion prompts for verified video model adapters." to "VIDEO"),
            Triple(CinemaDivision.VIDEO, "Image-to-Video Specialist", "Animates approved storyboard keyframes with camera motion anchors." to "VIDEO"),
            Triple(CinemaDivision.VIDEO, "Scene Generation Coordinator", "Queues multi-shot scene batches with retries and failure recovery." to "VIDEO"),
            Triple(CinemaDivision.VIDEO, "Camera Motion Engineer", "Translates cinematography vectors into model-supported motion controls." to "CINEMATOGRAPHY"),
            Triple(CinemaDivision.VIDEO, "Background Replacement Lead", "Coordinates clean matte extraction and environment compositing." to "VFX"),
            Triple(CinemaDivision.VIDEO, "Video Editing Specialist", "Trims raw takes into paced assembly cuts inside the timeline." to "EDITOR"),

            // AUDIO (7)
            Triple(CinemaDivision.AUDIO, "Music Director", "Plans Bollywood songs, orchestral themes, and motif reprises." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Composer", "Designs tempo, scale, instrumentation, and dramatic cue sheets." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Singer Agent", "Coordinates lyric phrasing, vocal melodies, and licensed vocal synthesis." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Voice Artist Director", "Directs multilingual dialogue performances with strict voice consent." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Sound Designer", "Layers Foley, ambient atmosphere, impacts, and spatial cinema SFX." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Dialogue Director", "Balances clarity, pacing, emotional intensity, and noise floor." to "AUDIO"),
            Triple(CinemaDivision.AUDIO, "Lip-Sync Engineer", "Aligns dialogue phonemes with facial visemes and detects sync drift." to "AUDIO"),

            // POST-PRODUCTION (6)
            Triple(CinemaDivision.POST_PRODUCTION, "VFX Director", "Supervises CGI shots, particle physics, and compositing continuity." to "VFX"),
            Triple(CinemaDivision.POST_PRODUCTION, "CGI Artist", "Prepares 3D assets and headless Blender render job manifests." to "VFX"),
            Triple(CinemaDivision.POST_PRODUCTION, "Animation Director", "Oversees motion keyframes, stylization, and character animation flow." to "VFX"),
            Triple(CinemaDivision.POST_PRODUCTION, "Film Editor", "Executes rough cut, fine cut, pacing rhythm, and multi-track assembly." to "EDITOR"),
            Triple(CinemaDivision.POST_PRODUCTION, "Color Grading Artist", "Applies Hollywood/Bollywood cinema LUTs and scene-to-scene color match." to "EDITOR"),
            Triple(CinemaDivision.POST_PRODUCTION, "Trailer Creator", "Selects peak emotional/action beats for theatrical teasers & trailers." to "EDITOR"),

            // PRODUCTION (5)
            Triple(CinemaDivision.PRODUCTION, "Production Manager", "Tracks all 15 pipeline stages, dependencies, and delivery milestones." to "ONE_CLICK_39"),
            Triple(CinemaDivision.PRODUCTION, "Scheduling Agent", "Schedules WorkManager jobs, retries, and department handoffs." to "AI_CEO"),
            Triple(CinemaDivision.PRODUCTION, "Asset Manager", "Catalogs verified clips, audio stems, storyboards, and version backups." to "RENDER"),
            Triple(CinemaDivision.PRODUCTION, "Budget Manager", "Tracks real cost caps and escalates paid API/GPU spend to Owner." to "APPROVALS_39"),
            Triple(CinemaDivision.PRODUCTION, "Quality Director", "Enforces 8-point scene QC before any scene can be marked approved." to "QC_39")
        )

        return raw.mapIndexed { idx, (division, title, detailAndRoute) ->
            Phase39StudioDepartmentEntity(
                roleId = "role39_${String.format("%02d", idx + 1)}_${division.code.lowercase()}",
                divisionCode = division.code,
                divisionName = division.displayName,
                roleTitle = title,
                responsibilitySummary = detailAndRoute.first,
                styleSpecialization = "Hollywood & Bollywood Cinema",
                linkedStudioRouteKey = detailAndRoute.second,
                status = "READY",
                tasksCompletedCount = 0,
                qualityScorePercent = 96,
                updatedAt = nowMs - idx
            )
        }
    }

    fun buildAutonomousVideoPipelineStages(nowMs: Long): List<Phase39VideoPipelineStageEntity> = listOf(
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_01_adapter",
            orderIndex = 1,
            componentName = "Model Adapter Architecture",
            layerCategory = "ORCHESTRATION_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Supports authorized APIs (Veo, Runway, Luma, Seedance) & Apache-2.0 open weights (Wan 2.1, Mochi 1).",
            gpuOrApiRequirement = "Adapter interfaces built locally; live inference requires connected backend key or GPU endpoint.",
            honestyStatusDetail = "Clean Kotlin adapter registry ready; zero fake/mocked provider responses.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_02_gateway",
            orderIndex = 2,
            componentName = "GPU Inference Gateway",
            layerCategory = "BACKEND_GPU_LAYER",
            operationalReadiness = "EXTERNAL_GPU_OR_API_REQUIRED",
            licenseAndComplianceNote = "HTTPS-only TLS gateway with server-side secret storage and Owner spend approval.",
            gpuOrApiRequirement = "Requires cloud GPU worker (24GB–80GB VRAM: L40S / A100 / H100) or authorized partner API.",
            honestyStatusDetail = "NOT PROVISIONED YET — Gateway client & security boundary verified locally.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_03_queue",
            orderIndex = 3,
            componentName = "Video Job Queue & Retry Engine",
            layerCategory = "ORCHESTRATION_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Room-persisted deduplicated queue with WorkManager backoff & pause/resume.",
            gpuOrApiRequirement = "Runs locally on Android; dispatches to remote GPU/API once configured.",
            honestyStatusDetail = "Verified across Phase 23 & Phase 25 regression tests.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_04_scene_gen",
            orderIndex = 4,
            componentName = "Scene Generator",
            layerCategory = "BACKEND_GPU_LAYER",
            operationalReadiness = "EXTERNAL_GPU_OR_API_REQUIRED",
            licenseAndComplianceNote = "Conditions shots with Character DNA references & cinematography specs.",
            gpuOrApiRequirement = "Requires live video diffusion model (Wan 2.1 / Mochi 1 / Veo / Runway / Seedance).",
            honestyStatusDetail = "Compiles shot manifests locally; real video frame synthesis awaits GPU/API.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_05_compositor",
            orderIndex = 5,
            componentName = "Video Compositor & VFX Bridge",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Isolated CLI boundary for Blender (GPLv3) + SAM 2 (Apache-2.0) + Media3 overlays.",
            gpuOrApiRequirement = "Local 2D compositing ready; 3D CGI requires desktop/server Blender worker.",
            honestyStatusDetail = "Layer graph & FFmpeg filtergraph builder verified locally.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_06_ffmpeg",
            orderIndex = 6,
            componentName = "FFmpeg & Media3 Rendering Engine",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Android Media3 Transformer + FFmpeg command planner; zero DCL.",
            gpuOrApiRequirement = "Runs on Android hardware codecs once real input video/audio media files exist.",
            honestyStatusDetail = "Real container validation rejects fake or empty MP4 files.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_07_timeline",
            orderIndex = 7,
            componentName = "Multi-Track Timeline Editor",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Room-backed video, dialogue, music, SFX, VFX & subtitle tracks with versioning.",
            gpuOrApiRequirement = "100% operational locally inside BIKASH AI STUDIO.",
            honestyStatusDetail = "Auto-save, clip ordering, and non-destructive cut history active.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_08_audio_sync",
            orderIndex = 8,
            componentName = "Audio Synchronization & Lip-Sync",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "EXTERNAL_GPU_OR_API_REQUIRED",
            licenseAndComplianceNote = "Requires signed speaker voice consent + licensed music/TTS (Kokoro/ElevenLabs/MuseTalk).",
            gpuOrApiRequirement = "Timeline sync math runs locally; neural TTS/lip-sync requires GPU/API worker.",
            honestyStatusDetail = "Consent & timing verifier active; live neural synthesis awaits backend.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_09_subtitles",
            orderIndex = 9,
            componentName = "Multilingual Subtitle Engine (Hindi/English/Odia)",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Generates standards-compliant SRT cues synchronized to dialogue timeline.",
            gpuOrApiRequirement = "Runs locally; optional Whisper Large v3 Turbo (MIT) for audio alignment.",
            honestyStatusDetail = "Active locally for Hindi, English, and Odia scripts.",
            updatedAt = nowMs
        ),
        Phase39VideoPipelineStageEntity(
            stageId = "vp39_10_mp4_export",
            orderIndex = 10,
            componentName = "Verified MP4 Export & QC Seal",
            layerCategory = "MEDIA_SOFTWARE_LAYER",
            operationalReadiness = "LOCAL_SOFTWARE_READY",
            licenseAndComplianceNote = "Enforces real MP4 container verification & Owner approval before public publishing.",
            gpuOrApiRequirement = "Exports real MP4 when real rendered video/audio clips are present.",
            honestyStatusDetail = "Blocks fake MP4 export when source clips are missing; never fabricates output.",
            updatedAt = nowMs
        )
    )
}
