package com.example.ai

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.max
import kotlin.math.min

private const val TAG = "ApiUsageTracker"

/**
 * Individual API request log entry.
 */
data class ApiUsageLogEntry(
    val id: String = "req-${UUID.randomUUID().toString().take(8)}",
    val serviceName: String,
    val engineNumber: Int,
    val engineName: String,
    val operation: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long,
    val isSuccess: Boolean,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val estimatedCostUsd: Double = 0.0,
    val errorMessage: String? = null
)

/**
 * Aggregated statistics for an individual AI service provider.
 */
data class ServiceUsageStats(
    val serviceName: String,
    val totalRequests: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val avgLatencyMs: Long = 0L,
    val minLatencyMs: Long = Long.MAX_VALUE,
    val maxLatencyMs: Long = 0L,
    val totalPromptTokens: Long = 0L,
    val totalCompletionTokens: Long = 0L,
    val totalCostUsd: Double = 0.0,
    val lastRequestTimestamp: Long = 0L
)

/**
 * Aggregated statistics for a specific engine stage (1 to 20).
 */
data class EngineUsageStats(
    val engineNumber: Int,
    val engineName: String,
    val requestCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val avgLatencyMs: Long = 0L,
    val totalCostUsd: Double = 0.0,
    val lastStatus: String = "IDLE"
)

/**
 * Executive summary of all API usage, latency metrics, and costs.
 */
data class ApiUsageSummary(
    val totalRequests: Int = 0,
    val successfulRequests: Int = 0,
    val failedRequests: Int = 0,
    val successRatePercent: Double = 100.0,
    val totalLatencyMs: Long = 0L,
    val avgLatencyMs: Long = 0L,
    val totalCostUsd: Double = 0.0,
    val totalPromptTokens: Long = 0L,
    val totalCompletionTokens: Long = 0L,
    val serviceBreakdown: Map<String, ServiceUsageStats> = emptyMap(),
    val engineBreakdown: Map<Int, EngineUsageStats> = emptyMap(),
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)

data class BudgetProtectionConfig(
    val monthlyBudgetUsd: Double = 25.0,
    val dailyRequestLimit: Int = 250,
    val requireUserApprovalForPaidCloud: Boolean = true,
    val duplicateWindowMs: Long = 15_000L,
    val isBudgetEnforcementEnabled: Boolean = true
)

data class BudgetCheckResult(
    val allowed: Boolean,
    val reason: String? = null,
    val estimatedCostUsd: Double = 0.0,
    val requiresUserApproval: Boolean = false,
    val remainingBudgetUsd: Double = 25.0
)

/**
 * ApiUsageTracker
 *
 * Dedicated telemetry and observability engine monitoring and logging:
 * - Request counts (total, successful, failed, error rate)
 * - Round-trip latency (min, max, average, total duration)
 * - Compute & Token cost estimation across Gemini (Firebase AI Logic), Google Veo,
 *   Seedance, Voice synthesis, Music, Sound FX, and all 20 cinematic engines.
 * - Budget limits, explicit user-approval gates, and duplicate-request prevention.
 */
class ApiUsageTracker {

