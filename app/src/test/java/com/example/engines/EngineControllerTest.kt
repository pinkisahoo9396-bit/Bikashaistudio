package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EngineControllerTest {

    private lateinit var controller: EngineController

    @Before
    fun setUp() {
        controller = EngineController()
    }

    @Test
    fun testImplementsProjectFactory() {
        assertTrue(controller is ProjectFactory)
        val clazz = EngineController::class.java
        assertNotNull(clazz.getMethod("initializeEngine"))
        assertNotNull(clazz.getMethod("executeTask", String::class.java))
        assertNotNull(clazz.getMethod("getStatus"))
    }

    @Test
    fun testInitialStateHasTwentyEnginesIdle() {
        assertEquals(EngineState.IDLE, controller.getStatus())
        val engines = controller.getAllEngines()
        assertEquals(20, engines.size)
        assertEquals(20, controller.getIdleEngineCount())

        val summary = controller.getEcosystemSummary()
        assertEquals(20, summary.totalEngines)
        assertEquals(20, summary.idleEngines)
        assertEquals(0, summary.queueSize)
        assertEquals(100, summary.overallHealthPercent)
    }

    @Test
    fun testInitializeEngineTransitionsToIdle() {
        controller.initializeEngine()

        val status = controller.getStatus()
        assertEquals(EngineState.IDLE, status)
        assertEquals(20, controller.getIdleEngineCount())

        val directorStatus = controller.getEngineStatus(1)
        assertEquals(EngineState.IDLE, directorStatus)
    }

    @Test
    fun testExecuteTaskStudioWideTransitionsToCompleted() {
        controller.initializeEngine()
        val result = controller.executeTask("render_scene_timeline")

        assertEquals(EngineState.COMPLETED, result)
        assertEquals(controller.getStatus(), result)
    }

    @Test
    fun testExecuteTaskRoutedToSpecificEngine() {
        controller.initializeEngine()
        val result = controller.executeTask("engine:3:generate_screenplay_dialogue")

        assertEquals(EngineState.COMPLETED, result)

        val screenplayEngine = controller.getEngine(3) as? BaseEngine
        assertNotNull(screenplayEngine)
        assertEquals("generate_screenplay_dialogue", screenplayEngine?.lastTaskExecuted)
    }

    @Test
    fun testTaskQueueingAndBatchProcessing() {
        controller.initializeEngine()

        controller.queueTask(engineNumber = 1, task = "analyze_movie_concept")
        controller.queueTask(engineNumber = 2, task = "write_story_logline")
        controller.queueTask(engineNumber = 3, task = "format_scene_screenplay")

        assertEquals(3, controller.getQueueSize())
        assertEquals(3, controller.getPendingTasks().size)

        val processed = controller.processQueue()
        assertEquals(3, processed.size)
        assertEquals(0, controller.getQueueSize())
        assertTrue(processed.all { it.isProcessed && it.resultState == EngineState.COMPLETED })

        assertEquals(3, controller.getTaskHistory().size)
    }

    @Test
    fun testExecuteTaskWithProcessQueueCommand() {
        controller.initializeEngine()
        controller.queueTask(engineNumber = 7, task = "calculate_anamorphic_focal_length")
        assertEquals(1, controller.getQueueSize())

        val result = controller.executeTask("process_queue")
        assertEquals(EngineState.COMPLETED, result)
        assertEquals(0, controller.getQueueSize())
    }

    @Test
    fun testInitializeIndividualEngine() {
        val result = controller.initializeEngine(7) // Cinematography engine
        assertTrue(result.isSuccess)
        assertEquals(EngineState.IDLE, controller.getEngineStatus(7))
    }

    @Test
    fun testEngineFailurePropagatesToControllerInit() {
        val failingEngine = object : IndividualCinematicEngine(1, "Faulty Engine", "Test") {
            override fun initializeEngine() {
                setError("Hardware fault in optical flare pipeline")
            }
        }
        controller.registerEngine(1, failingEngine)
        controller.initializeEngine()

        val status = controller.getStatus()
        assertTrue(status is EngineState.ERROR)
        val error = status as EngineState.ERROR
        assertEquals("Hardware fault in optical flare pipeline", error.message)
    }

    @Test
    fun testHealthSnapshotsListAllTwentyEngines() {
        val snapshots = controller.getHealthSnapshots()
        assertEquals(20, snapshots.size)
        assertEquals("Supreme Director AI", snapshots[0].name)
        assertEquals("Autonomous Self-Healing & Cooling AI", snapshots[19].name)
    }

    @Test
    fun testResetAllEnginesClearsQueue() {
        controller.queueTask(engineNumber = 1, task = "temporary_task")
        assertEquals(1, controller.getQueueSize())

        controller.resetAllEngines()

        assertEquals(EngineState.IDLE, controller.getStatus())
        assertEquals(0, controller.getQueueSize())
    }

    @Test
    fun testDashboardStatusSummary() {
        controller.initializeEngine()
        controller.queueTask(engineNumber = 2, task = "narrative_arc")

        val dashboardSummary = controller.getStatusSummaryForDashboard()
        assertEquals(20, dashboardSummary.totalEngines)
        assertEquals(20, dashboardSummary.idleCount)
        assertEquals(1, dashboardSummary.queuedTasksCount)
        assertEquals(100, dashboardSummary.overallHealthPercent)
        assertEquals(EngineState.IDLE, dashboardSummary.controllerStatus)
        assertEquals(20, dashboardSummary.engineStatuses.size)
    }

    @Test
    fun testStartAndStopCinematicPipelineAcrossAll20RegistryEngines() {
        controller.initializeEngine()
        val pipelineState = controller.startPipeline("produce_trailer_sequence")

        assertEquals(EngineState.COMPLETED, pipelineState)
        assertEquals(100, controller.pipelineProgressPercent.value)
        assertEquals(20, controller.getCompletedEngineCount())

        val stoppedState = controller.stopPipeline()
        assertEquals(EngineState.Stopped, stoppedState)
        assertEquals(EngineState.Stopped, controller.getStatus())
        assertTrue((1..20).all { controller.getEngineStatus(it) == EngineState.Stopped })
    }

    @Test
    fun testPauseAndResumeCinematicPipeline() {
        controller.initializeEngine()

        val paused = controller.pausePipeline()
        assertEquals(EngineState.Paused, paused)
        assertEquals(EngineState.Paused, controller.getEngineStatus(5))

        val resumed = controller.resumePipeline()
        assertEquals(EngineState.Running, resumed)
        assertEquals(EngineState.Running, controller.getEngineStatus(5))
    }
}
