package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ApiUsageLogEntry
import com.example.ai.ApiUsageSummary
import com.example.ai.ApiUsageTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Metric types for bar chart visualization.
 */
enum class MetricType(val title: String, val unit: String) {
    REQUEST_COUNTS("Request Counts", "calls"),
    LATENCY_MS("Total Latency", "ms"),
    COST_USD("Estimated Costs", "$")
}

/**
 * View grouping mode for the bar chart.
 */
enum class ViewMode(val title: String) {
    BY_SERVICE("By AI Service"),
    BY_ENGINE("By Engine Stage")
}

/**
 * Data item representing a single bar in the bar chart.
 */
data class BarChartItem(
    val label: String,
    val subLabel: String,
    val value: Double,
    val formattedValue: String,
    val colorHex: Long,
    val secondaryValue: String = ""
)

/**
 * ApiDashboardViewModel
 *
 * Drives the API Usage Dashboard screen, transforming raw telemetry from ApiUsageTracker
 * into bar chart items, metrics, and live telemetry feeds.
 */
class ApiDashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val usageTracker = ApiUsageTracker.getInstance()

    val usageSummary: StateFlow<ApiUsageSummary> = usageTracker.usageSummary
    val recentLogs: StateFlow<List<ApiUsageLogEntry>> = usageTracker.recentLogs

    private val _selectedMetricTab = MutableStateFlow(MetricType.REQUEST_COUNTS)
    val selectedMetricTab: StateFlow<MetricType> = _selectedMetricTab.asStateFlow()

    private val _selectedViewMode = MutableStateFlow(ViewMode.BY_SERVICE)
    val selectedViewMode: StateFlow<ViewMode> = _selectedViewMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedBarItem = MutableStateFlow<BarChartItem?>(null)
    val selectedBarItem: StateFlow<BarChartItem?> = _selectedBarItem.asStateFlow()

    fun setMetricTab(metric: MetricType) {
        _selectedMetricTab.value = metric
        _selectedBarItem.value = null
    }

    fun setViewMode(mode: ViewMode) {
        _selectedViewMode.value = mode
        _selectedBarItem.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectBarItem(item: BarChartItem?) {
        _selectedBarItem.value = item
    }

    fun resetStats() {
        usageTracker.resetStats()
        _selectedBarItem.value = null
    }

    fun exportReport(): String {
        return usageTracker.exportReportText()
    }

    /**
     * Executes a genuine Firebase AI Logic health probe and records only the real outcome
     * (never fabricates simulated calls or fake paid provider costs).
     */
    fun runLiveGeminiHealthProbe(onComplete: (String) -> Unit = {}) {
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val modelName = com.example.ai.providers.GeminiModelFallbackPolicy.PRIMARY_MODEL
            val firebaseReady = runCatching {
                com.google.firebase.FirebaseApp.getApps(getApplication()).isNotEmpty()
            }.getOrDefault(false)

            if (!firebaseReady) {
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val msg = "Firebase AI Logic not initialized in this runtime"
                usageTracker.trackRequest(
                    serviceName = ApiUsageTracker.SERVICE_GEMINI,
                    engineNumber = 1,
                    engineName = "Firebase AI Logic Probe",
                    operation = "healthProbe($modelName)",
                    durationMs = elapsed,
                    isSuccess = false,
                    costOverride = 0.0,
                    errorMessage = msg
                )
                onComplete(msg)
                return@launch
            }

            try {
                val reply = com.example.ai.providers.GeminiFastProbeRunner.probeFirstToken(modelName)
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val ok = reply.isNotBlank()
                usageTracker.trackRequest(
                    serviceName = ApiUsageTracker.SERVICE_GEMINI,
                    engineNumber = 1,
                    engineName = "Firebase AI Logic Probe",
                    operation = "healthProbe($modelName)",
                    durationMs = elapsed,
                    isSuccess = ok,
                    costOverride = 0.0,
                    errorMessage = if (ok) null else "Empty response from $modelName"
                )
                onComplete(
                    if (ok) "Live Gemini probe succeeded (${elapsed}ms)"
                    else "Live Gemini probe returned empty response"
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                usageTracker.trackRequest(
                    serviceName = ApiUsageTracker.SERVICE_GEMINI,
                    engineNumber = 1,
                    engineName = "Firebase AI Logic Probe",
                    operation = "healthProbe($modelName)",
                    durationMs = elapsed,
                    isSuccess = false,
                    costOverride = 0.0,
                    errorMessage = msg
                )
                onComplete("Live Gemini probe failed: $msg")
            }
        }
    }

    /**
     * Computes bar chart data points based on current metric tab and view mode.
     */
    fun getBarChartItems(): List<BarChartItem> {
        val summary = usageSummary.value
        val metric = _selectedMetricTab.value
        val viewMode = _selectedViewMode.value

        return if (viewMode == ViewMode.BY_SERVICE) {
            val breakdown = summary.serviceBreakdown
            if (breakdown.isEmpty()) return emptyList()

            breakdown.entries.map { (serviceName, stats) ->
                val (value, formatted) = when (metric) {
                    MetricType.REQUEST_COUNTS -> {
                        stats.totalRequests.toDouble() to "${stats.totalRequests}"
                    }
                    MetricType.LATENCY_MS -> {
                        stats.totalDurationMs.toDouble() to "${stats.totalDurationMs} ms"
                    }
                    MetricType.COST_USD -> {
                        stats.totalCostUsd to "$${String.format("%.4f", stats.totalCostUsd)}"
                    }
                }
                val shortLabel = getServiceShortLabel(serviceName)
                val color = getServiceColorHex(serviceName)
                val secondary = "Avg: ${stats.avgLatencyMs}ms | ${stats.successCount} pass"

                BarChartItem(
                    label = shortLabel,
                    subLabel = serviceName,
                    value = value,
                    formattedValue = formatted,
                    colorHex = color,
                    secondaryValue = secondary
                )
            }.sortedByDescending { it.value }
        } else {
            // Group by Engine
            val breakdown = summary.engineBreakdown
            if (breakdown.isEmpty()) return emptyList()

            breakdown.entries.map { (engineNum, stats) ->
                val (value, formatted) = when (metric) {
                    MetricType.REQUEST_COUNTS -> {
                        stats.requestCount.toDouble() to "${stats.requestCount}"
                    }
                    MetricType.LATENCY_MS -> {
                        stats.totalDurationMs.toDouble() to "${stats.totalDurationMs} ms"
                    }
                    MetricType.COST_USD -> {
                        stats.totalCostUsd to "$${String.format("%.4f", stats.totalCostUsd)}"
                    }
                }
                val label = "E${String.format("%02d", engineNum)}"
                val color = getEngineColorHex(engineNum)
                val secondary = "${stats.engineName} (Avg: ${stats.avgLatencyMs}ms)"

                BarChartItem(
                    label = label,
                    subLabel = stats.engineName,
                    value = value,
                    formattedValue = formatted,
                    colorHex = color,
                    secondaryValue = secondary
                )
            }.sortedBy { it.label }
        }
    }

    private fun getServiceShortLabel(serviceName: String): String {
        return when {
            serviceName.contains("Gemini", ignoreCase = true) -> "Gemini"
            serviceName.contains("Veo", ignoreCase = true) -> "Google Veo"
            serviceName.contains("Seedance", ignoreCase = true) -> "Seedance"
            serviceName.contains("Imagen", ignoreCase = true) || serviceName.contains("Diffusion", ignoreCase = true) -> "Diffusion"
            serviceName.contains("ElevenLabs", ignoreCase = true) || serviceName.contains("Voice", ignoreCase = true) -> "ElevenLabs"
            serviceName.contains("Music", ignoreCase = true) -> "Music"
            serviceName.contains("Sound", ignoreCase = true) || serviceName.contains("Foley", ignoreCase = true) -> "Foley SFX"
            serviceName.contains("MediaCodec", ignoreCase = true) -> "MediaCodec"
            else -> serviceName.take(10)
        }
    }

    private fun getServiceColorHex(serviceName: String): Long {
        return when {
            serviceName.contains("Gemini", ignoreCase = true) -> 0xFF00E5FF // Cyber Cyan
            serviceName.contains("Veo", ignoreCase = true) -> 0xFFFFD700 // Neon Gold
            serviceName.contains("Seedance", ignoreCase = true) -> 0xFFFF5722 // Neon Orange
            serviceName.contains("Imagen", ignoreCase = true) || serviceName.contains("Diffusion", ignoreCase = true) -> 0xFF10B981 // Neon Emerald
            serviceName.contains("ElevenLabs", ignoreCase = true) || serviceName.contains("Voice", ignoreCase = true) -> 0xFF8B5CF6 // Royal Purple
            serviceName.contains("Music", ignoreCase = true) -> 0xFFEC4899 // Pink Accent
            serviceName.contains("Sound", ignoreCase = true) || serviceName.contains("Foley", ignoreCase = true) -> 0xFFF59E0B // Neon Amber
            serviceName.contains("MediaCodec", ignoreCase = true) -> 0xFF64748B // Slate
            else -> 0xFFFFD700
        }
    }

    private fun getEngineColorHex(engineNum: Int): Long {
        return when (engineNum) {
            in 1..4 -> 0xFF00E5FF  // Story & Script: Cyan
            in 5..8 -> 0xFF8B5CF6  // Characters & Worlds: Purple
            in 9..12 -> 0xFFFFD700 // Visuals & Videos: Gold
            in 13..16 -> 0xFF10B981 // Audio & Music: Emerald
            else -> 0xFFFF5722     // VFX & Master Editor: Orange
        }
    }
}
