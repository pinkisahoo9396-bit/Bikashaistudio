package com.example.orchestrator25

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.data.local.CinemaAppDatabase
import androidx.compose.material3.MaterialTheme
import com.example.ui.screens.Phase25MovieOrchestratorScreen
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Robolectric Jetpack Compose UI Test Suite for Phase 25 One-Click Full Movie Production Orchestrator.
 * Verifies BOTH Phone (< 840dp ScrollableTabRow) and Tablet (>= 840dp NavigationRail) layouts,
 * Create New Movie + START MOVIE PRODUCTION, 20-step workflow, editable AI Director, Scene Manager,
 * Cost Approval dialog, and truthful Production Report.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase25MovieOrchestratorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var orchestrator: Phase25MovieOrchestrator
    private lateinit var vmStore: ViewModelStore
    private lateinit var viewModel: Phase25OrchestratorViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val fakeGateway = FakePhase22GeminiGateway()
        val videoGateway = HttpsSecureVideoBackendGateway(context, SecureBackendConfiguration())
        val audioGateway = HttpsSecureAudioBackendGateway(context, SecureBackendConfiguration())
        val router = Phase25ProviderRouter(
            context = context,
            geminiGateway = fakeGateway,
            videoProviderManager = VideoProviderManager(backendGateway = videoGateway),
            videoBackendGateway = videoGateway,
            audioProviderManager = Phase24AudioProviderManager.createDefault(context, audioGateway),
            audioBackendGateway = audioGateway
        )
        router.configureTrustedBackendUrl("")
        val phase22Workflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = fakeGateway,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = true
            }
        )
        orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow
        )
        vmStore = ViewModelStore()
        viewModel = ViewModelProvider(
            vmStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return Phase25OrchestratorViewModel(
                        appContext = context,
                        database = database,
                        orchestrator = orchestrator,
                        initialProjectId = "proj_ui_p25",
                        useWorkManager = false
                    ) as T
                }
            }
        )[Phase25OrchestratorViewModel::class.java]
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntilWithMainLooper(timeoutMillis: Long = 8_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun phoneLayout_createNewMovieStartProductionInspectWorkflowAndTruthfulReport() {
        composeRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(width = 411.dp, height = 891.dp)) {
                    Phase25MovieOrchestratorScreen(
                        projectId = "proj_ui_p25",
                        injectedViewModel = viewModel
                    )
                }
            }
        }

        // Verify compact phone ScrollableTabRow is shown
        composeRule.onNodeWithTag("phase25_phone_tab_row").assertIsDisplayed()

        // Fill Create New Movie form (Title, Odia language, Story Concept)
        composeRule.onNodeWithTag("phase25_movie_title_input").performTextInput("Kalinga Storm")
        composeRule.onNodeWithTag("phase25_lang_odia").performClick()
        composeRule.onNodeWithTag("phase25_control_center_tab")
            .performScrollToNode(hasTestTag("phase25_story_concept_input"))
        composeRule.onNodeWithTag("phase25_story_concept_input")
            .performTextInput("A coastal ranger battles a syndicate to protect a historic harbor.")
        composeRule.waitForIdle()

        // Scroll LazyColumn to the prominent START MOVIE PRODUCTION button and click it
        composeRule.onNodeWithTag("phase25_control_center_tab")
            .performScrollToNode(hasTestTag("phase25_start_movie_button"))
        composeRule.onNodeWithTag("phase25_start_movie_button").performClick()

        // Wait until Pause/Resume controls appear indicating persistent job created
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_pause_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to Tab 1 (20-Step Workflow) and verify Step 1 awaits approval
        composeRule.onNodeWithTag("phase25_tab_1").performClick()
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_approve_step_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase25_approve_step_1").assertIsDisplayed()

        // Switch to Tab 5 (Report) — scroll horizontal ScrollableTabRow first on phone width
        composeRule.onNodeWithTag("phase25_tab_5").performScrollTo().performClick()
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_report_completion_badge").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("MOVIE INCOMPLETE / IN PROGRESS").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun tabletLayout_showsNavigationRailAiDirectorScenesAndCostApprovalDialog() {
        // Seed and advance a job through Step 9 so AI Director + Scenes + Step 11 Cost Gate are populated
        runBlocking {
            val created = orchestrator.createMovieProductionJob(
                MovieProductionBlueprint(
                    projectId = "proj_ui_p25",
                    movieTitle = "Monsoon Reckoning",
                    genre = "Action Thriller",
                    language = MovieProductionLanguage.HINDI,
                    targetDurationMinutes = 20,
                    storyConcept = "A detective unravels a city-wide blackout conspiracy."
                )
            ) as CreateMovieJobResult.Created
            val jobId = created.job.jobId
            orchestrator.runOrchestrationPass(jobId)
            orchestrator.approveStepCheckpoint(jobId, 1)
            orchestrator.runOrchestrationPass(jobId)
            orchestrator.approveStepCheckpoint(jobId, 2)
            orchestrator.runOrchestrationPass(jobId)
            orchestrator.approveStepCheckpoint(jobId, 4)
            orchestrator.runOrchestrationPass(jobId)
        }

        composeRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(width = 1024.dp, height = 720.dp)) {
                    Phase25MovieOrchestratorScreen(
                        projectId = "proj_ui_p25",
                        injectedViewModel = viewModel
                    )
                }
            }
        }

        // Verify Tablet NavigationRail is active at 1024dp landscape width
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase25_tablet_nav_rail").assertIsDisplayed()

        // Tab 2: AI Director — edit Scene 1 objective, save, and approve
        composeRule.onNodeWithTag("phase25_tab_2").performClick()
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_director_card_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase25_ai_director_tab")
            .performScrollToNode(hasTestTag("phase25_director_objective_1"))
        composeRule.onNodeWithTag("phase25_director_objective_1").performTextClearance()
        composeRule.onNodeWithTag("phase25_director_objective_1").performTextInput("Director Edited Opening Beat")
        composeRule.onNodeWithTag("phase25_ai_director_tab")
            .performScrollToNode(hasTestTag("phase25_director_save_1"))
        composeRule.onNodeWithTag("phase25_director_save_1").performClick()
        composeRule.onNodeWithTag("phase25_director_approve_1").performClick()

        // Tab 3: Scenes — verify Scene 1 card and approve Scene 1
        composeRule.onNodeWithTag("phase25_tab_3").performClick()
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_scene_card_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase25_scene_manager_tab")
            .performScrollToNode(hasTestTag("phase25_scene_approve_1"))
        composeRule.onNodeWithTag("phase25_scene_approve_1").performClick()

        // Trigger Cost Approval dialog for Step 11 (Google Veo) and verify Safe Cancel
        viewModel.openCostApprovalForStep(11)
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_cost_approval_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase25_cost_approval_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("phase25_cancel_cost_approval_button").performClick()
        waitUntilWithMainLooper {
            composeRule.onAllNodesWithTag("phase25_cost_approval_dialog").fetchSemanticsNodes().isEmpty()
        }
    }
}
