package com.example.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data model for a queued task in the cinema engine workflow.
 */
data class QueuedCinemaTask(
    val taskId: String = UUID.randomUUID().toString(),
    val engineNumber: Int,
    val task: String,
    val timestamp: Long = System.currentTimeMillis(),
    var isProcessed: Boolean = false,
    var resultState: EngineState? = null
)

/**
 * Data model for individual engine health and telemetry inside the studio ecosystem.
 */
data class EngineHealthInfo(
    val engineNumber: Int,
    val name: String,
    val category: String,
    val state: EngineState,
    val isReady: Boolean = state is EngineState.IDLE || state is EngineState.COMPLETED || state is EngineState.Initialized,
    val lastTaskExecuted: String? = null,
    val lastError: String? = null
)

/**
 * Summary telemetry snapshot for the studio engine controller.
 */
data class StudioEcosystemSummary(
    val totalEngines: Int = 20,
    val idleEngines: Int = 0,
    val runningEngines: Int = 0,
    val completedEngines: Int = 0,
    val errorEngines: Int = 0,
    val queueSize: Int = 0,
    val overallHealthPercent: Int = 0,
    val controllerState: EngineState = EngineState.IDLE
)

/**
 * High-level status summary for dashboard presentation across the 20 cinematic engines.
 */
