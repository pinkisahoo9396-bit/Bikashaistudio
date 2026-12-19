package com.example.mayavisupreme

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.brain48.Phase48CompanyBrainViewModel
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase48CompanyBrainScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaviSupremeIntelligenceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var brainEngine: Phase48CompanyBrainEngine
    private lateinit var mayavi: MayaviSupremeIntelligenceEngine

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        brainEngine = Phase48CompanyBrainEngine(db, app)
        mayavi = brainEngine.mayaviSupremeEngine
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `Room MIGRATION_33_34 creates all 7 MAYAVI Supreme tables cleanly`() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(app)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(33) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val sqliteDb = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
        CinemaAppDatabase.MIGRATION_33_34.migrate(sqliteDb)

        val expectedTables = listOf(
            "mayavi_supercrew_departments",
            "mayavi_supercrew_tasks",
            "mayavi_shared_memory",
            "mayavi_legacy_cinema_projects",
            "mayavi_gpu_orchestration_jobs",
            "mayavi_digital_agreements",
            "mayavi_supreme_control"
        )
        for (table in expectedTables) {
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing migrated table $table", cursor.moveToFirst())
            cursor.close()
        }
        sqliteDb.close()
    }

    @Test
    fun `initializes 20 Super Crew Departments mapped to existing engines with zero budget cap`() = runTest {
        val ctrl = mayavi.ensureInitialized()
        assertEquals("Bikash Kumar Naik", ctrl.ownerName)
        assertEquals("partnership.bikashaistudio@gmail.com", ctrl.officialPartnershipEmail)
        assertEquals(0.0, ctrl.defaultMonthlyBudgetCapInr, 0.001)
        assertTrue(ctrl.paidGpuHardLocked)
        assertTrue(ctrl.autoEquityTransferBlocked)

        val depts = mayavi.observeSuperCrewDepartments().first()
        assertEquals(20, depts.size)
        assertTrue(depts.all { it.mappedExistingRoute.isNotBlank() && it.mappedExistingEngine.isNotBlank() })
    }

    @Test
    fun `supports all 3 Autonomy Modes and all 13 Unified Commands with cross-department revision loop`() = runTest {
        mayavi.ensureInitialized()

        // Manual mode queues tasks as AWAITING_OWNER_APPROVAL
        mayavi.setAutonomyMode(MayaviAutonomyMode.MANUAL)
        val manualRes = mayavi.executeUnifiedCommand(MayaviUnifiedCommand.RUN_MY_COMPANY)
        assertTrue(manualRes.isSuccess)
        assertEquals("AWAITING_OWNER_APPROVAL", manualRes.getOrThrow().status)

        // Supervised mode executes full movie task graph & zero-cost GPU job
        mayavi.setAutonomyMode(MayaviAutonomyMode.SUPERVISED_AI)
        val movieRes = mayavi.executeUnifiedCommand(MayaviUnifiedCommand.CREATE_COMPLETE_MOVIE)
        assertTrue(movieRes.isSuccess)
        assertTrue(movieRes.getOrThrow().createdTasksCount >= 6)

        // Cross-department QC revision request loop
        val firstTask = mayavi.observeSuperCrewTasks().first().first()
        val revRes = mayavi.requestDepartmentRevision(
            taskId = firstTask.taskId,
            requestingDeptCode = "DEPT_SC_17_QC_CONTINUITY",
            revisionNote = "Lighting match requires warm key adjustment"
        )
        assertTrue(revRes.isSuccess)
        assertEquals("REVISION_REQUESTED", revRes.getOrThrow().status)
        assertEquals(1, revRes.getOrThrow().revisionCount)

        // Owner-Approved Autonomous runs all remaining unified commands cleanly
        mayavi.setAutonomyMode(MayaviAutonomyMode.OWNER_APPROVED_AUTONOMOUS)
        for (cmd in MayaviUnifiedCommand.entries) {
            val outcome = mayavi.executeUnifiedCommand(cmd)
            assertTrue("Command ${cmd.name} failed: ${outcome.exceptionOrNull()?.message}", outcome.isSuccess)
        }
        assertTrue(mayavi.observeSharedMemory().first().isNotEmpty())
    }

    @Test
    fun `Legacy Cinema enforces participant consent, copyright rights, mandatory credits, and honest render status`() = runTest {
        mayavi.ensureInitialized()

        // 1. Block unconsented participant
        val unconsented = mayavi.createLegacyCinemaProject(
            title = "Unauthorized Reel",
            cinemaMode = "FAMILY_CINEMA",
            captureSourceMode = "GALLERY_PHOTO_PICKER",
            participantsCsv = "Unconsented Person",
            allParticipantsConsented = false,
            copyrightRightsVerified = true,
            originalCreatorCredits = "Owner",
            originalActorCredits = "Owner",
            originalMusicCredits = "Original",
            creditsOnlyRightsDisclaimerAccepted = true
        )
        assertTrue(unconsented.isFailure)
        assertTrue(unconsented.exceptionOrNull()!!.message!!.contains("CONSENT_REQUIRED"))

        // 2. Block Licensed Movie Cover without copyright verification
        val unverifiedCover = mayavi.createLegacyCinemaProject(
            title = "Classic Cover Without License",
            cinemaMode = "LICENSED_MOVIE_COVER",
            captureSourceMode = "LIVE_CAMERA_FULL_BODY",
            participantsCsv = "Bikash Kumar Naik",
            allParticipantsConsented = true,
            copyrightRightsVerified = false,
            originalCreatorCredits = "Director",
            originalActorCredits = "Hero",
            originalMusicCredits = "Composer",
            creditsOnlyRightsDisclaimerAccepted = true
        )
        assertTrue(unverifiedCover.isFailure)
        assertTrue(unverifiedCover.exceptionOrNull()!!.message!!.contains("RIGHTS_REQUIRED"))

        // 3. Block Licensed Movie Cover with missing credits
        val missingCredits = mayavi.createLegacyCinemaProject(
            title = "Cover Missing Credits",
            cinemaMode = "LICENSED_MOVIE_COVER",
            captureSourceMode = "HYBRID",
            participantsCsv = "Bikash Kumar Naik",
            allParticipantsConsented = true,
            copyrightRightsVerified = true,
            originalCreatorCredits = "",
            originalActorCredits = "Actor",
            originalMusicCredits = "Composer",
            creditsOnlyRightsDisclaimerAccepted = true
        )
        assertTrue(missingCredits.isFailure)

        // 4. Allow properly verified Licensed Movie Cover with honest non-fake MP4 flag
        val validCover = mayavi.createLegacyCinemaProject(
            title = "Licensed Tribute Pilot",
            cinemaMode = "LICENSED_MOVIE_COVER",
            captureSourceMode = "HYBRID",
            participantsCsv = "Bikash Kumar Naik (Consented)",
            allParticipantsConsented = true,
            copyrightRightsVerified = true,
            originalCreatorCredits = "Licensed Producer",
            originalActorCredits = "Original Lead",
            originalMusicCredits = "Licensed Label",
            creditsOnlyRightsDisclaimerAccepted = true
        )
        assertTrue(validCover.isSuccess)
        assertFalse(validCover.getOrThrow().mediaArtifactVerified)
        assertEquals("BLUEPRINT_VERIFIED_PENDING_GPU_RENDER", validCover.getOrThrow().honestRenderStatus)
    }

    @Test
    fun `Firebase Zero-Cost GPU queue hard-blocks paid GPU and performs safe retry recovery`() = runTest {
        mayavi.ensureInitialized()

        // Hard-block paid GPU under ₹0 default cap
        val paidAttempt = mayavi.enqueueGpuJob(
            projectId = "proj_test",
            workloadType = "SCENE_VIDEO_GEN",
            providerAdapterCode = "PAID_GPU_LOCKED",
            isPaidProvider = true,
            estimatedCostInr = 2000.0,
            ownerPaidApprovalGranted = false
        )
        assertTrue(paidAttempt.isFailure)
        assertTrue(paidAttempt.exceptionOrNull()!!.message!!.contains("PAID_GPU_HARD_LOCKED"))

        // Queue valid free GPU job & test 3 retries -> FAILED
        val freeJob = mayavi.enqueueGpuJob(
            projectId = "proj_test",
            workloadType = "STORYBOARD_IMAGE",
            providerAdapterCode = "KAGGLE_FREE_GPU",
            isPaidProvider = false,
            estimatedCostInr = 0.0
        ).getOrThrow()

        val r1 = mayavi.recordGpuJobFailureAndRecover(freeJob.jobId, "Quota pause 1").getOrThrow()
        assertEquals("PENDING", r1.queueStatus)
        assertEquals(1, r1.retryCount)
        mayavi.recordGpuJobFailureAndRecover(freeJob.jobId, "Quota pause 2").getOrThrow()
        mayavi.recordGpuJobFailureAndRecover(freeJob.jobId, "Quota pause 3").getOrThrow()
        val r4 = mayavi.recordGpuJobFailureAndRecover(freeJob.jobId, "Quota exhausted").getOrThrow()
        assertEquals("FAILED", r4.queueStatus)
    }

    @Test
    fun `Digital Agreements generate real PDF draft, enforce max 5pct equity, and block fake Gmail send and e-Sign`() = runTest {
        mayavi.ensureInitialized()

        // Block > 5% equity proposal
        val overEquity = mayavi.prepareDigitalAgreementDraft(
            partnerName = "Over Equity Partner",
            partnerEmail = "partner@example.com",
            agreementType = MayaviDigitalAgreementType.STRATEGIC_BUSINESS,
            includesEquityProposal = true,
            proposedEquityPercent = 8.5
        )
        assertTrue(overEquity.isFailure)
        assertTrue(overEquity.exceptionOrNull()!!.message!!.contains("EQUITY_CAP_EXCEEDED"))

        // Create valid <= 5% equity draft + export real local PDF
        val validDraft = mayavi.prepareDigitalAgreementDraft(
            partnerName = "Cloud AI Partner",
            partnerEmail = "devrel@example.com",
            agreementType = MayaviDigitalAgreementType.STRATEGIC_BUSINESS,
            includesEquityProposal = true,
            proposedEquityPercent = 5.0
        ).getOrThrow()

        val withPdf = mayavi.generateAgreementPdfDraft(validDraft.agreementId).getOrThrow()
        assertNotNull(withPdf.pdfDraftPath)
        assertTrue("Expected real PDF file on disk", File(withPdf.pdfDraftPath!!).exists())

        // Gmail OAuth honest guard: never marks SENT without real OAuth
        val gmailRes = mayavi.attemptSendAgreementViaOfficialGmail(validDraft.agreementId)
        assertTrue(gmailRes.isFailure)
        assertTrue(gmailRes.exceptionOrNull()!!.message!!.contains("PENDING_OAUTH_CONNECTION"))

        // E-Signature + Equity guard: blocked without Owner written approval + Legal/CA review
        val signRes = mayavi.attemptFinalizeDigitalSignature(validDraft.agreementId)
        assertTrue(signRes.isFailure)
        assertTrue(signRes.exceptionOrNull()!!.message!!.contains("OWNER_AND_LEGAL_CA_APPROVAL_REQUIRED"))
    }

    @Test
    fun `Phase 48 cascading Emergency Stop halts MAYAVI Supreme Intelligence and pauses GPU jobs`() = runTest {
        brainEngine.ensureInitialized()
        val stopRes = brainEngine.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP)
        assertTrue(stopRes.isSuccess)
        assertTrue(mayavi.observeControl().first()!!.emergencyStopActive)
        assertTrue(mayavi.observeGpuOrchestrationJobs().first().all { it.queueStatus == "PAUSED" })

        val blockedCmd = mayavi.executeUnifiedCommand(MayaviUnifiedCommand.RUN_MY_COMPANY)
        assertTrue(blockedCmd.isFailure)

        brainEngine.clearEmergencyStop()
        assertFalse(mayavi.observeControl().first()!!.emergencyStopActive)
        assertTrue(mayavi.executeUnifiedCommand(MayaviUnifiedCommand.RUN_SECURITY_CHECK).isSuccess)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `Phone UI renders upgraded MAYAVI Crew, Legacy and GPU, and Agreements tabs cleanly`() {
        val vm = Phase48CompanyBrainViewModel(app, brainEngine)
        composeTestRule.setContent {
            Phase48CompanyBrainScreen(onBack = {}, onOpenRoute = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("phase48_tab_5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mayavi_autonomy_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("phase48_tab_6").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mayavi_legacy_header").assertIsDisplayed()

        composeTestRule.onNodeWithTag("phase48_tab_7").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mayavi_agreements_header").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp")
    fun `Tablet UI uses NavigationRail and displays MAYAVI Super Crew tab`() {
        val vm = Phase48CompanyBrainViewModel(app, brainEngine)
        composeTestRule.setContent {
            Phase48CompanyBrainScreen(onBack = {}, onOpenRoute = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("phase48_navigation_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("phase48_rail_tab_5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mayavi_autonomy_card").assertIsDisplayed()
    }
}
