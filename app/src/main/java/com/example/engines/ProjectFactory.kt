package com.example.engines

/**
 * ProjectFactory
 *
 * Standard contract and factory interface for creating and managing all 20 distinct
 * cinematic engines required by the BIKASH AI STUDIO architecture.
 * Lifecycle states are defined in [EngineState] within `EngineContracts.kt`.
 */
interface ProjectFactory {
    /**
     * Initializes the cinematic engine, preparing models, buffers, or orchestration state.
     */
    fun initializeEngine()

    /**
     * Executes a production task on the engine and returns the resulting [EngineState].
     */
    fun executeTask(task: String): EngineState

    /**
     * Returns the current [EngineState] of the engine.
     */
    fun getStatus(): EngineState

    /**
     * Convenience status check indicating whether the engine is ready to accept a new task.
     */
    fun isReady(): Boolean = getStatus().isOperational

    companion object {
        const val TOTAL_CINEMA_ENGINES: Int = 20

        /**
         * Instantiates a single cinematic engine by its 1-based [engineNumber] (1..20).
         */
        fun createEngine(engineNumber: Int): ProjectFactory {
            val type = CinematicEngineType.fromNumber(engineNumber)
                ?: throw IllegalArgumentException("Invalid cinema engine number: $engineNumber. Expected 1..$TOTAL_CINEMA_ENGINES.")
            return createEngine(type)
        }

        /**
         * Instantiates a single cinematic engine from its [CinematicEngineType] definition.
         */
        fun createEngine(type: CinematicEngineType): ProjectFactory {
            return StandardCinemaEngine(
                engineNumber = type.engineNumber,
                engineName = type.title,
                category = type.category
            )
        }

        /**
         * Instantiates all 20 distinct cinematic engines keyed by their 1-based engine number.
         */
        fun createAllEngines(): Map<Int, ProjectFactory> {
            return CinematicEngineType.values().associate { type ->
                type.engineNumber to createEngine(type)
            }
        }
    }
}
