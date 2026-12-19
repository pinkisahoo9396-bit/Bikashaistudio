package com.example.qa55

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.compose.material3.MaterialTheme
import com.example.ui.screens.Phase55MayaviTestingScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * PHASE 55 — SUPREME MAYAVI AUTONOMOUS WORLD-CLASS TESTING ECOSYSTEM VERIFICATION SUITE.
 *
 * Verifies all 11 Specialist Testing Departments (A–K), all 11 Master Commands (A–K),
 * the Master Command phrase, 16-stage Movie Pipeline, 10-dimension AI Quality Intelligence,
 * 10-step Safe Bug Repair, 8 Owner Approval Safety Gates, Permanent History & Knowledge Base,
 * WorkManager Scheduled QA Worker, strict non-fabrication guarantees, and Phone + Tablet UI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase55SupremeMayaviTestingEcosystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun clearPhase55Store(context: Context) {
        val f = File(context.filesDir, "phase55_mayavi_qa_store.json")
        if (f.exists()) f.delete()
    }

    @Test
    fun masterCommand_runsAll11SpecialistDepartmentsAndEnforcesTruthfulStatuses() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        val (report, persisted) = ceo.executeMasterPhrase()

        assertEquals(Phase55SupremeTestingCeoEngine.MASTER_COMMAND_PHRASE, report.masterCommandExecuted)
        assertEquals("Bikash Kumar Naik", report.ownerName)
        assertEquals("All 11 specialist departments (A–K) must execute", 11, report.departmentResults.size)
        assertEquals(TestingDepartment.entries.toSet(), report.departmentResults.map { it.department }.toSet())
        assertTrue("Expected >= 25 executed checks across 11 departments", report.totalExecuted >= 25)
        assertEquals("Zero critical failures expected in clean baseline", 0, report.failedCount)
        assertEquals("Actual cost must strictly stay ₹0.00", 0.0, report.actualCostInr, 0.0001)
        assertEquals("Headless JVM must NEVER fabricate LIVE VERIFIED MediaCodec passes", 0, report.liveVerifiedCount)
        assertTrue("Desktop native browser APK must be honestly reported NOT SUPPORTED", report.notSupportedCount >= 1)
        assertTrue("Blocked hardware/cloud items must be honestly reported BLOCKED", report.blockedCount >= 1)
        assertTrue("Exported Master Test Report must include Run ID", report.exportedReportText.contains(report.runId))
        assertTrue("Exported Master Test Report must include Owner name", report.exportedReportText.contains("Bikash Kumar Naik"))
        assertEquals("Permanent history must record the run", 1, persisted.runHistory.size)
    }

    @Test
    fun all11MasterCommandsAtoK_executeRealScopedWorkflowsAndPersistHistory() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        assertEquals("Must expose exactly 11 Master Commands (A–K)", 11, MasterQaCommand.entries.size)

        var lastState = ceo.loadPersistedState()
        MasterQaCommand.entries.forEach { cmd ->
            val (report, state) = ceo.executeCommand(cmd)
            assertTrue("Command ${cmd.code} (${cmd.buttonLabel}) must execute >= 1 check", report.totalExecuted >= 1)
            assertEquals("Command ${cmd.code} must enforce ₹0.00 cost", 0.0, report.actualCostInr, 0.0001)
            assertNotNull(report.exportedReportText)
            lastState = state
        }

        assertEquals("All 11 command runs must persist in permanent history", 11, lastState.runHistory.size)
        // Reload from disk with a brand new store instance to verify real persistence
        val reloaded = Phase55HistoryAndSchedulerStore(context).loadState()
        assertEquals(11, reloaded.runHistory.size)
    }

    @Test
    fun moviePipeline16Stages_andAiQuality10Dimensions_neverFabricateMissingMedia() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        // 1. Without story/images/MP4: must never fabricate high scores or LIVE VERIFIED
        val (coldReport, _) = ceo.executeCommand(MasterQaCommand.TEST_COMPLETE_MOVIE_PIPELINE)
        assertEquals("Must inspect all 16 cinema pipeline stages", 16, coldReport.moviePipelineStages.size)
        assertEquals("IDEA", coldReport.moviePipelineStages.first().stageName)
        assertEquals("PLAYBACK", coldReport.moviePipelineStages.last().stageName)
        val mp4Stage = coldReport.moviePipelineStages.first { it.stageName == "MP4 EXPORT" }
        assertEquals("MP4 EXPORT must be BLOCKED on headless JVM", MayaviTestStatus.BLOCKED, mp4Stage.status)

        assertEquals("Must score all 10 AI Quality Intelligence dimensions", 10, coldReport.aiQualityScores.size)
        val audioQuality = coldReport.aiQualityScores.first { it.dimension == "Audio Clarity" }
        assertEquals(0, audioQuality.scoreOutOf100)
        assertEquals(MayaviTestStatus.BLOCKED, audioQuality.status)

        // 2. With real story word count and approved gallery images: rubric scores reflect actual inputs
        val (warmReport, _) = ceo.executeCommand(
            command = MasterQaCommand.TEST_COMPLETE_MOVIE_PIPELINE,
            approvedGalleryImagesCount = 3,
            sampleStoryWordCount = 120
        )
        val storyScore = warmReport.aiQualityScores.first { it.dimension == "Story Originality" }
        val charScore = warmReport.aiQualityScores.first { it.dimension == "Character Continuity" }
        assertTrue(storyScore.scoreOutOf100 > 0)
        assertEquals(MayaviTestStatus.PASS, storyScore.status)
        assertTrue(charScore.scoreOutOf100 > 0)
        assertEquals(MayaviTestStatus.PASS, charScore.status)
    }

    @Test
    fun bugDetection10StepRepair_andVerifiedFixKnowledgeBase_neverWeakensTests() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        val (firstReport, _) = ceo.executeCommand(MasterQaCommand.FIND_AND_REPAIR_BUGS)
        assertTrue("Headless blockers should produce structured 10-step repair plans", firstReport.bugRepairs.isNotEmpty())
        firstReport.bugRepairs.forEach { repair ->
            assertFalse("Autonomous repair must NEVER weaken or delete tests", repair.weakenedOrDeletedTests)
            assertTrue(repair.responsibleCode.isNotBlank())
            assertTrue(repair.rootCause.isNotBlank())
            assertTrue(repair.proposedSafeRepair.isNotBlank())
            assertTrue(repair.isolatedBranchPlan.contains("fix/"))
            assertTrue(repair.regressionSuiteCommand.contains("testDebugUnitTest"))
        }

        // Second run must increment occurrence counter in Verified Fix Knowledge Base
        val (_, secondState) = ceo.executeCommand(MasterQaCommand.FIND_AND_REPAIR_BUGS)
        assertTrue("Knowledge base must track recurring defect patterns", secondState.knowledgeBase.any { it.occurrencesObserved >= 2 })
    }

    @Test
    fun ownerApprovalSafetyGates_lockAll8CriticalCategoriesAndRecordAuditTrail() {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        val initial = ceo.loadPersistedState()
        assertEquals("Must enforce all 8 Owner Approval Safety Gates", 8, initial.ownerGates.size)
        assertTrue("All 8 critical gates must default to LOCKED_AWAITING_OWNER", initial.ownerGates.all { it.status == "LOCKED_AWAITING_OWNER" })

        val afterApprove = ceo.decideOwnerGate(
            category = OwnerApprovalCategory.PUBLIC_RELEASE,
            approved = true,
            note = "Approved for staged QA review"
        )
        assertEquals(
            "OWNER_APPROVED",
            afterApprove.ownerGates.first { it.category == OwnerApprovalCategory.PUBLIC_RELEASE }.status
        )
        assertTrue(afterApprove.auditLogs.any { it.action == "APPROVED_PUBLIC_RELEASE" && it.actor == "OWNER_BIKASH_KUMAR_NAIK" })

        val afterRelock = ceo.decideOwnerGate(
            category = OwnerApprovalCategory.PUBLIC_RELEASE,
            approved = false,
            note = "Re-locked by Owner"
        )
        val reloaded = Phase55HistoryAndSchedulerStore(context).loadState()
        assertEquals(
            "LOCKED_AWAITING_OWNER",
            reloaded.ownerGates.first { it.category == OwnerApprovalCategory.PUBLIC_RELEASE }.status
        )
        assertTrue(afterRelock.auditLogs.size >= 2)
    }

    @Test
    fun autonomousWorkManagerScheduler_executesPhase55ScheduledQaWorkerSuccessfully() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)

        val worker = TestListenableWorkerBuilder<Phase55ScheduledQaWorker>(context).build()
        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        val persisted = Phase55HistoryAndSchedulerStore(context).loadState()
        assertEquals("Scheduled worker must persist a LIVE_SYSTEM_HEALTH_CHECK run", 1, persisted.runHistory.size)
        assertEquals(MasterQaCommand.LIVE_SYSTEM_HEALTH_CHECK.buttonLabel, persisted.runHistory.first().commandLabel)
    }

    @Test
    fun securityAndPerformanceProbes_verifyZeroSecretsHeapCpuDiskIoAndSafeConcurrency() = runBlocking {
        val context = appContext()
        clearPhase55Store(context)
        val ceo = Phase55SupremeTestingCeoEngine(context)

        val (secReport, _) = ceo.executeCommand(MasterQaCommand.SECURITY_AUDIT)
        val secretCheck = secReport.allChecks.first { it.id == "sec_secret_exposure_guard" }
        val rulesCheck = secReport.allChecks.first { it.id == "sec_firebase_zero_trust_rules" }
        assertEquals(MayaviTestStatus.PASS, secretCheck.status)
        assertEquals(MayaviTestStatus.PASS, rulesCheck.status)

        val (perfReport, _) = ceo.executeCommand(MasterQaCommand.PERFORMANCE_AUDIT)
        assertEquals(MayaviTestStatus.PASS, perfReport.performanceTelemetry.status)
        assertTrue(perfReport.performanceTelemetry.cpuCores >= 1)
        assertTrue(perfReport.performanceTelemetry.heapMaxMb >= perfReport.performanceTelemetry.heapUsedMb)
        assertTrue(perfReport.performanceTelemetry.syntheticStorageIoMs >= 1L)
        assertTrue(perfReport.performanceTelemetry.syntheticConcurrentQueueMs >= 1L)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun phase55MasterDashboard_standardPhone_rendersMasterCommandAndAll5Tabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        clearPhase55Store(app)
        val vm = Phase55MayaviTestingViewModel(app)

        composeRule.setContent {
            MaterialTheme {
                Phase55MayaviTestingScreen(
                    onBack = {},
                    viewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            vm.uiState.value.report != null && !vm.uiState.value.isRunning
        }

        composeRule.onNodeWithTag("phase55_supreme_testing_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase55_master_auto_test_button").assertIsDisplayed()

        // Navigate through Tabs 1 -> 2 -> 3 -> 4 cleanly
        composeRule.onNodeWithTag("phase55_tab_1").performClick()
        composeRule.onNodeWithTag("phase55_departments_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("phase55_tab_2").performClick()
        composeRule.onNodeWithTag("phase55_movie_ai_qc_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("phase55_tab_3").performClick()
        composeRule.onNodeWithTag("phase55_repair_history_schedule_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("phase55_tab_4").performClick()
        composeRule.onNodeWithTag("phase55_owner_gate_report_tab").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1280dp-h800dp-land-mdpi")
    fun phase55MasterDashboard_largeTabletAndChromeOsViewport_rendersCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        clearPhase55Store(app)
        val vm = Phase55MayaviTestingViewModel(app)

        composeRule.setContent {
            MaterialTheme {
                Phase55MayaviTestingScreen(
                    onBack = {},
                    viewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            vm.uiState.value.report != null && !vm.uiState.value.isRunning
        }

        composeRule.onNodeWithTag("phase55_supreme_testing_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("phase55_master_auto_test_button").assertIsDisplayed()
    }
}
