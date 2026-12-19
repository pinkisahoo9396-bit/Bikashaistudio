package com.example.tier2

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.FirebaseAiLogicPhase22Gateway
import com.example.audio24.AudioLanguage
import com.example.audio24.AudioProviderStatus
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.audio24.Tier2KokoroTtsAdapter
import com.example.audio24.Tier2MuseTalkLipSyncAdapter
import com.example.audio24.VoiceCharacterArchetype
import com.example.audio24.VoiceEmotion
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.orchestrator25.Phase25ProviderRouter
import com.example.orchestrator25.Tier2GpuWorkerReadiness
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa55.MasterCompletionStatus
import com.example.qa55.Phase55PersistedState
import com.example.qa55.Phase56MasterCompletionRegister
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.theme.DarkCinematicTheme
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.Tier2OpenSourceVideoAdapter
import com.example.video23.VideoGenerationKind
import com.example.video23.VideoGenerationRequestSpec
import com.example.video23.VideoProviderManager
import com.example.video23.VideoRequestValidationResult
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier2CloudWorkerIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repository: Tier2FirestoreJobQueueRepository
    private var testDb: CinemaAppDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        File(context.filesDir, "tier2_outputs").deleteRecursively()
        repository = Tier2FirestoreJobQueueRepository(context)
        repository.saveWorkerEndpoint("")
        repository.saveBearerToken(null)
    }

    @After
    fun tearDown() {
        testDb?.close()
    }

    @Test
    fun httpsEndpointAndSecurityGuard_blocksHttpLoopbackPrivateIpAndMetadata_acceptsPublicHttps() {
        assertTrue(repository.saveWorkerEndpoint("http://worker.example.com").isFailure)
        assertTrue(repository.saveWorkerEndpoint("https://127.0.0.1:7860").isFailure)
        assertTrue(repository.saveWorkerEndpoint("https://192.168.1.50").isFailure)
        assertTrue(repository.saveWorkerEndpoint("https://169.254.169.254/latest/meta-data").isFailure)
        assertTrue(repository.saveBearerToken("short_tok").isFailure)

        assertTrue(repository.saveWorkerEndpoint("https://bikash-tier2.hf.space", "hf_spaces_zerogpu").isSuccess)
        assertTrue(repository.saveBearerToken("bikash_tier2_secure_token_2026_alpha").isSuccess)

        val config = repository.loadConfig()
        assertEquals("https://bikash-tier2.hf.space", config.workerBaseUrl)
        assertTrue(config.hasBearerTokenConfigured)
        assertEquals(0.0, config.budgetCapInr, 0.001)
    }

    @Test
    fun healthProbe_verifiesBearerAuthAndParsesHonestGpuAndBudgetSnapshot() = runBlocking {
        val token = "bikash_tier2_secure_token_2026_alpha"
        repository.saveWorkerEndpoint("https://bikash-tier2.hf.space")
        repository.saveBearerToken(token)

        var seenAuthHeader: String? = null
        val client = buildInterceptedClient { req ->
            seenAuthHeader = req.header("Authorization")
            val body = JSONObject()
                .put("status", "HEALTHY")
                .put("auth_configured", true)
                .put(
                    "gpu",
                    JSONObject()
                        .put("gpu_available", true)
                        .put("gpu_name", "NVIDIA H200 ZeroGPU")
                        .put("vram_total_mb", 40960)
                        .put("vram_free_mb", 38000)
                        .put("detail_message", "Verified ZeroGPU available.")
                )
                .put(
                    "resources",
                    JSONObject()
                        .put("storage_dir_used_mb", 12.5)
                        .put("storage_limit_mb", 4096)
                )
                .put(
                    "budget",
                    JSONObject()
                        .put("budget_cap_inr", 0.0)
                        .put("actual_spent_inr", 0.0)
                )
                .toString()
            jsonResponse(req, 200, body)
        }

        val workerClient = Tier2CloudWorkerClient(context, repository, client)
        val health = workerClient.probeHealth()
        assertEquals("Bearer $token", seenAuthHeader)
        assertTrue(health.reachable)
        assertTrue(health.authenticated)
        assertTrue(health.gpuAvailable)
        assertEquals("NVIDIA H200 ZeroGPU", health.gpuName)
        assertEquals(0.0, health.actualSpentInr, 0.001)
    }

    @Test
    fun fluxImageSubmission_pollAndValidatedPngDownload_rejectsCorruptBinary() = runBlocking {
        repository.saveWorkerEndpoint("https://bikash-tier2.hf.space")
        repository.saveBearerToken("bikash_tier2_secure_token_2026_alpha")

        val validPngBytes = ByteArray(64).apply {
            this[0] = 0x89.toByte()
            this[1] = 0x50.toByte()
            this[2] = 0x4E.toByte()
            this[3] = 0x47.toByte()
            this[4] = 0x0D.toByte()
            this[5] = 0x0A.toByte()
            this[6] = 0x1A.toByte()
            this[7] = 0x0A.toByte()
        }

        val client = buildInterceptedClient { req ->
            when {
                req.url.encodedPath == "/v1/generate/image" -> jsonResponse(
                    req,
                    200,
                    JSONObject()
                        .put("job_id", "t2_img_001")
                        .put("task_type", "IMAGE")
                        .put("model_id", "flux_1_schnell")
                        .put("status", "COMPLETED")
                        .put("actual_cost_inr", 0.0)
                        .toString()
                )
                req.url.encodedPath == "/v1/jobs/t2_img_001" -> jsonResponse(
                    req,
                    200,
                    JSONObject()
                        .put("job_id", "t2_img_001")
                        .put("task_type", "IMAGE")
                        .put("model_id", "flux_1_schnell")
                        .put("status", "COMPLETED")
                        .toString()
                )
                req.url.encodedPath == "/v1/jobs/t2_img_001/result" -> binaryResponse(req, "image/png", validPngBytes)
                req.url.encodedPath == "/v1/jobs/t2_corrupt/result" -> binaryResponse(req, "image/png", "FAKE_IMAGE".toByteArray())
                else -> jsonResponse(req, 404, "{}")
            }
        }

        val workerClient = Tier2CloudWorkerClient(context, repository, client)
        val submitted = workerClient.submitJob(
            taskType = Tier2TaskType.IMAGE,
            modelId = "flux_1_schnell",
            projectId = "proj_01",
            promptSummary = "Konark temple sunrise",
            payload = JSONObject().put("prompt", "Konark temple sunrise")
        )
        assertTrue(submitted.isSuccess)
        assertEquals("t2_img_001", submitted.getOrThrow().jobId)

        val polled = workerClient.pollJobStatus("t2_img_001")
        assertTrue(polled.isSuccess)
        assertEquals(Tier2JobStatus.COMPLETED, polled.getOrThrow().status)

        val downloaded = workerClient.downloadValidatedResult("t2_img_001", Tier2TaskType.IMAGE, "scene01.png")
        assertTrue(downloaded.isSuccess)
        assertTrue(downloaded.getOrThrow().exists())

        val corrupt = workerClient.downloadValidatedResult("t2_corrupt", Tier2TaskType.IMAGE, "corrupt.png")
        assertTrue(corrupt.isFailure)
    }

    @Test
    fun ltxAndWan21VideoAdapters_validatePhase23AndMp4FtypHeader() {
        val gateway = HttpsSecureVideoBackendGateway(context)
        val manager = VideoProviderManager(gateway)

        // Default 4-provider Phase 23 contract stays intact while Tier 2 is directly resolvable
        assertEquals(4, manager.allAdapters().size)
        assertEquals(5, manager.allAdaptersIncludingTier2().size)

        val adapter = manager.getAdapter(Tier2OpenSourceVideoAdapter.PROVIDER_ID)
        assertNotNull(adapter)
        assertEquals(2, adapter!!.models.size)

        val req = VideoGenerationRequestSpec(
            projectId = "proj_cinema_01",
            providerId = Tier2OpenSourceVideoAdapter.PROVIDER_ID,
            modelId = Tier2OpenSourceVideoAdapter.MODEL_WAN_2_1_1_3B,
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Cinematic crane shot over Puri coastline at twilight",
            aspectRatio = "16:9",
            durationSeconds = 4,
            resolution = "720p",
            userApprovedPaidGeneration = true
        )
        val validation = manager.validateRequest(req)
        assertTrue(validation is VideoRequestValidationResult.Valid)

        val fakeMp4 = Tier2CloudWorkerClient.validateDownloadedBytes("NOT_MP4".repeat(100).toByteArray(), Tier2TaskType.VIDEO)
        assertFalse(fakeMp4.valid)

        val validMp4Bytes = ByteArray(600).apply {
            this[4] = 'f'.code.toByte()
            this[5] = 't'.code.toByte()
            this[6] = 'y'.code.toByte()
            this[7] = 'p'.code.toByte()
        }
        val validMp4 = Tier2CloudWorkerClient.validateDownloadedBytes(validMp4Bytes, Tier2TaskType.VIDEO)
        assertTrue(validMp4.valid)
    }

    @Test
    fun kokoroTtsAdapter_disclosesOdiaFallbackAndValidatesWavHeader() = runBlocking {
        val gateway = HttpsSecureAudioBackendGateway(context)
        val manager = Phase24AudioProviderManager.createDefault(context, gateway)
        val kokoro = manager.getAdapter(Tier2KokoroTtsAdapter.PROVIDER_ID)
        assertNotNull(kokoro)

        val odiaOutcome = kokoro!!.submitVoiceSynthesis(
            gateway = gateway,
            text = "ନମସ୍କାର ବିକାଶ AI ଷ୍ଟୁଡିଓ",
            language = AudioLanguage.ODIA,
            emotion = VoiceEmotion.SERIOUS,
            archetype = VoiceCharacterArchetype.HERO,
            voiceId = "",
            speakingSpeed = 1.0f,
            pitch = 1.0f,
            idempotencyKey = "k_odia_1",
            userApprovedPaid = true
        )
        assertTrue(odiaOutcome is com.example.audio24.AudioGenerationOutcome.Failed)
        val failed = odiaOutcome as com.example.audio24.AudioGenerationOutcome.Failed
        assertEquals(AudioProviderStatus.NOT_SUPPORTED, failed.status)
        assertTrue(failed.message.contains("Odia", ignoreCase = true))

        val wavHeader = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(56)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(24000)
            putInt(48000)
            putShort(2)
            putShort(16)
        }.array()
        assertTrue(Tier2CloudWorkerClient.validateDownloadedBytes(wavHeader, Tier2TaskType.VOICE).valid)
    }

    @Test
    fun musetalkLipSyncAdapter_enforcesMandatoryLikenessAndVoiceConsent() = runBlocking {
        val gateway = HttpsSecureAudioBackendGateway(context)
        val museTalk = Tier2MuseTalkLipSyncAdapter()

        val blocked = museTalk.submitConsentedMuseTalkJob(
            gateway = gateway,
            sceneNumber = 1,
            characterName = "Hero",
            characterImageRef = "hero.png",
            voiceAudioRef = "hero.wav",
            isRealPersonLikeness = true,
            likenessConsentVerified = false,
            voiceConsentVerified = false,
            consentReferenceId = "",
            idempotencyKey = "ms_1"
        )
        assertTrue(blocked is com.example.audio24.AudioGenerationOutcome.Failed)
        assertTrue((blocked as com.example.audio24.AudioGenerationOutcome.Failed).message.contains("CONSENT_REQUIRED"))
    }

    @Test
    fun zeroCostResourceGate_blocksPaidSpend_andRoutesGpuUnavailableToTier1Fallback() {
        val coordinator = Tier2HybridOrchestrationCoordinator(context, repository)
        val offlineHealth = coordinator.buildControlCenterSnapshot().health

        val paidBlocked = coordinator.evaluatePreJobGate(
            taskType = Tier2TaskType.VIDEO,
            health = offlineHealth,
            estimatedCostInr = 15.0
        )
        assertFalse(paidBlocked.allowed)
        assertEquals("BLOCKED", paidBlocked.routedTier)
        assertTrue(paidBlocked.reason.contains("ZERO_COST_CAP_BLOCKED"))

        val gpuFallback = coordinator.evaluatePreJobGate(
            taskType = Tier2TaskType.VIDEO,
            health = offlineHealth,
            estimatedCostInr = 0.0
        )
        assertFalse(gpuFallback.allowed)
        assertEquals("TIER_1_LOCAL_FALLBACK", gpuFallback.routedTier)
        assertEquals(Tier2JobStatus.GPU_UNAVAILABLE, gpuFallback.resultingJobStatus)
        assertEquals("TIER1_KEN_BURNS_MEDIA3_FALLBACK", gpuFallback.recommendedFallback)
    }

    @Test
    fun jobQueue_pauseRetryCrashRecoveryAndFirestoreUnauthenticatedFailFast() = runBlocking {
        val job = Tier2CloudJobRecord(
            jobId = "t2_recover_01",
            projectId = "proj_01",
            userId = "owner",
            taskType = Tier2TaskType.IMAGE,
            modelId = "flux_1_schnell",
            promptSummary = "Ancient library scene",
            status = Tier2JobStatus.RUNNING
        )
        repository.upsertJobLocal(job)

        // Crash recovery: reloading a RUNNING job from disk recovers it safely to RETRYING
        val freshRepo = Tier2FirestoreJobQueueRepository(context)
        val recovered = freshRepo.getJobLocal("t2_recover_01")
        assertNotNull(recovered)
        assertEquals(Tier2JobStatus.RETRYING, recovered!!.status)

        val paused = freshRepo.pauseJobLocal("t2_recover_01")
        assertEquals(Tier2JobStatus.PAUSED, paused!!.status)

        val retried = freshRepo.markRetryLocal("t2_recover_01")
        assertEquals(Tier2JobStatus.QUEUED, retried!!.status)

        // Firestore sync fails fast cleanly without signInAnonymously when unauthenticated
        val syncResult = freshRepo.syncJobToFirestore(retried)
        assertTrue(syncResult.isFailure)
    }

    @Test
    fun fiveCloudGpuProviders_11StageHybridPipeline_phase25Router_andMasterRegister_verified() = runBlocking {
        val coordinator = Tier2HybridOrchestrationCoordinator(context, repository)
        val snapshot = coordinator.buildControlCenterSnapshot()

        assertEquals(5, snapshot.cloudGpuProviders.size)
        val byProvider = snapshot.cloudGpuProviders.associateBy { it.providerId }
        assertTrue(byProvider["hf_spaces_zerogpu"]!!.persistentHttpsEndpoint)
        assertTrue(byProvider["free_credit_gpu_grants"]!!.persistentHttpsEndpoint)
        assertTrue(byProvider["self_hosted_authorized_gpu"]!!.persistentHttpsEndpoint)
        // Must NEVER claim temporary notebook sessions provide permanent HTTPS endpoints
        assertFalse(byProvider["kaggle_notebooks_gpu"]!!.persistentHttpsEndpoint)
        assertFalse(byProvider["google_colab_free_gpu"]!!.persistentHttpsEndpoint)
        assertEquals(Tier2DeploymentStage.DEPLOYMENT_READY, snapshot.deploymentStage)
        assertFalse(snapshot.realOutputVerification.hasAnyLiveVerifiedOutput)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, snapshot.realOutputVerification.overallStage)
        assertTrue(snapshot.firebaseQueueStatus.databaseIdSummary.isNotBlank())
        assertEquals(11, snapshot.hybridPipelineStages.size)
        assertEquals(0.0, snapshot.actualCostInr, 0.001)
        assertEquals(0.0, snapshot.budgetCapInr, 0.001)
        assertEquals(Tier2TruthLabel.OWNER_SETUP_REQUIRED, snapshot.health.workerStatusLabel)

        val readiness = Tier2GpuWorkerReadiness.inspectStatus(context)
        assertEquals(0.0, readiness.budgetCapInr, 0.001)

        val videoGw = HttpsSecureVideoBackendGateway(context)
        val audioGw = HttpsSecureAudioBackendGateway(context)
        val router = Phase25ProviderRouter(
            context = context,
            geminiGateway = FirebaseAiLogicPhase22Gateway(context, CinemaGeminiAiService()),
            videoProviderManager = VideoProviderManager(videoGw),
            videoBackendGateway = videoGw,
            audioProviderManager = Phase24AudioProviderManager.createDefault(context, audioGw),
            audioBackendGateway = audioGw
        )
        val routes = router.evaluateAllProviders()
        assertTrue(routes.any { it.providerId == "tier2-flux-1-schnell" })
        assertTrue(routes.any { it.providerId == Tier2OpenSourceVideoAdapter.PROVIDER_ID })
        assertTrue(routes.any { it.providerId == Tier2KokoroTtsAdapter.PROVIDER_ID })
        assertTrue(routes.any { it.providerId == Tier2MuseTalkLipSyncAdapter.PROVIDER_ID })

        val (cost, disclosure) = router.buildHonestProjectCostEstimate(Tier2OpenSourceVideoAdapter.PROVIDER_ID, 5)
        assertEquals(0.0, cost!!, 0.001)
        assertTrue(disclosure.contains("₹0.00"))

        val masterAudit = Phase56MasterCompletionRegister.buildLiveMasterAudit(context, Phase55PersistedState())
        val tier2Reg = masterAudit.registerItems.firstOrNull { it.moduleName.contains("Tier 2") }
        assertNotNull(tier2Reg)
        assertEquals(MasterCompletionStatus.OWNER_SETUP_REQUIRED, tier2Reg!!.status)
        assertEquals(0, masterAudit.liveVerifiedCount)
    }

    @Test
    fun supremeAiCeoScreen_tier2GpuTab_rendersControlCenterAndQueuesSafeZeroCostJob() {
        val db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        testDb = db
        val ceoEngine = CeoOrchestrationEngine(database = db)
        val ottEngine = PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = context)
        val empireEngine = Phase41EmpireOsEngine(database = db, ceoEngine = ceoEngine, ottEngine = ottEngine, context = context)
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = db,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        runBlocking { supremeEngine.ensureInitialized() }
        val viewModel = Phase42SupremeAiCeoViewModel(supremeEngine)

        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("ceo42_tab_tier2").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tier2_worker_status_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tier2_probe_health_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tier2_enqueue_test_job_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            repository.loadAllJobs().isNotEmpty()
        }
        val queuedJob = repository.loadAllJobs().first()
        assertEquals(Tier2JobStatus.GPU_UNAVAILABLE, queuedJob.status)
        assertEquals(0.0, queuedJob.actualCostInr, 0.001)
    }

    @Test
    fun encryptedOwnerTokenGenerator_creates256BitTokenInVaultAndNeverExposesRawSecret() {
        val maskedPreview = repository.generateEncryptedOwnerToken()
        val stored = repository.loadBearerToken()

        assertNotNull(stored)
        assertTrue(stored!!.startsWith("bk_t2_"))
        assertTrue(stored.length >= 48)
        assertTrue(repository.loadConfig().hasBearerTokenConfigured)
        // Masked preview must never leak the full raw token
        assertFalse(maskedPreview.contains(stored))
        assertTrue(maskedPreview.contains("..."))
        assertTrue(maskedPreview.contains("Encrypted Vault"))
    }

    @Test
    fun tenPillarAutonomousQaEngine_verifiesAll10PillarsAndDistinguishesEnvironments() {
        val report = Tier2AutonomousCinemaQaEngine(context).runAll10Pillars()

        assertEquals(10, report.pillars.size)
        assertEquals(0, report.failedCount)
        assertEquals(0, report.liveVerifiedCount)
        assertEquals(0.0, report.actualSpentInr, 0.001)
        assertTrue(report.executionEnvironmentLabel.contains("HEADLESS_JVM_ROBOLECTRIC"))

        // Pillar 7 (MediaCodec rendering) must truthfully report BLOCKED in headless JVM
        val renderPillar = report.pillars.first { it.pillarNumber == 7 }
        assertEquals(Tier2DeploymentStage.BLOCKED, renderPillar.status)

        // Pillar 1, 2, 4 (Cloud GPU FLUX/LTX/MuseTalk) must report OWNER_SETUP_REQUIRED
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.pillars.first { it.pillarNumber == 1 }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.pillars.first { it.pillarNumber == 2 }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.pillars.first { it.pillarNumber == 4 }.status)

        // Pillar 9 (Security) and Pillar 10 (Device Compatibility) must distinguish JVM/Phone-Tablet vs Browser/Emulator/Physical
        assertEquals(Tier2DeploymentStage.TESTED, report.pillars.first { it.pillarNumber == 9 }.status)
        val compat = report.pillars.first { it.pillarNumber == 10 }
        assertEquals(Tier2DeploymentStage.TESTED, compat.status)
        assertTrue(compat.evidence.contains("Desktop Browser BLOCKED"))
        assertTrue(compat.evidence.contains("Physical Device PENDING"))
    }

    @Test
    fun twelveStageOneClickShortFilmVerifier_producesRealVerifiedWavAndNeverFabricatesMp4() {
        val report = Tier2OneClickShortFilmVerifier(context).run12StageVerification()

        assertEquals(12, report.stages.size)
        assertEquals(0.0, report.actualSpentInr, 0.001)
        assertEquals(Tier2DeploymentStage.BLOCKED, report.overallStatus)
        assertTrue(report.gpuModelUsed.contains("NONE"))

        // Stage 9 must synthesize a real 2.0s 44.1kHz mono PCM16 WAV (~176,444 bytes) with valid RIFF/WAVE header & SHA-256
        val musicStage = report.stages.first { it.stageNumber == 9 }
        assertEquals(Tier2DeploymentStage.TESTED, musicStage.status)
        assertNotNull(musicStage.outputFilePath)
        assertNotNull(musicStage.outputSha256)
        assertEquals(64, musicStage.outputSha256!!.length)
        assertEquals(176_444L, musicStage.outputSizeBytes)
        val wavFile = File(musicStage.outputFilePath!!)
        assertTrue(wavFile.exists())
        assertTrue(Tier2CloudWorkerClient.validateDownloadedBytes(wavFile.readBytes(), Tier2TaskType.VOICE).valid)

        // Cloud GPU stages (5, 6, 8) must remain honestly OWNER_SETUP_REQUIRED with zero fake outputs
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.stages.first { it.stageNumber == 5 }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.stages.first { it.stageNumber == 6 }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, report.stages.first { it.stageNumber == 8 }.status)

        // Rendering & Actual MP4 Export (11, 12) must remain honestly BLOCKED on headless JVM with zero fake MP4
        val renderStage = report.stages.first { it.stageNumber == 11 }
        val mp4Stage = report.stages.first { it.stageNumber == 12 }
        assertEquals(Tier2DeploymentStage.BLOCKED, renderStage.status)
        assertEquals(Tier2DeploymentStage.BLOCKED, mp4Stage.status)
        assertEquals(null, mp4Stage.outputFilePath)
    }

    @Test
    fun phase23_firestoreJobPayload_stripsNullsClampsNegativesAndMatchesSecurityRulesKeys() {
        val job = Tier2CloudJobRecord(
            jobId = "job_p23_parity_01",
            projectId = "proj_p23_01",
            userId = "ignored_local_uid",
            taskType = Tier2TaskType.VIDEO,
            modelId = "ltx_video",
            promptSummary = "Dawn over Konark temple",
            status = Tier2JobStatus.QUEUED,
            providerId = "",
            attempts = -3,
            outputMimeType = null,
            outputSizeBytes = -100L,
            outputSha256 = null,
            fallbackRecommendation = null,
            errorMessage = null,
            estimatedCostInr = -10.0,
            actualCostInr = -5.0
        )
        val payload = repository.buildFirestoreJobPayload(
            uid = "uid_verified_owner",
            safeProjectId = "proj_p23_01",
            job = job
        )

        val allowedRulesKeys = setOf(
            "jobId", "userId", "projectId", "tier", "taskType",
            "modelId", "promptSummary", "status", "providerId",
            "attempts", "outputMimeType", "outputSizeBytes", "outputSha256",
            "fallbackRecommendation", "errorMessage",
            "estimatedCostInr", "actualCostInr", "updatedAt"
        )
        assertTrue(payload.keys.all { it in allowedRulesKeys })
        assertFalse(payload.containsKey("outputMimeType"))
        assertFalse(payload.containsKey("outputSha256"))
        assertFalse(payload.containsKey("fallbackRecommendation"))
        assertFalse(payload.containsKey("errorMessage"))
        assertEquals("uid_verified_owner", payload["userId"])
        assertEquals("TIER_2_CLOUD_GPU", payload["tier"])
        assertEquals("hf_spaces_zerogpu", payload["providerId"])
        assertEquals(0, payload["attempts"])
        assertEquals(0L, payload["outputSizeBytes"])
        assertEquals(0.0, payload["estimatedCostInr"])
        assertEquals(0.0, payload["actualCostInr"])
    }

    private fun buildInterceptedClient(handler: (okhttp3.Request) -> Response): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()

    private fun jsonResponse(req: okhttp3.Request, code: Int, body: String): Response =
        Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "ERR")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    private fun binaryResponse(req: okhttp3.Request, mime: String, bytes: ByteArray): Response =
        Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(bytes.toResponseBody(mime.toMediaType()))
            .build()
}
