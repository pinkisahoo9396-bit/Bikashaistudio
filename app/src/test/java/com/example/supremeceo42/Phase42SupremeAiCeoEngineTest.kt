package com.example.supremeceo42

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase42AutonomousWorkItemEntity
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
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
class Phase42SupremeAiCeoEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
    private lateinit var engine: Phase42SupremeAiCeoEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = null)
        empireEngine = Phase41EmpireOsEngine(database = database, ceoEngine = ceoEngine, ottEngine = ottEngine, context = null)
        engine = Phase42SupremeAiCeoEngine(database = database, ceoEngine = ceoEngine, ottEngine = ottEngine, empireEngine = empireEngine, context = null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun ensureInitialized_seedsStateBaselineSnapshotElevenMonitorsAndWorkItems() = runBlocking {
        engine.ensureInitialized()

        val state = database.phase42SupremeCeoStateDao().getState()
        assertNotNull(state)
        assertEquals("Bikash Kumar Naik", state!!.ownerName)
        assertEquals(0.0, state.monthlySpendingLimitInr, 0.001)
        assertEquals(0.0, state.verifiedActualRevenueInr, 0.001)
        assertEquals(0.0, state.verifiedActualExpensesInr, 0.001)
        assertTrue(state.level1RoutineAutonomyEnabled)
        assertFalse(state.level2LimitedBusinessEnabled)
        assertEquals(16, Phase42SupremeCeoCatalog.ALL_16_FILMMAKING_DEPARTMENTS.size)
        assertEquals(11, Phase42SupremeCeoCatalog.ALL_11_BUSINESS_GROWTH_WORKSTREAMS.size)
        assertEquals(11, database.phase42SelfMonitorCheckDao().getAll().size)
        assertEquals(1, database.phase42StableSnapshotDao().getAll().size)
        assertTrue(database.phase42AutonomousWorkItemDao().getAll().size >= 3)
    }

    @Test
    fun runAutonomousSelfManagingCycle_executesWithoutWaitingAndHonorsPauseAndEmergencyStop() = runBlocking {
        val firstRun = engine.runAutonomousSelfManagingCycle()
        assertTrue(firstRun.success)
        assertEquals(1, firstRun.data?.totalAutonomousCyclesRun)
        assertTrue(firstRun.data?.lastDailyReportHindi?.contains("INR 0.00") == true)
        assertTrue(firstRun.data?.lastMonthlyReportHindi?.contains("INR 0.00") == true)
        assertTrue(database.phase42CeoAuditLogDao().getAll().isNotEmpty())

        // Pause operations blocks autonomous cycle
        engine.updateOwnerProtectionControls(operationsPaused = true)
        val pausedRun = engine.runAutonomousSelfManagingCycle()
        assertFalse(pausedRun.success)
        assertTrue(pausedRun.messageEnglish.contains("PAUSED"))

        // Unpause then activate Emergency Stop All
        engine.updateOwnerProtectionControls(operationsPaused = false, emergencyStopAll = true)
        val stoppedRun = engine.runAutonomousSelfManagingCycle()
        assertFalse(stoppedRun.success)
        assertTrue(stoppedRun.messageEnglish.contains("Emergency Stop"))
    }

    @Test
    fun threeAutonomyLevels_andAllTenLevel3Triggers_strictlyEnforced() = runBlocking {
        engine.ensureInitialized()

        // Level 1 executes immediately at INR 0
        val l1Result = engine.submitAutonomousAction(
            title = "Routine Episode Pacing Analysis",
            hindiExplanation = "एपिसोड पेसिंग की नियमित जाँच।",
            departmentName = "Editing",
            level = CeoAutonomyLevel.LEVEL_1_FULL_ROUTINE,
            estimatedCostInr = 0.0
        )
        assertTrue(l1Result.success)
        assertFalse(l1Result.requiresOwnerApproval)

        // Level 2 exceeding default INR 0.00 limit escalates to Level 3 UNBUDGETED_SPENDING
        val l2OverLimit = engine.submitAutonomousAction(
            title = "Launch Paid Campaign INR 5000",
            hindiExplanation = "INR 5000 विज्ञापन अभियान।",
            departmentName = "Global Marketing",
            level = CeoAutonomyLevel.LEVEL_2_LIMITED_BUSINESS,
            estimatedCostInr = 5000.0
        )
        assertFalse(l2OverLimit.success)
        assertTrue(l2OverLimit.requiresOwnerApproval)

        // Enable Level 2 with INR 10,000 limit -> INR 2,500 executes cleanly
        engine.updateOwnerProtectionControls(level2Enabled = true, monthlySpendingLimitInr = 10_000.0)
        val l2WithinBudget = engine.submitAutonomousAction(
            title = "Prepare Authorized Social Promotion",
            hindiExplanation = "बजट सीमा के भीतर प्रचार ड्राफ्ट।",
            departmentName = "Global Marketing",
            level = CeoAutonomyLevel.LEVEL_2_LIMITED_BUSINESS,
            estimatedCostInr = 2500.0
        )
        assertTrue(l2WithinBudget.success)

        // All 10 mandatory Level 3 triggers MUST lock for Owner approval
        for (trigger in Level3OwnerTrigger.entries) {
            val res = engine.submitAutonomousAction(
                title = "Trigger ${trigger.code}",
                hindiExplanation = trigger.hindiExplanation,
                departmentName = "Owner Protection Gate",
                level = CeoAutonomyLevel.LEVEL_3_OWNER_APPROVAL,
                estimatedCostInr = 100.0,
                triggerIfLevel3 = trigger
            )
            assertFalse("Trigger ${trigger.code} must block auto-execution", res.success)
            assertTrue("Trigger ${trigger.code} must require owner approval", res.requiresOwnerApproval)
        }

        val approvals = database.phase42Level3ApprovalDao().getAll()
        assertTrue(approvals.size >= 11)
        val firstApproval = approvals.first()
        val resolved = engine.resolveLevel3Approval(firstApproval.approvalId, approved = true, ownerNoteHindi = "मालिक द्वारा स्वीकृत")
        assertTrue(resolved.success)
        assertEquals("APPROVED_BY_OWNER", resolved.data?.status)
    }

    @Test
    fun selfMonitoringSafeRecovery_andStableVersionSnapshotRestore_workEndToEnd() = runBlocking {
        engine.ensureInitialized()

        // Inject a stalled IN_PROGRESS local task to verify safe auto-recovery
        database.phase42AutonomousWorkItemDao().upsert(
            Phase42AutonomousWorkItemEntity(
                workId = "work42_stalled_local",
                title = "Stalled Local Storyboard Sync",
                hindiExplanation = "रुका हुआ लोकल कार्य।",
                departmentName = "Cinematography",
                autonomyLevel = CeoAutonomyLevel.LEVEL_1_FULL_ROUTINE.code,
                workStatus = "IN_PROGRESS",
                honestVerificationTag = "IMPLEMENTED",
                priorityRank = 1,
                estimatedCostInr = 0.0,
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )

        val monitorResult = engine.runSelfMonitoringAndSafeRecovery()
        assertTrue(monitorResult.success)
        assertEquals(11, monitorResult.data?.size)
        val queueCheck = monitorResult.data!!.first { it.monitorCode == "03_PRODUCTION_QUEUES" }
        assertEquals("RECOVERED_SAFE", queueCheck.healthLevel)
        assertEquals("COMPLETED", database.phase42AutonomousWorkItemDao().getById("work42_stalled_local")?.workStatus)

        // Save snapshot with INR 1500 limit, then mutate to INR 99999 & pause, then 1-tap restore
        engine.updateOwnerProtectionControls(monthlySpendingLimitInr = 1500.0, level2Enabled = true, operationsPaused = false)
        val snapRes = engine.createStableVersionSnapshot("v42.1-safe-test", "टेस्ट सेफ बैकअप")
        assertTrue(snapRes.success)
        val snapId = snapRes.data!!.snapshotId

        engine.updateOwnerProtectionControls(monthlySpendingLimitInr = 99_999.0, level2Enabled = false, operationsPaused = true)
        assertEquals(99_999.0, database.phase42SupremeCeoStateDao().getState()!!.monthlySpendingLimitInr, 0.001)

        val restoreRes = engine.restoreStableVersionSnapshot(snapId)
        assertTrue(restoreRes.success)
        assertEquals("v42.1-safe-test", restoreRes.data?.currentStableVersionTag)
        assertEquals(1500.0, restoreRes.data!!.monthlySpendingLimitInr, 0.001)
        assertTrue(restoreRes.data!!.level2LimitedBusinessEnabled)
        assertFalse(restoreRes.data!!.operationsPaused)
    }

    @Test
    fun roomMigration26To27_createsAllSixPhase42Tables() {
        val dbName = "migration_26_27_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(26) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v26 (id TEXT PRIMARY KEY NOT NULL)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_26_27.migrate(sqlDb)

        val expectedTables = listOf(
            "phase42_supreme_ceo_state",
            "phase42_autonomous_work_items",
            "phase42_level3_approvals",
            "phase42_self_monitor_checks",
            "phase42_stable_snapshots",
            "phase42_ceo_audit_logs"
        )
        for (table in expectedTables) {
            val cursor = sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected table $table to exist after MIGRATION_26_27", cursor.moveToFirst())
            cursor.close()
        }
        helper.close()
        context.deleteDatabase(dbName)
    }
}
