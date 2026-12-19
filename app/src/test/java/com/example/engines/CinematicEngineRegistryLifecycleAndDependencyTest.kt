package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit test suite verifying [CinematicEngineRegistry] ([EngineRegistry]) component lifecycle
 * registration, reactive state tracking, and engine dependency consistency.
 */
class CinematicEngineRegistryLifecycleAndDependencyTest {

    private lateinit var sharedTelemetry: EngineTelemetry
    private lateinit var registry: CinematicEngineRegistry

    private class TrackingContractEngine(
        engineNumber: Int,
        engineName: String,
        category: String = "TestCategory",
        var failInit: Boolean = false,
        var failTask: Boolean = false,
        var useModernErrorState: Boolean = false
    ) : BaseEngine(engineNumber, engineName, category) {

        override val domain: CinemaEngineDomain =
            if (engineNumber in 1..20) CinemaEngineDomain.forEngineNumber(engineNumber)
            else CinemaEngineDomain.SYSTEM_ORCHESTRATION

        var initCallCount: Int = 0
        var taskCallCount: Int = 0
        var pauseCallCount: Int = 0
        var resumeCallCount: Int = 0
        var stopCallCount: Int = 0
        var releaseCallCount: Int = 0

        override fun onInitialize() {
            initCallCount += 1
            if (failInit) {
                throw IllegalStateException("Init failed for engine #$engineNumber")
            }
        }

        override fun onExecuteTask(task: String): String {
            taskCallCount += 1
            if (failTask) {
                throw IllegalStateException("Task failed for engine #$engineNumber on $task")
            }
            return "Engine #$engineNumber completed $task"
        }

        override fun executeTask(task: String): EngineState {
            if (failTask && useModernErrorState) {
                taskCallCount += 1
                val err = EngineState.Error("Modern error in engine #$engineNumber")
                currentState = err
                return err
            }
            return super.executeTask(task)
        }

        override fun pauseEngine(): EngineState {
            pauseCallCount += 1
            return super.pauseEngine()
        }

        override fun resumeEngine(): EngineState {
            resumeCallCount += 1
            return super.resumeEngine()
        }

        override fun stopEngine(): EngineState {
            stopCallCount += 1
            return super.stopEngine()
        }

        override fun releaseEngine() {
            releaseCallCount += 1
            super.releaseEngine()
        }
    }

    private class MinimalProjectFactoryEngine(
        private var state: EngineState = EngineState.IDLE
    ) : ProjectFactory {
        var initCalls: Int = 0
        var executedTasks = mutableListOf<String>()

        override fun initializeEngine() {
            initCalls += 1
            state = EngineState.IDLE
        }

        override fun executeTask(task: String): EngineState {
            executedTasks.add(task)
            state = EngineState.COMPLETED
            return state
        }

        override fun getStatus(): EngineState = state
    }

    @Before
    fun setUp() {
        CinematicEngineRegistry.resetInstance()
        sharedTelemetry = EngineTelemetry()
        registry = CinematicEngineRegistry(
            injectedEngines = emptyMap(),
            telemetryLogger = sharedTelemetry
        )
    }

    // ── Component Registration & Telemetry Dependency Consistency ──

    @Test
    fun constructorInjection_attachesSharedTelemetryAndPreservesExistingCustomLogger() {
        val customLogger = EngineTelemetry()
        val engineWithoutLogger = TrackingContractEngine(1, "Injected Director")
        val engineWithCustomLogger = TrackingContractEngine(2, "Injected Story").apply {
            telemetryLogger = customLogger
        }
        val extraSlotEngine = TrackingContractEngine(21, "Custom Render Plugin")

        val customRegistry = CinematicEngineRegistry(
            injectedEngines = mapOf(
                1 to engineWithoutLogger,
                2 to engineWithCustomLogger,
                21 to extraSlotEngine
            ),
            telemetryLogger = sharedTelemetry
        )

        assertEquals(21, customRegistry.getEngineCount())
        assertSame(sharedTelemetry, engineWithoutLogger.telemetryLogger)
        assertSame(customLogger, engineWithCustomLogger.telemetryLogger)
        assertSame(sharedTelemetry, extraSlotEngine.telemetryLogger)

        // All default-created slots (3..20) must also share the registry's telemetry logger
        for (slot in 3..20) {
            val engine = customRegistry.getEngine(slot) as BaseEngine
            assertSame(
                "Slot #$slot must receive registry telemetryLogger",
                sharedTelemetry,
                engine.telemetryLogger
            )
        }
    }

