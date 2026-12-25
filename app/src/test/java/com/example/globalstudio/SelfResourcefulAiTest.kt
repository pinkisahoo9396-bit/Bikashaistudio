package com.example.globalstudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.ui.screens.samyambrain.SelfResourcefulAiTab
import com.example.ui.theme.DarkCinematicTheme
import org.json.JSONObject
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
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SelfResourcefulAiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun catalogHasAllTenCategoriesAndElevenRolesAndBlocksCardRequired() {
        assertEquals(11, SelfResourcefulRoleRegistry.ALL_11_ROLES.size)
        assertEquals(10, ResourceCategory.entries.size)
        val coveredCategories = SelfResourcefulResourceCatalog.ALL_RESOURCES.map { it.category }.toSet()
        assertEquals(ResourceCategory.entries.toSet(), coveredCategories)

        val r2 = SelfResourcefulResourceCatalog.byId("res_cloudflare_r2")
        assertNotNull(r2)
        val decision = SelfResourcefulAiEngine.evaluateSelection(r2!!, ownerApprovedCard = false)
        assertFalse(decision.allowed)
        assertEquals("res_firebase_storage", decision.selectedResource?.id)

        val zeroGpu = SelfResourcefulResourceCatalog.byId("res_hf_zerogpu")
        assertNotNull(zeroGpu)
        assertTrue(zeroGpu!!.quotaSummary.contains("5 min/day"))
        assertTrue(zeroGpu.limitations.contains("Gradio"))
        assertFalse(zeroGpu.verifiedLiveAccess)
    }

    @Test
    fun checkpointedJobPersistsAdvancesSwitchesFallbackAndExportsJson() {
        val dir = createTempDirectory("self_resource_test").toFile()
        try {
            val repo = SelfResourcefulRepository(dir)
            val created = repo.createChunkedJob("M69 Hindi Subtitle Batch", "res_hf_zerogpu", 3).getOrThrow()
            assertEquals("res_hf_zerogpu", created.resourceId)
            assertEquals(CheckpointJobStatus.QUEUED, created.status)

            val step1 = repo.advanceJob(created.jobId).getOrThrow()
            assertEquals(1, step1.completedChunks)
            assertEquals(CheckpointJobStatus.CHECKPOINT_SAVED, step1.status)

            val switched = repo.recoverWithFallback(created.jobId, "Daily 5 min quota hit").getOrThrow()
            assertEquals("res_kaggle_t4", switched.resourceId)
            assertEquals(1, switched.recoveryAttempts)
            assertEquals(CheckpointJobStatus.SWITCHED_TO_FALLBACK, switched.status)

            val step2 = repo.advanceJob(created.jobId).getOrThrow()
            val step3 = repo.advanceJob(created.jobId).getOrThrow()
            assertEquals(CheckpointJobStatus.COMPLETED, step3.status)
            assertEquals(3, step2.totalChunks)

            val blockedCardJob = repo.createChunkedJob("OTT Backup", "res_cloudflare_r2", 2).getOrThrow()
            assertEquals("res_firebase_storage", blockedCardJob.resourceId)
            assertEquals(CheckpointJobStatus.SWITCHED_TO_FALLBACK, blockedCardJob.status)

            val reportFile: File = repo.exportStatusReport(verifiedRevenueInr = 0.0, actualExpensesInr = 0.0)
            assertTrue(reportFile.exists())
            val json = JSONObject(reportFile.readText())
            assertEquals(0.0, json.getDouble("zero_cost_cap_inr"), 0.0)
            assertEquals(1, json.getInt("completed_tasks"))
            assertEquals(1, json.getInt("active_jobs"))
            assertEquals(1, json.getInt("recovery_attempts"))
            assertEquals(false, json.getBoolean("mission_69_accepted"))
            assertEquals(16, json.getJSONArray("available_free_resources").length())
            assertTrue(repo.deleteJob(blockedCardJob.jobId))
            assertEquals(1, repo.loadJobs().size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun selfResourcefulTabRendersButtonsAndCatalog() {
        composeRule.setContent {
            DarkCinematicTheme {
                SelfResourcefulAiTab(
                    verifiedRevenueInr = 0.0,
                    onOpenStudioRoute = {},
                    onNotify = { _, _ -> }
                )
            }
        }
        composeRule.onNodeWithTag("self_resourceful_list").assertIsDisplayed()
        composeRule.onNodeWithTag("sr_new_job_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("sr_export_status_btn").assertIsDisplayed()
    }
}
