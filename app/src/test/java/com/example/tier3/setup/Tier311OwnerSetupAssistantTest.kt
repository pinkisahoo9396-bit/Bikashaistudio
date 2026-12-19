package com.example.tier3.setup

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.Phase57HonestStatus
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier2.Tier2TaskType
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
 * TIER 3.1.1 — AUTONOMOUS OWNER SETUP ASSISTANT, FREE GPU ACTIVATION & ANDROID CLOUD LAB TEST SUITE.
 *
 * Verifies:
 * 1. Honest unconfigured snapshot: ₹0.00 cap, no-secrets-in-chat policy, 5 Free GPU options (explicit
 *    no-card vs Modal card disclosure), 5 model adapters (FLUX/LTX/Wan 2.1/Kokoro/MuseTalk), and
 *    false claims blocked for live GPU, KVM emulator, and physical Android device on JVM.
 * 2. Safe auto-preparation generates a 256-bit Bearer token inside local EncryptedSharedPreferences
 *    without exposing raw token in returned summary or Room audit logs.
 * 3. HTTPS `/health` probing parses real GPU & per-model JSON, enforces ₹0.00 spend cap (rejects any
 *    worker reporting spend > ₹0.00), and blocks cleartext HTTP/loopback endpoints.
 * 4. Real GPU inference verification validates binary magic headers (PNG) + SHA-256 before setting
 *    LIVE_VERIFIED, and rejects corrupt non-PNG bytes honestly without falsely claiming LIVE_VERIFIED.
 * 5. Android Cloud Lab strictly separates KVM Emulator (Job 6) from Physical Device (Job 7), and all
 *    3 automated blockers expose technicalCause, preparedFiles, Hindi owner actions & verification rules.
 * 6. Integrated Compose UI inside Supreme AI CEO Tab 7 (Blocker Control Center) renders the Hindi guide,
 *    security shield, and executes Auto-Prepare & Live GPU Verification buttons cleanly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier311OwnerSetupAssistantTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var tier2Repo: Tier2FirestoreJobQueueRepository
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        File(context.filesDir, "tier2_outputs").deleteRecursively()
        File(context.filesDir, "qa57_ci_evidence.json").delete()

        tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)

        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        viewModelStore?.clear()
        viewModelStore = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun buildSetupSnapshot_enforcesZeroBudgetCap_noSecretsInChat_andHonestOfflineStatuses() {
        val engine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        val snap = engine.buildSetupSnapshot()

        assertEquals(0.0, snap.budgetCapInr, 0.0001)
        assertEquals(0.0, snap.actualCostInr, 0.0001)
        assertTrue(snap.paidBillingBlocked)
        assertTrue(snap.neverAskSecretsInChatEnforced)
        assertFalse(snap.workerEndpointConfigured)
        assertFalse(snap.bearerTokenStoredInVault)
        assertFalse(snap.liveGpuInferenceVerified)
        assertFalse(snap.emulatorVerificationPassed)
        assertFalse(snap.physicalDeviceVerificationPassed)

        // All 5 Free GPU services audited with honest card vs no-card disclosure
        assertEquals(5, snap.freeGpuOptions.size)
        val hfZeroGpu = snap.freeGpuOptions.first { it.id == "hf_spaces_zerogpu" }
        assertFalse(hfZeroGpu.requiresCreditCard)
        assertTrue(hfZeroGpu.permanentHttpsSupported)
        assertTrue(hfZeroGpu.recommendedForZeroRupee)

        val modal = snap.freeGpuOptions.first { it.id == "modal_starter_conditional" }
        assertTrue(modal.requiresCreditCard)
        assertFalse(modal.recommendedForZeroRupee)

        // All 5 required Cinema AI models present with accurate licenses
        val modelIds = snap.modelAvailability.map { it.modelId }.toSet()
        assertTrue(modelIds.containsAll(setOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync")))
        assertEquals("LTXV Open Weights License", snap.modelAvailability.first { it.modelId == "ltx_video" }.licenseName)
        assertEquals(10240, snap.modelAvailability.first { it.modelId == "wan_2_1" }.minVramMb)
        assertTrue(snap.modelAvailability.first { it.modelId == "musetalk_lipsync" }.consentRequired)
        assertTrue(snap.modelAvailability.none { it.realInferenceVerified })

        // Simple Hindi step-by-step guide covers all 8 setup steps + OTP/password secret safety
        assertTrue(snap.simpleHindiStepByStepGuide.size >= 8)
        val joinedGuide = snap.simpleHindiStepByStepGuide.joinToString("\n")
        assertTrue(joinedGuide.contains("पासवर्ड") && joinedGuide.contains("OTP"))
        assertTrue(joinedGuide.contains("huggingface.co/join"))
        assertTrue(joinedGuide.contains("ZeroGPU"))
        assertTrue(joinedGuide.contains("BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip"))
        assertTrue(joinedGuide.contains("TIER2_WORKER_AUTH_TOKENS"))
        assertTrue(joinedGuide.contains("Embed this Space"))
        assertTrue(joinedGuide.contains("TIER2_WORKER_URL"))
        assertTrue(joinedGuide.contains("live_gpu_acceptance_probe.py"))
        assertTrue(joinedGuide.contains("Final Verification Report"))
        assertTrue(snap.preparedDeploymentFiles.contains("BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip"))
        assertTrue(snap.preparedDeploymentFiles.contains("tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py"))
    }

    @Test
    fun runSafeAutoPreparation_generatesEncryptedVaultToken_withoutLeakingRawSecret() = runBlocking {
        val engine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        assertFalse(engine.buildSetupSnapshot().bearerTokenStoredInVault)

        val (updatedSnap, actionMessage) = engine.runSafeAutoPreparation()
        val storedToken = tier2Repo.loadBearerToken()

        assertTrue(updatedSnap.bearerTokenStoredInVault)
        assertNotNull(storedToken)
        assertTrue(storedToken!!.startsWith("bk_t2_"))
        assertTrue(storedToken.length >= 40)

        // Raw secret MUST NEVER appear in UI message or Room audit log
        assertFalse(actionMessage.contains(storedToken))
        val auditLogs = database.phase42CeoAuditLogDao().getAll()
        assertTrue(auditLogs.any { it.category == "TIER311_AUTO_PREP" })
        assertTrue(auditLogs.none { it.summaryEnglish.contains(storedToken) || it.summaryHindi.contains(storedToken) })
    }

    @Test
    fun probeWorkerHealthAndModels_parsesFreeGpuModels_andRejectsBudgetCapViolation() = runBlocking {
        tier2Repo.saveWorkerEndpoint("https://bikash-ai-studio-worker.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken("bk_t2_valid_test_token_1234567890")

        var reportedSpentInr = 0.0
        val mockHealthClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                assertEquals("Bearer bk_t2_valid_test_token_1234567890", req.header("Authorization"))
                val models = JSONArray()
                    .put(JSONObject().put("adapter_id", "flux_1_schnell").put("model_name", "FLUX.1-schnell").put("task_type", "IMAGE").put("min_vram_mb", 12288).put("runtime_ready", true).put("license_name", "Apache-2.0"))
                    .put(JSONObject().put("adapter_id", "ltx_video").put("model_name", "LTX-Video").put("task_type", "VIDEO").put("min_vram_mb", 12288).put("runtime_ready", true).put("license_name", "Apache-2.0"))
                    .put(JSONObject().put("adapter_id", "wan_2_1").put("model_name", "Wan 2.1").put("task_type", "VIDEO").put("min_vram_mb", 16384).put("runtime_ready", true).put("license_name", "Apache-2.0"))
                    .put(JSONObject().put("adapter_id", "kokoro_tts").put("model_name", "Kokoro TTS").put("task_type", "VOICE").put("min_vram_mb", 2048).put("runtime_ready", true).put("license_name", "Apache-2.0"))
                    .put(JSONObject().put("adapter_id", "musetalk_lipsync").put("model_name", "MuseTalk").put("task_type", "LIP_SYNC").put("min_vram_mb", 8192).put("runtime_ready", false).put("license_name", "MIT"))
                val body = JSONObject()
                    .put("status", "ok")
                    .put("auth_configured", true)
                    .put("gpu", JSONObject().put("gpu_available", true).put("gpu_name", "NVIDIA H200 ZeroGPU").put("vram_free_mb", 70000))
                    .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", reportedSpentInr))
                    .put("models", models)
                    .toString()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val engine = Tier311OwnerSetupAssistantEngine(
            database = database,
            context = context,
            httpClient = mockHealthClient
        )

        // 1) ₹0.00 spend passes and reports per-model runtime_ready honestly (still NOT LIVE_VERIFIED until real inference runs)
        val okRes = engine.probeWorkerHealthAndModels()
        assertTrue(okRes.isSuccess)
        val snap = okRes.getOrThrow()
        assertTrue(snap.workerHealthReachable)
        assertTrue(snap.workerGpuDetected)
        assertEquals("NVIDIA H200 ZeroGPU", snap.workerGpuName)
        assertEquals(70000, snap.workerVramFreeMb)
        assertFalse(snap.liveGpuInferenceVerified)
        assertEquals(Phase57HonestStatus.PENDING, snap.modelAvailability.first { it.modelId == "flux_1_schnell" }.honestStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, snap.modelAvailability.first { it.modelId == "musetalk_lipsync" }.honestStatus)

        // 2) Any worker reporting > ₹0.00 spend MUST be rejected with SecurityException
        reportedSpentInr = 12.50
        val budgetFailRes = engine.probeWorkerHealthAndModels()
        assertTrue(budgetFailRes.isFailure)
        assertTrue(budgetFailRes.exceptionOrNull()?.message.orEmpty().contains("BUDGET_CAP_VIOLATION"))
    }

    @Test
    fun verifyRealGpuInference_requiresMagicByteValidatedBinary_andRejectsCorruptPayload() = runBlocking {
        // 1) Unconfigured worker returns OWNER_SETUP_REQUIRED honestly
        val unconfiguredEngine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        val unconfiguredRes = unconfiguredEngine.verifyRealGpuInference()
        assertFalse(unconfiguredRes.verified)
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, unconfiguredRes.honestStatus)

        // Configure HTTPS worker & token
        tier2Repo.saveWorkerEndpoint("https://bikash-ai-studio-worker.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken("bk_t2_valid_test_token_9876543210")

        // Valid 64-byte PNG header payload vs corrupt non-PNG bytes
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
        val corruptBytes = "NOT_A_REAL_PNG_FILE_JUST_TEXT_1234567890".toByteArray()
        var returnValidBinary = false

        val wireClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                when {
                    path.endsWith("/v1/generate/image") -> {
                        val jobJson = JSONObject()
                            .put("job_id", "job_t311_flux_01")
                            .put("project_id", "tier311_live_verify")
                            .put("user_id", "owner")
                            .put("task_type", "IMAGE")
                            .put("model_id", "flux_1_schnell")
                            .put("status", "COMPLETED")
                            .put("provider_id", "hf_spaces_zerogpu")
                            .put("estimated_cost_inr", 0.0)
                            .put("actual_cost_inr", 0.0)
                            .toString()
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(jobJson.toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    path.endsWith("/v1/jobs/job_t311_flux_01/result") -> {
                        val payload = if (returnValidBinary) validPngBytes else corruptBytes
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(payload.toResponseBody("image/png".toMediaType()))
                            .build()
                    }
                    else -> {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(404)
                            .message("Not Found")
                            .body("{}".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                }
            })
            .build()

        val engine = Tier311OwnerSetupAssistantEngine(
            database = database,
            context = context,
            httpClient = wireClient
        )

        // 2) Corrupt non-PNG payload MUST fail binary validation & NOT mark LIVE_VERIFIED
        returnValidBinary = false
        val corruptResult = engine.verifyRealGpuInference(Tier2TaskType.IMAGE, "flux_1_schnell")
        assertFalse(corruptResult.verified)
        assertEquals(Phase57HonestStatus.FAIL, corruptResult.honestStatus)
        assertFalse(engine.buildSetupSnapshot().liveGpuInferenceVerified)

        // 3) Valid PNG magic-byte payload passes SHA-256 verification and marks LIVE_VERIFIED at ₹0.00
        returnValidBinary = true
        val validResult = engine.verifyRealGpuInference(Tier2TaskType.IMAGE, "flux_1_schnell")
        assertTrue(validResult.verified)
        assertEquals(Phase57HonestStatus.LIVE_VERIFIED, validResult.honestStatus)
        assertEquals("image/png", validResult.outputMimeType)
        assertEquals(64L, validResult.outputSizeBytes)
        assertEquals(64, validResult.outputSha256?.length)
        assertEquals(0.0, validResult.actualCostInr, 0.0001)
        assertTrue(engine.buildSetupSnapshot().liveGpuInferenceVerified)
    }

    @Test
    fun androidCloudLab_strictlySeparatesEmulatorFromPhysicalDevice_andBlockersExposeStructuredPlan() {
        val engine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        val snap = engine.buildSetupSnapshot()

        assertEquals(2, snap.androidCloudLabTracks.size)
        val kvmTrack = snap.androidCloudLabTracks.first { it.environmentType == "EMULATOR_KVM" }
        val ftlTrack = snap.androidCloudLabTracks.first { it.environmentType == "PHYSICAL_DEVICE_FTL" }

        assertTrue(kvmTrack.coversApkInstall && kvmTrack.coversMediaCodecMp4 && kvmTrack.coversExoPlayerPlayback && kvmTrack.coversGalleryExport)
        assertTrue(ftlTrack.coversApkInstall && ftlTrack.coversGoogleSignIn && ftlTrack.coversFirestoreSync && ftlTrack.coversMediaCodecMp4)
        assertTrue(ftlTrack.secretRequired.contains("GCP_SA_KEY"))
        assertTrue(ftlTrack.secretRequired.contains("NEVER paste in chat"))
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, kvmTrack.currentStatus)
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, ftlTrack.currentStatus)

        assertEquals(3, snap.automatedBlockers.size)
        snap.automatedBlockers.forEach { blocker ->
            assertTrue(blocker.technicalCause.isNotBlank())
            assertTrue(blocker.preparedFiles.isNotEmpty())
            assertTrue(blocker.safeAutoStepsCompleted.isNotEmpty())
            assertTrue(blocker.exactOwnerActionEnglish.isNotBlank())
            assertTrue(blocker.exactOwnerActionHindi.isNotBlank())
            assertTrue(blocker.autoVerificationRule.isNotBlank())
        }
        assertTrue(snap.preparedDeploymentFiles.contains("tier2-cloud-worker/deploy/HF_SPACE_README.md"))
        assertTrue(snap.preparedDeploymentFiles.contains("docs/OWNER_SETUP_HINDI_GUIDE.md"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun supremeAiCeoScreen_blockerTab_rendersTier311SetupAssistant_andExecutesAutoPrepareAndVerify() {
        val ceoEngine = CeoOrchestrationEngine(database = database)
        val ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        val empireEngine = Phase41EmpireOsEngine(database = database, ceoEngine = ceoEngine, ottEngine = ottEngine, context = context)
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

        // Open Tab 7: Blocker Control Center (where Tier 3.1.1 Autonomous Owner Setup Assistant lives)
        composeRule.onNodeWithTag("ceo42_tab_blockers").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("setup311_assistant_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("setup311_no_secrets_in_chat_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("setup311_hindi_guide_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("setup311_probe_command_hint").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("setup311_final_verification_report").performScrollTo().assertIsDisplayed()

        // Tap Auto-Prepare Safe Setup -> generates local encrypted token at ₹0.00
        composeRule.onNodeWithTag("setup311_auto_prepare_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.ownerSetup311?.bearerTokenStoredInVault == true
        }
        assertTrue(viewModel.uiState.value.ownerSetup311?.bearerTokenStoredInVault == true)
        assertEquals(0.0, viewModel.uiState.value.ownerSetup311?.actualCostInr ?: -1.0, 0.0001)

        // Tap Verify Live GPU -> honestly reports OWNER_SETUP_REQUIRED without crashing or faking success
        composeRule.onNodeWithTag("setup311_verify_inference_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.ownerSetup311LastInference != null
        }
        composeRule.onNodeWithTag("setup311_last_inference_result").performScrollTo().assertIsDisplayed()
        val inf = viewModel.uiState.value.ownerSetup311LastInference!!
        assertFalse(inf.verified)
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, inf.honestStatus)
        assertEquals(0.0, inf.actualCostInr, 0.0001)
    }

    @Test
    fun mission69Phase2Diagnostics_andLiveActivation_failClosedAndNeverLeakToken() = runBlocking {
        val engine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        val diagUnconfigured = engine.detectZeroGpuReadinessDiagnostics()
        assertEquals("OWNER_SETUP_REQUIRED", diagUnconfigured["status"])
        assertEquals(false, diagUnconfigured["hf_space_url_detected"])
        assertEquals(false, diagUnconfigured["worker_auth_configured"])
        assertEquals(0.0, diagUnconfigured["budget_cap_inr"])

        val activationUnconfigured = engine.runMission69Phase2LiveActivation()
        assertEquals(1, activationUnconfigured.size)
        assertFalse(activationUnconfigured[0].verified)
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, activationUnconfigured[0].honestStatus)

        val secret = "bk_super_secret_token_never_expose_123456"
        tier2Repo.saveWorkerEndpoint("https://owner-bikash-zerogpu.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken(secret)

        val diagConfigured = engine.detectZeroGpuReadinessDiagnostics()
        assertEquals(true, diagConfigured["hf_space_url_detected"])
        assertEquals(true, diagConfigured["https_endpoint_valid"])
        assertEquals(true, diagConfigured["worker_auth_configured"])
        assertFalse(diagConfigured.toString().contains(secret))
    }
}
