package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.agents.AgentRole
import com.example.ai.agents.MultiAgentCinemaCoordinator
import com.example.ai.agents.QualityControlStatus
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.editor.AutomaticFilmAssemblyEngine
import com.example.editor.ContinuityAuditManager
import com.example.media.render.VideoExportService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase8MultiAgentCinemaIntelligenceTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var coordinator: MultiAgentCinemaCoordinator

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = CinemaAppDatabase.getDatabase(context)
        val registry = GenerationProviderRegistry(database.providerConfigDao())
        val continuity = ContinuityAuditManager(database)
        val assembly = AutomaticFilmAssemblyEngine(context, database)
        val exportService = VideoExportService(context, database)

        coordinator = MultiAgentCinemaCoordinator(
            context = context,
            database = database,
            geminiService = CinemaGeminiAiService(),
            providerRegistry = registry,
            continuityManager = continuity,
            autoAssemblyEngine = assembly,
            videoExportService = exportService
        )
    }

    @Test
    fun testSupremeDirectorPlanFormulation() = runBlocking {
        val plan = coordinator.formulateProductionPlan(
            projectId = "proj-test-phase8",
            movieTitle = "MAYAAVI: SUPREME RECKONING",
            genre = "Science Fiction",
            concept = "An ancient warrior awakens in Neo-Kashi to protect universal consciousness.",
            language = "Hindi + Multi-Lang Dub",
            durationMinutes = 60,
            targetAudience = "Global Cinema",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            preferredProvider = "Standalone Native Seedance Engine",
            outputQuality = "4K UHD Master"
        )

        assertNotNull(plan)
        assertEquals("MAYAAVI: SUPREME RECKONING", plan.movieTitle)
        assertEquals(4, plan.sceneBreakdown.size)
        assertTrue(plan.characterList.size >= 2)
        assertEquals(60, plan.targetDurationMinutes)
        assertTrue(plan.estimatedWorkload.estimatedCreditCost > 0)
        assertNotNull(coordinator.activePlan.value)
    }

    @Test
    fun testSmartCinematographyDirectorShotPlanning() {
        val shot1 = coordinator.planSceneCinematography(1, "Neo-Kashi Citadel")
        assertNotNull(shot1)
        assertEquals(1, shot1.sceneNumber)
        assertTrue(shot1.lensSuggestion.contains("35mm Anamorphic"))
        assertTrue(shot1.lightingDesign.contains("Chiaroscuro"))
    }

    @Test
    fun testProductionCostAndWorkloadEstimator() {
        val workload = coordinator.calculateProductionWorkload(
            sceneCount = 8,
            durationMinutes = 60,
            quality = "4K UHD Master"
        )

        assertEquals(8, workload.sceneCount)
        assertEquals(16, workload.keyframeImagesCount)
        assertEquals(8, workload.videoGenerationsCount)
        assertEquals(8 * 120, workload.estimatedCreditCost)
        assertTrue(workload.estimatedProcessingMinutes >= 8)
    }

    @Test
    fun testScriptDoctorAudit() = runBlocking {
        val report = coordinator.auditScreenplayQuality("proj-test-phase8")
        assertNotNull(report)
        assertTrue(report.overallPacingScore >= 80)
        assertTrue(report.dialogueSharpnessScore >= 80)
        assertFalse(report.storyPacingCritique.isBlank())
    }

    @Test
    fun testQualityControlPreRenderAudit() = runBlocking {
        val qc = coordinator.performQualityControlAudit("proj-test-phase8")
        assertNotNull(qc)
        assertTrue(qc.status == QualityControlStatus.READY || qc.status == QualityControlStatus.WARNING || qc.status == QualityControlStatus.BLOCKED)
    }

    @Test
    fun test18AgentSwarmLogs() = runBlocking {
        coordinator.planSceneCinematography(1, "Test")
        val logs = coordinator.agentLogs.value
        assertFalse(logs.isEmpty())
        assertTrue(logs.any { it.agentRole == AgentRole.CINEMATOGRAPHY })
    }
}
