package com.example.tier3.production

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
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
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.theme.DarkCinematicTheme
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

/**
 * TIER 3.2 — ONE-CLICK SUPREME FULL MOVIE FACTORY ACCEPTANCE TESTS (ALL 11 PART 9 AREAS).
 *
 * 1. One-click movie project creation with all 8 owner inputs + Automated Production Plan
 * 2. Complete 20-stage sequential pipeline orchestration & Room persistence
 * 3. Department handoffs (19 sequential StageHandoffRecords + Company Brain messages)
 * 4. Character DNA persistence + 8-pillar measurable consistency & violation detection
 * 5. 20-stage DAG task dependencies + Company Brain orchestrated tasks
 * 6. Provider availability & health-gated GPU inference (rejects offline/paid/corrupt binaries)
 * 7. Failure recovery & artifact preservation + real PCM Audio Mixing & Color Grading LUT
 * 8. Render job management & automatic retry recovery
 * 9. MP4 validation, ExoPlayer playback, Gallery export, 9-check QC rework routing & Final Rule
 * 10. Owner approval & rights gate + ₹0.00 cap + Emergency Stop enforcement
 * 11. Integrated 12-Section Production Control Center Compose UI flow
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier32OneClickMovieOrchestratorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
    private lateinit var companyBrain: Tier31CompanyBrainEngine
    private lateinit var tier2Repo: Tier2FirestoreJobQueueRepository
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "tier32_productions").deleteRecursively()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        File(context.filesDir, "tier2_outputs").deleteRecursively()

        tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)

        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        empireEngine = Phase41EmpireOsEngine(database = database, ceoEngine = ceoEngine, ottEngine = ottEngine, context = context)
        companyBrain = Tier31CompanyBrainEngine(database = database, context = context)
    }

    @After
    fun tearDown() {
        viewModelStore?.clear()
        viewModelStore = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun test01_liveCapabilityDetectionAndProviderVerification_distinguishesStatusesHonestly_andBlocksPaidSpend() = runBlocking {
        val detector = Tier32LiveCapabilityDetector(context = context, database = database)
        val (caps, providers) = detector.detectAllTwelveCapabilities(allowLiveNetworkProbe = false)

        assertEquals(12, caps.size)
        assertEquals(LiveCapabilityId.entries.toSet(), caps.map { it.capability }.toSet())
        assertEquals(8, FactoryTruthStatus.entries.size)
        assertEquals(12, ProductionControlCenterSection.entries.size)

        val byId = caps.associateBy { it.capability }
        assertEquals(LiveCapabilityStatus.AVAILABLE, byId[LiveCapabilityId.STORY_GENERATION]?.status)
        assertEquals(LiveCapabilityStatus.AVAILABLE, byId[LiveCapabilityId.CHARACTER_DNA]?.status)
        assertEquals(LiveCapabilityStatus.AVAILABLE, byId[LiveCapabilityId.EDITING]?.status)
        assertEquals(LiveCapabilityStatus.BLOCKED, byId[LiveCapabilityId.VIDEO_GENERATION]?.status)
        assertEquals(LiveCapabilityStatus.BLOCKED, byId[LiveCapabilityId.LIP_SYNC]?.status)
        assertEquals(LiveCapabilityStatus.BLOCKED, byId[LiveCapabilityId.H264_AAC_RENDERING]?.status)
        assertEquals(LiveCapabilityStatus.BLOCKED, byId[LiveCapabilityId.MP4_PLAYBACK]?.status)
        assertTrue(providers.any { it.providerId == "tier2_free_cloud_gpu_worker" && it.status == LiveCapabilityStatus.BLOCKED })

        tier2Repo.saveWorkerEndpoint("https://bikash-worker.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken("bk_t2_test_provider_token_123456")
        var spentInr = 0.0
        val probeClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val json = JSONObject()
                    .put("auth_configured", true)
                    .put("gpu", JSONObject().put("gpu_available", true).put("gpu_name", "NVIDIA H200 ZeroGPU").put("vram_free_mb", 70000))
                    .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", spentInr))
                    .put("models", JSONArray().put(JSONObject().put("adapter_id", "flux_1_schnell")))
                    .toString()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody("application/json".toMediaType()))
                    .build()
            }).build()

        val liveDetector = Tier32LiveCapabilityDetector(context = context, database = database, httpClient = probeClient)
        val t2 = liveDetector.verifyProvidersIndependently(allowLiveNetworkProbe = true)
            .first { it.providerId == "tier2_free_cloud_gpu_worker" }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, t2.status)
        assertTrue(t2.authenticated && t2.responseFormatVerified)

        spentInr = 5.0
        val budgetBlocked = liveDetector.verifyProvidersIndependently(allowLiveNetworkProbe = true)
            .first { it.providerId == "tier2_free_cloud_gpu_worker" }
        assertEquals(LiveCapabilityStatus.BLOCKED, budgetBlocked.status)
        assertTrue(budgetBlocked.detail.contains("paid spend", ignoreCase = true))
    }

    @Test
    fun test02_oneClickBrief_20StageDagPipeline_departmentHandoffs_audioMixing_colorLut_and9CheckQc() = runBlocking {
        // Verify strict topological DAG ordering across all 20 stages
        val seen = mutableSetOf<Tier32ProductionStageId>()
        Tier32ProductionStageId.entries.forEach { stage ->
            stage.dependencies.forEach { dep ->
                assertTrue("Stage ${stage.name} dependency ${dep.name} must precede it", dep in seen)
            }
            seen += stage
        }
        assertEquals(20, seen.size)

        val brief = OneClickMovieBrief(
            title = "Adya: Solar Horizon",
            storyConcept = "A heritage guardian restores an ancient solar beacon before a coastal cyclone.",
            languageCode = "hi",
            genre = "Mythic Sci-Fi Drama",
            approximateDurationMinutes = 110,
            visualStyle = "IMAX Anamorphic 35mm Warm Golden Hour",
            targetAudience = "Global Family Cinema",
            outputFormat = OttContentFormat.FEATURE_FILM
        )

        val orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context
        )
        val report = orchestrator.executeOneClickMovieFactory(brief).getOrThrow()

        // Part 1: Brief & Automated Production Plan verified
        assertEquals(brief.title, report.productionPlan.brief.title)
        assertEquals(110, report.productionPlan.brief.approximateDurationMinutes)
        assertEquals(0.0, report.productionPlan.budgetAllocationInr, 0.0001)
        assertEquals(20, report.productionPlan.stageSequence.size)

        // Part 2: Complete 20 stages + 19 sequential Department Handoffs + 20 Company Brain Tasks
        assertEquals(20, report.stages.size)
        assertEquals(19, report.stageHandoffs.size)
        assertTrue(report.stages.all { !it.orchestratedTaskId.isNullOrBlank() })
        assertTrue(report.stageHandoffs.all { !it.brainMessageId.isNullOrBlank() })

        // Zero-cost & strict Final Rule honesty
        assertEquals(0.0, report.actualCostInr, 0.0001)
        assertFalse(report.paidBillingActivated)
        assertEquals(0, report.actualGpuJobsCompleted)
        assertEquals(0, report.actualMp4FilesRendered)
        assertFalse(report.completeMovieGenerated)

        // Room persistence verified
        assertNotNull(database.storyIntelligenceDao().getStory(report.projectId))
        assertEquals(2, database.characterDnaDao().getCharactersDirect(report.projectId).size)
        assertEquals(6, database.storyboardDao().getShotsDirect(report.projectId).size)

        // Stage 10, 11, 15, 16 real files on disk: Dialogue WAV, BGM WAV, SFX Foley WAV, Mixed Master WAV, Color LUT, SRT
        val dialogueWav = File(report.editingAndMediaReport.audioTrackPath!!)
        val bgmWav = File(report.editingAndMediaReport.bgmTrackPath!!)
        val sfxWav = File(report.editingAndMediaReport.sfxTrackPath!!)
        val mixedWav = File(report.editingAndMediaReport.mixedMasterAudioPath!!)
        val colorLut = File(report.editingAndMediaReport.colorGradingLutPath!!)
        val srtFile = File(report.editingAndMediaReport.subtitleSrtPath!!)
        assertTrue(dialogueWav.exists() && dialogueWav.length() > 1024L)
        assertTrue(bgmWav.exists() && bgmWav.length() > 1024L)
        assertTrue(sfxWav.exists() && sfxWav.length() > 1024L)
        assertNotNull(report.editingAndMediaReport.sfxTrackSha256)
        assertTrue(mixedWav.exists() && mixedWav.length() > 1024L)
        assertTrue(colorLut.exists() && colorLut.readText().contains(brief.visualStyle))
        assertTrue(srtFile.exists() && srtFile.readText().contains("00:00:00,000 --> 00:00:04,000"))

        val sfxHeader = sfxWav.readBytes().copyOfRange(0, 12)
        assertEquals("RIFF", String(sfxHeader.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(sfxHeader.copyOfRange(8, 12), Charsets.US_ASCII))

        val mixedHeader = mixedWav.readBytes().copyOfRange(0, 12)
        assertEquals("RIFF", String(mixedHeader.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(mixedHeader.copyOfRange(8, 12), Charsets.US_ASCII))

        // Part 8: Exact 9 Quality Control checks & rework ticket routing in Room
        assertEquals(9, report.qualityReport.totalChecks)
        assertTrue(report.qualityReport.reworkTickets.isNotEmpty())
        assertTrue(database.phase42AutonomousWorkItemDao().getAll().any { it.workId.startsWith("rw32_") })

        // Honest measurable consistency score <= 75% without real GPU face reference images
        assertFalse(report.continuityReport.visualReferenceVerified)
        assertEquals(75.0, report.continuityReport.measurableConsistencyScorePercent, 0.01)

        // Final Movie Library entry created with honest completeMovieGenerated=false
        val snap = orchestrator.inspectCommandCenterSnapshot(allowLiveNetworkProbe = false)
        assertEquals(1, snap.movieLibrary.size)
        assertFalse(snap.movieLibrary.first().completeMovieGenerated)
        assertTrue(snap.verifiedProductionCompletionPercent <= 70.0)
    }

    @Test
    fun test03_eightPillarCharacterAndSceneContinuity_measuresHonestScore_andDetectsViolations() {
        val validChars = listOf(
            CharacterContinuityLock(
                characterId = "c1",
                name = "Adya",
                appearanceSignature = "Warm eyes, braided hair",
                voiceProfileId = "voice_adya",
                costumeSpec = "Indigo coat",
                ageRepresentation = "Late 20s",
                personality = "Visionary guardian",
                expressionsRange = listOf("Calm", "Determined"),
                faceReferenceImagePath = null,
                signatureProps = listOf("Compass"),
                continuityHash = "h1"
            )
        )
        val validScenes = listOf(
            SceneContinuitySpec(1, "Dawn", "Konark Cliff", "3200K Golden", "35mm Dolly", listOf("c1"), listOf("Compass"), "Opening beat", 2, true, "OK"),
            SceneContinuitySpec(2, "Trial", "Observatory", "Amber Rim", "50mm Arc", listOf("c1"), listOf("Compass"), "Conflict beat", 2, true, "OK")
        )
        val metaOnlyReport = Tier32ProductionPipelineHelpers.evaluateContinuity(validChars, validScenes)
        assertTrue(metaOnlyReport.allEightPillarsPreserved)
        assertFalse(metaOnlyReport.visualReferenceVerified)
        assertEquals(75.0, metaOnlyReport.measurableConsistencyScorePercent, 0.01)
        assertTrue(metaOnlyReport.honestConsistencyDisclaimer.contains("HONEST DISCLAIMER"))

        // With real visual reference file on disk -> measurable score upgrades to 100.0%
        val refImg = File(context.filesDir, "tier32_productions/ref_adya.png").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(64) { 0x42 })
        }
        val withVisualRef = Tier32ProductionPipelineHelpers.evaluateContinuity(
            validChars.map { it.copy(faceReferenceImagePath = refImg.absolutePath) },
            validScenes
        )
        assertTrue(withVisualRef.visualReferenceVerified)
        assertEquals(100.0, withVisualRef.measurableConsistencyScorePercent, 0.01)

        // Break costume, age, personality, expressions, lighting & scene order -> MUST detect violations
        val brokenChars = listOf(
            CharacterContinuityLock("c1", "Adya", "Warm eyes", "voice_adya", "", "", "", emptyList(), null, emptyList(), "h1")
        )
        val brokenScenes = listOf(
            SceneContinuitySpec(2, "OutOfOrder", "Konark Cliff", "", "35mm", listOf("unknown_char"), emptyList(), "Beat", 1, false, "Drift")
        )
        val failReport = Tier32ProductionPipelineHelpers.evaluateContinuity(brokenChars, brokenScenes)
        assertFalse(failReport.allEightPillarsPreserved)
        assertFalse(failReport.costumeLocked)
        assertFalse(failReport.ageRepresentationLocked)
        assertFalse(failReport.personalityLocked)
        assertFalse(failReport.expressionsLocked)
        assertFalse(failReport.sceneContinuityLocked)
        assertTrue(failReport.violations.size >= 6)
    }

    @Test
    fun test04_healthGatedCloudGpuGeneration_validatesPngAndMp4Binaries_rejectsCorruptAndUnhealthyWorkers() = runBlocking {
        tier2Repo.saveWorkerEndpoint("https://bikash-worker.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken("bk_t2_gpu_scene_token_9876543210")

        val validPng = ByteArray(64).apply {
            this[0] = 0x89.toByte(); this[1] = 0x50.toByte(); this[2] = 0x4E.toByte(); this[3] = 0x47.toByte()
        }
        val validMp4 = ByteArray(640).apply {
            this[4] = 'f'.code.toByte(); this[5] = 't'.code.toByte(); this[6] = 'y'.code.toByte(); this[7] = 'p'.code.toByte()
        }
        var healthGpuAvailable = true
        var corruptVideo = false

        val gpuClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val path = chain.request().url.encodedPath
                when {
                    path.endsWith("/health") -> {
                        val h = JSONObject()
                            .put("auth_configured", true)
                            .put("gpu", JSONObject().put("gpu_available", healthGpuAvailable).put("gpu_name", "NVIDIA H200 ZeroGPU").put("vram_free_mb", 70000))
                            .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", 0.0))
                            .toString()
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(h.toResponseBody("application/json".toMediaType())).build()
                    }
                    path.endsWith("/v1/generate/image") -> {
                        val j = JSONObject().put("job_id", "img_01").put("task_type", "IMAGE").put("model_id", "flux_1_schnell").put("status", "COMPLETED").toString()
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(j.toResponseBody("application/json".toMediaType())).build()
                    }
                    path.endsWith("/v1/jobs/img_01/result") -> {
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(validPng.toResponseBody("image/png".toMediaType())).build()
                    }
                    path.endsWith("/v1/generate/video") -> {
                        val j = JSONObject().put("job_id", "vid_01").put("task_type", "VIDEO").put("model_id", "ltx_video").put("status", "COMPLETED").toString()
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(j.toResponseBody("application/json".toMediaType())).build()
                    }
                    path.endsWith("/v1/jobs/vid_01/result") -> {
                        val bytes = if (corruptVideo) "CORRUPT_VIDEO".toByteArray() else validMp4
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(bytes.toResponseBody("video/mp4".toMediaType())).build()
                    }
                    else -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(404).message("NF")
                        .body("{}".toResponseBody("application/json".toMediaType())).build()
                }
            }).build()

        val orch = Tier32OneClickMovieOrchestrator(
            database = database, companyBrain = companyBrain, ottEngine = ottEngine, context = context, httpClient = gpuClient
        )

        // 1) Healthy GPU worker + valid FLUX PNG & LTX MP4 -> 2 GPU jobs verified + Character visual ref verified!
        val okReport = orch.executeOneClickMovieProduction("GPU Validated Film").getOrThrow()
        assertEquals(2, okReport.actualGpuJobsCompleted)
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, okReport.stages.first { it.stage == Tier32ProductionStageId.VISUAL_ASSET_GENERATION }.capabilityStatus)
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, okReport.stages.first { it.stage == Tier32ProductionStageId.VIDEO_GENERATION }.capabilityStatus)
        assertTrue(okReport.continuityReport.visualReferenceVerified)
        assertEquals(100.0, okReport.continuityReport.measurableConsistencyScorePercent, 0.01)

        // 2) Corrupt video payload -> rejected honestly even after retries
        corruptVideo = true
        val corruptReport = orch.executeOneClickMovieProduction("Corrupt Video Rejection Test").getOrThrow()
        assertEquals(1, corruptReport.actualGpuJobsCompleted)
        assertEquals(StageExecutionOutcome.BLOCKED_ESCALATED, corruptReport.stages.first { it.stage == Tier32ProductionStageId.VIDEO_GENERATION }.outcome)

        // 3) Unhealthy GPU worker (gpu_available=false in /health) -> blocks BOTH GPU stages safely before submission!
        healthGpuAvailable = false
        corruptVideo = false
        val unhealthyReport = orch.executeOneClickMovieProduction("Unhealthy GPU Blocked Test").getOrThrow()
        assertEquals(0, unhealthyReport.actualGpuJobsCompleted)
        assertEquals(StageExecutionOutcome.BLOCKED_ESCALATED, unhealthyReport.stages.first { it.stage == Tier32ProductionStageId.VISUAL_ASSET_GENERATION }.outcome)
        assertEquals(StageExecutionOutcome.BLOCKED_ESCALATED, unhealthyReport.stages.first { it.stage == Tier32ProductionStageId.VIDEO_GENERATION }.outcome)
    }

    @Test
    fun test05_renderRetryRecovery_mp4Validation_playback_galleryExport_ownerGate_andStrictFinalRule() = runBlocking {
        var renderCalls = 0
        val retryExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                renderCalls++
                if (renderCalls == 1) {
                    return CompositionExecutionResult.Failure("TRANSIENT_CODEC_BUSY", "Codec busy on attempt 1")
                }
                val out = File(outputDirectory, request.outputFileName)
                val mp4Bytes = ByteArray(1024).apply {
                    this[4] = 'f'.code.toByte(); this[5] = 't'.code.toByte(); this[6] = 'y'.code.toByte(); this[7] = 'p'.code.toByte()
                    this[8] = 'i'.code.toByte(); this[9] = 's'.code.toByte(); this[10] = 'o'.code.toByte(); this[11] = 'm'.code.toByte()
                }
                out.writeBytes(mp4Bytes)
                return CompositionExecutionResult.Success(out, out.length(), 12_000L, "Media3MovieComposer-TestHarness")
            }
        }
        val validMp4Inspector = Tier32Mp4Inspector { file, _ ->
            Mp4MediaVerificationReport(
                containerValid = file.exists() && file.length() >= 512L,
                fileSizeBytes = file.length(),
                hasH264VideoTrack = true,
                hasAacAudioTrack = true,
                videoWidth = 1280,
                videoHeight = 720,
                durationMs = 12_000L,
                avSyncDriftMs = 8L,
                avSyncVerified = true,
                inspectionDetail = "Verified H.264/AAC ISO-BMFF MP4"
            )
        }
        val playbackHarness = object : QaExoPlayerPlaybackVerifier {
            override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double) =
                QaExoPlayerVerificationResult(
                    status = Phase57HonestStatus.LIVE_VERIFIED,
                    openedInExoPlayer = true,
                    playedStartToEnd = true,
                    audioTrackActive = true,
                    pauseResumeSeekSupported = true,
                    reportedDurationSeconds = 12.0,
                    fatalError = null,
                    detail = "ExoPlayer verified H.264/AAC start-to-end"
                )
        }
        val galleryHarness = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                sdkInt = 34, usesScopedMediaStore = true, isLegacyPermissionRequired = false,
                isGranted = true, statusTitle = "Scoped MediaStore Ready", statusDetail = "Zero permissions required"
            )
            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                GallerySaveResult.Saved("content://media/external/video/media/3201", displayName, "Movies/BikashAIStudio")
        }

        val orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context,
            compositionExecutor = retryExecutor,
            mp4Inspector = validMp4Inspector,
            exoPlayerVerifier = playbackHarness,
            galleryExporter = galleryHarness
        )

        // 0) Paid spend without Owner approval MUST be blocked
        val paidFail = orchestrator.executeOneClickMovieProduction("Paid Film", estimatedSpendInr = 99.0, ownerApprovedPaidSpend = false)
        assertTrue(paidFail.isFailure)
        assertTrue(paidFail.exceptionOrNull()?.message.orEmpty().contains("ZERO_COST_CAP_BLOCKED"))

        // 1) Execute ₹0.00 movie factory -> Render retries & recovers on attempt 2, preserving WAV/MixedWAV/LUT/SRT!
        val report = orchestrator.executeOneClickMovieProduction("Recovered Cinema Master").getOrThrow()
        val renderStage = report.stages.first { it.stage == Tier32ProductionStageId.MP4_RENDERING }
        assertEquals(2, renderStage.attempts)
        assertEquals(StageExecutionOutcome.RETRIED_AND_RECOVERED, renderStage.outcome)
        assertEquals(1, report.actualMp4FilesRendered)
        assertTrue(report.editingAndMediaReport.mp4ContainerValid)
        assertTrue(report.editingAndMediaReport.playbackVerified)
        assertTrue(File(report.editingAndMediaReport.mixedMasterAudioPath!!).exists())
        // FINAL RULE: Before Gallery Export completes, completeMovieGenerated MUST still be false!
        assertFalse(report.completeMovieGenerated)

        // 2) Owner approves WITHOUT rights verified -> Export blocked & completeMovieGenerated remains false
        val noRights = orchestrator.resolveOwnerReviewAndExport(approvedByOwner = true, rightsVerified = false).getOrThrow()
        assertFalse(noRights.editingAndMediaReport.galleryExported)
        assertFalse(noRights.ottReleasePackage.publicReleaseUnlocked)
        assertFalse(noRights.completeMovieGenerated)
        assertEquals("BLOCKED_RIGHTS_UNVERIFIED", noRights.ottReleasePackage.releaseStatusLabel)

        // 3) Owner approves WITH rights verified -> Export succeeds -> NOW completeMovieGenerated == true!
        val unlocked = orchestrator.resolveOwnerReviewAndExport(approvedByOwner = true, rightsVerified = true).getOrThrow()
        assertTrue(unlocked.editingAndMediaReport.galleryExported)
        assertEquals("content://media/external/video/media/3201", unlocked.editingAndMediaReport.galleryContentUri)
        assertTrue(unlocked.ottReleasePackage.publicReleaseUnlocked)
        assertTrue(unlocked.completeMovieGenerated)
        assertEquals(StageExecutionOutcome.COMPLETED, unlocked.stages.first { it.stage == Tier32ProductionStageId.FINAL_MOVIE_EXPORT }.outcome)

        val snap = orchestrator.inspectCommandCenterSnapshot(allowLiveNetworkProbe = false)
        assertTrue(snap.movieLibrary.first().completeMovieGenerated)
        assertEquals(FactoryTruthStatus.LIVE_VERIFIED, snap.movieLibrary.first().truthStatus)
    }

    @Test
    fun test06_ownerEmergencyStop_blocksMovieFactorySafely() = runBlocking {
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        supremeEngine.ensureInitialized()
        supremeEngine.updateOwnerProtectionControls(emergencyStopAll = true)

        val res = supremeEngine.launchTier32OneClickMovieFactory(OneClickMovieBrief(title = "Blocked During Emergency"))
        assertFalse(res.success)
        assertTrue(res.messageEnglish.contains("Emergency Stop", ignoreCase = true))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test07_supremeAiCeoScreen_tier3Tab_renders12SectionControlCenter_launches20StageFactory_andHandlesOwnerReview() {
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        runBlocking { supremeEngine.ensureInitialized() }
        val store = ViewModelStore().also { viewModelStore = it }
        val viewModel = ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = supremeEngine)
        )[Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.tier32Snapshot != null
        }

        // Open Tab 8 (Tier 3 OS) and scroll LazyColumn to Tier 3.2 panel
        composeRule.onNodeWithTag("ceo42_tab_tier3").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tier3_control_center")
            .performScrollToKey("t32_live_movie_orchestrator")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tier32_orchestrator_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_create_movie_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_input_title").performScrollTo().assertIsDisplayed()

        // Launch 20-Stage Full Movie Factory
        composeRule.onNodeWithTag("tier32_launch_production_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !viewModel.uiState.value.isBusy && viewModel.uiState.value.tier32LastReport != null
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier32_20_stages_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_continuity_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_media_verification_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_qa_rework_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tier32_ott_owner_gate_card").performScrollTo().assertIsDisplayed()

        // Navigate across connected Production Control Center sections (Production Plan, QC, Timeline, Movie Library)
        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollTo()
        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollToKey(ProductionControlCenterSection.PRODUCTION_PLAN.name)
        composeRule.onNodeWithTag("tier32_section_production_plan").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier32_production_plan_section").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollTo()
        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollToKey(ProductionControlCenterSection.QUALITY_CONTROL.name)
        composeRule.onNodeWithTag("tier32_section_quality_control").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier32_qc_section").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollTo()
        composeRule.onNodeWithTag("tier32_12_sections_strip").performScrollToKey(ProductionControlCenterSection.FINAL_MOVIE_LIBRARY.name)
        composeRule.onNodeWithTag("tier32_section_movie_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier32_movie_library_section").performScrollTo().assertIsDisplayed()

        val last = viewModel.uiState.value.tier32LastReport!!
        assertEquals(20, last.stages.size)
        assertEquals(19, last.stageHandoffs.size)
        assertEquals(9, last.qualityReport.totalChecks)
        assertEquals(0, last.actualGpuJobsCompleted)
        assertEquals(0, last.actualMp4FilesRendered)
        assertFalse(last.completeMovieGenerated)
        assertEquals(0.0, last.actualCostInr, 0.0001)

        // Tap Owner Approve + Rights -> records owner decision honestly (refuses unlock without real MP4!)
        composeRule.onNodeWithTag("tier32_approve_owner_review_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.tier32LastReport?.ottReleasePackage?.ownerApproved == true
        }
        val reviewed = viewModel.uiState.value.tier32LastReport!!
        assertTrue(reviewed.ottReleasePackage.ownerApproved)
        assertFalse(reviewed.ottReleasePackage.publicReleaseUnlocked)
        assertFalse(reviewed.completeMovieGenerated)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test08_tier321FirstFilmAcceptance_enforcesFinalRule_records20StageLedger_writesSecretFreeJson_andUiTrigger() {
        // 1) Headless JVM acceptance run -> MUST report OWNER_SETUP_REQUIRED for GPU, BLOCKED for MP4,
        //    genuineCinematicAcceptancePassed == false, ₹0.00 cost, 20-stage ledger, and secret-free JSON!
        val headlessOrch = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context
        )
        val headlessEngine = Tier321FirstFilmAcceptanceEngine(
            orchestrator = headlessOrch,
            context = context
        )
        val headlessReport = runBlocking {
            headlessEngine.executeFirstCinematicFilmAcceptance(ownerPreAuthorizedExport = true).getOrThrow()
        }
        assertEquals(FactoryTruthStatus.OWNER_SETUP_REQUIRED, headlessReport.gpuDeploymentStatus)
        assertEquals(FactoryTruthStatus.BLOCKED, headlessReport.mp4RenderStatus)
        assertFalse(headlessReport.genuineCinematicAcceptancePassed)
        assertEquals(0.0, headlessReport.actualCostInr, 0.0001)
        assertTrue(headlessReport.verifiedCompletionPercent <= 70.0)
        assertEquals(20, headlessReport.stageLedger.size)
        assertTrue(headlessReport.stageLedger.all { it.stageId.isNotBlank() && it.providerUsed.isNotBlank() && it.validationResult.isNotBlank() })

        val evidenceFile = File(headlessReport.evidenceJsonPath!!)
        assertTrue(evidenceFile.exists())
        val evidenceText = evidenceFile.readText()
        val parsed = JSONObject(evidenceText)
        assertEquals("tier32.1-v1", parsed.getString("schemaVersion"))
        assertFalse(parsed.getBoolean("genuineCinematicAcceptancePassed"))
        assertEquals(20, parsed.getJSONArray("stages").length())
        assertFalse(evidenceText.contains("Bearer ", ignoreCase = true))

        // 2) Full end-to-end harness (GPU FLUX PNG + LTX MP4 + Media3 H.264/AAC + ExoPlayer + Scoped Gallery)
        //    -> MUST achieve genuineCinematicAcceptancePassed == true & 100% character continuity at ₹0.00!
        tier2Repo.saveWorkerEndpoint("https://bikash-zerogpu-test.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken("secret_token_for_acceptance_12345")
        val validPng = ByteArray(64).apply {
            this[0] = 0x89.toByte(); this[1] = 0x50.toByte(); this[2] = 0x4E.toByte(); this[3] = 0x47.toByte()
        }
        val validMp4 = ByteArray(1024).apply {
            this[4] = 'f'.code.toByte(); this[5] = 't'.code.toByte(); this[6] = 'y'.code.toByte(); this[7] = 'p'.code.toByte()
            this[8] = 'i'.code.toByte(); this[9] = 's'.code.toByte(); this[10] = 'o'.code.toByte(); this[11] = 'm'.code.toByte()
        }
        val liveClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val path = chain.request().url.encodedPath
                when {
                    path.endsWith("/health") -> {
                        val h = JSONObject()
                            .put("auth_configured", true)
                            .put("gpu", JSONObject().put("gpu_available", true).put("gpu_name", "NVIDIA H200 ZeroGPU").put("vram_free_mb", 70000))
                            .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", 0.0))
                            .toString()
                        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(h.toResponseBody("application/json".toMediaType())).build()
                    }
                    path.endsWith("/v1/generate/image") -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(JSONObject().put("job_id", "img_acc").put("status", "COMPLETED").toString().toResponseBody("application/json".toMediaType())).build()
                    path.endsWith("/v1/jobs/img_acc/result") -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(validPng.toResponseBody("image/png".toMediaType())).build()
                    path.endsWith("/v1/generate/video") -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(JSONObject().put("job_id", "vid_acc").put("status", "COMPLETED").toString().toResponseBody("application/json".toMediaType())).build()
                    path.endsWith("/v1/jobs/vid_acc/result") -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(validMp4.toResponseBody("video/mp4".toMediaType())).build()
                    else -> Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(404).message("NF")
                        .body("{}".toResponseBody("application/json".toMediaType())).build()
                }
            }).build()

        var capturedExportRequest: SupremeExportRequest? = null
        val fullHarnessOrch = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context,
            httpClient = liveClient,
            compositionExecutor = object : MovieCompositionExecutor {
                override suspend fun executeExport(
                    request: SupremeExportRequest,
                    outputDirectory: File,
                    onProgress: (CompositionProgressUpdate) -> Unit
                ): CompositionExecutionResult {
                    capturedExportRequest = request
                    val out = File(outputDirectory, request.outputFileName)
                    out.writeBytes(validMp4)
                    return CompositionExecutionResult.Success(out, out.length(), 20_000L, "Media3MovieComposer-AcceptanceHarness")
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
                    avSyncDriftMs = 4L,
                    avSyncVerified = true,
                    inspectionDetail = "H.264/AAC verified (20.0s)"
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
                        detail = "ExoPlayer start-to-end verified"
                    )
            },
            galleryExporter = object : GalleryExporter {
                override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                    sdkInt = 34, usesScopedMediaStore = true, isLegacyPermissionRequired = false,
                    isGranted = true, statusTitle = "Scoped MediaStore Ready", statusDetail = "Zero permissions required"
                )
                override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                    GallerySaveResult.Saved("content://media/external/video/media/3210", displayName, "Movies/BikashAIStudio")
            }
        )
        val fullHarnessEngine = Tier321FirstFilmAcceptanceEngine(orchestrator = fullHarnessOrch, context = context)
        val fullReport = runBlocking {
            fullHarnessEngine.executeFirstCinematicFilmAcceptance(ownerPreAuthorizedExport = true).getOrThrow()
        }
        assertTrue(fullReport.genuineCinematicAcceptancePassed)
        assertEquals(FactoryTruthStatus.LIVE_VERIFIED, fullReport.imageInferenceStatus)
        assertEquals(FactoryTruthStatus.LIVE_VERIFIED, fullReport.videoGenerationStatus)
        assertEquals(FactoryTruthStatus.LIVE_VERIFIED, fullReport.mp4RenderStatus)
        // Verify Stage 8 GPU-generated MP4 clip was forwarded into Stage 17 Media3 composition request & provenance
        assertNotNull(capturedExportRequest)
        assertEquals(1, capturedExportRequest!!.sceneClips.size)
        assertEquals(fullReport.videoOutputPath, capturedExportRequest!!.sceneClips.first().sourceUriOrPath)
        val renderStageRow = fullReport.stageLedger.first { it.stepNumber == 17 }
        assertTrue(renderStageRow.inputReferences.contains(fullReport.videoOutputPath))
        assertTrue(fullReport.h264Validated && fullReport.aacValidated && fullReport.mp4ContainerValid)
        assertTrue(fullReport.exoPlayerPlaybackVerified)
        assertTrue(fullReport.galleryExportVerified)
        assertEquals(100.0, fullReport.characterContinuityScorePercent, 0.01)
        assertEquals(0.0, fullReport.actualCostInr, 0.0001)
        assertEquals(20, fullReport.stageLedger.size)
        // Ensure saved JSON does not leak the bearer token!
        assertFalse(File(fullReport.evidenceJsonPath!!).readText().contains("secret_token_for_acceptance_12345"))
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)

        // 3) Compose UI trigger: tap tier321_run_acceptance_button -> displays tier321_acceptance_card
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        runBlocking { supremeEngine.ensureInitialized() }
        val store = ViewModelStore().also { viewModelStore = it }
        val viewModel = ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = supremeEngine)
        )[Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.tier32Snapshot != null
        }

        composeRule.onNodeWithTag("ceo42_tab_tier3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_tier3_control_center")
            .performScrollToKey("t32_live_movie_orchestrator")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tier321_run_acceptance_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !viewModel.uiState.value.isBusy && viewModel.uiState.value.tier321AcceptanceReport != null
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier321_acceptance_card").performScrollTo().assertIsDisplayed()
        assertFalse(viewModel.uiState.value.tier321AcceptanceReport!!.genuineCinematicAcceptancePassed)
    }
}

