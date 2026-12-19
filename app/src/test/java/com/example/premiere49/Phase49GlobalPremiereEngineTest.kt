package com.example.premiere49

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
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
class Phase49GlobalPremiereEngineTest {

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase49GlobalPremiereEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase49GlobalPremiereEngine(db, null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsAll10Territories8Events10MarketingChannels6PartnersAndBigScreenInfra() = runBlocking {
        val ctrl = engine.ensureInitialized()
        assertEquals("BIKASH AI STUDIO", ctrl.companyName)
        assertEquals("PaAbXstreem", ctrl.ottPlatformName)
        assertEquals("Bikash Kumar Naik", ctrl.ownerName)
        assertEquals("partnership.bikashaistudio@gmail.com", ctrl.officialContactEmail)
        assertEquals("Asia/Kolkata", ctrl.defaultTimezone)
        assertEquals(0.0, ctrl.verifiedActualPremiereRevenueInr, 0.001)
        assertFalse(ctrl.emergencyReleaseSuspensionActive)

        val territories = db.phase49TerritoryReleaseDao().getAll()
        assertEquals(10, territories.size)
        val expectedCodes = setOf("IN", "US", "UK", "CA", "AU", "EU", "ME", "SEA", "AF", "GL")
        assertEquals(expectedCodes, territories.map { it.territoryCode }.toSet())

        val events = db.phase49PremiereEventDao().getAll()
        assertEquals(8, events.size)

        val campaigns = db.phase49MarketingCampaignDao().getAll()
        assertEquals(10, campaigns.size)

        val partners = db.phase49DistributionPartnerDao().getAll()
        assertEquals(6, partners.size)
        assertTrue(partners.all { it.contactEmailUsed == "partnership.bikashaistudio@gmail.com" })
        assertTrue(partners.none { it.contractSignedByOwner })

        val infra = db.phase49BigScreenInfraDao().getAll()
        assertEquals(9, infra.size)
        assertTrue(infra.any { it.platformOrLayerName.contains("Android TV", ignoreCase = true) })
        assertTrue(infra.any { it.platformOrLayerName.contains("HLS", ignoreCase = true) })

        val intel = db.phase49AudienceIntelDao().getAll()
        assertTrue(intel.isNotEmpty())
        assertTrue(intel.all { it.verifiedTrailerViews == 0L })
    }

    @Test
    fun oneClickWorldwidePremiereExecutes12StepsHonestGatesAndDispatchesToCentralAiCeo() = runBlocking {
        engine.ensureInitialized()
        val result = engine.executeOneClickWorldwidePremiereAndPromotion("prem49_surya_putra")
        assertTrue("Expected 12-Step One-Click Premiere success: ${result.exceptionOrNull()}", result.isSuccess)
        val report = result.getOrThrow()
        assertTrue(report.contains("12-STEP ONE CLICK WORLDWIDE PREMIERE REPORT"))
        assertTrue(report.contains("INR 0.00"))
        assertTrue(report.contains("NO_LIVE_TELEMETRY_YET"))

        val updatedPlan = db.phase49MoviePremierePlanDao().getById("prem49_surya_putra")!!
        assertEquals(10, updatedPlan.promoKitGeneratedCount)
        assertFalse("Must NOT mark liveVerified=true when CDN/HLS/playback are unverified", updatedPlan.liveVerified)
        assertNotEquals("LIVE_AND_VERIFIED", updatedPlan.honestStatus)

        val ctrl = db.phase49PremiereControlDao().getPrimary()!!
        assertEquals(1, ctrl.totalOneClickPremiereRuns)
        assertEquals(0.0, ctrl.verifiedActualPremiereRevenueInr, 0.001)

        // Verify Owner approval gates were automatically queued
        val gates = db.phase49PremiereApprovalGateDao().getAll()
        assertTrue(gates.any { it.category == "FILM_RIGHTS_RELEASE" && it.status == "OWNER_APPROVAL_REQUIRED" })
        assertTrue(gates.any { it.category == "PAID_AD_BUDGET" && it.status == "OWNER_APPROVAL_REQUIRED" })

        // Verify Central Phase 33 BIKASH AI CEO received executive audit log
        val ceoLogs = db.aiCeoAuditLogDao().getRecent()
        assertTrue(ceoLogs.any { it.actor == "GLOBAL_PREMIERE_CEO_PHASE49" })
    }

    @Test
    fun strictLiveStreamingGateBlocksFalseLiveClaimUntilAllPrerequisitesVerified() = runBlocking {
        engine.ensureInitialized()
        val blocked = engine.attemptMarkMovieLive("prem49_surya_putra")
        assertTrue(blocked.isFailure)
        val msg = blocked.exceptionOrNull()?.message.orEmpty()
        assertTrue(msg.contains("Cannot mark movie LIVE_AND_VERIFIED"))
        assertTrue(msg.contains("HLS/DASH"))

        // Even if only rights are approved, missing CDN/HLS/playback MUST still fail
        val plan = db.phase49MoviePremierePlanDao().getById("prem49_surya_putra")!!
        db.phase49MoviePremierePlanDao().upsert(plan.copy(rightsVerified = true, ownerRightsApproved = true))
        assertTrue(engine.attemptMarkMovieLive("prem49_surya_putra").isFailure)

        // Only when ALL prerequisites are verified does LIVE_AND_VERIFIED succeed
        db.phase49MoviePremierePlanDao().upsert(
            plan.copy(
                productionCompleted = true,
                rightsVerified = true,
                ownerRightsApproved = true,
                masterExportVerified = true,
                transcodingHlsDashVerified = true,
                subtitlesAndDubbingVerified = true,
                storageAndCdnConfigured = true,
                playbackVerified = true
            )
        )
        val verifiedLive = engine.attemptMarkMovieLive("prem49_surya_putra")
        assertTrue(verifiedLive.isSuccess)
        assertTrue(verifiedLive.getOrThrow().liveVerified)
        assertEquals("LIVE_AND_VERIFIED", verifiedLive.getOrThrow().honestStatus)
    }

    @Test
    fun geoRightsGateBlocksUnlicensedTerritoryDistribution() = runBlocking {
        engine.ensureInitialized()
        val usBlocked = engine.attemptEnableTerritoryDistribution("US")
        assertTrue(usBlocked.isFailure)
        assertTrue(usBlocked.exceptionOrNull() is SecurityException)
        val us = db.phase49TerritoryReleaseDao().getByCode("US")!!
        assertFalse(us.distributionAllowed)

        // Verify audit trail recorded CRITICAL rights block
        val logs = db.phase49PremiereAuditLogDao().getRecent()
        assertTrue(logs.any { it.category == "RIGHTS_GUARD" && it.severity == "CRITICAL" })
    }

    @Test
    fun paidAdGateAndDistributionContractGateStrictlyRequireOwnerApproval() = runBlocking {
        engine.ensureInitialized()
        val paidCamp = db.phase49MarketingCampaignDao().getAll().first { it.isPaidAdvertising }
        val adBlocked = engine.attemptActivateMarketingCampaign(paidCamp.campaignId)
        assertTrue(adBlocked.isFailure)
        assertTrue(adBlocked.exceptionOrNull() is SecurityException)

        val partner = db.phase49DistributionPartnerDao().getAll().first()
        val proposal = engine.prepareDistributionPartnerProposal(partner.partnerId)
        assertTrue(proposal.isSuccess)
        assertTrue(proposal.getOrThrow().proposalPrepared)
        assertFalse(proposal.getOrThrow().contractSignedByOwner)

        val unapprovedSign = engine.attemptSignDistributionContract(partner.partnerId, ownerExplicitlyApproved = false)
        assertTrue(unapprovedSign.isFailure)
        assertTrue(unapprovedSign.exceptionOrNull() is SecurityException)

        val approvedSign = engine.attemptSignDistributionContract(partner.partnerId, ownerExplicitlyApproved = true)
        assertTrue(approvedSign.isSuccess)
        assertTrue(approvedSign.getOrThrow().contractSignedByOwner)
    }

    @Test
    fun emergencyReleaseSuspensionAndPhase48CascadeHaltPremieresAndPromotions() = runBlocking {
        engine.ensureInitialized()
        val brain = Phase48CompanyBrainEngine(db, null)
        brain.ensureInitialized()

        // Trigger Phase 48 Global Emergency Stop -> must cascade to Phase 49!
        val estopRun = brain.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP)
        assertTrue(estopRun.isSuccess)
        val ctrlAfterEstop = db.phase49PremiereControlDao().getPrimary()!!
        assertTrue(ctrlAfterEstop.emergencyReleaseSuspensionActive)

        // Premieres and Promotion Scheduler must be halted during Emergency Release Suspension
        assertTrue(engine.executeOneClickWorldwidePremiereAndPromotion().isFailure)
        assertTrue(engine.runScheduledPromotionSweep().isFailure)

        // Clearing Emergency Stop resumes operations
        brain.clearEmergencyStop()
        val ctrlAfterResume = db.phase49PremiereControlDao().getPrimary()!!
        assertFalse(ctrlAfterResume.emergencyReleaseSuspensionActive)
        assertTrue(engine.runScheduledPromotionSweep().isSuccess)
    }

