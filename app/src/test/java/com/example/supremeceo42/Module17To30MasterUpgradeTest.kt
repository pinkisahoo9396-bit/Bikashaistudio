package com.example.supremeceo42

import android.content.Context
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.missutoox.MissUTooXOttEngine
import com.example.missutoox.MissUTooXOttViewModel
import com.example.missutoox.MissUTooXSecurityBoundary
import com.example.missutoox.MissUTooXTransferRequest
import com.example.ott40.PaAbXstreemCatalog
import com.example.ott40.PaAbXstreemOttEngine
import com.example.serialtv43.Phase43SerialNetworkCatalog
import com.example.serialtv43.Phase43SerialNetworkEngine
import com.example.serialtv43.SerialGenre
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.tier3.production.Tier32OneClickMovieOrchestrator
import com.example.ui.screens.MissUTooXOttScreen
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class Module17To30MasterUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
    private lateinit var supremeCeoEngine: Phase42SupremeAiCeoEngine
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        empireEngine = Phase41EmpireOsEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            context = context
        )
        supremeCeoEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
    }

    @After
    fun tearDown() {
        viewModelStore?.clear()
        viewModelStore = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun test01_roomMigration36To37_createsAll8Module17To30TablesAndPreservesV36Data() {
        val dbFile = File(context.cacheDir, "test_migration_36_37.db").apply { delete() }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(36) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `missutoox_content_library` (`contentId` TEXT NOT NULL, PRIMARY KEY(`contentId`))")
                        db.execSQL("INSERT INTO `missutoox_content_library` (`contentId`) VALUES ('mutx_existing_01')")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_36_37.migrate(writable)

        val expectedTables = listOf(
            "ent_production_orders",
            "ent_promo_campaigns",
            "ent_release_calendar",
            "ent_revenue_intelligence",
            "ent_resource_allocations",
            "ent_qc14_audits",
            "ent_dept22_dispatches",
            "missutoox_takedown_reports"
        )
        expectedTables.forEach { tbl ->
            writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'").use { c ->
                assertTrue("Expected table $tbl after MIGRATION_36_37", c.moveToFirst())
            }
        }
        writable.query("SELECT contentId FROM missutoox_content_library WHERE contentId='mutx_existing_01'").use { c ->
            assertTrue("Existing v36 row should remain intact", c.moveToFirst())
        }
        helper.close()
        dbFile.delete()
    }

    @Test
    fun test02_m17All22CategoriesAndStrict18PlusIsolation() = runBlocking {
        assertEquals(22, EntertainmentContentCategory.entries.size)
        assertEquals(
            MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID,
            EntertainmentContentCategory.LAWFUL_MATURE_18_PLUS.targetDivisionBoundaryId
        )
        EntertainmentContentCategory.entries
            .filter { !it.isAgeRestricted18Plus }
            .forEach { cat ->
                assertEquals(MissUTooXSecurityBoundary.PAABXSTREEM_BOUNDARY_ID, cat.targetDivisionBoundaryId)
            }

        supremeCeoEngine.ensureInitialized()
        val adultRes = supremeCeoEngine.entertainmentIndustryCoordinator.launchCharacterToMovieProduction(
            CharacterToMovieRequest(
                title = "Monsoon Noir 18+",
                storyConcept = "A prestige mature crime mystery in coastal Goa.",
                category = EntertainmentContentCategory.LAWFUL_MATURE_18_PLUS,
                performerAgeYears = 25,
                characterPhotos = listOf(
                    CharacterReferencePhotoInput(
                        characterName = "Aarav Sen",
                        photoUri = "content://media/picker/0/item/42",
                        consentConfirmed = true,
                        rightsConfirmed = true
                    )
                )
            )
        )
        assertTrue(adultRes.isSuccess)
        val adultOrder = adultRes.getOrThrow()
        assertEquals(MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID, adultOrder.targetDivision)

        // Confirm it was NOT added to PaAbXstreem public catalog
        val paabMovies = database.phase40OttMovieDao().getAll()
        assertTrue(paabMovies.none { it.title == "Monsoon Noir 18+" })
        // Confirm it IS inside MISS U TOO X isolated library
        val mutxItems = database.missUTooXDao().getAllContentItems()
        assertTrue(mutxItems.any { it.title == "Monsoon Noir 18+" })
    }

    @Test
    fun test03_m18CharacterPhotoConsentMinorSafetyAnd28StepExecution() = runBlocking {
        assertEquals(28, CharacterToMovieStep28.entries.size)
        supremeCeoEngine.ensureInitialized()
        val coordinator = supremeCeoEngine.entertainmentIndustryCoordinator

        // 1. Block minor photo likeness
        val minorBlocked = coordinator.launchCharacterToMovieProduction(
            CharacterToMovieRequest(
                title = "Blocked Minor Film",
                characterPhotos = listOf(
                    CharacterReferencePhotoInput(
                        characterName = "Young Lead",
                        photoUri = "content://media/picker/0/item/99",
                        consentConfirmed = true,
                        rightsConfirmed = true,
                        subjectIsMinor = true
                    )
                )
            )
        )
        assertTrue(minorBlocked.isFailure)

        // 2. Block unconsented / intimate likeness
        val nonConsensualBlocked = coordinator.launchCharacterToMovieProduction(
            CharacterToMovieRequest(
                title = "Blocked NonConsensual Film",
                characterPhotos = listOf(
                    CharacterReferencePhotoInput(
                        characterName = "Person X",
                        photoUri = "content://media/picker/0/item/100",
                        consentConfirmed = false,
                        rightsConfirmed = true,
                        intimateOrNonConsensualLikeness = true
                    )
                )
            )
        )
        assertTrue(nonConsensualBlocked.isFailure)

        // 3. Valid consented adult photo proceeds through 28 steps + M21 + M22 + M28 + M30
        val valid = coordinator.launchCharacterToMovieProduction(
            CharacterToMovieRequest(
                title = "Surya Horizon",
                storyConcept = "An epic Indian sci-fi story spanning Earth and Mars.",
                category = EntertainmentContentCategory.SCIENCE_FICTION,
                characterPhotos = listOf(
                    CharacterReferencePhotoInput(
                        characterName = "Vikram",
                        photoUri = "content://media/picker/0/item/101",
                        consentConfirmed = true,
                        rightsConfirmed = true
                    )
                )
            )
        )
        assertTrue("Expected valid consented Character-to-Movie run to succeed: ${valid.exceptionOrNull()}", valid.isSuccess)
        val order = valid.getOrThrow()
        assertEquals(MissUTooXSecurityBoundary.PAABXSTREEM_BOUNDARY_ID, order.targetDivision)
        assertTrue(order.likenessRightsVerified)
        assertTrue(order.photoConsentSha256.length == 64)
        assertTrue(order.current28StepNumber in 1..28)

        val brainFacts = database.tier31CompanyMemoryDao().getAll()
        assertTrue(brainFacts.any { it.memoryKey.contains(order.orderId) })
    }

    @Test
    fun test04_m19Daily0600AmSerialAndMicroDramaFactoryWithDurationsAndBackupFallback() = runBlocking {
        supremeCeoEngine.ensureInitialized()
        assertEquals(listOf(10, 15, 20, 30, 45), DailyFactoryProgrammingLineup.SUPPORTED_EPISODE_DURATIONS_MIN)
        assertEquals(listOf(10, 15, 20, 30, 45), Phase43SerialNetworkCatalog.SUPPORTED_DURATIONS_MINUTES)

        val res = supremeCeoEngine.entertainmentIndustryCoordinator.generateDaily0600AmFactorySchedule()
        assertTrue(res.isSuccess)
        val slots = database.phase43DailyEpgSlotDao().getForDate(
            Phase43SerialNetworkEngine(database, ceoEngine, context).todayDateIst()
        )
        assertTrue("Expected >= 5 slots for 06:00 AM daily lineup", slots.size >= 5)
        assertTrue(slots.any { it.startTimeIst == "06:00" })
        assertTrue(slots.any { it.startTimeIst == "06:30" })
        assertTrue(slots.any { it.isBackupSubstituted })
    }

    @Test
    fun test05_m20_m27_m28_m29_qc14LocksFinalReleaseShiftsCalendarAndRoutes22DeptRework() = runBlocking {
        supremeCeoEngine.ensureInitialized()
        val coordinator = supremeCeoEngine.entertainmentIndustryCoordinator
        val master = supremeCeoEngine.module17To30MasterEngine

        val order = coordinator.launchCharacterToMovieProduction(
            CharacterToMovieRequest(
                title = "Prithvi Chronicles",
                category = EntertainmentContentCategory.FEATURE_FILMS
            )
        ).getOrThrow()

        // QC-14 partial failure -> FINAL_RELEASE strictly locked & calendar shifted
        val failedQc = master.run14PointQualityGate(
            orderId = order.orderId,
            input = Qc14EvaluationInput(
                visualQualityPassed = false,
                lipSyncPassed = false,
                videoIntegrityPassed = false,
                codecVerifiedPassed = false,
                playbackTestPassed = false
            )
        ).getOrThrow()

        assertFalse(failedQc.finalReleasePermitted)
        assertEquals("QC_REWORK_REQUIRED", failedQc.honestVerdict)
        assertTrue(failedQc.passedChecksCount < 14)

        val lockedOrder = database.module17To30Dao().getProductionOrderById(order.orderId)!!
        assertFalse(lockedOrder.finalReleaseLabelUnlocked)
        assertTrue(lockedOrder.adjustedPremiereEpochMs > lockedOrder.targetPremiereEpochMs)

        val dispatches = database.module17To30Dao().getDepartmentDispatchesForOrder(order.orderId)
        assertEquals(22, dispatches.size)
        assertTrue(dispatches.any { it.status == "REWORK_REQUESTED" })

        val calEntries = database.module17To30Dao().getAllReleaseCalendar()
            .filter { it.productionOrderId == order.orderId }
        assertEquals(10, calEntries.size)
        assertTrue(calEntries.any { it.blockedByQcOrCapacity && it.milestoneStatus == "SHIFTED_QC_OR_CAPACITY" })

        // Capacity block for ₹0.00 unapproved paid spend
        val blockedCap = master.evaluateAndAllocateResources(
            orderId = order.orderId,
            workloadTitle = "Paid Render Attempt",
            input = ResourceSchedulerInput(estimatedCostInr = 500.0, ownerApprovedPaidSpend = false)
        ).getOrThrow()
        assertEquals("BLOCKED_ZERO_COST_CAP", blockedCap.capacityVerdict)

        // Low storage capacity deferral
        val deferredCap = master.evaluateAndAllocateResources(
            orderId = order.orderId,
            workloadTitle = "Low Storage Check",
            input = ResourceSchedulerInput(availableStorageMb = 100, requiredStorageMb = 512)
        ).getOrThrow()
        assertEquals("DEFERRED_LOW_CAPACITY", deferredCap.capacityVerdict)

        // Passing all 14 QC checks unlocks FINAL_RELEASE_UNLOCKED
        val passedQc = master.run14PointQualityGate(
            orderId = order.orderId,
            input = Qc14EvaluationInput(
                storyPassed = true,
                screenplayContinuityPassed = true,
                characterConsistencyPassed = true,
                visualQualityPassed = true,
                audioQualityPassed = true,
                lipSyncPassed = true,
                subtitleSyncPassed = true,
                videoIntegrityPassed = true,
                codecVerifiedPassed = true,
                playbackTestPassed = true,
                copyrightCleared = true,
                consentVerified = true,
                ageClassificationVerified = true,
                platformComplianceVerified = true
            )
        ).getOrThrow()
        assertTrue(passedQc.finalReleasePermitted)
        assertEquals(14, passedQc.passedChecksCount)
        assertTrue(database.module17To30Dao().getProductionOrderById(order.orderId)!!.finalReleaseLabelUnlocked)
    }

    @Test
    fun test06_m21_m25_m22_m23_m26_promoMatrix18LanguagesRevenueAndHonestOttPackaging() = runBlocking {
        supremeCeoEngine.ensureInitialized()
        val master = supremeCeoEngine.module17To30MasterEngine

        // M21 + M25: 14 deliverables x 6 platforms = 84 rows, apiPostConfirmed strictly false
        val promoRows = master.generate14DeliverablePromoMatrix(
            orderId = "ord_promo_test",
            title = "Agni Astra",
            primaryLanguageCode = "hi"
        )
        assertEquals(84, promoRows.size)
        assertTrue(promoRows.all { !it.apiPostConfirmed })
        assertTrue(promoRows.all { it.honestDispatchStatus == "BLUEPRINT_READY_API_UNCONNECTED" })

        val paidAdEval = master.evaluateAdCompliance(
            isPaidAd = true,
            budgetInr = 2500.0,
            ownerBudgetApproved = false,
            copyrightChecked = true,
            privacyChecked = true,
            ageGateChecked = true,
            adDisclosureChecked = true,
            regionalAdLawChecked = true,
            officialApiConnected = false
        )
        assertEquals("OWNER_BUDGET_REQUIRED", paidAdEval.honestStatus)
        assertFalse(paidAdEval.allCompliancePassed)

        // M22: 18+ global languages (including pa, gu, de, pt) + 10 steps
        assertEquals(18, PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.size)
        assertTrue(PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.any { it.code == "pa" })
        assertTrue(PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.any { it.code == "gu" })
        assertTrue(PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.any { it.code == "de" })
        assertTrue(PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.any { it.code == "pt" })
        assertEquals(10, master.listLocalization10Steps().size)

        val langRows = master.ensure18PlusLocalizationMatrix("ott_test_18", "MOVIE", "Agni Astra")
        assertEquals(18, langRows.size)

        // M23: Honest HLS/DASH packaging reports OWNER_SETUP_REQUIRED when worker not configured
        val client = Tier2CloudWorkerClient(context, Tier2FirestoreJobQueueRepository(context))
        val ottPkg = master.packageContentForOtt("ott_test_18", client)
        assertFalse(ottPkg.packaged)
        assertEquals("OWNER_SETUP_REQUIRED", ottPkg.honestStatus)

        // M26: 10 Revenue channels all ₹0.00 unverified unless Phase 47 Finance Control verifies
        val revRows = master.sync10ChannelRevenueLedger()
        assertEquals(10, revRows.size)
        assertEquals(0.0, revRows.sumOf { it.verifiedActualRevenueInr }, 0.0001)
    }

    @Test
    fun test07_m24_missUTooXTakedownQuarantineResolutionAndGeoBlocking() = runBlocking {
        val brain = Tier31CompanyBrainEngine(database = database, context = context)
        val orch = Tier32OneClickMovieOrchestrator(database = database, companyBrain = brain, ottEngine = ottEngine, context = context)
        val mutx = MissUTooXOttEngine(database = database, companyBrain = brain, movieOrchestrator = orch, context = context)
        mutx.ensureInitialized()

        val item = mutx.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Shadows of Noir (18+)",
                storyConcept = "A lawful mature crime investigation story with adult cast.",
                genre = "18+ Mature Crime",
                performerName = "Kabir Malhotra",
                performerAgeYears = 28,
                idVerificationRef = "KYC-IND-2026-909",
                informedConsentSigned = true,
                copyrightClearanceRef = "CR-IND-2026-909",
                copyrightVerified = true
            )
        ).getOrThrow()

        // Geo-blocking check
        assertTrue(mutx.validateViewerRegionAccess(item.contentId, "IN").isSuccess)
        assertTrue(mutx.validateViewerRegionAccess(item.contentId, "KP").isFailure)

        // Abuse report -> Immediate quarantine
        val report = mutx.submitTakedownOrAbuseReport(
            contentId = item.contentId,
            reporterIdentifier = "trust_desk_01",
            reason = MissUTooXTakedownReason.PRIVACY_REQUEST,
            details = "Performer requested temporary privacy audit."
        ).getOrThrow()
        assertEquals("OPEN_CONTENT_QUARANTINED", report.status)
        assertEquals("QUARANTINED_PENDING_REVIEW", database.missUTooXDao().getContentById(item.contentId)?.releaseStatus)

        // Execute takedown
        val resolved = mutx.resolveTakedownReport(report.reportId, executeTakedown = true).getOrThrow()
        assertEquals("TAKEDOWN_EXECUTED", resolved.status)
        assertEquals("REMOVED_TAKEDOWN_EXECUTED", database.missUTooXDao().getContentById(item.contentId)?.releaseStatus)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test08_uiSmoke_module17To30PanelAndMissUTooXTakedownControls() {
        val store = ViewModelStore().also { viewModelStore = it }
        val ceoVm = ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = supremeCeoEngine)
        )[Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = ceoVm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            ceoVm.uiState.value.entertainmentIndustry != null
        }

        composeRule.onNodeWithTag("ceo42_tab_tier3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_tier3_control_center").performScrollToNode(hasTestTag("m17_30_industry_command_card"))
        composeRule.onNodeWithTag("m17_30_industry_command_card").assertExists()
        composeRule.onNodeWithTag("m18_pick_character_photo_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m18_launch_character_movie_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m19_run_daily_factory_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !ceoVm.uiState.value.isBusy &&
                (ceoVm.uiState.value.entertainmentIndustry?.daily0600AmScheduleStatus?.contains("SLOTS") == true)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test09_uiSmoke_missUTooXComplianceTabRendersTakedownAndGeoControls() {
        val brain = Tier31CompanyBrainEngine(database = database, context = context)
        val orch = Tier32OneClickMovieOrchestrator(database = database, companyBrain = brain, ottEngine = ottEngine, context = context)
        val mutx = MissUTooXOttEngine(database = database, companyBrain = brain, movieOrchestrator = orch, context = context)
        runBlocking { mutx.ensureInitialized() }

        val store = ViewModelStore().also { viewModelStore = it }
        val mutxVm = ViewModelProvider(
            store,
            MissUTooXOttViewModel.Factory(injectedEngine = mutx)
        )[MissUTooXOttViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                MissUTooXOttScreen(
                    onBack = {},
                    onOpenStudioRoute = {},
                    injectedViewModel = mutxVm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            mutxVm.uiState.value.snapshot != null
        }

        composeRule.onNodeWithTag("mutx_tab_compliance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mutx_geo_check_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mutx_takedown_card").performScrollTo().assertIsDisplayed()
    }
}
