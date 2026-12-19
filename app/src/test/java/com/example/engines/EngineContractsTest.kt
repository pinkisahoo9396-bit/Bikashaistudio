package com.example.engines

import org.junit.Assert.*
import org.junit.Test

class EngineContractsTest {

    private class SampleScriptingEngine :
        BaseEngine(2, "Story Intelligence AI", "Narrative"),
        ScriptingEngineContract {
        override fun onInitialize() {}
        override fun onExecuteTask(task: String): String = "Scripted: $task"
    }

    private class SampleMotionEngine :
        BaseEngine(9, "Video Generation AI", "Motion"),
        MotionAndVisualEngineContract {
        override fun onInitialize() {}
        override fun onExecuteTask(task: String): String = "Rendered motion: $task"
    }

    private class SampleRenderingEngine :
        BaseEngine(18, "Cinema Rendering AI", "Mastering"),
        RenderingEngineContract {
        override fun onInitialize() {}
        override fun onExecuteTask(task: String): String = "Master encoded: $task"
    }

    @Test
    fun testAll20EnginesMapToValidDomains() {
        val registry = CinematicEngineRegistry()
        assertEquals(20, registry.getEngineCount())

        registry.getAllEngines().forEach { engine ->
            assertTrue("Engine must implement CinemaEngineContract", engine is CinemaEngineContract)
            val contract = engine as CinemaEngineContract
            assertEquals(CinemaEngineDomain.forEngineNumber(contract.engineNumber), contract.domain)
        }
    }

    @Test
    fun testDomainSpecificContractsAndLifecycle() {
        val scriptEngine = SampleScriptingEngine()
        assertEquals(CinemaEngineDomain.SCRIPTING, scriptEngine.domain)
        scriptEngine.initializeEngine()
        val scriptTask = scriptEngine.formatNarrativeTask(1, "Opening Mumbai skyline")
        assertEquals(EngineState.COMPLETED, scriptEngine.executeTask(scriptTask))
        scriptEngine.releaseEngine()
        assertEquals(EngineState.IDLE, scriptEngine.getStatus())

        val motionEngine = SampleMotionEngine()
        assertEquals(CinemaEngineDomain.VISUAL_AND_MOTION, motionEngine.domain)
        val motionTask = motionEngine.buildMotionTask(24, "Tracking camera dolly shot")
        assertEquals(EngineState.COMPLETED, motionEngine.executeTask(motionTask))

        val renderEngine = SampleRenderingEngine()
        assertEquals(CinemaEngineDomain.RENDERING_AND_POST, renderEngine.domain)
        val renderTask = renderEngine.buildRenderPassTask("4K", "Hollywood IMAX")
        assertEquals(EngineState.COMPLETED, renderEngine.executeTask(renderTask))
    }

    @Test
    fun testBlankTaskRejectedByContractValidation() {
        val engine = SampleRenderingEngine()
        val state = engine.executeTask("   ")
        assertTrue(state is EngineState.ERROR)
        assertTrue((state as EngineState.ERROR).message.contains("Invalid empty task input"))
    }

    @Test
    fun testUniformLifecycleStatesInitializedRunningPausedErrorStopped() {
        val initialized: EngineState = EngineState.Initialized
        val running: EngineState = EngineState.Running
        val paused: EngineState = EngineState.Paused
        val error: EngineState = EngineState.Error("Shader compilation failed")
        val stopped: EngineState = EngineState.Stopped

        assertEquals("INITIALIZED", initialized.stateLabel)
        assertTrue(initialized.isOperational)
        assertEquals("RUNNING", running.stateLabel)
        assertEquals("PAUSED", paused.stateLabel)
        assertEquals("ERROR", error.stateLabel)
        assertEquals("Shader compilation failed", (error as EngineState.Error).message)
        assertTrue(error.isTerminal)
        assertEquals("STOPPED", stopped.stateLabel)
        assertTrue(stopped.isTerminal)

        val engine = SampleMotionEngine()
        assertEquals(EngineState.Paused, engine.pauseEngine())
        assertEquals(EngineState.Paused, engine.getStatus())
        assertEquals(EngineState.Running, engine.resumeEngine())
        assertEquals(EngineState.Running, engine.getStatus())
        assertEquals(EngineState.Stopped, engine.stopEngine())
        assertEquals(EngineState.Stopped, engine.getStatus())
    }
}
