package com.example.empire41

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.ott40.OttContentFormat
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
class Phase41EmpireOsEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var engine: Phase41EmpireOsEngine
    private var fakeNowMs: Long = 1_772_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(
            database = database,
            marketingEngine = marketing,
            firestoreSync = null,
            clockMs = { fakeNowMs }
        )
        ottEngine = PaAbXstreemOttEngine(
            database = database,
            ceoEngine = ceoEngine,
            marketingEngine = marketing,
            context = null,
            clockMs = { fakeNowMs }
        )
        val evolve = SelfEvolvingIntelligenceEngine(
            database = database,
            ceoEngine = ceoEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
        engine = Phase41EmpireOsEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            marketingEngine = marketing,
            evolveEngine = evolve,
            context = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `Empire OS initialization seeds 8 Executive Sub-CEOs 12 Master Pillars 7 honest real-world infra pillars and safe Owner locks`() = runBlocking {
        engine.ensureInitialized()

        assertEquals(8, database.phase41EmpireSubCeoDao().getAll().size)
        assertEquals(12, MasterIntelligencePillar.entries.size)
        assertEquals(5, OwnerAuthorityDomain.entries.size)

        val infra = database.phase41EmpireInfraReadinessDao().getAll()
        assertEquals(7, infra.size)
        assertTrue("No external production infra pillar should claim live operational status before Owner provisioning", infra.none { it.isLiveExternalOperational })

        val gov = database.phase41EmpireGovernanceDao().getConfig()!!
        assertEquals("Bikash Kumar Naik", gov.ownerName)
        assertEquals("SUPERVISED_EMPIRE", gov.empireMode)
        assertTrue(gov.externalActionsLocked)
        assertTrue(gov.financialSpendingLocked)
        assertFalse(gov.empireEmergencyStop)
    }

    @Test
    fun `10-Step Autonomous Daily Operations Cycle orchestrates all 8 Sub-CEOs honestly across Production OTT Marketing and Dev Lab`() = runBlocking {
        val cycleRes = engine.executeAutonomousDailyOperationsCycle(
            storyTheme = "Kalinga Future 2099",
            contentFormat = OttContentFormat.MICRO_DRAMA,
            primaryLanguageCode = "hi",
            genre = "Sci-Fi Thriller"
        )
        assertTrue(cycleRes.success)
        val cycle = cycleRes.data!!
        assertNotNull(cycle.linkedOttContentId)
        assertNotNull(cycle.linkedCampaignId)
        assertNotNull(cycle.linkedResearchProposalId)
        assertEquals(10, cycle.stepsCompletedLocal + cycle.stepsBlockedOwnerOrExternal)

        val steps = database.phase41EmpireDailyStepDao().getForCycle(cycle.cycleId)
        assertEquals(10, steps.size)
        assertEquals("BLOCKED_QUALITY_GATE", steps.first { it.stepNumber == 3 }.executionStatus)
        assertEquals("BLOCKED_OWNER_APPROVAL", steps.first { it.stepNumber == 5 }.executionStatus)
        assertEquals("EXTERNAL_INFRA_REQUIRED", steps.first { it.stepNumber == 6 }.executionStatus)
        assertEquals("EXTERNAL_INFRA_REQUIRED", steps.first { it.stepNumber == 9 }.executionStatus)

        // All 8 Sub-CEOs incremented delegated tasks
        assertTrue(database.phase41EmpireSubCeoDao().getAll().all { it.delegatedTasksCount == 1 })
        assertEquals(1, database.phase41EmpireGovernanceDao().getConfig()!!.totalCyclesExecuted)
    }

    @Test
    fun `Executive directives enforce Owner Final Authority Gates for spending and external APIs and respect Emergency Stop`() = runBlocking {
        // 1. Safe local directive succeeds
        val safeDir = engine.dispatchExecutiveDirective(
            role = EmpireSubCeoRole.RESEARCH_CEO,
            directiveTitle = "Benchmark Open Codec Metadata",
            directiveDetails = "Analyze HLS subtitle metadata schema locally.",
            proposedSpendUsd = 0.0,
            touchesExternalApi = false
        )
        assertTrue(safeDir.success)
        assertEquals(1, safeDir.data!!.delegatedTasksCount)

        // 2. Paid directive triggers LARGE_SPENDING Owner Gate
        val paidDir = engine.dispatchExecutiveDirective(
            role = EmpireSubCeoRole.TECHNOLOGY_CEO,
            directiveTitle = "Provision Cloud GPU Cluster",
            directiveDetails = "Allocate 4x A100 nodes for rendering.",
            proposedSpendUsd = 750.0,
            touchesExternalApi = false
        )
        assertFalse(paidDir.success)
        assertTrue(paidDir.requiresOwnerApproval)

        // 3. External API directive triggers EXTERNAL_ACTIVITIES Owner Gate
        val extDir = engine.dispatchExecutiveDirective(
            role = EmpireSubCeoRole.MARKETING_CEO,
            directiveTitle = "Publish Official YouTube Ad Burst",
            directiveDetails = "Push trailer ad via OAuth.",
            proposedSpendUsd = 0.0,
            touchesExternalApi = true
        )
        assertFalse(extDir.success)
        assertTrue(extDir.requiresOwnerApproval)

        val gates = database.phase41EmpireOwnerGateDao().getAll()
        assertEquals(2, gates.size)
        assertTrue(gates.all { it.status == "PENDING_OWNER_APPROVAL" })

        // Owner resolves gate
        val resolved = engine.resolveOwnerFinalAuthorityGate(gates.first().gateId, approved = true)
        assertTrue(resolved.success)
        assertEquals("APPROVED_BY_OWNER", resolved.data!!.status)

        // 4. Emergency Stop halts directives and daily cycles immediately
        engine.updateEmpireGovernance(empireEmergencyStop = true)
        val haltedDir = engine.dispatchExecutiveDirective(
            role = EmpireSubCeoRole.PRODUCTION_CEO,
            directiveTitle = "Should Halt",
            directiveDetails = "Blocked during emergency stop"
        )
        assertFalse(haltedDir.success)
        val haltedCycle = engine.executeAutonomousDailyOperationsCycle("Halted Theme")
        assertFalse(haltedCycle.success)
    }

    @Test
    fun `Unified Empire Report honestly states INR 0_00 verified revenue Owner identity and external infra status`() = runBlocking {
        engine.ensureInitialized()
        val reportRes = engine.generateUnifiedEmpireReport()
        assertTrue(reportRes.success)
        val text = reportRes.data!!
        assertTrue(text.contains("Bikash Kumar Naik"))
        assertTrue(text.contains("INR 0.00"))
        assertTrue(text.contains("NOT CONNECTED"))
        assertTrue(text.contains("0/7 external production pillars live"))
    }

    @Test
    fun `Room MIGRATION_25_26 creates all 6 Phase 41 Empire OS tables non-destructively while preserving v25 data`() {
        val dbName = "phase41_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(25) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase40_sentinel (id INTEGER PRIMARY KEY, marker TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase40_sentinel (id, marker) VALUES (1, 'preserved_v25')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_25_26.migrate(rawDb)

        val expectedTables = listOf(
            "phase41_empire_executive_ceos",
            "phase41_empire_daily_cycles",
            "phase41_empire_daily_steps",
            "phase41_empire_infra_readiness",
            "phase41_empire_governance_state",
            "phase41_empire_owner_gates"
        )
        for (table in expectedTables) {
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table after MIGRATION_25_26", cursor.moveToFirst())
            }
        }
        rawDb.query("SELECT marker FROM phase40_sentinel WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved_v25", cursor.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }
}
