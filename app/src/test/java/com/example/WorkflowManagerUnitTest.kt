package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.models.MovieProject
import com.example.editor.AutomaticFilmAssemblyEngine
import com.example.editor.ContinuityAuditManager
import com.example.media.render.VideoExportService
import com.example.workflow.EngineHandOffBundle
import com.example.workflow.WorkflowManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying WorkflowManager sequential orchestration
 * and hand-off criteria across the 20 cinematic engines.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkflowManagerUnitTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var geminiService: CinemaGeminiAiService
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var continuityAuditManager: ContinuityAuditManager
    private lateinit var autoAssemblyEngine: AutomaticFilmAssemblyEngine
    private lateinit var videoExportService: VideoExportService
    private lateinit var workflowManager: WorkflowManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = CinemaAppDatabase.getDatabase(context)
        geminiService = CinemaGeminiAiService()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        continuityAuditManager = ContinuityAuditManager(database)
        autoAssemblyEngine = AutomaticFilmAssemblyEngine(context, database)
        videoExportService = VideoExportService(context, database)

        workflowManager = WorkflowManager(
            context = context,
            database = database,
            geminiService = geminiService,
            providerRegistry = providerRegistry,
            continuityAuditManager = continuityAuditManager,
            autoAssemblyEngine = autoAssemblyEngine,
            videoExportService = videoExportService
        )
    }

    @Test
    fun testStoryToScreenplayHandOffVerification() {
        val bundle = EngineHandOffBundle(
            projectId = "proj-mayaavi-01",
            movieTitle = "MAYAAVI",
            genre = "Sci-Fi",
            language = "Hindi",
            durationMinutes = 150,
            visualStyle = "IMAX",
            storyConcept = "Temporal anomaly detected in Himalayan chamber."
        )

        // Hand-off without Story should fail
        val checkWithoutStory = workflowManager.verifyHandOff(fromEngine = 2, toEngine = 3, bundle = bundle)
        assertFalse("Hand-off 02 -> 03 must fail when Story is missing", checkWithoutStory.isValid)

        // Populate story output
        bundle.story = StoryIntelligenceEntity(
            projectId = "proj-mayaavi-01",
            movieTitle = "MAYAAVI",
            genre = "Sci-Fi",
            language = "Hindi",
            durationMinutes = 150,
            storyConcept = bundle.storyConcept,
            targetAudience = "Global",
            visualStyle = "IMAX",
            logline = "A warrior must bend time before dimensional collapse.",
            synopsis = bundle.storyConcept,
            completeStory = bundle.storyConcept,
            beginning = "Act I",
            middle = "Act II",
            climax = "Act III",
            ending = "Act IV"
        )

        // Hand-off with Story should succeed
        val checkWithStory = workflowManager.verifyHandOff(fromEngine = 2, toEngine = 3, bundle = bundle)
        assertTrue("Hand-off 02 -> 03 must succeed when Story logline is present", checkWithStory.isValid)
    }

    @Test
    fun testScreenplayToDownstreamEnginesHandOff() {
        val bundle = EngineHandOffBundle(
            projectId = "proj-mayaavi-01",
            movieTitle = "MAYAAVI",
            genre = "Sci-Fi",
            language = "Hindi",
            durationMinutes = 150,
            visualStyle = "IMAX",
            storyConcept = "Testing downstream hand-offs"
        )

        // Downstream engines (Dialogue, Character DNA, Storyboard) must fail without Screenplay scenes
        assertFalse(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 4, bundle = bundle).isValid)
        assertFalse(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 5, bundle = bundle).isValid)
        assertFalse(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 9, bundle = bundle).isValid)

        // Populate Screenplay scene
        bundle.screenplayScenes = listOf(
            ScreenplaySceneEntity(
                projectId = "proj-mayaavi-01",
                sceneNumber = 1,
                id = "scene-1",
                sceneTitle = "ANCIENT CHAMBER BREACH",
                intExt = "INT.",
                location = "HIMALAYAN SENSOR CHAMBER",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"BIKASH KUMAR NAIK\"]",
                actionDescription = "Azure pulses surge from the floor.",
                dialoguesJson = "[]",
                emotionalDirection = "Tense",
                sceneTransition = "CUT TO:"
            )
        )

        // All downstream hand-offs must now pass
        assertTrue(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 4, bundle = bundle).isValid)
        assertTrue(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 5, bundle = bundle).isValid)
        assertTrue(workflowManager.verifyHandOff(fromEngine = 3, toEngine = 9, bundle = bundle).isValid)
    }

    @Test
    fun testComplete20EnginePipelineExecution() = runBlocking {
        val project = MovieProject(
            id = "proj-mayaavi-01",
            title = "MAYAAVI: THE ULTRA CINEMA",
            genre = "Science Fiction",
            language = "Hindi + Multi-Lang",
            durationMinutes = 154,
            visualStyle = "Hollywood Nolan IMAX 70mm",
            videoQuality = "4K UHD Master",
            status = "Active Production",
            scenesCount = 42,
            completionPercent = 90,
            lastEdited = "Just now",
            synopsis = "A legendary warrior emerges across dimensions to safeguard universal consciousness."
        )

        val progressStages = mutableListOf<Int>()
        val result = workflowManager.executeCompleteWorkflow(
            projectId = "proj-mayaavi-01",
            movieProject = project,
            onStageProgress = { stage, _, _ ->
                progressStages.add(stage)
            }
        )

        assertTrue("Workflow execution should succeed", result.isSuccess)
        val bundle = result.getOrNull()
        assertNotNull(bundle)

        // Verify key hand-off outputs
        assertNotNull("Story intelligence should be generated", bundle?.story)
        assertTrue("Screenplay scenes should be populated", bundle?.screenplayScenes?.isNotEmpty() == true)
        assertTrue("Character DNA should be populated", bundle?.characters?.isNotEmpty() == true)
        assertTrue("Storyboard shots should be populated", bundle?.storyboardShots?.isNotEmpty() == true)
        assertTrue("Keyframe images should be generated", bundle?.keyframeImageUris?.isNotEmpty() == true)
        assertTrue("Voice clips should be synthesized", bundle?.characterVoiceClips?.isNotEmpty() == true)
        assertNotNull("Continuity report should be generated", bundle?.continuityReport)
        assertNotNull("Master render file reference should be present", bundle?.renderedMasterVideoFile)

        // Verify all 20 stages reported progress
        val state = workflowManager.orchestrationState.value
        assertEquals(20, state.completedStages.size)
        assertTrue(state.isCompleted)
        assertEquals(100, state.progressPercent)
    }
}
