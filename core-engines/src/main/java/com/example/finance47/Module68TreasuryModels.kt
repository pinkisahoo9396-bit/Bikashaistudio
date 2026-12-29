package com.example.finance47

import com.example.data.local.M68ProcurementOrderEntity
import com.example.data.local.M68TreasuryMandateEntity
import com.example.data.local.Phase47FinancialLedgerEntity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToLong

/**
 * Module 68: 12 Business Procurement Categories for BIKASH AI STUDIO.
 */
enum class M68ProcurementCategory(val code: String, val displayName: String) {
    GPU_COMPUTING("GPU_COMPUTING", "GPU Computing"),
    CLOUD_SERVERS("CLOUD_SERVERS", "Cloud Servers"),
    AI_MODEL_APIS("AI_MODEL_APIS", "AI Model APIs"),
    SOFTWARE_LICENSES("SOFTWARE_LICENSES", "Software Licenses"),
    STORAGE_BACKUP("STORAGE_BACKUP", "Storage & Backup"),
    CDN_SERVICES("CDN_SERVICES", "CDN Services"),
    VIDEO_TRANSCODING("VIDEO_TRANSCODING", "Video Transcoding"),
    SECURITY_SERVICES("SECURITY_SERVICES", "Security Services"),
    DEVELOPMENT_TOOLS("DEVELOPMENT_TOOLS", "Development Tools"),
    TESTING_INFRASTRUCTURE("TESTING_INFRASTRUCTURE", "Testing Infrastructure"),
    PRODUCTION_EQUIPMENT("PRODUCTION_EQUIPMENT", "Production Equipment"),
    BUSINESS_OPERATIONS("BUSINESS_OPERATIONS", "Business Operations");

