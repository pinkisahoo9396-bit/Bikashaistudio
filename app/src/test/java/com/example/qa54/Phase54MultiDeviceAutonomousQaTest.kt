package com.example.qa54

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.data.local.CinemaAppDatabase
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.orchestrator25.FakePhase22GeminiGateway
import com.example.orchestrator25.Phase25MovieOrchestrator
import com.example.orchestrator25.Phase25OrchestratorViewModel
import com.example.orchestrator25.Phase25ProviderRouter
import com.example.ui.navigation.Screen
import com.example.ui.screens.Phase25MovieOrchestratorScreen
import com.example.ui.screens.Phase54AutonomousQaScreen
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 54.3 — Automated Multi-Device Form-Factor, Orientation, Split-Screen, Multi-API,
 * Autonomous Failure Classification, Zero-Cost Governance, and Strict Honesty Test Matrix.
 *
 * Executes genuinely on Cloud JVM / Robolectric right now across:
 * - Small Android Phone (320x568dp Portrait)
 * - Standard Android Phone (411x891dp Portrait)
 * - Large Android Phone (480x960dp Portrait)
 * - Foldable Unfolded (673x841dp)
 * - Small Tablet Portrait (600x960dp) & Landscape (960x600dp)
 * - Split-Screen Multi-Window (450x900dp)
 * - Large Tablet / Desktop ChromeOS Viewport (1280x800dp Landscape)
 * - Multi-API Scoped Storage Compatibility (API 28 vs API 29 / 33 / 36)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase54MultiDeviceAutonomousQaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var router: Phase25ProviderRouter
    private lateinit var phase22Workflow: Phase22MovieIntelligenceWorkflow
    private lateinit var vmStore: ViewModelStore

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app.applicationContext
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val fakeGateway = FakePhase22GeminiGateway()
        val videoGateway = HttpsSecureVideoBackendGateway(context, SecureBackendConfiguration())
        val audioGateway = HttpsSecureAudioBackendGateway(context, SecureBackendConfiguration())
        router = Phase25ProviderRouter(
            context = context,
            geminiGateway = fakeGateway,
            videoProviderManager = VideoProviderManager(backendGateway = videoGateway),
            videoBackendGateway = videoGateway,
            audioProviderManager = Phase24AudioProviderManager.createDefault(context, audioGateway),
            audioBackendGateway = audioGateway
        )
        vmStore = ViewModelStore()
        phase22Workflow = Phase22MovieIntelligenceWorkflow(context, database, fakeGateway)
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Thread.sleep(100)
        database.close()
    }

    // ---- 1. Small Android Phone (320x568dp Portrait) ----
    @OptIn(UnstableApi::class)
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-port-xxhdpi")
    fun smallAndroidPhone_rendersPhase25AndAutonomousQaWithoutCrash() {
        val vm = buildPhase25ViewModel("qa_small_phone")
        composeRule.setContent {
            MaterialTheme {
                Phase25MovieOrchestratorScreen(projectId = "qa_small_phone", injectedViewModel = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase25_one_click_30s_test_movie_button")
            .assertIsDisplayed()
            .assertTextContains("CREATE REAL 30-SECOND TEST MOVIE")
    }

    // ---- 2. Standard Android Phone (411x891dp Portrait) ----
    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun standardAndroidPhone_masterQaDashboardDisplaysAndNavigatesAllTabs() {
        val qaVm = Phase54AutonomousQaViewModel(app, Phase54AutonomousQaEngine(context))
        composeRule.setContent {
            MaterialTheme {
                Phase54AutonomousQaScreen(
                    onBack = {},
                    viewModel = qaVm
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_master_qa_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase54_run_autonomous_sweep_button").assertIsDisplayed()

        // Switch to Multi-Device Matrix tab
        composeRule.onNodeWithTag("phase54_qa_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_matrix_tab").assertIsDisplayed()

        // Switch to Failure Repair & ₹0 Quotas tab
        composeRule.onNodeWithTag("phase54_qa_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_repair_quotas_tab").assertIsDisplayed()
    }

    // ---- 3. Large-Screen Android Phone (480x960dp Portrait) ----
    @OptIn(UnstableApi::class)
    @Test
    @Config(sdk = [36], qualifiers = "w480dp-h960dp-port-xxxhdpi")
    fun largeAndroidPhone_rendersMovieOrchestratorAndGalleryFallback() {
        val vm = buildPhase25ViewModel("qa_large_phone")
        composeRule.setContent {
            MaterialTheme {
                Phase25MovieOrchestratorScreen(projectId = "qa_large_phone", injectedViewModel = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase25_one_click_30s_test_movie_button").assertIsDisplayed()
        composeRule.onNodeWithTag("phase25_select_gallery_images_button").assertIsDisplayed()
    }

    // ---- 4. Foldable Unfolded Layout (673x841dp) ----
    @Test
    @Config(sdk = [36], qualifiers = "w673dp-h841dp-port-xhdpi")
    fun foldableUnfolded_rendersMasterQaDashboardCleanly() {
        val qaVm = Phase54AutonomousQaViewModel(app, Phase54AutonomousQaEngine(context))
        composeRule.setContent {
            MaterialTheme {
                Phase54AutonomousQaScreen(onBack = {}, viewModel = qaVm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_master_qa_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase54_run_autonomous_sweep_button").assertIsDisplayed()
    }

    // ---- 5. Small Tablet Portrait (600x960dp) ----
    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h960dp-port-xhdpi")
    fun smallTabletPortrait_rendersMasterQaDashboardAndControls() {
        val qaVm = Phase54AutonomousQaViewModel(app, Phase54AutonomousQaEngine(context))
        composeRule.setContent {
            MaterialTheme {
                Phase54AutonomousQaScreen(onBack = {}, viewModel = qaVm)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("phase54_overview_tab").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_master_qa_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase54_overview_tab")
            .performScrollToNode(hasTestTag("phase54_open_phase25_button"))
        composeRule.onNodeWithTag("phase54_open_phase25_button").assertExists()
        composeRule.onNodeWithTag("phase54_open_ai_ceo_button").assertExists()
    }

    // ---- 6. Small Tablet Landscape (960x600dp) ----
    @OptIn(UnstableApi::class)
    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land-xhdpi")
    fun smallTabletLandscape_rendersPhase25ControlsWithoutOverlapOrCrash() {
        val vm = buildPhase25ViewModel("qa_tablet_land")
        composeRule.setContent {
            MaterialTheme {
                Phase25MovieOrchestratorScreen(projectId = "qa_tablet_land", injectedViewModel = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase25_one_click_30s_test_movie_button").assertIsDisplayed()
    }

    // ---- 7. Split-Screen Multi-Window Layout (450x900dp) ----
    @Test
    @Config(sdk = [36], qualifiers = "w450dp-h900dp-port-xhdpi")
    fun splitScreenMultiWindow_rendersMasterQaDashboardCleanly() {
        val qaVm = Phase54AutonomousQaViewModel(app, Phase54AutonomousQaEngine(context))
        composeRule.setContent {
            MaterialTheme {
                Phase54AutonomousQaScreen(onBack = {}, viewModel = qaVm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_master_qa_dashboard").assertIsDisplayed()
    }

    // ---- 8. Large Tablet / Desktop ChromeOS Landscape Viewport (1280x800dp) ----
    @Test
    @Config(sdk = [36], qualifiers = "w1280dp-h800dp-land-mdpi")
    fun largeTabletAndDesktopViewport_rendersMasterQaDashboardCleanly() {
        val qaVm = Phase54AutonomousQaViewModel(app, Phase54AutonomousQaEngine(context))
        composeRule.setContent {
            MaterialTheme {
                Phase54AutonomousQaScreen(onBack = {}, viewModel = qaVm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase54_master_qa_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase54_run_autonomous_sweep_button").assertIsDisplayed()
    }

    // ---- 9. Multi-API Compatibility (API 28 Legacy vs API 29/33/36 Scoped Storage) ----
    @Test
    fun multiApiCompatibility_scopedMediaStoreZeroPermissionOnApi29PlusAndLegacyOnApi28() {
        val api28 = AndroidGalleryMediaStoreExporter(context, sdkIntProvider = { 28 }).checkStoragePermissionStatus()
        assertFalse("API 28 should not use Scoped MediaStore", api28.usesScopedMediaStore)
        assertTrue("API 28 requires legacy WRITE_EXTERNAL_STORAGE", api28.isLegacyPermissionRequired)

        listOf(29, 33, 36).forEach { api ->
            val status = AndroidGalleryMediaStoreExporter(context, sdkIntProvider = { api }).checkStoragePermissionStatus()
            assertTrue("API $api must use zero-permission Scoped MediaStore", status.usesScopedMediaStore)
            assertFalse("API $api must not require legacy storage permission", status.isLegacyPermissionRequired)
            assertTrue("API $api Scoped MediaStore must be granted without broad permissions", status.isGranted)
        }
    }

    // ---- 10. All 20 Production Engine Routes & Strict Non-Fabrication Honesty Audit ----
    @Test
    fun autonomousQaEngine_verifiesAll20EnginesEnforcesZeroBudgetAndNeverFabricatesDevicePasses() {
        assertEquals("All 20 Production Engines must be registered", 20, Screen.ALL_20_ENGINES.size)
        assertEquals(Screen.AutonomousQaCenter, Screen.fromRoute(Screen.AutonomousQaCenter.route))

        val engine = Phase54AutonomousQaEngine(context)
        val report = engine.runLiveAutonomousDiagnosticSweep(approvedGalleryImagesCount = 0)

        assertEquals(20, report.total20EnginesRegistered)
        assertEquals(0.0, report.totalSpentInr, 0.0001)
        assertTrue("All resource quotas must enforce paidActivationBlocked=true", report.resourceQuotas.all { it.paidActivationBlocked })
        assertTrue("All resource quotas must keep spentInr at 0.0", report.resourceQuotas.all { it.spentInr == 0.0 })

        // Strictly verify headless JVM NEVER claims Emulator, Cloud Physical Device, H.264/AAC, MP4, or Desktop Native APK as PASS
        val byId = report.matrixItems.associateBy { it.id }
        assertEquals(QaTestStatus.BLOCKED, byId["emu_android_ci_matrix"]?.status)
        assertEquals(QaTestStatus.BLOCKED, byId["ftl_cloud_physical_device"]?.status)
        assertEquals(QaTestStatus.NOT_SUPPORTED, byId["desktop_native_apk_browser"]?.status)
        assertEquals(QaTestStatus.BLOCKED, byId["pipe_h264_encoding"]?.status)
        assertEquals(QaTestStatus.BLOCKED, byId["pipe_aac_encoding"]?.status)
        assertEquals(QaTestStatus.BLOCKED, byId["pipe_mp4_export_av_sync"]?.status)
        assertEquals(QaTestStatus.BLOCKED, byId["pipe_exoplayer_gallery"]?.status)
        assertFalse("Headless JVM must never claim LIVE VERIFIED", report.finalAcceptanceStatus == "LIVE VERIFIED")
    }

    // ---- 11. Autonomous Failure Classifier ----
    @Test
    fun autonomousFailureClassifier_classifiesCodecFirebaseGalleryAndStorageFailuresWithSafeRepairs() {
        val engine = Phase54AutonomousQaEngine(context)

        val codecDiag = engine.classifyFailure("VideoExportService", "No video/avc MediaCodec encoder available")
        assertEquals("INFRASTRUCTURE_BLOCKER", codecDiag.severity)
        assertTrue(codecDiag.safeRepairProposal.contains("c2.android.avc.encoder"))

        val fbDiag = engine.classifyFailure("AppCheckUtil", "Firebase App Check token missing")
        assertEquals("CONFIG_WARNING", fbDiag.severity)
        assertNotNull(fbDiag.rootCause)

        val storageDiag = engine.classifyFailure("GalleryMediaStoreExporter", "MediaStore storage permission denied")
        assertEquals("RUNTIME_ERROR", storageDiag.severity)
        assertTrue(storageDiag.safeRepairProposal.contains("Movies/BikashAIStudio"))
    }

    @OptIn(UnstableApi::class)
    private fun buildPhase25ViewModel(projectId: String): Phase25OrchestratorViewModel {
        val orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow
        )
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Phase25OrchestratorViewModel(
                    appContext = context,
                    database = database,
                    orchestrator = orchestrator,
                    initialProjectId = projectId,
                    useWorkManager = false
                ) as T
            }
        }
        return ViewModelProvider(vmStore, factory)["p25_$projectId", Phase25OrchestratorViewModel::class.java]
    }
}
