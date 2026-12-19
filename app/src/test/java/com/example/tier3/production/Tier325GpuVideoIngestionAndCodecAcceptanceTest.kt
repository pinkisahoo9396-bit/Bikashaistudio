package com.example.tier3.production

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.GeminiFailureCategory
import com.example.ai.WorldBuildingApiNotConfiguredException
import com.example.ai.WorldBuildingProjectContext
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.media.export17.SupremeExportStatus
import com.example.orchestrator25.Mp4MediaVerificationReport
import com.example.orchestrator25.RealDeviceMp4Verifier
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.AndroidQaExoPlayerVerifier
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.Phase57QaMediaPipelineVerifier
import com.example.qa57.QaExoPlayerPlaybackVerifier
import com.example.qa57.QaExoPlayerVerificationResult
import com.example.testing.FirebaseTestIsolation
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier2.Tier2TaskType
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.util.CinemaFirebaseInitializer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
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
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * TIER 3.2.5 Acceptance Suite:
 * 1. Verifies Tier 2 GPU PNG/MP4 download, ISO-BMFF tkhd/avc1 inspection, Character DNA anchoring,
 *    VideoAssetVault + CharacterClipMapping + GeneratedAsset Room persistence, Stage 8 I2V reference
 *    forwarding, Stage 14 timeline manifest linking, and Stage 17->20 Media3/ExoPlayer/Gallery contract.
 * 2. Verifies unmocked headless JVM strictly reports BLOCKED without fabricating dummy MP4/playback.
 * 3. Verifies FirebaseApp initialization diagnostics & clean WorldBuildingApiNotConfiguredException guard.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier325GpuVideoIngestionAndCodecAcceptanceTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        File(context.filesDir, "tier2_outputs").deleteRecursively()
        val repo = Tier2FirestoreJobQueueRepository(context)
        repo.saveWorkerEndpoint("")
        repo.saveBearerToken(null)
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        File(context.filesDir, "tier2_outputs").deleteRecursively()
    }

    @Test
    fun gpuMediaIngestion_persistsImageVideoCharacterDnaAndFeedsMedia3ExoPlayerContract() = runBlocking {
        val repo = Tier2FirestoreJobQueueRepository(context)
        assertTrue(repo.saveWorkerEndpoint("https://bikash-tier2.hf.space", "hf_spaces_zerogpu").isSuccess)
        assertTrue(repo.saveBearerToken("bikash_tier2_secure_token_2026_alpha").isSuccess)

        val validPng = buildSyntheticPng(512, 512)
        val validMp4 = buildSyntheticTkhdAvcMp4(704, 480, 4000)

        val binaryCheckImg = Tier2CloudWorkerClient.validateDownloadedBytes(validPng, Tier2TaskType.IMAGE)
        assertTrue(binaryCheckImg.valid)
        assertTrue(binaryCheckImg.summary.contains("512x512"))

        val binaryCheckVid = Tier2CloudWorkerClient.validateDownloadedBytes(validMp4, Tier2TaskType.VIDEO)
        assertTrue(binaryCheckVid.valid)
        assertTrue(binaryCheckVid.summary.contains("H.264/avc1"))
        assertTrue(binaryCheckVid.summary.contains("704x480"))

        var capturedVideoSubmitJson: JSONObject? = null
        val httpClient = buildInterceptedClient { req ->
            when {
                req.url.encodedPath == "/health" -> jsonResponse(
                    req,
                    200,
                    JSONObject()
                        .put("status", "HEALTHY")
                        .put("auth_configured", true)
                        .put(
                            "gpu",
                            JSONObject()
                                .put("gpu_available", true)
                                .put("gpu_name", "NVIDIA H200 ZeroGPU")
                                .put("vram_total_mb", 70000)
                                .put("vram_free_mb", 68000)
                                .put("detail_message", "ZeroGPU active")
                        )
                        .put("resources", JSONObject().put("storage_dir_used_mb", 16.0).put("storage_limit_mb", 4096))
                        .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", 0.0))
                        .toString()
                )
                req.url.encodedPath == "/v1/generate/image" -> jsonResponse(
                    req,
                    200,
                    JSONObject()
                        .put("job_id", "t2_img_325")
                        .put("task_type", "IMAGE")
                        .put("model_id", "flux_1_schnell")
                        .put("status", "COMPLETED")
                        .put("actual_cost_inr", 0.0)
                        .toString()
                )
                req.url.encodedPath == "/v1/jobs/t2_img_325/result" -> binaryResponse(req, "image/png", validPng)
                req.url.encodedPath == "/v1/generate/video" -> {
                    val buf = Buffer()
                    req.body?.writeTo(buf)
                    capturedVideoSubmitJson = runCatching { JSONObject(buf.readUtf8()) }.getOrNull()
                    jsonResponse(
                        req,
                        200,
                        JSONObject()
                            .put("job_id", "t2_vid_325")
                            .put("task_type", "VIDEO")
                            .put("model_id", "ltx_video")
                            .put("status", "COMPLETED")
                            .put("actual_cost_inr", 0.0)
                            .toString()
                    )
                }
                req.url.encodedPath == "/v1/jobs/t2_vid_325/result" -> binaryResponse(req, "video/mp4", validMp4)
                else -> jsonResponse(req, 404, "{}")
            }
        }

        var capturedCompositionReq: SupremeExportRequest? = null
        val contractExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                capturedCompositionReq = request
                onProgress(CompositionProgressUpdate(SupremeExportStatus.ENCODING_MP4, 50, "Merging GPU clip + master WAV"))
                val outFile = File(outputDirectory, request.outputFileName)
                outFile.writeBytes(validMp4)
                onProgress(CompositionProgressUpdate(SupremeExportStatus.COMPLETED, 100, "Complete"))
                return CompositionExecutionResult.Success(
                    outputFile = outFile,
                    fileSizeBytes = outFile.length(),
                    durationMs = 4000L,
                    engineUsed = "ContractTestMedia3Executor"
                )
            }
        }
        val contractInspector = Tier32Mp4Inspector { file, _ ->
            Mp4MediaVerificationReport(
                containerValid = file.exists() && file.length() >= 512L,
                fileSizeBytes = file.length(),
                durationMs = 4000L,
                hasH264VideoTrack = true,
                videoCodecMime = "video/avc",
                videoWidth = 1280,
                videoHeight = 720,
                videoDurationMs = 4000L,
                hasAacAudioTrack = true,
                audioCodecMime = "audio/mp4a-latm",
                audioDurationMs = 4000L,
                avSyncDriftMs = 12L,
                avSyncVerified = true,
                inspectionDetail = "704x480 GPU clip transcoded to 1280x720 H.264/AAC"
            )
        }
        val contractExoPlayer = object : QaExoPlayerPlaybackVerifier {
            override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double): QaExoPlayerVerificationResult {
                return QaExoPlayerVerificationResult(
                    status = Phase57HonestStatus.LIVE_VERIFIED,
                    openedInExoPlayer = true,
                    playedStartToEnd = true,
                    audioTrackActive = true,
                    pauseResumeSeekSupported = true,
                    reportedDurationSeconds = 4.0,
                    fatalError = null,
                    detail = "ExoPlayer acceptance harness played rendered MP4 start-to-end"
                )
            }
        }
        val contractGalleryExporter = object : GalleryExporter {
            override fun checkStoragePermissionStatus(): StoragePermissionStatus = StoragePermissionStatus(
                sdkInt = 36,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready",
                statusDetail = "Android 16 Scoped Storage"
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/9021",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio"
                )
        }

        val companyBrain = Tier31CompanyBrainEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database)
        val ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        val orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = ottEngine,
            context = context,
            httpClient = httpClient,
            compositionExecutor = contractExecutor,
            mp4Inspector = contractInspector,
            exoPlayerVerifier = contractExoPlayer,
            galleryExporter = contractGalleryExporter
        )

        val brief = OneClickMovieBrief(
            title = "Surya Horizon Acceptance",
            storyConcept = "An astrophysicist restores the Konark cliff prism before dawn.",
            languageCode = "hi",
            genre = "Sci-Fi Drama",
            approximateDurationMinutes = 3,
            visualStyle = "Anamorphic 35mm Golden Hour",
            targetAudience = "Global Audience",
            outputFormat = OttContentFormat.SHORT_FILM
        )

        val initialReport = orchestrator.executeOneClickMovieFactory(brief, estimatedSpendInr = 0.0).getOrThrow()
        val projectId = initialReport.projectId

        // Verify Stage 7 & Stage 8 GPU ingestion & I2V starting_image_ref chaining
        val visualStage = initialReport.stages.first { it.stage == Tier32ProductionStageId.VISUAL_ASSET_GENERATION }
        val videoStage = initialReport.stages.first { it.stage == Tier32ProductionStageId.VIDEO_GENERATION }
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, visualStage.capabilityStatus)
        assertEquals(LiveCapabilityStatus.LIVE_VERIFIED, videoStage.capabilityStatus)
        assertEquals(2, initialReport.actualGpuJobsCompleted)

        val pngPath = visualStage.artifactPaths.single()
        val mp4Path = videoStage.artifactPaths.single()
        assertTrue(File(pngPath).exists())
        assertTrue(File(mp4Path).exists())
        val videoReqPayload = capturedVideoSubmitJson!!.getJSONObject("payload")
        assertEquals(pngPath, videoReqPayload.optString("starting_image_ref"))

        // Verify Room persistence across GeneratedAssetDao, CharacterDnaDao, VideoAssetVaultDao, CharacterClipMappingDao
        val genAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
        assertTrue(genAssets.any { it.mediaType == "IMAGE" && it.assetUri == pngPath })
        assertTrue(genAssets.any { it.mediaType == "VIDEO" && it.assetUri == mp4Path })

        val persistedChars = database.characterDnaDao().getCharactersDirect(projectId)
        assertEquals(2, persistedChars.size)
        assertTrue("All Character DNA profiles must link verified GPU PNG", persistedChars.all { it.referenceImageUri == pngPath })

        val vaultClips = database.videoAssetVaultDao().getAssetsForProject(projectId)
        assertEquals(1, vaultClips.size)
        assertEquals(mp4Path, vaultClips.single().filePath)
        assertEquals("IMAGE_TO_VIDEO", vaultClips.single().generationKind)
        assertEquals("APPROVED", vaultClips.single().approvalStatus)
        assertTrue(vaultClips.single().isAddedToTimeline)

        val charMappings = database.characterClipMappingDao().observeMappingsForProject(projectId).first()
        assertEquals(2, charMappings.size)
        assertTrue(charMappings.all { it.videoAssetId == vaultClips.single().assetId && it.passedAsImageReference })

        // Verify Stage 14 edit_timeline_manifest.json includes GPU assets & Character DNA refs
        val editStage = initialReport.stages.first { it.stage == Tier32ProductionStageId.VIDEO_EDITING }
        val manifestJson = JSONObject(File(editStage.artifactPaths.single()).readText())
        assertEquals(pngPath, manifestJson.optString("generatedVisualReferencePng"))
        assertEquals(1, manifestJson.getJSONArray("generatedVideoClips").length())
        assertEquals(2, manifestJson.getJSONArray("characterDnaReferences").length())

        // Verify Media3 executor received the downloaded GPU MP4 clip and disabled BGM double-layering
        assertNotNull(capturedCompositionReq)
        assertEquals(1, capturedCompositionReq!!.sceneClips.size)
        assertEquals(mp4Path, capturedCompositionReq!!.sceneClips.single().sourceUriOrPath)
        assertFalse(capturedCompositionReq!!.bgmSync.enabled)

        // Complete Owner approval & Gallery export and verify completeMovieGenerated becomes true
        val finalReport = orchestrator.resolveOwnerReviewAndExport(
            approvedByOwner = true,
            rightsVerified = true,
            ownerNote = "Verified by Owner Acceptance"
        ).getOrThrow()
        assertTrue(finalReport.editingAndMediaReport.mp4ContainerValid)
        assertTrue(finalReport.editingAndMediaReport.playbackVerified)
        assertTrue(finalReport.editingAndMediaReport.galleryExported)
        assertTrue(finalReport.completeMovieGenerated)

        // Verify Tier321FirstFilmAcceptanceEngine saves complete secret-free acceptance evidence JSON
        val acceptanceEngine = Tier321FirstFilmAcceptanceEngine(orchestrator = orchestrator, context = context)
        val acceptanceReport = acceptanceEngine.executeFirstCinematicFilmAcceptance(ownerPreAuthorizedExport = true).getOrThrow()
        assertTrue(acceptanceReport.genuineCinematicAcceptancePassed)
        assertTrue(acceptanceReport.exoPlayerPlaybackVerified)
        assertTrue(acceptanceReport.galleryExportVerified)
        assertTrue(acceptanceReport.h264Validated && acceptanceReport.aacValidated && acceptanceReport.mp4ContainerValid)
        val evidenceFile = File(acceptanceReport.evidenceJsonPath!!)
        assertTrue(evidenceFile.exists())
        val evidenceJson = JSONObject(evidenceFile.readText())
        assertTrue(evidenceJson.getBoolean("genuineCinematicAcceptancePassed"))
        assertTrue(evidenceJson.getBoolean("exoPlayerPlaybackVerified"))
        assertTrue(evidenceJson.getBoolean("galleryExportVerified"))
        assertTrue(evidenceJson.getLong("mp4SizeBytes") >= 512L)
        assertEquals(64, evidenceJson.getString("mp4Sha256").length)
        assertTrue(evidenceJson.getString("galleryContentUri").startsWith("content://media/external/video/media/"))
    }

    @Test
    fun unmockedHeadlessJvm_strictlyReportsBlockedForMediaCodecExoPlayerAndGalleryExport() = runBlocking {
        val verifier = Phase57QaMediaPipelineVerifier(context)
        val qaReport = verifier.runReal30SecondQaVerification()
        assertFalse("Must never fabricate dummy MP4", qaReport.dummyMp4Fabricated)
        assertEquals(Phase57HonestStatus.BLOCKED, qaReport.mp4GenerationStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, qaReport.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, qaReport.galleryExportStatus)

        val dummyFile = File(context.cacheDir, "unverified_sample.mp4").apply {
            writeBytes(buildSyntheticTkhdAvcMp4(704, 480, 3000))
        }
        val exoRes = AndroidQaExoPlayerVerifier(context).verifyPlayback(dummyFile, 1.0)
        assertEquals(Phase57HonestStatus.BLOCKED, exoRes.status)
        assertFalse(exoRes.openedInExoPlayer)

        val caps = RealDeviceMp4Verifier.inspectDeviceCapabilities(context)
        assertFalse(caps.firebaseAppInitialized)
    }

    @Test
    fun firebaseInitializationDiagnosis_safeResourceInitAndCleanFailureWithoutTimeout() = runBlocking {
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        assertTrue(CinemaFirebaseInitializer.isRobolectricRuntime())
        assertFalse(CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized())

        val aiService = CinemaGeminiAiService()
        val storyRes = aiService.generateStory(
            projectId = "fb_diag_01",
            movieTitle = "Diag Film",
            genre = "Drama",
            language = "Hindi",
            durationMinutes = 3,
            storyConcept = "Diagnostic test",
            targetAudience = "General",
            visualStyle = "Cinema"
        )
        assertTrue(storyRes.isFailure)
        val storyErr = storyRes.exceptionOrNull()
        assertTrue(storyErr is WorldBuildingApiNotConfiguredException)
        assertEquals(
            GeminiFailureCategory.API_NOT_CONFIGURED,
            CinemaGeminiAiService.classifyGeminiFailure(storyErr!!).category
        )

        val breakdownRes = aiService.generateSceneBreakdown(
            movieTitle = "Diag Film",
            genre = "Drama",
            language = "Hindi",
            storyArc = "Act I to Act III"
        )
        assertTrue(breakdownRes.isFailure)
        assertTrue(breakdownRes.exceptionOrNull() is WorldBuildingApiNotConfiguredException)

        val worldRes = aiService.generateWorldBuildingLore(
            WorldBuildingProjectContext(
                projectId = "fb_diag_01",
                movieTitle = "Diag Film",
                locationPrompt = "Konark cliff"
            )
        )
        assertTrue(worldRes.isFailure)
        assertTrue(worldRes.exceptionOrNull() is WorldBuildingApiNotConfiguredException)

        // Verify safe resource initialization from compiled google-services resources when present
        val initialized = CinemaFirebaseInitializer.ensureFirebaseAppInitialized(context)
        if (initialized) {
            assertTrue(CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized())
            // Calling again is safe & idempotent
            assertTrue(CinemaFirebaseInitializer.ensureFirebaseAppInitialized(context))
        }
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    private fun buildInterceptedClient(handler: (okhttp3.Request) -> Response): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, jsonBody: String): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(jsonBody.toResponseBody("application/json; charset=utf-8".toMediaType()))
            .build()
    }

    private fun binaryResponse(request: okhttp3.Request, mime: String, bytes: ByteArray): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(bytes.toResponseBody(mime.toMediaType()))
            .build()
    }

    private fun buildSyntheticPng(width: Int, height: Int): ByteArray {
        val header = ByteBuffer.allocate(33).order(ByteOrder.BIG_ENDIAN).apply {
            put(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            putInt(13)
            put("IHDR".toByteArray(Charsets.US_ASCII))
            putInt(width)
            putInt(height)
            put(8)
            put(2)
            put(0)
            put(0)
            put(0)
            putInt(0)
        }.array()
        return header + ByteArray(64)
    }

    private fun buildSyntheticTkhdAvcMp4(width: Int, height: Int, durationMs: Int): ByteArray {
        val ftyp = byteArrayOf(0, 0, 0, 24) +
            "ftypisom".toByteArray(Charsets.US_ASCII) +
            byteArrayOf(0, 0, 2, 0) +
            "isomavc1".toByteArray(Charsets.US_ASCII)

        val mvhdBody = ByteBuffer.allocate(96).order(ByteOrder.BIG_ENDIAN).apply {
            put(0) // version
            put(0); put(0); put(0) // flags
            putInt(0); putInt(0)
            putInt(1000) // timescale
            putInt(durationMs)
        }.array()
        val mvhd = ByteBuffer.allocate(8 + mvhdBody.size).order(ByteOrder.BIG_ENDIAN)
            .putInt(8 + mvhdBody.size)
            .put("mvhd".toByteArray(Charsets.US_ASCII))
            .put(mvhdBody)
            .array()

        val tkhdBody = ByteBuffer.allocate(84).order(ByteOrder.BIG_ENDIAN).apply {
            put(0); put(0); put(0); put(3)
            position(76)
            putInt(width shl 16)
            putInt(height shl 16)
        }.array()
        val tkhd = ByteBuffer.allocate(8 + tkhdBody.size).order(ByteOrder.BIG_ENDIAN)
            .putInt(8 + tkhdBody.size)
            .put("tkhd".toByteArray(Charsets.US_ASCII))
            .put(tkhdBody)
            .array()

        val codecs = byteArrayOf(0, 0, 0, 16) + "avc1".toByteArray(Charsets.US_ASCII) + ByteArray(8) +
            byteArrayOf(0, 0, 0, 16) + "mp4a".toByteArray(Charsets.US_ASCII) + ByteArray(4)

        val moovPayload = mvhd + tkhd + codecs
        val moov = ByteBuffer.allocate(8 + moovPayload.size).order(ByteOrder.BIG_ENDIAN)
            .putInt(8 + moovPayload.size)
            .put("moov".toByteArray(Charsets.US_ASCII))
            .put(moovPayload)
            .array()

        return ftyp + moov + ByteArray(512)
    }
}