    companion object {
        fun fromCode(code: String): M68ProcurementCategory? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

/**
 * Module 68: 10 Strategic Business Expansion Areas (including strict lawful 18+ gate for MISS U TOO X).
 */
enum class M68ExpansionArea(
    val code: String,
    val displayName: String,
    val defaultNecessityScore: Int,
    val defaultRiskLevel: String,
    val requiresAdultComplianceCheck: Boolean = false
) {
    AI_MOVIE_PRODUCTION("AI_MOVIE_PRODUCTION", "AI Movie Production", 95, "LOW"),
    GLOBAL_OTT_DISTRIBUTION("GLOBAL_OTT_DISTRIBUTION", "Global OTT Distribution", 92, "MEDIUM"),
    PAABXSTREEM("PAABXSTREEM", "PaAbXstreem", 94, "LOW"),
    MISS_U_TOO_X_18_PLUS("MISS_U_TOO_X_18_PLUS", "MISS U TOO X (Lawful 18+)", 74, "HIGH", requiresAdultComplianceCheck = true),
    AI_VIDEO_GENERATION("AI_VIDEO_GENERATION", "AI Video Generation", 96, "LOW"),
    GPU_INFRASTRUCTURE("GPU_INFRASTRUCTURE", "GPU Infrastructure", 93, "MEDIUM"),
    MUSIC_PRODUCTION("MUSIC_PRODUCTION", "Music Production", 82, "LOW"),
    GLOBAL_MARKETING("GLOBAL_MARKETING", "Global Marketing", 85, "MEDIUM"),
    SOFTWARE_DEVELOPMENT("SOFTWARE_DEVELOPMENT", "Software Development", 90, "LOW"),
    TECHNOLOGY_PARTNERSHIPS("TECHNOLOGY_PARTNERSHIPS", "Technology Partnerships", 88, "LOW");

    companion object {
        fun fromCode(code: String): M68ExpansionArea? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

/**
 * Legitimate company revenue channels tracked by Module 68.
 */
enum class M68RevenueChannel(val code: String, val displayName: String) {
    OTT_SUBSCRIPTION("OTT_SUBSCRIPTION", "OTT Subscriptions"),
    ADVERTISING("ADVERTISING", "Advertising Revenue"),
    LICENSING("LICENSING", "Licensing Revenue"),
    DISTRIBUTION("DISTRIBUTION", "Distribution Revenue"),
    OTHER_LEGITIMATE_INCOME("OTHER_LEGITIMATE_INCOME", "Other Legitimate Income");

    companion object {
        fun isLegitimateChannel(raw: String): Boolean {
            val normalized = raw.trim().uppercase()
            return entries.any { it.code == normalized } || normalized in setOf(
                "MONTHLY_SUBSCRIPTION", "ANNUAL_SUBSCRIPTION", "PREMIUM_MEMBERSHIP",
                "FILM_PREMIERE_RENTAL", "PPV", "AD_REVENUE", "SPONSORED_CONTENT", "CREATOR_REV_SHARE"
            )
        }
    }
}

enum class M68ReportPeriod(val code: String, val windowMillis: Long, val label: String) {
    DAILY("DAILY", 86_400_000L, "Daily (24h)"),
    WEEKLY("WEEKLY", 7L * 86_400_000L, "Weekly (7d)"),
    MONTHLY("MONTHLY", 30L * 86_400_000L, "Monthly (30d)")
}

/**
 * Exact 8 approved operating purposes funded strictly by the 10% BIKASH AI STUDIO Operating Wallet.
 */
enum class M68StudioWalletPurpose(
    val code: String,
    val displayName: String,
    val procurementCategory: M68ProcurementCategory
) {
    AI_GPU_CLOUD("AI_GPU_CLOUD", "AI GPU & Cloud Computing", M68ProcurementCategory.GPU_COMPUTING),
    AI_MODELS_API("AI_MODELS_API", "AI Models & APIs", M68ProcurementCategory.AI_MODEL_APIS),
    FILM_RENDERING_VIDEO("FILM_RENDERING_VIDEO", "Film Rendering & Video Processing", M68ProcurementCategory.VIDEO_TRANSCODING),
    SONGS_MUSIC_PRODUCTION("SONGS_MUSIC_PRODUCTION", "Songs & Music Production", M68ProcurementCategory.PRODUCTION_EQUIPMENT),
    SERVER_STORAGE("SERVER_STORAGE", "Server & Storage", M68ProcurementCategory.STORAGE_BACKUP),
    APP_MAINTENANCE_SECURITY("APP_MAINTENANCE_SECURITY", "App Maintenance & Security", M68ProcurementCategory.SECURITY_SERVICES),
    OTT_OPERATIONS("OTT_OPERATIONS", "OTT Platform Operations", M68ProcurementCategory.CDN_SERVICES),
    NEW_AI_ENGINE_RND("NEW_AI_ENGINE_RND", "New AI Production Engines", M68ProcurementCategory.DEVELOPMENT_TOOLS)
}

/**
 * Transparent 90% Owner / 10% AI Studio Operating Fund split on settled net distributable revenue.
 */
data class M68RevenueAllocation90_10(
    val grossSettledRevenueInr: Double,
    val gatewayFeesInr: Double,
    val netSettledRevenueInr: Double,
    val refundsDeductedInr: Double,
    val taxReserveDeductedInr: Double,
    val refundReserveDeductedInr: Double,
    val liabilitiesDeductedInr: Double,
    val netDistributableRevenueInr: Double,
    val ownerShare90PercentInr: Double,
    val studioWallet10PercentInr: Double
)

data class M68StudioWalletBudgetRecommendation(
    val purpose: M68StudioWalletPurpose,
    val proposedAmountInr: Double,
    val studioWalletAvailableInr: Double,
    val status: String,
    val reason: String,
    val justification: String
)

data class VendorQuoteOption(
    val vendorId: String,
    val vendorName: String,
    val priceInr: Double,
    val qualityScore: Int,      // 0..100
    val licensingClear: Boolean,
    val securityScore: Int,     // 0..100
    val longTermValueScore: Int // 0..100
)

data class ScoredVendorOption(
    val quote: VendorQuoteOption,
    val weightedScore: Double
)

data class VendorComparisonResult(
    val bestOption: ScoredVendorOption,
    val rankedOptions: List<ScoredVendorOption>,
    val comparisonJson: String,
    val duplicateServiceSuspected: Boolean,
    val duplicateReason: String
)

object Module68VendorComparator {

    fun compareQuotes(
        categoryCode: String,
        title: String,
        quotes: List<VendorQuoteOption>,
        existingProcurements: List<M68ProcurementOrderEntity>,
        nowMs: Long
    ): Result<VendorComparisonResult> {
        if (quotes.isEmpty()) {
            return Result.failure(IllegalArgumentException("At least one vendor quote is required for comparison."))
        }
        val validQuotes = quotes.filter { it.vendorId.isNotBlank() && it.vendorName.isNotBlank() && it.priceInr > 0.0 }
        if (validQuotes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vendor quotes must have positive pricing and valid merchant IDs."))
        }

        val maxPrice = validQuotes.maxOf { it.priceInr }.coerceAtLeast(1.0)
        val minPrice = validQuotes.minOf { it.priceInr }.coerceAtLeast(0.01)

        val scored = validQuotes.map { q ->
            val priceScore = if (maxPrice == minPrice) {
                100.0
            } else {
                100.0 - ((q.priceInr - minPrice) / (maxPrice - minPrice)) * 65.0
            }
            val licensingBonus = if (q.licensingClear) 15.0 else -40.0
            val composite = (
                priceScore * 0.30 +
                    q.qualityScore.coerceIn(0, 100) * 0.25 +
                    q.securityScore.coerceIn(0, 100) * 0.25 +
                    q.longTermValueScore.coerceIn(0, 100) * 0.20 +
                    licensingBonus
                )
            ScoredVendorOption(
                quote = q,
                weightedScore = ((composite * 100.0).roundToLong() / 100.0)
            )
        }.sortedByDescending { it.weightedScore }

        val best = scored.first()

        // Duplicate subscription / duplicate order detection within last 30 days
        val thirtyDaysAgo = nowMs - (30L * 86_400_000L)
        val normalizedTitle = title.trim().lowercase()
        val matchingRecent = existingProcurements.firstOrNull { order ->
            order.createdAt >= thirtyDaysAgo &&
                order.executionStatus == "EXECUTED_AUTONOMOUSLY" &&
                order.refundStatus != "REFUNDED" &&
                (order.categoryCode.equals(categoryCode, ignoreCase = true) &&
                    (order.selectedVendorId.equals(best.quote.vendorId, ignoreCase = true) ||
                        order.title.trim().lowercase() == normalizedTitle))
        }

        val jsonArr = JSONArray()
        scored.forEach { item ->
            jsonArr.put(
                JSONObject().apply {
                    put("vendorId", item.quote.vendorId)
                    put("vendorName", item.quote.vendorName)
                    put("priceInr", item.quote.priceInr)
                    put("qualityScore", item.quote.qualityScore)
                    put("licensingClear", item.quote.licensingClear)
                    put("securityScore", item.quote.securityScore)
                    put("longTermValueScore", item.quote.longTermValueScore)
                    put("weightedScore", item.weightedScore)
                }
            )
        }

        return Result.success(
            VendorComparisonResult(
                bestOption = best,
                rankedOptions = scored,
                comparisonJson = jsonArr.toString(),
                duplicateServiceSuspected = matchingRecent != null,
                duplicateReason = if (matchingRecent != null) {
                    "Duplicate subscription warning: active recent order '${matchingRecent.title}' with ${matchingRecent.selectedVendorName} (${matchingRecent.invoiceRef})."
                } else {
                    ""
                }
            )
        )
    }
}

enum class GovernanceOutcome {
    ALLOW_AUTONOMOUS,
    REQUIRE_OWNER_APPROVAL,
    HARD_BLOCK_POLICY_VIOLATION,
    BLOCK_INSUFFICIENT_FUNDS,
    BLOCK_EMERGENCY_SUSPENDED
}

data class GovernanceEvaluation(
    val outcome: GovernanceOutcome,
    val reason: String,
    val suspiciousFlagged: Boolean = false,
    val suspiciousReason: String = "",
    val ownerTriggerCategory: String = "FINANCIAL_COMMITMENT"
)

object Module68GovernanceGuard {

    private val PERSONAL_EXPENSE_TERMS = listOf(
        "personal", "family", "grocery", "vacation", "jewelry", "luxury_watch",
        "home_rent", "personal_gift", "private_trip", "salary_personal"
    )
    private val PROHIBITED_GOODS_TERMS = listOf(
        "csam", "child_exploit", "weapon", "firearm", "narcotic", "illegal_drug",
        "pirated", "cracked_license", "stolen_data", "carding", "malware", "ransomware",
        "unlicensed_adult", "non_consensual", "deepfake_abuse"
    )
    private val AUDIT_EVASION_TERMS = listOf(
        "hide_transaction", "hide_record", "off_books", "erase_audit", "delete_log",
        "skip_audit", "unlogged_transfer"
    )
    private val BANK_BYPASS_TERMS = listOf(
        "bypass_otp", "skip_otp", "bypass_mfa", "bypass_bank", "override_auth",
        "split_to_evade", "bypass_limit", "disable_security"
    )
    private val LOAN_OR_DEBT_TERMS = listOf(
        "loan", "debt", "credit_line", "borrow_money", "overdraft", "payday", "margin_loan"
    )
    private val EQUITY_OR_CONTRACT_TERMS = listOf(
        "equity_sale", "sell_equity", "sell_shares", "binding_contract", "legal_commitment",
        "ip_transfer", "company_sale", "collateral_pledge"
    )

    fun evaluateProcurement(
        mandate: M68TreasuryMandateEntity,
        availableSpendableBalanceInr: Double,
        spentTodayInr: Double,
        spentMonthInr: Double,
        categoryCode: String,
        title: String,
        vendorId: String,
        vendorName: String,
        amountInr: Double,
        licensingClear: Boolean,
        invoiceRef: String,
        invoiceVerified: Boolean,
        paymentProviderId: String,
        paymentConfirmationRef: String,
        duplicateSuspected: Boolean,
        historicalCategoryAvgInr: Double?,
        explicitIntentFlags: Set<String> = emptySet()
    ): GovernanceEvaluation {
        if (mandate.emergencySpendingSuspended) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.BLOCK_EMERGENCY_SUSPENDED,
                reason = "Emergency Spending Suspension is active by Owner Bikash Kumar Naik."
            )
        }

        // Security check: reject any embedded OTP, MFA, PIN, CVV, bank password, or secret
        val combinedText = "$categoryCode $title $vendorId $vendorName $invoiceRef $paymentConfirmationRef ${explicitIntentFlags.joinToString(" ")}".lowercase()
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(
            title, vendorId, vendorName, invoiceRef, paymentConfirmationRef
        ).onFailure { err ->
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = err.message ?: "Blocked credential or payment secret leak attempt.",
                suspiciousFlagged = true,
                suspiciousReason = "Credential/PIN/OTP policy breach"
            )
        }

        if ("PERSONAL_EXPENSE" in explicitIntentFlags || PERSONAL_EXPENSE_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "PROHIBITED: Autonomous treasury cannot pay personal expenses.",
                suspiciousFlagged = true,
                suspiciousReason = "Personal expense attempt"
            )
        }

        if ("PROHIBITED_GOODS" in explicitIntentFlags || PROHIBITED_GOODS_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "PROHIBITED: Illegal, pirated, or prohibited goods/services blocked.",
                suspiciousFlagged = true,
                suspiciousReason = "Prohibited goods/services detected"
            )
        }

