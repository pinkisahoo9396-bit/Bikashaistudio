package com.example.ui.navigation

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
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.finance47.M68ProcurementCategory
import com.example.finance47.M68ReportPeriod
import com.example.finance47.M68RevenueChannel
import com.example.finance47.Phase47FinanceViewModel
import com.example.finance47.Phase47PaymentSecurityGuard
import com.example.finance47.VendorQuoteOption
import com.example.mayavisupreme.MayaviSupremeCatalogs
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier3.Tier3ControlCenterSection
import com.example.ui.AppScreen
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CinemaRouteMapperAndCeoTreasuryTest {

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
        ottEngine = PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = null)
        empireEngine = Phase41EmpireOsEngine(database = db, ceoEngine = ceoEngine, ottEngine = ottEngine, context = null)
        supremeCeoEngine = Phase42SupremeAiCeoEngine(
            database = db,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
        // Ensure clean tab handoff state before each test
        Phase47FinanceViewModel.consumeRequestedInitialTab(0)
    }

    @After
    fun tearDown() {
        activeViewModel?.let { vm ->
            runBlocking {
                vm.viewModelScope.coroutineContext[Job]?.children?.toList()?.forEach { it.cancelAndJoin() }
            }
        }
        activeViewModel = null
        Phase47FinanceViewModel.consumeRequestedInitialTab(0)
        db.close()
    }

    @Test
    fun tier3SectionsAndMayavi20SuperCrewRoutesResolveWithZeroDeadEnds() {
        val mappedSections = Tier3ControlCenterSection.entries.filter { it.mappedRoute != null }
        assertEquals(7, mappedSections.size)
        assertTrue(
            "Every Tier3ControlCenterSection must map to a CEO tab or route",
            Tier3ControlCenterSection.entries.all { it.mappedRoute != null || it.mappedCeoTabIndex != null }
        )

        for (section in mappedSections) {
            val routeKey = section.mappedRoute!!
            val resolved = CinemaRouteMapper.resolveSupremeAiCeoRoute(routeKey)
            if (section == Tier3ControlCenterSection.FINANCE_AND_RESOURCE) {
                assertEquals(AppScreen.FINANCE_CEO_CENTER, resolved)
                assertEquals(4, Phase47FinanceViewModel.consumeRequestedInitialTab(0))
            } else {
                assertTrue(
                    "Tier3 section ${section.id} ($routeKey) fell back unexpectedly to SUPREME_AI_CEO",
                    resolved != AppScreen.SUPREME_AI_CEO
                )
            }
        }

        val superCrew = MayaviSupremeCatalogs.seed20SuperCrewDepartments(0L)
        assertEquals(20, superCrew.size)
        for (dept in superCrew) {
            val resolved = CinemaRouteMapper.resolveCompanyBrainRoute(dept.mappedExistingRoute)
            if (dept.mappedExistingRoute != "ai_company_brain") {
                assertTrue(
                    "SuperCrew dept ${dept.departmentCode} (${dept.mappedExistingRoute}) fell back to AI_COMPANY_BRAIN",
                    resolved != AppScreen.AI_COMPANY_BRAIN
                )
            } else {
                assertEquals(AppScreen.AI_COMPANY_BRAIN, resolved)
            }
        }

        assertEquals(AppScreen.GPU_GRANTS_CENTER, CinemaRouteMapper.resolveFinanceCeoRoute("GPU_GRANTS"))
        assertEquals(AppScreen.GLOBAL_PREMIERE_CENTER, CinemaRouteMapper.resolvePaAbXstreemRoute("GLOBAL_PREMIERE"))
    }

    @Test
    fun supremeAiCeoReconcilesModule68TreasuryAndPropagatesEmergencyStop() = runBlocking {
        supremeCeoEngine.ensureInitialized()
        val initialSnap = supremeCeoEngine.inspectTreasury68Snapshot()
        assertEquals("ZERO_COST_CAP", initialSnap.budgetMode)
        assertEquals(0.0, initialSnap.availableSpendableBalanceInr, 0.001)
        assertEquals(10, db.module68TreasuryDao().getExpansionProposals().size)

        // Record signed production revenue + verified payment account + revenue-based budget + procurement
        val nowSec = fakeNowMs / 1000L
        val secret = "live_prod_ceo_m68_secret"
        val payload = """{"event":"settlement.credited","channel":"OTT_SUBSCRIPTION","amount":20000}"""
        supremeCeoEngine.treasury68Engine.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_ceo_sync_1",
            revenueChannel = M68RevenueChannel.OTT_SUBSCRIPTION,
            grossAmountInr = 20_000.0,
            gatewayFeeInr = 400.0,
            rawWebhookPayload = payload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(payload, secret),
            serverWebhookSecret = secret,
            settlementRef = "SETL-CEO-001",
            nowSeconds = nowSec
        ).getOrThrow()

        supremeCeoEngine.treasury68Engine.configureOwnerPaymentAccount("SBI-CORP-XXXX-7712", providerAutoAuthSupported = true).getOrThrow()
        supremeCeoEngine.treasury68Engine.activateRevenueBasedBudget(
            maxSingleTransactionInr = 2_000.0,
            dailySpendingLimitInr = 4_000.0,
            monthlySpendingLimitInr = 8_000.0
        ).getOrThrow()

        supremeCeoEngine.treasury68Engine.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_ceo_gpu_1",
            title = "ZeroGPU Worker Scaling Pack",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 1_200.0, 95, true, 96, 92)),
            invoiceRef = "INV-HF-2026-1",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-7701"
        ).getOrThrow()

        val cycleResult = supremeCeoEngine.runAutonomousSelfManagingCycle()
        assertTrue(cycleResult.success)
        val ceoState = cycleResult.data
        assertNotNull(ceoState)
        assertEquals(19_600.0, ceoState!!.verifiedActualRevenueInr, 0.01)
        assertEquals(1_200.0, ceoState.verifiedActualExpensesInr, 0.01)
        assertTrue(ceoState.lastDailyReportHindi.contains("REVENUE_BASED_ACTIVE"))
        assertTrue(ceoState.lastMonthlyReportHindi.contains("19600.00"))

        val briefing = supremeCeoEngine.runTreasury68Briefing(M68ReportPeriod.MONTHLY)
        assertTrue(briefing.success)
        assertEquals("REVENUE_BASED_ACTIVE", briefing.data?.budgetMode)
        assertEquals(18_400.0, briefing.data?.netProfitInr ?: 0.0, 0.01)

        // Emergency stop in Supreme AI CEO suspends Module 68 spending
        supremeCeoEngine.updateOwnerProtectionControls(emergencyStopAll = true)
        val lockedSnap = supremeCeoEngine.inspectTreasury68Snapshot()
        assertTrue(lockedSnap.emergencySuspended)
        assertEquals(0.0, lockedSnap.availableSpendableBalanceInr, 0.001)

        supremeCeoEngine.updateOwnerProtectionControls(emergencyStopAll = false)
        assertFalse(supremeCeoEngine.inspectTreasury68Snapshot().emergencySuspended)
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun supremeAiCeoUiDisplaysTreasuryM68CardAndRoutesToTreasuryTab() {
        val vm = Phase42SupremeAiCeoViewModel(supremeCeoEngine)
        activeViewModel = vm
        val openedRoutes = mutableListOf<String>()

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = { openedRoutes += it },
                    injectedViewModel = vm
                )
            }
        }

        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ceo42_home_list").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("ceo42_home_list").performScrollToNode(hasTestTag("ceo42_treasury68_card"))
        composeRule.onNodeWithTag("ceo42_treasury68_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_refresh_treasury68_btn").performClick()
        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && vm.uiState.value.bannerMessageEnglish?.contains("Treasury briefing refreshed") == true
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        composeRule.onNodeWithTag("ceo42_open_treasury68_btn").performClick()
        assertEquals(listOf("TREASURY_M68"), openedRoutes)

        // Also check Departments & Growth tab CTA
        composeRule.onNodeWithTag("ceo42_tab_depts").performClick()
        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ceo42_depts_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ceo42_depts_list").performScrollToNode(hasTestTag("ceo42_open_finance_growth_btn"))
        composeRule.onNodeWithTag("ceo42_open_finance_growth_btn").performClick()
        assertEquals(listOf("TREASURY_M68", "TREASURY_M68"), openedRoutes)
    }
}
