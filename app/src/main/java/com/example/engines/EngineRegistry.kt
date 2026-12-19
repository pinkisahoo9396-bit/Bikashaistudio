package com.example.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * EngineRegistry
 *
 * Hilt-injected `@Singleton` registry that manages the instantiation, dependency attachment,
 * retrieval, and full lifecycle orchestration (`initialize`, `execute`, `pause`, `resume`,
 * `stop`, `release`, `reset`) of all 20 cinematic engines defined in [CinematicEngineType].
 */
@Singleton
open class EngineRegistry @Inject constructor(
    injectedEngines: Map<Int, @JvmSuppressWildcards ProjectFactory>,
    val telemetryLogger: EngineTelemetryLogger
) : CinematicRegistry, ProjectFactory {

    private val enginesMap = ConcurrentHashMap<Int, ProjectFactory>()
    private val stateSnapshotLock = Any()
    private var registryState: EngineState = EngineState.IDLE

    private val _engineStatesFlow = MutableStateFlow<Map<Int, EngineState>>(emptyMap())
    val engineStatesFlow: StateFlow<Map<Int, EngineState>> = _engineStatesFlow.asStateFlow()

    constructor(customEngines: Map<Int, ProjectFactory>) : this(
        injectedEngines = customEngines,
        telemetryLogger = EngineTelemetry()
    )

    constructor() : this(
        injectedEngines = emptyMap(),
        telemetryLogger = EngineTelemetry()
    )

    init {
        instantiateAllEngines(injectedEngines)
        refreshEngineStates()
    }

    // ── Instantiation & Registration ──

    private fun instantiateAllEngines(injectedEngines: Map<Int, ProjectFactory>) {
        // 1. Instantiate or adopt all 20 standard cinematic engine slots (1..20)
        CinematicEngineType.values().forEach { type ->
            val engine = injectedEngines[type.engineNumber] ?: ProjectFactory.createEngine(type)
            attachTelemetry(engine)
            enginesMap[type.engineNumber] = engine
        }

        // 2. Include any additional custom engine slots provided outside 1..20
        injectedEngines.forEach { (number, engine) ->
            if (!enginesMap.containsKey(number)) {
                attachTelemetry(engine)
                enginesMap[number] = engine
            }
        }
    }

    /**
     * Instantiates a fresh engine instance for [type] using [ProjectFactory] and attaches telemetry.
     */
    fun instantiateEngine(type: CinematicEngineType): ProjectFactory {
        return ProjectFactory.createEngine(type).also { attachTelemetry(it) }
    }

    /**
     * Re-instantiates and replaces an engine slot (1..20) in the registry, resetting its lifecycle.
     */
    fun reinstantiateEngine(engineNumber: Int): ProjectFactory {
        val type = CinematicEngineType.fromNumber(engineNumber)
            ?: throw IllegalArgumentException(
                "Invalid cinema engine number: $engineNumber. Expected 1..${ProjectFactory.TOTAL_CINEMA_ENGINES}."
            )
        val existing = enginesMap[engineNumber]
        if (existing is CinemaEngineContract) {
            existing.stopEngine()
            existing.releaseEngine()
        }
        val freshEngine = instantiateEngine(type)
        enginesMap[engineNumber] = freshEngine
        refreshEngineStates()
        return freshEngine
    }

    override fun registerEngine(engineNumber: Int, engine: ProjectFactory) {
        attachTelemetry(engine)
        enginesMap[engineNumber] = engine
        refreshEngineStates()
    }

    private fun attachTelemetry(engine: ProjectFactory) {
        if (engine is BaseEngine && engine.telemetryLogger == null) {
            engine.telemetryLogger = telemetryLogger
        }
    }

    // ── ProjectFactory Contract Implementation ──

    override fun initializeEngine() {
        registryState = EngineState.INITIALIZING
        try {
            initializeAllEngines()
            val errorEngineState = enginesMap.values
                .map { it.getStatus() }
                .firstOrNull { it is EngineState.ERROR || it is EngineState.Error }
            registryState = errorEngineState ?: EngineState.IDLE
        } catch (e: Exception) {
            registryState = EngineState.ERROR(e.message ?: "Failed to initialize all engines in registry")
        }
        refreshEngineStates()
    }

    override fun executeTask(task: String): EngineState {
        registryState = EngineState.RUNNING
        return try {
            when {
                task.startsWith("engine:") -> {
                    val payload = task.removePrefix("engine:")
                    val parts = payload.split(":", limit = 2)
                    val identifier = parts[0]
                    val subTask = if (parts.size > 1) parts[1] else payload

                    val targetEngine = identifier.toIntOrNull()?.let { getEngine(it) } ?: getEngineByName(identifier)
                    if (targetEngine != null) {
                        val result = targetEngine.executeTask(subTask)
                        registryState = result
                        refreshEngineStates()
                        result
                    } else {
                        val err = EngineState.ERROR("Target engine '$identifier' not found in registry")
                        registryState = err
                        refreshEngineStates()
                        err
                    }
                }
                task == "initialize_all" -> {
                    initializeAllEngines()
                    val completed = EngineState.COMPLETED
                    registryState = completed
                    completed
                }
                task == "pause_all" -> {
                    pauseAllEngines()
                    EngineState.Paused
                }
                task == "resume_all" -> {
                    resumeAllEngines()
                    EngineState.Running
                }
                task == "stop_all" -> {
                    stopAllEngines()
                    EngineState.Stopped
                }
                task == "reset_all" -> {
                    resetAllEngines()
                    val idle = EngineState.IDLE
                    registryState = idle
                    idle
                }
                else -> {
                    var hasError = false
                    var lastErrorMessage: String? = null
                    for (engine in getPipelineSequence()) {
                        val result = engine.executeTask(task)
                        if (result is EngineState.ERROR || result is EngineState.Error) {
                            hasError = true
                            lastErrorMessage = when (result) {
                                is EngineState.ERROR -> result.message
                                is EngineState.Error -> result.message
                                else -> null
                            }
                            break
                        }
                    }
                    val finalState = if (hasError) {
                        EngineState.ERROR(lastErrorMessage ?: "Registry task execution failed")
                    } else {
                        EngineState.COMPLETED
                    }
                    registryState = finalState
                    refreshEngineStates()
                    finalState
                }
            }
        } catch (e: Exception) {
            val errState = EngineState.ERROR(e.message ?: "Unexpected error during registry task execution")
            registryState = errState
            refreshEngineStates()
            errState
        }
    }

    override fun getStatus(): EngineState {
        val states = enginesMap.values.map { it.getStatus() }
        val errorState = states.firstOrNull { it is EngineState.ERROR || it is EngineState.Error }
        if (errorState != null) return errorState
        if (states.any { it is EngineState.RUNNING || it is EngineState.Running }) return EngineState.RUNNING
        if (states.any { it is EngineState.INITIALIZING }) return EngineState.INITIALIZING
        if (states.isNotEmpty() && states.all { it is EngineState.Stopped }) return EngineState.Stopped
        if (states.isNotEmpty() && states.all { it is EngineState.Paused }) return EngineState.Paused
        return registryState
    }

    // ── Per-Engine Lifecycle Management APIs ──

    fun initializeEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        engine.initializeEngine()
        refreshEngineStates()
        return engine.getStatus()
    }

    fun executeTaskOnEngine(engineNumber: Int, task: String): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        if (engine.getStatus() is EngineState.Stopped) {
            engine.initializeEngine()
        }
        val state = engine.executeTask(task)
        refreshEngineStates()
        return state
    }

    fun pauseEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        val state = if (engine is CinemaEngineContract) {
            engine.pauseEngine()
        } else {
            EngineState.Paused
        }
        refreshEngineStates()
        return state
    }

    fun resumeEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        val state = if (engine is CinemaEngineContract) {
            engine.resumeEngine()
        } else {
            EngineState.Running
        }
        refreshEngineStates()
        return state
    }

    fun stopEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        val state = if (engine is CinemaEngineContract) {
            engine.stopEngine()
        } else {
            EngineState.Stopped
        }
        refreshEngineStates()
        return state
    }

    fun releaseEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        if (engine is CinemaEngineContract) {
            engine.releaseEngine()
        }
        refreshEngineStates()
        return engine.getStatus()
    }

    fun resetEngine(engineNumber: Int): EngineState {
        val engine = enginesMap[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber not found in registry")
        when (engine) {
            is BaseEngine -> engine.reset()
            is CinemaEngineContract -> engine.releaseEngine()
        }
        refreshEngineStates()
        return engine.getStatus()
    }

    fun getEngineState(engineNumber: Int): EngineState {
        return enginesMap[engineNumber]?.getStatus()
            ?: EngineState.ERROR("Engine #$engineNumber not found in registry")
    }

    fun getAllEngineStates(): Map<Int, EngineState> {
        return enginesMap.entries
            .sortedBy { it.key }
            .associate { it.key to it.value.getStatus() }
    }

    fun getEnginesByState(predicate: (EngineState) -> Boolean): List<ProjectFactory> {
        return enginesMap.entries
            .sortedBy { it.key }
            .map { it.value }
            .filter { predicate(it.getStatus()) }
    }

    fun refreshEngineStates() {
        synchronized(stateSnapshotLock) {
            _engineStatesFlow.value = getAllEngineStates()
        }
    }

    // ── Batch & Phase Lifecycle Helpers ──

    fun initializeAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            engine.initializeEngine()
        }
        refreshEngineStates()
    }

    fun pauseAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            if (engine is CinemaEngineContract) {
                engine.pauseEngine()
            }
        }
        registryState = EngineState.Paused
        refreshEngineStates()
    }

    fun resumeAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            if (engine is CinemaEngineContract && engine.getStatus() is EngineState.Paused) {
                engine.resumeEngine()
            }
        }
        registryState = EngineState.Running
        refreshEngineStates()
    }

    fun stopAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            if (engine is CinemaEngineContract) {
                engine.stopEngine()
            }
        }
        registryState = EngineState.Stopped
        refreshEngineStates()
    }

    fun releaseAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            if (engine is CinemaEngineContract) {
                engine.releaseEngine()
            }
        }
        registryState = EngineState.IDLE
        refreshEngineStates()
    }

    fun resetAllEngines() {
        enginesMap.entries.sortedBy { it.key }.forEach { (_, engine) ->
            if (engine is BaseEngine) {
                engine.reset()
            } else if (engine is CinemaEngineContract) {
                engine.releaseEngine()
            }
        }
        registryState = EngineState.IDLE
        refreshEngineStates()
    }

    fun initializePhase(phase: String): Map<Int, EngineState> {
        val targetNumbers = CinematicEngineType.values()
            .filter { it.pipelinePhase.equals(phase, ignoreCase = true) }
            .map { it.engineNumber }
        return targetNumbers.associateWith { initializeEngine(it) }
    }

    fun stopPhase(phase: String): Map<Int, EngineState> {
        val targetNumbers = CinematicEngineType.values()
            .filter { it.pipelinePhase.equals(phase, ignoreCase = true) }
            .map { it.engineNumber }
        return targetNumbers.associateWith { stopEngine(it) }
    }

    // ── CinematicRegistry Engine Retrieval APIs ──

    override fun getEngine(engineNumber: Int): ProjectFactory? = enginesMap[engineNumber]

    override fun getEngine(type: CinematicEngineType): ProjectFactory =
        enginesMap[type.engineNumber]
            ?: error("Engine ${type.title} (#${type.engineNumber}) missing from registry")

    override fun getEngineByName(name: String): ProjectFactory? {
        return enginesMap.values.find {
            when (it) {
                is BaseEngine -> it.engineName.equals(name, ignoreCase = true) ||
                    it.engineName.contains(name, ignoreCase = true)
                is CinemaEngineContract -> it.engineName.equals(name, ignoreCase = true) ||
                    it.engineName.contains(name, ignoreCase = true)
                else -> false
            }
        }
    }

    override fun getAllEngines(): List<ProjectFactory> =
        enginesMap.entries.sortedBy { it.key }.map { it.value }

    override fun getEngineCount(): Int = enginesMap.size

    override fun getEnginesByPhase(phase: String): List<ProjectFactory> {
        val numbersInPhase = CinematicEngineType.values()
            .filter { it.pipelinePhase.equals(phase, ignoreCase = true) }
            .map { it.engineNumber }
            .toSet()
        return enginesMap.filterKeys { it in numbersInPhase }.entries
            .sortedBy { it.key }
            .map { it.value }
    }

    override fun getEnginesByCategory(category: String): List<ProjectFactory> {
        val numbersInCategory = CinematicEngineType.values()
            .filter { it.category.contains(category, ignoreCase = true) }
            .map { it.engineNumber }
            .toSet()
        return enginesMap.filterKeys { it in numbersInCategory }.entries
            .sortedBy { it.key }
            .map { it.value }
    }

    override fun getPipelineSequence(): List<ProjectFactory> {
        return (1..ProjectFactory.TOTAL_CINEMA_ENGINES).mapNotNull { enginesMap[it] }
    }

    // ── Pipeline Convenience Getters for all 20 Engines ──

    override fun getDirectorEngine(): ProjectFactory = getEngine(CinematicEngineType.DIRECTOR)
    override fun getStoryEngine(): ProjectFactory = getEngine(CinematicEngineType.STORY)
    override fun getScreenplayEngine(): ProjectFactory = getEngine(CinematicEngineType.SCREENPLAY)
    override fun getCharacterEngine(): ProjectFactory = getEngine(CinematicEngineType.CHARACTER_DNA)
    override fun getWorldEngine(): ProjectFactory = getEngine(CinematicEngineType.WORLD_BUILDING)
    override fun getStoryboardEngine(): ProjectFactory = getEngine(CinematicEngineType.STORYBOARD)
    override fun getCinematographyEngine(): ProjectFactory = getEngine(CinematicEngineType.CINEMATOGRAPHY)
    override fun getImageEngine(): ProjectFactory = getEngine(CinematicEngineType.IMAGE_DIFFUSION)
    override fun getVideoEngine(): ProjectFactory = getEngine(CinematicEngineType.VIDEO_DIFFUSION)
    override fun getVoiceEngine(): ProjectFactory = getEngine(CinematicEngineType.VOICE_SYNTHESIS)
    override fun getLipSyncEngine(): ProjectFactory = getEngine(CinematicEngineType.LIP_SYNC)
    override fun getMusicEngine(): ProjectFactory = getEngine(CinematicEngineType.MUSIC_SCORE)
    override fun getSoundEngine(): ProjectFactory = getEngine(CinematicEngineType.SOUND_EFFECTS)
    override fun getVfxEngine(): ProjectFactory = getEngine(CinematicEngineType.VFX_PARTICLE)
    override fun getColorGradingEngine(): ProjectFactory = getEngine(CinematicEngineType.COLOR_GRADING)
    override fun getContinuityEngine(): ProjectFactory = getEngine(CinematicEngineType.CONTINUITY)
    override fun getFilmAssemblyEngine(): ProjectFactory = getEngine(CinematicEngineType.FILM_ASSEMBLY)
    override fun getRenderingEngine(): ProjectFactory = getEngine(CinematicEngineType.CINEMA_RENDERING)
    override fun getQualityControlEngine(): ProjectFactory = getEngine(CinematicEngineType.QUALITY_CONTROL)
    override fun getSelfHealingEngine(): ProjectFactory = getEngine(CinematicEngineType.SELF_HEALING)

    companion object {
        @Volatile
        private var instance: EngineRegistry? = null

        fun getInstance(): EngineRegistry {
            return instance ?: synchronized(this) {
                instance ?: EngineRegistry().also { instance = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                instance = null
            }
        }
    }
}
