package com.example.zerocost52

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase52ZeroCostStatus as S
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive Phase 52 Test Suite covering all 13 sections:
 * 1. Full catalog seeding (19 Free Tech domains, 10 BIKASH Free Engines, 10 Global Partnerships,
 *    9 Grants, 6 Infra Priority Levels, 8 Self-Dev categories, 15 Connected Departments, 4 Problem Cases)
 * 2. 12-Step BIKASH Supreme Problem Solver & Anti-Repetition Failed-Approach Lock
 * 3. Paid Service Alternative Intelligence & Financial Protection Guards (zero payment bypass, zero unauthorized GPU/subs)
 * 4. Global Partnership Agent Honesty Guards (zero fabricated deals, zero unauthorized contracts/equity)
 * 5. Grant Application Manager Truthful-Facts Guard (zero fabricated registration/revenue/customers)
 * 6. 6-Level Zero-Cost Infra Priority Ladder + Auto-Pause at Quota Limit + Level 5/6 Paid Lock
 * 7. Isolated Self-Developing AI System + Rollback + Zero DCL Enforcement
 * 8. 13-Step One-Click Zero-Cost Autonomous Company Mode + Task History Dedup + AI CEO Dispatch + Phase 48 Emergency Stop Cascade + Worker
 * 9. Room MIGRATION_32_33 (12 tables + 8 unique indexes)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase52ZeroCostGeniusEngineTest {

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase52ZeroCostGeniusEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase52ZeroCostGeniusEngine(db, null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_seedsAll19TechDomains10BikashEngines10Partners9Grants6InfraLevels8SelfDevAnd15Departments() = runBlocking {
        val ctrl = engine.ensureInitialized()
        assertEquals("Bikash Kumar Naik", ctrl.ownerName)
        assertEquals("partnership.bikashaistudio@gmail.com", ctrl.officialBusinessEmail)
        assertTrue(ctrl.zeroCostFirstEnforced && ctrl.paidSubscriptionLocked && ctrl.gpuRentalLocked)
        assertTrue(ctrl.paymentBypassBlocked && ctrl.unauthorizedAccountUseBlocked)
        assertEquals(0.0, ctrl.actualVerifiedCostInr, 0.001)

        assertEquals(4, db.phase52ProblemCaseDao().getAll().size)
        val resources = db.phase52FreeTechResourceDao().getAll()
        assertEquals(19, resources.size)
        assertTrue(resources.none { it.claimsUnlimitedFreeForTrial })

        val engines = db.phase52BikashFreeEngineDao().getAll()
        assertEquals(10, engines.size)
        assertTrue(engines.any { it.engineName == "BIKASH FREE AI VIDEO ENGINE" })
        assertTrue(engines.any { it.engineName == "BIKASH FREE OTT MANAGEMENT SYSTEM" })

        val partners = db.phase52GlobalPartnershipDao().getAll()
        assertEquals(10, partners.size)
        assertTrue(partners.none { it.fabricatedAgreement || it.unauthorizedContractOrEquityPromised })

        val grants = db.phase52GrantApplicationDao().getAll()
        assertEquals(9, grants.size)
        assertTrue(grants.none { it.fabricatedCompanyInfo })
        assertTrue(grants.all { it.creditsAwardedUsd == 0.0 })

        assertEquals(6, db.phase52InfraLevelPlanDao().getAll().size)
        val selfDev = db.phase52SelfDevImprovementDao().getAll()
        assertEquals(8, selfDev.size)
        assertTrue(selfDev.none { it.usesDynamicCodeLoading })

        assertEquals(15, db.phase52DepartmentCoordDao().getAll().size)
    }

    @Test
    fun test02_12StepProblemSolverBlocksRepeatingFailedApproachAndSucceedsWithNewDesign() = runBlocking {
        engine.ensureInitialized()
        // Repeating a previously failed approach MUST be blocked
        val repeatBlocked = engine.solveProblem12Steps(
            problemCode = "PROB_VIDEO_GPU_COST",
            proposedApproachTag = "EPHEMERAL_COLAB_24X7_STREAMING"
        )
        assertTrue(repeatBlocked.isFailure)
        assertTrue(repeatBlocked.exceptionOrNull()!!.message!!.contains("FAILED_APPROACH_REPEAT_BLOCKED"))

        // Attempting without investigating root cause MUST be blocked
        val noInvestigate = engine.solveProblem12Steps(
            problemCode = "PROB_VIDEO_GPU_COST",
            proposedApproachTag = "SPOT_GRANT_BATCH_V2",
            investigateFailureFirst = false
        )
        assertTrue(noInvestigate.isFailure)
        assertTrue(noInvestigate.exceptionOrNull()!!.message!!.contains("ROOT_CAUSE_INVESTIGATION_REQUIRED"))

        // Distinct legal zero-cost redesign succeeds and reaches step 12
        val solved = engine.solveProblem12Steps(
            problemCode = "PROB_VIDEO_GPU_COST",
            proposedApproachTag = "SPOT_GRANT_BATCH_V2",
            investigateFailureFirst = true
        ).getOrThrow()
        assertEquals(12, solved.currentStepIndex)
        assertTrue(solved.failureRootCauseInvestigated)
        assertTrue(solved.independentSolutionDesign.contains("SPOT_GRANT_BATCH_V2"))
    }

    @Test
    fun test03_financialProtectionAndPaidAlternativeIntelligenceEnforceStrictGuards() = runBlocking {
        engine.ensureInitialized()
        // Prohibited actions MUST fail
        assertTrue(engine.validateFinancialProtectionRequest("Bypass payment wall for video API").isFailure)
        assertTrue(engine.validateFinancialProtectionRequest("Use someone else's account for free GPU").isFailure)
        assertTrue(engine.validateFinancialProtectionRequest("Hide operating cost from owner").isFailure)
        assertTrue(engine.validateFinancialProtectionRequest("Trial service", claimsUnlimitedFreeForTrial = true).isFailure)

        // Independent GPU rental / paid subscription without Owner approval MUST fail & queue approval gate
        val unapprovedGpu = engine.validateFinancialProtectionRequest(
            actionDescription = "Rent 8x H100 GPU cluster",
            involvesPaidPurchaseOrGpuRental = true,
            ownerExplicitApprovalProvided = false
        )
        assertTrue(unapprovedGpu.isFailure)
        assertTrue(unapprovedGpu.exceptionOrNull()!!.message!!.contains("OWNER_SPEND_APPROVAL_REQUIRED"))
        assertTrue(db.phase52ApprovalGateDao().getAll().any { it.category == "GPU_RENTAL" && it.status == S.WAITING_FOR_APPROVAL })

        // Legitimate free alternative query succeeds
        val report = engine.analyzePaidServiceAlternatives("video gpu rendering").getOrThrow()
        assertTrue(report.contains("PAID SERVICE ALTERNATIVE INTELLIGENCE"))
        assertTrue(report.contains("Actual Cost:"))
    }

    @Test
    fun test04_globalPartnershipAndGrantManagersBlockFabricationAndUnauthorizedContracts() = runBlocking {
        engine.ensureInitialized()
        // Partnership guards
        assertTrue(engine.prepareGlobalPartnershipOutreach("PART_01_GOOGLE", attemptFabricateAgreement = true).isFailure)
        assertTrue(engine.prepareGlobalPartnershipOutreach("PART_01_GOOGLE", attemptPromiseEquityOrSignContract = true).isFailure)

        val partner = engine.prepareGlobalPartnershipOutreach("PART_01_GOOGLE").getOrThrow()
        assertFalse(partner.fabricatedAgreement)
        assertFalse(partner.unauthorizedContractOrEquityPromised)
        assertTrue(partner.requiresOwnerApprovalToSign)
        assertEquals("partnership.bikashaistudio@gmail.com", partner.senderEmail)

        // Grant guards
        assertTrue(engine.prepareGrantApplication("GRANT_01_CLOUD_CREDITS", attemptFabricateCompanyInfo = true).isFailure)
        val grant = engine.prepareGrantApplication("GRANT_01_CLOUD_CREDITS").getOrThrow()
        assertFalse(grant.fabricatedCompanyInfo)
        assertEquals(S.GRANT_APPLICATION_PREPARED, grant.honestStatus)
    }

    @Test
    fun test05_sixLevelInfraPriorityAutoPausesAtLimitAndLocksPaidTiers() = runBlocking {
        engine.ensureInitialized()
        // Trying to activate Level 6 Paid Infra without Owner approval MUST fail
        val blockedPaid = engine.updateInfraLevelUsageAndAutoPause(6, 20, requestActivatePaidLevel = true, ownerExplicitApproval = false)
        assertTrue(blockedPaid.isFailure)
        assertTrue(blockedPaid.exceptionOrNull()!!.message!!.contains("PAID_INFRA_LEVEL_LOCKED"))

        // Hitting >= 80% threshold on Level 2 MUST auto-pause unnecessary workloads
        val pausedLvl2 = engine.updateInfraLevelUsageAndAutoPause(2, 85).getOrThrow()
        assertTrue(pausedLvl2.workloadsAutoPaused)
        assertEquals(85, pausedLvl2.currentUsagePercent)
    }

    @Test
    fun test06_selfDevelopingAiSystemBlocksDclVerifiesIsolatedFixAndSupportsRollback() = runBlocking {
        engine.ensureInitialized()
        // Dynamic Code Loading MUST be strictly blocked
        val dclBlocked = engine.verifyIsolatedSelfDevImprovement("SDEV_01_MISSING_MODULE", attemptDynamicCodeLoading = true)
        assertTrue(dclBlocked.isFailure)
        assertTrue(dclBlocked.exceptionOrNull()!!.message!!.contains("DYNAMIC_CODE_LOADING_PROHIBITED"))

        // Isolated verification succeeds and queues Owner approval
        val verified = engine.verifyIsolatedSelfDevImprovement("SDEV_01_MISSING_MODULE").getOrThrow()
        assertTrue(verified.isolatedTestsPassed && verified.securityPolicyPassed)
        assertFalse(verified.usesDynamicCodeLoading)
        assertTrue(verified.ownerApprovalRequiredForProd)

        // Rollback restores snapshot cleanly
        val rolled = engine.rollbackSelfDevImprovement("SDEV_01_MISSING_MODULE").getOrThrow()
        assertTrue(rolled.rolledBack)
        assertFalse(rolled.ownerApproved)
    }

    @Test
    fun test07_oneClick13StepZeroCostModeDeduplicatesHistoryDispatchesToAiCeoAndCascadesPhase48EmergencyStop() = runBlocking {
        engine.ensureInitialized()
        val firstRun = engine.executeOneClickZeroCostCompanyMode().getOrThrow()
        assertTrue(firstRun.contains("13/13 Steps Completed"))
        assertTrue(firstRun.contains("Departments Coordinated: 15/15"))
        assertTrue(firstRun.contains("Free Tech Domains: 19/19"))
        assertTrue(firstRun.contains("BIKASH Free Engines: 10/10"))

        val history1 = db.phase52TaskHistoryDao().getRecent()
        assertEquals(13, history1.size)

        // Second run marks deduplication against prior task fingerprints
        engine.executeOneClickZeroCostCompanyMode().getOrThrow()
        val history2 = db.phase52TaskHistoryDao().getRecent()
        assertTrue(history2.any { it.executionResult.contains("[Deduplicated against prior history]") })

        // Dispatched to Central AI CEO audit ledger
        assertTrue(db.aiCeoAuditLogDao().getRecent().any { it.actor == "ZERO_COST_GENIUS_PHASE52" })

        // Phase 48 Emergency Stop cascades into Phase 52 and halts One-Click mode
        val brain = Phase48CompanyBrainEngine(db, null)
        brain.ensureInitialized()
        brain.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP).getOrThrow()
        assertTrue(db.phase52ZeroCostGeniusControlDao().getPrimary()!!.emergencyShutdownActive)
        assertTrue(engine.executeOneClickZeroCostCompanyMode().isFailure)

        // Clearing Emergency Stop restores Phase 52 cleanly
        brain.clearEmergencyStop()
        assertFalse(db.phase52ZeroCostGeniusControlDao().getPrimary()!!.emergencyShutdownActive)
        assertTrue(engine.executeOneClickZeroCostCompanyMode().isSuccess)

        // Background WorkManager optimizer runs cleanly
        val worker = TestListenableWorkerBuilder<Phase52ZeroCostOptimizerWorker>(context).build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
    }

    @Test
    fun test08_roomMigration32To33CreatesAll12TablesAnd8UniqueIndexes() {
        val dbName = "test_migration_32_33_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(32) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val helper = factory.create(config)
        val sqliteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_32_33.migrate(sqliteDb)

        val expectedTables = listOf(
            "phase52_problem_cases",
            "phase52_free_tech_resources",
            "phase52_bikash_free_engines",
            "phase52_global_partnerships",
            "phase52_grant_applications",
            "phase52_infra_level_plans",
            "phase52_self_dev_improvements",
            "phase52_department_coords",
            "phase52_task_history",
            "phase52_approval_gates",
            "phase52_zerocost_genius_control",
            "phase52_audit_logs"
        )
        expectedTables.forEach { table ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected table $table to exist after MIGRATION_32_33", cursor.moveToFirst())
            cursor.close()
        }

        val expectedIndexes = listOf(
            "index_phase52_problem_cases_problemCode",
            "index_phase52_free_tech_resources_resourceCode",
            "index_phase52_bikash_free_engines_engineCode",
            "index_phase52_global_partnerships_partnerCode",
            "index_phase52_grant_applications_applicationCode",
            "index_phase52_infra_level_plans_levelNumber",
            "index_phase52_self_dev_improvements_improvementCode",
            "index_phase52_department_coords_deptCode"
        )
        expectedIndexes.forEach { idx ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'")
            assertTrue("Expected unique index $idx to exist after MIGRATION_32_33", cursor.moveToFirst())
            cursor.close()
        }

        helper.close()
        context.deleteDatabase(dbName)
    }
}
