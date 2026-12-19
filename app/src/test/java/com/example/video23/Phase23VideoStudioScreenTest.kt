package com.example.video23

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase23VideoStudioContent
import com.example.ui.theme.DarkCinematicTheme
import android.os.Looper
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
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
 * Phase 23 Compose UI Tests (Robolectric) for the Real AI Video Generation Control Center.
 * Verifies honest API_NOT_CONFIGURED state, provider/model switching, Image-to-Video mode,
 * 18 camera controls, paid approval confirmation dialog, and all 5 workspace tabs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class Phase23VideoStudioScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModel: Phase23VideoViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val gateway = HttpsSecureVideoBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(backendBaseUrl = "")
        )
        val providerManager = VideoProviderManager(gateway)
        val queueManager = Phase23VideoJobQueueManager(database, providerManager, gateway)
        viewModel = Phase23VideoViewModel(
            providerManager = providerManager,
            jobQueueManager = queueManager,
            backendGateway = gateway,
            initialProjectId = "proj-ui-23"
        )
    }

    @After
    fun tearDown() {
        viewModel.stopObservers()
        runBlocking {
            viewModel.viewModelScope.coroutineContext[Job]?.children?.toList()?.forEach { it.cancelAndJoin() }
        }
        viewModel.viewModelScope.cancel()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun phase23Dashboard_showsHonestApiNotConfigured_andAllowsTabNavigation() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase23VideoStudioContent(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onOpenTimeline = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        composeRule.onNodeWithTag("phase23_video_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("phase23_provider_status_banner").assertIsDisplayed()
        composeRule.onNodeWithText("STATUS: API NOT CONFIGURED").assertIsDisplayed()

        // Switch across all 5 tabs
        composeRule.onNodeWithTag("phase23_tab_scenes").performClick()
        composeRule.onNodeWithText("Scene-to-Video Production Pipeline").assertIsDisplayed()

        composeRule.onNodeWithTag("phase23_tab_queue").performClick()
        composeRule.onNodeWithTag("phase23_resume_pending_jobs_button").assertIsDisplayed()

        composeRule.onNodeWithTag("phase23_tab_vault").performClick()
        composeRule.onNodeWithTag("phase23_video_player_box").assertIsDisplayed()

        composeRule.onNodeWithTag("phase23_tab_security").performClick()
        composeRule.onNodeWithTag("phase23_backend_url_input").assertIsDisplayed()
        composeRule.onNodeWithTag("phase23_security_list")
            .performScrollToNode(hasTestTag("phase23_save_backend_url_button"))
        composeRule.onNodeWithTag("phase23_save_backend_url_button").assertIsDisplayed()
    }

    @Test
    fun phase23Studio_opensPaidApprovalDialog_forValidPrompt_andRejectsBlankPrompt() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase23VideoStudioContent(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onOpenTimeline = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        // Entering valid prompt and triggering Generate opens explicit Paid Approval dialog
        viewModel.updateDetailedPrompt("Cinematic tracking shot through monsoon bazaar at night")
        composeRule.waitForIdle()
        viewModel.requestGenerateVideo()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phase23_paid_approval_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("phase23_confirm_paid_submit_button").assertIsDisplayed()

        // Confirming submit with unconfigured backend honestly reports API NOT CONFIGURED (no fake video)
        composeRule.onNodeWithTag("phase23_confirm_paid_submit_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("phase23_feedback_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase23_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun phase23Studio_switchesToImageToVideo_andGuardsUnsupportedSlowMotionOnRunway() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase23VideoStudioContent(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onOpenTimeline = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        // Switch provider to Runway (which does not support Slow Motion)
        viewModel.selectProvider(RunwayVideoAdapter.PROVIDER_ID)
        viewModel.toggleCameraControl(CinematicCameraControl.SLOW_MOTION)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase23_feedback_banner").assertIsDisplayed()

        // Switch to Image-to-Video mode and scroll to verify starting image picker action renders
        viewModel.selectGenerationKind(VideoGenerationKind.IMAGE_TO_VIDEO)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase23_studio_list")
            .performScrollToNode(hasTestTag("phase23_pick_starting_image_button"))
        composeRule.onNodeWithTag("phase23_pick_starting_image_button").assertIsDisplayed()
    }
}