    companion object {
        // Standard AI Service Identifiers
        const val SERVICE_GEMINI = "Gemini AI Logic (3.8-Flash)"
        const val SERVICE_GOOGLE_VEO = "Google Veo 2"
        const val SERVICE_SEEDANCE = "Seedance Video Engine"
        const val SERVICE_RUNWAY = "Runway Gen-3"
        const val SERVICE_LUMA = "Luma Dream Machine"
        const val SERVICE_IMAGEN = "Gemini / Imagen Diffusion"
        const val SERVICE_ELEVENLABS = "ElevenLabs Neural TTS"
        const val SERVICE_GOOGLE_CLOUD_TTS = "Google Cloud TTS"
        const val SERVICE_WAV2LIP = "Wav2Lip Neural Lip-Sync"
        const val SERVICE_MUSIC_COMPOSER = "Adaptive Orchestral Score Engine"
        const val SERVICE_SOUND_DESIGN = "Dolby Atmos Foley FX"
        const val SERVICE_MEDIACODEC = "Hardware MediaCodec Master Render"

        // Model Pricing Constants (USD)
        private const val COST_PER_GEMINI_PROMPT_TOKEN = 0.000000075      // $0.075 / 1M tokens
        private const val COST_PER_GEMINI_COMPLETION_TOKEN = 0.000000300   // $0.300 / 1M tokens
        private const val COST_PER_IMAGE_RENDER = 0.020                   // $0.020 per image
        private const val COST_PER_VIDEO_SECOND = 0.050                   // $0.050 per sec of video
        private const val COST_PER_VOICE_CHARACTER = 0.000015             // ~$0.003 per 200 char dialogue
        private const val COST_PER_AUDIO_STEM = 0.010                     // $0.010 per music stem

        @Volatile
        private var INSTANCE: ApiUsageTracker? = null

        fun getInstance(): ApiUsageTracker {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ApiUsageTracker().also { INSTANCE = it }
            }
        }
    }

    private val logEntries = CopyOnWriteArrayList<ApiUsageLogEntry>()
    private val serviceStatsMap = ConcurrentHashMap<String, ServiceUsageStats>()
    private val engineStatsMap = ConcurrentHashMap<Int, EngineUsageStats>()
    private val recentFingerprints = ConcurrentHashMap<String, Long>()

    private val _usageSummary = MutableStateFlow(ApiUsageSummary())
    val usageSummary: StateFlow<ApiUsageSummary> = _usageSummary.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<ApiUsageLogEntry>>(emptyList())
    val recentLogs: StateFlow<List<ApiUsageLogEntry>> = _recentLogs.asStateFlow()

    private val _totalCostUsd = MutableStateFlow(0.0)
    val totalCostUsd: StateFlow<Double> = _totalCostUsd.asStateFlow()

    private val _budgetConfig = MutableStateFlow(BudgetProtectionConfig())
    val budgetConfig: StateFlow<BudgetProtectionConfig> = _budgetConfig.asStateFlow()

    fun updateBudgetConfig(config: BudgetProtectionConfig) {
        _budgetConfig.value = config.copy(
            monthlyBudgetUsd = config.monthlyBudgetUsd.coerceAtLeast(0.0),
            dailyRequestLimit = config.dailyRequestLimit.coerceAtLeast(1),
            duplicateWindowMs = config.duplicateWindowMs.coerceIn(0L, 120_000L)
        )
    }

    @Synchronized
    fun checkBudgetAndDuplicate(
        providerId: String,
        operationKey: String,
        payloadFingerprint: String,
        estimatedCostUsd: Double,
        userApprovedPaidOp: Boolean,
        isLocalFree: Boolean
    ): BudgetCheckResult {
        val cfg = _budgetConfig.value
        val now = System.currentTimeMillis()
        val spent = _totalCostUsd.value
        val remaining = (cfg.monthlyBudgetUsd - spent).coerceAtLeast(0.0)

        if (isLocalFree || estimatedCostUsd <= 0.0) {
            return BudgetCheckResult(
                allowed = true,
                estimatedCostUsd = 0.0,
                requiresUserApproval = false,
                remainingBudgetUsd = remaining
            )
        }

        // Duplicate submission prevention inside duplicateWindowMs
        val compositeKey = "$providerId|$operationKey|${payloadFingerprint.hashCode()}"
        val lastSeen = recentFingerprints[compositeKey]
        if (lastSeen != null && (now - lastSeen) < cfg.duplicateWindowMs) {
            return BudgetCheckResult(
                allowed = false,
                reason = "Duplicate request blocked for '$providerId' within ${cfg.duplicateWindowMs / 1000}s protection window.",
                estimatedCostUsd = estimatedCostUsd,
                remainingBudgetUsd = remaining
            )
        }

        if (cfg.requireUserApprovalForPaidCloud && !userApprovedPaidOp) {
            return BudgetCheckResult(
                allowed = false,
                reason = "User confirmation required before calling paid cloud provider '$providerId' (est. $${String.format("%.4f", estimatedCostUsd)} USD).",
                estimatedCostUsd = estimatedCostUsd,
                requiresUserApproval = true,
                remainingBudgetUsd = remaining
            )
        }

        if (cfg.isBudgetEnforcementEnabled) {
            val dayAgo = now - 86_400_000L
            val dailyCalls = logEntries.count { it.timestamp >= dayAgo }
            if (dailyCalls >= cfg.dailyRequestLimit) {
                return BudgetCheckResult(
                    allowed = false,
                    reason = "Daily AI request limit reached ($dailyCalls / ${cfg.dailyRequestLimit}). Increase cap in Budget Settings.",
                    estimatedCostUsd = estimatedCostUsd,
                    remainingBudgetUsd = remaining
                )
            }
            if (spent + estimatedCostUsd > cfg.monthlyBudgetUsd) {
                return BudgetCheckResult(
                    allowed = false,
                    reason = "Budget cap exceeded: spent $${String.format("%.4f", spent)} + est. $${String.format("%.4f", estimatedCostUsd)} > $${String.format("%.2f", cfg.monthlyBudgetUsd)} limit.",
                    estimatedCostUsd = estimatedCostUsd,
                    remainingBudgetUsd = remaining
                )
            }
        }

        recentFingerprints[compositeKey] = now
        return BudgetCheckResult(
            allowed = true,
            estimatedCostUsd = estimatedCostUsd,
            requiresUserApproval = false,
            remainingBudgetUsd = remaining
        )
    }

    @Synchronized
    fun clearDuplicateHistory() {
        recentFingerprints.clear()
    }

    /**
     * Records an API request execution with latency, status, tokens, and cost.
     */
    fun trackRequest(
        serviceName: String,
        engineNumber: Int,
        engineName: String = getStandardEngineName(engineNumber),
        operation: String,
        durationMs: Long,
        isSuccess: Boolean,
        promptTokens: Int = 0,
        completionTokens: Int = 0,
        costOverride: Double? = null,
        errorMessage: String? = null
    ): ApiUsageLogEntry {
        val calculatedCost = costOverride ?: calculateEstimatedCost(
            serviceName = serviceName,
            promptTokens = promptTokens,
            completionTokens = completionTokens
        )

        val entry = ApiUsageLogEntry(
            serviceName = serviceName,
            engineNumber = engineNumber,
            engineName = engineName,
            operation = operation,
            durationMs = durationMs.coerceAtLeast(0L),
            isSuccess = isSuccess,
            promptTokens = promptTokens.coerceAtLeast(0),
            completionTokens = completionTokens.coerceAtLeast(0),
            estimatedCostUsd = calculatedCost,
            errorMessage = errorMessage
        )

        // Store log entry (capping at last 500 entries)
        logEntries.add(0, entry)
        if (logEntries.size > 500) {
            logEntries.removeAt(logEntries.lastIndex)
        }

        // Update Service Aggregates
        updateServiceStats(entry)

        // Update Engine Aggregates
        updateEngineStats(entry)

        // Recompute Overall Summary
        refreshSummary()

        return entry
    }

    /**
     * Executes a suspending block, measures its elapsed latency, catches errors, and logs telemetry.
     */
    suspend fun <T> measureAndTrack(
        serviceName: String,
        engineNumber: Int,
        engineName: String = getStandardEngineName(engineNumber),
        operation: String,
        promptTokens: Int = 0,
        completionTokens: Int = 0,
        costOverride: Double? = null,
        block: suspend () -> T
    ): Result<T> {
        val startTime = System.currentTimeMillis()
        return try {
            val result = block()
            val duration = System.currentTimeMillis() - startTime
            trackRequest(
                serviceName = serviceName,
                engineNumber = engineNumber,
                engineName = engineName,
                operation = operation,
                durationMs = duration,
                isSuccess = true,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                costOverride = costOverride
            )
            Result.success(result)
        } catch (e: Throwable) {
            val duration = System.currentTimeMillis() - startTime
            trackRequest(
                serviceName = serviceName,
                engineNumber = engineNumber,
                engineName = engineName,
                operation = operation,
                durationMs = duration,
                isSuccess = false,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                costOverride = 0.0,
                errorMessage = e.message ?: "Unknown API failure"
            )
            Result.failure(e)
        }
    }

    /**
     * Calculates the estimated USD cost based on service type and token/media counts.
     */
    fun calculateEstimatedCost(
        serviceName: String,
        promptTokens: Int = 0,
        completionTokens: Int = 0,
        videoSeconds: Int = 0,
        audioCharacters: Int = 0
    ): Double {
        return when {
            serviceName.contains("Image", ignoreCase = true) || serviceName.contains("Imagen", ignoreCase = true) -> {
                COST_PER_IMAGE_RENDER
            }
            serviceName.contains("Gemini", ignoreCase = true) -> {
                (promptTokens * COST_PER_GEMINI_PROMPT_TOKEN) + (completionTokens * COST_PER_GEMINI_COMPLETION_TOKEN)
            }
            serviceName.contains("Veo", ignoreCase = true) || serviceName.contains("Seedance", ignoreCase = true) || serviceName.contains("Runway", ignoreCase = true) -> {
                val sec = if (videoSeconds > 0) videoSeconds else 5
                sec * COST_PER_VIDEO_SECOND
            }
            serviceName.contains("ElevenLabs", ignoreCase = true) || serviceName.contains("Voice", ignoreCase = true) -> {
                val chars = if (audioCharacters > 0) audioCharacters else 150
                chars * COST_PER_VOICE_CHARACTER
            }
            serviceName.contains("Music", ignoreCase = true) || serviceName.contains("Sound", ignoreCase = true) -> {
                COST_PER_AUDIO_STEM
            }
            serviceName.contains("MediaCodec", ignoreCase = true) -> {
                0.0 // On-device hardware accelerated master encode has zero cloud API cost
            }
            else -> {
                0.001 // Baseline default
            }
        }
    }

    private fun updateServiceStats(entry: ApiUsageLogEntry) {
        val existing = serviceStatsMap[entry.serviceName] ?: ServiceUsageStats(serviceName = entry.serviceName)
        val newTotalRequests = existing.totalRequests + 1
        val newSuccess = if (entry.isSuccess) existing.successCount + 1 else existing.successCount
        val newFailed = if (!entry.isSuccess) existing.failedCount + 1 else existing.failedCount
        val newTotalDuration = existing.totalDurationMs + entry.durationMs
        val newAvgLatency = if (newTotalRequests > 0) newTotalDuration / newTotalRequests else 0L
        val newMinLatency = min(existing.minLatencyMs, entry.durationMs)
        val newMaxLatency = max(existing.maxLatencyMs, entry.durationMs)
        val newPromptTokens = existing.totalPromptTokens + entry.promptTokens
        val newCompletionTokens = existing.totalCompletionTokens + entry.completionTokens
        val newCost = existing.totalCostUsd + entry.estimatedCostUsd

        serviceStatsMap[entry.serviceName] = existing.copy(
            totalRequests = newTotalRequests,
            successCount = newSuccess,
            failedCount = newFailed,
            totalDurationMs = newTotalDuration,
            avgLatencyMs = newAvgLatency,
            minLatencyMs = newMinLatency,
            maxLatencyMs = newMaxLatency,
            totalPromptTokens = newPromptTokens,
            totalCompletionTokens = newCompletionTokens,
            totalCostUsd = newCost,
            lastRequestTimestamp = entry.timestamp
        )
    }

    private fun updateEngineStats(entry: ApiUsageLogEntry) {
        val existing = engineStatsMap[entry.engineNumber] ?: EngineUsageStats(
            engineNumber = entry.engineNumber,
            engineName = entry.engineName
        )
        val newCount = existing.requestCount + 1
        val newDuration = existing.totalDurationMs + entry.durationMs
        val newAvg = if (newCount > 0) newDuration / newCount else 0L
        val newCost = existing.totalCostUsd + entry.estimatedCostUsd

        engineStatsMap[entry.engineNumber] = existing.copy(
            requestCount = newCount,
            totalDurationMs = newDuration,
            avgLatencyMs = newAvg,
            totalCostUsd = newCost,
            lastStatus = if (entry.isSuccess) "SUCCESS" else "FAILED"
        )
    }

    @Synchronized
    private fun refreshSummary() {
        val allEntries = logEntries.toList()
        val totalReq = allEntries.size
        val successReq = allEntries.count { it.isSuccess }
        val failedReq = totalReq - successReq
        val rate = if (totalReq > 0) (successReq.toDouble() / totalReq) * 100.0 else 100.0
        val totalDuration = allEntries.sumOf { it.durationMs }
        val avgDuration = if (totalReq > 0) totalDuration / totalReq else 0L
        val totalCost = allEntries.sumOf { it.estimatedCostUsd }
        val promptTokens = allEntries.sumOf { it.promptTokens.toLong() }
        val completionTokens = allEntries.sumOf { it.completionTokens.toLong() }

        val summary = ApiUsageSummary(
            totalRequests = totalReq,
            successfulRequests = successReq,
            failedRequests = failedReq,
            successRatePercent = rate,
            totalLatencyMs = totalDuration,
            avgLatencyMs = avgDuration,
            totalCostUsd = totalCost,
            totalPromptTokens = promptTokens,
            totalCompletionTokens = completionTokens,
            serviceBreakdown = HashMap(serviceStatsMap),
            engineBreakdown = HashMap(engineStatsMap),
            lastUpdatedTimestamp = System.currentTimeMillis()
        )

        _usageSummary.value = summary
        _recentLogs.value = allEntries.take(50)
        _totalCostUsd.value = totalCost
    }

    fun getSummary(): ApiUsageSummary = _usageSummary.value

    fun getRecentLogs(limit: Int = 50): List<ApiUsageLogEntry> = logEntries.take(limit)

    fun getStatsForService(serviceName: String): ServiceUsageStats? = serviceStatsMap[serviceName]

    fun getStatsForEngine(engineNumber: Int): EngineUsageStats? = engineStatsMap[engineNumber]

    /**
     * Clears all recorded telemetry logs and resets stats.
     */
    @Synchronized
    fun resetStats() {
        logEntries.clear()
        serviceStatsMap.clear()
        engineStatsMap.clear()
        refreshSummary()
    }

    /**
     * Generates a clean diagnostic text report summarizing API usage across all 20 engines.
     */
    fun exportReportText(): String {
        val summary = _usageSummary.value
        val sb = StringBuilder()
        sb.appendLine("=== BIKASH AI STUDIO - API USAGE & COST TELEMETRY REPORT ===")
        sb.appendLine("Timestamp: ${System.currentTimeMillis()}")
        sb.appendLine("Total Requests: ${summary.totalRequests}")
        sb.appendLine("Successful: ${summary.successfulRequests} | Failed: ${summary.failedRequests}")
        sb.appendLine("Success Rate: ${String.format("%.1f", summary.successRatePercent)}%")
        sb.appendLine("Average Latency: ${summary.avgLatencyMs} ms (Total: ${summary.totalLatencyMs} ms)")
        sb.appendLine("Total Tokens: ${summary.totalPromptTokens + summary.totalCompletionTokens} (Prompt: ${summary.totalPromptTokens}, Completion: ${summary.totalCompletionTokens})")
        sb.appendLine("Estimated Cost: $${String.format("%.4f", summary.totalCostUsd)} USD")
        sb.appendLine()
        sb.appendLine("--- SERVICE BREAKDOWN ---")
        summary.serviceBreakdown.forEach { (name, stats) ->
            sb.appendLine("• $name: ${stats.totalRequests} reqs (${stats.successCount} pass, ${stats.failedCount} fail) | Avg: ${stats.avgLatencyMs}ms | Cost: $${String.format("%.4f", stats.totalCostUsd)}")
        }
        sb.appendLine()
        sb.appendLine("--- 20 ENGINES BREAKDOWN ---")
        for (i in 1..20) {
            val eng = summary.engineBreakdown[i]
            if (eng != null) {
                sb.appendLine("• Engine $i [${eng.engineName}]: ${eng.requestCount} calls | Avg: ${eng.avgLatencyMs}ms | Status: ${eng.lastStatus} | Cost: $${String.format("%.4f", eng.totalCostUsd)}")
            } else {
                sb.appendLine("• Engine $i [${getStandardEngineName(i)}]: 0 calls | Status: IDLE")
            }
        }
        return sb.toString()
    }

    private fun getStandardEngineName(engineNumber: Int): String {
        return when (engineNumber) {
            1 -> "Supreme Director AI"
            2 -> "Story Intelligence AI"
            3 -> "Screenplay AI"
            4 -> "Dialogue AI"
            5 -> "Character DNA Engine"
            6 -> "Character Consistency AI"
            7 -> "World Building Engine"
            8 -> "Scene Generator"
            9 -> "Storyboard Engine"
            10 -> "Cinematography Engine"
            11 -> "AI Image Generator"
            12 -> "AI Video Generator"
            13 -> "Voice Generator"
            14 -> "Lip Sync Engine"
            15 -> "Music Composer"
            16 -> "Sound Design"
            17 -> "VFX Engine"
            18 -> "Continuity Engine"
            19 -> "Automatic Film Editor"
            20 -> "Cinema Rendering Engine"
            else -> "Cinema Engine $engineNumber"
        }
    }
}
