package com.example.model

import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticItem

/**
 * Status enumeration for all 20 cinematic engines within BIKASH AI STUDIO.
 */
enum class EngineStatus(val displayName: String) {
    COMPLETE("COMPLETE"),
    PARTIALLY_IMPLEMENTED("PARTIALLY IMPLEMENTED"),
    UI_ONLY("UI ONLY"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    NOT_IMPLEMENTED("NOT IMPLEMENTED"),
    FAILED_TEST("FAILED TEST");

    companion object {
        fun fromAuditStatus(auditStatus: EngineAuditStatus): EngineStatus {
            return when (auditStatus) {
                EngineAuditStatus.COMPLETE -> COMPLETE
                EngineAuditStatus.PARTIALLY_IMPLEMENTED -> PARTIALLY_IMPLEMENTED
                EngineAuditStatus.UI_ONLY -> UI_ONLY
                EngineAuditStatus.API_NOT_CONFIGURED -> API_NOT_CONFIGURED
                EngineAuditStatus.NOT_IMPLEMENTED -> NOT_IMPLEMENTED
                EngineAuditStatus.FAILED_TEST -> FAILED_TEST
            }
        }
    }

    fun toAuditStatus(): EngineAuditStatus {
        return when (this) {
            COMPLETE -> EngineAuditStatus.COMPLETE
            PARTIALLY_IMPLEMENTED -> EngineAuditStatus.PARTIALLY_IMPLEMENTED
            UI_ONLY -> EngineAuditStatus.UI_ONLY
            API_NOT_CONFIGURED -> EngineAuditStatus.API_NOT_CONFIGURED
            NOT_IMPLEMENTED -> EngineAuditStatus.NOT_IMPLEMENTED
            FAILED_TEST -> EngineAuditStatus.FAILED_TEST
        }
    }
}

/**
 * Data class representing the state, capabilities, health, and live telemetry metrics
 * (latency & uptime) of an individual cinematic engine.
 */
data class EngineStatusInfo(
    val engineNumber: Int,
    val name: String,
    val category: String,
    val status: EngineStatus,
    val uiStatus: String,
    val backendStatus: String,
    val apiStatus: String,
    val dataStorageStatus: String,
    val testStatus: String,
    val implementedFeatures: List<String> = emptyList(),
    val missingFeatures: List<String> = emptyList(),
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val executionLog: String = "",
    val latencyMs: Long? = null,
    val averageLatencyMs: Double? = null,
    val telemetrySampleCount: Int = 0,
    val uptimeMs: Long = 0L,
    val uptimePercent: Double? = null,
    val initializedAtEpochMs: Long? = null,
    val lastMeasuredAtEpochMs: Long? = null,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
) {
    companion object {
        fun fromDiagnosticItem(
            item: EngineDiagnosticItem,
            isRunning: Boolean = false,
            progress: Float = 0f,
            log: String = "",
            latencyMs: Long? = null,
            averageLatencyMs: Double? = null,
            telemetrySampleCount: Int = 0,
            uptimeMs: Long = 0L,
            uptimePercent: Double? = null,
            initializedAtEpochMs: Long? = null,
            lastMeasuredAtEpochMs: Long? = null
        ): EngineStatusInfo {
            return EngineStatusInfo(
                engineNumber = item.engineNumber,
                name = item.name,
                category = item.category,
                status = EngineStatus.fromAuditStatus(item.implementationStatus),
                uiStatus = item.uiStatus,
                backendStatus = item.backendStatus,
                apiStatus = item.apiStatus,
                dataStorageStatus = item.dataStorageStatus,
                testStatus = item.testStatus,
                implementedFeatures = item.implementedFeatures,
                missingFeatures = item.missingFeatures,
                isRunning = isRunning,
                progress = progress,
                executionLog = log,
                latencyMs = latencyMs,
                averageLatencyMs = averageLatencyMs,
                telemetrySampleCount = telemetrySampleCount,
                uptimeMs = uptimeMs,
                uptimePercent = uptimePercent,
                initializedAtEpochMs = initializedAtEpochMs,
                lastMeasuredAtEpochMs = lastMeasuredAtEpochMs,
                lastUpdatedTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun toDiagnosticItem(): EngineDiagnosticItem {
        return EngineDiagnosticItem(
            engineNumber = engineNumber,
            name = name,
            category = category,
            implementationStatus = status.toAuditStatus(),
            uiStatus = uiStatus,
            backendStatus = backendStatus,
            apiStatus = apiStatus,
            dataStorageStatus = dataStorageStatus,
            testStatus = testStatus,
            implementedFeatures = implementedFeatures,
            missingFeatures = missingFeatures
        )
    }
}

/**
 * Aggregated summary report tracking the state and telemetry rollups of all 20 cinematic engines.
 */
data class CinemaEnginesStatusSummary(
    val totalEngines: Int = 20,
    val completeCount: Int,
    val partiallyImplementedCount: Int,
    val uiOnlyCount: Int,
    val apiNotConfiguredCount: Int,
    val notImplementedCount: Int,
    val failedTestCount: Int,
    val healthPercent: Int,
    val engines: List<EngineStatusInfo>,
    val averageLatencyMs: Double? = null,
    val activeUptimeEngines: Int = 0,
    val totalTelemetrySamples: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)
