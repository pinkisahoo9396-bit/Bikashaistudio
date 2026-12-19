package com.example.supremeceo42

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Mission69AndGlobalGrowthTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var ctx: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ottEngine: PaAbXstreemOttEngine
    private lateinit var empireEngine: Phase41EmpireOsEngine
    private lateinit var supremeCeoEngine: Phase42SupremeAiCeoEngine
    private var activeViewModel: Phase42SupremeAiCeoViewModel? = null
    private var fakeNowMs: Long = 1_750_000_000_000L

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = db)
        ottEngine = PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = ctx)
        empireEngine = Phase41EmpireOsEngine(database = db, ceoEngine = ceoEngine, ottEngine = ottEngine, context = ctx)
        supremeCeoEngine = Phase42SupremeAiCeoEngine(
            database = db,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = ctx,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        activeViewModel?.let { vm ->
            runBlocking {
                vm.viewModelScope.coroutineContext[Job]?.children?.toList()?.forEach { it.cancelAndJoin() }
            }
        }
        activeViewModel = null
        db.close()
    }

    @Test
    fun mission69SnapshotReportsAll8PhasesAndNeverFakesLiveGpuOrDeviceAcceptance() = runBlocking {
        val snap = supremeCeoEngine.inspectMission69Snapshot()
        assertEquals(8, snap.phases.size)
        assertEquals(0.0, snap.actualCostInr, 0.001)
        assertEquals("ZERO_COST_CAP", snap.budgetCapMode)
        assertFalse(snap.genuineAiFilmAccepted)
        assertFalse(snap.physicalDevicePlaybackVerified)

        val phase3 = snap.phases.first { it.phaseId == "PHASE_3_AI_MEDIA_INFERENCE" }
        assertEquals(Mission69CanonicalStatus.OWNER_SETUP_REQUIRED, phase3.status)

        val phase6 = snap.phases.first { it.phaseId == "PHASE_6_ANDROID_PHYSICAL_DEVICE" }
        assertEquals(Mission69CanonicalStatus.BLOCKED, phase6.status)
    }

    @Test
    fun mission69AcceptanceCheckKeepsZeroSpendAndHonestVerdict() = runBlocking {
        val res = supremeCeoEngine.runMission69Acceptance()
        assertTrue("Mission 69 failed: ${res.messageEnglish}", res.success)
        val snap = requireNotNull(res.data)
        assertEquals(8, snap.phases.size)
        assertEquals(0.0, snap.actualCostInr, 0.001)
        assertFalse(snap.genuineAiFilmAccepted)
        assertTrue(snap.honestSummaryEnglish.contains("FALSE") || snap.honestSummaryEnglish.contains("OWNER_SETUP_REQUIRED"))
    }

    @Test
    fun globalGrowthProfileAggregatesCompanyProfileTerritoriesAndTreasuryHonesty() = runBlocking {
        val initial = supremeCeoEngine.inspectGlobalGrowthProfileSnapshot()
        assertEquals("BIKASH AI STUDIO", initial.companyName)
        assertEquals("Bikash Kumar Naik", initial.ownerName)
        assertEquals("PaAbXstreem", initial.primaryOttPlatform)
        assertEquals("partnership.bikashaistudio@gmail.com", initial.partnershipEmail)
        assertEquals(10, initial.totalTerritories)
        assertEquals(10, initial.totalMarketingChannels)
        assertEquals(6, initial.totalPartnerTracks)
        assertEquals(8, initial.subCeosCount)
        assertEquals(12, initial.intelligencePillarsCount)
        assertEquals(7, initial.infraPillarsCount)
        assertEquals(0.0, initial.treasuryVerifiedRevenueInr, 0.001)
        assertEquals(0.0, initial.verifiedActualPremiereRevenueInr, 0.001)

        val cycleRes = supremeCeoEngine.runGlobalMarketGrowthCycle()
        assertTrue(cycleRes.success)
        val refreshed = requireNotNull(cycleRes.data)
        assertEquals(10, refreshed.totalTerritories)
        assertEquals(10, refreshed.expansionProposalsTotal)
        assertEquals(1, refreshed.totalOneClickPremiereRuns)
        assertEquals(0.0, refreshed.treasuryVerifiedRevenueInr, 0.001)
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun ceo42Mission69AndGlobalGrowthTabRendersTriggersCyclesAndRoutes() {
        val vm = Phase42SupremeAiCeoViewModel(supremeCeoEngine)
        activeViewModel = vm
        val openedRoutes = mutableListOf<String>()

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = { openedRoutes.add(it) },
                    injectedViewModel = vm
                )
            }
        }

        // Wait for initial snapshot hydration
        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
            vm.uiState.value.globalGrowthProfile != null && vm.uiState.value.mission69Snapshot != null
        }

        // Open Tab 11: Mission 69 & Global Growth Profile
        composeRule.onNodeWithTag("ceo42_tab_mission69_global")
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("m69_company_profile_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("m69_company_profile_card").assertIsDisplayed()

        // Trigger International Market Growth Cycle
        composeRule.onNodeWithTag("m69_global_growth_list")
            .performScrollToNode(hasTestTag("m69_run_global_growth_btn"))
        composeRule.onNodeWithTag("m69_run_global_growth_btn").performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25)
                !vm.uiState.value.isBusy && (vm.uiState.value.globalGrowthProfile?.totalOneClickPremiereRuns ?: 0) >= 1
            }
        } catch (e: AssertionError) {
            val s = vm.uiState.value
            throw AssertionError(
                "Timed out waiting for global growth cycle: isBusy=${s.isBusy}, runs=${s.globalGrowthProfile?.totalOneClickPremiereRuns}, banner=${s.bannerMessageEnglish}",
                e
            )
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Verify quick routes resolve properly
        composeRule.onNodeWithTag("m69_global_growth_list")
            .performScrollToNode(hasTestTag("m69_route_global_premiere"))
        composeRule.onNodeWithTag("m69_route_global_premiere").performClick()
        composeRule.onNodeWithTag("m69_global_growth_list")
            .performScrollToNode(hasTestTag("m69_route_treasury"))
        composeRule.onNodeWithTag("m69_route_treasury").performClick()
        assertEquals(listOf("GLOBAL_PREMIERE", "TREASURY_M68"), openedRoutes)

        // Scroll to Mission 69 card & trigger acceptance check
        composeRule.onNodeWithTag("m69_global_growth_list")
            .performScrollToNode(hasTestTag("m69_run_acceptance_btn"))
        composeRule.onNodeWithTag("m69_run_acceptance_btn").performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25)
                !vm.uiState.value.isBusy && vm.uiState.value.mission69Snapshot?.lastTier321Report != null
            }
        } catch (e: AssertionError) {
            val s = vm.uiState.value
            throw AssertionError(
                "Timed out waiting for Mission 69 acceptance: isBusy=${s.isBusy}, hasReport=${s.mission69Snapshot?.lastTier321Report != null}, banner=${s.bannerMessageEnglish}",
                e
            )
        }

        val finalSnap = requireNotNull(vm.uiState.value.mission69Snapshot)
        assertFalse(finalSnap.genuineAiFilmAccepted)
        assertEquals(0.0, finalSnap.actualCostInr, 0.001)
    }
}