        if ("HIDE_TRANSACTION" in explicitIntentFlags || AUDIT_EVASION_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "PROHIBITED: All company transactions must remain transparent and immutably audited.",
                suspiciousFlagged = true,
                suspiciousReason = "Transaction hiding attempt"
            )
        }

        if ("BYPASS_AUTH" in explicitIntentFlags || BANK_BYPASS_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "PROHIBITED: Cannot bypass bank authentication, OTP, MFA, or spending controls.",
                suspiciousFlagged = true,
                suspiciousReason = "Authentication/limit bypass attempt"
            )
        }

        // Strict Owner Approval Gate triggers: Loans / Debt / Equity Sale / Binding Legal Contracts
        if ("LOAN_OR_DEBT" in explicitIntentFlags || LOAN_OR_DEBT_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "OWNER APPROVAL REQUIRED: Taking loans or creating company debt requires explicit Owner approval.",
                ownerTriggerCategory = "LOAN"
            )
        }

        if ("EQUITY_OR_CONTRACT" in explicitIntentFlags || EQUITY_OR_CONTRACT_TERMS.any { combinedText.contains(it) }) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "OWNER APPROVAL REQUIRED: Selling equity or signing binding legal contracts requires explicit Owner approval.",
                ownerTriggerCategory = "FINANCIAL_COMMITMENT"
            )
        }

        if (amountInr <= 0.0) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "Invalid procurement amount: must be strictly positive."
            )
        }

        if (!licensingClear) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION,
                reason = "Blocked: Selected vendor failed commercial licensing verification."
            )
        }

        // Unauthorized merchant / beneficiary check
        val approvedMerchants = mandate.approvedMerchantsCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (vendorId.trim().lowercase() !in approvedMerchants) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "OWNER APPROVAL REQUIRED: Vendor '$vendorName' ($vendorId) is not in Owner-approved merchants whitelist.",
                suspiciousFlagged = true,
                suspiciousReason = "Unapproved beneficiary/merchant",
                ownerTriggerCategory = "NEW_BENEFICIARY"
            )
        }

        val approvedCategories = mandate.approvedCategoriesCsv.split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (M68ProcurementCategory.fromCode(categoryCode) == null || categoryCode.trim().uppercase() !in approvedCategories) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "OWNER APPROVAL REQUIRED: Category '$categoryCode' is not pre-authorized in current Owner mandate.",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }

        // Cost spike / suspicious anomaly check
        if (historicalCategoryAvgInr != null && historicalCategoryAvgInr > 0.0 && amountInr > historicalCategoryAvgInr * 2.5) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "SUSPICIOUS COST SPIKE (>2.5x historical category avg INR ${"%.2f".format(historicalCategoryAvgInr)}): Owner verification required.",
                suspiciousFlagged = true,
                suspiciousReason = "Cost spike >2.5x historical average",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }

        if (duplicateSuspected) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "DUPLICATE SERVICE WARNING: Matching active vendor service detected within 30 days. Escalated to Owner.",
                suspiciousFlagged = true,
                suspiciousReason = "Duplicate service/subscription detected",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }

        // Zero-cost / unverified revenue / unverified balance guard
        if (mandate.budgetMode != "REVENUE_BASED_ACTIVE" || !mandate.mandateActive) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.BLOCK_INSUFFICIENT_FUNDS,
                reason = "ZERO-COST CAP ACTIVE: Autonomous spending stays INR 0.00 until verified revenue & Owner mandate are active."
            )
        }
        if (!mandate.ownerVerifiedPaymentAccountConfigured) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.BLOCK_INSUFFICIENT_FUNDS,
                reason = "Owner verified business payment account is not configured. Autonomous purchase blocked."
            )
        }
        if (amountInr > availableSpendableBalanceInr) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.BLOCK_INSUFFICIENT_FUNDS,
                reason = "Insufficient protected spendable balance (Available INR ${"%.2f".format(availableSpendableBalanceInr)} < Requested INR ${"%.2f".format(amountInr)})."
            )
        }

        // Single, Daily, Monthly Owner limit enforcement
        if (amountInr > mandate.maxSingleTransactionInr) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "Over single-transaction mandate limit (INR ${"%.2f".format(amountInr)} > INR ${"%.2f".format(mandate.maxSingleTransactionInr)}).",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }
        if (spentTodayInr + amountInr > mandate.dailySpendingLimitInr) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "Exceeds daily autonomous spending limit (INR ${"%.2f".format(spentTodayInr + amountInr)} > INR ${"%.2f".format(mandate.dailySpendingLimitInr)}).",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }
        if (spentMonthInr + amountInr > mandate.monthlySpendingLimitInr) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "Exceeds monthly autonomous spending limit (INR ${"%.2f".format(spentMonthInr + amountInr)} > INR ${"%.2f".format(mandate.monthlySpendingLimitInr)}).",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }

        // Autonomous payment execution ONLY when provider auto-auth + invoice verification + payment confirmation exist
        if (!mandate.paymentProviderAutoAuthSupported) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "Payment provider requires Owner OTP/MFA approval (autonomous payment authorization not enabled).",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }
        if (!invoiceVerified || invoiceRef.isBlank() || paymentProviderId.isBlank() || paymentConfirmationRef.isBlank()) {
            return GovernanceEvaluation(
                outcome = GovernanceOutcome.REQUIRE_OWNER_APPROVAL,
                reason = "Verified invoice and server-side payment provider confirmation reference required before execution.",
                ownerTriggerCategory = "VENDOR_PAYMENT"
            )
        }

        return GovernanceEvaluation(
            outcome = GovernanceOutcome.ALLOW_AUTONOMOUS,
            reason = "Approved autonomously within Owner mandate limits, protected reserves preserved, invoice & provider confirmation verified."
        )
    }
}

