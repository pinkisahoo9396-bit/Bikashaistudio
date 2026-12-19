package com.example.engines

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Unit tests verifying that [CinematicTestDataFactory] consistently produces randomized yet
 * structurally valid mock [CinemaEngine] configurations, instances, registries, and thresholds.
 */
class CinematicTestDataFactoryTest {

    @Test
    fun seededFactories_produceDeterministicConfigurationsWhileDifferentSeedsVary() {
        val factoryA = CinematicTestDataFactory.withSeed(2026L)
        val factoryB = CinematicTestDataFactory.withSeed(2026L)
        val factoryC = CinematicTestDataFactory.withSeed(9999L)

        val configA = factoryA.createEngineConfig()
        val configB = factoryB.createEngineConfig()
        val configC = factoryC.createEngineConfig()

        assertEquals(configA, configB)
        assertNotEquals(configA.binding.providerId, configC.binding.providerId)
    }

    @Test
    fun createFull20EngineMap_coversAllTwentyStandardTypesWithValidBindingsAndDomains() {
        val factory = CinematicTestDataFactory.withSeed(42L)
        val engines = factory.createFull20EngineMap()

        assertEquals(20, engines.size)
        CinematicEngineType.values().forEach { type ->
            val engine = engines[type.engineNumber]
            assertNotNull("Missing engine for slot #${type.engineNumber}", engine)
            engine!!

            assertEquals(type.engineNumber, engine.engineNumber)
            assertEquals(type.title, engine.engineName)
            assertEquals(type.category, engine.category)
            assertEquals(CinemaEngineDomain.forEngineNumber(type.engineNumber), engine.domain)
            assertTrue(engine.binding.providerId.isNotBlank())
            assertTrue(engine.binding.providerName.isNotBlank())
            assertTrue(engine.binding.modelOrBackend.isNotBlank())
        }
    }

    @Test
    fun mockCinematicEngine_honorsUnifiedCinemaEngineContractAcrossAllProviderStatuses() = runTest {
        val factory = CinematicTestDataFactory.withSeed(7L)

        val readyEngine = factory.createEngineForType(
            type = CinematicEngineType.SCREENPLAY,
            providerStatus = EngineProviderStatus.READY
        )
        assertEquals(EngineState.IDLE, readyEngine.evaluateBackendState())
        val readyReceipt = readyEngine.executeStrictBackendTask("draft_act_one")
        assertEquals(EngineProviderStatus.READY, readyReceipt.status)
        assertTrue(readyEngine.lastExecutionOutcome is ProviderExecutionOutcome.Dispatched)

        val localEngine = factory.createEngineForType(
            type = CinematicEngineType.VOICE_SYNTHESIS,
            providerStatus = EngineProviderStatus.LOCAL_FALLBACK
        )
        val localResult = localEngine.dispatchToBackend("synthesize_narration")
        assertTrue(localResult.isSuccess)
        assertEquals(EngineProviderStatus.LOCAL_FALLBACK, localResult.getOrThrow().status)
        assertTrue(localEngine.lastExecutionOutcome is ProviderExecutionOutcome.LocalOnly)

        val unconfiguredEngine = factory.createEngineForType(
            type = CinematicEngineType.VIDEO_DIFFUSION,
            providerStatus = EngineProviderStatus.API_NOT_CONFIGURED
        )
        assertTrue(unconfiguredEngine.evaluateBackendState() is EngineState.ApiNotConfigured)
        val blockedResult = unconfiguredEngine.dispatchToBackend("render_establishing_shot")
        assertTrue(blockedResult.isFailure)
        assertTrue(blockedResult.exceptionOrNull() is BackendNotConfiguredException)
        assertTrue(unconfiguredEngine.lastExecutionOutcome is ProviderExecutionOutcome.Blocked)

        try {
            unconfiguredEngine.executeStrictBackendTask("render_establishing_shot")
            fail("Expected NotImplementedError for unconfigured strict backend task")
        } catch (expected: NotImplementedError) {
            assertTrue(expected.message!!.contains(unconfiguredEngine.binding.providerId))
        }
    }

    @Test
    fun mockCinematicEngine_faultFlagsTrapInitializationAndExecutionErrors() {
        val factory = CinematicTestDataFactory.withSeed(11L)

        val initFailing = factory.createEngineForType(
            type = CinematicEngineType.DIRECTOR,
            providerStatus = EngineProviderStatus.READY,
            failOnInitialize = true
        )
        initFailing.initializeEngine()
        assertEquals(1, initFailing.initInvocationCount)
        assertTrue(initFailing.getStatus() is EngineState.ERROR)

        val taskFailing = factory.createEngineForType(
            type = CinematicEngineType.COLOR_GRADING,
            providerStatus = EngineProviderStatus.READY,
            failOnExecuteTask = true
        )
        val result = taskFailing.executeTask("apply_35mm_lut")
        assertEquals(1, taskFailing.taskInvocationCount)
        assertTrue(result is EngineState.ERROR)
        assertEquals(listOf("apply_35mm_lut"), taskFailing.executedTasks)
    }

    @Test
    fun createPopulatedRegistry_wiresAll20RandomizedEnginesWithSharedTelemetry() {
        val telemetry = EngineTelemetry()
        val factory = CinematicTestDataFactory.withSeed(108L)
        val registry = factory.createPopulatedRegistry(
            providerStatus = EngineProviderStatus.READY,
            telemetryLogger = telemetry
        )

        assertEquals(20, registry.getEngineCount())
        for (slot in 1..20) {
            val engine = registry.getEngine(slot) as MockCinematicEngine
            assertSame(telemetry, engine.telemetryLogger)
            val payload = factory.createRandomTaskPayload(engine.domain)
            assertTrue(payload.isNotBlank())
            assertEquals(EngineState.COMPLETED, registry.executeTaskOnEngine(slot, payload))
        }
    }

