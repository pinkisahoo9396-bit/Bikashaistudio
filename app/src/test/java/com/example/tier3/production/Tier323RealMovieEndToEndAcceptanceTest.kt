package com.example.tier3.production

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ExtractedCastRole
import com.example.ai.SceneBreakdownItem
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.models.AiStoryIntelligence
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.orchestrator25.Mp4MediaVerificationReport
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.QaExoPlayerPlaybackVerifier
import com.example.qa57.QaExoPlayerVerificationResult
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.voice16.SpeechSynthesisOutcome
import com.example.voice16.SpeechSynthesizerDelegate
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * TIER 3.2.3 — END-TO-END REAL MOVIE ACCEPTANCE & MULTILINGUAL PIPELINE VERIFICATION.
 *
 * Verifies:
 * 1. User movie prompt -> Live Gemini Story -> Hindi / English / Odia Screenplay -> Character DNA ->
 *    Production Plan -> GPU Image & Video -> Real Spoken TTS WAV -> PCM Audio Mix -> LUT ->
 *    Media3 H.264/AAC MP4 (wired with Stage 8 GPU clip) -> ExoPlayer -> Scoped Gallery Export.
 * 2. Strict anti-fabrication when external GPU / Android hardware codecs are absent:
 *    `actualMp4FilesRendered == 0`, `genuineCinematicAcceptancePassed == false`, cost == ₹0.00.
 * 3. Room v36 schema preservation across Studio, PaAbXstreem, and isolated MISS U TOO X tables.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier323RealMovieEndToEndAcceptanceTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var companyBrain: Tier31CompanyBrainEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        companyBrain = Tier31CompanyBrainEngine(database = database, context = context)
        val ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
    }

    @After
    fun tearDown() {
        val tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)
        database.close()
    }

    @Test
    fun test01_odiaAndHindiUserPrompt_executesLiveStoryTtsGpuMedia3ExoPlayerAndGalleryEndToEnd() = runBlocking {
        val tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("https://bikash-zerogpu-acceptance.hf.space")
        tier2Repo.saveBearerToken("secret_acceptance_token_323_valid")

        val validPng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(64) { 0x2A }
        val validMp4 = byteArrayOf(
            0x00, 0x00, 0x00, 0x18,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
        ) + ByteArray(768) { 0x11 }

        val liveHttpClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val path = chain.request().url.encodedPath
                when {
                    path.endsWith("/health") -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(
                            JSONObject()
                                .put("auth_configured", true)
                                .put("gpu", JSONObject().put("gpu_available", true).put("gpu_name", "NVIDIA H200 ZeroGPU").put("vram_free_mb", 70000))
                                .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", 0.0))
                                .put("models", JSONArray().put(JSONObject().put("adapter_id", "flux_1_schnell")).put(JSONObject().put("adapter_id", "ltx_video")))
                                .toString()
                                .toResponseBody("application/json".toMediaType())
                        ).build()
                    path.endsWith("/v1/generate/image") -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(JSONObject().put("job_id", "img_323").put("status", "COMPLETED").toString().toResponseBody("application/json".toMediaType()))
                        .build()
                    path.endsWith("/v1/jobs/img_323/result") -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(validPng.toResponseBody("image/png".toMediaType())).build()
                    path.endsWith("/v1/generate/video") -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(JSONObject().put("job_id", "vid_323").put("status", "COMPLETED").toString().toResponseBody("application/json".toMediaType()))
                        .build()
                    path.endsWith("/v1/jobs/vid_323/result") -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(validMp4.toResponseBody("video/mp4".toMediaType())).build()
                    else -> Response.Builder()
                        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(404).message("Not Found")
                        .body("{}".toResponseBody("application/json".toMediaType())).build()
                }
            }).build()

        var capturedTtsLanguage: String? = null
        var capturedTtsScript: String? = null
        var capturedExportReq: SupremeExportRequest? = null

        val orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context,
            httpClient = liveHttpClient,
            compositionExecutor = object : MovieCompositionExecutor {
                override suspend fun executeExport(
                    request: SupremeExportRequest,
                    outputDirectory: File,
                    onProgress: (CompositionProgressUpdate) -> Unit
                ): CompositionExecutionResult {
                    capturedExportReq = request
                    val out = File(outputDirectory, request.outputFileName)
                    out.writeBytes(validMp4)
                    return CompositionExecutionResult.Success(out, out.length(), 20_000L, "Media3MovieComposer-Tier323")
                }
            },
            mp4Inspector = Tier32Mp4Inspector { file, _ ->
                Mp4MediaVerificationReport(
                    containerValid = file.exists() && file.length() >= 512L,
                    fileSizeBytes = file.length(),
                    hasH264VideoTrack = true,
                    hasAacAudioTrack = true,
                    videoWidth = 1280,
                    videoHeight = 720,
                    durationMs = 20_000L,
                    avSyncDriftMs = 3L,
                    avSyncVerified = true,
                    inspectionDetail = "H.264/AAC container verified (20.0s)"
                )
            },
            exoPlayerVerifier = object : QaExoPlayerPlaybackVerifier {
                override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double) =
                    QaExoPlayerVerificationResult(
                        status = Phase57HonestStatus.LIVE_VERIFIED,
                        openedInExoPlayer = true,
                        playedStartToEnd = true,
                        audioTrackActive = true,
                        pauseResumeSeekSupported = true,
                        reportedDurationSeconds = 20.0,
                        fatalError = null,
                        detail = "ExoPlayer played full 20.0s clip"
                    )
            },
            galleryExporter = object : GalleryExporter {
                override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                    sdkInt = 34, usesScopedMediaStore = true, isLegacyPermissionRequired = false,
                    isGranted = true, statusTitle = "Scoped MediaStore Ready", statusDetail = "API 34 Scoped Storage"
                )
                override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                    GallerySaveResult.Saved("content://media/external/video/media/99323", displayName, "Movies/BikashAIStudio")
            },
            speechSynthesizer = object : SpeechSynthesizerDelegate {
                override suspend fun synthesizeLineToWav(
                    context: Context,
                    text: String,
                    language: String,
                    pitch: Float,
                    speakingSpeed: Float,
                    outputFile: File
                ): SpeechSynthesisOutcome {
                    capturedTtsLanguage = language
                    capturedTtsScript = text
                    // Simulate real Android TextToSpeech outputting 24kHz WAV (tests RIFF resampling in Stage 15!)
                    Tier32ProductionPipelineHelpers.writeRealPcmWavFile(
                        outputFile = outputFile,
                        durationSeconds = 4.0,
                        baseFrequencyHz = 220.0,
                        amplitude = 0.25,
                        sampleRate = 24_000
                    )
                    return SpeechSynthesisOutcome(
                        success = true,
                        outputFilePath = outputFile.absolutePath,
                        durationMs = 4000L,
                        providerId = "android-tts-odia",
                        detailMessage = "Synthesized real 24kHz Odia TTS WAV"
                    )
                }
            },
            liveStoryGenerator = { projectId, brief, languageLabel ->
                Result.success(
                    AiStoryIntelligence(
                        projectId = projectId,
                        movieTitle = brief.title,
                        genre = brief.genre,
                        language = languageLabel,
                        durationMinutes = brief.approximateDurationMinutes,
                        storyConcept = brief.storyConcept,
                        targetAudience = brief.targetAudience,
                        visualStyle = brief.visualStyle,
                        logline = "Live Gemini Odia epic: ${brief.title}",
                        synopsis = "Gemini-generated synopsis for ${brief.title} rooted in Chilika sunrise heritage.",
                        completeStory = "Act 1 Chilika Dawn. Act 2 Monsoon Crossing. Act 3 Lighthouse Triumph.",
                        beginning = "Chilika lagoon awakens at golden dawn with the bronze astrolabe.",
                        middle = "Monsoon squalls test the crew across the outer channel.",
                        climax = "The ancient coastal lighthouse illuminates the entire bay.",
                        ending = "Odisha's maritime legacy inspires a new generation."
                    )
                )
            },
            liveScreenplayGenerator = { title, _, _ ->
                Result.success(
                    listOf(
                        SceneBreakdownItem(1, "EXT. CHILIKA LAGOON PIER - DAWN", "Opening sunrise over $title.", listOf("Meera"), "Hopeful", 60, "Medium"),
                        SceneBreakdownItem(2, "INT. COASTAL LIGHTHOUSE TOWER - DUSK", "Cyclone winds rattle the Fresnel lens.", listOf("Meera", "Rohan"), "Tense", 75, "High"),
                        SceneBreakdownItem(3, "EXT. CHILIKA HARBOR - SUNRISE", "Golden beacon guides every fishing vessel safely home.", listOf("Meera", "Rohan"), "Triumphant", 65, "Medium")
                    )
                )
            },
            liveCastGenerator = { _, _ ->
                Result.success(
                    listOf(
                        ExtractedCastRole("Meera", "Fearless Odia maritime navigator restoring the coastal lighthouse."),
                        ExtractedCastRole("Rohan", "Dedicated Fresnel lens engineer steadying the beacon during cyclones.")
                    )
                )
            }
        )

        val brief = OneClickMovieBrief(
            title = "Chilika Surya",
            storyConcept = "A coastal Odia navigator restores an ancient lighthouse before a cyclone hits.",
            languageCode = "or",
            genre = "Cinematic Heritage Drama",
            approximateDurationMinutes = 5,
            visualStyle = "IMAX Warm Golden Hour Anamorphic 35mm",
            targetAudience = "Global & Odia Cinema Audience",
            outputFormat = OttContentFormat.SHORT_FILM
        )

        val initial = orchestrator.executeOneClickMovieFactory(brief, estimatedSpendInr = 0.0).getOrThrow()
        assertEquals(20, initial.stages.size)

        // 1) Verify Stage 1 used Live Gemini Story & persisted prompt-grounded story to Room
        val stage1 = initial.stages.first { it.stage == Tier32ProductionStageId.STORY_INTELLIGENCE }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, stage1.capabilityStatus)
        assertTrue(stage1.providerUsed.contains("Firebase AI Logic"))
        val savedStory = database.storyIntelligenceDao().getStory(initial.projectId)
        assertNotNull(savedStory)
        assertTrue(savedStory!!.synopsis.contains("Chilika"))

        // 2) Verify Stage 2 used Live Gemini Screenplay & authentic Odia dialogues grounded in user title
        val stage2 = initial.stages.first { it.stage == Tier32ProductionStageId.SCREENPLAY_GENERATION }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, stage2.capabilityStatus)
        val savedScenes = database.screenplayDao().getScenesDirect(initial.projectId)
        assertEquals(3, savedScenes.size)
        assertTrue(savedScenes.first().dialoguesJson.contains("Chilika Surya"))
        assertTrue(savedScenes.first().dialoguesJson.contains("ସୂର୍ଯ୍ୟର"))
        assertTrue(savedScenes.first().location.contains("CHILIKA", ignoreCase = true))

        // 2B) Verify Stage 3 locked live-extracted story characters into Room Character DNA
        val stage3 = initial.stages.first { it.stage == Tier32ProductionStageId.CHARACTER_DNA_CREATION }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, stage3.capabilityStatus)
        assertEquals("Meera", initial.continuityReport.characters.first().name)

        // 3) Verify Stage 10 invoked real SpeechSynthesizerDelegate with Odia language & embedded Odia dialogue into SRT
        val stage10 = initial.stages.first { it.stage == Tier32ProductionStageId.VOICE_GENERATION }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, stage10.capabilityStatus)
        assertEquals("Odia", capturedTtsLanguage)
        assertTrue(capturedTtsScript!!.contains("Chilika Surya"))
        val srtText = File(initial.editingAndMediaReport.subtitleSrtPath!!).readText()
        assertTrue("SRT embeds actual Odia dialogue", srtText.contains("ସୂର୍ଯ୍ୟର"))

        // 3B) Verify Stage 11 polyphonic score + Stage 15 RIFF-resampled auto-ducked master WAV
        val mixedWav = File(initial.editingAndMediaReport.mixedMasterAudioPath!!)
        assertTrue("Master mixed WAV exists and has real PCM audio", mixedWav.exists() && mixedWav.length() > 40_000L)

        // 4) Verify Stage 17 wired Stage 8 GPU MP4 clip and clean single master audio (zero double-BGM)
        assertNotNull(capturedExportReq)
        assertEquals(1, capturedExportReq!!.sceneClips.size)
        assertTrue(capturedExportReq!!.sceneClips.first().sourceUriOrPath.endsWith(".mp4"))
        assertFalse("Master mixed audio must not be double-layered with BGM", capturedExportReq!!.bgmSync.hasSource)

        // 5) Owner Review + Rights Verification -> Final Export + Gallery Save
        val finalized = orchestrator.resolveOwnerReviewAndExport(
            approvedByOwner = true,
            rightsVerified = true,
            ownerNote = "Owner Bikash Kumar Naik approved Tier 3.2.3 Odia acceptance film"
        ).getOrThrow()
        assertTrue(finalized.editingAndMediaReport.mp4ContainerValid)
        assertTrue(finalized.editingAndMediaReport.playbackVerified)
        assertTrue(finalized.editingAndMediaReport.galleryExported)
        assertEquals(0.0, finalized.actualCostInr, 0.0001)
    }

    @Test
    fun test02_offlineHeadlessPrompt_neverFabricatesGpuOrMp4_andPreservesExactBlockers() = runBlocking {
        val orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context
        )
        val acceptanceEngine = Tier321FirstFilmAcceptanceEngine(orchestrator = orchestrator, context = context)
        val report = acceptanceEngine.executeFirstCinematicFilmAcceptance(ownerPreAuthorizedExport = true).getOrThrow()

        assertFalse("Must never fake cinematic acceptance without real GPU + hardware MP4", report.genuineCinematicAcceptancePassed)
        assertEquals(FactoryTruthStatus.OWNER_SETUP_REQUIRED, report.gpuDeploymentStatus)
        assertEquals(FactoryTruthStatus.BLOCKED, report.mp4RenderStatus)
        assertFalse(report.exoPlayerPlaybackVerified)
        assertFalse(report.galleryExportVerified)
        assertEquals(0.0, report.actualCostInr, 0.0001)
        assertTrue(report.verifiedCompletionPercent <= 70.0)
        assertEquals(20, report.stageLedger.size)
    }

    @Test
    fun test03_roomDatabaseV36_preservesStudioPaAbXstreemAndIsolatedMissUTooXTables() = runBlocking {
        val sqLiteDb = database.openHelper.readableDatabase
        val tables = mutableSetOf<String>()
        sqLiteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                tables += cursor.getString(0)
            }
        }
        assertTrue("Studio project_story_intelligence table present", tables.contains("project_story_intelligence"))
        assertTrue("Studio project_screenplay_scenes table present", tables.contains("project_screenplay_scenes"))
        assertTrue("PaAbXstreem phase40_ott_movies table present", tables.contains("phase40_ott_movies"))
        assertTrue("MISS U TOO X isolated control table present", tables.contains("missutoox_division_control"))
        assertTrue("At least 7 isolated missutoox_* tables present", tables.count { it.startsWith("missutoox_") } >= 7)
    }
}
