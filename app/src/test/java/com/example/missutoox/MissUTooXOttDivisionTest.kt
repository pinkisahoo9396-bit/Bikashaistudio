package com.example.missutoox

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.QaExoPlayerPlaybackVerifier
import com.example.qa57.QaExoPlayerVerificationResult
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.orchestrator25.Mp4MediaVerificationReport
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.tier3.production.Tier32Mp4Inspector
import com.example.tier3.production.Tier32OneClickMovieOrchestrator
import com.example.ui.screens.MissUTooXOttScreen
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class MissUTooXOttDivisionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var paAbXstreemEngine: PaAbXstreemOttEngine
    private lateinit var companyBrain: Tier31CompanyBrainEngine
    private lateinit var orchestrator: Tier32OneClickMovieOrchestrator
    private lateinit var engine: MissUTooXOttEngine
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        paAbXstreemEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        companyBrain = Tier31CompanyBrainEngine(database = database, context = context)
        orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = paAbXstreemEngine,
            context = context
        )
        engine = MissUTooXOttEngine(
            database = database,
            companyBrain = companyBrain,
            movieOrchestrator = orchestrator,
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
    fun test01_roomMigration35To36_createsAllSevenIsolatedTablesWithoutTouchingPaAbXstreem() {
        val dbFile = File(context.cacheDir, "test_migration_35_36.db").apply { delete() }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(35) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `phase40_ott_movies` (`movieId` TEXT NOT NULL, PRIMARY KEY(`movieId`))")
                        db.execSQL("INSERT INTO `phase40_ott_movies` (`movieId`) VALUES ('paab_existing_01')")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_35_36.migrate(writable)

        val expectedTables = listOf(
            "missutoox_division_control",
            "missutoox_content_library",
            "missutoox_compliance_records",
            "missutoox_user_subscriptions",
            "missutoox_release_schedule",
            "missutoox_analytics_revenue",
            "missutoox_department_audit"
        )
        expectedTables.forEach { tbl ->
            writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'").use { c ->
                assertTrue("Expected table $tbl after MIGRATION_35_36", c.moveToFirst())
            }
        }
        // Verify PaAbXstreem table data remained completely untouched
        writable.query("SELECT movieId FROM phase40_ott_movies WHERE movieId='paab_existing_01'").use { c ->
            assertTrue(c.moveToFirst())
        }
        helper.close()
        dbFile.delete()
    }

    @Test
    fun test02_securityBoundaryIsolation_blocksCrossDivisionAccessAndSeparatesPaAbXstreem() = runBlocking {
        engine.ensureInitialized()
        paAbXstreemEngine.ensureInitialized()

        // Cross-division boundary probe from PaAbXstreem MUST fail with SecurityException & log SECURITY_DENIED
        val denied = engine.assertDivisionBoundary(
            requestedDivisionBoundaryId = MissUTooXSecurityBoundary.PAABXSTREEM_BOUNDARY_ID,
            requesterActor = "PAABXSTREEM_CROSS_PROBE"
        )
        assertTrue(denied.isFailure)
        assertTrue(denied.exceptionOrNull() is SecurityException)

        val allowed = engine.assertDivisionBoundary(
            requestedDivisionBoundaryId = MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID,
            requesterActor = "MISS_U_TOO_X_AI_CEO"
        )
        assertTrue(allowed.isSuccess)

        val audits = database.missUTooXDao().getRecentAuditLogs()
        assertTrue(audits.any { it.actionType == "SECURITY_BOUNDARY_DENIED" && it.severity == "SECURITY_DENIED" })

        // Register a verified 18+ subscriber in MISS U TOO X and confirm PaAbXstreem subscription table stays isolated
        val paAbCountBefore = database.phase40OttSubscriptionDao().getAll().size
        val sub = engine.registerVerifiedAdultSubscriber("Kabir Rao", 27, "FREE_MATURE_PREVIEW", "IN").getOrThrow()
        assertEquals(MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID, sub.divisionBoundaryId)
        assertEquals(1, database.missUTooXDao().getAllSubscribers().size)
        val paAbAfter = database.phase40OttSubscriptionDao().getAll()
        assertEquals(paAbCountBefore, paAbAfter.size)
        assertTrue(paAbAfter.none { it.toString().contains(sub.accountId) })
    }

    @Test
    fun test03_complianceGuards_rejectUnderageExplicitConsentCopyrightAndPaidSpend() = runBlocking {
        engine.ensureInitialized()

        // 1) Underage performer (< 18) MUST be rejected
        val underage = engine.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Noir Edge",
                storyConcept = "Dramatic thriller",
                performerName = "Minor Test",
                performerAgeYears = 17,
                idVerificationRef = "ID-17",
                informedConsentSigned = true,
                copyrightClearanceRef = "CR-1",
                copyrightVerified = true
            )
        )
        assertTrue(underage.isFailure)
        assertTrue(underage.exceptionOrNull()?.message.orEmpty().contains("AGE_VERIFICATION_FAILED"))

        // 2) Sexually explicit content MUST be rejected by Google Play-compliant moderation
        val explicit = engine.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Hardcore Pornography Title",
                storyConcept = "Explicit sex scene",
                performerName = "Adult Actor",
                performerAgeYears = 25,
                idVerificationRef = "ID-25",
                informedConsentSigned = true,
                copyrightClearanceRef = "CR-2",
                copyrightVerified = true
            )
        )
        assertTrue(explicit.isFailure)
        assertTrue(explicit.exceptionOrNull()?.message.orEmpty().contains("EXPLICIT_OR_POLICY_VIOLATION"))

        // 3) Paid spend without Owner financial approval MUST be blocked
        val paidBlocked = engine.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Valid Mature Thriller",
                storyConcept = "Coastal noir drama",
                performerName = "Adult Actor",
                performerAgeYears = 26,
                idVerificationRef = "ID-26",
                informedConsentSigned = true,
                copyrightClearanceRef = "CR-3",
                copyrightVerified = true,
                estimatedCostInr = 250.0,
                ownerApprovedFinance = false
            )
        )
        assertTrue(paidBlocked.isFailure)
        assertTrue(paidBlocked.exceptionOrNull()?.message.orEmpty().contains("OWNER_FINANCE_APPROVAL_REQUIRED"))

        // 4) Underage subscriber (< 18) MUST be blocked
        val youngSub = engine.registerVerifiedAdultSubscriber("Teen User", 16)
        assertTrue(youngSub.isFailure)
        assertTrue(youngSub.exceptionOrNull()?.message.orEmpty().contains("AGE_GATE_18PLUS_REQUIRED"))
    }

    @Test
    fun test04_studioToMissUTooXTransfer_reusesProductionEngine_enforcesOwnerGate_andUnlocksWithVerifiedMp4() = runBlocking {
        // Headless transfer (no hardware MP4) -> creates content, compliance, multilingual metadata & schedule,
        // but Owner Approval MUST refuse premiere unlock until verified MP4 exists!
        val headlessItem = engine.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Shadows of Konark (18+ Noir)",
                storyConcept = "Mature psychological drama revolving around a heritage heist.",
                performerName = "Meera Das",
                performerAgeYears = 28,
                idVerificationRef = "KYC-MEERA-28",
                informedConsentSigned = true,
                copyrightClearanceRef = "BIKASH-CR-2026-09",
                copyrightVerified = true
            )
        ).getOrThrow()

        assertEquals(MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID, headlessItem.divisionBoundaryId)
        assertTrue(headlessItem.ageVerificationPassed && headlessItem.informedConsentPassed && headlessItem.copyrightVerified && headlessItem.moderationPassed)
        assertTrue(headlessItem.subtitleLanguagesCsv.contains("es"))
        assertTrue(headlessItem.authorizedDubbingLanguagesCsv.contains("en"))
        assertEquals("TRANSFERRED_PENDING_MP4_AND_OWNER", headlessItem.releaseStatus)

        val ownerBlocked = engine.resolveOwnerPublishApproval(headlessItem.contentId, approvedByOwner = true).getOrThrow()
        assertEquals("OWNER_APPROVED_BLOCKED_MISSING_MP4", ownerBlocked.releaseStatus)

        // Now test with verified MP4 render harness -> Owner Approval unlocks SCHEDULED_FOR_AUTOMATED_PREMIERE!
        val validMp4 = ByteArray(1024).apply {
            this[4] = 'f'.code.toByte(); this[5] = 't'.code.toByte(); this[6] = 'y'.code.toByte(); this[7] = 'p'.code.toByte()
            this[8] = 'i'.code.toByte(); this[9] = 's'.code.toByte(); this[10] = 'o'.code.toByte(); this[11] = 'm'.code.toByte()
        }
        val mp4Orchestrator = Tier32OneClickMovieOrchestrator(
            database = database,
            companyBrain = companyBrain,
            ottEngine = paAbXstreemEngine,
            context = context,
            compositionExecutor = object : MovieCompositionExecutor {
                override suspend fun executeExport(
                    request: SupremeExportRequest,
                    outputDirectory: File,
                    onProgress: (CompositionProgressUpdate) -> Unit
                ): CompositionExecutionResult {
                    val out = File(outputDirectory, request.outputFileName)
                    out.writeBytes(validMp4)
                    return CompositionExecutionResult.Success(out, out.length(), 18_000L, "Media3-Harness")
                }
            },
            mp4Inspector = Tier32Mp4Inspector { file, _ ->
                Mp4MediaVerificationReport(
                    containerValid = true,
                    fileSizeBytes = file.length(),
                    hasH264VideoTrack = true,
                    hasAacAudioTrack = true,
                    videoWidth = 1280,
                    videoHeight = 720,
                    durationMs = 18_000L,
                    avSyncDriftMs = 4L,
                    avSyncVerified = true,
                    inspectionDetail = "H.264/AAC OK"
                )
            },
            exoPlayerVerifier = object : QaExoPlayerPlaybackVerifier {
                override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double) =
                    QaExoPlayerVerificationResult(Phase57HonestStatus.LIVE_VERIFIED, true, true, true, true, 18.0, null, "OK")
            },
            galleryExporter = object : GalleryExporter {
                override fun checkStoragePermissionStatus() = StoragePermissionStatus(34, true, false, true, "OK", "OK")
                override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                    GallerySaveResult.Saved("content://media/external/video/media/99", displayName, "Movies/BikashAIStudio")
            }
        )
        val mp4Engine = MissUTooXOttEngine(database, companyBrain, mp4Orchestrator, context)
        val readyItem = mp4Engine.produceAndTransferFromStudio(
            MissUTooXTransferRequest(
                title = "Velvet Verdict (18+ Prestige)",
                storyConcept = "An intense courtroom neo-noir thriller.",
                format = OttContentFormat.FEATURE_FILM,
                performerName = "Vikram Roy",
                performerAgeYears = 31,
                idVerificationRef = "KYC-VIKRAM-31",
                informedConsentSigned = true,
                copyrightClearanceRef = "BIKASH-CR-2026-10",
                copyrightVerified = true
            )
        ).getOrThrow()

        assertEquals("READY_FOR_OWNER_PUBLISH_APPROVAL", readyItem.releaseStatus)
        assertNotNull(readyItem.verifiedMp4Path)
        val scheduled = mp4Engine.resolveOwnerPublishApproval(readyItem.contentId, approvedByOwner = true).getOrThrow()
        assertEquals("SCHEDULED_FOR_AUTOMATED_PREMIERE", scheduled.releaseStatus)

        // Confirm Supreme AI CEO exposes missUTooXEngine cleanly & 13 departments execute cycle at ₹0.00
        val empire = Phase41EmpireOsEngine(database = database, ceoEngine = ceoEngine, ottEngine = paAbXstreemEngine, context = context)
        val supremeCeo = Phase42SupremeAiCeoEngine(database = database, ceoEngine = ceoEngine, ottEngine = paAbXstreemEngine, empireEngine = empire, context = context)
        val cycleSnap = supremeCeo.missUTooXEngine.runMissUTooXAiCeoCycle()
        assertEquals(13, cycleSnap.departments.size)
        assertEquals(1, cycleSnap.control.totalCyclesRun)
        assertEquals(0.0, cycleSnap.control.verifiedActualExpensesInr, 0.0001)
        assertTrue(cycleSnap.readiness.completed.isNotEmpty())
        assertTrue(cycleSnap.readiness.unconfigured.isNotEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test05_missUTooXOttScreen_phoneLayout_runsCycle_transfersFromStudio_andNavigatesAllFiveTabs() {
        val store = ViewModelStore().also { viewModelStore = it }
        val vm = ViewModelProvider(store, MissUTooXOttViewModel.Factory(injectedEngine = engine))[MissUTooXOttViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                MissUTooXOttScreen(
                    onBack = {},
                    onOpenStudioRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.snapshot != null
        }

        // Tab 0: Run 13-Dept AI CEO Cycle
        composeRule.onNodeWithTag("mutx_run_ceo_cycle_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            (vm.uiState.value.snapshot?.control?.totalCyclesRun ?: 0) >= 1
        }
        composeRule.onNodeWithTag("mutx_status_banner").assertIsDisplayed()

        // Tab 1: Studio Transfer -> Library
        composeRule.onNodeWithTag("mutx_tab_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mutx_transfer_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && (vm.uiState.value.snapshot?.contentLibrary?.isNotEmpty() == true)
        }
        assertEquals(1, vm.uiState.value.snapshot?.contentLibrary?.size)

        // Tab 2, 3, 4: Compliance, Scheduler, Subscribers & Revenue
        composeRule.onNodeWithTag("mutx_tab_compliance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mutx_compliance_list").assertIsDisplayed()

        composeRule.onNodeWithTag("mutx_tab_scheduler").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mutx_scheduler_list").assertIsDisplayed()

        composeRule.onNodeWithTag("mutx_tab_revenue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mutx_register_sub_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && (vm.uiState.value.snapshot?.subscribers?.size == 1)
        }
        assertEquals(1, vm.uiState.value.snapshot?.subscribers?.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1000dp-h700dp-land")
    fun test06_missUTooXOttScreen_tabletLandscape_rendersNavigationRail() {
        val store = ViewModelStore().also { viewModelStore = it }
        val vm = ViewModelProvider(store, MissUTooXOttViewModel.Factory(injectedEngine = engine))[MissUTooXOttViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                MissUTooXOttScreen(
                    onBack = {},
                    onOpenStudioRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.snapshot != null
        }
        composeRule.onNodeWithTag("mutx_nav_rail").assertIsDisplayed()
    }
}
