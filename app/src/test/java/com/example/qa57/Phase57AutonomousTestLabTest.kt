package com.example.qa57

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.qa55.Phase55MayaviTestingViewModel
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.ui.screens.Phase55MayaviTestingScreen
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

/**
 * PHASE 57 — SUPREME AUTONOMOUS REAL DEVICE TESTING, CLOUD ANDROID LAB,
 * LIVE MP4 VERIFICATION, TIER 2 GPU QA, BUG DOCTOR & CONTROL CENTER VERIFICATION SUITE.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase57AutonomousTestLabTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var tier2Repo: Tier2FirestoreJobQueueRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "qa57_isolated_test_videos").deleteRecursively()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)
    }

    @Test
    fun phase57TestLab_auditsAll10DeviceProfiles12Domains_neverFabricatesMp4OrPhysicalDeviceOnJvm() = runBlocking {
        val engine = Phase57AutonomousTestLabEngine(context, tier2Repository = tier2Repo)
        val snapshot = engine.runFullAutonomousQaLab()

        // 1. All 10 Android Device Lab profiles present (Phone Small/Std/Large, Tablet Port/Land, Split-Screen, Low-Mem, High-Density, API 28, API 35)
        assertEquals(10, snapshot.deviceLabProfiles.size)
        assertTrue(snapshot.deviceLabProfiles.any { it.formFactor == "LOW_MEMORY" && it.ramMb == 1536 })
        assertTrue(snapshot.deviceLabProfiles.any { it.splitScreenMode })
        assertTrue(snapshot.deviceLabProfiles.any { it.densityBucket == "xxxhdpi" })
        assertTrue(snapshot.deviceLabProfiles.any { it.apiLevel == 28 })

        // 2. Strict honesty: NEVER claim physical device tested or LIVE_VERIFIED on headless JVM
        assertFalse(snapshot.physicalDeviceActuallyTested)
        assertEquals(0, snapshot.liveVerifiedCount)
        assertEquals(0, snapshot.failCount)
        assertEquals(0.0, snapshot.actualCostInr, 0.001)
        assertEquals(0.0, snapshot.budgetCapInr, 0.001)

        // 3. Isolated 30s QA MP4, ExoPlayer & Gallery must honestly be BLOCKED on headless JVM with zero dummy MP4
        assertEquals(Phase57QaMediaPipelineVerifier.QA_PROJECT_ID, snapshot.qaMediaPipeline.qaProjectId)
        assertTrue(snapshot.qaMediaPipeline.qaOutputLabel.contains("QA TEST VIDEO"))
        assertEquals(Phase57HonestStatus.BLOCKED, snapshot.qaMediaPipeline.mp4GenerationStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, snapshot.qaMediaPipeline.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, snapshot.qaMediaPipeline.galleryExportStatus)
        assertFalse(snapshot.qaMediaPipeline.dummyMp4Fabricated)
        assertNull(snapshot.qaMediaPipeline.actualFilePath)

        // 4. Tier 2 GPU Worker must honestly be OWNER_SETUP_REQUIRED when unconfigured, while SHA-256 validators & queue parity PASS
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, snapshot.tier2GpuAudit.workerHealthStatus)
        assertEquals(Phase57HonestStatus.PASS, snapshot.tier2GpuAudit.sha256BinaryValidationStatus)
        assertEquals(Phase57HonestStatus.PASS, snapshot.tier2GpuAudit.firestoreQueueSyncStatus)

        // 5. All 12 core dashboard domains carry environment, UTC ISO timestamp, evidence, and logs
        assertEquals(12, snapshot.domainCards.size)
        snapshot.domainCards.forEach { card ->
            assertTrue(card.testEnvironment.contains("HEADLESS_JVM_ROBOLECTRIC"))
            assertTrue(card.timestampIso.endsWith("Z"))
            assertTrue(card.evidence.isNotBlank())
            assertTrue(card.logLines.isNotEmpty())
        }
        assertTrue(snapshot.verifiedFixedBugs.size >= 3)
        assertTrue(snapshot.latestReportSummaryText.contains("PHASE 57 SUPREME AUTONOMOUS QA REPORT"))
    }

    @Test
    fun qaMediaPipeline_withReal30sIsoBmffH264AacHarness_verifiesMp4ExoPlayerAndScopedGallery_andRejectsCorruptFile() = runBlocking {
        val valid30sComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                outputDirectory.mkdirs()
                val out = File(outputDirectory, request.outputFileName)
                val validIsoMp4 = ByteArray(1024).apply {
                    this[3] = 24
                    "ftypisom".toByteArray().copyInto(this, 4)
                    "moov".toByteArray().copyInto(this, 32)
                    "avc1".toByteArray().copyInto(this, 64)
                    "mp4a".toByteArray().copyInto(this, 96)
                }
                out.writeBytes(validIsoMp4)
                return CompositionExecutionResult.Success(
                    outputFile = out,
                    fileSizeBytes = out.length(),
                    durationMs = 30_000L,
                    engineUsed = "Media3-QA57-TestHarness"
                )
            }
        }
        val verifiedExoPlayer = object : QaExoPlayerPlaybackVerifier {
            override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double) =
                QaExoPlayerVerificationResult(
                    status = Phase57HonestStatus.PASS,
                    openedInExoPlayer = true,
                    playedStartToEnd = true,
                    audioTrackActive = true,
                    pauseResumeSeekSupported = true,
                    reportedDurationSeconds = 30.0,
                    fatalError = null,
                    detail = "ExoPlayer test harness verified 30.0s playback, audio, pause, resume, and seek."
                )
        }
        val verifiedGallery = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                sdkInt = 34,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready (Android 10+)",
                statusDetail = "Zero runtime permissions required."
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/57001",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio/$displayName"
                )
        }

        val verifier = Phase57QaMediaPipelineVerifier(
            context = context,
            compositionExecutor = valid30sComposer,
            exoPlayerVerifier = verifiedExoPlayer,
            galleryExporter = verifiedGallery
        )
        val report = verifier.runReal30SecondQaVerification()

        assertEquals(Phase57HonestStatus.PASS, report.mp4GenerationStatus)
        assertEquals(Phase57HonestStatus.PASS, report.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.PASS, report.galleryExportStatus)
        assertTrue(report.h264VideoStreamVerified)
        assertTrue(report.aacAudioStreamVerified)
        assertTrue(report.avSyncVerified)
        assertTrue(report.validIsoBmffContainer)
        assertFalse(report.dummyMp4Fabricated)
        assertEquals(30.0, report.actualDurationSeconds, 0.01)
        assertEquals(64, report.sha256Checksum?.length)
        assertTrue(report.exoPlayerControlsVerified.containsAll(listOf("OPEN_IN_EXOPLAYER", "PLAY_START_TO_END", "AUDIO_ACTIVE", "PAUSE", "RESUME", "SEEK")))
        assertEquals("Movies/BikashAIStudio", report.galleryDestinationFolder)
        assertNotNull(report.galleryContentUri)

        // Now verify corrupt MP4 is rejected cleanly with FAIL (never promoted to PASS)
        val corruptComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                outputDirectory.mkdirs()
                val bad = File(outputDirectory, request.outputFileName).apply { writeText("CORRUPT_NOT_MP4") }
                return CompositionExecutionResult.Success(bad, bad.length(), 30_000L, "CorruptHarness")
            }
        }
        val corruptReport = Phase57QaMediaPipelineVerifier(context, compositionExecutor = corruptComposer).runReal30SecondQaVerification()
        assertEquals(Phase57HonestStatus.FAIL, corruptReport.mp4GenerationStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, corruptReport.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, corruptReport.galleryExportStatus)
        assertFalse(corruptReport.validIsoBmffContainer)
    }

    @Test
    fun tier2GpuLiveAudit_probesConfiguredHttpsWorkerHealthAndHonorsZeroCostCap() = runBlocking {
        val token = "bikash_phase57_secure_worker_token_99"
        tier2Repo.saveWorkerEndpoint("https://bikash-tier2.hf.space", "hf_spaces_zerogpu")
        tier2Repo.saveBearerToken(token)

        val mockHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val body = JSONObject()
                    .put("status", "HEALTHY")
                    .put("auth_configured", true)
                    .put(
                        "gpu",
                        JSONObject()
                            .put("gpu_available", true)
                            .put("gpu_name", "NVIDIA L4 24GB")
                            .put("vram_total_mb", 24576)
                            .put("vram_free_mb", 22000)
                    )
                    .put("resources", JSONObject().put("storage_dir_used_mb", 20.0).put("storage_limit_mb", 4096))
                    .put("budget", JSONObject().put("budget_cap_inr", 0.0).put("actual_spent_inr", 0.0))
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

        val client = Tier2CloudWorkerClient(context, tier2Repo, mockHttp)
        val engine = Phase57AutonomousTestLabEngine(context, tier2Repository = tier2Repo, tier2Client = client)
        val snap = engine.runFullAutonomousQaLab()

        assertEquals(Phase57HonestStatus.LIVE_VERIFIED, snap.tier2GpuAudit.workerHealthStatus)
        assertTrue(snap.tier2GpuAudit.endpointConfigured)
        assertTrue(snap.tier2GpuAudit.bearerTokenConfigured)
        // MuseTalk remains consent-gated OWNER_SETUP_REQUIRED
        assertEquals(Phase57HonestStatus.OWNER_SETUP_REQUIRED, snap.tier2GpuAudit.lipSyncMuseTalkStatus)
    }

    @Test
    fun autonomousBugDoctor_diagnosesStackTraces_rejectsTestWeakening_andLocksPrivilegedActionsForOwner() {
        val doctor = Phase57AutonomousBugDoctor()

        // Must strictly REJECT any proposal that weakens/skips/deletes tests
        val unsafeWeakening = doctor.evaluateRepairSafety("Skip test with @Ignore to get green CI", weakensOrDeletesTests = true)
        assertFalse(unsafeWeakening.allowed)
        assertTrue(unsafeWeakening.reason.contains("REJECTED_UNSAFE"))

        // Must lock destructive DB migrations, security-rule changes, prod deploy & paid services behind Owner Approval
        val dbLock = doctor.evaluateRepairSafety("Add fallbackToDestructiveMigration()", touchesDestructiveDbMigration = true)
        assertFalse(dbLock.allowed)
        assertTrue(dbLock.requiresOwnerApproval)
        assertEquals("DESTRUCTIVE_DB_MIGRATION", dbLock.ownerApprovalGateType)

        val rulesLock = doctor.evaluateRepairSafety("Modify firestore.rules", touchesSecurityRules = true)
        assertFalse(rulesLock.allowed)
        assertTrue(rulesLock.requiresOwnerApproval)
        assertEquals("SECURITY_RULES_CHANGE", rulesLock.ownerApprovalGateType)

        val paidLock = doctor.evaluateRepairSafety("Enable billing for paid GPU", activatesPaidService = true)
        assertFalse(paidLock.allowed)
        assertTrue(paidLock.requiresOwnerApproval)
        assertEquals("PAID_SERVICE", paidLock.ownerApprovalGateType)

        // Safe isolated bug fix allowed
        val safeFix = doctor.evaluateRepairSafety("Fix null Media3 database pointer and add regression assertion", touchesTests = true)
        assertTrue(safeFix.allowed)
        assertFalse(safeFix.requiresOwnerApproval)

        // Stack trace root-cause diagnosis
        val diagnoses = doctor.diagnoseSignals(
            domainCards = emptyList(),
            rawFailureLogs = listOf("java.lang.OutOfMemoryError: Failed to allocate 64MB bitmap on low memory profile")
        )
        assertTrue(diagnoses.any { it.rootCause.contains("low-RAM", ignoreCase = true) && it.status == "DIAGNOSED" })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun supremeQaControlCenter_phase57CloudLabTab_rendersAndExecutesAuditOnPhone() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = Phase55MayaviTestingViewModel(app)

        composeRule.setContent {
            DarkCinematicTheme {
                Phase55MayaviTestingScreen(onBack = {}, viewModel = vm)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.report != null && vm.uiState.value.phase57Snapshot != null && !vm.uiState.value.isRunning
        }

        composeRule.onNodeWithTag("phase55_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phase57_cloud_lab_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("phase57_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("phase57_run_cloud_lab_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isRunning && vm.uiState.value.phase57Snapshot != null
        }
        assertEquals(10, vm.uiState.value.phase57Snapshot!!.deviceLabProfiles.size)
        assertEquals(12, vm.uiState.value.phase57Snapshot!!.domainCards.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun supremeQaControlCenter_phase57CloudLabTab_rendersCleanlyOnTabletLandscape() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = Phase55MayaviTestingViewModel(app)

        composeRule.setContent {
            DarkCinematicTheme {
                Phase55MayaviTestingScreen(onBack = {}, viewModel = vm)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.report != null && !vm.uiState.value.isRunning
        }

        composeRule.onNodeWithTag("phase55_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase57_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("phase57_latest_apk_card").assertIsDisplayed()
    }

    @Test
    fun phase57CiEvidenceWriter_enforcesDebugOnlyIntentGuard_andWritesValidSecretFreeJson() = runBlocking {
        val triggerIntent = android.content.Intent().putExtra(Phase57CiEvidenceWriter.EXTRA_PHASE57_AUTO_RUN, true)
        val plainIntent = android.content.Intent()

        // Release builds MUST strictly block automated CI trigger
        assertFalse(Phase57CiEvidenceWriter.shouldTriggerAutoRun(triggerIntent, isDebugBuild = false))
        assertFalse(Phase57CiEvidenceWriter.shouldTriggerAutoRun(plainIntent, isDebugBuild = true))
        assertFalse(Phase57CiEvidenceWriter.shouldTriggerAutoRun(null, isDebugBuild = true))
        assertTrue(Phase57CiEvidenceWriter.shouldTriggerAutoRun(triggerIntent, isDebugBuild = true))

        val secretToken = "super_secret_bearer_token_do_not_leak_999"
        tier2Repo.saveBearerToken(secretToken)
        val engine = Phase57AutonomousTestLabEngine(context, tier2Repository = tier2Repo)
        val snapshot = engine.runFullAutonomousQaLab()

        val outFile = Phase57CiEvidenceWriter.writeEvidenceJson(context, snapshot)
        assertTrue(outFile.exists())
        assertEquals(Phase57CiEvidenceWriter.CI_EVIDENCE_FILE_NAME, outFile.name)

        val rawJson = outFile.readText(Charsets.UTF_8)
        assertFalse("Bearer token must NEVER appear in CI evidence JSON", rawJson.contains(secretToken))

        val parsed = JSONObject(rawJson)
        assertEquals("phase57.1-v1", parsed.getString("schemaVersion"))
        assertEquals(snapshot.runId, parsed.getString("runId"))
        assertEquals(0.0, parsed.getDouble("actualCostInr"), 0.001)
        assertEquals(0.0, parsed.getDouble("budgetCapInr"), 0.001)
        assertFalse(parsed.getBoolean("physicalDeviceActuallyTested"))
        assertEquals(10, parsed.getJSONArray("deviceLabProfiles").length())
        assertEquals(12, parsed.getJSONArray("domainCards").length())

        val mediaJson = parsed.getJSONObject("qaMediaPipeline")
        assertEquals(Phase57QaMediaPipelineVerifier.QA_PROJECT_ID, mediaJson.getString("qaProjectId"))
        assertEquals("BLOCKED", mediaJson.getString("mp4GenerationStatus"))
        assertFalse(mediaJson.getBoolean("dummyMp4Fabricated"))
    }
}
