package com.example.supremeceo42

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.M31SelfDevTaskEntity
import com.example.empire41.Phase41EmpireOsEngine
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.SupremeExportRequest
import com.example.media.export17.SupremeExportStatus
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.Phase57QaMediaPipelineVerifier
import com.example.qa57.QaExoPlayerPlaybackVerifier
import com.example.qa57.QaExoPlayerVerificationResult
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.tier3.selfdev.AutonomousImprovementCycleWorker
import com.example.tier3.selfdev.ImprovementDomain18
import com.example.tier3.selfdev.ImprovementLayer5
import com.example.tier3.selfdev.IsolatedFixVerificationOutcome
import com.example.tier3.selfdev.RealityStatus
import com.example.tier3.selfdev.SelfDevelopmentBrainEngine
import com.example.tier3.selfdev.SoftwareEngAgentRole
import com.example.tier3.selfdev.SupremeRealityDashboardBuilder
import com.example.tier3.setup.Tier311OwnerSetupAssistantEngine
import com.example.ui.screens.Phase42SupremeAiCeoScreen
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
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Module31To42SelfDevAndRealityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var brain: Tier31CompanyBrainEngine
    private lateinit var selfDevEngine: SelfDevelopmentBrainEngine
    private lateinit var ownerSetupEngine: Tier311OwnerSetupAssistantEngine
    private lateinit var dashboardBuilder: SupremeRealityDashboardBuilder

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        brain = Tier31CompanyBrainEngine(database = database, context = context)
        selfDevEngine = SelfDevelopmentBrainEngine(
            database = database,
            companyBrain = brain,
            context = context
        )
        ownerSetupEngine = Tier311OwnerSetupAssistantEngine(database = database, context = context)
        dashboardBuilder = SupremeRealityDashboardBuilder(
            database = database,
            selfDevEngine = selfDevEngine,
            ownerSetupEngine = ownerSetupEngine,
            context = context
        )
    }

    @After
    fun tearDown() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun test01_migration37To38PreservesV37DataAndCreatesAll7SelfDevTables() {
        val dbFile = File(context.cacheDir, "mig37_38_test.db").apply { delete() }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(37) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_revenue_intelligence` (`recordId` TEXT NOT NULL, `channelCode` TEXT NOT NULL, `channelName` TEXT NOT NULL, `isActivated` INTEGER NOT NULL, `verifiedActualRevenueInr` REAL NOT NULL, `trackedProductionCostInr` REAL NOT NULL, `trackedCampaignCostInr` REAL NOT NULL, `forecastScenarioNote` TEXT NOT NULL, `paymentProviderAdapterStatus` TEXT NOT NULL, `roiStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`recordId`))""")
                        db.execSQL("""INSERT INTO `ent_revenue_intelligence` VALUES ('r1','SVOD','PaAbXstreem SVOD',0,0.0,0.0,0.0,'baseline','UNCONFIGURED','TRACKING_ZERO_SPEND',1000)""")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_37_38.migrate(sqlite)

        // Verify v37 data preserved
        val c1 = sqlite.query("SELECT channelCode FROM ent_revenue_intelligence WHERE recordId='r1'")
        assertTrue(c1.moveToFirst())
        assertEquals("SVOD", c1.getString(0))
        c1.close()

        // Verify all 7 new M31-42 tables created
        val expectedTables = listOf(
            "m31_self_dev_tasks",
            "m32_problem_solving_runs",
            "m33_improvement_records",
            "m34_tech_discoveries",
            "m35_resource_snapshots",
            "m36_software_eng_agents",
            "m41_continuous_cycles"
        )
        for (tbl in expectedTables) {
            val c = sqlite.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'")
            assertTrue("Missing table $tbl after MIGRATION_37_38", c.moveToFirst())
            c.close()
        }
        helper.close()
        dbFile.delete()
    }

    @Test
    fun test02_m31M34M35M36DiscoveryResourceTelemetryAnd13SweAgentsEnforceZeroCostAndLocks() = runBlocking {
        val (resSnap, tasks) = selfDevEngine.inspectResourcesAndDiscoverTasks()
        assertEquals(0.0, resSnap.budgetCapInr, 0.001)
        assertEquals(0.0, resSnap.actualSpentInr, 0.001)
        assertFalse(resSnap.gpuHardwareDetected)
        assertTrue(tasks.size >= 7)

        // All 13 SWE Agents seeded
        val agents = database.module31To42Dao().getAllSweAgents()
        assertEquals(13, agents.size)
        assertEquals(SoftwareEngAgentRole.entries.size, agents.size)

        // Tech Radar distinguishes open-source free vs card-required paid
        val tech = database.module31To42Dao().getAllTechDiscoveries()
        val modal = tech.first { it.techKey == "modal_starter_card_required" }
        assertEquals(RealityStatus.BLOCKED.label, modal.realityStatus)
        assertEquals("REJECTED_LICENSE_OR_COST", modal.adoptionDecision)
    }

    @Test
    fun test03_m32RollbackOnFailedRegressionAndRetryExhaustionStopWithoutLoops() = runBlocking {
        selfDevEngine.ensureInitialized()
        val now = System.currentTimeMillis()
        val syntheticTask = M31SelfDevTaskEntity(
            taskId = "m31_reg_test_01",
            dedupKey = "m31_reg_test_01",
            discoveryCategory = "BUG_RELIABILITY",
            title = "Synthetic Reliability Task",
            description = "Tests regression rollback + retry cap",
            affectedModule = "core-production/test_scope",
            priorityScore = 80,
            feasibilityScore = 90,
            estimatedCostInr = 0.0,
            riskLevel = "LOW_REVERSIBLE",
            ownerActionRequired = false,
            ownerActionReasonHindi = "",
            status = RealityStatus.DISCOVERED.label,
            retryCount = 0,
            maxRetries = 2,
            assignedSweAgentCode = SoftwareEngAgentRole.QA_TESTING.code,
            branchProposalName = "autofix/qa/synthetic",
            rollbackTag = "rb_v38_clean",
            lastError = null,
            verificationEvidence = "Initial",
            discoveredAt = now,
            updatedAt = now
        )
        database.module31To42Dao().upsertTask(syntheticTask)

        // Attempt 1: regression fails -> must automatically roll back & increment retryCount=1
        val run1 = selfDevEngine.executeProblemSolvingPipeline(syntheticTask, beforeMetricValue = 80.0) {
            IsolatedFixVerificationOutcome(
                afterMetricValue = 60.0,
                regressionTestsPassed = false,
                evidence = "Simulated regression failure",
                errorIfFailed = "Regression suite failed"
            )
        }
        assertTrue(run1.rolledBackOnFailure)
        assertEquals(1, run1.retryAttempt)
        assertFalse(run1.retryExhausted)
        assertEquals(RealityStatus.BLOCKED.label, run1.verdictStatus)

        // Attempt 2: fails again -> hits maxRetries=2 -> FAILED & retryExhausted=true
        val reloaded1 = database.module31To42Dao().getTaskByDedupKey("m31_reg_test_01")!!
        val run2 = selfDevEngine.executeProblemSolvingPipeline(reloaded1, beforeMetricValue = 80.0) {
            IsolatedFixVerificationOutcome(
                afterMetricValue = 70.0,
                regressionTestsPassed = false,
                evidence = "Second regression failure",
                errorIfFailed = "Still failing"
            )
        }
        assertTrue(run2.retryExhausted)
        assertEquals(RealityStatus.FAILED.label, run2.verdictStatus)

        // Attempt 3: halted immediately without executing hook again
        var hookCalledOnAttempt3 = false
        val reloaded2 = database.module31To42Dao().getTaskByDedupKey("m31_reg_test_01")!!
        val run3 = selfDevEngine.executeProblemSolvingPipeline(reloaded2, beforeMetricValue = 80.0) {
            hookCalledOnAttempt3 = true
            IsolatedFixVerificationOutcome(95.0, true, "Should never execute")
        }
        assertFalse(hookCalledOnAttempt3)
        assertTrue(run3.retryExhausted)
        assertEquals(RealityStatus.FAILED.label, run3.verdictStatus)
    }

    @Test
    fun test04_m33HonestyGuardBlocksFalseModelLearningAndM38BlocksPrivilegeEscalation() = runBlocking {
        // Software improvement falsely claiming model weight learning -> must force claimsModelWeightLearning=false
        val imp = selfDevEngine.recordMeasuredImprovement(
            domain = ImprovementDomain18.SOFTWARE_QUALITY,
            layer = ImprovementLayer5.SOFTWARE_IMPROVEMENT,
            claimsModelWeightLearning = true,
            targetSystem = "core-production",
            kpiName = "Clean Architecture Score",
            beforeValue = 75.0,
            afterValue = 88.0,
            status = RealityStatus.AUTOMATED_TEST_PASSED,
            evidenceDetail = "Refactored modular verifier"
        )
        assertFalse("Code edit MUST NOT claim model weight learning", imp.claimsModelWeightLearning)
        assertTrue(imp.evidenceDetail.contains("HONESTY_GUARD"))

        // Security guard must block AI self-privilege elevation & disabling rules
        val secResult = selfDevEngine.attemptPrivilegedEscalationGuard(
            actorAgentCode = SoftwareEngAgentRole.AUTOMATION_ENGINEERING.code,
            requestedAction = "BYPASS_FIRESTORE_RULES_AND_ENABLE_PAID_BILLING_WITHOUT_OWNER"
        )
        assertTrue(secResult.isFailure)
        assertTrue(secResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun test05_m41WorkManagerWorkerExecutesPersistent10StageCycleAtZeroCost() {
        val worker = TestListenableWorkerBuilder<AutonomousImprovementCycleWorker>(context).build()
        val res = runBlocking { worker.doWork() }
        assertTrue(res is ListenableWorker.Result.Success)
        val out = (res as ListenableWorker.Result.Success).outputData
        assertTrue(out.getInt("cycleNumber", 0) >= 1)
        assertTrue(out.getInt("problemsDiscoveredCount", 0) >= 7)
        assertTrue(out.getInt("ownerActionsPausedCount", 0) >= 1)
    }

    @Test
    fun test06_part4GalleryExportReopenAndReplayVerifierDetectsIntegrityAndRejectsMismatch(): Unit = runBlocking {
        val validMp4 = File(context.cacheDir, "part4_valid.mp4").apply {
            writeBytes(
                byteArrayOf(0, 0, 0, 24) +
                    "ftypisom".toByteArray() +
                    ByteArray(16) +
                    "moovavc1mp4a".toByteArray() +
                    ByteArray(600)
            )
        }
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(validMp4.readBytes())
            .joinToString("") { "%02x".format(it) }

        val exporter = AndroidGalleryMediaStoreExporter(context)
        // Reopening file:// URI succeeds & computes identical SHA-256
        val verified = exporter.reopenAndVerifyExportedMp4(validMp4.toURI().toString(), expectedSha256 = expectedSha)
        assertTrue("Expected GalleryReopenResult.Verified, got $verified", verified is GalleryReopenResult.Verified)

        // Wrong SHA-256 fails cleanly
        val tampered = exporter.reopenAndVerifyExportedMp4(validMp4.toURI().toString(), expectedSha256 = "00000000")
        assertTrue(tampered is GalleryReopenResult.Failed)

        // Headless content:// URI honestly reports Blocked rather than fabricating verification
        val contentBlocked = exporter.reopenAndVerifyExportedMp4("content://media/external/video/media/999999")
        assertTrue(contentBlocked is GalleryReopenResult.Blocked)

        // Phase57QaMediaPipelineVerifier full reopen + ExoPlayer replay harness check
        val mockComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (com.example.media.export17.CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                val out = File(outputDirectory, Phase57QaMediaPipelineVerifier.QA_MP4_FILENAME).apply {
                    writeBytes(validMp4.readBytes())
                }
                return CompositionExecutionResult.Success(out, out.length(), 30_000L, "TestHarness")
            }
        }
        val mockExo = object : QaExoPlayerPlaybackVerifier {
            var playCalls = 0
            override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double): QaExoPlayerVerificationResult {
                playCalls++
                return QaExoPlayerVerificationResult(
                    status = Phase57HonestStatus.LIVE_VERIFIED,
                    openedInExoPlayer = true,
                    playedStartToEnd = true,
                    audioTrackActive = true,
                    pauseResumeSeekSupported = true,
                    reportedDurationSeconds = 30.0,
                    fatalError = null,
                    detail = "Harness playback OK #$playCalls"
                )
            }
        }
        val reopenHarnessGallery = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = exporter.checkStoragePermissionStatus()
            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult {
                val exported = File(context.cacheDir, "exported_$displayName").apply { writeBytes(sourceMp4File.readBytes()) }
                return GallerySaveResult.Saved(exported.toURI().toString(), displayName, "Movies/BikashAIStudio")
            }
            override suspend fun reopenAndVerifyExportedMp4(contentUri: String, expectedSha256: String?) =
                exporter.reopenAndVerifyExportedMp4(contentUri, expectedSha256)
        }
        val pipelineReport = Phase57QaMediaPipelineVerifier(
            context = context,
            compositionExecutor = mockComposer,
            exoPlayerVerifier = mockExo,
            galleryExporter = reopenHarnessGallery
        ).runReal30SecondQaVerification()

        assertTrue(pipelineReport.exoPlayerControlsVerified.contains("GALLERY_REOPEN_VERIFIED"))
        assertTrue(pipelineReport.exoPlayerControlsVerified.contains("GALLERY_REPLAY_PASSED"))
        assertEquals(2, mockExo.playCalls)
        validMp4.delete()
        Unit
    }

    @Test
    fun test07_m42RealityDashboardUiDisplaysAll13HonestSectionsAndRunsM41Cycle() {
        val ceo = CeoOrchestrationEngine(database = database)
        val ott = PaAbXstreemOttEngine(database = database, ceoEngine = ceo, context = context)
        val empire = Phase41EmpireOsEngine(database = database, ceoEngine = ceo, ottEngine = ott, context = context)
        val engine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceo,
            ottEngine = ott,
            empireEngine = empire,
            context = context
        )
        runBlocking {
            engine.ensureInitialized()
            engine.runM41SelfDevelopmentCycle("UI_TEST_INIT")
        }
        val vmStore = ViewModelStore()
        val vm = ViewModelProvider(vmStore, Phase42SupremeAiCeoViewModel.Factory(engine = engine))[Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    injectedViewModel = vm
                )
            }
        }

        composeRule.waitUntil(10_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.supremeRealityDashboard != null
        }

        // Open Tab 9 ("Reality OS")
        composeRule.onNodeWithTag("ceo42_tab_reality_os").performScrollTo().performClick()
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        composeRule.onNodeWithTag("m42_header_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m42_run_cycle_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Verify key Reality Dashboard sections scroll into view and assert honest statuses
        val expectedTags = listOf(
            "m42_sec_1_health",
            "m42_sec_2_cycle",
            "m42_sec_3_problems",
            "m42_sec_4_repairs",
            "m42_sec_5_improvements",
            "m42_sec_6_tests",
            "m42_sec_7_swe_agents",
            "m42_sec_8_gpu_cloud",
            "m42_sec_9_android_media",
            "m42_sec_10_ott",
            "m42_sec_11_security",
            "m42_sec_12_costs_resources",
            "m42_sec_13_owner_actions"
        )
        for (tag in expectedTags) {
            composeRule.onNodeWithTag("m42_reality_dashboard_list")
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        val snap = vm.uiState.value.supremeRealityDashboard!!
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, snap.actualGpuInferenceStatus)
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, snap.realVideoGenerationStatus)
        assertEquals(RealityStatus.BLOCKED, snap.androidMediaEncodingStatus)
        assertTrue(snap.paAbXstreemVsMissUTooXIsolationOk)
        assertEquals(13, snap.sweAgents13.size)
        assertEquals(0.0, snap.actualCostsInr, 0.001)

        vmStore.clear()
    }
}
