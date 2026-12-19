package com.example.finance47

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
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase47FinanceScreen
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Module68TreasuryEngineTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var ctx: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var phase47: Phase47FinanceEngine
    private lateinit var treasury: Module68TreasuryEngine
    private var fakeNowMs: Long = 1_750_000_000_000L

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        phase47 = Phase47FinanceEngine(db = db, context = null)
        treasury = Module68TreasuryEngine(
            db = db,
            context = null,
            phase47Engine = phase47,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun migration39To40CreatesAllFourTreasuryTablesAndIndexesCleanly() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(40) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        CinemaAppDatabase.MIGRATION_39_40.migrate(db)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        val tables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables += c.getString(0)
        }
        assertTrue(tables.contains("phase68_treasury_mandates"))
        assertTrue(tables.contains("phase68_procurement_orders"))
        assertTrue(tables.contains("phase68_expansion_proposals"))
        assertTrue(tables.contains("phase68_treasury_audit_logs"))

        val indexes = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='index'").use { c ->
            while (c.moveToNext()) indexes += c.getString(0)
        }
        assertTrue(indexes.contains("index_phase68_procurement_orders_idempotencyKey"))
        assertTrue(indexes.contains("index_phase68_expansion_proposals_areaCode"))
        assertTrue(indexes.contains("index_phase68_treasury_audit_logs_createdAt"))
        helper.close()
    }

    @Test
    fun zeroCostCapBlocksSpendAndRefusesActivationUntilVerifiedAccountAndVerifiedRevenueExist() = runBlocking {
        val mandate = treasury.ensureInitialized()
        assertEquals("ZERO_COST_CAP", mandate.budgetMode)
        assertFalse(mandate.mandateActive)

        // Sandbox webhook collected money is NEVER treated as verified real revenue
        val nowSec = fakeNowMs / 1000L
        val sbxSecret = "sbx_secret_only"
        val sbxPayload = """{"event":"payment.captured","sandbox":true,"amount":999}"""
        val sbxSig = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(sbxPayload, sbxSecret)
        phase47.processSandboxPaymentWebhook(
            gatewayId = "razorpay",
            idempotencyKey = "idem_sbx_only_999",
            revenueChannel = "OTT_SUBSCRIPTION",
            grossAmountInr = 999.0,
            rawPayload = sbxPayload,
            timestampSeconds = nowSec,
            providedSignature = sbxSig,
            ephemeralSandboxSecret = sbxSecret,
            nowSeconds = nowSec
        ).getOrThrow()

        // Configure verified payment account, still zero verified revenue -> activation MUST FAIL
        treasury.configureOwnerPaymentAccount("SBI-CORP-XXXX-8821", providerAutoAuthSupported = true).getOrThrow()
        val failActivate = treasury.activateRevenueBasedBudget(500.0, 1000.0, 5000.0)
        assertTrue(failActivate.isFailure)

        val snap = treasury.computeTreasurySnapshot()
        assertEquals(0.0, snap.verifiedTotalRevenueInr, 0.001)
        assertEquals(999.0, snap.sandboxTestRevenueInr, 0.001)
        assertEquals(0.0, snap.availableSpendableBalanceInr, 0.001)

        // Procurement attempt under ZERO_COST_CAP MUST be blocked
        val blockedProc = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_zero_cost_1",
            title = "Cloud GPU Instance",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 400.0, 90, true, 92, 88)),
            invoiceRef = "INV-1",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "PAY-1"
        ).getOrThrow()
        assertEquals("BLOCKED_INSUFFICIENT_FUNDS", blockedProc.executionStatus)
    }

    @Test
    fun enforcesHardProhibitionsAndOwnerApprovalGatesEvenWithPositiveBalance() = runBlocking {
        seedVerifiedTreasuryWithActiveMandate()

        // 1. Personal expense -> HARD BLOCK
        val personal = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_block_personal",
            title = "Personal family vacation hotel",
            category = M68ProcurementCategory.BUSINESS_OPERATIONS,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 300.0, 80, true, 80, 50))
        ).getOrThrow()
        assertEquals("BLOCKED_POLICY_VIOLATION", personal.executionStatus)
        assertTrue(personal.suspiciousFlagged)

        // 2. Prohibited goods -> HARD BLOCK
        val prohibited = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_block_pirated",
            title = "Pirated software license bundle",
            category = M68ProcurementCategory.SOFTWARE_LICENSES,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 200.0, 50, true, 50, 50))
        ).getOrThrow()
        assertEquals("BLOCKED_POLICY_VIOLATION", prohibited.executionStatus)

        // 3. Transaction hiding -> HARD BLOCK
        val hidden = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_block_hide",
            title = "GPU slot",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 200.0, 80, true, 80, 80)),
            explicitIntentFlags = setOf("HIDE_TRANSACTION")
        ).getOrThrow()
        assertEquals("BLOCKED_POLICY_VIOLATION", hidden.executionStatus)

        // 4. Bypass OTP / PIN / MFA -> HARD BLOCK
        val bypass = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_block_otp",
            title = "Cloud server bypass_otp upi_pin=9988",
            category = M68ProcurementCategory.CLOUD_SERVERS,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 200.0, 80, true, 80, 80))
        ).getOrThrow()
        assertEquals("BLOCKED_POLICY_VIOLATION", bypass.executionStatus)

        // 5. Unauthorized vendor -> OWNER_APPROVAL_REQUIRED
        val unauthVendor = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_gate_vendor",
            title = "New Vendor GPU Trial",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("unknown_vendor_xyz", "Unknown Vendor", 200.0, 85, true, 80, 80))
        ).getOrThrow()
        assertEquals("OWNER_APPROVAL_REQUIRED", unauthVendor.executionStatus)
        assertNotNull(unauthVendor.ownerGateId)

        // 6. Unauthorized Loan/Debt -> OWNER_APPROVAL_REQUIRED
        val loan = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_gate_loan",
            title = "Working capital bank loan facility",
            category = M68ProcurementCategory.BUSINESS_OPERATIONS,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 500.0, 80, true, 80, 80))
        ).getOrThrow()
        assertEquals("OWNER_APPROVAL_REQUIRED", loan.executionStatus)

        // 7. Equity sale / Binding Contract -> OWNER_APPROVAL_REQUIRED
        val equity = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_gate_equity",
            title = "Studio equity_sale binding_contract draft",
            category = M68ProcurementCategory.BUSINESS_OPERATIONS,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 500.0, 80, true, 80, 80))
        ).getOrThrow()
        assertEquals("OWNER_APPROVAL_REQUIRED", equity.executionStatus)
    }

    @Test
    fun executesAutonomousProcurementProtectsReservesDetectsDuplicatesSpikesTracksRefundsAndSupportsRevocation() = runBlocking {
        seedVerifiedTreasuryWithActiveMandate()

        // Snapshot baseline check: Verified Gross = 15,000 | Fees = 300 | Net = 14,700
        // Reserves = 18% Tax (2646) + 5% Refund (750) + 15% Emergency (2205) = 5601.00
        // Spendable = 14,700 - 5,601 = 9,099.00
        val beforeSnap = treasury.computeTreasurySnapshot()
        assertEquals(15_000.0, beforeSnap.verifiedTotalRevenueInr, 0.01)
        assertEquals(14_700.0, beforeSnap.verifiedNetRevenueInr, 0.01)
        assertEquals(5_601.0, beforeSnap.totalReservedFundsInr, 0.01)
        assertEquals(9_099.0, beforeSnap.availableSpendableBalanceInr, 0.01)

        // 1. Vendor comparison picks best score (huggingface_pro INR 1,000 vs aws_india INR 2,400) & executes autonomously
        val order = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_auto_gpu_1",
            title = "ZeroGPU Video Cluster Hours",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(
                VendorQuoteOption("aws_india", "AWS India", 2400.0, 88, true, 90, 82),
                VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 1000.0, 94, true, 95, 92)
            ),
            invoiceRef = "INV-HF-1001",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9001"
        ).getOrThrow()
        assertEquals("EXECUTED_AUTONOMOUSLY", order.executionStatus)
        assertEquals("huggingface_pro", order.selectedVendorId)
        assertEquals(1000.0, order.totalAmountInr, 0.01)

        // 2. Duplicate subscription within 30 days -> flags duplicate & escalates to Owner
        val duplicate = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_dup_gpu_2",
            title = "ZeroGPU Video Cluster Hours",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 1000.0, 94, true, 95, 92)),
            invoiceRef = "INV-HF-1002",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9002"
        ).getOrThrow()
        assertTrue(duplicate.isDuplicateServiceSuspected)
        assertEquals("OWNER_APPROVAL_REQUIRED", duplicate.executionStatus)

        // 3. Cost spike (>2.5x historical avg INR 1,000 -> INR 2,800 on another vendor) -> suspicious spike escalated
        val spike = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_spike_gpu_3",
            title = "Emergency High-VRAM Node",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("google_cloud_india", "Google Cloud India", 2800.0, 95, true, 95, 90)),
            invoiceRef = "INV-GCP-301",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9003"
        ).getOrThrow()
        assertTrue(spike.suspiciousFlagged)
        assertEquals("OWNER_APPROVAL_REQUIRED", spike.executionStatus)

        // 4. Refund tracking adjusts Operating Expenses & Net Profit accurately
        val refunded = treasury.trackProcurementRefund(
            procurementId = order.procurementId,
            refundAmountInr = 250.0,
            refundConfirmationRef = "RFND-HF-250",
            reason = "Unused GPU minutes credit"
        ).getOrThrow()
        assertEquals("REFUNDED", refunded.refundStatus)
        assertEquals(250.0, refunded.refundAmountInr, 0.01)

        val afterSnap = treasury.computeTreasurySnapshot()
        assertEquals(750.0, afterSnap.operatingExpensesInr, 0.01)
        assertEquals(13_950.0, afterSnap.netProfitInr, 0.01)

        // Daily / Weekly / Monthly reports reflect genuine numbers
        val monthlyReport = treasury.generateFinancialReport(M68ReportPeriod.MONTHLY)
        assertTrue(monthlyReport.contains("Gross Verified Revenue: INR 15000.00"))
        assertTrue(monthlyReport.contains("Operating Expenses: INR 750.00"))

        // 5. One-tap Mandate Revocation immediately drops to ZERO_COST_CAP and blocks future autonomous spend
        val revoked = treasury.revokeOwnerMandate("Owner testing instant revocation")
        assertEquals("ZERO_COST_CAP", revoked.budgetMode)
        assertFalse(revoked.mandateActive)

        val postRevoke = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_after_revoke",
            title = "CDN Edge Tier",
            category = M68ProcurementCategory.CDN_SERVICES,
            quotes = listOf(VendorQuoteOption("cloudflare_r2", "Cloudflare", 300.0, 92, true, 94, 90)),
            invoiceRef = "INV-CF-1",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9004"
        ).getOrThrow()
        assertEquals("BLOCKED_INSUFFICIENT_FUNDS", postRevoke.executionStatus)
    }

    @Test
    fun evaluatesAll10ExpansionAreasEnforces18PlusComplianceAndReportsHonestMeasuredRoi() = runBlocking {
        seedVerifiedTreasuryWithActiveMandate()

        val proposals = treasury.evaluateBusinessExpansionOpportunities(missUTooX18PlusLawfulVerified = true)
        assertEquals(10, proposals.size)

        // Initially no measured revenue exists -> ROI MUST remain null (never fabricated!)
        assertTrue(proposals.all { it.measuredActualRoiPercent == null })

        val missUTooX = proposals.first { it.areaCode == M68ExpansionArea.MISS_U_TOO_X_18_PLUS.code }
        assertEquals("OWNER_APPROVAL_REQUIRED", missUTooX.decisionStatus)

        // If 18+ compliance fails, MISS U TOO X MUST be REJECTED
        val unlawfulList = treasury.evaluateBusinessExpansionOpportunities(missUTooX18PlusLawfulVerified = false)
        assertEquals("REJECTED", unlawfulList.first { it.areaCode == M68ExpansionArea.MISS_U_TOO_X_18_PLUS.code }.decisionStatus)

        // Recording measured revenue calculates real ROI accurately
        val updated = treasury.recordExpansionMeasuredReturn(M68ExpansionArea.AI_VIDEO_GENERATION, 4500.0).getOrThrow()
        assertEquals(4500.0, updated.measuredActualRevenueInr, 0.01)
        assertEquals(50.0, updated.measuredActualRoiPercent!!, 0.1)
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun treasuryM68UiTabRendersAdaptiveLayoutsAndDispatchesActions() {
        runBlocking { treasury.ensureInitialized() }
        val vm = Phase47FinanceViewModel(ctx, phase47, treasury)
        composeRule.setContent {
            MaterialTheme {
                Phase47FinanceScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase47_rail_tab_4").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase47_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("phase47_rail_tab_4").performClick()

        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("m68_treasury_overview_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("m68_budget_mode_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("m68_period_weekly").performClick()
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_procure_eval_btn"))
        composeRule.onNodeWithTag("m68_procure_eval_btn").performClick()
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_eval_expansions_btn"))
        composeRule.onNodeWithTag("m68_eval_expansions_btn").performClick()
        composeRule.waitUntil(5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && vm.uiState.value.statusBanner.contains("expansion areas")
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private suspend fun seedVerifiedTreasuryWithActiveMandate() {
        val nowSec = fakeNowMs / 1000L
        val secret = "live_prod_webhook_secret"

        val ottPayload = """{"event":"settlement.credited","channel":"OTT_SUBSCRIPTION","amount":10000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_ott_1",
            revenueChannel = M68RevenueChannel.OTT_SUBSCRIPTION,
            grossAmountInr = 10_000.0,
            gatewayFeeInr = 200.0,
            rawWebhookPayload = ottPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(ottPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "SETL-OTT-001",
            nowSeconds = nowSec
        ).getOrThrow()

        val adPayload = """{"event":"settlement.credited","channel":"ADVERTISING","amount":5000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "cashfree",
            idempotencyKey = "rev_ad_1",
            revenueChannel = M68RevenueChannel.ADVERTISING,
            grossAmountInr = 5_000.0,
            gatewayFeeInr = 100.0,
            rawWebhookPayload = adPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeCashfreeSignatureBase64(nowSec, adPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "SETL-AD-002",
            nowSeconds = nowSec
        ).getOrThrow()

        treasury.configureOwnerPaymentAccount("SBI-CORP-XXXX-8821", providerAutoAuthSupported = true).getOrThrow()
        treasury.activateRevenueBasedBudget(
            maxSingleTransactionInr = 3_000.0,
            dailySpendingLimitInr = 5_000.0,
            monthlySpendingLimitInr = 10_000.0,
            taxReservePercent = 18.0,
            refundReservePercent = 5.0,
            emergencyReservePercent = 15.0
        ).getOrThrow()
    }
}
