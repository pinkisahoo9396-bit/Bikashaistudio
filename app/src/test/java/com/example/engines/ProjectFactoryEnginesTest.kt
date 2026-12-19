package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectFactoryEnginesTest {

    class TestCinemaEngine : ProjectFactory {

        private var state: EngineState = EngineState.IDLE

        override fun initializeEngine() {
            state = EngineState.INITIALIZING
            state = EngineState.IDLE
        }

        override fun executeTask(task: String): EngineState {
            if (task == "invalid_task") {
                val error = EngineState.ERROR("Task execution failed")
                state = error
                return error
            }
            state = EngineState.RUNNING
            state = EngineState.COMPLETED
            return state
        }

        override fun getStatus(): EngineState = state
    }

    @Test
    fun testReflectionContractMatchesMethodSignatures() {
        val clazz = ProjectFactory::class.java
        val initMethod = clazz.getMethod("initializeEngine")
        assertNotNull(initMethod)
        val executeMethod = clazz.getMethod("executeTask", String::class.java)
        assertNotNull(executeMethod)
        val statusMethod = clazz.getMethod("getStatus")
        assertNotNull(statusMethod)
    }

    @Test
    fun testInitialStateIsIdle() {
        val engine = TestCinemaEngine()
        assertEquals(EngineState.IDLE, engine.getStatus())
    }

    @Test
    fun testInitializeEngineTransitionsToIdle() {
        val engine = TestCinemaEngine()
        engine.initializeEngine()
        assertEquals(EngineState.IDLE, engine.getStatus())
    }

    @Test
    fun testExecuteTaskReturnsCompleted() {
        val engine = TestCinemaEngine()
        engine.initializeEngine()
        val completedState = engine.executeTask("generate_scene_storyboard")

        assertEquals(EngineState.COMPLETED, completedState)
        assertEquals(engine.getStatus(), completedState)
    }

    @Test
    fun testExecuteTaskErrorReturnsErrorMessage() {
        val engine = TestCinemaEngine()
        val errorState = engine.executeTask("invalid_task")

        assertTrue(errorState is EngineState.ERROR)
        val error = errorState as EngineState.ERROR
        assertEquals("Task execution failed", error.message)
    }

    @Test
    fun testAllFiveEngineStatesExist() {
        val idle: EngineState = EngineState.IDLE
        val initializing: EngineState = EngineState.INITIALIZING
        val running: EngineState = EngineState.RUNNING
        val completed: EngineState = EngineState.COMPLETED
        val error: EngineState = EngineState.ERROR("System error")

        assertNotNull(idle)
        assertNotNull(initializing)
        assertNotNull(running)
        assertNotNull(completed)
        assertNotNull(error)
        assertEquals("System error", (error as EngineState.ERROR).message)
        assertTrue(idle.isOperational)
        assertTrue(completed.isOperational)
        assertTrue(error.isTerminal)
    }

    @Test
    fun testFactoryCreatesAll20DistinctEngines() {
        assertEquals(20, ProjectFactory.TOTAL_CINEMA_ENGINES)
        val allEngines = ProjectFactory.createAllEngines()
        assertEquals(20, allEngines.size)

        for (number in 1..20) {
            val engine = allEngines[number]
            assertNotNull("Engine #$number should exist", engine)
            assertEquals(EngineState.IDLE, engine!!.getStatus())
            assertTrue(engine.isReady())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testFactoryRejectsInvalidEngineNumber() {
        ProjectFactory.createEngine(99)
    }
}
