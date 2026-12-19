package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engines.BaseEngine
import com.example.engines.EngineController
import com.example.engines.EngineLifecycleTelemetryEvent
import com.example.engines.EnginePerformanceMetric
import com.example.engines.EngineScalingManager
import com.example.engines.EngineState
import com.example.engines.ProjectFactory
import com.example.engines.ScalingDecisionEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Severity classification for per-engine telemetry and execution log entries.
 */
enum class EngineLogSeverity(val badge: String) {
    INFO("INFO"),
    DEBUG("DEBUG"),
    METRIC("METRIC"),
    LIFECYCLE("EVENT"),
    SCALING("SCALE"),
    ERROR("ERROR")
}

/**
 * Filter categories for [com.example.ui.components.EngineScalingEventLog].
 */
enum class ScalingEventLogFilter {
    ALL,
    PRIORITY_SHIFTS,
    RESOURCE_REALLOCATIONS,
    TELEMETRY_LOGS
}

/**
 * Structured log entry surfaced by [EngineTelemetryViewModel] for each of the 20 cinema engines.
 */
data class EngineTelemetryLogEntry(
    val id: String,
    val engineNumber: Int,
    val timestampMs: Long,
    val severity: EngineLogSeverity,
    val source: String,
    val message: String
)

/**
 * EngineTelemetryViewModel
 *
 * Dedicated ViewModel that queries and streams per-engine detailed execution logs,
 * performance metric records, and lifecycle events from [EngineController] and
 * [com.example.engines.EngineTelemetryLogger]. Supplies the last 10 log entries
 * for each of the 20 independent engines to [com.example.ui.components.EngineStatusDashboard].
 */
class EngineTelemetryViewModel(application: Application) : AndroidViewModel(application) {

    @Volatile
    private var engineController: EngineController = EngineController()
    @Volatile
    private var scalingManager: EngineScalingManager? = null
    private var telemetryObserverJob: Job? = null
    private var scalingObserverJob: Job? = null

    private val _engineLogsMap = MutableStateFlow<Map<Int, List<EngineTelemetryLogEntry>>>(emptyMap())
    val engineLogsMap: StateFlow<Map<Int, List<EngineTelemetryLogEntry>>> = _engineLogsMap.asStateFlow()

    private val _expandedLogEngines = MutableStateFlow<Set<Int>>(emptySet())
    val expandedLogEngines: StateFlow<Set<Int>> = _expandedLogEngines.asStateFlow()

    private val _scalingEvents = MutableStateFlow<List<ScalingDecisionEvent>>(emptyList())
    val scalingEvents: StateFlow<List<ScalingDecisionEvent>> = _scalingEvents.asStateFlow()

    private val _scalingLogEntries = MutableStateFlow<List<EngineTelemetryLogEntry>>(emptyList())
    val scalingLogEntries: StateFlow<List<EngineTelemetryLogEntry>> = _scalingLogEntries.asStateFlow()

    init {
        startObservingTelemetry()
        refreshAllEngineLogs()
    }

    /**
     * Binds the live studio [EngineController] so detailed logs reflect real engine
     * execution logs, telemetry metrics, and lifecycle events across all 20 engines.
     */
    fun attachEngineController(controller: EngineController) {
        val changed = engineController !== controller
        engineController = controller
        if (changed || telemetryObserverJob == null || telemetryObserverJob?.isActive != true) {
            startObservingTelemetry()
        }
        refreshAllEngineLogs()
    }

    /**
     * Binds an [EngineScalingManager] so live resource reallocation events and priority shifts
     * stream directly through [EngineTelemetryViewModel] alongside per-engine telemetry logs.
     */
    fun attachScalingManager(manager: EngineScalingManager) {
        val changed = scalingManager !== manager
        scalingManager = manager
        if (changed || scalingObserverJob == null || scalingObserverJob?.isActive != true) {
            startObservingScaling(manager)
        }
        refreshScalingEventsFromManager()
    }

    fun getEngineController(): EngineController = engineController

    private fun startObservingTelemetry() {
        telemetryObserverJob?.cancel()
        val controller = engineController
        telemetryObserverJob = viewModelScope.launch {
            combine(
                controller.telemetryMetricsFlow,
                controller.telemetryLifecycleEventsFlow
            ) { metrics, events -> metrics.size to events.size }
                .collect {
                    refreshAllEngineLogs()
                }
        }
    }

    private fun startObservingScaling(manager: EngineScalingManager) {
        scalingObserverJob?.cancel()
        scalingObserverJob = viewModelScope.launch {
            manager.scalingEventsFlow.collect { events ->
                _scalingEvents.value = events.asReversed()
                rebuildScalingLogEntries()
            }
        }
    }

    /**
     * Toggles the 'Detailed Logs' expansion panel for the specified [engineNumber]
     * and refreshes its latest log entries when opened.
     */
    fun toggleDetailedLogs(engineNumber: Int) {
        val current = _expandedLogEngines.value
        val updated = if (engineNumber in current) {
            current - engineNumber
        } else {
            refreshEngineLogs(engineNumber)
            current + engineNumber
        }
        _expandedLogEngines.value = updated
    }

