package com.example.orchestrator25

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import com.example.media.render.VideoExportService
import com.example.ui.screens.Phase25MovieOrchestratorScreen
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

/**
 * Focused JVM verification tests for Real-Device Tier 1 hardening:
 * 1. `file://` URI resolution for GeminiImageProviderAdapter outputs (prevents false missing-file failures).
 * 2. Strict `allowPlaceholderFallback = false` enforcement in `VideoExportService` (never silently draws placeholders).
 * 3. Honest on-device codec & Firebase capability inspection (never fabricates encoder presence on JVM).
 * 4. Visible `"CREATE REAL 30-SECOND TEST MOVIE"` button & zero-permission Gallery Image fallback picker in UI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier1RealDeviceVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var router: Phase25ProviderRouter
    private lateinit var phase22Workflow: Phase22MovieIntelligenceWorkflow
    private lateinit var vmStore: ViewModelStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        vmStore = ViewModelStore()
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
        phase22Workflow = Phase22MovieIntelligenceWorkflow(context, database, fakeGateway)
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun resolveLocalFile_handlesFileSchemeUriReturnedByGeminiImageAdapter() {
        val tempFile = File(context.cacheDir, "gemini_scene_uri_test.png").apply {
            writeBytes(ByteArray(128) { 1 })
        }
        try {
            val fileUriString = Uri.fromFile(tempFile).toString()
            assertTrue("Expected file:// prefix", fileUriString.startsWith("file://"))

            val resolved = RealDeviceMp4Verifier.resolveLocalFile(fileUriString)
            assertEquals(tempFile.absolutePath, resolved.absolutePath)
            assertTrue("Resolved file must exist on disk", resolved.exists())
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun videoExportService_strictNoPlaceholderMode_failsExplicitlyOnMissingImage(): Unit = runBlocking {
        val exportService = VideoExportService(context, database)
        val outMp4 = File(context.cacheDir, "strict_no_placeholder_test.mp4")
        val missingImg = File(context.cacheDir, "does_not_exist_999.png")
        try {
            val result = exportService.exportSequence(
                filePaths = listOf(missingImg.absolutePath),
                durationsMs = listOf(3_000L),
                outputFile = outMp4,
                width = 640,
                height = 360,
                fps = 24,
                bitRate = 1_000_000,
                allowPlaceholderFallback = false
            )
            assertTrue("Strict mode must fail when image or H.264 encoder is unavailable", result.isFailure)
            assertFalse("No dummy MP4 should be fabricated on failure", outMp4.exists() && outMp4.length() > 0L)
        } finally {
            outMp4.delete()
        }
    }

    @Test
    fun inspectDeviceCapabilities_honestlyReportsUnavailableEncodersOnHeadlessJvm() {
        val snapshot = RealDeviceMp4Verifier.inspectDeviceCapabilities(context, approvedGalleryImagesCount = 3)
        val summary = snapshot.summaryLine()
        assertTrue("Summary must report H.264 status", summary.contains("H.264"))
        assertTrue("Summary must report AAC status", summary.contains("AAC"))
        assertTrue("Summary must report Firebase status", summary.contains("Firebase"))
        assertTrue("Device model must be populated", snapshot.deviceModel.isNotBlank())
        assertTrue("Android OS version must be populated", snapshot.androidOsVersion.contains("API"))
        assertTrue("Image provider status must reflect approved Gallery fallback count", snapshot.imageProviderStatus.contains("3 image(s)"))
        assertTrue("Available storage label must be populated", snapshot.availableStorageLabel.isNotBlank())
        // On headless Robolectric JVM without real Android MediaCodec encoders, must never claim HW or SW H.264
        assertFalse("Headless JVM must not fabricate hardware H.264 encoder", snapshot.hasH264HardwareEncoder)
        assertFalse("Headless JVM must not fabricate software H.264 encoder", snapshot.hasH264SoftwareEncoder)
    }

    @Test
    fun inspectRenderedMp4_rejectsNonExistentOrInvalidFileWithoutFabrication() {
        val missing = File(context.cacheDir, "missing_test_movie.mp4")
        val report = RealDeviceMp4Verifier.inspectRenderedMp4(missing, audioExpected = true)
        assertFalse(report.containerValid)
        assertFalse(report.hasH264VideoTrack)
        assertFalse(report.hasAacAudioTrack)
        assertFalse(report.avSyncVerified)
    }

    @OptIn(UnstableApi::class)
    @Test
    fun controlCenterUi_displaysExactCreateReal30SecondTestMovieButtonAndGalleryFallbackPicker() {
        val orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow
        )
        val viewModel = ViewModelProvider(
            vmStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return Phase25OrchestratorViewModel(
                        appContext = context,
                        database = database,
                        orchestrator = orchestrator,
                        initialProjectId = "real_device_ui_check",
                        useWorkManager = false
                    ) as T
                }
            }
        )[Phase25OrchestratorViewModel::class.java]

        composeRule.setContent {
            MaterialTheme {
                Phase25MovieOrchestratorScreen(
                    projectId = "real_device_ui_check",
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("phase25_one_click_30s_test_movie_button")
            .assertIsDisplayed()
            .assertTextContains("CREATE REAL 30-SECOND TEST MOVIE")
        composeRule.onNodeWithTag("phase25_select_gallery_images_button")
            .assertExists()
            .assertTextContains("Select Approved Gallery Images (Fallback)", substring = true)
    }
}
