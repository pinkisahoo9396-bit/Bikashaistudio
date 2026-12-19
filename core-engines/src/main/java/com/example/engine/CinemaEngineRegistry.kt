package com.example.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.EnumMap

/**
 * Implementation readiness state for each Phase 12 cinematic engine.
 */
enum class EngineStatus(
    val displayLabel: String,
    val isOperational: Boolean
) {
    IMPLEMENTED("Implemented", true),
    UI_ONLY("UI Only", false),
    API_NOT_CONFIGURED("API Not Configured", false),
    NOT_IMPLEMENTED("Not Implemented", false)
}

/**
 * Canonical Phase 12 enum defining all 20 cinematic engines in BIKASH AI STUDIO.
 */
enum class CinemaEngine(
    val engineNumber: Int,
    val displayName: String,
    val category: String,
    val pipelinePhase: String,
    val defaultStatus: EngineStatus,
    val summary: String
) {
    SUPREME_DIRECTOR_AI(
        engineNumber = 1,
        displayName = "Supreme Director AI",
        category = "Directorial Intelligence",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Coordinates concept analysis, DAG orchestration, creative approvals, and director recommendations."
    ),
    STORY_INTELLIGENCE_AI(
        engineNumber = 2,
        displayName = "Story Intelligence AI",
        category = "Narrative Architecture",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Generates structured 4-phase narratives, loglines, themes, and tension curves."
    ),
    SCREENPLAY_AI(
        engineNumber = 3,
        displayName = "Screenplay AI",
        category = "Scriptwriting",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Creates and versions sluglines, action blocks, diffs, and Script-to-Cinema drafts."
    ),
    DIALOGUE_AI(
        engineNumber = 4,
        displayName = "Dialogue AI",
        category = "Scriptwriting",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Synthesizes multilingual dialogues with emotional subtext and delivery cues."
    ),
    CHARACTER_DNA_ENGINE(
        engineNumber = 5,
        displayName = "Character DNA Engine",
        category = "Character Architecture",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Stores character traits, wardrobe, psychology specs, and reference imagery in Room & Firestore."
    ),
    CHARACTER_CONSISTENCY_AI(
        engineNumber = 6,
        displayName = "Character Consistency AI",
        category = "Visual Continuity",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Injects character DNA prompt anchors and routes to reference-image capable providers."
    ),
    WORLD_BUILDING_ENGINE(
        engineNumber = 7,
        displayName = "World Building Engine",
        category = "World & Lore",
        pipelinePhase = "Pre-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Manages locations, architecture, weather, lore, and cross-scene visual anchors."
    ),
    SCENE_GENERATOR(
        engineNumber = 8,
        displayName = "Scene Generator",
        category = "Pre-Production",
        pipelinePhase = "Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Builds scene sequences with approval gates, revision diffs, and version rollback."
    ),
    STORYBOARD_ENGINE(
        engineNumber = 9,
        displayName = "Storyboard Engine",
        category = "Visual Planning",
        pipelinePhase = "Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Plans shot framing, lens specs, camera movement, lighting, and pacing."
    ),
    CINEMATOGRAPHY_ENGINE(
        engineNumber = 10,
        displayName = "Cinematography Engine",
        category = "Cinematography",
        pipelinePhase = "Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Controls focal length, aperture, aspect ratio, key/fill lighting ratios, and Kelvin presets."
    ),
    AI_IMAGE_GENERATOR(
        engineNumber = 11,
        displayName = "AI Image Generator",
        category = "Asset Diffusion",
        pipelinePhase = "Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Generates keyframe images via Gemini Image Services with local raster fallback."
    ),
    AI_VIDEO_GENERATOR(
        engineNumber = 12,
        displayName = "AI Video Generator",
        category = "Video Synthesis",
        pipelinePhase = "Production",
        defaultStatus = EngineStatus.API_NOT_CONFIGURED,
        summary = "Requires verified HTTPS backend credentials for Veo/Seedance/Runway/Luma cloud video synthesis."
    ),
    VOICE_GENERATOR(
        engineNumber = 13,
        displayName = "Voice Generator",
        category = "Audio Post",
        pipelinePhase = "Post-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Synthesizes local Android TextToSpeech dialogue tracks with cloud cloning adapter."
    ),
    LIP_SYNC_ENGINE(
        engineNumber = 14,
        displayName = "Lip Sync Engine",
        category = "Visual Synchronization",
        pipelinePhase = "Post-Production",
        defaultStatus = EngineStatus.API_NOT_CONFIGURED,
        summary = "Provides phoneme viseme cues; requires external SadTalker/Wav2Lip cloud GPU inference backend."
    ),
    MUSIC_COMPOSER(
        engineNumber = 15,
        displayName = "Music Composer",
        category = "Soundtrack",
        pipelinePhase = "Post-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Synthesizes 14-category procedural WAV scores, 9 BGM themes, character motifs, and transitions; cloud APIs (Suno/Udio) require proxy setup."
    ),
    SOUND_DESIGN(
        engineNumber = 16,
        displayName = "Sound Design",
        category = "Soundtrack",
        pipelinePhase = "Post-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Generates 17 SFX categories, 13 environmental ambience beds, 9 action cues, 8-track mixing, QC, and WAV/M4A export."
    ),
    VFX_ENGINE(
        engineNumber = 17,
        displayName = "VFX Engine",
        category = "Post-Production",
        pipelinePhase = "Post-Production",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Applies color grading matrices, exposure adjustments, and VFX overlays on timeline clips."
    ),
    CONTINUITY_ENGINE(
        engineNumber = 18,
        displayName = "Continuity Engine",
        category = "Quality Control",
        pipelinePhase = "Quality & Assembly",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Executes 12-dimension consecutive-scene continuity audits with persisted resolutions."
    ),
    AUTOMATIC_FILM_EDITOR(
        engineNumber = 19,
        displayName = "Automatic Film Editor",
        category = "Timeline Assembly",
        pipelinePhase = "Quality & Assembly",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Assembles 9-track timelines from scenes and media assets with missing-media verification."
    ),
    CINEMA_RENDERING_ENGINE(
        engineNumber = 20,
        displayName = "Cinema Rendering Engine",
        category = "Post-Production",
        pipelinePhase = "Mastering",
        defaultStatus = EngineStatus.IMPLEMENTED,
        summary = "Encodes 720p/1080p/4K H.264 MP4 exports via Android MediaCodec and MediaMuxer."
    );

    companion object {
        fun fromNumber(number: Int): CinemaEngine? =
            entries.find { it.engineNumber == number }

        fun fromName(name: String): CinemaEngine? =
            entries.find {
                it.displayName.equals(name, ignoreCase = true) ||
                    it.name.equals(name, ignoreCase = true)
            }
    }
}