    @Test
    fun registerEngine_attachesTelemetryReplacesSlotAndUpdatesStateFlow() {
        val replacement = TrackingContractEngine(7, "Custom Optics Engine")
        assertNull(replacement.telemetryLogger)

        registry.registerEngine(7, replacement)

        assertSame(replacement, registry.getEngine(7))
        assertSame(sharedTelemetry, replacement.telemetryLogger)
        assertEquals(EngineState.IDLE, registry.engineStatesFlow.value[7])
    }

    @Test
    fun reinstantiateEngine_stopsAndReleasesPreviousEngineAndAttachesTelemetry() {
        val original = TrackingContractEngine(5, "Custom World Engine")
        registry.registerEngine(5, original)
        registry.executeTaskOnEngine(5, "build_scene_graph")
        assertEquals(EngineState.COMPLETED, original.getStatus())

        val fresh = registry.reinstantiateEngine(5)

        assertNotSame(original, fresh)
        assertEquals(1, original.stopCallCount)
        assertEquals(1, original.releaseCallCount)
        assertSame(fresh, registry.getEngine(5))
        assertTrue(fresh is BaseEngine)
        assertSame(sharedTelemetry, (fresh as BaseEngine).telemetryLogger)
        assertEquals(EngineState.IDLE, registry.getEngineState(5))
        assertEquals(EngineState.IDLE, registry.engineStatesFlow.value[5])
    }

    @Test(expected = IllegalArgumentException::class)
    fun reinstantiateEngine_throwsForInvalidEngineNumber() {
        registry.reinstantiateEngine(99)
    }

    @Test
    fun instantiateEngine_createsIndependentInstanceWithSharedTelemetry() {
        val first = registry.instantiateEngine(CinematicEngineType.DIRECTOR)
        val second = registry.instantiateEngine(CinematicEngineType.DIRECTOR)

        assertNotSame(first, second)
        assertSame(sharedTelemetry, (first as BaseEngine).telemetryLogger)
        assertSame(sharedTelemetry, (second as BaseEngine).telemetryLogger)
    }

    // ── Per-Engine Lifecycle Orchestration & StateFlow Synchronization ──

    @Test
    fun perEngineLifecycle_transitionsSynchronizeEngineStatesFlow() {
        val engine = TrackingContractEngine(3, "Lifecycle Screenplay Engine")
        registry.registerEngine(3, engine)

        assertEquals(EngineState.IDLE, registry.initializeEngine(3))
        assertEquals(1, engine.initCallCount)

        assertEquals(EngineState.COMPLETED, registry.executeTaskOnEngine(3, "write_act_one"))
        assertEquals(EngineState.COMPLETED, registry.engineStatesFlow.value[3])

        assertEquals(EngineState.Paused, registry.pauseEngine(3))
        assertEquals(EngineState.Paused, registry.engineStatesFlow.value[3])

        assertEquals(EngineState.Running, registry.resumeEngine(3))
        assertEquals(EngineState.Running, registry.engineStatesFlow.value[3])

        assertEquals(EngineState.Stopped, registry.stopEngine(3))
        assertEquals(EngineState.Stopped, registry.engineStatesFlow.value[3])

        assertEquals(EngineState.IDLE, registry.releaseEngine(3))
        assertEquals(1, engine.releaseCallCount)

        registry.executeTaskOnEngine(3, "write_act_two")
        assertEquals(EngineState.IDLE, registry.resetEngine(3))
        assertEquals(EngineState.IDLE, registry.engineStatesFlow.value[3])
    }

    @Test
    fun executeTaskOnEngine_autoReinitializesStoppedEngineBeforeExecution() {
        val engine = TrackingContractEngine(9, "Auto-Reinit Video Engine")
        registry.registerEngine(9, engine)
        registry.stopEngine(9)
        assertEquals(EngineState.Stopped, engine.getStatus())

        val result = registry.executeTaskOnEngine(9, "synthesize_tracking_shot")

        assertEquals(1, engine.initCallCount)
        assertEquals(1, engine.taskCallCount)
        assertEquals(EngineState.COMPLETED, result)
        assertEquals(EngineState.COMPLETED, registry.engineStatesFlow.value[9])
    }

