package com.example.engines

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.media.export17.ExportResolution
import com.example.media.export17.SupremeExportStatus
import com.example.media.export17.SupremeRenderJobState
import com.example.ui.EngineTelemetryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * EngineScalingManager
 *
 * Hilt-managed `@Singleton` dynamic resource allocation manager for all 20 independent engines
 * in the ADYA Supreme Cinema Engine.
 *
 * Continuously balances CPU worker thread budgets, heap memory budgets, concurrency permits,
 * and backpressure throttling across engines 1..20 based on:
 * - Current system load (CPU pressure, JVM heap utilization, active engine count)
 * - Per-engine telemetry metrics (latency spikes & memory footprint from [EngineTelemetryLogger])
 * - Live rendering queue priority (directly integrable with Phase 17 [SupremeRenderJobState] queues)
 */
@Singleton
class EngineScalingManager(
    private val registry: EngineRegistry,
    private val telemetryLogger: EngineTelemetryLogger,
    private val resourceProbe: SystemResourceProbe,
    private val policy: ScalingPolicyConfig = ScalingPolicyConfig()
) {
    @Inject
    constructor(
        registry: EngineRegistry,
        telemetryLogger: EngineTelemetryLogger
    ) : this(
        registry = registry,
        telemetryLogger = telemetryLogger,
        resourceProbe = RuntimeSystemResourceProbe(),
        policy = ScalingPolicyConfig()
    )

    private val rebalanceCounter = AtomicLong(0L)
    private val scalingHistory = CopyOnWriteArrayList<ScalingDecisionEvent>()
    private val enginePermits = ConcurrentHashMap<Int, Semaphore>()
    private val enginePermitCapacities = ConcurrentHashMap<Int, Int>()

    @Volatile
    private var currentPriority: RenderQueuePriority = RenderQueuePriority.IDLE

    @Volatile
    private var lastRecordedPriority: RenderQueuePriority? = null

    @Volatile
    private var pendingRenderJobs: Int = 0

    @Volatile
    private var activeCustomLoadOverride: SystemLoadSnapshot? = null

    private val _scalingSnapshot = MutableStateFlow(
        ClusterScalingSnapshot(
            renderQueuePriority = RenderQueuePriority.IDLE,
            systemLoad = resourceProbe.capture(activeEngineCount = 0, pendingRenderJobCount = 0)
        )
    )
    val scalingSnapshot: StateFlow<ClusterScalingSnapshot> = _scalingSnapshot.asStateFlow()

    private val _scalingEvents = MutableStateFlow<List<ScalingDecisionEvent>>(emptyList())
    val scalingEventsFlow: StateFlow<List<ScalingDecisionEvent>> = _scalingEvents.asStateFlow()

    init {
        rebalance()
    }

    /**
     * Updates rendering queue priority explicitly and triggers an immediate cluster rebalance.
     */
    fun setRenderQueuePriority(
        priority: RenderQueuePriority,
        pendingRenderJobCount: Int = pendingRenderJobs
    ): ClusterScalingSnapshot {
        currentPriority = priority
        pendingRenderJobs = pendingRenderJobCount.coerceAtLeast(0)
        return rebalance()
    }

    /**
     * Derives [RenderQueuePriority] directly from live Phase 17 rendering queue jobs
     * (4K / 1080p / 720p active exports and queued backlog) and rebalances all 20 engines.
     */
    fun syncWithRenderQueue(queueJobs: List<SupremeRenderJobState>): ClusterScalingSnapshot {
        val activeJobs = queueJobs.filter { it.status.isActive }
        val queuedJobs = queueJobs.filter { it.status == SupremeExportStatus.QUEUED }
        val pendingCount = activeJobs.size + queuedJobs.size

        val derivedPriority = when {
            activeJobs.any { it.request.resolution == ExportResolution.UHD_4K } ->
                RenderQueuePriority.CRITICAL_4K_EXPORT
            queuedJobs.any { it.request.resolution == ExportResolution.UHD_4K } && pendingCount >= 2 ->
                RenderQueuePriority.CRITICAL_4K_EXPORT
            activeJobs.any { it.request.resolution == ExportResolution.FHD_1080P } || pendingCount >= 3 ->
                RenderQueuePriority.HIGH
            pendingCount >= 1 ->
                RenderQueuePriority.NORMAL
            else ->
                RenderQueuePriority.IDLE
        }

        currentPriority = derivedPriority
        pendingRenderJobs = pendingCount
        return rebalance()
    }

    /**
     * Supplies an explicit [SystemLoadSnapshot] (for telemetry-driven updates or deterministic testing)
     * and immediately recalculates all 20 engine allocations.
     */
    fun updateSystemLoad(loadSnapshot: SystemLoadSnapshot): ClusterScalingSnapshot {
        activeCustomLoadOverride = loadSnapshot
        pendingRenderJobs = loadSnapshot.pendingRenderJobCount.coerceAtLeast(0)
        return rebalance(explicitLoad = loadSnapshot)
    }

    /**
     * Clears any manual load override so subsequent rebalances probe live device resources.
     */
    fun clearLoadOverride(): ClusterScalingSnapshot {
        activeCustomLoadOverride = null
        return rebalance()
    }

    /**
     * Recalculates dynamic CPU threads, memory budgets, concurrency permits, and scaling tiers
     * for all 20 engines based on current load, per-engine telemetry, and rendering queue priority.
     */
    @Synchronized
    fun rebalance(
        explicitLoad: SystemLoadSnapshot? = null,
        explicitPriority: RenderQueuePriority? = null
    ): ClusterScalingSnapshot {
        if (explicitPriority != null) {
            currentPriority = explicitPriority
        }

        val engineStates = registry.getAllEngineStates()
        val runningEngines = engineStates.values.count {
            it is EngineState.RUNNING || it is EngineState.Running || it is EngineState.INITIALIZING
        }
        val load = explicitLoad
            ?: activeCustomLoadOverride
            ?: resourceProbe.capture(
                activeEngineCount = runningEngines,
                pendingRenderJobCount = pendingRenderJobs
            )

        val usableMemoryMb = (load.totalMemoryBudgetMb * (1.0 - policy.memoryReserveFraction))
            .coerceAtLeast(200.0)
        val totalThreadPoolBudget = (load.availableCpuCores * 2).coerceIn(4, 32)
        val underHighLoad = load.compositeLoadScore >= policy.highLoadThreshold
        val underCriticalMemory = load.heapUtilizationFraction >= policy.criticalHeapThreshold

        val engineMetadata = CinematicEngineType.entries.sortedBy { it.engineNumber }

        // Step 1: Compute per-engine priority score and scaling tier
        val rawScores = mutableMapOf<Int, Double>()
        val tiers = mutableMapOf<Int, ScalingTier>()
        val reasons = mutableMapOf<Int, String>()

        for (type in engineMetadata) {
            val engineNum = type.engineNumber
            val domain = CinemaEngineDomain.forEngineNumber(engineNum)
            val state = engineStates[engineNum] ?: EngineState.IDLE
            val recentMetrics = telemetryLogger.getMetricsForEngine(engineNum).takeLast(10)
            val avgLatencyMs = if (recentMetrics.isNotEmpty()) {
                recentMetrics.map { it.executionTimeMs }.average()
            } else {
                0.0
            }
            val isEngineRunning = state is EngineState.RUNNING || state is EngineState.Running
            val isLatencyHotspot = avgLatencyMs > policy.latencyBoostThresholdMs

            val domainBaseWeight = domainBaseWeight(domain)
            val priorityBoost = domainPriorityMultiplier(domain, currentPriority)
            val activeFactor = if (isEngineRunning) 1.25 else 1.0
            val latencyFactor = when {
                isLatencyHotspot && isRenderCriticalDomain(domain) -> 1.20
                isLatencyHotspot && underHighLoad && !isRenderCriticalDomain(domain) -> 0.80
                else -> 1.0
            }

            val score = (domainBaseWeight * priorityBoost * activeFactor * latencyFactor)
                .coerceIn(5.0, 100.0)

            val tier = determineScalingTier(
                domain = domain,
                priority = currentPriority,
                underHighLoad = underHighLoad,
                underCriticalMemory = underCriticalMemory,
                isEngineRunning = isEngineRunning
            )

            rawScores[engineNum] = when (tier) {
                ScalingTier.SUSPENDED -> 0.0
                ScalingTier.THROTTLED -> score * 0.45
                ScalingTier.NORMAL -> score
                ScalingTier.BOOSTED -> score * 1.45
            }
            tiers[engineNum] = tier
            reasons[engineNum] = buildReason(
                domain = domain,
                tier = tier,
                priority = currentPriority,
                underHighLoad = underHighLoad,
                underCriticalMemory = underCriticalMemory,
                isLatencyHotspot = isLatencyHotspot
            )
        }

        // Step 2: Allocate heap memory budgets proportionally within usableMemoryMb
        val totalScore = rawScores.values.sum().coerceAtLeast(1.0)
        val allocations = LinkedHashMap<Int, EngineResourceAllocation>(20)
        var remainingMemoryMb = usableMemoryMb.roundToInt()

        // Reserve floor memory first for non-suspended engines so orchestration & active engines never starve
        val floorBudgets = mutableMapOf<Int, Int>()
        for (type in engineMetadata) {
            val engineNum = type.engineNumber
            val domain = CinemaEngineDomain.forEngineNumber(engineNum)
            val tier = tiers[engineNum] ?: ScalingTier.NORMAL
            val floor = when {
                tier == ScalingTier.SUSPENDED -> 0
                domain == CinemaEngineDomain.SYSTEM_ORCHESTRATION -> policy.minSafetyMemoryForOrchestrationMb
                else -> policy.minMemoryPerActiveEngineMb
            }
            floorBudgets[engineNum] = floor
        }
        val totalFloorMb = floorBudgets.values.sum()
        val distributableMemoryMb = (remainingMemoryMb - totalFloorMb).coerceAtLeast(0)

        var totalMemAssigned = 0
        var totalThreadsAssigned = 0

        for (type in engineMetadata) {
            val engineNum = type.engineNumber
            val domain = CinemaEngineDomain.forEngineNumber(engineNum)
            val tier = tiers[engineNum] ?: ScalingTier.NORMAL
            val weightedScore = rawScores[engineNum] ?: 0.0

            val shareMemoryMb = if (tier == ScalingTier.SUSPENDED) {
                0
            } else {
                val proportional = ((weightedScore / totalScore) * distributableMemoryMb).roundToInt()
                (floorBudgets[engineNum] ?: 0) + proportional
            }

            val threads = computeThreadAllocation(
                tier = tier,
                domain = domain,
                priority = currentPriority,
                availableCores = load.availableCpuCores
            )
            val permits = when (tier) {
                ScalingTier.SUSPENDED -> 0
                ScalingTier.THROTTLED -> 1
                ScalingTier.NORMAL -> max(1, threads / 2)
                ScalingTier.BOOSTED -> max(2, threads)
            }
            val throttleDelayMs = computeThrottleDelayMs(
                tier = tier,
                priority = currentPriority,
                compositeLoadScore = load.compositeLoadScore
            )

            val allocation = EngineResourceAllocation(
                engineNumber = engineNum,
                engineName = type.title,
                domain = domain,
                allocatedThreads = threads,
                memoryBudgetMb = shareMemoryMb,
                maxConcurrentPermits = permits,
                scalingTier = tier,
                priorityScore = (weightedScore.coerceAtMost(100.0) * 10.0).roundToInt() / 10.0,
                throttleDelayMs = throttleDelayMs,
                reason = reasons[engineNum].orEmpty()
            )
            allocations[engineNum] = allocation
            totalMemAssigned += shareMemoryMb
            totalThreadsAssigned += threads
            syncSemaphoreForEngine(engineNum, permits)
        }

        // Normalize rounding overshoot strictly so totalAllocatedMemoryMb <= usableMemoryMb
        val maxAllowedMb = usableMemoryMb.roundToInt()
        if (totalMemAssigned > maxAllowedMb) {
            var excess = totalMemAssigned - maxAllowedMb
            val adjustable = allocations.values
                .filter { it.scalingTier != ScalingTier.SUSPENDED && it.memoryBudgetMb > policy.minMemoryPerActiveEngineMb }
                .sortedBy { it.priorityScore }
            for (item in adjustable) {
                if (excess <= 0) break
                val reducible = (item.memoryBudgetMb - policy.minMemoryPerActiveEngineMb).coerceAtLeast(0)
                val delta = minOf(excess, reducible)
                if (delta > 0) {
                    allocations[item.engineNumber] = item.copy(memoryBudgetMb = item.memoryBudgetMb - delta)
                    totalMemAssigned -= delta
                    excess -= delta
                }
            }
        }

        val boosted = allocations.values.filter { it.scalingTier == ScalingTier.BOOSTED }.map { it.engineNumber }
        val throttled = allocations.values.filter { it.scalingTier == ScalingTier.THROTTLED }.map { it.engineNumber }
        val suspended = allocations.values.filter { it.scalingTier == ScalingTier.SUSPENDED }.map { it.engineNumber }

        val previousAllocations = _scalingSnapshot.value.allocations
        val priorPriority = lastRecordedPriority
        val deltas = allocations.values.mapNotNull { current ->
            val prev = previousAllocations[current.engineNumber]
            val tierChanged = prev != null && prev.scalingTier != current.scalingTier
            val threadsChanged = prev != null && prev.allocatedThreads != current.allocatedThreads
            val memChanged = prev != null && abs(current.memoryBudgetMb - prev.memoryBudgetMb) >= 4
            if (prev == null || tierChanged || threadsChanged || memChanged) {
                EngineScalingDelta(
                    engineNumber = current.engineNumber,
                    engineName = current.engineName,
                    previousTier = prev?.scalingTier,
                    newTier = current.scalingTier,
                    previousThreads = prev?.allocatedThreads ?: 0,
                    newThreads = current.allocatedThreads,
                    previousMemoryMb = prev?.memoryBudgetMb ?: 0,
                    newMemoryMb = current.memoryBudgetMb
                )
            } else {
                null
            }
        }

        val count = rebalanceCounter.incrementAndGet()
        val effectiveThreads = minOf(totalThreadsAssigned, totalThreadPoolBudget * 4)
        val snapshot = ClusterScalingSnapshot(
            renderQueuePriority = currentPriority,
            systemLoad = load,
            allocations = allocations.toMap(),
            totalAllocatedMemoryMb = totalMemAssigned,
            totalAllocatedThreads = effectiveThreads,
            boostedCount = boosted.size,
            throttledCount = throttled.size,
            suspendedCount = suspended.size,
            rebalanceCount = count
        )
        _scalingSnapshot.value = snapshot
        lastRecordedPriority = currentPriority

        val shiftPrefix = if (priorPriority != null && priorPriority != currentPriority) {
            "Shift ${priorPriority.name} -> ${currentPriority.name} • "
        } else {
            ""
        }
        val event = ScalingDecisionEvent(
            renderQueuePriority = currentPriority,
            compositeLoadScore = load.compositeLoadScore,
            boostedEngineNumbers = boosted,
            throttledEngineNumbers = throttled,
            suspendedEngineNumbers = suspended,
            summary = "${shiftPrefix}Priority=${currentPriority.name}, Load=${(load.compositeLoadScore * 100).roundToInt()}%, " +
                "Boosted=${boosted.size}, Throttled=${throttled.size}, Suspended=${suspended.size}",
            eventId = count,
            previousPriority = priorPriority,
            totalAllocatedMemoryMb = totalMemAssigned,
            totalAllocatedThreads = effectiveThreads,
            engineDeltas = deltas
        )
        scalingHistory.add(event)
        while (scalingHistory.size > MAX_HISTORY_EVENTS) {
            scalingHistory.removeAt(0)
        }
        _scalingEvents.value = scalingHistory.toList()

        return snapshot
    }

    /**
     * Returns the current [EngineResourceAllocation] for [engineNumber] (1..20).
     */
    fun getAllocation(engineNumber: Int): EngineResourceAllocation? =
        _scalingSnapshot.value.allocations[engineNumber]

    /**
     * Returns all 20 engine allocations ordered by engine number (1..20).
     */
    fun getAllAllocations(): List<EngineResourceAllocation> =
        _scalingSnapshot.value.allocations.values.sortedBy { it.engineNumber }

    /**
     * Executes [block] under the engine's dynamically allocated concurrency permit and backpressure policy.
     * Throws [EngineResourceSuspendedException] if the engine is currently [ScalingTier.SUSPENDED].
     */
    suspend fun <T> withEngineResourceBudget(
        engineNumber: Int,
        applyBackpressureDelay: Boolean = true,
        block: suspend (EngineResourceAllocation) -> T
    ): T {
        val allocation = getAllocation(engineNumber)
            ?: throw IllegalArgumentException("Unknown engine number $engineNumber (expected 1..20)")

        if (allocation.scalingTier == ScalingTier.SUSPENDED || allocation.maxConcurrentPermits <= 0) {
            throw EngineResourceSuspendedException(
                engineNumber = engineNumber,
                message = "Engine #$engineNumber (${allocation.engineName}) is temporarily suspended: ${allocation.reason}"
            )
        }

        if (applyBackpressureDelay && allocation.throttleDelayMs > 0L) {
            delay(allocation.throttleDelayMs)
        }

        val semaphore = enginePermits.computeIfAbsent(engineNumber) {
            Semaphore(allocation.maxConcurrentPermits.coerceAtLeast(1))
        }
        return semaphore.withPermit {
            block(allocation)
        }
    }

    /**
     * Returns the chronological audit trail of scaling decisions.
     */
    fun getScalingHistory(): List<ScalingDecisionEvent> = scalingHistory.toList()

    /**
     * Embeddable UI component within [EngineScalingManager] that visualizes live resource
     * reallocation events, priority shifts, per-engine resource deltas, and correlated
     * telemetry logs integrated with [EngineTelemetryViewModel].
     */
    @Composable
    fun EngineScalingEventLog(
        telemetryViewModel: EngineTelemetryViewModel = viewModel(),
        modifier: Modifier = Modifier,
        onTriggerPriorityShift: ((RenderQueuePriority) -> Unit)? = null
    ) {
        com.example.ui.components.EngineScalingEventLog(
            scalingManager = this,
            telemetryViewModel = telemetryViewModel,
            modifier = modifier,
            onTriggerPriorityShift = onTriggerPriorityShift
        )
    }

    private fun domainBaseWeight(domain: CinemaEngineDomain): Double = when (domain) {
        CinemaEngineDomain.RENDERING_AND_POST -> 34.0
        CinemaEngineDomain.VISUAL_AND_MOTION -> 26.0
        CinemaEngineDomain.AUDIO_AND_VOICE -> 22.0
        CinemaEngineDomain.CHARACTER_AND_WORLD -> 16.0
        CinemaEngineDomain.SCRIPTING -> 14.0
        CinemaEngineDomain.SYSTEM_ORCHESTRATION -> 18.0
    }

    private fun domainPriorityMultiplier(
        domain: CinemaEngineDomain,
        priority: RenderQueuePriority
    ): Double = when (priority) {
        RenderQueuePriority.IDLE -> 1.0
        RenderQueuePriority.NORMAL -> when (domain) {
            CinemaEngineDomain.RENDERING_AND_POST -> 1.45
            CinemaEngineDomain.AUDIO_AND_VOICE -> 1.25
            CinemaEngineDomain.VISUAL_AND_MOTION -> 1.15
            else -> 0.90
        }
        RenderQueuePriority.HIGH -> when (domain) {
            CinemaEngineDomain.RENDERING_AND_POST -> 2.10
            CinemaEngineDomain.AUDIO_AND_VOICE -> 1.55
            CinemaEngineDomain.VISUAL_AND_MOTION -> 1.25
            CinemaEngineDomain.SYSTEM_ORCHESTRATION -> 1.10
            else -> 0.65
        }
        RenderQueuePriority.CRITICAL_4K_EXPORT -> when (domain) {
            CinemaEngineDomain.RENDERING_AND_POST -> 2.80
            CinemaEngineDomain.AUDIO_AND_VOICE -> 1.85
            CinemaEngineDomain.VISUAL_AND_MOTION -> 1.20
            CinemaEngineDomain.SYSTEM_ORCHESTRATION -> 1.20
            else -> 0.45
        }
        RenderQueuePriority.EMERGENCY_MASTERING -> when (domain) {
            CinemaEngineDomain.RENDERING_AND_POST -> 3.40
            CinemaEngineDomain.AUDIO_AND_VOICE -> 1.90
            CinemaEngineDomain.SYSTEM_ORCHESTRATION -> 1.30
            else -> 0.30
        }
    }

    private fun isRenderCriticalDomain(domain: CinemaEngineDomain): Boolean =
        domain == CinemaEngineDomain.RENDERING_AND_POST ||
            domain == CinemaEngineDomain.AUDIO_AND_VOICE ||
            domain == CinemaEngineDomain.SYSTEM_ORCHESTRATION

    private fun determineScalingTier(
        domain: CinemaEngineDomain,
        priority: RenderQueuePriority,
        underHighLoad: Boolean,
        underCriticalMemory: Boolean,
        isEngineRunning: Boolean
    ): ScalingTier {
        // System Orchestration (Engines 19 & 20) is NEVER suspended so health/healing stays alive.
        if (domain == CinemaEngineDomain.SYSTEM_ORCHESTRATION) {
            return if (underCriticalMemory || priority == RenderQueuePriority.EMERGENCY_MASTERING) {
                ScalingTier.NORMAL
            } else {
                ScalingTier.NORMAL
            }
        }

        // Under critical memory pressure (>85% heap) or emergency master lock, suspend non-essential pre-production engines
        if (underCriticalMemory && (domain == CinemaEngineDomain.SCRIPTING || domain == CinemaEngineDomain.CHARACTER_AND_WORLD)) {
            return ScalingTier.SUSPENDED
        }
        if (priority == RenderQueuePriority.EMERGENCY_MASTERING && !isRenderCriticalDomain(domain)) {
            return ScalingTier.SUSPENDED
        }

        return when (priority) {
            RenderQueuePriority.CRITICAL_4K_EXPORT, RenderQueuePriority.EMERGENCY_MASTERING -> when (domain) {
                CinemaEngineDomain.RENDERING_AND_POST, CinemaEngineDomain.AUDIO_AND_VOICE -> ScalingTier.BOOSTED
                CinemaEngineDomain.VISUAL_AND_MOTION -> if (underHighLoad) ScalingTier.THROTTLED else ScalingTier.NORMAL
                else -> ScalingTier.THROTTLED
            }
            RenderQueuePriority.HIGH -> when (domain) {
                CinemaEngineDomain.RENDERING_AND_POST -> ScalingTier.BOOSTED
                CinemaEngineDomain.AUDIO_AND_VOICE -> if (underHighLoad) ScalingTier.BOOSTED else ScalingTier.NORMAL
                CinemaEngineDomain.SCRIPTING, CinemaEngineDomain.CHARACTER_AND_WORLD -> ScalingTier.THROTTLED
                else -> ScalingTier.NORMAL
            }
            RenderQueuePriority.NORMAL -> when {
                domain == CinemaEngineDomain.RENDERING_AND_POST -> ScalingTier.BOOSTED
                underHighLoad && (domain == CinemaEngineDomain.SCRIPTING || domain == CinemaEngineDomain.CHARACTER_AND_WORLD) ->
                    ScalingTier.THROTTLED
                else -> ScalingTier.NORMAL
            }
            RenderQueuePriority.IDLE -> when {
                underHighLoad && !isEngineRunning && domain == CinemaEngineDomain.SCRIPTING -> ScalingTier.THROTTLED
                isEngineRunning && !underHighLoad -> ScalingTier.BOOSTED
                else -> ScalingTier.NORMAL
            }
        }
    }

    private fun computeThreadAllocation(
        tier: ScalingTier,
        domain: CinemaEngineDomain,
        priority: RenderQueuePriority,
        availableCores: Int
    ): Int {
        val cores = availableCores.coerceAtLeast(2)
        return when (tier) {
            ScalingTier.SUSPENDED -> 0
            ScalingTier.THROTTLED -> 1
            ScalingTier.NORMAL -> when (domain) {
                CinemaEngineDomain.RENDERING_AND_POST -> (cores / 2).coerceIn(2, 4)
                CinemaEngineDomain.VISUAL_AND_MOTION, CinemaEngineDomain.AUDIO_AND_VOICE ->
                    (cores / 3).coerceIn(1, 3)
                else -> (cores / 4).coerceIn(1, 2)
            }
            ScalingTier.BOOSTED -> when {
                domain == CinemaEngineDomain.RENDERING_AND_POST &&
                    (priority == RenderQueuePriority.CRITICAL_4K_EXPORT || priority == RenderQueuePriority.EMERGENCY_MASTERING) ->
                    cores.coerceIn(3, 8)
                domain == CinemaEngineDomain.RENDERING_AND_POST ->
                    ((cores * 3) / 4).coerceIn(2, 6)
                else -> (cores / 2).coerceIn(2, 4)
            }
        }
    }

    private fun computeThrottleDelayMs(
        tier: ScalingTier,
        priority: RenderQueuePriority,
        compositeLoadScore: Double
    ): Long {
        if (tier != ScalingTier.THROTTLED) return 0L
        val priorityBase = when (priority) {
            RenderQueuePriority.IDLE -> 40L
            RenderQueuePriority.NORMAL -> 80L
            RenderQueuePriority.HIGH -> 160L
            RenderQueuePriority.CRITICAL_4K_EXPORT -> 240L
            RenderQueuePriority.EMERGENCY_MASTERING -> policy.maxThrottleDelayMs
        }
        val loadScaled = (priorityBase * (0.7 + compositeLoadScore * 0.6)).roundToInt().toLong()
        return loadScaled.coerceIn(25L, policy.maxThrottleDelayMs)
    }

    private fun buildReason(
        domain: CinemaEngineDomain,
        tier: ScalingTier,
        priority: RenderQueuePriority,
        underHighLoad: Boolean,
        underCriticalMemory: Boolean,
        isLatencyHotspot: Boolean
    ): String = when (tier) {
        ScalingTier.SUSPENDED -> if (underCriticalMemory) {
            "Suspended under critical heap pressure (>85%) to protect rendering stability."
        } else {
            "Suspended during ${priority.displayLabel} to dedicate full cluster capacity to mastering."
        }
        ScalingTier.BOOSTED -> buildString {
            append("Boosted for ${priority.displayLabel} (${domain.displayName})")
            if (isLatencyHotspot) append(" + latency hotspot relief")
        }
        ScalingTier.THROTTLED -> buildString {
            append("Throttled to prioritize rendering queue (${priority.displayLabel})")
            if (underHighLoad) append(" under elevated system load")
        }
        ScalingTier.NORMAL -> "Balanced allocation for ${domain.displayName}."
    }

    private fun syncSemaphoreForEngine(engineNumber: Int, desiredPermits: Int) {
        val safePermits = desiredPermits.coerceAtLeast(1)
        val existingCapacity = enginePermitCapacities[engineNumber]
        if (existingCapacity != safePermits) {
            enginePermitCapacities[engineNumber] = safePermits
            enginePermits[engineNumber] = Semaphore(safePermits)
        }
    }

    companion object {
        private const val MAX_HISTORY_EVENTS = 100
    }
}
