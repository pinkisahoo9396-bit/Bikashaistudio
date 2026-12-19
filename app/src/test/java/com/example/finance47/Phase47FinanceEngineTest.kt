package com.example.finance47

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase47FinanceEngineTest {

    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase47FinanceEngine

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase47FinanceEngine(db = db, context = null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun initializesHonestZeroRevenueAndNotConnectedGatewaysAndBank() = runBlocking {
        val ctrl = engine.ensureInitialized()
        val bank = db.phase47BankSettlementProfileDao().getPrimary()!!
        val gateways = db.phase47PaymentGatewayDao().getAll()

        assertEquals(0.0, ctrl.verifiedActualRevenueInr, 0.001)
        assertEquals(0.0, ctrl.verifiedActualExpensesInr, 0.001)
        assertEquals("BANK_NOT_CONNECTED", bank.bankVerificationStatus)
        assertTrue(bank.availableCashBalanceLabel.contains("NOT AVAILABLE"))
        assertEquals(4, gateways.size)
        assertTrue(gateways.all { !it.productionApprovedByOwner })
    }

    @Test
    fun sandboxRazorpayAndCashfreeWebhooksVerifyHmacBlockReplaysAndBlockDuplicates() = runBlocking {
        engine.ensureInitialized()
        val nowSec = System.currentTimeMillis() / 1000L
        val secret = "unit_test_ephemeral_secret_only"

        // 1. Valid Razorpay HMAC-SHA256 hex webhook
        val rzpPayload = """{"event":"payment.captured","sandbox":true,"amount":199}"""
        val rzpSig = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(rzpPayload, secret)
        val rzpRes = engine.processSandboxPaymentWebhook(
            gatewayId = "razorpay",
            idempotencyKey = "idem_rzp_001",
            revenueChannel = "MONTHLY_SUBSCRIPTION",
            grossAmountInr = 199.0,
            rawPayload = rzpPayload,
            timestampSeconds = nowSec,
            providedSignature = rzpSig,
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        )
        assertTrue(rzpRes.isSuccess)
        val rzpEntry = rzpRes.getOrThrow()
        assertTrue(rzpEntry.isSandboxOrSimulated)
        assertFalse(rzpEntry.isVerifiedActual)
        assertEquals("SANDBOX_VERIFIED", db.phase47PaymentGatewayDao().getById("razorpay")?.honestStatus)

        // Verified Actual Revenue MUST STAY INR 0.00 after sandbox tests!
        assertEquals(0.0, db.phase47FinanceControlDao().getPrimary()!!.verifiedActualRevenueInr, 0.001)
        assertEquals(199.0, db.phase47FinanceControlDao().getPrimary()!!.sandboxTestCollectedInr, 0.001)

        // 2. Duplicate webhook with same idempotencyKey MUST FAIL
        val dupRes = engine.processSandboxPaymentWebhook(
            gatewayId = "razorpay",
            idempotencyKey = "idem_rzp_001",
            revenueChannel = "MONTHLY_SUBSCRIPTION",
            grossAmountInr = 199.0,
            rawPayload = rzpPayload,
            timestampSeconds = nowSec,
            providedSignature = rzpSig,
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        )
        assertTrue(dupRes.isFailure)

        // 3. Valid Cashfree HMAC-SHA256 Base64 webhook
        val cfPayload = """{"type":"PAYMENT_SUCCESS_WEBHOOK","sandbox":true,"amount":499}"""
        val cfSig = Phase47PaymentSecurityGuard.computeCashfreeSignatureBase64(nowSec, cfPayload, secret)
        val cfRes = engine.processSandboxPaymentWebhook(
            gatewayId = "cashfree",
            idempotencyKey = "idem_cf_001",
            revenueChannel = "FILM_PREMIERE_RENTAL",
            grossAmountInr = 499.0,
            rawPayload = cfPayload,
            timestampSeconds = nowSec,
            providedSignature = cfSig,
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        )
        assertTrue(cfRes.isSuccess)

        // 4. Replay attack (> 5 min stale timestamp) MUST FAIL
        val staleRes = engine.processSandboxPaymentWebhook(
            gatewayId = "cashfree",
            idempotencyKey = "idem_cf_stale",
            revenueChannel = "PPV",
            grossAmountInr = 99.0,
            rawPayload = cfPayload,
            timestampSeconds = nowSec - 600L,
            providedSignature = Phase47PaymentSecurityGuard.computeCashfreeSignatureBase64(nowSec - 600L, cfPayload, secret),
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        )
        assertTrue(staleRes.isFailure)

        // 5. Tampered signature MUST FAIL
        val badSigRes = engine.processSandboxPaymentWebhook(
            gatewayId = "razorpay",
            idempotencyKey = "idem_rzp_bad_sig",
            revenueChannel = "MONTHLY_SUBSCRIPTION",
            grossAmountInr = 199.0,
            rawPayload = rzpPayload,
            timestampSeconds = nowSec,
            providedSignature = "0000deadbeef",
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        )
        assertTrue(badSigRes.isFailure)

        // 6. Sandbox settlement reconciliation updates sandboxTestSettledInr while Verified Actual stays 0.00
        val settled = engine.reconcileSandboxSettlement(rzpEntry.entryId).getOrThrow()
        assertEquals("SETTLED_SANDBOX", settled.settlementStatus)
        assertTrue(db.phase47FinanceControlDao().getPrimary()!!.sandboxTestSettledInr > 0.0)
        assertEquals(0.0, db.phase47FinanceControlDao().getPrimary()!!.verifiedActualRevenueInr, 0.001)
    }

    @Test
    fun strictlyBlocksBankingPasswordsUpiPinsOtpsAndCardPins() = runBlocking {
        engine.ensureInitialized()
        assertTrue(engine.updateBankOnboardingMetadata("upi_pin=123456", "razorpay").isFailure)
        assertTrue(engine.updateBankOnboardingMetadata("netbanking_password=secret", "razorpay").isFailure)
        assertTrue(engine.updateBankOnboardingMetadata("otp: 482910", "cashfree").isFailure)
        assertTrue(engine.updateBankOnboardingMetadata("debit_pin=9988", "cashfree").isFailure)
        assertTrue(engine.updateBankOnboardingMetadata("cvv: 441", "razorpay").isFailure)

        // Safe masked metadata works and queues Owner Approval for bank change
        val okRes = engine.updateBankOnboardingMetadata("SBI-XXXX-4321", "razorpay")
        assertTrue(okRes.isSuccess)
        assertEquals("ONBOARDING_PENDING", okRes.getOrThrow().bankVerificationStatus)
        assertTrue(db.phase47FinanceApprovalGateDao().getAll().any { it.actionCategory == "SETTLEMENT_BANK_CHANGE" })
    }

    @Test
    fun enforcesRefundThresholdBudgetGatesEmergencyStopAndDispatchesReportToCentralAiCeo() = runBlocking {
        engine.ensureInitialized()
        val nowSec = System.currentTimeMillis() / 1000L
        val secret = "refund_test_secret"
        val payload = """{"event":"payment.captured","amount":1200}"""
        val sig = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(payload, secret)
        val entry = engine.processSandboxPaymentWebhook(
            gatewayId = "razorpay",
            idempotencyKey = "idem_refund_target",
            revenueChannel = "ANNUAL_SUBSCRIPTION",
            grossAmountInr = 1200.0,
            rawPayload = payload,
            timestampSeconds = nowSec,
            providedSignature = sig,
            ephemeralSandboxSecret = secret,
            nowSeconds = nowSec
        ).getOrThrow()

        // Large refund (>= INR 500) MUST require Owner Approval
        val largeRef = engine.requestRefund(entry.entryId, 800.0, "Annual plan cancellation").getOrThrow()
        assertTrue(largeRef.startsWith("OWNER_APPROVAL_REQUIRED:"))

        // Restricted category expense MUST require Owner Approval
        val vendorPay = engine.evaluateExpenseOrPurchase("VENDOR_PAYMENT", "Cloud Vendor Payout", 5000.0).getOrThrow()
        assertTrue(vendorPay.startsWith("OWNER_APPROVAL_REQUIRED:"))

        // Daily financial report dispatches directly into central Phase 33 AI CEO audit log
        val report = engine.generateDailyReportAndDispatchToAiCeo()
        assertTrue(report.contains("Verified Actual Revenue: INR 0.00"))
        assertTrue(db.aiCeoAuditLogDao().getRecent().any { it.actor == "AI_FINANCE_CEO_PHASE47" })

        // Emergency Payment Stop halts all payments & refunds
        engine.setEmergencyPaymentStop(true)
        assertTrue(engine.requestRefund(entry.entryId, 100.0, "Small refund").isFailure)
        assertTrue(engine.evaluateExpenseOrPurchase("PRODUCTION_EXPENSE", "Minor asset", 50.0, isEssential = true).isFailure)
    }
}
