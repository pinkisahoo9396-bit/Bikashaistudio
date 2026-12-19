package com.example.engines

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class EngineTelemetryTest {

    private lateinit var telemetryLogger: DefaultEngineTelemetryLogger
    private lateinit var controller: EngineController

    @Before
    fun setUp() {
        telemetryLogger = DefaultEngineTelemetryLogger()
        controller = EngineController(telemetryLogger = telemetryLogger)
    }

    @Test
    fun testTelemetryCapturesExecutionTimeAndMemoryForAll20Engines() {
        controller.initializeEngine()
        val pipelineState = controller.startPipeline("render_cinema_sequence")
        assertEquals(EngineState.COMPLETED, pipelineState)

        val allMetrics = controller.getAllPerformanceMetrics()
        assertEquals(20, allMetrics.size)

        val summary = controller.getPerformanceSummary()
        assertEquals(20, summary.totalTasksRecorded)
        assertEquals(20, summary.activeMonitoredEngines)
        assertTrue("Current heap memory should be >= 0", summary.currentHeapMemoryMb >= 0.0)
        assertTrue("Peak heap memory should be >= current", summary.peakHeapMemoryMb >= summary.currentHeapMemoryMb)

        for (engineNumber in 1..20) {
            val engineMetrics = controller.getEnginePerformanceMetrics(engineNumber)
            assertEquals("Engine #$engineNumber should record 1 execution metric", 1, engineMetrics.size)
            assertEquals("render_cinema_sequence", engineMetrics[0].taskName)
            assertEquals(EngineState.COMPLETED, engineMetrics[0].state)
            assertTrue(engineMetrics[0].executionTimeMs >= 0L)
            assertTrue(engineMetrics[0].memoryUsedMb >= 0.0)
        }
    }

    @Test
    fun testLifecycleEventsRecordedDuringInitializePauseResumeAndStop() {
        controller.initializeEngine()
        controller.pausePipeline()
        controller.resumePipeline()
        controller.stopPipeline()

        val events = telemetryLogger.getLifecycleEvents()
        assertTrue("Lifecycle events should be logged across all 20 engines", events.size >= 80)
        assertTrue(events.any { it.state == EngineState.IDLE && it.message == "Initialized" })
        assertTrue(events.any { it.state == EngineState.Paused })
        assertTrue(events.any { it.state == EngineState.Running })
        assertTrue(events.any { it.state == EngineState.Stopped })
    }

    @Test
    fun testClearTelemetryResetsMetricsAndSummary() {
        controller.executeEngineTask(1, "generate_director_treatment")
        assertEquals(1, controller.getAllPerformanceMetrics().size)

        controller.clearTelemetry()
        assertEquals(0, controller.getAllPerformanceMetrics().size)
        assertEquals(0, controller.getPerformanceSummary().totalTasksRecorded)
        assertEquals(0, telemetryLogger.getLifecycleEvents().size)
    }

    @Test
    fun testEngineTelemetryClassScopedHandleAndMeasureAndLogAcrossAll20Engines() {
        val telemetry = EngineTelemetry()
        assertTrue(telemetry is EngineTelemetryLogger)

        for (engineType in CinematicEngineType.values()) {
            val scoped = telemetry.forEngine(engineType.engineNumber, engineType.title)
            val result = scoped.measureTask("benchmark_task_${engineType.engineNumber}") {
                EngineState.COMPLETED
            }
            assertEquals(EngineState.COMPLETED, result)
        }

        val directState = telemetry.measureAndLog(1, "Supreme Director AI", "direct_check") {
            EngineState.COMPLETED
        }
        assertEquals(EngineState.COMPLETED, directState)
        assertEquals(21, telemetry.getAllMetrics().size)
        assertEquals(20, telemetry.getTelemetrySummary().activeMonitoredEngines)
        assertTrue(telemetry.getAverageExecutionTimeMs(1) >= 0.0)
        assertTrue(telemetry.getLatestMemoryUsageMb(1) >= 0.0)
    }
}
