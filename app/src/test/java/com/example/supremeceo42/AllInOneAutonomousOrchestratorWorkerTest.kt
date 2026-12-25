package com.example.supremeceo42

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase42AutonomousWorkItemEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllInOneAutonomousOrchestratorWorkerTest {

    @Test
    fun orchestratorExecutesAll12TasksSafelyAtZeroCostAndPersistsHindiStatusJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<AllInOneAutonomousOrchestratorWorker>(context)
            .setInputData(workDataOf(AllInOneAutonomousOrchestratorWorker.KEY_TRIGGER_SOURCE to "TEST_RUN"))
            .build()

        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)
        val output = (result as ListenableWorker.Result.Success).outputData
        assertEquals(19, output.getInt("totalTasks", 0))
        assertEquals(0.0, output.getDouble("actualCostInr", -1.0), 0.0001)
        assertTrue(output.getInt("completedCount", 0) >= 11)

        val saved = AllInOneAutonomousOrchestratorWorker.loadLastStatusJson(context)
        assertNotNull(saved)
        assertEquals(19, saved?.optInt("totalTasks"))
        assertFalse(saved?.optBoolean("secretsExposed", true) ?: true)
        assertFalse(saved?.optBoolean("mission69DeviceAccepted", true) ?: true)
        assertEquals("TEST_RUN", saved?.optString("triggerSource"))
        assertTrue((saved?.optString("summaryHindi") ?: "").contains("₹0.00"))

        val snapshot = AllInOneAutonomousOrchestratorWorker.loadLastStatusSnapshot(context)
        assertNotNull(snapshot)
        assertEquals(19, snapshot?.tasks?.size)
        assertTrue(snapshot?.tasks?.any { it.taskId == "security_firebase_audit" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "stalled_task_watchdog" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "zero_cost_gpu_readiness" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "account_boundary_audit" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "github_ci_monitor" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "movie_transformation_m73_audit" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "missutoox_75_xxx_audit" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "supreme_samyam_brain_audit" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "samyam_auto_recovery_sweep" } == true)
        assertTrue(snapshot?.tasks?.any { it.taskId == "mission70_film_and_device_audit" } == true)
        assertEquals("OWNER_SETUP_REQUIRED", snapshot?.androidTestStatus)
    }

    @Test
    fun orchestratorHonorsPhase48EmergencyStopWithoutBypass() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = CinemaAppDatabase.getDatabase(context)
        val brain = Phase48CompanyBrainEngine(db, context)
        val ctrl = brain.ensureInitialized()
        db.phase48BrainControlDao().upsert(ctrl.copy(emergencyStopActive = true))

        val report = AllInOneAutonomousOrchestratorWorker.runAllSafeAutonomousTasks(context, "STOP_TEST")
        val brainOutcome = report.tasks.first { it.taskId == "phase48_brain_health" }
        assertEquals("SKIPPED_OWNER_STOP", brainOutcome.status)
        assertEquals(0.0, report.actualCostInr, 0.0001)
    }

    @Test
    fun stalledTaskWatchdogDetectsStaleInProgressWorkWithoutFakingCompletion() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = CinemaAppDatabase.getDatabase(context)
        val staleTime = System.currentTimeMillis() - (3L * 60L * 60L * 1000L)
        val staleId = "test_stalled_item_m73"
        db.phase42AutonomousWorkItemDao().upsert(
            Phase42AutonomousWorkItemEntity(
                workId = staleId,
                title = "Stalled render check",
                hindiExplanation = "परीक्षण के लिए रुका हुआ कार्य",
                departmentName = "QA",
                autonomyLevel = "LEVEL_1_FULL_ROUTINE",
                workStatus = "IN_PROGRESS",
                honestVerificationTag = "PENDING",
                priorityRank = 2,
                estimatedCostInr = 0.0,
                createdAt = staleTime,
                updatedAt = staleTime
            )
        )

        val report = AllInOneAutonomousOrchestratorWorker.runAllSafeAutonomousTasks(context, "WATCHDOG_TEST")
        assertTrue(report.stalledTasksDetected >= 1)
        assertTrue(report.blockersHindi.contains("रुके हुए"))

        // Must preserve item honestly as IN_PROGRESS (no fake completion, no deletion)
        val reloaded = db.phase42AutonomousWorkItemDao().getById(staleId)
        assertNotNull(reloaded)
        assertEquals("IN_PROGRESS", reloaded?.workStatus)
    }
}
