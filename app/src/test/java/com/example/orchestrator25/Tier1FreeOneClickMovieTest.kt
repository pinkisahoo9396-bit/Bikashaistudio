package com.example.orchestrator25

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.audio24.AudioContainerValidator
import com.example.audio24.AudioGenerationOutcome
import com.example.audio24.AudioLanguage
import com.example.audio24.AudioProviderStatus
import com.example.audio24.GoogleFirebaseAiAudioAdapter
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.audio24.VoiceCharacterArchetype
import com.example.audio24.VoiceEmotion
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.Phase25ProductionJobEntity
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.data.local.VideoAssetVaultEntity
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.Media3MovieComposer
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import androidx.compose.material3.MaterialTheme
import com.example.ui.screens.Phase25MovieOrchestratorScreen
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import com.example.voice16.SpeechSynthesisOutcome
import com.example.voice16.SpeechSynthesizerDelegate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Unit, Integration, and Compose UI verification tests for
 * Tier 1 — Free On-Device One-Click Movie Production.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier1FreeOneClickMovieTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var fakeGateway: FakePhase22GeminiGateway
    private lateinit var router: Phase25ProviderRouter
    private lateinit var phase22Workflow: Phase22MovieIntelligenceWorkflow
    private lateinit var audioGateway: HttpsSecureAudioBackendGateway
    private lateinit var vmStore: ViewModelStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        vmStore = ViewModelStore()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeGateway = FakePhase22GeminiGateway()
        val videoGateway = HttpsSecureVideoBackendGateway(context, SecureBackendConfiguration())
        audioGateway = HttpsSecureAudioBackendGateway(context, SecureBackendConfiguration())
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
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        router.configureTrustedBackendUrl("")
        database.close()
    }

    @Test
    fun geminiTts_extractsRawPcm16AndWrapsIntoValidVerifiedWav(): Unit = runBlocking {
        val rawPcm = generateSinePcm16LittleEndian(durationMs = 600, sampleRateHz = 24_000, freqHz = 440.0)
        val adapter = GoogleFirebaseAiAudioAdapter(
            context = context,
            firebaseAppProvider = { null }, // verify synthesizeSpeechToVerifiedWavFile + submitVoiceSynthesis separately
            geminiTtsFetcher = { _, _ -> rawPcm to "audio/L16;codec=pcm;rate=24000" }
        )

        // 1. Verify submitVoiceSynthesis preserves API_NOT_CONFIGURED when FirebaseApp is absent
        val unconfigured = adapter.submitVoiceSynthesis(
            gateway = audioGateway,
            text = "Namaste doston",
            language = AudioLanguage.HINDI,
            emotion = VoiceEmotion.POWERFUL,
            archetype = VoiceCharacterArchetype.HERO,
            voiceId = "Orus",
            speakingSpeed = 1.0f,
            pitch = 1.0f,
            idempotencyKey = "test-1",
            userApprovedPaid = true
        )
        assertTrue(unconfigured is AudioGenerationOutcome.Failed)
        assertEquals(AudioProviderStatus.API_NOT_CONFIGURED, (unconfigured as AudioGenerationOutcome.Failed).status)

        // 2. Verify PCM16 normalization wraps raw Gemini TTS audio into a valid RIFF/WAVE file
        val (wavBytes, formatLabel) = GoogleFirebaseAiAudioAdapter.normalizeExtractedSpeechBytes(
            rawBytes = rawPcm,
            mimeType = "audio/L16;codec=pcm;rate=24000"
        )
        assertTrue(formatLabel.contains("WAV"))
        val outFile = File(context.cacheDir, "gemini_tts_wrapped_${System.nanoTime()}.wav")
        outFile.writeBytes(wavBytes)
        val inspected = AudioContainerValidator.inspectFile(outFile)
        assertTrue("Expected valid WAV container: ${inspected.detail}", inspected.isValidAudioContainer)
        assertEquals("WAV", inspected.formatLabel)
        outFile.delete()
    }

    @Test
    fun geminiTts_fallsBackToAndroidTextToSpeechWhenGeminiUnavailable(): Unit = runBlocking {
        val fakeAndroidTts = object : SpeechSynthesizerDelegate {
            override suspend fun synthesizeLineToWav(
                context: Context,
                text: String,
                language: String,
                pitch: Float,
                speakingSpeed: Float,
                outputFile: File
            ): SpeechSynthesisOutcome {
                val pcm = generateSinePcm16LittleEndian(durationMs = 500, sampleRateHz = 22_050, freqHz = 330.0)
                val wav = GoogleFirebaseAiAudioAdapter.wrapPcm16BytesAsWav(pcm, sampleRateHz = 22_050, channels = 1)
                outputFile.parentFile?.mkdirs()
                outputFile.writeBytes(wav)
                return SpeechSynthesisOutcome(
                    success = true,
                    outputFilePath = outputFile.absolutePath,
                    durationMs = 500L,
                    providerId = "android-tts-local",
                    detailMessage = "Synthesized via Android TextToSpeech fallback"
                )
            }
        }

        val adapter = GoogleFirebaseAiAudioAdapter(
            context = context,
            firebaseAppProvider = { null },
            androidTtsFallback = fakeAndroidTts
        )

        val outFile = File(context.cacheDir, "android_tts_fb_${System.nanoTime()}.wav")
        val result = adapter.synthesizeSpeechToVerifiedWavFile(
            text = "Surya mandir par nayi subah.",
            language = AudioLanguage.HINDI,
            emotion = VoiceEmotion.POWERFUL,
            archetype = VoiceCharacterArchetype.HERO,
            voiceId = "",
            speakingSpeed = 1.0f,
            pitch = 1.0f,
            outputFile = outFile
        )

        assertTrue("Expected Android TTS fallback to succeed: ${result.statusMessage}", result.success)
        assertTrue(result.fallbackUsed)
        assertEquals("android-tts-local", result.providerId)
        assertTrue(AudioContainerValidator.inspectFile(outFile).isValidAudioContainer)
        outFile.delete()
    }

    @Test
    fun audioDspAndExportService_synthesizesVoiceMusicSfxAndMasterStereoWavInAssetVault(): Unit = runBlocking {
        val projectId = "proj_dsp_vault_${System.nanoTime()}"
        val job = createTestTier1Job("job_dsp_1", projectId, "Dawn Over Konark", "Emotional Family")
        val scene = Phase25SceneMatrixEntity(
            sceneMatrixId = "job_dsp_1_s1",
            jobId = job.jobId,
            projectId = projectId,
            sceneNumber = 1,
            sceneTitle = "Sunrise at Konark",
            sceneDescription = "Golden light fills the stone courtyard.",
            characterListCsv = "Aarav",
            dialogueSummary = "Aarav: Aaj surya ki pehli kiran itihaas badal degi.",
            cameraDirection = "Wide golden hour pan",
            imageStatus = OrchestratorStepStatus.COMPLETED.name,
            videoStatus = OrchestratorStepStatus.COMPLETED.name,
            voiceStatus = OrchestratorStepStatus.NOT_STARTED.name,
            musicStatus = OrchestratorStepStatus.NOT_STARTED.name,
            vfxStatus = OrchestratorStepStatus.NOT_STARTED.name,
            finalSceneStatus = OrchestratorStepStatus.READY.name,
            isApproved = true,
            linkedVideoAssetId = null,
            linkedAudioClipIdsCsv = "",
            lastError = null
        )

        val voiceGateway = DefaultTier1VoiceStageGateway(
            context = context,
            database = database,
            audioAdapter = GoogleFirebaseAiAudioAdapter(
                context = context,
                firebaseAppProvider = { null },
                androidTtsFallback = createValidWavTestSynthesizer()
            )
        )
        val voiceOut = voiceGateway.synthesizeSceneVoices(job, listOf(scene))
        assertTrue("Voice stage should succeed: ${voiceOut.detailMessage}", voiceOut.success)
        assertEquals(1, voiceOut.verifiedAudioPaths.size)

        val dspGateway = DefaultTier1MusicSfxMixGateway(context, database)
        val musicOut = dspGateway.synthesizeMusic(job, listOf(scene), targetTotalSeconds = 6)
        assertTrue("Music DSP stage should succeed: ${musicOut.detailMessage}", musicOut.success)
        assertTrue(AudioContainerValidator.inspectFile(File(musicOut.musicPaths.first())).isValidAudioContainer)

        val mixOut = dspGateway.synthesizeSfxAndMasterMix(job, listOf(scene), targetTotalSeconds = 6)
        assertTrue("SFX & Master Mix should succeed: ${mixOut.detailMessage}", mixOut.success)
        assertTrue(mixOut.sfxPaths.size >= 2)
        assertNotNull(mixOut.masterMixWavPath)
        assertTrue(AudioContainerValidator.inspectFile(File(mixOut.masterMixWavPath!!)).isValidAudioContainer)

        // Verify all WAV assets are saved in Asset Vault
        val vaultAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
        assertTrue(vaultAssets.any { it.mediaType == "AUDIO_VOICE" })
        assertTrue(vaultAssets.any { it.mediaType == "AUDIO_MUSIC" })
        assertTrue(vaultAssets.any { it.mediaType == "AUDIO_SFX" })
        assertTrue(vaultAssets.any { it.mediaType == "AUDIO_MASTER_MIX" })
    }

    @Test
    fun oneClick30SecondTestMovie_endToEndPipeline_verifiesAllStagesMp4AndGallery(): Unit = runBlocking {
        val projectId = "proj_t1_e2e_${System.nanoTime()}"
        // Pre-store 2 real PNG scene images in Asset Vault (approved local images fallback)
        val img1 = createValidPngFile("scene1_${System.nanoTime()}.png")
        val img2 = createValidPngFile("scene2_${System.nanoTime()}.png")
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "approved_img_1",
                projectId = projectId,
                sceneId = null,
                sceneNumber = 1,
                shotNumber = 1,
                title = "Approved Scene 1 Still",
                mediaType = "IMAGE",
                assetUri = img1.absolutePath,
                thumbnailUri = img1.absolutePath,
                providerName = "Approved Local Image",
                prompt = "Konark sunrise",
                aspectRatio = "16:9",
                resolution = "1280x720",
                durationSeconds = null,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = img1.length()
            )
        )
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "approved_img_2",
                projectId = projectId,
                sceneId = null,
                sceneNumber = 2,
                shotNumber = 1,
                title = "Approved Scene 2 Still",
                mediaType = "IMAGE",
                assetUri = img2.absolutePath,
                thumbnailUri = img2.absolutePath,
                providerName = "Approved Local Image",
                prompt = "Village celebration",
                aspectRatio = "16:9",
                resolution = "1280x720",
                durationSeconds = null,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = img2.length()
            )
        )

        var capturedMasterAudioPath: String? = null
        var capturedImageCount = 0

        val testRenderGateway = object : Tier1CinemaRenderGateway {
            override suspend fun renderAndExportMovie(
                job: Phase25ProductionJobEntity,
                scenes: List<Phase25SceneMatrixEntity>,
                verifiedImagePaths: List<String>,
                verifiedClipPaths: List<String>,
                masterAudioWavPath: String?,
                targetTotalSeconds: Int
            ): Tier1RenderStageOutcome {
                capturedMasterAudioPath = masterAudioWavPath
                capturedImageCount = verifiedImagePaths.size
                val outMp4 = File(context.filesDir, "tier1_test_${job.jobId}.mp4")
                writeValidIsoBmffMp4(outMp4)
                assertEquals(null, Media3MovieComposer.verifyGeneratedMp4File(outMp4))
                database.masterRenderJobDao().upsert(
                    com.example.data.local.MasterRenderJobEntity(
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
                    galleryContentUri = "content://media/external/video/media/9012",
                    galleryDetail = "Saved to Movies/BikashAIStudio/${outMp4.name}",
                    detailMessage = "Verified H.264/AAC MP4 rendered from ${verifiedImagePaths.size} images + master stereo WAV."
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
                    androidTtsFallback = createValidWavTestSynthesizer()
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

        val report = orchestrator.runOneClick30SecondTestMovie(
            projectId = projectId,
            movieTitle = "Dawn Over Konark (30s Test Film)"
        )

        assertTrue("Story should be generated: ${report.storyDetail}", report.storyGenerated)
        assertTrue("Screenplay should be generated: ${report.screenplayDetail}", report.screenplayGenerated)
        assertTrue("Storyboard should be generated: ${report.storyboardDetail}", report.storyboardGenerated)
        assertTrue("Approved images should be ready: ${report.imagesDetail}", report.imagesReady)
        assertEquals(2, capturedImageCount)
        assertTrue("Voice audio WAV should be created: ${report.voiceDetail}", report.voiceAudioCreated)
        assertTrue("Music, SFX & Master Mix should be verified: ${report.musicSfxDetail}", report.musicAndSfxVerified)
        assertNotNull("Master stereo WAV should be passed into Step 19 render", capturedMasterAudioPath)
        assertTrue(AudioContainerValidator.inspectFile(File(capturedMasterAudioPath!!)).isValidAudioContainer)
        assertTrue("Video render should complete: ${report.renderDetail}", report.videoRenderCompleted)
        assertTrue("MP4 file must exist and pass ftyp+moov check", report.mp4ExistsAndVerified)
        assertNotNull("ExoPlayer playable URI should be populated", report.exoPlayerPlayableUri)
        assertTrue("Gallery export should succeed", report.galleryExported)
        assertEquals(9, report.passedChecksCount)
        assertTrue("Expected zero blockers, got: ${report.blockers}", report.blockers.isEmpty())

        // Verify Step 20 Final QC passed truthfully
        val step20 = database.phase25StepStateDao().getStepsForJob(report.jobId).first { it.stepNumber == 20 }
        assertEquals(OrchestratorStepStatus.COMPLETED.name, step20.status)
    }

    @Test
    fun oneClick30SecondTestMovie_multiClipMerge_routesToMedia3TransformerWhenVerifiedClipsExist(): Unit = runBlocking {
        val projectId = "proj_t1_merge_${System.nanoTime()}"
        val clip1 = File(context.cacheDir, "clip1_${System.nanoTime()}.mp4").also { writeValidIsoBmffMp4(it) }
        val clip2 = File(context.cacheDir, "clip2_${System.nanoTime()}.mp4").also { writeValidIsoBmffMp4(it) }
        database.videoAssetVaultDao().upsertAsset(
            VideoAssetVaultEntity(
                assetId = "vid_clip_1",
                projectId = projectId,
                sceneNumber = 1,
                jobId = "job_merge_1",
                title = "Scene 1 Clip",
                filePath = clip1.absolutePath,
                providerId = "tier2-worker",
                modelId = "wan2.1",
                generationKind = "TEXT_TO_VIDEO",
                durationSeconds = 15,
                resolution = "1280x720",
                aspectRatio = "16:9",
                fileSizeBytes = clip1.length(),
                compiledPrompt = "Scene 1 wide establishing shot"
            )
        )
        database.videoAssetVaultDao().upsertAsset(
            VideoAssetVaultEntity(
                assetId = "vid_clip_2",
                projectId = projectId,
                sceneNumber = 2,
                jobId = "job_merge_1",
                title = "Scene 2 Clip",
                filePath = clip2.absolutePath,
                providerId = "tier2-worker",
                modelId = "wan2.1",
                generationKind = "TEXT_TO_VIDEO",
                durationSeconds = 15,
                resolution = "1280x720",
                aspectRatio = "16:9",
                fileSizeBytes = clip2.length(),
                compiledPrompt = "Scene 2 dramatic climax shot"
            )
        )

        var capturedRequest: SupremeExportRequest? = null
        val recordingComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                capturedRequest = request
                outputDirectory.mkdirs()
                val out = File(outputDirectory, request.outputFileName)
                writeValidIsoBmffMp4(out)
                return CompositionExecutionResult.Success(
                    outputFile = out,
                    fileSizeBytes = out.length(),
                    durationMs = 30_000L,
                    engineUsed = "Media3 Transformer (Multi-Clip Merge)"
                )
            }
        }
        val recordingGallery = object : GalleryExporter {
            override fun checkStoragePermissionStatus(): StoragePermissionStatus =
                StoragePermissionStatus(
                    sdkInt = 36,
                    usesScopedMediaStore = true,
                    isLegacyPermissionRequired = false,
                    isGranted = true,
                    statusTitle = "Scoped MediaStore Ready",
                    statusDetail = "Android 10+ zero-permission MediaStore export active."
                )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/7788",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio"
                )
        }

        val renderGateway = DefaultTier1CinemaRenderGateway(
            context = context,
            database = database,
            movieComposer = recordingComposer,
            galleryExporter = recordingGallery
        )
        val job = createTestTier1Job("job_merge_1", projectId, "Multi Clip Film", "Action Thriller")

        val masterWav = File(context.cacheDir, "master_${System.nanoTime()}.wav").also {
            val pcm = generateSinePcm16LittleEndian(durationMs = 400, sampleRateHz = 22_050, freqHz = 260.0)
            it.writeBytes(GoogleFirebaseAiAudioAdapter.wrapPcm16BytesAsWav(pcm, sampleRateHz = 22_050))
        }

        val outcome = renderGateway.renderAndExportMovie(
            job = job,
            scenes = emptyList(),
            verifiedImagePaths = emptyList(),
            verifiedClipPaths = listOf(clip1.absolutePath, clip2.absolutePath),
            masterAudioWavPath = masterWav.absolutePath,
            targetTotalSeconds = 30
        )

        assertTrue("Multi-clip merge should succeed: ${outcome.detailMessage}", outcome.success)
        assertEquals("MULTI_CLIP_MEDIA3_MERGE", outcome.renderMode)
        assertEquals(2, capturedRequest?.sceneClips?.size)
        assertEquals(masterWav.absolutePath, capturedRequest?.hindiDialogueSync?.trackUriOrPath)
        assertTrue(outcome.galleryExported)
        clip1.delete()
        clip2.delete()
        masterWav.delete()
    }

    @Test
    fun oneClick30SecondTestMovie_realRuntimeWithoutHardwareAvcEncoder_honestlyReportsBlockerAndNeverFakesMp4(): Unit = runBlocking {
        val projectId = "proj_t1_real_jvm_${System.nanoTime()}"
        val img = createValidPngFile("real_jvm_scene_${System.nanoTime()}.png")
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "real_img_1",
                projectId = projectId,
                sceneId = null,
                sceneNumber = 1,
                shotNumber = 1,
                title = "Real JVM Scene Image",
                mediaType = "IMAGE",
                assetUri = img.absolutePath,
                thumbnailUri = img.absolutePath,
                providerName = "Approved Local Image",
                prompt = "Konark sunrise",
                aspectRatio = "16:9",
                resolution = "1280x720",
                durationSeconds = null,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = img.length()
            )
        )

        // Use REAL unmodified DefaultTier1CinemaRenderGateway + VideoExportService + Media3MovieComposer!
        val realExecutor = Tier1FreeMoviePipelineExecutor(
            context = context,
            database = database,
            voiceGateway = DefaultTier1VoiceStageGateway(
                context = context,
                database = database,
                audioAdapter = GoogleFirebaseAiAudioAdapter(
                    context = context,
                    firebaseAppProvider = { null },
                    androidTtsFallback = createValidWavTestSynthesizer()
                )
            ),
            musicSfxGateway = DefaultTier1MusicSfxMixGateway(context, database),
            renderGateway = DefaultTier1CinemaRenderGateway(context, database)
        )

        val orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow,
            tier1Executor = realExecutor
        )

        val report = orchestrator.runOneClick30SecondTestMovie(
            projectId = projectId,
            movieTitle = "Honest Hardware Codec Check (30s)"
        )

        // Upstream stages genuinely succeed on JVM:
        assertTrue(report.storyGenerated)
        assertTrue(report.screenplayGenerated)
        assertTrue(report.storyboardGenerated)
        assertTrue(report.imagesReady)
        assertTrue(report.voiceAudioCreated)
        assertTrue(report.musicAndSfxVerified)

        // Headless JVM lacks Android hardware video/avc MediaCodec -> MUST NOT fabricate a fake MP4!
        assertFalse("Headless JVM must never claim fake MP4 success", report.mp4ExistsAndVerified)
        assertFalse("Headless JVM must never claim fake video render success", report.videoRenderCompleted)
        assertTrue("Exact blocker must be reported", report.blockers.any { it.contains("Cinema Render", ignoreCase = true) })
        img.delete()
    }

    @Test
    fun phase25ControlCenterScreen_showsVisibleOneClick30SecondTestMovieButton() {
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
                        initialProjectId = "ui_t1_project",
                        useWorkManager = false
                    ) as T
                }
            }
        )[Phase25OrchestratorViewModel::class.java]

        composeRule.setContent {
            MaterialTheme {
                Phase25MovieOrchestratorScreen(
                    projectId = "ui_t1_project",
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("phase25_one_click_30s_test_movie_button").assertIsDisplayed()
        composeRule.onNodeWithTag("phase25_free_on_device_mode_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("phase25_free_on_device_mode_chip").performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.uiState.value.freeOnDeviceMode)
    }

    // ---- Test Helpers (real valid WAV/PNG/ISO-BMFF container bytes) ----

    private fun createTestTier1Job(
        jobId: String,
        projectId: String,
        movieTitle: String,
        genre: String
    ): Phase25ProductionJobEntity = Phase25ProductionJobEntity(
        jobId = jobId,
        projectId = projectId,
        idempotencyKey = "$jobId-key",
        movieTitle = movieTitle,
        genre = genre,
        language = "Hindi",
        targetDurationMinutes = 1,
        storyConcept = "Original 30s Tier 1 test concept",
        visualStyle = "Golden Hour Realism",
        cinematicQuality = "720p Draft Preview (24fps)",
        aspectRatio = "16:9",
        targetFps = 24,
        heroProfileJson = "{}",
        heroineProfileJson = "{}",
        villainProfileJson = "{}",
        characterRefUrisJson = "[]",
        overallStatus = OrchestratorStepStatus.RUNNING.name,
        isPaused = false,
        isCancelled = false,
        currentStepNumber = 1,
        approvedBudgetUsd = 0.0,
        verifiedEstimatedCostUsd = 0.0,
        actualRecordedCostUsd = 0.0,
        paidServicesApproved = false,
        activeWorkRequestId = null,
        lastError = null
    )

    private fun createValidWavTestSynthesizer(): SpeechSynthesizerDelegate = object : SpeechSynthesizerDelegate {
        override suspend fun synthesizeLineToWav(
            context: Context,
            text: String,
            language: String,
            pitch: Float,
            speakingSpeed: Float,
            outputFile: File
        ): SpeechSynthesisOutcome {
            val pcm = generateSinePcm16LittleEndian(durationMs = 800, sampleRateHz = 22_050, freqHz = 360.0)
            val wav = GoogleFirebaseAiAudioAdapter.wrapPcm16BytesAsWav(pcm, sampleRateHz = 22_050, channels = 1)
            outputFile.parentFile?.mkdirs()
            outputFile.writeBytes(wav)
            return SpeechSynthesisOutcome(
                success = true,
                outputFilePath = outputFile.absolutePath,
                durationMs = 800L,
                providerId = "android-tts-local",
                detailMessage = "Synthesized real PCM16 WAV speech"
            )
        }
    }

    private fun generateSinePcm16LittleEndian(durationMs: Int, sampleRateHz: Int, freqHz: Double): ByteArray {
        val sampleCount = (sampleRateHz * durationMs) / 1000
        val buf = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val angle = 2.0 * PI * freqHz * i / sampleRateHz
            val sample = (sin(angle) * 12_000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buf.putShort(sample.toShort())
        }
        return buf.array()
    }

    private fun createValidPngFile(name: String): File {
        val file = File(context.cacheDir, name)
        // Minimal valid 1x1 RGB PNG signature + IHDR + IDAT + IEND bytes (>= 67 bytes)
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
        // Valid ISO-BMFF MP4 container atoms: ftyp + moov + mdat (> 256 bytes)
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
        mdat[3] = 0x00
        mdat[2] = 0x01
        mdat[4] = 'm'.code.toByte()
        mdat[5] = 'd'.code.toByte()
        mdat[6] = 'a'.code.toByte()
        mdat[7] = 't'.code.toByte()
        file.parentFile?.mkdirs()
        file.writeBytes(ftyp + moov + mdat)
    }
}
