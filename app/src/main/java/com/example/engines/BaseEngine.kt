package com.example.engines

import android.util.Log

/**
 * BaseEngine
 *
 * Abstract base class implementing the [ProjectFactory] interface, providing
 * shared logging, lifecycle state transition boilerplate, and standardized task result
 * handling to be inherited by all 20 cinematic engines across the studio ecosystem.
 */
abstract class BaseEngine(
    override val engineNumber: Int,
    override val engineName: String,
    override val category: String = "Cinema Module"
) : CinemaEngineContract {

    protected val tag: String = "Engine#$engineNumber-$engineName"
    protected var currentState: EngineState = EngineState.IDLE

    private val _executionLogs = mutableListOf<String>()
    val executionLogs: List<String>
        @Synchronized get() = _executionLogs.toList()

    var lastTaskExecuted: String? = null
        protected set

    var lastExecutionDurationMs: Long = 0L
        protected set

    var lastMemoryUsedMb: Double = 0.0
        protected set

    var telemetryLogger: EngineTelemetryLogger? = null

    /**
     * Engine-specific initialization logic to be implemented by concrete cinema engines.
     * Throws an exception on failure.
     */
    @Throws(Exception::class)
    protected abstract fun onInitialize()

    /**
     * Engine-specific task execution logic to be implemented by concrete cinema engines.
     * Returns a summary result string, or throws an exception on failure.
     */
    @Throws(Exception::class)
    protected abstract fun onExecuteTask(task: String): String

    /**
     * Initializes the engine with standardized state transitions and error trapping.
     */
    override fun initializeEngine() {
        logInfo("Initializing $engineName (Engine #$engineNumber, Category: $category)...")
        updateState(EngineState.INITIALIZING)

        try {
            onInitialize()
            updateState(EngineState.IDLE)
            telemetryLogger?.logLifecycleEvent(engineNumber, engineName, EngineState.IDLE, "Initialized")
            logInfo("$engineName initialization completed successfully.")
        } catch (e: Exception) {
            val errorMessage = e.message ?: "Failed to initialize $engineName"
            logError("Initialization error: $errorMessage", e)
            val errorState = EngineState.ERROR(errorMessage)
            updateState(errorState)
            telemetryLogger?.logLifecycleEvent(engineNumber, engineName, errorState, errorMessage)
        }
    }

    /**
     * Executes a cinematic task with standardized lifecycle management:
     * IDLE/COMPLETED -> RUNNING -> COMPLETED (or ERROR).
     */
    override fun executeTask(task: String): EngineState {
        if (currentState is EngineState.INITIALIZING) {
            val error = EngineState.ERROR("Cannot execute task '$task': $engineName is currently INITIALIZING")
            logError(error.message)
            updateState(error)
            return error
        }

        if (!validateTaskInput(task)) {
            val error = EngineState.ERROR("Invalid empty task input for $engineName")
            logError(error.message)
            updateState(error)
            return error
        }

        logInfo("Executing task '$task' on $engineName...")
        updateState(EngineState.RUNNING)
        lastTaskExecuted = task

        val startTime = System.currentTimeMillis()
        val memBeforeMb = EngineTelemetry.captureCurrentUsedMemoryMb()
        return try {
            val resultSummary = onExecuteTask(task)
            lastExecutionDurationMs = System.currentTimeMillis() - startTime
            val memAfterMb = EngineTelemetry.captureCurrentUsedMemoryMb()
            lastMemoryUsedMb = memAfterMb

            logInfo("Task '$task' completed in ${lastExecutionDurationMs}ms: $resultSummary")
            val completedState = EngineState.COMPLETED
            updateState(completedState)
            telemetryLogger?.logExecutionMetric(
                engineNumber = engineNumber,
                engineName = engineName,
                taskName = task,
                executionTimeMs = lastExecutionDurationMs,
                memoryUsedMb = memAfterMb,
                memoryDeltaMb = memAfterMb - memBeforeMb,
                state = completedState
            )
            completedState
        } catch (e: Exception) {
            lastExecutionDurationMs = System.currentTimeMillis() - startTime
            val memAfterMb = EngineTelemetry.captureCurrentUsedMemoryMb()
            lastMemoryUsedMb = memAfterMb
            val errorMessage = e.message ?: "Task execution failed for '$task'"
            logError("Task execution error on '$task': $errorMessage", e)

            val errorState = EngineState.ERROR(errorMessage)
            updateState(errorState)
            telemetryLogger?.logExecutionMetric(
                engineNumber = engineNumber,
                engineName = engineName,
                taskName = task,
                executionTimeMs = lastExecutionDurationMs,
                memoryUsedMb = memAfterMb,
                memoryDeltaMb = memAfterMb - memBeforeMb,
                state = errorState
            )
            errorState
        }
    }

    /**
     * Returns the current [EngineState] of the engine.
     */
    override fun getStatus(): EngineState = currentState

    /**
     * Pauses execution and transitions state to [EngineState.Paused].
     */
    override fun pauseEngine(): EngineState {
        logInfo("Pausing $engineName...")
        updateState(EngineState.Paused)
        telemetryLogger?.logLifecycleEvent(engineNumber, engineName, EngineState.Paused, "Engine paused")
        return currentState
    }

    /**
     * Resumes execution from pause and transitions state to [EngineState.Running].
     */
    override fun resumeEngine(): EngineState {
        logInfo("Resuming $engineName...")
        updateState(EngineState.Running)
        telemetryLogger?.logLifecycleEvent(engineNumber, engineName, EngineState.Running, "Engine resumed")
        return currentState
    }

    /**
     * Stops execution and transitions state to [EngineState.Stopped].
     */
    override fun stopEngine(): EngineState {
        logInfo("Stopping $engineName...")
        updateState(EngineState.Stopped)
        telemetryLogger?.logLifecycleEvent(engineNumber, engineName, EngineState.Stopped, "Engine stopped")
        return currentState
    }

    /**
     * Releases transient execution state and resets engine to [EngineState.IDLE].
     */
    override fun releaseEngine() {
        reset()
    }

    /**
     * Updates the engine state and records telemetry in execution log.
     */
    protected fun updateState(newState: EngineState) {
        val previousState = currentState
        currentState = newState
        logDebug("State transition: ${previousState::class.simpleName} -> ${newState::class.simpleName}")
    }

    /**
     * Resets the engine state to [EngineState.IDLE].
     */
    open fun reset() {
        logInfo("Resetting $engineName to IDLE")
        currentState = EngineState.IDLE
        lastTaskExecuted = null
        lastExecutionDurationMs = 0L
    }

    /**
     * Shared logging utilities safe for both Android runtime and JVM unit test environments.
     */
    protected open fun logInfo(message: String) {
        val entry = "[${System.currentTimeMillis()}] [INFO] $message"
        addLog(entry)
        try {
            Log.i(tag, message)
        } catch (_: Throwable) {
            println("[$tag] [INFO] $message")
        }
    }

    protected open fun logDebug(message: String) {
        val entry = "[${System.currentTimeMillis()}] [DEBUG] $message"
        addLog(entry)
        try {
            Log.d(tag, message)
        } catch (_: Throwable) {
            // Test environment fallback
        }
    }

    protected open fun logError(message: String, throwable: Throwable? = null) {
        val entry = "[${System.currentTimeMillis()}] [ERROR] $message"
        addLog(entry)
        try {
            if (throwable != null) {
                Log.e(tag, message, throwable)
            } else {
                Log.e(tag, message)
            }
        } catch (_: Throwable) {
            System.err.println("[$tag] [ERROR] $message")
        }
    }

    @Synchronized
    private fun addLog(entry: String) {
        _executionLogs.add(entry)
        if (_executionLogs.size > 200) {
            _executionLogs.removeAt(0)
        }
    }

    /**
     * Clears in-memory execution logs.
     */
    fun clearLogs() {
        synchronized(_executionLogs) {
            _executionLogs.clear()
        }
    }
}
