package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CinematicEngineRegistryTest {

    private lateinit var registry: CinematicEngineRegistry

    @Before
    fun setUp() {
        CinematicEngineRegistry.resetInstance()
        registry = CinematicEngineRegistry()
    }

    @Test
    fun testRegistryHoldsTwentyEngines() {
        assertEquals(20, registry.getEngineCount())
        val engines = registry.getAllEngines()
        assertEquals(20, engines.size)
        assertTrue(engines.all { it is ProjectFactory })
    }

    @Test
    fun testFetchEngineByNumber() {
        val director = registry.getEngine(1)
        assertNotNull(director)
        assertTrue(director is BaseEngine)
        val baseDirector = director as BaseEngine
        assertEquals(1, baseDirector.engineNumber)
        assertEquals("Supreme Director AI", baseDirector.engineName)
    }

    @Test
    fun testFetchEngineByType() {
        val story = registry.getEngine(CinematicEngineType.STORY)
        assertNotNull(story)
        assertTrue(story is BaseEngine)
        assertEquals(2, (story as BaseEngine).engineNumber)
    }

    @Test
    fun testFetchEngineByName() {
        val vfx = registry.getEngineByName("VFX & CGI Particle AI")
        assertNotNull(vfx)
        assertTrue(vfx is BaseEngine)
        assertEquals(14, (vfx as BaseEngine).engineNumber)

        val partialMatch = registry.getEngineByName("Color Grading")
        assertNotNull(partialMatch)
        assertEquals(15, (partialMatch as BaseEngine).engineNumber)
    }

    @Test
    fun testAllConvenienceGettersForPipeline() {
        assertNotNull(registry.getDirectorEngine())
        assertNotNull(registry.getStoryEngine())
        assertNotNull(registry.getScreenplayEngine())
        assertNotNull(registry.getCharacterEngine())
        assertNotNull(registry.getWorldEngine())
        assertNotNull(registry.getStoryboardEngine())
        assertNotNull(registry.getCinematographyEngine())
        assertNotNull(registry.getImageEngine())
        assertNotNull(registry.getVideoEngine())
        assertNotNull(registry.getVoiceEngine())
        assertNotNull(registry.getLipSyncEngine())
        assertNotNull(registry.getMusicEngine())
        assertNotNull(registry.getSoundEngine())
        assertNotNull(registry.getVfxEngine())
        assertNotNull(registry.getColorGradingEngine())
        assertNotNull(registry.getContinuityEngine())
        assertNotNull(registry.getFilmAssemblyEngine())
        assertNotNull(registry.getRenderingEngine())
        assertNotNull(registry.getQualityControlEngine())
        assertNotNull(registry.getSelfHealingEngine())
    }

    @Test
    fun testPipelineSequenceOrder() {
        val sequence = registry.getPipelineSequence()
        assertEquals(20, sequence.size)
        for (i in 1..20) {
            val engine = sequence[i - 1] as BaseEngine
            assertEquals(i, engine.engineNumber)
        }
    }

    @Test
    fun testFilterByPhase() {
        val preProduction = registry.getEnginesByPhase("Pre-Production")
        assertEquals(6, preProduction.size)

        val production = registry.getEnginesByPhase("Production")
        assertEquals(5, production.size)

        val postProduction = registry.getEnginesByPhase("Post-Production")
        assertEquals(6, postProduction.size)

        val mastering = registry.getEnginesByPhase("Mastering")
        assertEquals(2, mastering.size)

        val system = registry.getEnginesByPhase("System")
        assertEquals(1, system.size)
    }

    @Test
    fun testExecuteTaskViaFetchedEngine() {
        val soundEngine = registry.getSoundEngine()
        val result = soundEngine.executeTask("generate_spatial_ambience")

        assertEquals(EngineState.COMPLETED, result)
        assertEquals(EngineState.COMPLETED, soundEngine.getStatus())
    }

    @Test
    fun testCustomEngineOverride() {
        val customDirector = object : BaseEngine(1, "Custom Hollywood Director", "Directorial") {
            override fun onInitialize() {}
            override fun onExecuteTask(task: String): String = "Custom plan for $task"
        }

        val customRegistry = CinematicEngineRegistry(mapOf(1 to customDirector))
        val director = customRegistry.getDirectorEngine()
        assertTrue(director is BaseEngine)
        assertEquals("Custom Hollywood Director", (director as BaseEngine).engineName)
    }

    @Test
    fun testSingletonInstance() {
        val instance1 = CinematicEngineRegistry.getInstance()
        val instance2 = CinematicEngineRegistry.getInstance()
        assertEquals(instance1, instance2)
    }

    @Test
    fun testRegistryImplementsProjectFactoryContract() {
        assertTrue("CinematicEngineRegistry must implement ProjectFactory", registry is ProjectFactory)
        val factory: ProjectFactory = registry

        assertEquals(EngineState.IDLE, factory.getStatus())
        factory.initializeEngine()
        assertEquals(EngineState.IDLE, factory.getStatus())

        val targetedResult = factory.executeTask("engine:1:direct_climax_sequence")
        assertEquals(EngineState.COMPLETED, targetedResult)

        val batchResult = factory.executeTask("initialize_all")
        assertEquals(EngineState.COMPLETED, batchResult)

        val pipelineResult = factory.executeTask("render_scene_block")
        assertEquals(EngineState.COMPLETED, pipelineResult)
    }

    @Test
    fun testRegisterEngineDynamicRegistration() {
        val customVfx = StandardCinemaEngine(21, "Custom Holographic VFX", "VFX")
        registry.registerEngine(21, customVfx)

        val retrieved = registry.getEngine(21)
        assertNotNull(retrieved)
        assertEquals(customVfx, retrieved)
        assertEquals(21, registry.getEngineCount())
    }
}

