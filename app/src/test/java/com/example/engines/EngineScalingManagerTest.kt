package com.example.engines

import com.example.media.export17.ExportResolution
import com.example.media.export17.SupremeExportRequest
import com.example.media.export17.SupremeExportStatus
import com.example.media.export17.SupremeRenderJobState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class EngineScalingManagerTest {

    private lateinit var telemetry: EngineTelemetry
    private lateinit var registry: EngineRegistry
    private lateinit var scalingManager: EngineScalingManager

    private val baselineLoad = SystemLoadSnapshot(
        cpuLoadFraction = 0.25,
        heapUtilizationFraction = 0.35,
        availableMemoryMb = 640.0,
        totalMemoryBudgetMb = 1024.0,
        availableCpuCores = 8,
        activeEngineCount = 1,
        pendingRenderJobCount = 0
    )

    @Before
    fun setUp() {
        telemetry = EngineTelemetry()
        registry = EngineRegistry(injectedEngines = emptyMap(), telemetryLogger = telemetry)
        scalingManager = EngineScalingManager(
            registry = registry,
            telemetryLogger = telemetry,
            resourceProbe = SystemResourceProbe { active, pending ->
                baselineLoad.copy(activeEngineCount = active, pendingRenderJobCount = pending)
            }
        )
    }

    @Test
    fun initialRebalance_allocatesResourcesAcrossAll20EnginesWithinMemoryCap() {
        val snapshot = scalingManager.scalingSnapshot.value

        assertEquals(20, snapshot.allocations.size)
        for (engineNumber in 1..20) {
            val alloc = scalingManager.getAllocation(engineNumber)
            assertNotNull("Expected allocation for engine #$engineNumber", alloc)
            assertTrue("Engine #$engineNumber should have >=1 thread when idle", alloc!!.allocatedThreads >= 1)
            assertTrue("Engine #$engineNumber should have >=12MB memory when idle", alloc.memoryBudgetMb >= 12)
            assertTrue("Engine #$engineNumber should have >=1 permit when idle", alloc.maxConcurrentPermits >= 1)
        }

        val maxUsableMb = (baselineLoad.totalMemoryBudgetMb * (1.0 - ScalingPolicyConfig().memoryReserveFraction)).toInt()
        assertTrue(
            "Total allocated memory (${snapshot.totalAllocatedMemoryMb}MB) must not exceed usable cap (${maxUsableMb}MB)",
            snapshot.totalAllocatedMemoryMb <= maxUsableMb
        )
    }

    @Test
    fun syncWithRenderQueue_elevatesPriorityFor4K_1080p_720p_andReturnsToIdleWhenDone() {
        val job4k = SupremeRenderJobState(
            request = SupremeExportRequest(
                jobId = "job-4k",
                projectId = "p1",
                projectTitle = "Epic Film",
                outputFileName = "Epic_4K.mp4",
                resolution = ExportResolution.UHD_4K
            ),
            status = SupremeExportStatus.ENCODING_MP4
        )
        val snap4k = scalingManager.syncWithRenderQueue(listOf(job4k))
        assertEquals(RenderQueuePriority.CRITICAL_4K_EXPORT, snap4k.renderQueuePriority)

        // Rendering & Post (Engine 18) and Audio (Engine 12) must be BOOSTED during 4K export
        val renderEngineAlloc = scalingManager.getAllocation(18)!!
        val audioEngineAlloc = scalingManager.getAllocation(12)!!
        val scriptingEngineAlloc = scalingManager.getAllocation(2)!!

        assertEquals(ScalingTier.BOOSTED, renderEngineAlloc.scalingTier)
        assertEquals(ScalingTier.BOOSTED, audioEngineAlloc.scalingTier)
        assertEquals(ScalingTier.THROTTLED, scriptingEngineAlloc.scalingTier)
        assertTrue(renderEngineAlloc.memoryBudgetMb > scriptingEngineAlloc.memoryBudgetMb)
        assertTrue(renderEngineAlloc.allocatedThreads > scriptingEngineAlloc.allocatedThreads)
        assertTrue(scriptingEngineAlloc.throttleDelayMs > 0L)

        // 1080p active export -> HIGH priority
        val job1080 = job4k.copy(
            request = job4k.request.copy(jobId = "job-1080", resolution = ExportResolution.FHD_1080P),
            status = SupremeExportStatus.MERGING_SCENES
        )
        val snap1080 = scalingManager.syncWithRenderQueue(listOf(job1080))
        assertEquals(RenderQueuePriority.HIGH, snap1080.renderQueuePriority)

        // 720p single export -> NORMAL priority
        val job720 = job4k.copy(
            request = job4k.request.copy(jobId = "job-720", resolution = ExportResolution.HD_720P),
            status = SupremeExportStatus.QUEUED
        )
        val snap720 = scalingManager.syncWithRenderQueue(listOf(job720))
        assertEquals(RenderQueuePriority.NORMAL, snap720.renderQueuePriority)

        // All terminal -> returns to IDLE
        val snapIdle = scalingManager.syncWithRenderQueue(
            listOf(job4k.copy(status = SupremeExportStatus.COMPLETED))
        )
        assertEquals(RenderQueuePriority.IDLE, snapIdle.renderQueuePriority)
    }

    @Test
    fun criticalHeapLoad_suspendsPreProductionEnginesWhileProtectingOrchestrationAndRendering() {
        scalingManager.setRenderQueuePriority(RenderQueuePriority.HIGH, pendingRenderJobCount = 2)
        val criticalLoad = SystemLoadSnapshot(
            cpuLoadFraction = 0.88,
            heapUtilizationFraction = 0.91,
            availableMemoryMb = 90.0,
            totalMemoryBudgetMb = 1024.0,
            availableCpuCores = 8,
            activeEngineCount = 6,
            pendingRenderJobCount = 2
        )

        val snapshot = scalingManager.updateSystemLoad(criticalLoad)

        // Pre-production Scripting (#1..3) and Character/World (#4..6, 16) suspended under critical heap
        assertEquals(ScalingTier.SUSPENDED, snapshot.allocations[2]!!.scalingTier)
        assertEquals(0, snapshot.allocations[2]!!.allocatedThreads)
        assertEquals(0, snapshot.allocations[2]!!.maxConcurrentPermits)
        assertEquals(ScalingTier.SUSPENDED, snapshot.allocations[5]!!.scalingTier)

        // Rendering (#18) remains BOOSTED and System Orchestration (#19, #20) stays operational
        assertEquals(ScalingTier.BOOSTED, snapshot.allocations[18]!!.scalingTier)
        assertTrue(snapshot.allocations[19]!!.scalingTier != ScalingTier.SUSPENDED)
        assertTrue(snapshot.allocations[20]!!.scalingTier != ScalingTier.SUSPENDED)
        assertTrue(snapshot.allocations[19]!!.memoryBudgetMb >= ScalingPolicyConfig().minSafetyMemoryForOrchestrationMb)
        assertTrue(snapshot.suspendedCount >= 7)
    }

    @Test
    fun withEngineResourceBudget_enforcesConcurrencyLimit_andRejectsSuspendedEngines() = runBlocking {
        // Under CRITICAL_4K_EXPORT, Engine #1 is THROTTLED (1 permit max)
        scalingManager.setRenderQueuePriority(RenderQueuePriority.CRITICAL_4K_EXPORT, pendingRenderJobCount = 1)
        assertEquals(1, scalingManager.getAllocation(1)!!.maxConcurrentPermits)

        val inFlight = AtomicInteger(0)
        val maxConcurrentObserved = AtomicInteger(0)

        val jobs = (1..3).map {
            async {
                scalingManager.withEngineResourceBudget(engineNumber = 1, applyBackpressureDelay = false) {
                    val current = inFlight.incrementAndGet()
                    maxConcurrentObserved.updateAndGet { prev -> maxOf(prev, current) }
                    delay(40L)
                    inFlight.decrementAndGet()
                    "done"
                }
            }
        }
        val results = jobs.awaitAll()
        assertEquals(3, results.size)
        assertEquals("Throttled engine must enforce 1 concurrent permit", 1, maxConcurrentObserved.get())

        // Emergency mastering suspends Engine #1 -> withEngineResourceBudget must throw EngineResourceSuspendedException
        scalingManager.setRenderQueuePriority(RenderQueuePriority.EMERGENCY_MASTERING, pendingRenderJobCount = 1)
        try {
            scalingManager.withEngineResourceBudget(engineNumber = 1, applyBackpressureDelay = false) {
                "should_not_run"
            }
            fail("Expected EngineResourceSuspendedException for suspended Engine #1")
        } catch (expected: EngineResourceSuspendedException) {
            assertEquals(1, expected.engineNumber)
        }
    }

    @Test
    fun telemetryLatencySpike_boostsRenderBottleneckAndRecordsAuditEvents() {
        // Record >500ms latency hotspot on Engine #17 (Post-Production)
        telemetry.logExecutionMetric(
            engineNumber = 17,
            engineName = "Post-Production Engine",
            taskName = "color_grade_4k",
            executionTimeMs = 820L,
            memoryUsedMb = 220.0,
            state = EngineState.COMPLETED
        )

        val snapshot = scalingManager.setRenderQueuePriority(RenderQueuePriority.HIGH, pendingRenderJobCount = 2)
        val engine17 = snapshot.allocations[17]!!

        assertEquals(ScalingTier.BOOSTED, engine17.scalingTier)
        assertTrue(engine17.reason.contains("latency hotspot relief"))
        assertTrue(scalingManager.getScalingHistory().isNotEmpty())
        assertTrue(snapshot.rebalanceCount >= 2L)
    }
}
