package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phases 46–47: Provider-independent payment gateway adapter record (Razorpay, Cashfree, etc.).
 * Never stores raw API secret keys or webhook secrets in Room or Firestore.
 */
@Entity(tableName = "phase47_payment_gateways")
data class Phase47PaymentGatewayEntity(
    @PrimaryKey val gatewayId: String, // razorpay, cashfree, indian_upi_gateway, international_provider
    val providerName: String,
    val regionScope: String, // INDIA, GLOBAL
    val supportsIndividualSavingsOnboarding: Boolean,
    val mode: String, // SANDBOX, PRODUCTION_LOCKED, PRODUCTION_LIVE
    val honestStatus: String, // PAYMENT_GATEWAY_NOT_CONNECTED, CONFIGURATION_REQUIRED, SANDBOX_VERIFIED, OWNER_APPROVAL_REQUIRED, LIVE_AND_VERIFIED
    val merchantKycStatus: String, // NOT_STARTED, PENDING_PROVIDER_KYC, VERIFIED_BY_PROVIDER
    val settlementCycleLabel: String, // e.g., "T+2 business days (provider scheduled)"
    val webhookEndpointConfigured: Boolean,
    val duplicateWebhookProtectionEnabled: Boolean,
    val productionApprovedByOwner: Boolean,
    val supportsSubscriptions: Boolean,
    val supportsPpvAndRentals: Boolean,
    val notes: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phases 46–47: Owner bank settlement profile (supports personal savings account where provider permits).
 * STRICT SECURITY INVARIANT: Never stores passwords, OTPs, UPI PINs, card PINs, CVVs, or netbanking credentials.
 */
@Entity(tableName = "phase47_bank_settlement_profile")
data class Phase47BankSettlementProfileEntity(
    @PrimaryKey val profileId: String = "owner_bank_47_primary",
    val accountHolderName: String = "Bikash Kumar Naik",
    val accountType: String = "PERSONAL_SAVINGS_INDIVIDUAL",
    val maskedAccountHint: String = "NOT_CONNECTED",
    val linkedGatewayId: String = "razorpay",
    val bankVerificationStatus: String = "BANK_NOT_CONNECTED", // BANK_NOT_CONNECTED, ONBOARDING_PENDING, VERIFIED_BY_PROVIDER
    val kycStatus: String = "NOT_STARTED",
    val settlementCycleLabel: String = "Provider-scheduled (typically T+2 business days; never instant unless provider contract confirms)",
    val nextExpectedSettlementDateLabel: String = "NOT_AVAILABLE (No verified settlements yet)",
    val failedSettlementAlertCount: Int = 0,
    val availableCashBalanceLabel: String = "NOT AVAILABLE (Bank & Payment Gateway Not Connected)",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phases 46–47: Unified Financial Accounting Ledger (Income, Expense, Refund, Settlement, Invoice).
 * Unique idempotencyKey prevents duplicate webhook or duplicate payment recording.
 */
@Entity(
    tableName = "phase47_financial_ledger",
    indices = [Index(value = ["idempotencyKey"], unique = true)]
)
data class Phase47FinancialLedgerEntity(
    @PrimaryKey val entryId: String,
    val idempotencyKey: String,
    val ledgerType: String, // INCOME, EXPENSE, REFUND, SETTLEMENT, FAILED_PAYMENT
    val revenueOrExpenseChannel: String, // MONTHLY_SUBSCRIPTION, ANNUAL_SUBSCRIPTION, PREMIUM_MEMBERSHIP, FILM_PREMIERE_RENTAL, PPV, AD_REVENUE, SPONSORED_CONTENT, CREATOR_REV_SHARE, PRODUCTION_EXPENSE, CLOUD_GPU_EXPENSE, STORAGE_STREAMING_EXPENSE
    val gatewayId: String,
    val grossAmountInr: Double,
    val gatewayFeeInr: Double,
    val netAmountInr: Double,
    val currencyCode: String,
    val invoiceNumber: String,
    val settlementStatus: String, // NOT_APPLICABLE, PENDING_SETTLEMENT, SETTLED_SANDBOX, SETTLED_VERIFIED, SETTLEMENT_FAILED, REFUNDED
    val isSandboxOrSimulated: Boolean,
    val isVerifiedActual: Boolean,
    val fraudFlagged: Boolean,
    val taxComplianceNote: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phases 46–47: Explicit Owner Approval queue for high-risk financial actions.
 */
@Entity(tableName = "phase47_finance_approval_gates")
data class Phase47FinanceApprovalGateEntity(
    @PrimaryKey val gateId: String,
    val actionCategory: String, // VENDOR_PAYMENT, BANK_TRANSFER, NEW_BENEFICIARY, LARGE_REFUND, LOAN, INVESTMENT, FINANCIAL_COMMITMENT, SETTLEMENT_BANK_CHANGE, PAID_CLOUD_GPU_PURCHASE, PRODUCTION_GATEWAY_ACTIVATION
    val title: String,
    val hindiExplanation: String,
    val amountInr: Double,
    val requestedBy: String,
    val status: String, // OWNER_APPROVAL_REQUIRED, APPROVED_BY_OWNER, REJECTED_BY_OWNER
    val ownerNote: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/**
 * Phases 46–47: Singleton Finance CEO Control, Budget Limits & AI CEO Financial Comms State.
 */
@Entity(tableName = "phase47_finance_control")
data class Phase47FinanceControlEntity(
    @PrimaryKey val configId: String = "finance_ceo_47_primary",
    val companyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val ottPlatformName: String = "PaAbXstreem",
    val businessEmail: String = "partnership.bikashaistudio@gmail.com",
    val monthlyBudgetLimitInr: Double = 0.0,
    val largeRefundApprovalThresholdInr: Double = 500.0,
    val nonEssentialSpendingPaused: Boolean = true,
    val emergencyPaymentStopActive: Boolean = false,
    val verifiedActualRevenueInr: Double = 0.0,
    val verifiedActualExpensesInr: Double = 0.0,
    val projectedMonthlyRevenueInr: Double = 0.0,
    val sandboxTestCollectedInr: Double = 0.0,
    val sandboxTestSettledInr: Double = 0.0,
    val lastDailyFinanceReport: String = "",
    val lastAiCeoDispatchSummary: String = "",
    val taxDisclaimer: String = "Prepares invoices & Indian accounting records only; NEVER auto-files tax returns or legal declarations without authorized CA/Owner action.",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phases 46–47: Immutable Financial Security & Reconciliation Audit Log.
 */
@Entity(tableName = "phase47_finance_audit_logs")
data class Phase47FinanceAuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val category: String, // PAYMENT_SANDBOX, WEBHOOK_SECURITY, SETTLEMENT, BUDGET_GUARD, OWNER_APPROVAL, TAX_PREP, AI_CEO_COMMS
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
