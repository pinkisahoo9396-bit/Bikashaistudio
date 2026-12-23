package com.example.samyambrain

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.samyambrain.SupremeSamyamBrainScreen
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupremeSamyamBrainTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repo: SamyamAndGeniusRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val dir = File(context.cacheDir, "samyam_test_${System.nanoTime()}").apply { mkdirs() }
        repo = SamyamAndGeniusRepository(dir)
    }

    @Test
    fun registry_containsAll15Brains20Agents7PrinciplesAnd12Stages() {
        assertEquals(15, GeniusBrainDomain.entries.size)
        assertEquals(20, GeniusAgentRegistry.ALL_20_AGENTS.size)
        assertEquals(7, SamyamPrinciple.entries.size)
        assertEquals(12, ExecutionStage.entries.size)
    }

    @Test
    fun decisionEngine_blocksUnverifiedClaimsHarmAndRequiresOwnerApprovalForSpend() {
        val allowed = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(actionSummary = "Run automated Kotlin unit tests", estimatedCostInr = 0.0)
        )
        assertEquals(SamyamDecisionVerdict.ALLOW, allowed.verdict)

        val worldsFirstBlocked = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(
                actionSummary = "Publish press release claiming world's first autonomous AI",
                makesUnverifiedWorldsFirstClaim = true
            )
        )
        assertEquals(SamyamDecisionVerdict.STOP_WITH_REASON, worldsFirstBlocked.verdict)
        assertTrue(worldsFirstBlocked.violatedPrinciples.contains(SamyamPrinciple.SATYA))

        val surveillanceBlocked = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(actionSummary = "Enable unauthorized surveillance tracking")
        )
        assertEquals(SamyamDecisionVerdict.STOP_WITH_REASON, surveillanceBlocked.verdict)

        val paidPaused = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(
                actionSummary = "Provision paid cloud GPU cluster",
                estimatedCostInr = 1500.0,
                approvalCategory = OwnerApprovalCategory.CLOUD_BILLING
            )
        )
        assertEquals(SamyamDecisionVerdict.PAUSE_FOR_OWNER_APPROVAL, paidPaused.verdict)
    }

    @Test
    fun repository_enforcesEmergencyStopPauseIsolationDeduplicationAndVerifiedRevenue() {
        val s1 = repo.advanceExecutionCycle().getOrThrow()
        assertEquals(1, s1.totalCyclesRun)

        repo.setPaused(true)
        assertTrue(repo.advanceExecutionCycle().isFailure)
        repo.setPaused(false)

        repo.setEmergencyStop(true)
        assertTrue(repo.advanceExecutionCycle().isFailure)
        repo.setEmergencyStop(false)
        repo.setPaused(false)

        assertTrue(repo.enqueueTask("unknown_project", "Leak attempt", "AG_03_SWE").isFailure)

        val first = repo.enqueueTask("proj_cinema_core", "Audit Room v40 schema", "AG_05_BACKEND")
        assertTrue(first.isSuccess)
        val duplicate = repo.enqueueTask("proj_cinema_core", "Audit Room v40 schema", "AG_05_BACKEND")
        assertTrue(duplicate.isFailure)

        val unverified = repo.recordRevenueEntry(
            BusinessRevenueEntry("", "proj_cinema_core", "Pending invoice", 5000.0, false, "", 0L)
        )
        assertTrue(unverified.isSuccess)
        assertEquals(0.0, repo.verifiedRevenueTotalInr(), 0.0001)

        val missingRef = repo.recordRevenueEntry(
            BusinessRevenueEntry("", "proj_cinema_core", "Claimed paid", 5000.0, true, "", 0L)
        )
        assertTrue(missingRef.isFailure)

        val verified = repo.recordRevenueEntry(
            BusinessRevenueEntry("", "proj_cinema_core", "Verified contract", 2500.0, true, "PAY_REF_123", 0L)
        )
        assertTrue(verified.isSuccess)
        assertEquals(2500.0, repo.verifiedRevenueTotalInr(), 0.0001)
    }

    @Test
    fun statusReporters_emitBothRequiredHonestJsonReports() {
        val control = repo.loadControlState()
        val genius = SamyamStatusReporter.buildGeniusSuperBrainStatus(control, 4, 2, 0.0, 0, 1, "AUTOMATED_TEST_PASSED")
        val samyam = SamyamStatusReporter.buildSupremeSamyamBrainStatus(control, 4, 2, 0.0, 0, 1, "AUTOMATED_TEST_PASSED")

        assertEquals(0.0, genius.getDouble("actual_expenses_inr"), 0.0001)
        assertEquals(1_000_000.0, genius.getDouble("monthly_revenue_goal_inr"), 0.0001)
        assertFalse(genius.getBoolean("model_weights_retrained"))

        assertEquals(0.0, samyam.getDouble("actual_expenditure_inr"), 0.0001)
        assertFalse(samyam.getBoolean("world_first_claim_verified"))
        assertEquals(7, samyam.getInt("principles_count"))
        assertFalse(samyam.getString("overall_status").equals(BrainExecutionStatus.LIVE_VERIFIED.name))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun composeUi_phoneLayout_runsCycleTestsPaidGateAndSwitchesTabs() {
        val vm = SamyamBrainViewModel(repo)
        composeRule.setContent {
            DarkCinematicTheme {
                SupremeSamyamBrainScreen(onBack = {}, onOpenStudioRoute = {}, injectedViewModel = vm)
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("samyam_brain_root").assertIsDisplayed()
        composeRule.onNodeWithTag("samyam_run_stage_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.control.totalCyclesRun)

        composeRule.onNodeWithTag("samyam_eval_paid_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("samyam_error_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("samyam_tab_brains").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("samyam_brains_list").assertIsDisplayed()

        composeRule.onNodeWithTag("samyam_tab_agents").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("samyam_agents_list").assertIsDisplayed()
    }

    @Test
    fun futureTechKnowledgeAndLiveVerifiedEvidenceGuard() {
        val ft = repo.addFutureTechItem(
            FutureTechResearchItem(
                id = "",
                field = "Renewable Energy",
                topic = "Solar edge nodes",
                feasibility = "Research stage",
                estimatedCostNote = "₹0.00 study only",
                roadmapSummary = "Public dataset review first",
                evidenceLevel = ResearchConfidence.ESTIMATE
            )
        )
        assertTrue(ft.isSuccess)
        assertEquals(1, repo.loadFutureTechItems().size)

        val kn = repo.addKnowledgeEntry("Media3", "Remove redundant null checks", "2026-12-23", ResearchConfidence.VERIFIED_FACT, "SUCCESS")
        assertFalse(kn.modelWeightsRetrained)
        assertEquals(1, repo.loadKnowledgeEntries().size)

        val task = repo.enqueueTask("proj_cinema_core", "Verify live playback", "AG_08_QA").getOrThrow()
        assertTrue(repo.updateTaskStatus(task.taskId, BrainExecutionStatus.LIVE_VERIFIED, "").isFailure)
        assertTrue(repo.updateTaskStatus(task.taskId, BrainExecutionStatus.LIVE_VERIFIED, "device_log_sha256_abc").isSuccess)
    }

    @Test
    fun autoRecovery_retriesSafeTasks_blocksMaxRetries_skipsOwnerApproval_andHonorsStop() {
        val safeTask = repo.enqueueTask("proj_cinema_core", "Compile Kotlin audit", "AG_04_ANDROID").getOrThrow()
        repo.updateTaskStatus(safeTask.taskId, BrainExecutionStatus.FAILED, "Transient glitch")

        val paidTask = repo.enqueueTask(
            projectId = "proj_cinema_core",
            title = "Paid cloud GPU",
            assignedAgentCode = "AG_17_INFRA",
            estimatedCostInr = 500.0,
            approvalCategory = OwnerApprovalCategory.CLOUD_BILLING
        ).getOrThrow()

        // Emergency stop must halt auto-recovery
        repo.setEmergencyStop(true)
        val stopped = SamyamAutoRecoveryEngine.runAutoRecoverySweep(repo)
        assertFalse(stopped.executed)
        assertTrue(stopped.blockedByOwnerControl)

        // Release stop & pause
        repo.setEmergencyStop(false)
        repo.setPaused(false)

        // Retry 1 & 2 succeed
        val r1 = SamyamAutoRecoveryEngine.runAutoRecoverySweep(repo)
        assertTrue(r1.executed)
        assertEquals(listOf(safeTask.taskId), r1.recoveredTaskIds)
        assertEquals(listOf(paidTask.taskId), r1.skippedOwnerApprovalIds)

        repo.updateTaskStatus(safeTask.taskId, BrainExecutionStatus.FAILED, "Retry fail 2")
        val r2 = SamyamAutoRecoveryEngine.runAutoRecoverySweep(repo)
        assertEquals(listOf(safeTask.taskId), r2.recoveredTaskIds)

        // 3rd failure exceeds maxRetries (2) -> honestly marked BLOCKED
        repo.updateTaskStatus(safeTask.taskId, BrainExecutionStatus.FAILED, "Persistent fail")
        val r3 = SamyamAutoRecoveryEngine.runAutoRecoverySweep(repo)
        assertEquals(listOf(safeTask.taskId), r3.blockedMaxRetriesIds)
        val reloaded = repo.loadTasks().first { it.taskId == safeTask.taskId }
        assertEquals(BrainExecutionStatus.BLOCKED, reloaded.status)

        val (geniusFile, samyamFile) = repo.exportStatusReports("AUTOMATED_TEST_PASSED")
        assertTrue(geniusFile.exists() && samyamFile.exists())
        val geniusJson = org.json.JSONObject(geniusFile.readText())
        val samyamJson = org.json.JSONObject(samyamFile.readText())
        assertEquals(2, geniusJson.getInt("recovery_attempts"))
        assertEquals(2, samyamJson.getInt("recovery_attempts"))
        assertEquals(1, geniusJson.getInt("failed_tasks"))
        assertEquals(1, samyamJson.getInt("owner_approvals"))
    }
}
