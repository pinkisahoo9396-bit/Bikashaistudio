package com.example.engines

/**
 * Priority level of the rendering & export pipeline driving dynamic resource reallocation
 * across the 20 independent engines in the ADYA Supreme Cinema Engine.
 */
enum class RenderQueuePriority(
    val weightMultiplier: Double,
    val displayLabel: String
) {
    IDLE(1.0, "Idle (Balanced Studio)"),
    NORMAL(1.35, "Normal Render Queue"),
    HIGH(1.85, "High Priority Render"),
    CRITICAL_4K_EXPORT(2.60, "Critical 4K Master Export"),
    EMERGENCY_MASTERING(3.20, "Emergency Master Lock")
}

/**
 * Current dynamic scaling tier assigned to an individual cinema engine (1..20).
 */
enum class ScalingTier {
    BOOSTED,
    NORMAL,
    THROTTLED,
    SUSPENDED
}

/**
 * Snapshot of current device/cluster resource pressure and workload.
 */
data class SystemLoadSnapshot(
    val cpuLoadFraction: Double,           // 0.0..1.0
    val heapUtilizationFraction: Double,   // 0.0..1.0
    val availableMemoryMb: Double,
    val totalMemoryBudgetMb: Double,
    val availableCpuCores: Int,
    val activeEngineCount: Int,
    val pendingRenderJobCount: Int,
    val capturedAtMs: Long = System.currentTimeMillis()
) {
    val compositeLoadScore: Double
        get() = ((cpuLoadFraction.coerceIn(0.0, 1.0) * 0.55) +
            (heapUtilizationFraction.coerceIn(0.0, 1.0) * 0.45)).coerceIn(0.0, 1.0)
}

/**
 * Concrete dynamic resource allocation assigned to one of the 20 cinema engines.
 */
data class EngineResourceAllocation(
    val engineNumber: Int,
    val engineName: String,
    val domain: CinemaEngineDomain,
    val allocatedThreads: Int,
    val memoryBudgetMb: Int,
    val maxConcurrentPermits: Int,
    val scalingTier: ScalingTier,
    val priorityScore: Double,
    val throttleDelayMs: Long,
    val reason: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Per-engine resource reallocation delta recorded during a scaling rebalance.
 */
data class EngineScalingDelta(
    val engineNumber: Int,
    val engineName: String,
    val previousTier: ScalingTier?,
    val newTier: ScalingTier,
    val previousThreads: Int,
    val newThreads: Int,
    val previousMemoryMb: Int,
    val newMemoryMb: Int
) {
    val threadDelta: Int get() = newThreads - previousThreads
    val memoryDeltaMb: Int get() = newMemoryMb - previousMemoryMb
    val tierChanged: Boolean get() = previousTier != null && previousTier != newTier
}

/**
 * Audit record emitted whenever [EngineScalingManager] rebalances cluster resources.
 */
data class ScalingDecisionEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val renderQueuePriority: RenderQueuePriority,
    val compositeLoadScore: Double,
    val boostedEngineNumbers: List<Int>,
    val throttledEngineNumbers: List<Int>,
    val suspendedEngineNumbers: List<Int>,
    val summary: String,
    val eventId: Long = 0L,
    val previousPriority: RenderQueuePriority? = null,
    val totalAllocatedMemoryMb: Int = 0,
    val totalAllocatedThreads: Int = 0,
    val engineDeltas: List<EngineScalingDelta> = emptyList()
) {
    val isPriorityShift: Boolean
        get() = previousPriority != null && previousPriority != renderQueuePriority
}

/**
 * Complete reactive snapshot of resource allocations across all 20 cinematic engines.
 */
data class ClusterScalingSnapshot(
    val renderQueuePriority: RenderQueuePriority = RenderQueuePriority.IDLE,
    val systemLoad: SystemLoadSnapshot,
    val allocations: Map<Int, EngineResourceAllocation> = emptyMap(),
    val totalAllocatedMemoryMb: Int = 0,
    val totalAllocatedThreads: Int = 0,
    val boostedCount: Int = 0,
    val throttledCount: Int = 0,
    val suspendedCount: Int = 0,
    val rebalanceCount: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Tunable policy thresholds governing [EngineScalingManager] decisions.
 */
data class ScalingPolicyConfig(
    val highLoadThreshold: Double = 0.72,
    val criticalHeapThreshold: Double = 0.85,
    val latencyBoostThresholdMs: Long = 500L,
    val minMemoryPerActiveEngineMb: Int = 12,
    val minSafetyMemoryForOrchestrationMb: Int = 16,
    val maxThrottleDelayMs: Long = 350L,
    val memoryReserveFraction: Double = 0.15
)

/**
 * Exception raised when a caller attempts to run a task on an engine currently
 * [ScalingTier.SUSPENDED] due to critical memory pressure or emergency render lock.
 */
class EngineResourceSuspendedException(
    val engineNumber: Int,
    message: String
) : IllegalStateException(message)

/**
 * Abstraction for inspecting host CPU and JVM heap resources so scaling logic
 * reads real runtime metrics in production while remaining deterministic in tests.
 */
fun interface SystemResourceProbe {
    fun capture(activeEngineCount: Int, pendingRenderJobCount: Int): SystemLoadSnapshot
}

/**
 * Default production probe using Android/JVM [Runtime] telemetry.
 */
class RuntimeSystemResourceProbe : SystemResourceProbe {
    override fun capture(activeEngineCount: Int, pendingRenderJobCount: Int): SystemLoadSnapshot {
        val runtime = Runtime.getRuntime()
        val cores = runtime.availableProcessors().coerceAtLeast(2)
        val maxMemBytes = runtime.maxMemory().coerceAtLeast(256L * 1024L * 1024L)
        val usedBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val maxMemMb = maxMemBytes / (1024.0 * 1024.0)
        val usedMb = usedBytes / (1024.0 * 1024.0)
        val availableMb = (maxMemMb - usedMb).coerceAtLeast(32.0)
        val heapFraction = (usedBytes.toDouble() / maxMemBytes.toDouble()).coerceIn(0.0, 1.0)
        // Estimate CPU pressure from active engines + queued render work relative to core count
        val workloadUnits = activeEngineCount.toDouble() + (pendingRenderJobCount * 1.5)
        val cpuFraction = (workloadUnits / (cores * 2.0)).coerceIn(0.0, 1.0)

        return SystemLoadSnapshot(
            cpuLoadFraction = cpuFraction,
            heapUtilizationFraction = heapFraction,
            availableMemoryMb = availableMb,
            totalMemoryBudgetMb = (maxMemMb * 0.85).coerceAtLeast(128.0),
            availableCpuCores = cores,
            activeEngineCount = activeEngineCount,
            pendingRenderJobCount = pendingRenderJobCount
        )
    }
}
