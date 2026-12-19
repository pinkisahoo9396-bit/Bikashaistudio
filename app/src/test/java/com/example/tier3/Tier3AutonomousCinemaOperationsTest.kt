package com.example.tier3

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
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

/**
 * TIER 3 — SUPREME AUTONOMOUS CINEMA OPERATIONS & GLOBAL ENTERTAINMENT INTELLIGENCE TEST SUITE.
 *
 * Verifies:
 * 1. Mandatory 7-check Tier 2 Dependency Gate (never declares Tier 3 LIVE_OPERATIONAL prematurely)
 * 2. All 12 Tier 3 Major Systems, 18 Specialist Crew Departments, and 16 Control Center Sections
 * 3. Real One-Click Movie Factory (Room Story/Screenplay/CharacterDNA/Storyboard persistence,
 *    10-Dimension QC with automatic department rework routing, owner-locked PaAbXstreem OTT draft)
 * 4. Strict ₹0.00 financial cap, Owner Emergency Stop, and safe self-improvement gate
 * 5. Integrated Tier 3 Control Center UI inside existing Supreme AI CEO on Phone & Tablet Landscape
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier3AutonomousCinemaOperationsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
    private lateinit var orchestrator: Tier3SupremeOperationsOrchestrator
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "movie_house_23_projects").deleteRecursively()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        val tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)

        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, context = context)
        empireEngine = Phase41EmpireOsEngine(database = database, ceoEngine = ceoEngine, ottEngine = ottEngine, context = context)
        orchestrator = Tier3SupremeOperationsOrchestrator(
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
    fun tier2DependencyGate_evaluatesAll7DependenciesHonestly_andBlocksLiveOperationalClaimOnJvm() {
        val gate = orchestrator.evaluateTier2DependencyGate()

        assertEquals(7, gate.checks.size)
        assertEquals((1..7).toList(), gate.checks.map { it.checkNumber })
        assertFalse(gate.allDependenciesLive)
        assertEquals(Tier3OperationalReadiness.BLOCKED_BY_TIER2_DEPENDENCY_GATE, gate.overallReadiness)
        assertEquals(1, gate.livePassedCount)
        assertEquals(6, gate.unresolvedCount)
        assertTrue(gate.runtimeEnvironment.contains("HEADLESS_JVM_ROBOLECTRIC"))
        assertTrue(gate.evaluatedAtIso.endsWith("Z"))

        // Check 2 (GitHub Lab), 3 (Firebase Test Lab), 4 (GPU Worker), 5 (Providers) -> OWNER_SETUP_REQUIRED
        assertEquals(Tier3TruthStatus.OWNER_SETUP_REQUIRED, gate.checks[1].status)
        assertEquals(Tier3TruthStatus.OWNER_SETUP_REQUIRED, gate.checks[2].status)
        assertEquals(Tier3TruthStatus.OWNER_SETUP_REQUIRED, gate.checks[3].status)
        assertEquals(Tier3TruthStatus.OWNER_SETUP_REQUIRED, gate.checks[4].status)
        // Check 6 (MediaCodec Rendering) & 7 (MP4 Playback & Export) -> BLOCKED on headless JVM
        assertEquals(Tier3TruthStatus.BLOCKED, gate.checks[5].status)
        assertEquals(Tier3TruthStatus.BLOCKED, gate.checks[6].status)
    }

    @Test
    fun unifiedOperationsSnapshot_integratesAll12Systems18Crew16Sections_andCalculatesTransparentTier3Completion() = runBlocking {
        val snap = orchestrator.buildUnifiedOperationsSnapshot()

        // Strictly honest operational readiness
        assertEquals(Tier3OperationalReadiness.BLOCKED_BY_TIER2_DEPENDENCY_GATE, snap.operationalReadiness)

        // All 12 Tier 3 Major Systems, 18 Specialist Crew Departments, 10 QC Dimensions, 16 Control Center Sections
        assertEquals(12, snap.twelveSystems.size)
        assertEquals((1..12).toList(), snap.twelveSystems.map { it.systemNumber })
        assertTrue(snap.twelveSystems.all { it.reusedExistingModules.isNotBlank() })
        assertTrue(snap.twelveSystems.none { it.truthStatus == Tier3TruthStatus.LIVE_VERIFIED })

        assertEquals(18, snap.eighteenCrewDepartments.size)
        assertEquals((1..18).toList(), snap.eighteenCrewDepartments.map { it.department.number })
        assertEquals(10, snap.qualityEvaluations.size)
        assertEquals(16, Tier3ControlCenterSection.entries.size)

        // Real reused Room-backed engine data (OTT, Global Distribution, Research, Finance, Self-Improvement)
        assertTrue(snap.ottSummary.catalogMoviesCount >= 1)
        assertTrue(snap.ottSummary.catalogSeriesCount >= 1)
        assertTrue(snap.ottSummary.supportedFormats.containsAll(listOf("Movies", "Web Series", "TV Serials", "Micro Dramas", "Trailers", "Teasers")))
        assertTrue(snap.globalDistribution.territoriesConfiguredCount >= 10)
        assertEquals(0, snap.globalDistribution.liveTerritoriesCount)
        assertEquals(5, snap.techResearch.openSourceModelsTracked.size)
        assertTrue(snap.techResearch.freeTechResourcesInDb >= 1)
        assertEquals(0.0, snap.financeResource.budgetLimitInr, 0.001)
        assertEquals(0.0, snap.financeResource.actualSpendInr, 0.001)
        assertTrue(snap.financeResource.paidServicesBlockedWithoutOwner)
        assertTrue(snap.selfImprovement.testWeakeningBlocked)

        // Transparent verified Tier 3 completion percentage formula
        val expectedPct = (snap.twelveSystems.sumOf { it.truthStatus.weight } / 12.0) * 100.0
        assertEquals(expectedPct, snap.verifiedCompletionPercent, 0.001)
        assertTrue(snap.completionFormulaExplanation.contains("Tier 3 Formula:"))
    }

    @Test
    fun oneClickMovieFactory_persistsRoomEntities_routesFailedQcToDepartments_andRegistersOwnerLockedPaAbXstreemDraft() = runBlocking {
        val result = orchestrator.executeOneClickMovieFactory(
            conceptPrompt = "Adya: Surya Horizon",
            format = OttContentFormat.WEB_SERIES,
            languageCode = "hi",
            genre = "Sci-Fi Drama"
        )
        assertTrue(result.isSuccess)
        val run = result.getOrThrow()

        // 1. Real Room SQLite persistence across Story, Screenplay, Character DNA & Storyboard
        assertTrue(run.roomStoryPersisted)
        assertEquals(2, run.roomCharacterDnaCount)
        assertEquals(2, run.roomStoryboardShotsCount)
        assertNotNull(database.movieProjectDao().getProjectById(run.projectId))
        assertEquals("Adya: Surya Horizon", database.storyIntelligenceDao().getStory(run.projectId)?.movieTitle)
        assertEquals(2, database.screenplayDao().getScenesDirect(run.projectId).size)
        assertEquals(2, database.characterDnaDao().getCharactersDirect(run.projectId).size)
        assertEquals(2, database.storyboardDao().getShotsDirect(run.projectId).size)

        // 2. Zero fake MP4s on headless JVM & ₹0.00 actual cost
        assertEquals(0.0, run.actualCostInr, 0.001)
        assertNull(run.movieMemory.qualityReport.actualMp4FileLocation)
        assertTrue(run.movieMemory.verifiedLocalArtifacts.isNotEmpty())

        // 3. 10-Dimension QC ran & automatically routed failed/blocked checks back to responsible departments
        assertEquals(10, run.qualityEvaluations.size)
        assertEquals(4, run.reworkTickets.size)
        val routedDepts = run.reworkTickets.map { it.assignedDepartment }.toSet()
        assertTrue(routedDepts.contains(Tier3SpecialistDepartmentId.DIRECTOR_OF_PHOTOGRAPHY))
        assertTrue(routedDepts.contains(Tier3SpecialistDepartmentId.ACTORS_AND_ACTING))
        assertTrue(routedDepts.contains(Tier3SpecialistDepartmentId.FILM_EDITOR))
        assertTrue(routedDepts.contains(Tier3SpecialistDepartmentId.QUALITY_ASSURANCE))

        // Verify rework tickets were persisted as real autonomous work items in Room
        val persistedWorkItems = database.phase42AutonomousWorkItemDao().getAll()
        assertTrue(persistedWorkItems.count { it.workId.startsWith("qc_rw_${run.projectId}_") } == 4)

        // 4. Connected directly to PaAbXstreem OTT with mandatory Owner Release Lock
        assertNotNull(run.ottCatalogMovieId)
        assertTrue(run.ottPublicReleaseBlockedPendingOwner)
        val ottMovie = ottEngine.fetchCatalogMovies().firstOrNull { it.movieId == run.ottCatalogMovieId }
        assertNotNull(ottMovie)
        assertEquals(OttContentFormat.WEB_SERIES.code, ottMovie!!.formatType)
        assertFalse(ottMovie.rightsVerified)
        assertFalse(ottMovie.liveStreamAvailable)
    }

    @Test
    fun financialGuardAndSelfImprovementGate_blocksPaidSpendAndTestWeakening_andHonorsEmergencyStop() = runBlocking {
        // 1. ₹0.00 spend allowed; paid spend (> ₹0.00) strictly blocked & escalated to Level-3 Owner Approval
        val (freeOk, _) = orchestrator.evaluateZeroCostFinancialGuard(0.0, "Local Room & WAV Pipeline")
        assertTrue(freeOk)

        val (paidOk, paidMsg) = orchestrator.evaluateZeroCostFinancialGuard(250.0, "Paid Cloud GPU Pod")
        assertFalse(paidOk)
        assertTrue(paidMsg.contains("OWNER_APPROVAL_REQUIRED"))
        assertTrue(database.phase42Level3ApprovalDao().getAll().any {
            it.estimatedCostInr == 250.0 && it.status == "PENDING_OWNER_APPROVAL"
        })

        // 2. Self-Improvement safety gate rejects test weakening and locks paid/security changes
        val weakenEval = orchestrator.evaluateSelfImprovementProposal("Skip failing test", weakensOrDeletesTests = true)
        assertFalse(weakenEval.allowed)
        val paidEval = orchestrator.evaluateSelfImprovementProposal("Enable paid API", activatesPaidService = true)
        assertFalse(paidEval.allowed)
        assertTrue(paidEval.requiresOwnerApproval)
        val safeEval = orchestrator.evaluateSelfImprovementProposal("Optimize Room query projection")
        assertTrue(safeEval.allowed)

        // 3. Owner Emergency Stop strictly blocks One-Click Movie Factory
        val supremeEngine = Phase42SupremeAiCeoEngine(database, ceoEngine, ottEngine, empireEngine, context = context)
        supremeEngine.ensureInitialized()
        supremeEngine.updateOwnerProtectionControls(emergencyStopAll = true)
        val blockedRun = orchestrator.executeOneClickMovieFactory("Blocked Under Emergency Stop")
        assertTrue(blockedRun.isFailure)
        assertTrue(blockedRun.exceptionOrNull()!!.message!!.contains("Emergency Stop"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun supremeAiCeoScreen_tier3ControlCenterTab_launchesMovieFactoryAndDisplays16DomainStripOnPhone() {
        val vm = buildViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.tier3Operations != null
        }

        composeRule.onNodeWithTag("ceo42_tab_tier3").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tier3_control_center").assertIsDisplayed()
        composeRule.onNodeWithTag("tier3_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tier3_16_sections_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("tier3_movie_factory_card").assertIsDisplayed()

        composeRule.onNodeWithTag("tier3_format_WEB_SERIES").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier3_launch_movie_factory_button").performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && vm.uiState.value.tier3LastFactoryRun != null
        }

        composeRule.onNodeWithTag("tier3_factory_last_result").performScrollTo().assertIsDisplayed()
        val lastRun = vm.uiState.value.tier3LastFactoryRun!!
        assertEquals(OttContentFormat.WEB_SERIES, lastRun.format)
        assertEquals(0.0, lastRun.actualCostInr, 0.001)
        assertEquals(4, lastRun.reworkTickets.size)
        assertTrue(lastRun.ottPublicReleaseBlockedPendingOwner)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun supremeAiCeoScreen_tier3ControlCenterTab_rendersWithNavRailOnTabletLandscape() {
        val vm = buildViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.tier3Operations != null
        }

        composeRule.onNodeWithTag("ceo42_tablet_nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_tab_tier3").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tier3_control_center").assertIsDisplayed()
        composeRule.onNodeWithTag("tier3_hero_card").assertIsDisplayed()
    }

    private fun buildViewModel(): Phase42SupremeAiCeoViewModel {
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        runBlocking { supremeEngine.ensureInitialized() }
        val store = ViewModelStore()
        viewModelStore = store
        return ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = supremeEngine)
        )[Phase42SupremeAiCeoViewModel::class.java]
    }
}
