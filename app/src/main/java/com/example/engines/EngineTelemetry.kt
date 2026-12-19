package com.example.engines

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Snapshot of a single performance measurement for one of the 20 cinematic engines.
 */
data class EnginePerformanceMetric(
    val engineNumber: Int,
    val engineName: String,
    val taskName: String,
    val executionTimeMs: Long,
    val memoryUsedMb: Double,
    val memoryDeltaMb: Double,
    val state: EngineState,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Structured telemetry event for engine lifecycle transitions.
 */
data class EngineLifecycleTelemetryEvent(
    val engineNumber: Int,
    val engineName: String,
    val state: EngineState,
    val message: String,
    val memoryUsedMb: Double,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Consolidated telemetry summary consumed by [EngineController] and studio dashboards.
 */
data class EngineTelemetrySummary(
    val totalTasksRecorded: Int = 0,
    val averageExecutionTimeMs: Double = 0.0,
    val totalExecutionTimeMs: Long = 0L,
    val slowestEngineNumber: Int? = null,
    val slowestExecutionTimeMs: Long = 0L,
    val currentHeapMemoryMb: Double = 0.0,
    val peakHeapMemoryMb: Double = 0.0,
    val activeMonitoredEngines: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * EngineTelemetryLogger
 *
 * Standardized logging interface for each of the 20 cinematic engines to report
 * real-time execution time, memory utilization, and lifecycle events to [EngineController].
 */
interface EngineTelemetryLogger {
    fun logExecutionMetric(
        engineNumber: Int,
        engineName: String,
        taskName: String,
        executionTimeMs: Long,
        memoryUsedMb: Double,
        memoryDeltaMb: Double = 0.0,
        state: EngineState
    )

    fun logLifecycleEvent(
        engineNumber: Int,
        engineName: String,
        state: EngineState,
        message: String
    )

    fun getMetricsForEngine(engineNumber: Int): List<EnginePerformanceMetric>

    fun getAllMetrics(): List<EnginePerformanceMetric>

    fun getLifecycleEvents(): List<EngineLifecycleTelemetryEvent>

    fun getTelemetrySummary(): EngineTelemetrySummary

    fun clearTelemetry()
}

/**
 * Scoped handle bound to a single cinematic engine (1..20) for zero-boilerplate
 * real-time metric and lifecycle logging via [EngineTelemetry].
 */
class ScopedEngineTelemetry internal constructor(
    private val engineNumber: Int,
    private val engineName: String,
    private val telemetry: EngineTelemetry
) {
    fun logExecution(
        taskName: String,
        executionTimeMs: Long,
        memoryUsedMb: Double,
        memoryDeltaMb: Double = 0.0,
        state: EngineState = EngineState.COMPLETED
    ) {
        telemetry.logExecutionMetric(
            engineNumber = engineNumber,
            engineName = engineName,
            taskName = taskName,
            executionTimeMs = executionTimeMs,
            memoryUsedMb = memoryUsedMb,
            memoryDeltaMb = memoryDeltaMb,
            state = state
        )
    }

    fun logLifecycle(state: EngineState, message: String) {
        telemetry.logLifecycleEvent(
            engineNumber = engineNumber,
            engineName = engineName,
            state = state,
            message = message
        )
    }

    fun <T> measureTask(
        taskName: String,
        stateResolver: (T) -> EngineState = { EngineState.COMPLETED },
        block: () -> T
    ): T {
        val startMs = System.currentTimeMillis()
        val memBefore = EngineTelemetry.captureCurrentUsedMemoryMb()
        return try {
            val result = block()
            val elapsedMs = System.currentTimeMillis() - startMs
            val memAfter = EngineTelemetry.captureCurrentUsedMemoryMb()
            logExecution(
                taskName = taskName,
                executionTimeMs = elapsedMs,
                memoryUsedMb = memAfter,
                memoryDeltaMb = memAfter - memBefore,
                state = stateResolver(result)
            )
            result
        } catch (t: Throwable) {
            val elapsedMs = System.currentTimeMillis() - startMs
            val memAfter = EngineTelemetry.captureCurrentUsedMemoryMb()
            logExecution(
                taskName = taskName,
                executionTimeMs = elapsedMs,
                memoryUsedMb = memAfter,
                memoryDeltaMb = memAfter - memBefore,
                state = EngineState.ERROR(t.message ?: "Execution failed")
            )
            throw t
        }
    }

    fun getMetrics(): List<EnginePerformanceMetric> = telemetry.getMetricsForEngine(engineNumber)
}

/**
 * EngineTelemetry
 *
 * Thread-safe telemetry class providing a standardized logging interface ([EngineTelemetryLogger])
 * and per-engine scoped loggers for all 20 cinematic engines to capture real-time
 * execution time and JVM/ART heap memory metrics.
 */
@Singleton
open class EngineTelemetry(
    private val maxEntriesPerEngine: Int
) : EngineTelemetryLogger {

    @Inject
    constructor() : this(maxEntriesPerEngine = 100)

    private val perEngineMetrics = ConcurrentHashMap<Int, CopyOnWriteArrayList<EnginePerformanceMetric>>()
    private val allMetrics = CopyOnWriteArrayList<EnginePerformanceMetric>()
    private val lifecycleEvents = CopyOnWriteArrayList<EngineLifecycleTelemetryEvent>()

    @Volatile
    private var peakMemoryMb: Double = captureCurrentUsedMemoryMb()

    private val _telemetrySummaryFlow = MutableStateFlow(computeSummary())
    val telemetrySummaryFlow: StateFlow<EngineTelemetrySummary> = _telemetrySummaryFlow.asStateFlow()

    private val _metricsFlow = MutableStateFlow<List<EnginePerformanceMetric>>(emptyList())
    val metricsFlow: StateFlow<List<EnginePerformanceMetric>> = _metricsFlow.asStateFlow()

    private val _lifecycleEventsFlow = MutableStateFlow<List<EngineLifecycleTelemetryEvent>>(emptyList())
    val lifecycleEventsFlow: StateFlow<List<EngineLifecycleTelemetryEvent>> = _lifecycleEventsFlow.asStateFlow()

    /**
     * Returns a standardized per-engine logging handle for one of the 20 cinematic engines.
     */
    fun forEngine(engineNumber: Int, engineName: String): ScopedEngineTelemetry {
        return ScopedEngineTelemetry(engineNumber, engineName, this)
    }

    /**
     * Executes [block], measures wall-clock duration and heap memory delta automatically,
     * and records the resulting [EnginePerformanceMetric].
     */
    fun measureAndLog(
        engineNumber: Int,
        engineName: String,
        taskName: String,
        block: () -> EngineState
    ): EngineState {
        return forEngine(engineNumber, engineName).measureTask(
            taskName = taskName,
            stateResolver = { it },
            block = block
        )
    }

    override fun logExecutionMetric(
        engineNumber: Int,
        engineName: String,
        taskName: String,
        executionTimeMs: Long,
        memoryUsedMb: Double,
        memoryDeltaMb: Double,
        state: EngineState
    ) {
        val normalizedMem = max(0.0, (memoryUsedMb * 100.0).roundToInt() / 100.0)
        val normalizedDelta = (memoryDeltaMb * 100.0).roundToInt() / 100.0
        if (normalizedMem > peakMemoryMb) {
            peakMemoryMb = normalizedMem
        }

        val metric = EnginePerformanceMetric(
            engineNumber = engineNumber,
            engineName = engineName,
            taskName = taskName,
            executionTimeMs = max(0L, executionTimeMs),
            memoryUsedMb = normalizedMem,
            memoryDeltaMb = normalizedDelta,
            state = state
        )

        val engineList = perEngineMetrics.getOrPut(engineNumber) { CopyOnWriteArrayList() }
        engineList.add(metric)
        while (engineList.size > maxEntriesPerEngine) {
            engineList.removeAt(0)
        }

        allMetrics.add(metric)
        while (allMetrics.size > maxEntriesPerEngine * ProjectFactory.TOTAL_CINEMA_ENGINES) {
            allMetrics.removeAt(0)
        }

        safeLogInfo(
            "Telemetry[#$engineNumber $engineName] task='$taskName' duration=${executionTimeMs}ms mem=${normalizedMem}MB (delta=${normalizedDelta}MB) state=${state.stateLabel}"
        )

        _metricsFlow.value = allMetrics.toList()
        _telemetrySummaryFlow.value = computeSummary()
    }

    override fun logLifecycleEvent(
        engineNumber: Int,
        engineName: String,
        state: EngineState,
        message: String
    ) {
        val currentMem = captureCurrentUsedMemoryMb()
        if (currentMem > peakMemoryMb) {
            peakMemoryMb = currentMem
        }

        val event = EngineLifecycleTelemetryEvent(
            engineNumber = engineNumber,
            engineName = engineName,
            state = state,
            message = message,
            memoryUsedMb = currentMem
        )
        lifecycleEvents.add(event)
        while (lifecycleEvents.size > maxEntriesPerEngine * 4) {
            lifecycleEvents.removeAt(0)
        }

        safeLogInfo("Lifecycle[#$engineNumber $engineName] ${state.stateLabel}: $message (mem=${currentMem}MB)")
        _lifecycleEventsFlow.value = lifecycleEvents.toList()
    }

    override fun getMetricsForEngine(engineNumber: Int): List<EnginePerformanceMetric> {
        return perEngineMetrics[engineNumber]?.toList() ?: emptyList()
    }

    fun getAverageExecutionTimeMs(engineNumber: Int): Double {
        val entries = perEngineMetrics[engineNumber]?.toList().orEmpty()
        if (entries.isEmpty()) return 0.0
        val avg = entries.map { it.executionTimeMs }.average()
        return (avg * 100.0).roundToInt() / 100.0
    }

    fun getLatestMemoryUsageMb(engineNumber: Int): Double {
        return perEngineMetrics[engineNumber]?.lastOrNull()?.memoryUsedMb ?: 0.0
    }

    override fun getAllMetrics(): List<EnginePerformanceMetric> {
        return allMetrics.toList()
    }

    override fun getLifecycleEvents(): List<EngineLifecycleTelemetryEvent> {
        return lifecycleEvents.toList()
    }

    override fun getTelemetrySummary(): EngineTelemetrySummary {
        return computeSummary()
    }

    override fun clearTelemetry() {
        perEngineMetrics.clear()
        allMetrics.clear()
        lifecycleEvents.clear()
        peakMemoryMb = captureCurrentUsedMemoryMb()
        _metricsFlow.value = emptyList()
        _lifecycleEventsFlow.value = emptyList()
        _telemetrySummaryFlow.value = computeSummary()
    }

    private fun computeSummary(): EngineTelemetrySummary {
        val snapshot = allMetrics.toList()
        val totalCount = snapshot.size
        val totalDuration = snapshot.sumOf { it.executionTimeMs }
        val avgDuration = if (totalCount > 0) {
            ((totalDuration.toDouble() / totalCount) * 100.0).roundToInt() / 100.0
        } else {
            0.0
        }
        val slowest = snapshot.maxByOrNull { it.executionTimeMs }
        val currentMem = captureCurrentUsedMemoryMb()
        if (currentMem > peakMemoryMb) {
            peakMemoryMb = currentMem
        }

        return EngineTelemetrySummary(
            totalTasksRecorded = totalCount,
            averageExecutionTimeMs = avgDuration,
            totalExecutionTimeMs = totalDuration,
            slowestEngineNumber = slowest?.engineNumber,
            slowestExecutionTimeMs = slowest?.executionTimeMs ?: 0L,
            currentHeapMemoryMb = currentMem,
            peakHeapMemoryMb = (peakMemoryMb * 100.0).roundToInt() / 100.0,
            activeMonitoredEngines = perEngineMetrics.size
        )
    }

    private fun safeLogInfo(msg: String) {
        try {
            Log.i("EngineTelemetry", msg)
        } catch (_: Throwable) {
            // Safe fallback on pure JVM unit tests
        }
    }

    companion object {
        /**
         * Captures used JVM/ART heap memory in megabytes (MB).
         */
        fun captureCurrentUsedMemoryMb(): Double {
            val runtime = Runtime.getRuntime()
            val usedBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
            val usedMb = usedBytes / (1024.0 * 1024.0)
            return (usedMb * 100.0).roundToInt() / 100.0
        }
    }
}

/**
 * Default implementation alias subclass for backward compatibility with existing callers
 * and telemetry test suites.
 */
open class DefaultEngineTelemetryLogger(
    maxEntriesPerEngine: Int = 100
) : EngineTelemetry(maxEntriesPerEngine) {

    companion object {
        fun captureCurrentUsedMemoryMb(): Double = EngineTelemetry.captureCurrentUsedMemoryMb()
    }
}
