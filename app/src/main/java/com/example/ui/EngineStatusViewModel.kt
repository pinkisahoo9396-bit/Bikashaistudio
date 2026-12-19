package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticItem
import com.example.diagnostic.EngineDiagnosticManager
import com.example.diagnostic.EngineDiagnosticReport
import com.example.engines.BaseEngine
import com.example.engines.EngineController
import com.example.engines.EngineLifecycleTelemetryEvent
import com.example.engines.EngineState
import com.example.engines.IndividualCinematicEngine
import com.example.engines.ProjectFactory
import com.example.engines.StandardCinemaEngine
import com.example.model.CinemaEnginesStatusSummary
import com.example.model.EngineStatus
import com.example.model.EngineStatusInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Real-time latency and uptime snapshot queried from [EngineController] and [com.example.engines.EngineTelemetry]
 * for a single cinematic engine.
 */
data class EngineTelemetrySnapshot(
    val engineNumber: Int,
    val latestLatencyMs: Long? = null,
    val averageLatencyMs: Double? = null,
    val sampleCount: Int = 0,
    val uptimeMs: Long = 0L,
    val uptimePercent: Double? = null,
    val initializedAtEpochMs: Long? = null,
    val lastMeasuredAtEpochMs: Long? = null
)

/**
 * EngineStatusViewModel
 *
 * Dedicated ViewModel for tracking, auditing, and managing the state of all 20 cinematic
 * engines across BIKASH AI STUDIO:
 * - Direct monitoring of implementation status, API connectivity, and Room persistence
 * - Live latency and uptime querying backed by [EngineController] and [com.example.engines.EngineTelemetry]
 * - Real-time execution tracking (running state, progress percent, execution logs)
 * - Filtering and search queries across engine states
 * - Dual compatibility with EngineStatusInfo and EngineDiagnosticReport for comprehensive UI coverage
 */
class EngineStatusViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CinemaAppDatabase.getDatabase(application)
    private val providerRegistry = GenerationProviderRegistry(database.providerConfigDao(), application)
    val diagnosticManager = EngineDiagnosticManager(application, database, providerRegistry)

    @Volatile
    private var engineController: EngineController = EngineController()
    private var telemetryObserverJob: Job? = null

    // Primary StateFlows tracking the 20 engines
    private val _engineStates = MutableStateFlow<List<EngineStatusInfo>>(emptyList())
    val engineStates: StateFlow<List<EngineStatusInfo>> = _engineStates.asStateFlow()

    private val _statusSummary = MutableStateFlow<CinemaEnginesStatusSummary?>(null)
    val statusSummary: StateFlow<CinemaEnginesStatusSummary?> = _statusSummary.asStateFlow()

    private val _diagnosticReport = MutableStateFlow<EngineDiagnosticReport?>(null)
    val diagnosticReport: StateFlow<EngineDiagnosticReport?> = _diagnosticReport.asStateFlow()

    private val _isAuditing = MutableStateFlow(false)
    val isAuditing: StateFlow<Boolean> = _isAuditing.asStateFlow()

    private val _isProbingTelemetry = MutableStateFlow(false)
    val isProbingTelemetry: StateFlow<Boolean> = _isProbingTelemetry.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<EngineStatus?>(null)
    val selectedStatusFilter: StateFlow<EngineStatus?> = _selectedStatusFilter.asStateFlow()

    private val _selectedFilter = MutableStateFlow<EngineAuditStatus?>(null)
    val selectedFilter: StateFlow<EngineAuditStatus?> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _expandedEngineNumber = MutableStateFlow<Int?>(null)
    val expandedEngineNumber: StateFlow<Int?> = _expandedEngineNumber.asStateFlow()

    init {
        startObservingTelemetry()
        runAudit()
    }

    /**
     * Attaches the shared studio [EngineController] so this dashboard streams live latency
     * and uptime telemetry directly from active studio engine executions.
     */
    fun attachEngineController(controller: EngineController) {
        val changed = engineController !== controller
        engineController = controller
        if (changed || telemetryObserverJob == null || telemetryObserverJob?.isActive != true) {
            startObservingTelemetry()
        }
        refreshTelemetryMetrics()
    }

    /**
     * Exposes the currently bound [EngineController] telemetry source.
     */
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
                    if (_engineStates.value.isNotEmpty()) {
                        refreshTelemetryMetrics()
                    }
                }
        }
    }

    /**
     * Queries genuine per-engine latency and uptime metrics from the bound [EngineController]
     * and its underlying [com.example.engines.EngineTelemetryLogger].
     */
    fun queryEngineTelemetry(
        engineNumber: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EngineTelemetrySnapshot {
        val controller = engineController
        val engine = controller.getEngine(engineNumber)
        val metrics = controller.getEnginePerformanceMetrics(engineNumber)
        val lifecycleEvents = controller.telemetryLogger.getLifecycleEvents()
            .filter { it.engineNumber == engineNumber }

        val sampleCount = metrics.size
        val latestMetric = metrics.lastOrNull()
        val baseEngineLastDuration = (engine as? BaseEngine)?.lastExecutionDurationMs?.takeIf { it > 0L }
        val latestLatencyMs: Long? = latestMetric?.executionTimeMs ?: baseEngineLastDuration
        val averageLatencyMs: Double? = when {
            sampleCount > 0 -> metrics.map { it.executionTimeMs }.average()
            latestLatencyMs != null -> latestLatencyMs.toDouble()
            else -> null
        }

        val engineInitEpoch = when (engine) {
            is StandardCinemaEngine -> engine.initializedAtEpochMs.takeIf { it > 0L }
            is IndividualCinematicEngine -> engine.initializedAtEpochMs.takeIf { it > 0L }
            else -> null
        }
        val firstHealthyLifecycleEpoch = lifecycleEvents
            .firstOrNull { isHealthyLifecycleEvent(it) }
            ?.timestamp
        val initializedAtEpochMs = engineInitEpoch ?: firstHealthyLifecycleEpoch

        val runtimeState = engine?.getStatus()
        val latestLifecycleState = lifecycleEvents.lastOrNull()?.state
        val isStopped = runtimeState is EngineState.Stopped || latestLifecycleState is EngineState.Stopped

        val uptimeMs = if (!isStopped && initializedAtEpochMs != null && initializedAtEpochMs > 0L) {
            (nowEpochMs - initializedAtEpochMs).coerceAtLeast(0L)
        } else {
            0L
        }

        val uptimePercent: Double? = when {
            sampleCount > 0 -> {
                val healthySamples = metrics.count {
                    it.state !is EngineState.ERROR && it.state !is EngineState.Error
                }
                (healthySamples.toDouble() / sampleCount.toDouble()) * 100.0
            }
            initializedAtEpochMs != null && !isStopped -> {
                val hasErrorState = runtimeState is EngineState.ERROR ||
                    runtimeState is EngineState.Error ||
                    latestLifecycleState is EngineState.ERROR ||
                    latestLifecycleState is EngineState.Error
                if (hasErrorState) 0.0 else 100.0
            }
            else -> null
        }

        return EngineTelemetrySnapshot(
            engineNumber = engineNumber,
            latestLatencyMs = latestLatencyMs,
            averageLatencyMs = averageLatencyMs,
            sampleCount = sampleCount,
            uptimeMs = uptimeMs,
            uptimePercent = uptimePercent,
            initializedAtEpochMs = initializedAtEpochMs,
            lastMeasuredAtEpochMs = latestMetric?.timestamp
        )
    }

    private fun isHealthyLifecycleEvent(event: EngineLifecycleTelemetryEvent): Boolean {
        return event.state !is EngineState.ERROR &&
            event.state !is EngineState.Error &&
            event.state !is EngineState.Stopped
    }

    /**
     * Re-queries live latency and uptime metrics across all 20 engines and updates state flows.
     */
    fun refreshTelemetryMetrics(nowEpochMs: Long = System.currentTimeMillis()) {
        val current = _engineStates.value
        if (current.isEmpty()) return

        val updatedEngines = current.map { info ->
            val snapshot = queryEngineTelemetry(info.engineNumber, nowEpochMs)
            info.copy(
                latencyMs = snapshot.latestLatencyMs,
                averageLatencyMs = snapshot.averageLatencyMs,
                telemetrySampleCount = snapshot.sampleCount,
                uptimeMs = snapshot.uptimeMs,
                uptimePercent = snapshot.uptimePercent,
                initializedAtEpochMs = snapshot.initializedAtEpochMs,
                lastMeasuredAtEpochMs = snapshot.lastMeasuredAtEpochMs,
                lastUpdatedTimestamp = nowEpochMs
            )
        }
        _engineStates.value = updatedEngines
        _statusSummary.value = _statusSummary.value?.let { existingSummary ->
            buildSummaryWithTelemetry(existingSummary, updatedEngines, nowEpochMs)
        }
    }

    /**
     * Runs a genuine lightweight telemetry health probe across all 20 registered engines
     * in [engineController] to initialize uptime tracking and capture live execution latency.
     */
    suspend fun probeEngineTelemetryDirect(nowEpochMs: Long? = null) {
        _isProbingTelemetry.value = true
        try {
            withContext(Dispatchers.Default) {
                val controller = engineController
                for (engineNum in 1..ProjectFactory.TOTAL_CINEMA_ENGINES) {
                    val engine = controller.getEngine(engineNum)
                    val alreadyInitialized = when (engine) {
                        is StandardCinemaEngine -> engine.initializedAtEpochMs > 0L
                        is IndividualCinematicEngine -> engine.initializedAtEpochMs > 0L
                        else -> false
                    }
                    if (!alreadyInitialized || engine?.getStatus() is EngineState.Stopped) {
                        controller.initializeEngine(engineNum)
                    }
                    controller.executeEngineTask(engineNum, "telemetry_health_probe")
                }
            }
            refreshTelemetryMetrics(nowEpochMs ?: System.currentTimeMillis())
        } finally {
            _isProbingTelemetry.value = false
        }
    }

    /**
     * Launches [probeEngineTelemetryDirect] asynchronously in [viewModelScope].
     */
    fun probeEngineTelemetry() {
        viewModelScope.launch {
            try {
                probeEngineTelemetryDirect()
            } catch (_: Exception) {
                // Keep existing state if probe fails
            }
        }
    }

    private fun buildSummaryWithTelemetry(
        base: CinemaEnginesStatusSummary,
        engines: List<EngineStatusInfo>,
        timestamp: Long
    ): CinemaEnginesStatusSummary {
        val measuredLatencies = engines.mapNotNull { it.averageLatencyMs ?: it.latencyMs?.toDouble() }
        val avgLatency = if (measuredLatencies.isNotEmpty()) measuredLatencies.average() else null
        val activeUptimeCount = engines.count { it.initializedAtEpochMs != null && it.uptimePercent != null }
        val totalSamples = engines.sumOf { it.telemetrySampleCount }
        return base.copy(
            engines = engines,
            averageLatencyMs = avgLatency,
            activeUptimeEngines = activeUptimeCount,
            totalTelemetrySamples = totalSamples,
            timestamp = timestamp
        )
    }

    /**
     * Synchronously executes the 20-engine programmatic audit and enriches each engine
     * with live latency and uptime metrics from the underlying engine telemetry store.
     */
    suspend fun auditDirect(projectId: String = "proj-mayaavi-01"): EngineDiagnosticReport {
        _isAuditing.value = true
        return try {
            val report = diagnosticManager.runFullDiagnostic(projectId)
            _diagnosticReport.value = report
            val nowEpochMs = System.currentTimeMillis()

            val infos = report.engineItems.map { item ->
                val existing = _engineStates.value.find { it.engineNumber == item.engineNumber }
                val snapshot = queryEngineTelemetry(item.engineNumber, nowEpochMs)
                EngineStatusInfo.fromDiagnosticItem(
                    item = item,
                    isRunning = existing?.isRunning ?: false,
                    progress = existing?.progress ?: 0f,
                    log = existing?.executionLog ?: "",
                    latencyMs = snapshot.latestLatencyMs,
                    averageLatencyMs = snapshot.averageLatencyMs,
                    telemetrySampleCount = snapshot.sampleCount,
                    uptimeMs = snapshot.uptimeMs,
                    uptimePercent = snapshot.uptimePercent,
                    initializedAtEpochMs = snapshot.initializedAtEpochMs,
                    lastMeasuredAtEpochMs = snapshot.lastMeasuredAtEpochMs
                )
            }
            _engineStates.value = infos

            val baseSummary = CinemaEnginesStatusSummary(
                totalEngines = report.totalEngines,
                completeCount = report.completeCount,
                partiallyImplementedCount = report.partiallyImplementedCount,
                uiOnlyCount = report.uiOnlyCount,
                apiNotConfiguredCount = report.apiNotConfiguredCount,
                notImplementedCount = report.notImplementedCount,
                failedTestCount = report.failedTestCount,
                healthPercent = report.overallHealthPercent,
                engines = infos,
                timestamp = report.timestamp
            )
            _statusSummary.value = buildSummaryWithTelemetry(baseSummary, infos, report.timestamp)
            report
        } finally {
            _isAuditing.value = false
        }
    }

    /**
     * Executes the live 20-engine programmatic audit asynchronously in viewModelScope.
     */
    fun runAudit(projectId: String = "proj-mayaavi-01") {
        viewModelScope.launch {
            try {
                auditDirect(projectId)
            } catch (e: Exception) {
                // Keep existing report on error
            }
        }
    }

    /**
     * Updates real-time runtime execution progress and logs for a specific engine.
     */
    fun updateEngineExecution(
        engineNumber: Int,
        isRunning: Boolean,
        progress: Float = 0f,
        log: String = ""
    ) {
        val currentList = _engineStates.value.toMutableList()
        val index = currentList.indexOfFirst { it.engineNumber == engineNumber }
        if (index != -1) {
            val updated = currentList[index].copy(
                isRunning = isRunning,
                progress = progress,
                executionLog = log,
                lastUpdatedTimestamp = System.currentTimeMillis()
            )
            currentList[index] = updated
            _engineStates.value = currentList
        }
    }

    fun getEngineState(engineNumber: Int): EngineStatusInfo? {
        return _engineStates.value.find { it.engineNumber == engineNumber }
    }

    fun setEngineStatusFilter(status: EngineStatus?) {
        _selectedStatusFilter.value = if (_selectedStatusFilter.value == status) null else status
        _selectedFilter.value = _selectedStatusFilter.value?.toAuditStatus()
    }

    fun setFilter(status: EngineAuditStatus?) {
        _selectedFilter.value = if (_selectedFilter.value == status) null else status
        _selectedStatusFilter.value = _selectedFilter.value?.let { EngineStatus.fromAuditStatus(it) }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleExpand(engineNumber: Int) {
        _expandedEngineNumber.value = if (_expandedEngineNumber.value == engineNumber) null else engineNumber
    }

    /**
     * Returns the filtered list of engine states matching the active filter and search text.
     */
    fun getFilteredEngineStates(): List<EngineStatusInfo> {
        val list = _engineStates.value
        val query = _searchQuery.value.trim()
        val filter = _selectedStatusFilter.value

        return list.filter { item ->
            val matchesFilter = filter == null || item.status == filter
            val matchesSearch = query.isBlank() ||
                item.name.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.apiStatus.contains(query, ignoreCase = true) ||
                item.dataStorageStatus.contains(query, ignoreCase = true) ||
                item.missingFeatures.any { it.contains(query, ignoreCase = true) } ||
                item.implementedFeatures.any { it.contains(query, ignoreCase = true) }
            matchesFilter && matchesSearch
        }
    }

    /**
     * Backward-compatible helper for diagnostic items.
     */
    fun getFilteredEngines(): List<EngineDiagnosticItem> {
        val report = _diagnosticReport.value ?: return emptyList()
        val query = _searchQuery.value.trim()
        val filter = _selectedFilter.value

        return report.engineItems.filter { item ->
            val matchesFilter = filter == null || item.implementationStatus == filter
            val matchesSearch = query.isBlank() ||
                item.name.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.apiStatus.contains(query, ignoreCase = true) ||
                item.dataStorageStatus.contains(query, ignoreCase = true) ||
                item.missingFeatures.any { it.contains(query, ignoreCase = true) } ||
                item.implementedFeatures.any { it.contains(query, ignoreCase = true) }
            matchesFilter && matchesSearch
        }
    }
}
