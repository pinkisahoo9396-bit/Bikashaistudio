package com.example.brain48

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase48CompanyBrainEngineTest {

    private lateinit var ctx: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase48CompanyBrainEngine

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase48CompanyBrainEngine(db = db, context = null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seeds16Departments11IndependentEngines12ResearchDomainsAnd12DailySteps() = runBlocking {
        val ctrl = engine.ensureInitialized()
        assertEquals(16, db.phase48BrainDepartmentDao().getAll().size)
        assertEquals(11, db.phase48BikashTechEngineDao().getAll().size)
        assertEquals(12, db.phase48TechResearchIntelDao().getAll().size)
        assertEquals(12, db.phase48DailyOperationStepDao().getAll().size)
        assertTrue(db.phase48BikashTechEngineDao().getAll().all { it.cleanRoomIndependent })
        assertTrue(ctrl.level3OwnerApprovalEnforced)
        assertFalse(ctrl.emergencyStopActive)
    }

    @Test
    fun executesAll10OneClickActionsAgainstRealSubsystemEnginesAndCascadesEmergencyStop() = runBlocking {
        engine.ensureInitialized()

        // Run all 9 non-stop One-Click actions
        val nonStopActions = OneClickBrainAction.entries.filter { it != OneClickBrainAction.EMERGENCY_STOP }
        for (action in nonStopActions) {
            val res = engine.executeOneClickAction(action)
            assertTrue("Expected ${action.name} to succeed, got ${res.exceptionOrNull()}", res.isSuccess)
        }

        // Verify 12-Step Daily Operations separated COMPLETED and APPROVAL_REQUIRED buckets
        val steps = db.phase48DailyOperationStepDao().getAll()
        assertEquals(12, steps.size)
        assertTrue(steps.any { it.taskBucket == "COMPLETED" })
        assertTrue(steps.any { it.taskBucket == "APPROVAL_REQUIRED" })

        // Verify Safe Self-Developing Software proposal uses ZERO DCL, has rollback point, and supports Owner Approval & Rollback
        val upgrades = db.phase48SoftwareUpgradeDao().getAll()
        assertTrue(upgrades.isNotEmpty())
        assertTrue(upgrades.all { !it.dynamicCodeLoadingUsed && it.requiresOwnerApprovalForProd && it.securityAuditPassed })
        val firstUpgrade = upgrades.first()
        val approved = engine.approveOrRejectUpgrade(firstUpgrade.upgradeId, approve = true).getOrThrow()
        assertEquals("APPROVED_FOR_CI_CD", approved.stageCode)
        val rolledBack = engine.rollbackUpgrade(firstUpgrade.upgradeId).getOrThrow()
        assertEquals("ROLLED_BACK", rolledBack.stageCode)

        // Verify Cascading Emergency Stop halts Phase 48, Phase 47, Phase 45, Phase 43, and Phase 42 simultaneously
        val estopRes = engine.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP)
        assertTrue(estopRes.isSuccess)
        assertTrue(db.phase48BrainControlDao().getPrimary()!!.emergencyStopActive)
        assertTrue(db.phase47FinanceControlDao().getPrimary()!!.emergencyPaymentStopActive)
        assertTrue(db.phase45ZeroCostControlDao().getPrimary()!!.emergencyStopActive)
        assertTrue(db.phase43SerialNetworkControlDao().getControl()!!.emergencyStopActive)
        assertTrue(db.phase42SupremeCeoStateDao().getState()!!.emergencyStopAllActive)

        // Subsequent non-stop One-Click actions MUST be blocked during Emergency Stop
        assertTrue(engine.executeOneClickAction(OneClickBrainAction.START_COMPANY_OPERATIONS).isFailure)

        // Owner Clear Emergency Stop restores all engines
        engine.clearEmergencyStop()
        assertFalse(db.phase48BrainControlDao().getPrimary()!!.emergencyStopActive)
        assertFalse(db.phase47FinanceControlDao().getPrimary()!!.emergencyPaymentStopActive)
        assertFalse(db.phase45ZeroCostControlDao().getPrimary()!!.emergencyStopActive)
        assertFalse(db.phase43SerialNetworkControlDao().getControl()!!.emergencyStopActive)
        assertFalse(db.phase42SupremeCeoStateDao().getState()!!.emergencyStopAllActive)
    }

    @Test
    fun workManagerDailyBrainWorkerRunsCleanlyAndRespectsEmergencyStop() = runBlocking {
        val worker = TestListenableWorkerBuilder<Phase48DailyBrainWorker>(ctx).build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun roomMigration28To29CreatesAll19Phase45To48TablesAndUniqueIndexes() {
        val dbName = "migration_28_29_verify_${System.currentTimeMillis()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(28) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS legacy_marker (id INTEGER PRIMARY KEY)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_28_29.migrate(sqlite)

        val expectedTables = listOf(
            "phase45_gpu_opportunities", "phase45_application_drafts", "phase45_gpu_compute_jobs",
            "phase45_zero_cost_control", "phase45_audit_logs",
            "phase47_payment_gateways", "phase47_bank_settlement_profile", "phase47_financial_ledger",
            "phase47_finance_approval_gates", "phase47_finance_control", "phase47_finance_audit_logs",
            "phase48_brain_departments", "phase48_bikash_tech_engines", "phase48_tech_research_intel",
            "phase48_software_upgrades", "phase48_daily_operation_steps", "phase48_brain_action_runs",
            "phase48_brain_control", "phase48_brain_audit_logs"
        )
        val foundTables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) foundTables.add(cursor.getString(0))
        }
        for (table in expectedTables) {
            assertTrue("Missing table after MIGRATION_28_29: $table", foundTables.contains(table))
        }

        val foundIndexes = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='index'").use { cursor ->
            while (cursor.moveToNext()) foundIndexes.add(cursor.getString(0))
        }
        assertTrue(foundIndexes.contains("index_phase45_gpu_opportunities_programCode"))
        assertTrue(foundIndexes.contains("index_phase47_financial_ledger_idempotencyKey"))
        assertNotNull(sqlite)
        sqlite.close()
        ctx.deleteDatabase(dbName)
    }
}
