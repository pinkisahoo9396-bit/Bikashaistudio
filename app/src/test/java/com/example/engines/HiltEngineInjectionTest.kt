package com.example.engines

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class HiltEngineInjectionTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var injectedEngines: Map<Int, @JvmSuppressWildcards ProjectFactory>

    @Inject
    lateinit var registry: EngineRegistry

    @Inject
    lateinit var registryContract: CinematicRegistry

    @Inject
    lateinit var engineController: EngineController

    @Inject
    lateinit var telemetryLogger: EngineTelemetryLogger

    @Inject
    lateinit var alertingSystem: AlertingSystem

    @Inject
    lateinit var backendGateway: CinemaBackendGateway

    @Inject
    lateinit var unifiedCinemaEngines: Map<Int, @JvmSuppressWildcards CinemaEngine>

    @Inject
    lateinit var engineScalingManager: EngineScalingManager

    @Before
    fun setUp() {
        hiltRule.inject()
        telemetryLogger.clearTelemetry()
        alertingSystem.clearAlerts()
        registry.resetAllEngines()
    }

    @Test
    fun testHiltMultibindsAllTwentyCinematicEngines() {
        assertEquals(20, injectedEngines.size)
        for (engineNumber in 1..20) {
            val engine = injectedEngines[engineNumber]
            assertTrue("Engine #$engineNumber should be injected", engine is CinemaEngineContract)
            assertEquals(engineNumber, (engine as CinemaEngineContract).engineNumber)
        }

        // Verify domain-specific contract bindings provided by CinemaEnginesModule
        assertTrue(injectedEngines[1] is ScriptingEngineContract)
        assertTrue(injectedEngines[4] is CharacterWorldEngineContract)
        assertTrue(injectedEngines[7] is MotionAndVisualEngineContract)
        assertTrue(injectedEngines[10] is AudioEngineContract)
        assertTrue(injectedEngines[14] is RenderingEngineContract)
        assertTrue(injectedEngines[18] is RenderingEngineContract)
    }

    @Test
    fun testHiltInjectsSingletonRegistryAndControllerWithSharedTelemetry() {
        assertSame(registry, registryContract)
        assertSame(registry, engineController.registry)
        assertSame(telemetryLogger, registry.telemetryLogger)
        assertSame(telemetryLogger, engineController.telemetryLogger)
        assertSame(alertingSystem, engineController.alertingSystem)
        assertEquals(20, registry.getEngineCount())
        assertEquals(20, engineController.getAllEngines().size)

        for (engineNumber in 1..20) {
            assertSame(registry.getEngine(engineNumber), engineController.getEngine(engineNumber))
        }
    }

    @Test
    fun testHiltInjectedEngineRegistryManagesLifecycleOfAll20Engines() {
        registry.initializeAllEngines()
        assertEquals(20, registry.getAllEngineStates().size)
        assertTrue(registry.engineStatesFlow.value.values.all { it == EngineState.IDLE })

        // Per-engine lifecycle transitions: execute -> pause -> resume -> stop -> release
        assertEquals(EngineState.COMPLETED, registry.executeTaskOnEngine(1, "direct_opening_shot"))
        assertEquals(EngineState.COMPLETED, registry.getEngineState(1))

        assertEquals(EngineState.Paused, registry.pauseEngine(1))
        assertEquals(EngineState.Paused, registry.getEngineState(1))

        assertEquals(EngineState.Running, registry.resumeEngine(1))
        assertEquals(EngineState.Running, registry.getEngineState(1))

        assertEquals(EngineState.Stopped, registry.stopEngine(1))
        assertEquals(EngineState.Stopped, registry.getEngineState(1))

        assertEquals(EngineState.IDLE, registry.releaseEngine(1))
        assertEquals(EngineState.IDLE, registry.getEngineState(1))

        // Batch lifecycle management across all 20 engines
        registry.pauseAllEngines()
        assertTrue((1..20).all { registry.getEngineState(it) == EngineState.Paused })

        registry.resumeAllEngines()
        assertTrue((1..20).all { registry.getEngineState(it) == EngineState.Running })

        registry.stopAllEngines()
        assertTrue((1..20).all { registry.getEngineState(it) == EngineState.Stopped })

        registry.releaseAllEngines()
        assertTrue((1..20).all { registry.getEngineState(it) == EngineState.IDLE })
    }

    @Test
    fun testHiltInjectedEngineControllerExecutesFullPipelineWithTelemetry() {
        engineController.initializeEngine()
        val result = engineController.startPipeline("hilt_orchestrated_render")

        assertEquals(EngineState.COMPLETED, result)
        assertEquals(100, engineController.pipelineProgressPercent.value)
        assertEquals(20, engineController.getCompletedEngineCount())

        val summary = telemetryLogger.getTelemetrySummary()
        assertEquals(20, summary.totalTasksRecorded)
        assertEquals(20, summary.activeMonitoredEngines)
    }

    @Test
    fun testRefactoredProviderAdaptersExposeHonestBackendStatusWithoutFakeOutputs() {
        // All 18 domain engines provided by CinemaEnginesModule must implement CinemaEngineProviderInterface
        for (engineNumber in 1..18) {
            val engine = injectedEngines[engineNumber]
            assertTrue(
                "Engine #$engineNumber must implement CinemaEngineProviderInterface",
                engine is CinemaEngineProviderInterface
            )
        }

        // Unconfigured external cloud video engine (#9) and lip-sync engine (#11) must report API_NOT_CONFIGURED
        val videoEngine = injectedEngines[9] as CinemaEngineProviderInterface
        videoEngine.initializeEngine()
        videoEngine.executeTask("render_veo_clip")
        assertEquals(EngineProviderStatus.API_NOT_CONFIGURED, videoEngine.lastProviderStatus)
        assertTrue(videoEngine.lastExecutionOutcome is ProviderExecutionOutcome.Blocked)

        val lipSyncEngine = injectedEngines[11] as CinemaEngineProviderInterface
        lipSyncEngine.initializeEngine()
        lipSyncEngine.executeTask("sync_dialogue_visemes")
        assertEquals(EngineProviderStatus.API_NOT_CONFIGURED, lipSyncEngine.lastProviderStatus)
        assertTrue(lipSyncEngine.lastExecutionOutcome is ProviderExecutionOutcome.Blocked)
    }

    @Test
    fun testBackendGatewayStubFailsExplicitlyForUnconfiguredEnginesWithoutDelay() = runBlocking {
        assertTrue(backendGateway is ErrorHandlingBackendStub)

        val videoEngine = injectedEngines[9] as CinemaEngineProviderInterface
        val videoResult = videoEngine.dispatchToBackend("render_veo_clip")
        assertTrue("Unconfigured video engine must fail explicitly", videoResult.isFailure)
        val videoError = videoResult.exceptionOrNull()
        assertTrue(videoError is BackendNotConfiguredException)
        assertEquals(9, (videoError as BackendNotConfiguredException).engineNumber)
        assertEquals("API_NOT_CONFIGURED", videoError.statusCode)
        assertTrue(videoEngine.lastExecutionOutcome is ProviderExecutionOutcome.Blocked)

        val lipSyncEngine = injectedEngines[11] as CinemaEngineProviderInterface
        val lipSyncResult = lipSyncEngine.dispatchToBackend("sync_dialogue_visemes")
        assertTrue("Unconfigured lip-sync engine must fail explicitly", lipSyncResult.isFailure)
        val lipSyncError = lipSyncResult.exceptionOrNull()
        assertTrue(lipSyncError is BackendNotConfiguredException)
        assertEquals(11, (lipSyncError as BackendNotConfiguredException).engineNumber)
        assertEquals("API_NOT_CONFIGURED", lipSyncError.statusCode)

        val voiceEngine = injectedEngines[10] as CinemaEngineProviderInterface
        val voiceResult = voiceEngine.dispatchToBackend("synthesize_narration")
        assertTrue("Local TTS fallback engine should return a typed receipt", voiceResult.isSuccess)
        val receipt = voiceResult.getOrThrow()
        assertEquals(10, receipt.engineNumber)
        assertEquals(EngineProviderStatus.LOCAL_FALLBACK, receipt.status)
        assertTrue(voiceEngine.lastExecutionOutcome is ProviderExecutionOutcome.LocalOnly)
    }

    @Test
    fun testUnifiedCinemaEngineInterfaceReturnsApiNotConfiguredAndThrowsNotImplementedError() = runBlocking {
        assertEquals(18, unifiedCinemaEngines.size)
        for (engineNumber in 1..18) {
            assertTrue(
                "Engine #$engineNumber should be exposed via unified CinemaEngine interface",
                unifiedCinemaEngines.containsKey(engineNumber)
            )
        }

        val videoEngine = unifiedCinemaEngines.getValue(9)
        val videoBackendState = videoEngine.evaluateBackendState()
        assertTrue(videoBackendState is EngineState.ApiNotConfigured)
        assertEquals("API_NOT_CONFIGURED", videoBackendState.stateLabel)

        var videoThrewNotImplemented = false
        try {
            videoEngine.executeStrictBackendTask("render_veo_clip")
        } catch (_: NotImplementedError) {
            videoThrewNotImplemented = true
        }
        assertTrue("Unconfigured video engine strict stub must throw NotImplementedError", videoThrewNotImplemented)

        val lipSyncEngine = unifiedCinemaEngines.getValue(11)
        val lipSyncState = lipSyncEngine.evaluateBackendState()
        assertTrue(lipSyncState is EngineState.ApiNotConfigured)

        var lipSyncThrewNotImplemented = false
        try {
            lipSyncEngine.executeStrictBackendTask("sync_dialogue_visemes")
        } catch (_: NotImplementedError) {
            lipSyncThrewNotImplemented = true
        }
        assertTrue("Unconfigured lip-sync engine strict stub must throw NotImplementedError", lipSyncThrewNotImplemented)

        val voiceEngine = unifiedCinemaEngines.getValue(10)
        val voiceReceipt = voiceEngine.executeStrictBackendTask("synthesize_narration")
        assertEquals(EngineProviderStatus.LOCAL_FALLBACK, voiceReceipt.status)
    }

    @Test
    fun testHiltInjectsEngineScalingManagerAcrossAllTwentyEngines() {
        val snapshot = engineScalingManager.rebalance(explicitPriority = RenderQueuePriority.HIGH)
        assertEquals(20, snapshot.allocations.size)
        for (engineNumber in 1..20) {
            assertTrue(
                "Engine #$engineNumber should have a dynamic allocation",
                snapshot.allocations.containsKey(engineNumber)
            )
        }
        assertEquals(ScalingTier.BOOSTED, snapshot.allocations.getValue(18).scalingTier)
    }
}
