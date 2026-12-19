package com.example.engines

/**
 * EngineState
 *
 * Sealed class enforcing a uniform lifecycle contract across all 20 cinematic engines:
 * - Lifecycle States: [Initialized], [Running], [Paused], [Error], [Stopped]
 * - Pipeline Execution Compatibility States: [IDLE], [INITIALIZING], [RUNNING], [COMPLETED], [ERROR]
 */
sealed class EngineState {
    // Requested Uniform Lifecycle States
    object Initialized : EngineState()
    object Running : EngineState()
    object Paused : EngineState()
    data class Error(val message: String, val cause: Throwable? = null) : EngineState()
    object Stopped : EngineState()

    // Studio Orchestration Pipeline States
    object IDLE : EngineState()
    object INITIALIZING : EngineState()
    object RUNNING : EngineState()
    object COMPLETED : EngineState()
    data class ERROR(val message: String) : EngineState()
    data class ApiNotConfigured(val providerId: String, val reason: String) : EngineState()

    val isOperational: Boolean
        get() = this is IDLE || this is COMPLETED || this is Initialized

    val isTerminal: Boolean
        get() = this is COMPLETED || this is ERROR || this is Error || this is Stopped || this is ApiNotConfigured

    val stateLabel: String
        get() = when (this) {
            is Initialized -> "INITIALIZED"
            is Running -> "RUNNING"
            is Paused -> "PAUSED"
            is Error -> "ERROR"
            is Stopped -> "STOPPED"
            is IDLE -> "IDLE"
            is INITIALIZING -> "INITIALIZING"
            is RUNNING -> "RUNNING"
            is COMPLETED -> "COMPLETED"
            is ERROR -> "ERROR"
            is ApiNotConfigured -> "API_NOT_CONFIGURED"
        }
}

/**
 * CinemaEngineDomain
 *
 * Categorizes the 20 distinct cinematic engines into standardized architectural
 * lifecycle domains (Scripting, Character & World, Visual & Motion, Audio, and Rendering/Post).
 */
enum class CinemaEngineDomain(val displayName: String) {
    SCRIPTING("Scripting & Narrative"),
    CHARACTER_AND_WORLD("Character DNA & World Building"),
    VISUAL_AND_MOTION("Cinematography & Diffusion Motion"),
    AUDIO_AND_VOICE("Voice, Lip-Sync & Spatial Audio"),
    RENDERING_AND_POST("VFX, Post-Production & Mastering"),
    SYSTEM_ORCHESTRATION("Quality Control & Self-Healing");

    companion object {
        fun forEngineNumber(engineNumber: Int): CinemaEngineDomain = when (engineNumber) {
            in 1..3 -> SCRIPTING
            in 4..6, 16 -> CHARACTER_AND_WORLD
            in 7..9 -> VISUAL_AND_MOTION
            in 10..13 -> AUDIO_AND_VOICE
            14, 15, 17, 18 -> RENDERING_AND_POST
            19, 20 -> SYSTEM_ORCHESTRATION
            else -> RENDERING_AND_POST
        }
    }
}

/**
 * CinemaEngineContract
 *
 * Base interface defining the standard contract and lifecycle guarantees for all 20
 * distinct cinematic engines in BIKASH AI STUDIO. Extends [ProjectFactory] so every engine
 * participates seamlessly in unified orchestration, state management, and telemetry.
 */
interface CinemaEngineContract : ProjectFactory {
    val engineNumber: Int
    val engineName: String
    val category: String

    val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.forEngineNumber(engineNumber)

    /**
     * Validates that incoming task arguments satisfy the engine's domain contract
     * prior to invoking [executeTask].
     */
    fun validateTaskInput(task: String): Boolean = task.isNotBlank()

    /**
     * Suspends active processing and transitions the engine to [EngineState.Paused].
     */
    fun pauseEngine(): EngineState = EngineState.Paused

    /**
     * Resumes suspended processing and transitions the engine to [EngineState.Running].
     */
    fun resumeEngine(): EngineState = EngineState.Running

    /**
     * Halts active processing cleanly and transitions the engine to [EngineState.Stopped].
     */
    fun stopEngine(): EngineState = EngineState.Stopped

    /**
     * Standard lifecycle teardown hook allowing engines to release GPU/MediaCodec buffers
     * or reset transient state back to [EngineState.IDLE].
     */
    fun releaseEngine() {
        // Default no-op; concrete implementations like BaseEngine override to reset buffers and state.
    }
}

/**
 * ScriptingEngineContract
 *
 * Specialized lifecycle contract for Scripting & Narrative engines
 * (Engines #1 Supreme Director, #2 Story Intelligence, #3 Screenplay).
 */
interface ScriptingEngineContract : CinemaEngineContract {
    override val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.SCRIPTING

    fun formatNarrativeTask(sceneIndex: Int, directive: String): String =
        "scene_${sceneIndex}:$directive"
}

/**
 * CharacterWorldEngineContract
 *
 * Specialized lifecycle contract for Character DNA, World Building, Storyboard,
 * and Continuity engines (Engines #4, #5, #6, #16).
 */
interface CharacterWorldEngineContract : CinemaEngineContract {
    override val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.CHARACTER_AND_WORLD

    fun buildAnchorTask(entityId: String, specification: String): String =
        "anchor_${entityId}:$specification"
}

/**
 * MotionAndVisualEngineContract
 *
 * Specialized lifecycle contract for Cinematography, Image Diffusion, and Video Motion
 * engines (Engines #7, #8, #9).
 */
interface MotionAndVisualEngineContract : CinemaEngineContract {
    override val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.VISUAL_AND_MOTION

    fun buildMotionTask(fps: Int = 24, prompt: String): String =
        "motion_${fps}fps:$prompt"
}

/**
 * AudioEngineContract
 *
 * Specialized lifecycle contract for Voice, Lip-Sync, Music, and Foley Audio
 * engines (Engines #10, #11, #12, #13).
 */
interface AudioEngineContract : CinemaEngineContract {
    override val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.AUDIO_AND_VOICE

    fun buildAudioStemTask(sampleRateHz: Int = 48000, cue: String): String =
        "audio_${sampleRateHz}hz:$cue"
}

/**
 * RenderingEngineContract
 *
 * Specialized lifecycle contract for VFX, Color Grading, Film Assembly, Hardware Rendering,
 * Quality Control, and Self-Healing engines (Engines #14, #15, #17, #18, #19, #20).
 */
interface RenderingEngineContract : CinemaEngineContract {
    override val domain: CinemaEngineDomain
        get() = CinemaEngineDomain.RENDERING_AND_POST

    fun buildRenderPassTask(resolution: String = "1080p", preset: String): String =
        "render_${resolution}:$preset"
}
