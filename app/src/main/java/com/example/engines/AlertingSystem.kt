package com.example.engines

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.Closeable
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Metric category that triggered a telemetry threshold alert.
 */
enum class AlertMetricType(val label: String) {
    MEMORY("Heap Memory"),
    LATENCY("Execution Latency")
}

/**
 * Alert severity level determined by threshold exceedance.
 */
enum class AlertSeverity(val label: String) {
    WARNING("WARNING"),
    CRITICAL("CRITICAL")
}

/**
 * Configurable memory (MB) and execution latency (ms) alert thresholds
 * monitored across all 20 cinematic engines.
 */
data class EngineAlertThresholds(
    val memoryThresholdMb: Double = 256.0,
    val criticalMemoryThresholdMb: Double = 512.0,
    val latencyThresholdMs: Long = 100L,
    val criticalLatencyThresholdMs: Long = 500L
) {
    init {
        require(memoryThresholdMb > 0.0) { "memoryThresholdMb must be positive" }
        require(criticalMemoryThresholdMb >= memoryThresholdMb) {
            "criticalMemoryThresholdMb must be >= memoryThresholdMb"
        }
        require(latencyThresholdMs > 0L) { "latencyThresholdMs must be positive" }
        require(criticalLatencyThresholdMs >= latencyThresholdMs) {
            "criticalLatencyThresholdMs must be >= latencyThresholdMs"
        }
    }
}

/**
 * Structured alert record generated when a cinematic engine breaches a memory or latency threshold.
 */
data class EnginePerformanceAlert(
    val id: String = UUID.randomUUID().toString(),
    val engineNumber: Int,
    val engineName: String,
    val taskName: String,
    val metricType: AlertMetricType,
    val severity: AlertSeverity,
    val measuredValue: Double,
    val thresholdValue: Double,
    val unit: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isAcknowledged: Boolean = false
)

/**
 * Reactive UI state published by [AlertingSystem] for Compose dashboards and visual banners.
 */
data class AlertingUiState(
    val thresholds: EngineAlertThresholds = EngineAlertThresholds(),
    val activeAlerts: List<EnginePerformanceAlert> = emptyList(),
    val latestBannerAlert: EnginePerformanceAlert? = null,
    val totalAlertsTriggered: Int = 0,
    val unacknowledgedCount: Int = 0,
    val criticalCount: Int = 0,
    val warningCount: Int = 0,
    val breachedEngineNumbers: Set<Int> = emptySet(),
    val isMonitoringActive: Boolean = true,
    val lastEvaluatedTimestamp: Long? = null
)

/**
 * AlertingSystem
 *
 * Monitors real-time [EngineTelemetry] execution metrics across all 20 cinematic engines and
 * emits reactive UI state updates and visual/system notifications whenever any engine exceeds
 * configured heap memory (MB) or execution latency (ms) thresholds.
 */
