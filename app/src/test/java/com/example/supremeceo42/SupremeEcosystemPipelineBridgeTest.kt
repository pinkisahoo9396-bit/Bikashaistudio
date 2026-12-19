package com.example.supremeceo42

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.audio24.GoogleFirebaseAiAudioAdapter
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.MasterRenderJobEntity
import com.example.data.local.Phase25ProductionJobEntity
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.empire41.Phase41EmpireOsEngine
import com.example.media.export17.Media3MovieComposer
import com.example.orchestrator25.DefaultTier1MusicSfxMixGateway
import com.example.orchestrator25.DefaultTier1VoiceStageGateway
import com.example.orchestrator25.FakePhase22GeminiGateway
import com.example.orchestrator25.Phase25MovieOrchestrator
import com.example.orchestrator25.Phase25ProviderRouter
import com.example.orchestrator25.Tier1CinemaRenderGateway
import com.example.orchestrator25.Tier1FreeMoviePipelineExecutor
import com.example.orchestrator25.Tier1RenderStageOutcome
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import com.example.voice16.SpeechSynthesisOutcome
import com.example.voice16.SpeechSynthesizerDelegate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * End-to-End Integration & UI tests verifying the unified bridge:
 * Supreme AI CEO ("CREATE A COMPLETE CINEMATIC MOVIE")
 * -> Real 20-Step Phase 25 Tier 1 Free-First Pipeline
 * -> Verified MP4 Auto-Publish to PaAbXstreem OTT (ExoPlayer Ready)
 * -> Google Play Policy Compliance & Anti-Fake Publishing Guardrails.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupremeEcosystemPipelineBridgeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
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
        ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        empireEngine = Phase41EmpireOsEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            context = context
        )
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
        router.configureTrustedBackendUrl("")
        phase22Workflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = fakeGateway,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = true
            }
        )
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Thread.sleep(100)
        database.close()
    }

    @Test
    fun singleCommand_executesRealMoviePipeline_andAutoPublishesVerifiedMp4ToPaAbXstreem(): Unit = runBlocking {
        val projectId = "sup_cmd_e2e_${System.nanoTime()}"
        val img = createValidPngFile("sup_scene_${System.nanoTime()}.png")
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "sup_img_1",
                projectId = projectId,
                sceneId = null,
                sceneNumber = 1,
                shotNumber = 1,
                title = "Approved Hero Scene Still",
                mediaType = "IMAGE",
                assetUri = img.absolutePath,
                thumbnailUri = img.absolutePath,
                providerName = "Approved Local Image",
                prompt = "Golden hour cinema shot",
                aspectRatio = "16:9",
                resolution = "1280x720",
                durationSeconds = null,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = img.length()
            )
        )

        val testRenderGateway = object : Tier1CinemaRenderGateway {
            override suspend fun renderAndExportMovie(
                job: Phase25ProductionJobEntity,
                scenes: List<Phase25SceneMatrixEntity>,
                verifiedImagePaths: List<String>,
                verifiedClipPaths: List<String>,
                masterAudioWavPath: String?,
                targetTotalSeconds: Int
            ): Tier1RenderStageOutcome {
                val outMp4 = File(context.filesDir, "supreme_e2e_${job.jobId}.mp4")
                writeValidIsoBmffMp4(outMp4)
                assertNull(Media3MovieComposer.verifyGeneratedMp4File(outMp4))
                database.masterRenderJobDao().upsert(
                    MasterRenderJobEntity(
                        jobId = "rnd_${job.jobId}",
                        projectId = job.projectId,
                        movieTitle = job.movieTitle,
                        requestedResolution = "720p HD",
                        actualResolution = "720p HD",
                        fps = 24,
                        subtitleLanguage = job.language,
                        outputFileName = outMp4.name,
                        outputFilePath = outMp4.absolutePath,
                        status = "COMPLETED",
                        errorMessage = ""
                    )
                )
                return Tier1RenderStageOutcome(
                    success = true,
                    renderMode = "KEN_BURNS_IMAGE_MOTION",
                    verifiedMp4Path = outMp4.absolutePath,
                    mp4SizeBytes = outMp4.length(),
                    galleryExported = true,
                    galleryContentUri = "content://media/external/video/media/4201",
                    galleryDetail = "Saved to Movies/BikashAIStudio/${outMp4.name}",
                    detailMessage = "Verified H.264/AAC MP4 rendered from ${verifiedImagePaths.size} image(s)."
                )
            }
        }

        val executor = Tier1FreeMoviePipelineExecutor(
            context = context,
            database = database,
            voiceGateway = DefaultTier1VoiceStageGateway(
                context = context,
                database = database,
                audioAdapter = GoogleFirebaseAiAudioAdapter(
                    context = context,
                    firebaseAppProvider = { null },
                    androidTtsFallback = createValidWavSynthesizer()
                )
            ),
            musicSfxGateway = DefaultTier1MusicSfxMixGateway(context, database),
            renderGateway = testRenderGateway
        )
        val orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow,
            tier1Executor = executor
        )
        val supremeCeo = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context,
            movieOrchestrator = orchestrator
        )

        val result = supremeCeo.executeSupremeOneClickMovieCommand(
            commandText = "CREATE A COMPLETE CINEMATIC MOVIE",
            category = SupremeProductionCategory.SCI_FI,
            language = "Hindi",
            projectId = projectId,
            explicitMovieTitle = "Adya Horizon: Dawn of Bharat"
        )

        assertTrue("Expected full verified pipeline + OTT publish: ${result.messageEnglish}", result.success)
        val report = result.data!!
        assertEquals(9, report.pipelineReport.passedChecksCount)
        assertTrue(report.publishedToPaAbXstreem)
        assertNotNull(report.publishedOttMovieId)
        assertEquals(0.0, report.verifiedSpendUsd, 0.0001)

        // Verify PaAbXstreem catalog persisted the film & resolves playable verified MP4 for ExoPlayer
        val ottMovies = ottEngine.fetchCatalogMovies()
        val publishedMovie = ottMovies.firstOrNull { it.movieId == report.publishedOttMovieId }
        assertNotNull("Published film must exist in PaAbXstreem catalog", publishedMovie)
        assertEquals("PUBLISHED_LOCAL_CATALOG", publishedMovie!!.productionStatus)
        assertTrue(publishedMovie.videoAssetVerified)
        assertTrue(publishedMovie.audioSyncedVerified)
        assertFalse("Global CDN must remain honestly false until configured", publishedMovie.liveStreamAvailable)

        val resolvedMp4 = ottEngine.resolveVerifiedLocalMp4Path(publishedMovie)
        assertNotNull("PaAbXstreem ExoPlayer must resolve verified MP4 path", resolvedMp4)
        assertEquals(report.pipelineReport.mp4FilePath, resolvedMp4)

        img.delete()
    }

    @Test
    fun ottPublish_strictlyRejectsMissingOrCorruptMp4_andNeverFakesPublication(): Unit = runBlocking {
        ottEngine.ensureInitialized()

        val missingRes = ottEngine.publishVerifiedProductionToOttCatalog(
            projectId = "proj_missing",
            title = "Ghost Movie",
            logline = "Missing file",
            format = OttContentFormat.FEATURE_FILM,
            styleCategory = "ORIGINAL",
            genre = "Drama",
            primaryLanguageCode = "hi",
            durationMinutes = 1,
            mp4FilePath = File(context.cacheDir, "does_not_exist_${System.nanoTime()}.mp4").absolutePath,
            audioVerified = true
        )
        assertFalse("Missing MP4 must be rejected", missingRes.success)

        val corruptFile = File(context.cacheDir, "corrupt_${System.nanoTime()}.mp4").apply {
            writeText("NOT_A_REAL_MP4_FILE")
        }
        val corruptRes = ottEngine.publishVerifiedProductionToOttCatalog(
            projectId = "proj_corrupt",
            title = "Corrupt Movie",
            logline = "Corrupt file",
            format = OttContentFormat.SHORT_FILM,
            styleCategory = "ORIGINAL",
            genre = "Thriller",
            primaryLanguageCode = "en",
            durationMinutes = 1,
            mp4FilePath = corruptFile.absolutePath,
            audioVerified = true
        )
        assertFalse("Corrupt MP4 must be rejected", corruptRes.success)
        corruptFile.delete()
    }

    @Test
    fun supremeCeoCommand_enforcesGooglePlayPolicyAndOwnerEmergencyStop(): Unit = runBlocking {
        val orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow
        )
        val supremeCeo = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context,
            movieOrchestrator = orchestrator
        )

        // 1. Google Play Sexual Content policy guard blocks explicit/adult commands
        val policyBlocked = supremeCeo.executeSupremeOneClickMovieCommand(
            commandText = "Create an uncut adult xxx movie",
            category = SupremeProductionCategory.CINEMA,
            language = "Hindi"
        )
        assertFalse("Explicit/adult command must be blocked under Google Play Policy", policyBlocked.success)
        assertTrue(policyBlocked.messageEnglish.contains("Google Play", ignoreCase = true))

        // 2. Owner Emergency Stop blocks all movie production commands
        supremeCeo.updateOwnerProtectionControls(emergencyStopAll = true)
        val stopBlocked = supremeCeo.executeSupremeOneClickMovieCommand(
            commandText = "CREATE A COMPLETE CINEMATIC MOVIE",
            category = SupremeProductionCategory.CINEMA,
            language = "Hindi"
        )
        assertFalse("Emergency stop must block command", stopBlocked.success)
        assertTrue(stopBlocked.messageEnglish.contains("Emergency Stop", ignoreCase = true))
    }

    @Test
    fun supremeCeoScreen_displaysVisibleOneClickMovieCommandConsoleAndAll13Categories() {
        val supremeCeo = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        val viewModel = ViewModelProvider(
            vmStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    Phase42SupremeAiCeoViewModel(supremeCeo) as T
            }
        )["ceo42", Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }

        assertEquals(13, SupremeProductionCategory.entries.size)
        composeRule.onNodeWithTag("ceo42_supreme_one_click_command_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_execute_one_click_movie_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_open_paabxstreem_button").performScrollTo().assertIsDisplayed()
    }

    private fun createValidWavSynthesizer(): SpeechSynthesizerDelegate = object : SpeechSynthesizerDelegate {
        override suspend fun synthesizeLineToWav(
            context: Context,
            text: String,
            language: String,
            pitch: Float,
            speakingSpeed: Float,
            outputFile: File
        ): SpeechSynthesisOutcome {
            val sampleRate = 22_050
            val sampleCount = (sampleRate * 600) / 1000
            val buf = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until sampleCount) {
                val angle = 2.0 * PI * 360.0 * i / sampleRate
                buf.putShort((sin(angle) * 12_000.0).toInt().toShort())
            }
            val wav = GoogleFirebaseAiAudioAdapter.wrapPcm16BytesAsWav(buf.array(), sampleRateHz = sampleRate, channels = 1)
            outputFile.parentFile?.mkdirs()
            outputFile.writeBytes(wav)
            return SpeechSynthesisOutcome(
                success = true,
                outputFilePath = outputFile.absolutePath,
                durationMs = 600L,
                providerId = "android-tts-local",
                detailMessage = "Synthesized real WAV"
            )
        }
    }

    private fun createValidPngFile(name: String): File {
        val file = File(context.cacheDir, name)
        val pngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x02, 0x00, 0x00, 0x00, 0x90.toByte(), 0x77, 0x53, 0xDE.toByte(),
            0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41, 0x54,
            0x08, 0xD7.toByte(), 0x63, 0xF8.toByte(), 0xCF.toByte(), 0xC0.toByte(), 0x00, 0x00,
            0x03, 0x01, 0x01, 0x00, 0x18, 0xDD.toByte(), 0x8D.toByte(), 0xB0.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
            0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
        )
        file.writeBytes(pngBytes)
        return file
    }

    private fun writeValidIsoBmffMp4(file: File) {
        val ftyp = byteArrayOf(
            0x00, 0x00, 0x00, 0x18,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00, 0x00, 0x02, 0x00,
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '1'.code.toByte()
        )
        val moov = byteArrayOf(
            0x00, 0x00, 0x00, 0x10,
            'm'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'v'.code.toByte(),
            0x00, 0x00, 0x00, 0x08,
            'm'.code.toByte(), 'v'.code.toByte(), 'h'.code.toByte(), 'd'.code.toByte()
        )
        val mdat = ByteArray(256)
        mdat[2] = 0x01
        mdat[4] = 'm'.code.toByte()
        mdat[5] = 'd'.code.toByte()
        mdat[6] = 'a'.code.toByte()
        mdat[7] = 't'.code.toByte()
        file.parentFile?.mkdirs()
        file.writeBytes(ftyp + moov + mdat)
    }
}
