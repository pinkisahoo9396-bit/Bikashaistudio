package com.example.engines

import java.util.Collections
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Multi-threaded concurrency stress test suite for [CinematicEngineRegistry] ([EngineRegistry]).
 *
 * Concurrently registers, resolves, reinstantiates, and drives lifecycle operations across
 * 100+ simulated cinematic engine instances to validate thread safety, snapshot stability,
 * and telemetry dependency consistency under heavy contention.
 */
class CinematicEngineRegistryConcurrencyStressTest {

    private lateinit var sharedTelemetry: EngineTelemetry
    private lateinit var registry: CinematicEngineRegistry

    private class SimulatedStressEngine(
        engineNumber: Int,
        engineName: String,
        category: String = "Stress Simulation"
    ) : BaseEngine(engineNumber, engineName, category) {

        override val domain: CinemaEngineDomain =
            if (engineNumber in 1..20) CinemaEngineDomain.forEngineNumber(engineNumber)
            else CinemaEngineDomain.SYSTEM_ORCHESTRATION

        val initCount = AtomicInteger(0)
        val taskCount = AtomicInteger(0)

        override fun onInitialize() {
            initCount.incrementAndGet()
        }

        override fun onExecuteTask(task: String): String {
            val count = taskCount.incrementAndGet()
            return "SimulatedEngine#$engineNumber completed '$task' (#$count)"
        }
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

    @After
    fun tearDown() {
        CinematicEngineRegistry.resetInstance()
    }

    @Test
    fun concurrentRegistrationAndResolution_120SimulatedEngines_maintainsExactRegistryIntegrity() {
        val simulatedCount = 120
        val baseId = 101
        val threadCount = 16
        val executor = Executors.newFixedThreadPool(threadCount)
        val startGate = CountDownLatch(1)
        val registeredInstances = Array<SimulatedStressEngine?>(simulatedCount) { null }

        try {
            val tasks = (0 until simulatedCount).map { offset ->
                val engineId = baseId + offset
                val engineName = "StressSimEngine_$engineId"
                val engine = SimulatedStressEngine(engineId, engineName)
                registeredInstances[offset] = engine

                Callable<Unit> {
                    startGate.await(10, TimeUnit.SECONDS)
                    registry.registerEngine(engineId, engine)

                    // Immediately resolve by number and by exact name under concurrent writes
                    val byNumber = registry.getEngine(engineId)
                    assertSame("Engine #$engineId must resolve by number", engine, byNumber)

                    val byName = registry.getEngineByName(engineName)
                    assertSame("Engine '$engineName' must resolve by name", engine, byName)

                    // Concurrent snapshot reads must never throw
                    assertTrue(registry.getAllEngines().size >= 20)
                    assertEquals(20, registry.getPipelineSequence().size)
                }
            }

            val futures: List<Future<Unit>> = tasks.map { executor.submit(it) }
            startGate.countDown()
            futures.forEach { it.get(30, TimeUnit.SECONDS) }

            assertEquals(20 + simulatedCount, registry.getEngineCount())
            assertEquals(20 + simulatedCount, registry.getAllEngines().size)
            assertEquals(20 + simulatedCount, registry.engineStatesFlow.value.size)

            for (offset in 0 until simulatedCount) {
                val engineId = baseId + offset
                val expected = registeredInstances[offset]!!
                assertSame(expected, registry.getEngine(engineId))
                assertSame(sharedTelemetry, expected.telemetryLogger)
                assertEquals(EngineState.IDLE, registry.getEngineState(engineId))
            }
        } finally {
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    @Test
    fun concurrentRegistrationAndLifecycleExecution_150SimulatedEngines_remainsThreadSafe() {
        val simulatedCount = 150
        val baseId = 201
        val threadCount = 16
        val executor = Executors.newFixedThreadPool(threadCount)
        val startGate = CountDownLatch(1)
        val stopReaders = AtomicBoolean(false)
        val createdEngines = Array<SimulatedStressEngine?>(simulatedCount) { null }

        try {
            // Background reader workers continuously inspecting registry snapshots during load
            val readerFutures = (0 until 4).map {
                executor.submit(Callable<Int> {
                    var snapshotsRead = 0
                    startGate.await(10, TimeUnit.SECONDS)
                    while (!stopReaders.get()) {
                        val states = registry.getAllEngineStates()
                        assertTrue(states.size >= 20)
                        assertNotNull(registry.getStatus())
                        assertTrue(registry.engineStatesFlow.value.size >= 20)
                        registry.getEnginesByState { it is EngineState.COMPLETED }
                        snapshotsRead += 1
                    }
                    snapshotsRead
                })
            }

            val workerFutures = (0 until simulatedCount).map { offset ->
                val engineId = baseId + offset
                val engine = SimulatedStressEngine(engineId, "LifecycleStressEngine_$engineId")
                createdEngines[offset] = engine

                executor.submit(Callable<Unit> {
                    startGate.await(10, TimeUnit.SECONDS)
                    registry.registerEngine(engineId, engine)

                    assertEquals(EngineState.IDLE, registry.initializeEngine(engineId))
                    assertEquals(
                        EngineState.COMPLETED,
                        registry.executeTaskOnEngine(engineId, "render_pass_$engineId")
                    )
                    assertEquals(EngineState.Paused, registry.pauseEngine(engineId))
                    assertEquals(EngineState.Running, registry.resumeEngine(engineId))
                    assertEquals(
                        EngineState.COMPLETED,
                        registry.executeTaskOnEngine(engineId, "finalize_pass_$engineId")
                    )
                })
            }

            startGate.countDown()
            workerFutures.forEach { it.get(30, TimeUnit.SECONDS) }
            stopReaders.set(true)
            val totalSnapshots = readerFutures.sumOf { it.get(15, TimeUnit.SECONDS) }
            assertTrue("Background readers should inspect snapshots under load", totalSnapshots > 0)

            assertEquals(20 + simulatedCount, registry.getEngineCount())
            for (offset in 0 until simulatedCount) {
                val engineId = baseId + offset
                val engine = createdEngines[offset]!!
                assertEquals(1, engine.initCount.get())
                assertEquals(2, engine.taskCount.get())
                assertEquals(EngineState.COMPLETED, registry.getEngineState(engineId))
                assertSame(sharedTelemetry, engine.telemetryLogger)
            }
        } finally {
            stopReaders.set(true)
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    @Test
    fun concurrentSlotOverwritesAndReinstantiation_underContention_preservesRegistryStability() {
        val dynamicCount = 100
        val baseId = 401
        val threadCount = 16
        val executor = Executors.newFixedThreadPool(threadCount)
        val startGate = CountDownLatch(1)

        try {
            val futures = mutableListOf<Future<Unit>>()

            // 100 concurrent dynamic engine registrations + overwrites
            for (offset in 0 until dynamicCount) {
                val engineId = baseId + offset
                futures.add(executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    val first = SimulatedStressEngine(engineId, "DynamicV1_$engineId")
                    val second = SimulatedStressEngine(engineId, "DynamicV2_$engineId")
                    registry.registerEngine(engineId, first)
                    registry.registerEngine(engineId, second)
                    assertNotNull(registry.getEngine(engineId))
                }))
            }

            // 60 concurrent reinstantiations and lookups hammering core slots 1..20
            for (iteration in 0 until 60) {
                val coreSlot = (iteration % 20) + 1
                val type = CinematicEngineType.fromNumber(coreSlot)!!
                futures.add(executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    val fresh = registry.reinstantiateEngine(coreSlot)
                    assertNotNull(fresh)
                    assertNotNull(registry.getEngine(type))
                    assertEquals(20, registry.getPipelineSequence().size)
                }))
            }

            startGate.countDown()
            futures.forEach { it.get(30, TimeUnit.SECONDS) }

            assertEquals(20 + dynamicCount, registry.getEngineCount())
            assertEquals(20, registry.getPipelineSequence().size)
            for (slot in 1..20) {
                val engine = registry.getEngine(slot)
                assertNotNull("Core slot #$slot must remain populated", engine)
                assertSame(sharedTelemetry, (engine as BaseEngine).telemetryLogger)
            }
            for (offset in 0 until dynamicCount) {
                val engineId = baseId + offset
                val resolved = registry.getEngine(engineId)
                assertNotNull("Dynamic slot #$engineId must remain populated", resolved)
                assertSame(sharedTelemetry, (resolved as BaseEngine).telemetryLogger)
            }
        } finally {
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    @Test
    fun concurrentSingletonGetInstance_across64Threads_returnsSingleSharedInstance() {
        val threadCount = 64
        val executor = Executors.newFixedThreadPool(16)
        val startGate = CountDownLatch(1)
        val observedInstances = Collections.synchronizedSet(mutableSetOf<EngineRegistry>())

        try {
            val futures = (0 until threadCount).map {
                executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    val instance = CinematicEngineRegistry.getInstance()
                    observedInstances.add(instance)
                    assertEquals(20, instance.getPipelineSequence().size)
                    instance
                })
            }

            startGate.countDown()
            val results = futures.map { it.get(20, TimeUnit.SECONDS) }

            assertEquals(1, observedInstances.size)
            val canonical = results.first()
            results.forEach { assertSame(canonical, it) }
        } finally {
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    @Test
    fun concurrentReadWriteStorm_128SimulatedEngines_keepsSortedSnapshotsConsistent() {
        val simulatedCount = 128
        val baseId = 501
        val executor = Executors.newFixedThreadPool(20)
        val startGate = CountDownLatch(1)
        val writersDone = AtomicBoolean(false)

        try {
            // 8 continuous reader threads verifying ordering and structural invariants
            val readerFutures = (0 until 8).map {
                executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    var iterations = 0
                    while (!writersDone.get() || iterations < 5) {
                        val allEngines = registry.getAllEngines()
                        assertTrue(allEngines.size >= 20)

                        val stateKeys = registry.getAllEngineStates().keys.toList()
                        assertEquals("State map keys must remain strictly sorted", stateKeys.sorted(), stateKeys)

                        val flowKeys = registry.engineStatesFlow.value.keys.toList()
                        assertEquals("StateFlow keys must remain strictly sorted", flowKeys.sorted(), flowKeys)

                        assertEquals(6, registry.getEnginesByPhase("Pre-Production").size)
                        assertTrue(registry.getEnginesByCategory("Audio").isNotEmpty())
                        assertEquals(20, registry.getPipelineSequence().size)
                        iterations += 1
                    }
                    iterations
                })
            }

            // 12 writer threads registering 128 engines in parallel
            val writerFutures = (0 until simulatedCount).map { offset ->
                val engineId = baseId + offset
                executor.submit(Callable<Unit> {
                    startGate.await(10, TimeUnit.SECONDS)
                    val engine = SimulatedStressEngine(engineId, "StormEngine_$engineId")
                    registry.registerEngine(engineId, engine)
                    registry.executeTaskOnEngine(engineId, "storm_op_$engineId")
                })
            }

            startGate.countDown()
            writerFutures.forEach { it.get(30, TimeUnit.SECONDS) }
            writersDone.set(true)
            val totalReads = readerFutures.sumOf { it.get(20, TimeUnit.SECONDS) }

            assertTrue(totalReads >= 40)
            assertEquals(20 + simulatedCount, registry.getEngineCount())
            assertEquals(20 + simulatedCount, registry.engineStatesFlow.value.size)
        } finally {
            writersDone.set(true)
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    @Test
    fun concurrentDynamicRegistration_100Engines_preservesCore20PipelineOrderAndGetters() {
        val simulatedCount = 100
        val baseId = 701
        val executor = Executors.newFixedThreadPool(16)
        val startGate = CountDownLatch(1)

        try {
            val futures = mutableListOf<Future<Unit>>()

            for (offset in 0 until simulatedCount) {
                val engineId = baseId + offset
                futures.add(executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    registry.registerEngine(
                        engineId,
                        SimulatedStressEngine(engineId, "AuxPluginEngine_$engineId")
                    )
                }))
            }

            // Concurrently validate all 20 core getters & pipeline sequence while 100 plugins register
            for (round in 0 until 20) {
                futures.add(executor.submit(Callable {
                    startGate.await(10, TimeUnit.SECONDS)
                    val sequence = registry.getPipelineSequence()
                    assertEquals(20, sequence.size)
                    for (index in 1..20) {
                        assertEquals(index, (sequence[index - 1] as BaseEngine).engineNumber)
                    }
                    assertNotNull(registry.getDirectorEngine())
                    assertNotNull(registry.getVideoEngine())
                    assertNotNull(registry.getRenderingEngine())
                    assertNotNull(registry.getSelfHealingEngine())
                }))
            }

            startGate.countDown()
            futures.forEach { it.get(30, TimeUnit.SECONDS) }

            assertEquals(20 + simulatedCount, registry.getEngineCount())
            assertEquals(20, registry.getPipelineSequence().size)
            for (offset in 0 until simulatedCount) {
                val engine = registry.getEngine(baseId + offset) as BaseEngine
                assertSame(sharedTelemetry, engine.telemetryLogger)
            }
        } finally {
            executor.shutdownNow()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }
}