@Singleton
class AlertingSystem @Inject constructor(
    private val telemetryLogger: EngineTelemetryLogger
) : Closeable {

    constructor() : this(telemetryLogger = EngineTelemetry())

    constructor(
        telemetryLogger: EngineTelemetryLogger,
        initialThresholds: EngineAlertThresholds
    ) : this(telemetryLogger = telemetryLogger) {
        setThresholds(initialThresholds)
    }

    private val alertLock = Any()
    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var monitorJob: Job? = null

    private val maxRetainedAlerts = 100
    private val evaluatedMetricKeys = mutableSetOf<String>()
    private val alertsList = mutableListOf<EnginePerformanceAlert>()
    private var totalTriggeredCounter = 0

    @Volatile
    private var thresholds = EngineAlertThresholds()

    @Volatile
    private var monitoringEnabled = true

    @Volatile
    private var currentBannerAlert: EnginePerformanceAlert? = null

    @Volatile
    private var notificationDispatcher: ((EnginePerformanceAlert) -> Unit)? = null

    private val _thresholdsFlow = MutableStateFlow(thresholds)
    val thresholdsFlow: StateFlow<EngineAlertThresholds> = _thresholdsFlow.asStateFlow()

    private val _alertsFlow = MutableStateFlow<List<EnginePerformanceAlert>>(emptyList())
    val alertsFlow: StateFlow<List<EnginePerformanceAlert>> = _alertsFlow.asStateFlow()

    private val _uiState = MutableStateFlow(AlertingUiState())
    val uiState: StateFlow<AlertingUiState> = _uiState.asStateFlow()

    init {
        startMonitoring()
    }

    /**
     * Subscribes to live [EngineTelemetry.metricsFlow] updates so every recorded engine metric
     * is evaluated immediately against configured thresholds.
     */
    fun startMonitoring() {
        val engineTelemetry = telemetryLogger as? EngineTelemetry ?: return
        if (monitorJob?.isActive == true) return

        monitorJob = monitorScope.launch {
            engineTelemetry.metricsFlow.collect { metrics ->
                processTelemetryMetrics(metrics)
            }
        }
    }

    /**
     * Registers a side-effect dispatcher (for example `CinemaNotificationManager`) invoked
     * whenever a new threshold alert is raised.
     */
    fun setNotificationDispatcher(dispatcher: ((EnginePerformanceAlert) -> Unit)?) {
        notificationDispatcher = dispatcher
    }

    /**
     * Updates memory and/or latency thresholds and re-evaluates currently buffered metrics.
     */
    fun updateThresholds(
        memoryThresholdMb: Double? = null,
        latencyThresholdMs: Long? = null,
        criticalMemoryThresholdMb: Double? = null,
        criticalLatencyThresholdMs: Long? = null
    ) {
        val current = thresholds
        val nextMem = memoryThresholdMb ?: current.memoryThresholdMb
        val nextCriticalMem = maxOf(
            criticalMemoryThresholdMb ?: current.criticalMemoryThresholdMb,
            nextMem
        )
        val nextLatency = latencyThresholdMs ?: current.latencyThresholdMs
        val nextCriticalLatency = maxOf(
            criticalLatencyThresholdMs ?: current.criticalLatencyThresholdMs,
            nextLatency
        )

        setThresholds(
            EngineAlertThresholds(
                memoryThresholdMb = nextMem,
                criticalMemoryThresholdMb = nextCriticalMem,
                latencyThresholdMs = nextLatency,
                criticalLatencyThresholdMs = nextCriticalLatency
            )
        )
    }

    /**
     * Replaces the active [EngineAlertThresholds] and re-evaluates recorded telemetry metrics.
     */
    fun setThresholds(newThresholds: EngineAlertThresholds) {
        synchronized(alertLock) {
            thresholds = newThresholds
            _thresholdsFlow.value = newThresholds
            evaluatedMetricKeys.clear()
        }
        evaluateTelemetryNow()
    }

    /**
     * Toggles active telemetry monitoring on or off and publishes updated UI state.
     */
    fun setMonitoringEnabled(enabled: Boolean) {
        synchronized(alertLock) {
            monitoringEnabled = enabled
            publishStateLocked(System.currentTimeMillis())
        }
        if (enabled) {
            evaluateTelemetryNow()
        }
    }

    /**
     * Manually pulls all metrics from [telemetryLogger] and evaluates any unevaluated entries.
     */
    fun evaluateTelemetryNow(): List<EnginePerformanceAlert> {
        return processTelemetryMetrics(telemetryLogger.getAllMetrics())
    }

    /**
     * Evaluates a single [EnginePerformanceMetric] immediately against active thresholds.
     */
    fun evaluateMetric(metric: EnginePerformanceMetric): List<EnginePerformanceAlert> {
        return processTelemetryMetrics(listOf(metric))
    }

    private fun processTelemetryMetrics(metrics: List<EnginePerformanceMetric>): List<EnginePerformanceAlert> {
        if (!monitoringEnabled) {
            synchronized(alertLock) {
                publishStateLocked(System.currentTimeMillis())
            }
            return emptyList()
        }

        if (metrics.isEmpty()) {
            synchronized(alertLock) {
                evaluatedMetricKeys.clear()
                publishStateLocked(System.currentTimeMillis())
            }
            return emptyList()
        }

        val newlyTriggered = mutableListOf<EnginePerformanceAlert>()
        val activeThresholds = thresholds

        synchronized(alertLock) {
            for (metric in metrics) {
                val fingerprint = buildFingerprint(metric)
                if (!evaluatedMetricKeys.add(fingerprint)) continue

                // Check Memory Threshold Breach
                if (metric.memoryUsedMb > activeThresholds.memoryThresholdMb) {
                    val isCritical = metric.memoryUsedMb >= activeThresholds.criticalMemoryThresholdMb
                    val severity = if (isCritical) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                    val threshold = if (isCritical) {
                        activeThresholds.criticalMemoryThresholdMb
                    } else {
                        activeThresholds.memoryThresholdMb
                    }
                    val roundedMem = (metric.memoryUsedMb * 100.0).roundToInt() / 100.0
                    val alert = EnginePerformanceAlert(
                        engineNumber = metric.engineNumber,
                        engineName = metric.engineName,
                        taskName = metric.taskName,
                        metricType = AlertMetricType.MEMORY,
                        severity = severity,
                        measuredValue = roundedMem,
                        thresholdValue = threshold,
                        unit = "MB",
                        message = "Engine #${metric.engineNumber} (${metric.engineName}) exceeded memory threshold: ${roundedMem}MB > ${threshold}MB during '${metric.taskName}'."
                    )
                    recordAlertLocked(alert)
                    newlyTriggered.add(alert)
                }

                // Check Latency / Execution Time Threshold Breach
                if (metric.executionTimeMs > activeThresholds.latencyThresholdMs) {
                    val isCritical = metric.executionTimeMs >= activeThresholds.criticalLatencyThresholdMs
                    val severity = if (isCritical) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                    val threshold = if (isCritical) {
                        activeThresholds.criticalLatencyThresholdMs
                    } else {
                        activeThresholds.latencyThresholdMs
                    }
                    val alert = EnginePerformanceAlert(
                        engineNumber = metric.engineNumber,
                        engineName = metric.engineName,
                        taskName = metric.taskName,
                        metricType = AlertMetricType.LATENCY,
                        severity = severity,
                        measuredValue = metric.executionTimeMs.toDouble(),
                        thresholdValue = threshold.toDouble(),
                        unit = "ms",
                        message = "Engine #${metric.engineNumber} (${metric.engineName}) exceeded latency threshold: ${metric.executionTimeMs}ms > ${threshold}ms during '${metric.taskName}'."
                    )
                    recordAlertLocked(alert)
                    newlyTriggered.add(alert)
                }
            }

            publishStateLocked(System.currentTimeMillis())
        }

        val dispatcher = notificationDispatcher
        if (dispatcher != null) {
            newlyTriggered.forEach { alert ->
                try {
                    dispatcher(alert)
                } catch (_: Throwable) {
                    // Isolate UI/Android notification failures from core telemetry pipeline
                }
            }
        }

        return newlyTriggered
    }

    private fun recordAlertLocked(alert: EnginePerformanceAlert) {
        alertsList.add(0, alert)
        totalTriggeredCounter += 1
        while (alertsList.size > maxRetainedAlerts) {
            alertsList.removeAt(alertsList.lastIndex)
        }
        currentBannerAlert = alert
    }

    fun acknowledgeAlert(alertId: String) {
        synchronized(alertLock) {
            val idx = alertsList.indexOfFirst { it.id == alertId }
            if (idx != -1) {
                alertsList[idx] = alertsList[idx].copy(isAcknowledged = true)
            }
            if (currentBannerAlert?.id == alertId) {
                currentBannerAlert = alertsList.firstOrNull { !it.isAcknowledged }
            }
            publishStateLocked(System.currentTimeMillis())
        }
    }

    fun acknowledgeAllAlerts() {
        synchronized(alertLock) {
            for (i in alertsList.indices) {
                if (!alertsList[i].isAcknowledged) {
                    alertsList[i] = alertsList[i].copy(isAcknowledged = true)
                }
            }
            currentBannerAlert = null
            publishStateLocked(System.currentTimeMillis())
        }
    }

    fun dismissBannerAlert() {
        synchronized(alertLock) {
            currentBannerAlert = null
            publishStateLocked(System.currentTimeMillis())
        }
    }

    fun clearAlerts() {
        synchronized(alertLock) {
            alertsList.clear()
            evaluatedMetricKeys.clear()
            totalTriggeredCounter = 0
            currentBannerAlert = null
            publishStateLocked(System.currentTimeMillis())
        }
    }

    override fun close() {
        monitorJob?.cancel()
        monitorScope.cancel()
    }

    private fun publishStateLocked(evaluatedAtMs: Long) {
        val snapshot = alertsList.toList()
        _alertsFlow.value = snapshot
        val unacknowledged = snapshot.filter { !it.isAcknowledged }
        _uiState.value = AlertingUiState(
            thresholds = thresholds,
            activeAlerts = snapshot,
            latestBannerAlert = currentBannerAlert,
            totalAlertsTriggered = totalTriggeredCounter,
            unacknowledgedCount = unacknowledged.size,
            criticalCount = unacknowledged.count { it.severity == AlertSeverity.CRITICAL },
            warningCount = unacknowledged.count { it.severity == AlertSeverity.WARNING },
            breachedEngineNumbers = unacknowledged.map { it.engineNumber }.toSet(),
            isMonitoringActive = monitoringEnabled,
            lastEvaluatedTimestamp = evaluatedAtMs
        )
    }

    private fun buildFingerprint(metric: EnginePerformanceMetric): String {
        return "${metric.engineNumber}|${metric.taskName}|${metric.executionTimeMs}|${metric.memoryUsedMb}|${metric.timestamp}"
    }
}
