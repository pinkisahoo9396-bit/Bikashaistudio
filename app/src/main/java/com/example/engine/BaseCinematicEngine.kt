package com.example.engine

import android.content.Context
import android.util.Log
import com.example.model.EngineStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "BaseCinematicEngine"

/**
 * EngineState
 *
 * Sealed state hierarchy for coroutine-based cinematic engine lifecycles.
 * The canonical 20-engine factory contract lives in [com.example.engines.ProjectFactory].
 */
sealed class EngineState {
    object Uninitialized : EngineState()
    data class Initializing(val message: String = "Initializing engine resources...") : EngineState()
    data class Ready(val message: String = "Engine ready") : EngineState()
    data class Executing(
        val taskName: String,
        val progressPercent: Int = 0,
        val statusMessage: String = "Executing..."
    ) : EngineState()
    data class Completed(
        val taskName: String,
        val resultSummary: String,
        val executionDurationMs: Long = 0L
    ) : EngineState()
    data class Error(
        val errorCode: String,
        val errorMessage: String,
        val isRecoverable: Boolean = true,
        val cause: Throwable? = null
    ) : EngineState()
    object Disposed : EngineState()
}

/**
 * AsyncCinematicEngine
 *
 * Suspend-based engine lifecycle contract (consolidated out of the duplicate
 * `com.example.engine.ProjectFactory` file; [com.example.engines.ProjectFactory] is canonical).
 */
interface AsyncCinematicEngine {
    val engineNumber: Int
    val engineName: String
    suspend fun initializeEngine(context: Context): Result<Unit>
    suspend fun executeTask(task: String): EngineState
    fun getStatus(): EngineState
}

data class CinematicEngineConfig(
    val projectId: String,
    val movieTitle: String,
    val targetResolution: String = "4K UHD Master",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val language: String = "Hindi + Multi-Lang Dub",
    val durationMinutes: Int = 120,
    val isAutonomousFallbackEnabled: Boolean = true,
    val maxRetries: Int = 3
)

data class EngineHealthSnapshot(
    val engineNumber: Int,
    val engineName: String,
    val isInitialized: Boolean,
    val isReady: Boolean,
    val currentStatus: EngineStatus,
    val activeMemoryAllocatedMb: Long = 0,
    val lastError: String? = null
)

/**
 * BaseCinematicEngine
 *
 * Abstract base class providing a default implementation of [AsyncCinematicEngine]
 * with integrated [EngineState] management, lifecycle logging, and safe execution wrappers.
 */
abstract class BaseCinematicEngine(
    override val engineNumber: Int,
    override val engineName: String
) : AsyncCinematicEngine {

    private val _engineState = MutableStateFlow<EngineState>(EngineState.Uninitialized)
    val engineState: StateFlow<EngineState> = _engineState.asStateFlow()

    override suspend fun initializeEngine(context: Context): Result<Unit> {
        _engineState.value = EngineState.Initializing("Initializing $engineName...")
        Log.i(TAG, "[$engineNumber: $engineName] Booting engine...")
        return try {
            onInitialize(context)
            _engineState.value = EngineState.Ready("$engineName is ready for production")
            Log.i(TAG, "[$engineNumber: $engineName] Initialization complete.")
            Result.success(Unit)
        } catch (e: Exception) {
            val errorState = EngineState.Error(
                errorCode = "ERR_INIT_FAILED",
                errorMessage = e.localizedMessage ?: "Failed to initialize $engineName",
                cause = e
            )
            _engineState.value = errorState
            Log.e(TAG, "[$engineNumber: $engineName] Initialization error", e)
            Result.failure(e)
        }
    }

    override suspend fun executeTask(task: String): EngineState {
        val current = _engineState.value
        if (current !is EngineState.Ready && current !is EngineState.Completed) {
            val notReadyError = EngineState.Error(
                errorCode = "ERR_NOT_READY",
                errorMessage = "Cannot execute '$task'. Engine $engineName (#$engineNumber) is in state: ${current::class.simpleName}"
            )
            _engineState.value = notReadyError
            return notReadyError
        }

        _engineState.value = EngineState.Executing(taskName = task, progressPercent = 0, statusMessage = "Starting $task...")
        val startTime = System.currentTimeMillis()

        return try {
            val resultSummary = onExecuteTask(task) { progress, message ->
                _engineState.value = EngineState.Executing(
                    taskName = task,
                    progressPercent = progress,
                    statusMessage = message
                )
            }
            val duration = System.currentTimeMillis() - startTime
            val completed = EngineState.Completed(
                taskName = task,
                resultSummary = resultSummary,
                executionDurationMs = duration
            )
            _engineState.value = completed
            Log.i(TAG, "[$engineNumber: $engineName] Task '$task' completed in ${duration}ms: $resultSummary")
            completed
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            val error = EngineState.Error(
                errorCode = "ERR_TASK_FAILED",
                errorMessage = e.localizedMessage ?: "Task '$task' failed in $engineName",
                cause = e
            )
            _engineState.value = error
            Log.e(TAG, "[$engineNumber: $engineName] Task '$task' failed after ${duration}ms", e)
            error
        }
    }

    override fun getStatus(): EngineState {
        return _engineState.value
    }

    fun release() {
        onRelease()
        _engineState.value = EngineState.Disposed
        Log.i(TAG, "[$engineNumber: $engineName] Resources disposed.")
    }

    /**
     * Subclass-specific boot/initialization hook.
     */
    protected abstract suspend fun onInitialize(context: Context)

    /**
     * Subclass-specific task execution implementation.
     */
    protected abstract suspend fun onExecuteTask(
        task: String,
        updateProgress: (progress: Int, status: String) -> Unit
    ): String

    /**
     * Optional resource cleanup hook.
     */
    protected open fun onRelease() {}
}
