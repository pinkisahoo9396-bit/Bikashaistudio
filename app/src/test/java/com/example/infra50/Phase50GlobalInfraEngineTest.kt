package com.example.infra50

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase50GlobalInfraEngineTest {

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase50GlobalInfraEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase50GlobalInfraEngine(db, null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsAll13ResourceIntelAndSeparatesLimitedTrialsFromAlwaysFree() = runBlocking {
        val ctrl = engine.ensureInitialized()
        assertEquals("BIKASH AI STUDIO", ctrl.companyName)
        assertEquals("Bikash Kumar Naik", ctrl.ownerName)
        assertEquals("PaAbXstreem", ctrl.ottPlatformName)
        assertEquals("partnership.bikashaistudio@gmail.com", ctrl.officialContactEmail)
        assertTrue(ctrl.zeroCostFirstEnforced)
        assertEquals(0.0, ctrl.verifiedActualInfraSpendInr, 0.001)

        val resources = db.phase50ResourceIntelDao().getAll()
        assertEquals(13, resources.size)
        val limitedTrials = resources.filter { it.isLimitedTrial }
        assertTrue("Expected limited trial programs flagged explicitly", limitedTrials.isNotEmpty())
        limitedTrials.forEach { trial ->
            assertFalse(
                "Limited trial must NEVER be labeled permanent free: ${trial.durationLabel}",
                trial.durationLabel.contains("Permanent Free", ignoreCase = true) && !trial.durationLabel.contains("NOT Permanent Free", ignoreCase = true)
            )
        }
    }

    @Test
    fun storageUploadGuardBlocksCopyrightedCloudUploadWithoutOwnerAuth() = runBlocking {
        engine.ensureInitialized()
        val adapters = db.phase50StorageAdapterDao().getAll()
        assertEquals(5, adapters.size)

        val blocked = engine.attemptCloudAssetUpload("CLOUDFLARE_R2_S3", "Surya_Putra_Master.mp4", isCopyrighted = true)
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message?.contains("OWNER_APPROVAL_REQUIRED") == true)

        val gates = db.phase50InfraApprovalGateDao().getAll()
        assertTrue(gates.any { it.category == "COPYRIGHTED_CLOUD_UPLOAD" && it.status == "OWNER_APPROVAL_REQUIRED" })

        val unconfigured = engine.attemptCloudAssetUpload("CLOUDFLARE_R2_S3", "Public_Trailer.mp4", isCopyrighted = false)
        assertTrue(unconfigured.isFailure)
        assertTrue(unconfigured.exceptionOrNull()?.message?.contains("CONFIGURATION_REQUIRED") == true)
    }

    @Test
    fun cdnAdaptersAnd4kHdrTranscodingHonestyGateEnforced() = runBlocking {
        engine.ensureInitialized()
        val cdns = db.phase50CdnAdapterDao().getAll()
        assertEquals(4, cdns.size)
        assertTrue(cdns.any { it.recommendedPrimary })

        val jobs = db.phase50TranscodingJobDao().getAll()
        assertEquals(2, jobs.size)
        jobs.forEach { job ->
            assertFalse("No job may claim 4K/HDR without full pipeline verification", job.claimed4kHdrOutput)
            val attempt = engine.attemptClaim4kHdrOutput(job.jobId)
            assertTrue(attempt.isFailure)
            assertTrue(attempt.exceptionOrNull()?.message?.contains("HONESTY BLOCK") == true)
        }
    }

    @Test
    fun smartTvPublishGateBlocksUnverifiedStorePublicationAcrossAll6Platforms() = runBlocking {
        engine.ensureInitialized()
        val platforms = db.phase50SmartTvBuildDao().getAll()
        assertEquals(6, platforms.size)
        platforms.forEach { tv ->
            assertFalse(tv.publishedToStore)
            val attempt = engine.attemptPublishSmartTvBuild(tv.platformCode)
            assertTrue(attempt.isFailure)
            assertTrue(attempt.exceptionOrNull()?.message?.contains("PUBLISH BLOCKED") == true)
        }
    }

    @Test
    fun rightsAndPartnershipsLockBindingContractsAndUndocumentedDistribution() = runBlocking {
        engine.ensureInitialized()
        val partners = db.phase50RightsPartnerDao().getAll()
        assertEquals(8, partners.size)
        partners.forEach { p ->
            assertEquals("partnership.bikashaistudio@gmail.com", p.officialContactChannel)
            assertFalse(p.bindingAgreementSignedByOwner)
        }

        val firstCode = partners.first().partnerCode
        val prep = engine.prepareTruthfulPartnerProposal(firstCode)
        assertTrue(prep.isSuccess)
        assertEquals("AWAITING_OWNER_APPROVAL", prep.getOrThrow().partnershipStatus)

        // Undocumented rights -> blocked
        val noRights = engine.attemptSignBindingAgreementOrDistribute(firstCode, ownerExplicitlyApproved = true)
        assertTrue(noRights.isFailure)
        assertTrue(noRights.exceptionOrNull()?.message?.contains("RIGHTS BLOCK") == true)

        // Documented rights without Owner approval -> still blocked
        val updated = db.phase50RightsPartnerDao().getByCode(firstCode)!!.copy(rightsDocumented = true)
        db.phase50RightsPartnerDao().upsert(updated)
        val noOwner = engine.attemptSignBindingAgreementOrDistribute(firstCode, ownerExplicitlyApproved = false)
        assertTrue(noOwner.isFailure)
        assertTrue(noOwner.exceptionOrNull()?.message?.contains("OWNER_APPROVAL_REQUIRED") == true)
    }

    @Test
    fun eightIndependentBikashEnginesAndZeroCostFirstControllerWorkProperly() = runBlocking {
        engine.ensureInitialized()
        val modules = db.phase50TechModuleDao().getAll()
        assertEquals(8, modules.size)
        modules.forEach { mod ->
            assertTrue(mod.cleanRoomOriginal)
            assertTrue(mod.unitTested)
        }

        val costs = db.phase50CostControlDao().getAll()
        assertEquals(8, costs.size)

        val paidAttempt = engine.attemptPaidInfraPurchase("CDN_BANDWIDTH", 5000.0)
        assertTrue(paidAttempt.isFailure)
        assertTrue(paidAttempt.exceptionOrNull()?.message?.contains("OWNER_APPROVAL_REQUIRED") == true)

        val updatedLayer = db.phase50CostControlDao().getByCode("CDN_BANDWIDTH")!!
        assertTrue("Non-essential workload must auto-pause when spend cap reached", updatedLayer.nonEssentialWorkloadPaused)
        assertTrue(db.phase50InfraControlDao().getPrimary()!!.nonEssentialWorkloadsPaused)
    }

    @Test
    fun oneClick14StepCommandPersistsTaskMemoryAndDispatchesToCentralAiCeo() = runBlocking {
        engine.ensureInitialized()
        val run1 = engine.executeOneClickBuildAndManageGlobalInfra()
        assertTrue(run1.isSuccess)
        val report1 = run1.getOrThrow()
        assertTrue(report1.contains("14-STEP GLOBAL OTT INFRASTRUCTURE REPORT"))
        assertTrue(report1.contains("Firebase is NOT used for cinema video storage/CDN"))

        val ctrl1 = db.phase50InfraControlDao().getPrimary()!!
        assertEquals(1, ctrl1.totalOneClickInfraRuns)
        assertTrue(ctrl1.completed14StepCodesCsv.contains("STEP_03_05_RESOURCE_DISCOVERY"))
        assertTrue(ctrl1.completed14StepCodesCsv.contains("STEP_06_09_TECH_MODULES"))

        // Second run should remember completed tasks and skip redundant setup steps
        val run2 = engine.executeOneClickBuildAndManageGlobalInfra()
        assertTrue(run2.isSuccess)
        assertTrue(run2.getOrThrow().contains("2 redundant steps skipped"))
        assertEquals(2, db.phase50InfraControlDao().getPrimary()!!.totalOneClickInfraRuns)

        // Verify dispatch into Central Phase 33 BIKASH AI CEO Audit Log
        val centralLogs = db.aiCeoAuditLogDao().getRecent()
        assertTrue(centralLogs.any { it.actor == "GLOBAL_INFRA_CEO_PHASE50" })
    }

    @Test
    fun credentialSafetyDestructiveMigrationGateAndSafeRecovery() = runBlocking {
        engine.ensureInitialized()
        assertTrue(engine.validateNoBankingOrPrivateCredentials("Here is my UPI PIN 1234").isFailure)
        assertTrue(engine.validateNoBankingOrPrivateCredentials("My bank password is secret").isFailure)
        assertTrue(engine.validateNoBankingOrPrivateCredentials("Cloudflare R2 public bucket spec").isSuccess)

        val destr = engine.requestDestructiveMigration("Drop legacy object bucket")
        assertTrue(destr.isFailure)
        assertTrue(db.phase50InfraApprovalGateDao().getAll().any { it.category == "DESTRUCTIVE_MIGRATION" })

        val health = engine.runSafeReversibleHealthCheck()
        assertTrue(health.isSuccess)
        assertEquals(1, db.phase50InfraControlDao().getPrimary()!!.safeAutoRecoveriesCount)

        val snap = engine.createBackupRollbackSnapshot()
        assertTrue(snap.lastRollbackSnapshotTag.startsWith("infra50-snapshot-"))
    }

    @Test
    fun phase48EmergencyStopCascadesIntoPhase50AndHaltsWorker() = runBlocking {
        engine.ensureInitialized()
        val brain = Phase48CompanyBrainEngine(db, null)
        brain.ensureInitialized()

        val stopRes = brain.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP)
        assertTrue(stopRes.isSuccess)
        assertTrue(db.phase50InfraControlDao().getPrimary()!!.emergencyShutdownActive)

        // Blocked while emergency shutdown active
        assertTrue(engine.executeOneClickBuildAndManageGlobalInfra().isFailure)

        // Clear emergency stop cascades back to false
        brain.clearEmergencyStop()
        assertFalse(db.phase50InfraControlDao().getPrimary()!!.emergencyShutdownActive)
        assertTrue(engine.executeOneClickBuildAndManageGlobalInfra().isSuccess)

        // WorkManager worker runs cleanly on real Room instance
        val worker = TestListenableWorkerBuilder<Phase50InfraOpsWorker>(context).build()
        val workResult = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), workResult)
    }

    @Test
    fun roomMigration30To31CreatesAll11TablesAnd7UniqueIndexes() {
        val dbName = "test_phase50_mig_30_31.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(30) {
                    override fun onCreate(db: SupportSQLiteDatabase) { /* minimal v30 stub */ }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_30_31.migrate(rawDb)

        val expectedTables = listOf(
            "phase50_resource_intel",
            "phase50_storage_adapters",
            "phase50_cdn_adapters",
            "phase50_transcoding_jobs",
            "phase50_smart_tv_builds",
            "phase50_rights_partners",
            "phase50_tech_modules",
            "phase50_cost_controls",
            "phase50_infra_approval_gates",
            "phase50_infra_control",
            "phase50_infra_audit_logs"
        )
        expectedTables.forEach { tbl ->
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'").use { c ->
                assertTrue("Missing Phase 50 table: $tbl", c.moveToFirst())
            }
        }

        val expectedIndexes = listOf(
            "index_phase50_resource_intel_providerCode",
            "index_phase50_storage_adapters_adapterCode",
            "index_phase50_cdn_adapters_cdnCode",
            "index_phase50_smart_tv_builds_platformCode",
            "index_phase50_rights_partners_partnerCode",
            "index_phase50_tech_modules_moduleCode",
            "index_phase50_cost_controls_costLayerCode"
        )
        expectedIndexes.forEach { idx ->
            rawDb.query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'").use { c ->
                assertTrue("Missing Phase 50 unique index: $idx", c.moveToFirst())
            }
        }
        helper.close()
        SQLiteDatabase.deleteDatabase(context.getDatabasePath(dbName))
    }
}
