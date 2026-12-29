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

        // Snapshot baseline check: Verified Settled Gross = 15,000 | Fees = 300 | Net = 14,700
        // Pre-split deductions: 18% Tax (2,646.00) + 5% Refund (750.00) = 3,396.00
        // Net Distributable = 14,700 - 3,396 = 11,304.00
        // 90% Owner Share = 10,173.60 (PROTECTED) | 10% Studio Operating Wallet = 1,130.40
        // Studio Emergency Buffer (15% of 1,130.40) = 169.56
        // Spendable (strictly capped to 10% Studio Wallet) = 1,130.40 - 169.56 = 960.84
        val beforeSnap = treasury.computeTreasurySnapshot()
        assertEquals(15_000.0, beforeSnap.verifiedTotalRevenueInr, 0.01)
        assertEquals(14_700.0, beforeSnap.verifiedNetRevenueInr, 0.01)
        assertEquals(11_304.0, beforeSnap.netDistributableRevenueInr, 0.01)
        assertEquals(10_173.60, beforeSnap.ownerShare90PercentInr, 0.01)
        assertEquals(1_130.40, beforeSnap.studioWallet10PercentInr, 0.01)
        assertEquals(3_565.56, beforeSnap.totalReservedFundsInr, 0.01)
        assertEquals(960.84, beforeSnap.availableSpendableBalanceInr, 0.01)
        assertFalse(beforeSnap.realBankTransferEnabled)
        assertEquals("LOCAL_LABEL_ONLY_NO_LIVE_BANK_API", beforeSnap.bankingIntegrationStatus)

        // 0. Studio MUST NOT dip into Owner's 90% share even though total net cash > INR 1,500
        val overStudioWallet = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_block_owner_share",
            title = "Oversized GPU Cluster",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 1500.0, 94, true, 95, 92)),
            invoiceRef = "INV-HF-OVER",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-OVER"
        ).getOrThrow()
        assertEquals("BLOCKED_INSUFFICIENT_FUNDS", overStudioWallet.executionStatus)

        // 1. Vendor comparison picks best score (huggingface_pro INR 800 vs aws_india INR 2,400) & executes autonomously within 10% Studio Wallet
        val order = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_auto_gpu_1",
            title = "ZeroGPU Video Cluster Hours",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(
                VendorQuoteOption("aws_india", "AWS India", 2400.0, 88, true, 90, 82),
                VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 800.0, 94, true, 95, 92)
            ),
            invoiceRef = "INV-HF-1001",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9001"
        ).getOrThrow()
        assertEquals("EXECUTED_AUTONOMOUSLY", order.executionStatus)
        assertEquals("huggingface_pro", order.selectedVendorId)
        assertEquals(800.0, order.totalAmountInr, 0.01)

        // 2. Duplicate subscription within 30 days -> flags duplicate & escalates to Owner
        val duplicate = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_dup_gpu_2",
            title = "ZeroGPU Video Cluster Hours",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 800.0, 94, true, 95, 92)),
            invoiceRef = "INV-HF-1002",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9002"
        ).getOrThrow()
        assertTrue(duplicate.isDuplicateServiceSuspected)
        assertEquals("OWNER_APPROVAL_REQUIRED", duplicate.executionStatus)

        // 3. Cost spike (>2.5x historical avg INR 800 -> INR 2,200 on another vendor) -> suspicious spike escalated
        val spike = treasury.evaluateAndExecuteProcurement(
            idempotencyKey = "proc_spike_gpu_3",
            title = "Emergency High-VRAM Node",
            category = M68ProcurementCategory.GPU_COMPUTING,
            quotes = listOf(VendorQuoteOption("google_cloud_india", "Google Cloud India", 2200.0, 95, true, 95, 90)),
            invoiceRef = "INV-GCP-301",
            invoiceVerified = true,
            paymentProviderId = "razorpay_payouts",
            paymentConfirmationRef = "RZP-PAY-9003"
        ).getOrThrow()
        assertTrue(spike.suspiciousFlagged)
        assertEquals("OWNER_APPROVAL_REQUIRED", spike.executionStatus)

        // 4. Refund tracking adjusts Operating Expenses & Net Profit accurately without touching Owner 90% share
        val refunded = treasury.trackProcurementRefund(
            procurementId = order.procurementId,
            refundAmountInr = 200.0,
            refundConfirmationRef = "RFND-HF-200",
            reason = "Unused GPU minutes credit"
        ).getOrThrow()
        assertEquals("REFUNDED", refunded.refundStatus)
        assertEquals(200.0, refunded.refundAmountInr, 0.01)

        val afterSnap = treasury.computeTreasurySnapshot()
        assertEquals(600.0, afterSnap.operatingExpensesInr, 0.01)
        assertEquals(14_100.0, afterSnap.netProfitInr, 0.01)
        assertEquals(10_173.60, afterSnap.ownerAvailableBalanceInr, 0.01)
        assertEquals(360.84, afterSnap.studioWalletAvailableBalanceInr, 0.01)

        // Daily / Weekly / Monthly reports reflect genuine 90/10 numbers and honest banking status
        val monthlyReport = treasury.generateFinancialReport(M68ReportPeriod.MONTHLY)
        assertTrue(monthlyReport.contains("Gross Verified Revenue: INR 15000.00"))
        assertTrue(monthlyReport.contains("Net Distributable Revenue: INR 11304.00"))
        assertTrue(monthlyReport.contains("90% Owner Share: INR 10173.60"))
        assertTrue(monthlyReport.contains("10% Studio Operating Wallet: INR 1130.40"))
        assertTrue(monthlyReport.contains("Operating Expenses: INR 600.00"))
        assertTrue(monthlyReport.contains("realBankTransferEnabled=false"))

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
    fun enforcesExact90_10SplitOnOneLakhNetDistributableAndExcludesPendingRevenue() = runBlocking {
        val nowSec = fakeNowMs / 1000L
        val secret = "live_prod_webhook_secret"

        // Settled verified revenue: Gross 1,20,000 - Fee 2,000 = Net 1,18,000
        val settledPayload = """{"event":"settlement.credited","channel":"OTT_SUBSCRIPTION","amount":120000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_1lakh_settled",
            revenueChannel = M68RevenueChannel.OTT_SUBSCRIPTION,
            grossAmountInr = 120_000.0,
            gatewayFeeInr = 2_000.0,
            rawWebhookPayload = settledPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(settledPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "SETL-1L-001",
            settledConfirmed = true,
            nowSeconds = nowSec
        ).getOrThrow()

        // Pending / unreceived revenue: INR 50,000 MUST be strictly excluded from 90/10 split and spending!
        val pendingPayload = """{"event":"payment.authorized","channel":"LICENSING","amount":50000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_pending_50k",
            revenueChannel = M68RevenueChannel.LICENSING,
            grossAmountInr = 50_000.0,
            gatewayFeeInr = 0.0,
            rawWebhookPayload = pendingPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(pendingPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "PEND-50K-002",
            settledConfirmed = false,
            nowSeconds = nowSec
        ).getOrThrow()

        // Verified liability deducted before split: 6,200.00
        // With 10% tax reserve (11,800.00) + 0% refund reserve + 6,200.00 liability = 18,000.00 deducted
        // Net Distributable = 1,18,000.00 - 18,000.00 = 1,00,000.00 EXACT
        treasury.recordVerifiedLiability(
            idempotencyKey = "liab_vendor_6200",
            liabilityLabel = "Music Licensing Payable",
            amountInr = 6_200.0,
            referenceDoc = "LIAB-DOC-01"
        ).getOrThrow()

        treasury.configureOwnerPaymentAccount("SBI-CORP-XXXX-8821", providerAutoAuthSupported = false).getOrThrow()
        treasury.activateRevenueBasedBudget(
            maxSingleTransactionInr = 5_000.0,
            dailySpendingLimitInr = 10_000.0,
            monthlySpendingLimitInr = 25_000.0,
            taxReservePercent = 10.0,
            refundReservePercent = 0.0,
            emergencyReservePercent = 0.0
        ).getOrThrow()

        val snap = treasury.computeTreasurySnapshot()
        assertEquals(120_000.0, snap.verifiedTotalRevenueInr, 0.01)
        assertEquals(2_000.0, snap.gatewayFeesInr, 0.01)
        assertEquals(118_000.0, snap.settledNetRevenueInr, 0.01)
        assertEquals(50_000.0, snap.pendingSettlementExcludedInr, 0.01)
        assertEquals(6_200.0, snap.liabilitiesInr, 0.01)
        assertEquals(11_800.0, snap.taxReserveInr, 0.01)
        assertEquals(100_000.0, snap.netDistributableRevenueInr, 0.01)
        assertEquals(90_000.0, snap.ownerShare90PercentInr, 0.01)
        assertEquals(10_000.0, snap.studioWallet10PercentInr, 0.01)
        assertEquals(90_000.0, snap.ownerAvailableBalanceInr, 0.01)
        assertEquals(10_000.0, snap.studioWalletAvailableBalanceInr, 0.01)
        assertEquals(10_000.0, snap.availableSpendableBalanceInr, 0.01)
        assertFalse(snap.realBankTransferEnabled)
    }

    @Test
    fun enforcesOwnerApprovalForPayoutsAccountChangesBlocksCredentialsAndCovers8StudioPurposes() = runBlocking {
        // Under ZERO_COST_CAP (INR 0.00), pending revenue alone CANNOT activate spending
        val nowSec = fakeNowMs / 1000L
        val secret = "live_prod_webhook_secret"
        val pendingPayload = """{"event":"payment.authorized","amount":25000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_only_pending",
            revenueChannel = M68RevenueChannel.ADVERTISING,
            grossAmountInr = 25_000.0,
            gatewayFeeInr = 0.0,
            rawWebhookPayload = pendingPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(pendingPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "PEND-ONLY-1",
            settledConfirmed = false,
            nowSeconds = nowSec
        ).getOrThrow()
        treasury.configureOwnerPaymentAccount("SBI-CORP-XXXX-8821", providerAutoAuthSupported = false).getOrThrow()
        val failActivatePending = treasury.activateRevenueBasedBudget(500.0, 1000.0, 5000.0)
        assertTrue(failActivatePending.isFailure)

        // All 8 Studio Wallet purposes defer honestly at INR 0.00
        assertEquals(8, M68StudioWalletPurpose.entries.size)
        M68StudioWalletPurpose.entries.forEach { purpose ->
            val rec = treasury.buildStudioWalletBudgetRecommendation(purpose, 500.0, "Zero-cost audit check")
            assertEquals("DEFERRED_INSUFFICIENT_STUDIO_WALLET", rec.status)
            assertEquals(0.0, rec.studioWalletAvailableInr, 0.001)
        }

        // Now seed settled revenue so Owner has INR 10,173.60 available
        seedVerifiedTreasuryWithActiveMandate()

        // 1. Payout exceeding Owner 90% available balance MUST fail
        val overPayout = treasury.requestOwnerBankPayout(20_000.0, "SBI-CORP-XXXX-8821", "Over-balance test")
        assertTrue(overPayout.isFailure)

        // 2. Credential/OTP leak in payout request MUST fail
        val leakPayout = treasury.requestOwnerBankPayout(500.0, "SBI-CORP-XXXX-8821 otp=123456", "Leak test")
        assertTrue(leakPayout.isFailure)

        // 3. Legitimate Owner payout request MUST queue OWNER_APPROVAL_REQUIRED gate & NEVER execute real transfer
        val gateId = treasury.requestOwnerBankPayout(5_000.0, "SBI-CORP-XXXX-8821", "Monthly Owner share").getOrThrow()
        assertTrue(gateId.startsWith("fingate47_"))
        val snapAfterReq = treasury.computeTreasurySnapshot()
        assertEquals(0.0, snapAfterReq.ownerPaidOutInr, 0.001)
        assertFalse(snapAfterReq.realBankTransferEnabled)

        // 4. Financial account change MUST require Owner approval & NEVER overwrite current account label
        val changeGateId = treasury.requestFinancialAccountChange("HDFC-NEW-XXXX-9911", "Owner review").getOrThrow()
        assertTrue(changeGateId.startsWith("fingate47_"))
        assertEquals("SBI-CORP-XXXX-8821", treasury.ensureInitialized().verifiedPaymentAccountLabel)

        // 5. Credential leak in account change request MUST fail
        assertTrue(treasury.requestFinancialAccountChange("HDFC pin=4321", "Bad input").isFailure)

        // 6. Studio Wallet recommendation within 10% balance succeeds honestly, above balance defers
        val validRec = treasury.buildStudioWalletBudgetRecommendation(M68StudioWalletPurpose.AI_GPU_CLOUD, 500.0, "Render queue")
        assertEquals("RECOMMENDED_WITHIN_STUDIO_WALLET", validRec.status)
        val overRec = treasury.buildStudioWalletBudgetRecommendation(M68StudioWalletPurpose.OTT_OPERATIONS, 5_000.0, "Overspend")
        assertEquals("DEFERRED_INSUFFICIENT_STUDIO_WALLET", overRec.status)
    }

    @Test
    fun evaluatesAll10ExpansionAreasEnforces18PlusComplianceAndReportsHonestMeasuredRoi() = runBlocking {
        seedVerifiedTreasuryWithActiveMandate()

        val proposals = treasury.evaluateBusinessExpansionOpportunities(missUTooX18PlusLawfulVerified = true)
        assertEquals(10, proposals.size)

        // Initially no measured revenue exists -> ROI MUST remain null (never fabricated!)
        assertTrue(proposals.all { it.measuredActualRoiPercent == null })

        // With INR 15,000 gross seed, 10% Studio Wallet available is INR 960.84 (< 2,500),
        // so MISS U TOO X (INR 2,500) is honestly deferred rather than dipping into Owner's 90% share!
        val lowWalletMiss = proposals.first { it.areaCode == M68ExpansionArea.MISS_U_TOO_X_18_PLUS.code }
        assertEquals("DEFERRED_INSUFFICIENT_FUNDS", lowWalletMiss.decisionStatus)

        // Add additional settled verified revenue so Studio's 10% Operating Wallet exceeds INR 2,500
        val nowSec = fakeNowMs / 1000L
        val secret = "live_prod_webhook_secret"
        val topUpPayload = """{"event":"settlement.credited","channel":"LICENSING","amount":50000}"""
        treasury.recordVerifiedProductionRevenue(
            gatewayId = "razorpay",
            idempotencyKey = "rev_exp_topup_50k",
            revenueChannel = M68RevenueChannel.LICENSING,
            grossAmountInr = 50_000.0,
            gatewayFeeInr = 1_000.0,
            rawWebhookPayload = topUpPayload,
            timestampSeconds = nowSec,
            providedSignature = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(topUpPayload, secret),
            serverWebhookSecret = secret,
            settlementRef = "SETL-EXP-50K",
            nowSeconds = nowSec
        ).getOrThrow()

        val fundedProposals = treasury.evaluateBusinessExpansionOpportunities(missUTooX18PlusLawfulVerified = true)
        val missUTooX = fundedProposals.first { it.areaCode == M68ExpansionArea.MISS_U_TOO_X_18_PLUS.code }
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
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_split_90_10_card"))
        composeRule.onNodeWithTag("m68_split_90_10_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m68_banking_status_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_period_weekly"))
        composeRule.onNodeWithTag("m68_period_weekly").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_procure_eval_btn"))
        composeRule.onNodeWithTag("m68_procure_eval_btn").performClick()
        composeRule.waitUntil(10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && vm.uiState.value.procurements.isNotEmpty()
        }
        composeRule.onNodeWithTag("phase47_lazy_list").performScrollToNode(hasTestTag("m68_eval_expansions_btn"))
        composeRule.onNodeWithTag("m68_eval_expansions_btn").performClick()
        composeRule.waitUntil(10_000) {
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