data class DashboardStatusSummary(
    val totalEngines: Int = 20,
    val idleCount: Int = 0,
    val runningCount: Int = 0,
    val completedCount: Int = 0,
    val errorCount: Int = 0,
    val queuedTasksCount: Int = 0,
    val overallHealthPercent: Int = 0,
    val controllerStatus: EngineState = EngineState.IDLE,
    val engineStatuses: Map<Int, EngineState> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * IndividualCinematicEngine
 *
 * Implementation of [BaseEngine] representing one of the 20 cinema engines,
 * inheriting shared logging, lifecycle state transition boilerplate, and task result handling.
 */
open class IndividualCinematicEngine(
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

    override fun onInitialize() {
        require(engineNumber in 1..20) {
            "Invalid engine number $engineNumber for $engineName (expected 1..20)"
        }
        require(engineName.isNotBlank()) {
            "Engine #$engineNumber requires a non-blank engine name"
        }
        baselineMemoryMb = EngineTelemetry.captureCurrentUsedMemoryMb()
        initializedAtEpochMs = System.currentTimeMillis()
        logInfo(
            "[$category] Individual engine #$engineNumber ($engineName) initialized | baselineHeap=${"%.1f".format(baselineMemoryMb)}MB"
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
        return "$engineName successfully executed: $sanitizedTask"
    }

    fun setError(message: String) {
        updateState(EngineState.ERROR(message))
    }
}

/**
 * EngineController
 *
 * Central orchestrator for the 20 cinematic engines defined in [EngineRegistry].
 * Implements [ProjectFactory] and provides pipeline start/stop/pause/resume controls,
 * FIFO task queueing, and real-time studio health telemetry.
 */
@Singleton
class EngineController @Inject constructor(
    val registry: EngineRegistry,
    val telemetryLogger: EngineTelemetryLogger,
    val alertingSystem: AlertingSystem
) : ProjectFactory {

    @JvmOverloads
    constructor(
        initialEngines: Map<Int, ProjectFactory>? = null,
        registry: EngineRegistry? = null,
        telemetryLogger: EngineTelemetryLogger = EngineTelemetry(),
        alertingSystem: AlertingSystem? = null
    ) : this(
        registry = registry ?: EngineRegistry(
            injectedEngines = emptyMap(),
            telemetryLogger = telemetryLogger
        ),
        telemetryLogger = telemetryLogger,
        alertingSystem = alertingSystem ?: AlertingSystem(telemetryLogger)
    ) {
        initialEngines?.forEach { (number, engine) ->
            registerEngine(number, engine)
        }
    }

    private var controllerState: EngineState = EngineState.IDLE
    private val engines = ConcurrentHashMap<Int, ProjectFactory>()
    private val taskQueue = ConcurrentLinkedQueue<QueuedCinemaTask>()
    private val taskHistory = mutableListOf<QueuedCinemaTask>()
    private val pipelineActive = AtomicBoolean(false)
    private val pipelineStoppedRequested = AtomicBoolean(false)

    private val _studioStateFlow = MutableStateFlow(getEcosystemSummary())
    val studioStateFlow: StateFlow<StudioEcosystemSummary> = _studioStateFlow.asStateFlow()

    private val _isPipelineRunning = MutableStateFlow(false)
    val isPipelineRunning: StateFlow<Boolean> = _isPipelineRunning.asStateFlow()

    private val _pipelineProgressPercent = MutableStateFlow(0)
    val pipelineProgressPercent: StateFlow<Int> = _pipelineProgressPercent.asStateFlow()

    private val fallbackTelemetrySummaryFlow = MutableStateFlow(telemetryLogger.getTelemetrySummary())
    val telemetrySummaryFlow: StateFlow<EngineTelemetrySummary> =
        (telemetryLogger as? EngineTelemetry)?.telemetrySummaryFlow
            ?: fallbackTelemetrySummaryFlow.asStateFlow()

    private val fallbackMetricsFlow = MutableStateFlow(telemetryLogger.getAllMetrics())
    val telemetryMetricsFlow: StateFlow<List<EnginePerformanceMetric>> =
        (telemetryLogger as? EngineTelemetry)?.metricsFlow
            ?: fallbackMetricsFlow.asStateFlow()

    private val fallbackLifecycleEventsFlow = MutableStateFlow(telemetryLogger.getLifecycleEvents())
    val telemetryLifecycleEventsFlow: StateFlow<List<EngineLifecycleTelemetryEvent>> =
        (telemetryLogger as? EngineTelemetry)?.lifecycleEventsFlow
            ?: fallbackLifecycleEventsFlow.asStateFlow()

    val alertUiState: StateFlow<AlertingUiState> = alertingSystem.uiState

    init {
        // Populate engines from the Hilt-injected EngineRegistry (20 standard cinema engines)
        for (engineNumber in 1..ProjectFactory.TOTAL_CINEMA_ENGINES) {
            val registryEngine = registry.getEngine(engineNumber)
            if (registryEngine != null) {
                attachTelemetry(registryEngine)
                engines[engineNumber] = registryEngine
            }
        }
        updateEcosystemState()
    }

    // ── ProjectFactory Lifecycle Contract ──

    /**
     * Initializes all 20 cinematic engines in the registry.
     * Transitions controller state: IDLE -> INITIALIZING -> IDLE (or ERROR).
     */
    override fun initializeEngine() {
        controllerState = EngineState.INITIALIZING
        var hasError = false
        var firstError: EngineState.ERROR? = null

        engines.values.forEach { engine ->
            try {
                engine.initializeEngine()
                val status = engine.getStatus()
                if (status is EngineState.ERROR) {
                    hasError = true
                    firstError = status
                } else if (status is EngineState.Error) {
                    hasError = true
                    firstError = EngineState.ERROR(status.message)
                }
            } catch (e: Exception) {
                hasError = true
                firstError = EngineState.ERROR(e.message ?: "Initialization exception")
            }
        }

        controllerState = if (hasError && firstError != null) {
            firstError!!
        } else {
            EngineState.IDLE
        }
        updateEcosystemState()
    }

    /**
     * Executes a studio task, processes queued tasks, or routes targeted tasks to specific engines.
     * Follows the EngineState contract: transitions to RUNNING -> COMPLETED (or ERROR).
     */
    override fun executeTask(task: String): EngineState {
        if (controllerState is EngineState.INITIALIZING) {
            val error = EngineState.ERROR("Studio controller is currently INITIALIZING")
            controllerState = error
            updateEcosystemState()
            return error
        }

        controllerState = EngineState.RUNNING
        updateEcosystemState()

        val resultState = when {
            task == "process_queue" -> {
                processQueue()
                EngineState.COMPLETED
            }
            task == "start_pipeline" -> {
                startPipeline()
            }
            task == "stop_pipeline" -> {
                stopPipeline()
            }
            task.startsWith("engine:") -> {
                val parts = task.removePrefix("engine:").split(":", limit = 2)
                val engineNum = parts.getOrNull(0)?.toIntOrNull() ?: 1
                val subTask = parts.getOrNull(1) ?: task
                executeEngineTask(engineNum, subTask)
            }
            task == "initialize_all" -> {
                initializeEngine()
                controllerState
            }
            task == "audit_engines" -> {
                EngineState.COMPLETED
            }
            else -> {
                EngineState.COMPLETED
            }
        }

        controllerState = resultState
        updateEcosystemState()
        return resultState
    }

    /**
     * Returns the current lifecycle status of the controller.
     */
    override fun getStatus(): EngineState = controllerState

    // ── Cinematic Pipeline Orchestration (Start / Stop / Pause / Resume) ──

    /**
     * Starts and orchestrates the 20-engine cinematic production pipeline sequentially
     * using the ordered sequence from [EngineRegistry].
     */
    @JvmOverloads
    fun startPipeline(
        taskDirective: String = "execute_cinema_production",
        targetPhases: List<String>? = null
    ): EngineState {
        pipelineStoppedRequested.set(false)
        pipelineActive.set(true)
        _isPipelineRunning.value = true
        _pipelineProgressPercent.value = 0
        controllerState = EngineState.Running
        updateEcosystemState()

        val pipelineEngines: List<ProjectFactory> = if (targetPhases.isNullOrEmpty()) {
            (1..ProjectFactory.TOTAL_CINEMA_ENGINES).mapNotNull { engines[it] }
        } else {
            targetPhases.flatMap { phase -> registry.getEnginesByPhase(phase) }.ifEmpty {
                (1..ProjectFactory.TOTAL_CINEMA_ENGINES).mapNotNull { engines[it] }
            }
        }

        val totalSteps = pipelineEngines.size.coerceAtLeast(1)
        var finalState: EngineState = EngineState.COMPLETED

        for ((index, engine) in pipelineEngines.withIndex()) {
            if (pipelineStoppedRequested.get()) {
                finalState = EngineState.Stopped
                break
            }

            if (engine.getStatus() is EngineState.Stopped) {
                engine.initializeEngine()
            }

            val stepResult = engine.executeTask(taskDirective)
            if (stepResult is EngineState.ERROR || stepResult is EngineState.Error) {
                finalState = stepResult
                break
            }

            _pipelineProgressPercent.value = (((index + 1) * 100) / totalSteps).coerceIn(0, 100)
        }

        pipelineActive.set(false)
        _isPipelineRunning.value = false
        controllerState = if (pipelineStoppedRequested.get()) EngineState.Stopped else finalState
        updateEcosystemState()
        return controllerState
    }

    /**
     * Stops the cinematic pipeline immediately and transitions active engines to [EngineState.Stopped].
     */
    fun stopPipeline(): EngineState {
        pipelineStoppedRequested.set(true)
        pipelineActive.set(false)
        _isPipelineRunning.value = false

        engines.values.forEach { engine ->
            if (engine is CinemaEngineContract) {
                engine.stopEngine()
            }
        }

        controllerState = EngineState.Stopped
        updateEcosystemState()
        return controllerState
    }

    /**
     * Pauses all engines in the pipeline, transitioning them to [EngineState.Paused].
     */
    fun pausePipeline(): EngineState {
        engines.values.forEach { engine ->
            if (engine is CinemaEngineContract) {
                engine.pauseEngine()
            }
        }
        controllerState = EngineState.Paused
        updateEcosystemState()
        return controllerState
    }

    /**
     * Resumes paused engines in the pipeline, transitioning them back to [EngineState.Running].
     */
    fun resumePipeline(): EngineState {
        pipelineStoppedRequested.set(false)
        engines.values.forEach { engine ->
            if (engine is CinemaEngineContract && engine.getStatus() is EngineState.Paused) {
                engine.resumeEngine()
            }
        }
        controllerState = EngineState.Running
        updateEcosystemState()
        return controllerState
    }

    fun isPipelineActive(): Boolean = pipelineActive.get()

    // ── Task Queueing APIs ──

    /**
     * Enqueues a task for a designated engine.
     */
    fun queueTask(engineNumber: Int, task: String): QueuedCinemaTask {
        val queuedTask = QueuedCinemaTask(
            engineNumber = engineNumber,
            task = task
        )
        taskQueue.add(queuedTask)
        updateEcosystemState()
        return queuedTask
    }

    /**
     * Enqueues a general studio task.
     */
    fun queueTask(task: String): QueuedCinemaTask = queueTask(engineNumber = 1, task = task)

    /**
     * Processes all pending tasks in the FIFO task queue.
     */
    fun processQueue(): List<QueuedCinemaTask> {
        val processedTasks = mutableListOf<QueuedCinemaTask>()
        while (!taskQueue.isEmpty()) {
            val taskItem = taskQueue.poll() ?: break
            val result = executeEngineTask(taskItem.engineNumber, taskItem.task)
            taskItem.isProcessed = true
            taskItem.resultState = result
            taskHistory.add(taskItem)
            processedTasks.add(taskItem)
        }
        updateEcosystemState()
        return processedTasks
    }

    /**
     * Returns the current number of tasks awaiting execution.
     */
    fun getQueueSize(): Int = taskQueue.size

    /**
     * Returns a snapshot of pending queued tasks.
     */
    fun getPendingTasks(): List<QueuedCinemaTask> = taskQueue.toList()

    /**
     * Returns the execution history of processed tasks.
     */
    fun getTaskHistory(): List<QueuedCinemaTask> = taskHistory.toList()

    /**
     * Clears all pending tasks in the queue.
     */
    fun clearQueue() {
        taskQueue.clear()
        updateEcosystemState()
    }

    // ── Extended Lifecycle & Ecosystem Monitoring Methods ──

    fun registerEngine(engineNumber: Int, engine: ProjectFactory) {
        attachTelemetry(engine)
        engines[engineNumber] = engine
        registry.registerEngine(engineNumber, engine)
        updateEcosystemState()
    }

    fun getEngine(engineNumber: Int): ProjectFactory? = engines[engineNumber]

    fun getAllEngines(): Map<Int, ProjectFactory> = engines.toMap()

    fun initializeEngine(engineNumber: Int): Result<Unit> {
        val engine = engines[engineNumber]
            ?: return Result.failure(IllegalArgumentException("Engine #$engineNumber not found"))
        return try {
            engine.initializeEngine()
            updateEcosystemState()
            Result.success(Unit)
        } catch (e: Exception) {
            updateEcosystemState()
            Result.failure(e)
        }
    }

    fun executeEngineTask(engineNumber: Int, task: String): EngineState {
        val engine = engines[engineNumber]
            ?: return EngineState.ERROR("Engine #$engineNumber is not registered")

        val state = if (engine is BaseEngine) {
            // BaseEngine automatically reports metrics into its attached telemetryLogger
            engine.executeTask(task)
        } else {
            val startMs = System.currentTimeMillis()
            val memBefore = EngineTelemetry.captureCurrentUsedMemoryMb()
            val resultState = engine.executeTask(task)
            val elapsedMs = System.currentTimeMillis() - startMs
            val memAfter = EngineTelemetry.captureCurrentUsedMemoryMb()
            val engineName = (engine as? CinemaEngineContract)?.engineName ?: "Engine #$engineNumber"
            telemetryLogger.logExecutionMetric(
                engineNumber = engineNumber,
                engineName = engineName,
                taskName = task,
                executionTimeMs = elapsedMs,
                memoryUsedMb = memAfter,
                memoryDeltaMb = memAfter - memBefore,
                state = resultState
            )
            resultState
        }

        updateEcosystemState()
        return state
    }

    // ── Telemetry Monitoring APIs ──

    fun getPerformanceSummary(): EngineTelemetrySummary = telemetryLogger.getTelemetrySummary()

    fun getEnginePerformanceMetrics(engineNumber: Int): List<EnginePerformanceMetric> =
        telemetryLogger.getMetricsForEngine(engineNumber)

    fun getAllPerformanceMetrics(): List<EnginePerformanceMetric> = telemetryLogger.getAllMetrics()

    fun clearTelemetry() {
        telemetryLogger.clearTelemetry()
        syncFallbackTelemetryFlows()
    }

    private fun syncFallbackTelemetryFlows() {
        if (telemetryLogger !is EngineTelemetry) {
            fallbackTelemetrySummaryFlow.value = telemetryLogger.getTelemetrySummary()
            fallbackMetricsFlow.value = telemetryLogger.getAllMetrics()
            fallbackLifecycleEventsFlow.value = telemetryLogger.getLifecycleEvents()
        }
    }

    private fun attachTelemetry(engine: ProjectFactory) {
        if (engine is BaseEngine &&
            (engine.telemetryLogger == null || engine.telemetryLogger === registry.telemetryLogger)
        ) {
            engine.telemetryLogger = telemetryLogger
        }
    }

    fun getEngineStatus(engineNumber: Int): EngineState {
        return engines[engineNumber]?.getStatus() ?: EngineState.IDLE
    }

    fun getAllEngineStatuses(): Map<Int, EngineState> {
        return engines.mapValues { it.value.getStatus() }
    }

    fun getIdleEngineCount(): Int {
        return engines.values.count {
            val s = it.getStatus()
            s is EngineState.IDLE || s is EngineState.Initialized
        }
    }

    fun getRunningEngineCount(): Int {
        return engines.values.count {
            val s = it.getStatus()
            s is EngineState.RUNNING || s is EngineState.Running
        }
    }

    fun getCompletedEngineCount(): Int {
        return engines.values.count { it.getStatus() is EngineState.COMPLETED }
    }

    fun getErrorEngineCount(): Int {
        return engines.values.count {
            val s = it.getStatus()
            s is EngineState.ERROR || s is EngineState.Error
        }
    }

    fun getEcosystemSummary(): StudioEcosystemSummary {
        val total = engines.size
        val idle = getIdleEngineCount()
        val running = getRunningEngineCount()
        val completed = getCompletedEngineCount()
        val errors = getErrorEngineCount()
        val healthy = idle + completed
        val health = if (total > 0) (healthy * 100) / total else 0

        return StudioEcosystemSummary(
            totalEngines = total,
            idleEngines = idle,
            runningEngines = running,
            completedEngines = completed,
            errorEngines = errors,
            queueSize = taskQueue.size,
            overallHealthPercent = health,
            controllerState = controllerState
        )
    }

    /**
     * Provides a consolidated status summary of the 20 cinema engines for dashboard presentation.
     */
    fun getStatusSummaryForDashboard(): DashboardStatusSummary {
        val total = engines.size
        val idle = getIdleEngineCount()
        val running = getRunningEngineCount()
        val completed = getCompletedEngineCount()
        val errors = getErrorEngineCount()
        val healthy = idle + completed
        val health = if (total > 0) (healthy * 100) / total else 0

        return DashboardStatusSummary(
            totalEngines = total,
            idleCount = idle,
            runningCount = running,
            completedCount = completed,
            errorCount = errors,
            queuedTasksCount = taskQueue.size,
            overallHealthPercent = health,
            controllerStatus = controllerState,
            engineStatuses = getAllEngineStatuses(),
            timestamp = System.currentTimeMillis()
        )
    }

    /**
     * Alias providing the dashboard status summary.
     */
    fun getDashboardStatusSummary(): DashboardStatusSummary = getStatusSummaryForDashboard()

    fun getHealthSnapshots(): List<EngineHealthInfo> {
        return engines.map { (number, engine) ->
            val status = engine.getStatus()
            val (name, cat, lastTask) = when (engine) {
                is BaseEngine -> Triple(engine.engineName, engine.category, engine.lastTaskExecuted)
                is CinemaEngineContract -> Triple(engine.engineName, engine.category, null)
                else -> Triple("Engine #$number", "Cinema Module", null)
            }
            val errMsg = when (status) {
                is EngineState.ERROR -> status.message
                is EngineState.Error -> status.message
                else -> null
            }
            EngineHealthInfo(
                engineNumber = number,
                name = name,
                category = cat,
                state = status,
                lastTaskExecuted = lastTask,
                lastError = errMsg
            )
        }.sortedBy { it.engineNumber }
    }

    fun resetAllEngines() {
        pipelineStoppedRequested.set(false)
        pipelineActive.set(false)
        _isPipelineRunning.value = false
        _pipelineProgressPercent.value = 0

        engines.values.forEach { engine ->
            if (engine is BaseEngine) {
                engine.reset()
            } else if (engine is CinemaEngineContract) {
                engine.releaseEngine()
            }
        }
        controllerState = EngineState.IDLE
        clearQueue()
        updateEcosystemState()
    }

    private fun updateEcosystemState() {
        _studioStateFlow.value = getEcosystemSummary()
        syncFallbackTelemetryFlows()
    }
}