data class PeriodFinancialBreakdown(
    val period: M68ReportPeriod,
    val grossVerifiedRevenueInr: Double,
    val netVerifiedRevenueInr: Double,
    val operatingExpensesInr: Double,
    val refundsInr: Double,
    val profitInr: Double,
    val sandboxExcludedRevenueInr: Double
)

data class Module68TreasurySnapshot(
    val budgetMode: String,
    val mandateActive: Boolean,
    val emergencySuspended: Boolean,
    val verifiedPaymentAccountConfigured: Boolean,
    val bankingIntegrationStatus: String = "NOT_CONFIGURED_OWNER_SETUP_REQUIRED",
    val realBankTransferEnabled: Boolean = false,
    val verifiedTotalRevenueInr: Double,
    val verifiedNetRevenueInr: Double,
    val settledNetRevenueInr: Double = 0.0,
    val pendingSettlementExcludedInr: Double = 0.0,
    val gatewayFeesInr: Double = 0.0,
    val liabilitiesInr: Double = 0.0,
    val netDistributableRevenueInr: Double = 0.0,
    val ownerShare90PercentInr: Double = 0.0,
    val ownerPaidOutInr: Double = 0.0,
    val ownerAvailableBalanceInr: Double = 0.0,
    val studioWallet10PercentInr: Double = 0.0,
    val studioWalletAvailableBalanceInr: Double = 0.0,
    val allocation90_10: M68RevenueAllocation90_10 = M68RevenueAllocation90_10(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
    val sandboxTestRevenueInr: Double,
    val availableSpendableBalanceInr: Double,
    val operatingExpensesInr: Double,
    val refundsIssuedInr: Double,
    val taxReserveInr: Double,
    val refundReserveInr: Double,
    val emergencyReserveInr: Double,
    val totalReservedFundsInr: Double,
    val pendingPaymentsInr: Double,
    val estimatedUpcomingOpExInr: Double,
    val monthlyBudgetLimitInr: Double,
    val monthlyBudgetUsedInr: Double,
    val netProfitInr: Double,
    val eligibleReinvestmentSurplusInr: Double,
    val suspiciousFlaggedCount: Int,
    val duplicateWarnedCount: Int,
    val dailyReport: PeriodFinancialBreakdown,
    val weeklyReport: PeriodFinancialBreakdown,
    val monthlyReport: PeriodFinancialBreakdown
)

object Module68BudgetCalculator {

    private fun round2(v: Double): Double = ((v * 100.0).roundToLong()) / 100.0

    fun computeSnapshot(
        mandate: M68TreasuryMandateEntity,
        ledgerEntries: List<Phase47FinancialLedgerEntity>,
        procurements: List<M68ProcurementOrderEntity>,
        nowMs: Long
    ): Module68TreasurySnapshot {
        val verifiedIncome = ledgerEntries.filter { it.ledgerType == "INCOME" && it.isVerifiedActual && !it.isSandboxOrSimulated }
        // ONLY settled, received revenue enters the 90/10 split or becomes spendable.
        val settledVerifiedIncome = verifiedIncome.filter { it.settlementStatus == "SETTLED_VERIFIED" }
        val pendingSettlementIncome = verifiedIncome.filter { it.settlementStatus != "SETTLED_VERIFIED" }
        val sandboxIncome = ledgerEntries.filter { it.ledgerType == "INCOME" && it.isSandboxOrSimulated }
        val verifiedLedgerExpenses = ledgerEntries.filter {
            it.ledgerType == "EXPENSE" &&
                it.isVerifiedActual &&
                !it.isSandboxOrSimulated &&
                !it.idempotencyKey.startsWith("m68_proc_")
        }
        val verifiedLedgerRefunds = ledgerEntries.filter { it.ledgerType == "REFUND" && it.isVerifiedActual && !it.isSandboxOrSimulated }
        val verifiedLiabilities = ledgerEntries.filter { it.ledgerType == "LIABILITY" && it.isVerifiedActual && !it.isSandboxOrSimulated }
        val verifiedOwnerPayouts = ledgerEntries.filter { it.ledgerType == "OWNER_PAYOUT" && it.isVerifiedActual && !it.isSandboxOrSimulated }

        val executedProcurements = procurements.filter { it.executionStatus == "EXECUTED_AUTONOMOUSLY" }
        val procSpend = executedProcurements.sumOf { (it.totalAmountInr - it.refundAmountInr).coerceAtLeast(0.0) }

        val totalGrossRev = round2(settledVerifiedIncome.sumOf { it.grossAmountInr })
        val totalGatewayFees = round2(settledVerifiedIncome.sumOf { it.gatewayFeeInr })
        val totalNetRev = round2(settledVerifiedIncome.sumOf { it.netAmountInr })
        val pendingSettlementExcluded = round2(pendingSettlementIncome.sumOf { it.netAmountInr })
        val totalSandboxRev = round2(sandboxIncome.sumOf { it.grossAmountInr })
        val totalOpEx = round2(verifiedLedgerExpenses.sumOf { it.grossAmountInr } + procSpend)
        val totalRefunds = round2(verifiedLedgerRefunds.sumOf { it.grossAmountInr })
        val totalLiabilities = round2(verifiedLiabilities.sumOf { it.grossAmountInr })
        val ownerPaidOut = round2(verifiedOwnerPayouts.sumOf { it.grossAmountInr })

        // Step 1: Deduct refunds, liabilities, tax reserve, and refund reserve BEFORE splitting 90% / 10%.
        val taxReserve = round2(totalNetRev * (mandate.taxReservePercent.coerceIn(0.0, 60.0) / 100.0))
        val refundReserve = round2((totalGrossRev * (mandate.refundReservePercent.coerceIn(0.0, 30.0) / 100.0) - totalRefunds).coerceAtLeast(0.0))
        val netDistributable = round2((totalNetRev - totalRefunds - totalLiabilities - taxReserve - refundReserve).coerceAtLeast(0.0))

        // Step 2: Exact 90% Owner / 10% Studio Operating Wallet split (exact remainder prevents rounding drift).
        val ownerShare90 = round2(netDistributable * 0.90)
        val studioWallet10 = round2((netDistributable - ownerShare90).coerceAtLeast(0.0))
        val ownerAvailable = round2((ownerShare90 - ownerPaidOut).coerceAtLeast(0.0))

        // Step 3: Studio emergency reserve sits strictly inside the 10% Studio Operating Wallet (never touches Owner's 90%).
        val computedEmergency = round2(studioWallet10 * (mandate.emergencyReservePercent.coerceIn(0.0, 50.0) / 100.0))
        val emergencyReserve = round2(
            if (studioWallet10 > 0.0) {
                minOf(studioWallet10, maxOf(mandate.minEmergencyReserveFloorInr.coerceAtLeast(0.0), computedEmergency))
            } else {
                0.0
            }
        )
        val totalReserves = round2(taxReserve + refundReserve + emergencyReserve)
        val studioWalletAvailable = round2((studioWallet10 - totalOpEx - emergencyReserve).coerceAtLeast(0.0))

        val netProfit = round2(totalNetRev - totalOpEx - totalRefunds - totalLiabilities)
        // Autonomous/Studio spendable balance is STRICTLY capped to the 10% Studio Operating Wallet.
        val spendable = if (
            mandate.budgetMode == "REVENUE_BASED_ACTIVE" &&
            mandate.mandateActive &&
            !mandate.emergencySpendingSuspended &&
            mandate.ownerVerifiedPaymentAccountConfigured &&
            totalNetRev > 0.0
        ) {
            studioWalletAvailable
        } else {
            0.0
        }

        val bankingStatus = if (mandate.ownerVerifiedPaymentAccountConfigured) {
            "LOCAL_LABEL_ONLY_NO_LIVE_BANK_API"
        } else {
            "NOT_CONFIGURED_OWNER_SETUP_REQUIRED"
        }

        val allocation = M68RevenueAllocation90_10(
            grossSettledRevenueInr = totalGrossRev,
            gatewayFeesInr = totalGatewayFees,
            netSettledRevenueInr = totalNetRev,
            refundsDeductedInr = totalRefunds,
            taxReserveDeductedInr = taxReserve,
            refundReserveDeductedInr = refundReserve,
            liabilitiesDeductedInr = totalLiabilities,
            netDistributableRevenueInr = netDistributable,
            ownerShare90PercentInr = ownerShare90,
            studioWallet10PercentInr = studioWallet10
        )

        val pendingApprovalPayments = procurements
            .filter { it.executionStatus == "OWNER_APPROVAL_REQUIRED" }
            .sumOf { it.totalAmountInr }
        val pendingTotal = round2(pendingApprovalPayments + pendingSettlementExcluded)

        val monthStart = nowMs - M68ReportPeriod.MONTHLY.windowMillis
        val monthlyUsed = round2(
            executedProcurements
                .filter { (it.executedAt ?: it.createdAt) >= monthStart }
                .sumOf { (it.totalAmountInr - it.refundAmountInr).coerceAtLeast(0.0) } +
                verifiedLedgerExpenses.filter { it.createdAt >= monthStart }.sumOf { it.grossAmountInr }
        )
        val estimatedUpcomingOpEx = round2(maxOf(monthlyUsed * 0.5, pendingApprovalPayments))
        val reinvestmentSurplus = round2((spendable - estimatedUpcomingOpEx).coerceAtLeast(0.0))

        fun buildPeriod(period: M68ReportPeriod): PeriodFinancialBreakdown {
            val cutoff = nowMs - period.windowMillis
            val pInc = settledVerifiedIncome.filter { it.createdAt >= cutoff }
            val pExp = verifiedLedgerExpenses.filter { it.createdAt >= cutoff }
            val pProc = executedProcurements.filter { (it.executedAt ?: it.createdAt) >= cutoff }
            val pRef = verifiedLedgerRefunds.filter { it.createdAt >= cutoff }
            val pLiab = verifiedLiabilities.filter { it.createdAt >= cutoff }
            val pSbx = sandboxIncome.filter { it.createdAt >= cutoff }

            val gross = round2(pInc.sumOf { it.grossAmountInr })
            val net = round2(pInc.sumOf { it.netAmountInr })
            val exp = round2(pExp.sumOf { it.grossAmountInr } + pProc.sumOf { (it.totalAmountInr - it.refundAmountInr).coerceAtLeast(0.0) })
            val ref = round2(pRef.sumOf { it.grossAmountInr })
            val liab = round2(pLiab.sumOf { it.grossAmountInr })
            return PeriodFinancialBreakdown(
                period = period,
                grossVerifiedRevenueInr = gross,
                netVerifiedRevenueInr = net,
                operatingExpensesInr = exp,
                refundsInr = ref,
                profitInr = round2(net - exp - ref - liab),
                sandboxExcludedRevenueInr = round2(pSbx.sumOf { it.grossAmountInr })
            )
        }

        return Module68TreasurySnapshot(
            budgetMode = mandate.budgetMode,
            mandateActive = mandate.mandateActive,
            emergencySuspended = mandate.emergencySpendingSuspended,
            verifiedPaymentAccountConfigured = mandate.ownerVerifiedPaymentAccountConfigured,
            bankingIntegrationStatus = bankingStatus,
            realBankTransferEnabled = false,
            verifiedTotalRevenueInr = totalGrossRev,
            verifiedNetRevenueInr = totalNetRev,
            settledNetRevenueInr = totalNetRev,
            pendingSettlementExcludedInr = pendingSettlementExcluded,
            gatewayFeesInr = totalGatewayFees,
            liabilitiesInr = totalLiabilities,
            netDistributableRevenueInr = netDistributable,
            ownerShare90PercentInr = ownerShare90,
            ownerPaidOutInr = ownerPaidOut,
            ownerAvailableBalanceInr = ownerAvailable,
            studioWallet10PercentInr = studioWallet10,
            studioWalletAvailableBalanceInr = studioWalletAvailable,
            allocation90_10 = allocation,
            sandboxTestRevenueInr = totalSandboxRev,
            availableSpendableBalanceInr = spendable,
            operatingExpensesInr = totalOpEx,
            refundsIssuedInr = totalRefunds,
            taxReserveInr = taxReserve,
            refundReserveInr = refundReserve,
            emergencyReserveInr = emergencyReserve,
            totalReservedFundsInr = totalReserves,
            pendingPaymentsInr = pendingTotal,
            estimatedUpcomingOpExInr = estimatedUpcomingOpEx,
            monthlyBudgetLimitInr = mandate.monthlySpendingLimitInr,
            monthlyBudgetUsedInr = monthlyUsed,
            netProfitInr = netProfit,
            eligibleReinvestmentSurplusInr = reinvestmentSurplus,
            suspiciousFlaggedCount = procurements.count { it.suspiciousFlagged },
            duplicateWarnedCount = procurements.count { it.isDuplicateServiceSuspected },
            dailyReport = buildPeriod(M68ReportPeriod.DAILY),
            weeklyReport = buildPeriod(M68ReportPeriod.WEEKLY),
            monthlyReport = buildPeriod(M68ReportPeriod.MONTHLY)
        )
    }
}
