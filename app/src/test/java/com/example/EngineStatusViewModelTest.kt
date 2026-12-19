package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.diagnostic.EngineAuditStatus
import com.example.model.EngineStatus
import com.example.ui.EngineStatusViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying EngineStatusViewModel and EngineStatus tracking.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineStatusViewModelTest {

    private lateinit var application: Application
    private lateinit var viewModel: EngineStatusViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = EngineStatusViewModel(application)
    }

    @Test
    fun testInitialAuditLoadsAll20Engines() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        val report = viewModel.diagnosticReport.value
        assertNotNull("Diagnostic report should be populated", report)
        assertEquals(20, report?.totalEngines)
        assertEquals(20, report?.engineItems?.size)

        // Verify engineStates list has 20 engines
        val states = viewModel.engineStates.value
        assertEquals(20, states.size)
        assertEquals(1, states.first().engineNumber)
        assertEquals(20, states.last().engineNumber)
    }

    @Test
    fun testEngineStatusEnumAndSummary() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        val summary = viewModel.statusSummary.value
        assertNotNull(summary)
        assertEquals(20, summary?.totalEngines)
        assertTrue((summary?.completeCount ?: 0) > 0)
        assertTrue((summary?.healthPercent ?: 0) in 50..100)

        // Verify EngineStatus enum values
        val allStatuses = EngineStatus.entries
        assertEquals(6, allStatuses.size)
        assertTrue(allStatuses.contains(EngineStatus.COMPLETE))
        assertTrue(allStatuses.contains(EngineStatus.PARTIALLY_IMPLEMENTED))
        assertTrue(allStatuses.contains(EngineStatus.API_NOT_CONFIGURED))
        assertTrue(allStatuses.contains(EngineStatus.NOT_IMPLEMENTED))
    }

    @Test
    fun testLiveEngineExecutionTracking() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        // Test initial state
        val directorInitial = viewModel.getEngineState(1)
        assertNotNull(directorInitial)
        assertFalse(directorInitial?.isRunning ?: true)

        // Update execution for Engine 01 (Supreme Director AI)
        viewModel.updateEngineExecution(
            engineNumber = 1,
            isRunning = true,
            progress = 0.65f,
            log = "Generating cinematic pacing curve..."
        )

        val directorUpdated = viewModel.getEngineState(1)
        assertNotNull(directorUpdated)
        assertTrue(directorUpdated?.isRunning == true)
        assertEquals(0.65f, directorUpdated?.progress ?: 0f, 0.01f)
        assertEquals("Generating cinematic pacing curve...", directorUpdated?.executionLog)

        // Reset execution
        viewModel.updateEngineExecution(
            engineNumber = 1,
            isRunning = false,
            progress = 1.0f,
            log = "Directorial vision complete"
        )
        val directorFinal = viewModel.getEngineState(1)
        assertFalse(directorFinal?.isRunning ?: true)
        assertEquals(1.0f, directorFinal?.progress ?: 0f, 0.01f)
    }

    @Test
    fun testFilteringByStatus() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        // Filter by COMPLETE
        viewModel.setFilter(EngineAuditStatus.COMPLETE)
        assertEquals(EngineAuditStatus.COMPLETE, viewModel.selectedFilter.value)

        val filtered = viewModel.getFilteredEngines()
        assertTrue("Filtered engines should not be empty", filtered.isNotEmpty())
        assertTrue(filtered.all { it.implementationStatus == EngineAuditStatus.COMPLETE })

        // Toggle filter off
        viewModel.setFilter(EngineAuditStatus.COMPLETE)
        assertNull("Toggling same filter should clear it", viewModel.selectedFilter.value)
        assertEquals(20, viewModel.getFilteredEngines().size)
    }

    @Test
    fun testFilteringByEngineStatusModel() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        viewModel.setEngineStatusFilter(EngineStatus.COMPLETE)
        assertEquals(EngineStatus.COMPLETE, viewModel.selectedStatusFilter.value)

        val filtered = viewModel.getFilteredEngineStates()
        assertTrue("Filtered engine states should not be empty", filtered.isNotEmpty())
        assertTrue(filtered.all { it.status == EngineStatus.COMPLETE })

        viewModel.setEngineStatusFilter(EngineStatus.COMPLETE)
        assertNull("Clearing filter should show all 20 engines", viewModel.selectedStatusFilter.value)
        assertEquals(20, viewModel.getFilteredEngineStates().size)
    }

    @Test
    fun testFilteringBySearchQuery() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")

        viewModel.setSearchQuery("Supreme Director")
        val filtered = viewModel.getFilteredEngines()
        assertEquals(1, filtered.size)
        assertEquals("Supreme Director AI", filtered[0].name)

        viewModel.setSearchQuery("Director")
        val directorMatches = viewModel.getFilteredEngines()
        assertTrue(directorMatches.any { it.name == "Supreme Director AI" })

        viewModel.setSearchQuery("")
        assertEquals(20, viewModel.getFilteredEngines().size)
    }

    @Test
    fun testToggleExpandEngineItem() {
        assertNull(viewModel.expandedEngineNumber.value)

        viewModel.toggleExpand(12)
        assertEquals(12, viewModel.expandedEngineNumber.value)

        viewModel.toggleExpand(12)
        assertNull(viewModel.expandedEngineNumber.value)
    }

    @Test
    fun testTelemetryLatencyAndUptimeQueryingFromEngineController() = runBlocking {
        val telemetry = com.example.engines.EngineTelemetry()
        val controller = com.example.engines.EngineController(telemetryLogger = telemetry)

        viewModel.attachEngineController(controller)
        viewModel.auditDirect("proj-mayaavi-01")

        // Initialize Engine 1 and Engine 2 so they have real initializedAtEpochMs timestamps
        controller.initializeEngine(1)
        controller.initializeEngine(2)

        val engine1 = controller.getEngine(1) as com.example.engines.StandardCinemaEngine
        val initEpoch = engine1.initializedAtEpochMs
        assertTrue("Engine 1 should record real initialization epoch", initEpoch > 0L)

        // Record real performance metrics into EngineTelemetry
        telemetry.logExecutionMetric(
            engineNumber = 1,
            engineName = "Supreme Director AI",
            taskName = "direct_scene_01",
            executionTimeMs = 42L,
            memoryUsedMb = 64.0,
            memoryDeltaMb = 2.0,
            state = com.example.engines.EngineState.COMPLETED
        )
        telemetry.logExecutionMetric(
            engineNumber = 1,
            engineName = "Supreme Director AI",
            taskName = "direct_scene_02",
            executionTimeMs = 58L,
            memoryUsedMb = 65.0,
            memoryDeltaMb = 1.0,
            state = com.example.engines.EngineState.COMPLETED
        )
        telemetry.logExecutionMetric(
            engineNumber = 2,
            engineName = "Story Intelligence AI",
            taskName = "story_arc",
            executionTimeMs = 120L,
            memoryUsedMb = 70.0,
            memoryDeltaMb = 3.0,
            state = com.example.engines.EngineState.COMPLETED
        )
        telemetry.logExecutionMetric(
            engineNumber = 2,
            engineName = "Story Intelligence AI",
            taskName = "story_arc_retry",
            executionTimeMs = 240L,
            memoryUsedMb = 72.0,
            memoryDeltaMb = 2.0,
            state = com.example.engines.EngineState.ERROR("Transient timeout")
        )

        val measuredNow = initEpoch + 65_000L
        viewModel.refreshTelemetryMetrics(nowEpochMs = measuredNow)

        val state1 = viewModel.getEngineState(1)!!
        assertEquals(58L, state1.latencyMs)
        assertEquals(50.0, state1.averageLatencyMs!!, 0.01)
        assertEquals(2, state1.telemetrySampleCount)
        assertEquals(65_000L, state1.uptimeMs)
        assertEquals(100.0, state1.uptimePercent!!, 0.01)

        val state2 = viewModel.getEngineState(2)!!
        assertEquals(240L, state2.latencyMs)
        assertEquals(180.0, state2.averageLatencyMs!!, 0.01)
        assertEquals(2, state2.telemetrySampleCount)
        assertEquals(50.0, state2.uptimePercent!!, 0.01)

        // Engine 20 was never initialized or executed -> honest Standby / unmeasured latency
        val state20 = viewModel.getEngineState(20)!!
        assertNull(state20.latencyMs)
        assertEquals(0L, state20.uptimeMs)
        assertNull(state20.uptimePercent)

        val summary = viewModel.statusSummary.value!!
        assertEquals(2, summary.activeUptimeEngines)
        assertEquals(4, summary.totalTelemetrySamples)
        assertEquals(115.0, summary.averageLatencyMs!!, 0.01)
    }

    @Test
    fun testProbeEngineTelemetryDirectPopulatesAll20Engines() = runBlocking {
        viewModel.auditDirect("proj-mayaavi-01")
        viewModel.probeEngineTelemetryDirect()

        val states = viewModel.engineStates.value
        assertEquals(20, states.size)
        assertTrue(
            "All 20 engines should have real latency after telemetry probe",
            states.all { it.latencyMs != null && it.telemetrySampleCount >= 1 }
        )
        assertTrue(
            "All 20 engines should have active uptime tracking after telemetry probe",
            states.all { it.initializedAtEpochMs != null && it.uptimePercent == 100.0 }
        )
        assertEquals(20, viewModel.statusSummary.value?.activeUptimeEngines)
    }
}
