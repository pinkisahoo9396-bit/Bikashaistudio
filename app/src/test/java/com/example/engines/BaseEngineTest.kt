package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseEngineTest {

    private lateinit var engine: SampleCinemaEngine

    class SampleCinemaEngine(
        var failInit: Boolean = false,
        var failTask: Boolean = false
    ) : BaseEngine(
        engineNumber = 14,
        engineName = "VFX & CGI Particle AI",
        category = "Visual Effects"
    ) {
        var didInitialize: Boolean = false
        var executedTaskName: String? = null

        override fun onInitialize() {
            if (failInit) {
                throw IllegalStateException("GPU shader pipeline failure")
            }
            didInitialize = true
        }

        override fun onExecuteTask(task: String): String {
            if (failTask) {
                throw RuntimeException("Particle buffer overflow on task: $task")
            }
            executedTaskName = task
            return "Generated 10,000 anamorphic light particles for $task"
        }
    }

    @Before
    fun setUp() {
        engine = SampleCinemaEngine()
    }

    @Test
    fun testImplementsProjectFactory() {
        assertTrue(engine is ProjectFactory)
        assertEquals(14, engine.engineNumber)
        assertEquals("VFX & CGI Particle AI", engine.engineName)
        assertEquals("Visual Effects", engine.category)
    }

    @Test
    fun testInitialStateIsIdle() {
        assertEquals(EngineState.IDLE, engine.getStatus())
    }

    @Test
    fun testInitializeSuccess() {
        engine.initializeEngine()

        assertTrue(engine.didInitialize)
        assertEquals(EngineState.IDLE, engine.getStatus())
        val logs = engine.executionLogs
        assertTrue(logs.any { it.contains("initialization completed successfully") })
    }

    @Test
    fun testInitializeFailureTrapsError() {
        engine.failInit = true
        engine.initializeEngine()

        val status = engine.getStatus()
        assertTrue(status is EngineState.ERROR)
        val error = status as EngineState.ERROR
        assertEquals("GPU shader pipeline failure", error.message)

        val logs = engine.executionLogs
        assertTrue(logs.any { it.contains("GPU shader pipeline failure") })
    }

    @Test
    fun testExecuteTaskSuccessTransitionsToCompleted() {
        engine.initializeEngine()
        val result = engine.executeTask("render_anamorphic_flares")

        assertEquals(EngineState.COMPLETED, result)
        assertEquals(EngineState.COMPLETED, engine.getStatus())
        assertEquals("render_anamorphic_flares", engine.lastTaskExecuted)
        assertEquals("render_anamorphic_flares", engine.executedTaskName)
        assertTrue(engine.lastExecutionDurationMs >= 0)

        val logs = engine.executionLogs
        assertTrue(logs.any { it.contains("render_anamorphic_flares") && it.contains("completed in") })
    }

    @Test
    fun testExecuteTaskFailureTrapsError() {
        engine.initializeEngine()
        engine.failTask = true
        val result = engine.executeTask("render_explosions")

        assertTrue(result is EngineState.ERROR)
        val error = result as EngineState.ERROR
        assertEquals("Particle buffer overflow on task: render_explosions", error.message)
        assertEquals(engine.getStatus(), error)

        val logs = engine.executionLogs
        assertTrue(logs.any { it.contains("Particle buffer overflow") })
    }

    @Test
    fun testResetClearsTaskState() {
        engine.initializeEngine()
        engine.executeTask("burn_in_subtitles")
        assertNotNull(engine.lastTaskExecuted)

        engine.reset()
        assertEquals(EngineState.IDLE, engine.getStatus())
        assertEquals(null, engine.lastTaskExecuted)
    }

    @Test
    fun testClearLogs() {
        engine.initializeEngine()
        assertTrue(engine.executionLogs.isNotEmpty())

        engine.clearLogs()
        assertTrue(engine.executionLogs.isEmpty())
    }
}