    @Test
    fun createCustomEngineBatch_andAlertThresholds_alwaysSatisfyInvariants() {
        val factory = CinematicTestDataFactory.withSeed(512L)
        val batch = factory.createCustomEngineBatch(count = 120, startEngineNumber = 101)

        assertEquals(120, batch.size)
        assertEquals((101..220).toList(), batch.map { it.engineNumber })
        assertTrue(batch.all { it.engineName.isNotBlank() && it.binding.providerId.isNotBlank() })

        repeat(50) {
            val thresholds = factory.createAlertThresholds()
            assertTrue(thresholds.memoryThresholdMb > 0.0)
            assertTrue(thresholds.criticalMemoryThresholdMb > thresholds.memoryThresholdMb)
            assertTrue(thresholds.latencyThresholdMs > 0L)
            assertTrue(thresholds.criticalLatencyThresholdMs > thresholds.latencyThresholdMs)
        }
    }

    @Test
    fun typeSafeTestProfilesAndPresets_enforceExpectedCapabilitiesAndStates() {
        val factory = CinematicTestDataFactory.withSeed(777L)

        val ready = factory.createReadyConfig(CinematicEngineType.CINEMATOGRAPHY)
        assertEquals(EngineProviderStatus.READY, ready.providerStatus)
        assertTrue(ready.binding.requiresCloudAccess)
        assertEquals(false, ready.binding.requiresExternalProxy)

        val local = factory.createLocalFallbackConfig(CinematicEngineType.VOICE_SYNTHESIS)
        assertEquals(EngineProviderStatus.LOCAL_FALLBACK, local.providerStatus)
        assertEquals(false, local.binding.requiresCloudAccess)
        assertEquals(false, local.binding.requiresExternalProxy)

        val unconfigured = factory.createUnconfiguredConfig(CinematicEngineType.VIDEO_DIFFUSION)
        assertEquals(EngineProviderStatus.API_NOT_CONFIGURED, unconfigured.providerStatus)
        assertTrue(unconfigured.binding.requiresCloudAccess)
        assertTrue(unconfigured.binding.requiresExternalProxy)

        val failingInit = factory.createFailingInitConfig(CinematicEngineType.DIRECTOR, "Missing GPU")
        assertTrue(failingInit.failOnInitialize)
        assertEquals("Missing GPU", failingInit.failureMessage)

        val failingExec = factory.createFailingExecutionConfig(CinematicEngineType.VFX_PARTICLE, "OOM")
        assertTrue(failingExec.failOnExecuteTask)
        assertEquals("OOM", failingExec.failureMessage)

        val pausedEngine = factory.createEngineForProfile(
            CinematicEngineType.FILM_ASSEMBLY,
            CinematicEngineTestProfile.PrePaused()
        )
        assertEquals(EngineState.Paused, pausedEngine.getStatus())

        val stoppedEngine = factory.createEngineForProfile(
            CinematicEngineType.CINEMA_RENDERING,
            CinematicEngineTestProfile.PreStopped()
        )
        assertEquals(EngineState.Stopped, stoppedEngine.getStatus())
    }

    @Test
    fun profileMatrixAndMixed20EngineMap_coverFullScenarioVarietyConsistently() {
        val factory = CinematicTestDataFactory.withSeed(888L)

        val matrix = factory.createProfileMatrixForType(CinematicEngineType.STORY)
        assertEquals(8, matrix.size)
        assertTrue(matrix.values.all { it.engineNumber == CinematicEngineType.STORY.engineNumber })
        assertTrue(matrix.values.all { it.domain == CinemaEngineDomain.SCRIPTING })

        val mixedFleet = factory.createMixedStatus20EngineConfigMap()
        assertEquals(20, mixedFleet.size)
        val observedStatuses = mixedFleet.values.map { it.providerStatus }.toSet()
        assertEquals(
            setOf(
                EngineProviderStatus.READY,
                EngineProviderStatus.LOCAL_FALLBACK,
                EngineProviderStatus.API_NOT_CONFIGURED
            ),
            observedStatuses
        )
    }

    @Test
    fun companionObjectPresets_provideConsistentTypeSafeConfigsAcrossSuites() {
        val ready1 = CinematicTestDataFactory.readyConfig(CinematicEngineType.DIRECTOR, seed = 55L)
        val ready2 = CinematicTestDataFactory.readyConfig(CinematicEngineType.DIRECTOR, seed = 55L)
        assertEquals(ready1, ready2)
        assertEquals(EngineProviderStatus.READY, ready1.providerStatus)

        val local = CinematicTestDataFactory.localFallbackConfig(CinematicEngineType.SOUND_EFFECTS, seed = 55L)
        assertEquals(EngineProviderStatus.LOCAL_FALLBACK, local.providerStatus)

        val unconfigured = CinematicTestDataFactory.unconfiguredConfig(CinematicEngineType.LIP_SYNC, seed = 55L)
        assertEquals(EngineProviderStatus.API_NOT_CONFIGURED, unconfigured.providerStatus)

        val engine = CinematicTestDataFactory.engineForProfile(
            type = CinematicEngineType.STORYBOARD,
            profile = CinematicEngineTestProfile.ExternalProxyReady,
            seed = 55L
        )
        assertEquals(CinematicEngineType.STORYBOARD.engineNumber, engine.engineNumber)
        assertTrue(engine.binding.requiresExternalProxy)
        assertEquals(8, CinematicTestDataFactory.profileMatrixForType(CinematicEngineType.DIRECTOR, seed = 55L).size)
        assertEquals(20, CinematicTestDataFactory.mixedStatus20EngineConfigMap(seed = 55L).size)
    }
}