    @Test
    fun perEngineLifecycle_supportsMinimalProjectFactoryEnginesWithoutContractInterface() {
        val minimal = MinimalProjectFactoryEngine()
        registry.registerEngine(22, minimal)

        assertEquals(EngineState.IDLE, registry.initializeEngine(22))
        assertEquals(1, minimal.initCalls)
        assertEquals(EngineState.COMPLETED, registry.executeTaskOnEngine(22, "custom_pass"))
        assertEquals(EngineState.Paused, registry.pauseEngine(22))
        assertEquals(EngineState.Running, registry.resumeEngine(22))
        assertEquals(EngineState.Stopped, registry.stopEngine(22))
        assertEquals(EngineState.COMPLETED, registry.releaseEngine(22))
        assertEquals(EngineState.COMPLETED, registry.resetEngine(22))
    }

    @Test
    fun missingEngineNumber_returnsHonestErrorAcrossAllLifecycleApis() {
        val missing = 999
        val results = listOf(
            registry.initializeEngine(missing),
            registry.executeTaskOnEngine(missing, "noop"),
            registry.pauseEngine(missing),
            registry.resumeEngine(missing),
            registry.stopEngine(missing),
            registry.releaseEngine(missing),
            registry.resetEngine(missing),
            registry.getEngineState(missing)
        )

        results.forEach { state ->
            assertTrue("Expected EngineState.ERROR for missing engine", state is EngineState.ERROR)
            assertTrue((state as EngineState.ERROR).message.contains("#999"))
        }
    }

    // ── Batch, Phase & Aggregate Registry Status Consistency ──

    @Test
    fun phaseLifecycle_initializesAndStopsOnlyEnginesInTargetPhase() {
        val initStates = registry.initializePhase("Pre-Production")
        assertEquals(setOf(1, 2, 3, 4, 5, 6), initStates.keys)
        assertTrue(initStates.values.all { it == EngineState.IDLE })

        val stoppedStates = registry.stopPhase("Mastering")
        assertEquals(setOf(18, 19), stoppedStates.keys)
        assertTrue(stoppedStates.values.all { it == EngineState.Stopped })

        // Non-Mastering engines remain untouched
        assertEquals(EngineState.IDLE, registry.getEngineState(1))
        assertEquals(EngineState.IDLE, registry.getEngineState(20))

        val stoppedEngines = registry.getEnginesByState { it is EngineState.Stopped }
        assertEquals(2, stoppedEngines.size)
    }

    @Test
    fun batchLifecycleCommands_pauseResumeStopReleaseAndResetConsistently() {
        // Pause all -> aggregate status reflects Paused
        assertEquals(EngineState.Paused, registry.executeTask("pause_all"))
        assertEquals(EngineState.Paused, registry.getStatus())

        // Stop engine #10 before resume_all so resumeAllEngines only resumes Paused engines
        registry.stopEngine(10)
        assertEquals(EngineState.Running, registry.executeTask("resume_all"))
        assertEquals(EngineState.Stopped, registry.getEngineState(10))
        assertEquals(EngineState.Running, registry.getEngineState(1))
        assertEquals(EngineState.RUNNING, registry.getStatus())

        // Stop all -> aggregate status reflects Stopped
        assertEquals(EngineState.Stopped, registry.executeTask("stop_all"))
        assertEquals(EngineState.Stopped, registry.getStatus())

        // Release all and reset_all return every engine to IDLE
        registry.releaseAllEngines()
        assertEquals(EngineState.IDLE, registry.getStatus())
        assertTrue(registry.getAllEngineStates().values.all { it == EngineState.IDLE })

        assertEquals(EngineState.IDLE, registry.executeTask("reset_all"))
        assertEquals(EngineState.IDLE, registry.getStatus())
    }

