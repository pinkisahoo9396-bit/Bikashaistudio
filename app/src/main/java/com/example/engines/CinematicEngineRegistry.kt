package com.example.engines

/**
 * Enumeration of all 20 cinematic engines in the BIKASH AI STUDIO production pipeline.
 */
enum class CinematicEngineType(
    val engineNumber: Int,
    val title: String,
    val category: String,
    val pipelinePhase: String
) {
    DIRECTOR(1, "Supreme Director AI", "Directorial Intelligence", "Pre-Production"),
    STORY(2, "Story Intelligence AI", "Narrative Architecture", "Pre-Production"),
    SCREENPLAY(3, "Screenplay AI", "Scriptwriting & Scene Breakdown", "Pre-Production"),
    CHARACTER_DNA(4, "Character DNA & Consistency AI", "Character Profiling", "Pre-Production"),
    WORLD_BUILDING(5, "World Building & Location AI", "World & Environments", "Pre-Production"),
    STORYBOARD(6, "Storyboard AI", "Visual Storyboarding", "Pre-Production"),
    CINEMATOGRAPHY(7, "Cinematography Intelligence AI", "Optics & Camera Layout", "Production"),
    IMAGE_DIFFUSION(8, "Image Generation Diffusion AI", "Visual Frame Synthesis", "Production"),
    VIDEO_DIFFUSION(9, "Video Generation AI", "Motion & Temporal Diffusion", "Production"),
    VOICE_SYNTHESIS(10, "Voice & Speech Synthesis AI", "Voice & Dubbing", "Production"),
    LIP_SYNC(11, "Lip-Sync & Phoneme Alignment AI", "Facial Viseme Alignment", "Production"),
    MUSIC_SCORE(12, "Music & Score AI", "Orchestral Composition", "Post-Production"),
    SOUND_EFFECTS(13, "Sound Effects & Foley AI", "Audio Spatialization", "Post-Production"),
    VFX_PARTICLE(14, "VFX & CGI Particle AI", "Optical & Visual FX", "Post-Production"),
    COLOR_GRADING(15, "Color Grading & Film Stock AI", "Telecine & 35mm LUTs", "Post-Production"),
    CONTINUITY(16, "Continuity Supervisor AI", "Multi-Scene Consistency", "Post-Production"),
    FILM_ASSEMBLY(17, "Film Assembly & Timeline AI", "NLE Editing & Timeline", "Post-Production"),
    CINEMA_RENDERING(18, "Cinema Rendering AI", "Master Hardware Encoding", "Mastering"),
    QUALITY_CONTROL(19, "Quality Control & Master AI", "Quality & Compliance Audit", "Mastering"),
    SELF_HEALING(20, "Autonomous Self-Healing & Cooling AI", "Thermal & Fault Tolerance", "System");

    companion object {
        fun fromNumber(number: Int): CinematicEngineType? = values().find { it.engineNumber == number }

        fun fromTitle(title: String): CinematicEngineType? = values().find {
            it.title.equals(title, ignoreCase = true) || it.title.contains(title, ignoreCase = true)
        }
    }
}

/**
 * StandardCinemaEngine
 *
 * Default concrete implementation of [BaseEngine] adhering to the [ProjectFactory] contract.
 */
open class StandardCinemaEngine(
    engineNumber: Int,
    engineName: String,
    category: String
) : BaseEngine(engineNumber, engineName, category) {

    @Volatile
    var initializedAtEpochMs: Long = 0L
        protected set

    @Volatile
    var baselineMemoryMb: Double = 0.0
        protected set

    @Volatile
    var tasksProcessedCount: Int = 0
        protected set

    override fun onInitialize() {
        require(engineNumber in 1..20) {
            "Invalid engine number $engineNumber for $engineName (expected 1..20)"
        }
        require(engineName.isNotBlank()) {
            "Engine #$engineNumber requires a non-blank display name"
        }
        baselineMemoryMb = EngineTelemetry.captureCurrentUsedMemoryMb()
        initializedAtEpochMs = System.currentTimeMillis()
        logInfo(
            "[$category] Engine #$engineNumber ($engineName) ready | baselineHeap=${"%.1f".format(baselineMemoryMb)}MB"
        )
    }

    override fun onExecuteTask(task: String): String {
        val sanitizedTask = task.trim()
        require(sanitizedTask.isNotEmpty()) {
            "Task payload for $engineName cannot be blank"
        }
        if (initializedAtEpochMs == 0L) {
            onInitialize()
        }
        tasksProcessedCount += 1
        return "$engineName successfully processed production task: '$sanitizedTask'"
    }
}

/**
 * CinematicRegistry
 *
 * Contract interface exposing methods to instantiate, maintain, and retrieve the
 * 20 cinema engines for the production orchestration pipeline.
 */
interface CinematicRegistry {
    fun getEngine(engineNumber: Int): ProjectFactory?
    fun getEngine(type: CinematicEngineType): ProjectFactory
    fun getEngineByName(name: String): ProjectFactory?
    fun getAllEngines(): List<ProjectFactory>
    fun getEngineCount(): Int
    fun getEnginesByPhase(phase: String): List<ProjectFactory>
    fun getEnginesByCategory(category: String): List<ProjectFactory>
    fun getPipelineSequence(): List<ProjectFactory>

    fun registerEngine(engineNumber: Int, engine: ProjectFactory)

    // Convenience Getters for the 20 Engines
    fun getDirectorEngine(): ProjectFactory
    fun getStoryEngine(): ProjectFactory
    fun getScreenplayEngine(): ProjectFactory
    fun getCharacterEngine(): ProjectFactory
    fun getWorldEngine(): ProjectFactory
    fun getStoryboardEngine(): ProjectFactory
    fun getCinematographyEngine(): ProjectFactory
    fun getImageEngine(): ProjectFactory
    fun getVideoEngine(): ProjectFactory
    fun getVoiceEngine(): ProjectFactory
    fun getLipSyncEngine(): ProjectFactory
    fun getMusicEngine(): ProjectFactory
    fun getSoundEngine(): ProjectFactory
    fun getVfxEngine(): ProjectFactory
    fun getColorGradingEngine(): ProjectFactory
    fun getContinuityEngine(): ProjectFactory
    fun getFilmAssemblyEngine(): ProjectFactory
    fun getRenderingEngine(): ProjectFactory
    fun getQualityControlEngine(): ProjectFactory
    fun getSelfHealingEngine(): ProjectFactory
}

/**
 * Alias preserving backward compatibility with references to [CinematicEngineRegistry]
 * now backed by the Hilt-injected [EngineRegistry] class.
 */
typealias CinematicEngineRegistry = EngineRegistry