    fun isDetailedLogsExpanded(engineNumber: Int): Boolean = engineNumber in _expandedLogEngines.value

    /**
     * Retrieves the last [limit] (default 10) real log entries for [engineNumber]
     * from its [BaseEngine.executionLogs], recorded [EnginePerformanceMetric] entries,
     * and [EngineLifecycleTelemetryEvent] transitions, sorted newest-first.
     */
    fun getLastLogsForEngine(
        engineNumber: Int,
        limit: Int = MAX_DETAILED_LOG_ENTRIES
    ): List<EngineTelemetryLogEntry> {
        val controller = engineController
        val combined = mutableListOf<IndexedLogEntry>()
        var sequence = 0L

        // 1. Direct BaseEngine execution logs ([timestamp] [LEVEL] message)
        val engine = controller.getEngine(engineNumber)
        if (engine is BaseEngine) {
            engine.executionLogs.forEachIndexed { idx, rawLine ->
                val parsed = parseRawExecutionLog(
                    engineNumber = engineNumber,
                    rawLine = rawLine,
                    fallbackIndex = idx
                )
                combined.add(IndexedLogEntry(entry = parsed, order = sequence++))
            }
        }

        // 2. Recorded EnginePerformanceMetric entries from EngineTelemetryLogger
        val metrics = controller.getEnginePerformanceMetrics(engineNumber)
        metrics.forEachIndexed { idx, metric ->
            combined.add(
                IndexedLogEntry(
                    entry = metricToLogEntry(metric, idx),
                    order = sequence++
                )
            )
        }

        // 3. Recorded EngineLifecycleTelemetryEvent transitions for this engine
        val lifecycleEvents = controller.telemetryLogger.getLifecycleEvents()
            .filter { it.engineNumber == engineNumber }
        lifecycleEvents.forEachIndexed { idx, event ->
            combined.add(
                IndexedLogEntry(
                    entry = lifecycleEventToLogEntry(event, idx),
                    order = sequence++
                )
            )
        }

        return combined
            .sortedWith(
                compareByDescending<IndexedLogEntry> { it.entry.timestampMs }
                    .thenByDescending { it.order }
            )
            .take(limit.coerceAtLeast(0))
            .map { it.entry }
    }

    /**
     * Refreshes the last 10 log entries for a single engine and updates [engineLogsMap].
     */
    fun refreshEngineLogs(engineNumber: Int) {
        val updated = _engineLogsMap.value.toMutableMap()
        updated[engineNumber] = getLastLogsForEngine(engineNumber, MAX_DETAILED_LOG_ENTRIES)
        _engineLogsMap.value = updated
    }

    /**
     * Refreshes the last 10 log entries for all 20 independent cinema engines.
     */
    fun refreshAllEngineLogs() {
        val refreshed = LinkedHashMap<Int, List<EngineTelemetryLogEntry>>(ProjectFactory.TOTAL_CINEMA_ENGINES)
        for (engineNumber in 1..ProjectFactory.TOTAL_CINEMA_ENGINES) {
            refreshed[engineNumber] = getLastLogsForEngine(engineNumber, MAX_DETAILED_LOG_ENTRIES)
        }
        _engineLogsMap.value = refreshed
        rebuildScalingLogEntries()
    }

    /**
     * Refreshes both per-engine telemetry logs and live scaling reallocation events.
     */
    fun refreshScalingAndTelemetryLogs() {
        refreshScalingEventsFromManager()
        refreshAllEngineLogs()
    }

    /**
     * Retrieves the most recent telemetry log entries across a set of impacted engines
     * (e.g., boosted, throttled, or suspended engines in a [ScalingDecisionEvent]).
     */
    fun getRecentTelemetryLogsForEngines(
        engineNumbers: Collection<Int>,
        limit: Int = MAX_CORRELATED_LOGS_PER_EVENT
    ): List<EngineTelemetryLogEntry> {
        if (engineNumbers.isEmpty()) return emptyList()
        val logsByEngine = _engineLogsMap.value
        return engineNumbers
            .distinct()
            .flatMap { engineNum -> logsByEngine[engineNum].orEmpty() }
            .sortedByDescending { it.timestampMs }
            .take(limit.coerceAtLeast(0))
    }

    private fun refreshScalingEventsFromManager() {
        val manager = scalingManager ?: return
        _scalingEvents.value = manager.getScalingHistory().asReversed()
        rebuildScalingLogEntries()
    }