/**
 * Central state registry tracking and providing the [EngineStatus] of all 20 [CinemaEngine] modules
 * via an internal [Map] of [CinemaEngine] to [EngineStatus].
 */
object RegistryManager {

    private val lock = Any()

    private val statusMap: MutableMap<CinemaEngine, EngineStatus> =
        EnumMap<CinemaEngine, EngineStatus>(CinemaEngine::class.java).apply {
            CinemaEngine.entries.forEach { engine ->
                put(engine, engine.defaultStatus)
            }
        }

    private val _statusesFlow = MutableStateFlow<Map<CinemaEngine, EngineStatus>>(
        synchronized(lock) { statusMap.toMap() }
    )

    val statusesFlow: StateFlow<Map<CinemaEngine, EngineStatus>> = _statusesFlow.asStateFlow()

    val engineStatuses: Map<CinemaEngine, EngineStatus>
        get() = synchronized(lock) { statusMap.toMap() }

    fun getStatus(engine: CinemaEngine): EngineStatus = synchronized(lock) {
        statusMap[engine] ?: engine.defaultStatus
    }

    fun getStatus(engineNumber: Int): EngineStatus? =
        CinemaEngine.fromNumber(engineNumber)?.let { getStatus(it) }

    fun setStatus(engine: CinemaEngine, status: EngineStatus) {
        val snapshot = synchronized(lock) {
            statusMap[engine] = status
            statusMap.toMap()
        }
        _statusesFlow.value = snapshot
    }

    fun updateStatuses(updates: Map<CinemaEngine, EngineStatus>) {
        if (updates.isEmpty()) return
        val snapshot = synchronized(lock) {
            statusMap.putAll(updates)
            statusMap.toMap()
        }
        _statusesFlow.value = snapshot
    }

    fun getAllStatuses(): Map<CinemaEngine, EngineStatus> = engineStatuses

    fun getEnginesByStatus(status: EngineStatus): List<CinemaEngine> = synchronized(lock) {
        CinemaEngine.entries.filter { (statusMap[it] ?: it.defaultStatus) == status }
    }

    fun countByStatus(): Map<EngineStatus, Int> = synchronized(lock) {
        EngineStatus.entries.associateWith { status ->
            CinemaEngine.entries.count { (statusMap[it] ?: it.defaultStatus) == status }
        }
    }

    fun isImplemented(engine: CinemaEngine): Boolean =
        getStatus(engine) == EngineStatus.IMPLEMENTED

    fun syncWithRuntime(
        firebaseReady: Boolean = true,
        externalVideoReady: Boolean = false,
        mediaCodecReady: Boolean = true
    ) {
        val snapshot = synchronized(lock) {
            CinemaEngine.entries.forEach { engine ->
                val resolved = when (engine) {
                    CinemaEngine.AI_VIDEO_GENERATOR ->
                        if (externalVideoReady) EngineStatus.IMPLEMENTED else EngineStatus.API_NOT_CONFIGURED
                    CinemaEngine.CINEMA_RENDERING_ENGINE ->
                        if (mediaCodecReady) EngineStatus.IMPLEMENTED else EngineStatus.UI_ONLY
                    CinemaEngine.SUPREME_DIRECTOR_AI,
                    CinemaEngine.STORY_INTELLIGENCE_AI,
                    CinemaEngine.SCREENPLAY_AI,
                    CinemaEngine.DIALOGUE_AI ->
                        if (firebaseReady) EngineStatus.IMPLEMENTED else EngineStatus.API_NOT_CONFIGURED
                    else -> engine.defaultStatus
                }
                statusMap[engine] = resolved
            }
            statusMap.toMap()
        }
        _statusesFlow.update { snapshot }
    }

    fun resetDefaults() {
        val snapshot = synchronized(lock) {
            CinemaEngine.entries.forEach { engine ->
                statusMap[engine] = engine.defaultStatus
            }
            statusMap.toMap()
        }
        _statusesFlow.value = snapshot
    }
}