    @Test
    fun aggregateStatus_prioritizesErrorOverRunningOverInitializingOverStoppedAndPaused() {
        val engine1 = TrackingContractEngine(1, "Director")
        val engine2 = TrackingContractEngine(2, "Story", failInit = true)
        registry.registerEngine(1, engine1)
        registry.registerEngine(2, engine2)

        registry.initializeEngine()
        val status = registry.getStatus()
        assertTrue("Error state must take highest precedence", status is EngineState.ERROR)
        assertTrue((status as EngineState.ERROR).message.contains("Init failed for engine #2"))
    }

    // ── Dependency Consistency, Routing & Pipeline Short-Circuit ──

    @Test
    fun pipelineExecution_shortCircuitsImmediatelyOnUpstreamEngineFailure() {
        val upstream = TrackingContractEngine(1, "Upstream Director")
        val failing = TrackingContractEngine(2, "Failing Story", failTask = true, useModernErrorState = true)
        val downstream = TrackingContractEngine(3, "Downstream Screenplay")

        registry.registerEngine(1, upstream)
        registry.registerEngine(2, failing)
        registry.registerEngine(3, downstream)

        val result = registry.executeTask("produce_opening_reel")

        assertTrue(result is EngineState.ERROR)
        assertEquals("Modern error in engine #2", (result as EngineState.ERROR).message)
        assertEquals(1, upstream.taskCallCount)
        assertEquals(1, failing.taskCallCount)
        assertEquals(
            "Downstream engine must not run after upstream pipeline failure",
            0,
            downstream.taskCallCount
        )
    }

    @Test
    fun targetedTaskRouting_resolvesByEngineNameAndFailsExplicitlyWhenUnknown() {
        val routedByName = registry.executeTask("engine:Story Intelligence AI:outline_three_acts")
        assertEquals(EngineState.COMPLETED, routedByName)

        val missingTarget = registry.executeTask("engine:NonExistentEngine:run")
        assertTrue(missingTarget is EngineState.ERROR)
        assertTrue((missingTarget as EngineState.ERROR).message.contains("NonExistentEngine"))
    }

    @Test
    fun engineMetadataAndDomainDependencies_areConsistentAcrossAll20Types() {
        val allTypes = CinematicEngineType.values()
        assertEquals(20, allTypes.size)

        allTypes.forEach { type ->
            assertEquals(type, CinematicEngineType.fromNumber(type.engineNumber))
            assertEquals(type, CinematicEngineType.fromTitle(type.title))

            val engine = registry.getEngine(type)
            assertTrue(engine is BaseEngine)
            assertTrue(engine is CinemaEngineContract)

            val base = engine as BaseEngine
            val contract = engine as CinemaEngineContract
            assertEquals(type.engineNumber, base.engineNumber)
            assertEquals(type.title, base.engineName)
            assertEquals(type.category, base.category)
            assertEquals(CinemaEngineDomain.forEngineNumber(type.engineNumber), contract.domain)
        }

        assertNull(CinematicEngineType.fromNumber(0))
        assertNull(CinematicEngineType.fromNumber(21))
        assertNull(CinematicEngineType.fromTitle("Does Not Exist"))

        val audioCategory = registry.getEnginesByCategory("Audio")
        assertTrue(audioCategory.isNotEmpty())
        assertTrue(audioCategory.all { (it as BaseEngine).category.contains("Audio", ignoreCase = true) })
    }

    @Test
    fun standardCinemaEngine_autoInitializesOnFirstTaskAndValidatesConfiguration() {
        val valid = StandardCinemaEngine(12, "Music & Score AI", "Orchestral Composition")
        assertEquals(0L, valid.initializedAtEpochMs)
        assertEquals(0, valid.tasksProcessedCount)

        val result = valid.executeTask("  compose_main_theme  ")
        assertEquals(EngineState.COMPLETED, result)
        assertNotEquals(0L, valid.initializedAtEpochMs)
        assertEquals(1, valid.tasksProcessedCount)

        val invalidNumber = StandardCinemaEngine(0, "Bad Number", "System")
        invalidNumber.initializeEngine()
        assertTrue(invalidNumber.getStatus() is EngineState.ERROR)

        val blankName = StandardCinemaEngine(1, "   ", "System")
        blankName.initializeEngine()
        assertTrue(blankName.getStatus() is EngineState.ERROR)
    }
}