    private fun rebuildScalingLogEntries() {
        val combined = mutableListOf<IndexedLogEntry>()
        var sequence = 0L

        // 1. Scaling manager reallocation & priority shift events
        _scalingEvents.value.forEachIndexed { idx, event ->
            combined.add(
                IndexedLogEntry(
                    entry = scalingDecisionToLogEntry(event, idx),
                    order = sequence++
                )
            )
        }

        // 2. Recent telemetry logs across all 20 engines
        _engineLogsMap.value.values.flatten().forEach { entry ->
            combined.add(IndexedLogEntry(entry = entry, order = sequence++))
        }

        _scalingLogEntries.value = combined
            .sortedWith(
                compareByDescending<IndexedLogEntry> { it.entry.timestampMs }
                    .thenByDescending { it.order }
            )
            .take(MAX_UNIFIED_SCALING_LOG_ENTRIES)
            .map { it.entry }
    }

    private fun scalingDecisionToLogEntry(
        event: ScalingDecisionEvent,
        index: Int
    ): EngineTelemetryLogEntry {
        val sourceLabel = if (event.isPriorityShift) "Priority Shift" else "Resource Rebalance"
        val primaryEngine = event.boostedEngineNumbers.firstOrNull()
            ?: event.suspendedEngineNumbers.firstOrNull()
            ?: event.throttledEngineNumbers.firstOrNull()
            ?: 20
        val severity = if (event.suspendedEngineNumbers.isNotEmpty()) {
            EngineLogSeverity.ERROR
        } else {
            EngineLogSeverity.SCALING
        }
        return EngineTelemetryLogEntry(
            id = "scaling_${event.eventId}_${event.timestampMs}_$index",
            engineNumber = primaryEngine,
            timestampMs = event.timestampMs,
            severity = severity,
            source = sourceLabel,
            message = event.summary
        )
    }

    private fun parseRawExecutionLog(
        engineNumber: Int,
        rawLine: String,
        fallbackIndex: Int
    ): EngineTelemetryLogEntry {
        val match = RAW_LOG_REGEX.matchEntire(rawLine.trim())
        return if (match != null) {
            val timestampMs = match.groupValues[1].toLongOrNull() ?: 0L
            val level = match.groupValues[2].uppercase(Locale.US)
            val body = match.groupValues[3].trim()
            val severity = when (level) {
                "ERROR" -> EngineLogSeverity.ERROR
                "DEBUG" -> EngineLogSeverity.DEBUG
                else -> EngineLogSeverity.INFO
            }
            EngineTelemetryLogEntry(
                id = "exec_${engineNumber}_${timestampMs}_$fallbackIndex",
                engineNumber = engineNumber,
                timestampMs = timestampMs,
                severity = severity,
                source = "Engine Log",
                message = body
            )
        } else {
            EngineTelemetryLogEntry(
                id = "exec_${engineNumber}_raw_$fallbackIndex",
                engineNumber = engineNumber,
                timestampMs = 0L,
                severity = EngineLogSeverity.INFO,
                source = "Engine Log",
                message = rawLine.trim()
            )
        }
    }

    private fun metricToLogEntry(
        metric: EnginePerformanceMetric,
        index: Int
    ): EngineTelemetryLogEntry {
        val isError = metric.state is EngineState.ERROR || metric.state is EngineState.Error
        val stateLabel = when (val st = metric.state) {
            is EngineState.ERROR -> "ERROR: ${st.message}"
            is EngineState.Error -> "ERROR: ${st.message}"
            else -> st::class.simpleName ?: "COMPLETED"
        }
        val memFormatted = String.format(Locale.US, "%.1fMB", metric.memoryUsedMb)
        return EngineTelemetryLogEntry(
            id = "metric_${metric.engineNumber}_${metric.timestamp}_$index",
            engineNumber = metric.engineNumber,
            timestampMs = metric.timestamp,
            severity = if (isError) EngineLogSeverity.ERROR else EngineLogSeverity.METRIC,
            source = "Telemetry",
            message = "Task '${metric.taskName}' -> $stateLabel (${metric.executionTimeMs} ms • $memFormatted)"
        )
    }

    private fun lifecycleEventToLogEntry(
        event: EngineLifecycleTelemetryEvent,
        index: Int
    ): EngineTelemetryLogEntry {
        val isError = event.state is EngineState.ERROR || event.state is EngineState.Error
        val stateName = event.state::class.simpleName ?: "STATE"
        val detail = event.message.ifBlank { stateName }
        return EngineTelemetryLogEntry(
            id = "lifecycle_${event.engineNumber}_${event.timestamp}_$index",
            engineNumber = event.engineNumber,
            timestampMs = event.timestamp,
            severity = if (isError) EngineLogSeverity.ERROR else EngineLogSeverity.LIFECYCLE,
            source = "Lifecycle",
            message = "[$stateName] $detail"
        )
    }

    private data class IndexedLogEntry(
        val entry: EngineTelemetryLogEntry,
        val order: Long
    )

    companion object {
        const val MAX_DETAILED_LOG_ENTRIES = 10
        const val MAX_CORRELATED_LOGS_PER_EVENT = 6
        const val MAX_UNIFIED_SCALING_LOG_ENTRIES = 60
        private val RAW_LOG_REGEX = Regex("""^\[(\d+)]\s+\[([A-Za-z]+)]\s+(.*)$""")
    }
}
