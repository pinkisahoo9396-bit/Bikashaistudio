package com.example.supremeceo42

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
    fun orchestratorExecutesAll9TasksSafelyAtZeroCostAndPersistsStatusJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<AllInOneAutonomousOrchestratorWorker>(context)
            .setInputData(workDataOf(AllInOneAutonomousOrchestratorWorker.KEY_TRIGGER_SOURCE to "TEST_RUN"))
            .build()

        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)
        val output = (result as ListenableWorker.Result.Success).outputData
        assertEquals(9, output.getInt("totalTasks", 0))
        assertEquals(0.0, output.getDouble("actualCostInr", -1.0), 0.0001)
        assertTrue(output.getInt("completedCount", 0) >= 6)

        val saved = AllInOneAutonomousOrchestratorWorker.loadLastStatusJson(context)
        assertNotNull(saved)
        assertEquals(9, saved?.optInt("totalTasks"))
        assertEquals(false, saved?.optBoolean("secretsExposed", true))
        assertEquals("TEST_RUN", saved?.optString("triggerSource"))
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
}
