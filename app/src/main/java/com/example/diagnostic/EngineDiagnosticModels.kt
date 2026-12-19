package com.example.diagnostic

import com.example.ui.AppScreen

/**
 * Diagnostic status enumeration strictly adhering to Phase 6 specifications.
 */
enum class EngineAuditStatus(val label: String) {
    COMPLETE("COMPLETE"),
    PARTIALLY_IMPLEMENTED("PARTIALLY IMPLEMENTED"),
    UI_ONLY("UI ONLY"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    NOT_IMPLEMENTED("NOT IMPLEMENTED"),
    FAILED_TEST("FAILED TEST")
}

/**
 * Represents the diagnostic assessment of an individual Cinema Engine.
 */
data class EngineDiagnosticItem(
    val engineNumber: Int,
    val name: String,
    val category: String,
    val implementationStatus: EngineAuditStatus,
    val uiStatus: String,
    val backendStatus: String,
    val apiStatus: String,
    val dataStorageStatus: String,
    val testStatus: String,
    val implementedFeatures: List<String>,
    val missingFeatures: List<String>, // Explicitly flags features marked as "NOT IMPLEMENTED"
    val targetScreen: AppScreen? = null
)

/**
 * Summary report aggregating diagnostic results across all 20 cinematic engines.
 */
data class EngineDiagnosticReport(
    val timestamp: Long = System.currentTimeMillis(),
    val totalEngines: Int = 20,
    val completeCount: Int,
    val partiallyImplementedCount: Int,
    val uiOnlyCount: Int,
    val apiNotConfiguredCount: Int,
    val notImplementedCount: Int,
    val failedTestCount: Int,
    val overallHealthPercent: Int,
    val engineItems: List<EngineDiagnosticItem>
)