    @Test
    fun bigScreenPreferencesAndWorkManagerSchedulerExecuteCleanly() = runBlocking {
        engine.ensureInitialized()
        val prefs = engine.updateBigScreenViewerPreferences(
            profileName = "Family Cinema",
            audioLanguage = "Tamil",
            subtitleLanguage = "English",
            incrementWatchlist = true
        )
        assertEquals("Family Cinema", prefs.activeViewerProfileName)
        assertEquals("Tamil", prefs.selectedAudioLanguage)
        assertEquals("English", prefs.selectedSubtitleLanguage)
        assertEquals(1, prefs.watchlistCount)

        // Test WorkManager Phase49PromotionSchedulerWorker
        val worker = TestListenableWorkerBuilder<Phase49PromotionSchedulerWorker>(context).build()
        val workResult = worker.doWork()
        assertEquals(androidx.work.ListenableWorker.Result.success(), workResult)
    }

    @Test
    fun migration29To30CreatesAll10Phase49TablesAnd2UniqueIndexes() {
        val dbName = "migration_29_30_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(29) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Empty v29 baseline
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_29_30.migrate(sqliteDb)

        val expectedTables = listOf(
            "phase49_movie_premiere_plans",
            "phase49_territory_releases",
            "phase49_bigscreen_infra",
            "phase49_premiere_events",
            "phase49_marketing_campaigns",
            "phase49_audience_intel",
            "phase49_distribution_partners",
            "phase49_premiere_approval_gates",
            "phase49_premiere_control",
            "phase49_premiere_audit_logs"
        )
        expectedTables.forEach { table ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing migrated table $table", cursor.moveToFirst())
            cursor.close()
        }

        val expectedIndexes = listOf(
            "index_phase49_movie_premiere_plans_contentId",
            "index_phase49_territory_releases_territoryCode"
        )
        expectedIndexes.forEach { idx ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'")
            assertTrue("Missing migrated unique index $idx", cursor.moveToFirst())
            cursor.close()
        }
        helper.close()
        context.deleteDatabase(dbName)
    }
}
